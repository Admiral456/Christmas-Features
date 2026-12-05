package cz.vanocni.features;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Connects Christmas Features to the existing ChatGames plugin.
 * Questions stay editable in ChristmasFeatures/config.yml and are exported to
 * ChatGames/games/trivia.yml. The ChatGames plugin owns rounds, timers and winners.
 */
public final class ChristmasChatGamesBridge implements Listener {
    private static final String CHAT_GAMES_PLUGIN = "ChatGames";
    private static final String CRATES_PLUGIN = "ExcellentCrates";
    private static final Pattern SAFE_KEY_ID = Pattern.compile("[\\\\p{L}0-9][\\\\p{L}0-9_-]{0,63}");
    private static final Pattern LEGACY_COLOR = Pattern.compile("(?i)[&§][0-9A-FK-ORX]");
    private static final Pattern MINI_MESSAGE_TAG = Pattern.compile("<[^>]*>");
    private static final Map<String, Set<String>> ANSWER_ALIASES = createAnswerAliases();

    private final ChristmasFeaturesPlugin plugin;
    private volatile Plugin cachedChatGamesPlugin;
    private volatile String cachedCorrectAnswer;
    private volatile boolean chatGamesWarningLogged;
    private volatile boolean keyWarningLogged;
    private BukkitTask answerRefreshTask;

    public ChristmasChatGamesBridge(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the bridge and refreshes the answer cache while ChatGames runs. */
    public void startScheduler() {
        updateChatGamesSchedule();
        Plugin chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        if (chatGames != null && chatGames.isEnabled()) {
            cachedChatGamesPlugin = chatGames;
            installChristmasTrivia();
        } else {
            warnChatGamesOnce("ChatGames není načten. Vánoční otázky se nainstalují po jeho zapnutí.");
        }
        if (answerRefreshTask != null) answerRefreshTask.cancel();
        answerRefreshTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            String answer = activeCorrectAnswer();
            cachedCorrectAnswer = answer == null || answer.isBlank() ? null : answer;
        }, 1L, 2L);
    }

    public void refresh() {
        updateChatGamesSchedule();
        installChristmasTrivia();
    }

    public void shutdown() {
        if (answerRefreshTask != null) {
            answerRefreshTask.cancel();
            answerRefreshTask = null;
        }
        cachedCorrectAnswer = null;
    }

    public boolean start() {
        Plugin chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        if (chatGames == null || !chatGames.isEnabled()) return false;
        return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames start trivia");
    }

    public void stop(String reason, boolean announce) {
        Plugin chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        if (chatGames == null || !chatGames.isEnabled()) return;
        // ChatGames owns its message formatting and configured prefix.
        // Do not emit a second, bridge-specific prefix here.
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames stop");
    }

    public boolean isActive() {
        String answer = cachedCorrectAnswer;
        return answer != null && !answer.isBlank();
    }

    public int taskCount() {
        return configuredQuestions().size();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpigotChat(AsyncPlayerChatEvent event) {
        String canonical = matchingCanonicalAnswer(event.getMessage());
        if (canonical != null) event.setMessage(canonical);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPaperChat(AsyncChatEvent event) {
        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        String canonical = matchingCanonicalAnswer(message);
        if (canonical != null) event.message(Component.text(canonical));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPluginEnable(PluginEnableEvent event) {
        if (!CHAT_GAMES_PLUGIN.equalsIgnoreCase(event.getPlugin().getName())) return;
        cachedChatGamesPlugin = event.getPlugin();
        chatGamesWarningLogged = false;
        Bukkit.getScheduler().runTask(plugin, () -> {
            updateChatGamesSchedule();
            installChristmasTrivia();
        });
        plugin.getLogger().info("ChatGames bylo nalezeno; česká vánoční soutěž se připravuje.");
    }

    private String matchingCanonicalAnswer(String input) {
        String canonical = cachedCorrectAnswer;
        if (canonical == null || canonical.isBlank()) return null;
        return isAcceptedAnswer(input, canonical) ? canonical : null;
    }

    private String activeCorrectAnswer() {
        Plugin chatGames = cachedChatGamesPlugin;
        if (chatGames == null || !chatGames.isEnabled()) {
            chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
            if (chatGames == null || !chatGames.isEnabled()) return null;
            cachedChatGamesPlugin = chatGames;
        }
        try {
            return readActiveCorrectAnswer(chatGames);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            if (!chatGamesWarningLogged) {
                plugin.getLogger().log(Level.WARNING,
                        "Nepodařilo se bezpečně načíst aktivní odpověď z ChatGames. Původní zpracování chatu zůstává beze změny.",
                        exception);
                chatGamesWarningLogged = true;
            }
            return null;
        }
    }

    static String readActiveCorrectAnswer(Object chatGamesPlugin) throws ReflectiveOperationException {
        Field coreField = findField(chatGamesPlugin.getClass(), "core");
        coreField.setAccessible(true);
        Object core = coreField.get(chatGamesPlugin);
        if (core == null) return null;
        Object manager = core.getClass().getMethod("gameManager").invoke(core);
        if (manager == null) return null;
        Object activeGame = manager.getClass().getMethod("getActiveGame").invoke(manager);
        if (activeGame == null) return null;
        Object answerValue = activeGame.getClass().getMethod("getCorrectAnswer").invoke(activeGame);
        if (answerValue instanceof Optional<?> optional) {
            if (optional.isEmpty()) return null;
            Object value = optional.get();
            return value instanceof String string ? string : null;
        }
        return answerValue instanceof String string ? string : null;
    }

    private static Field findField(Class<?> type, String fieldName) throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
                // Check the parent class.
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + fieldName);
    }

    static boolean isAcceptedAnswer(String input, String canonicalAnswer) {
        String normalizedInput = normalizeAnswer(input);
        String normalizedCanonical = normalizeAnswer(canonicalAnswer);
        if (normalizedCanonical.isEmpty()) return false;
        if (normalizedCanonical.equals(normalizedInput)) return true;
        return ANSWER_ALIASES.getOrDefault(normalizedCanonical, Set.of()).contains(normalizedInput);
    }

    static String normalizeAnswer(String input) {
        if (input == null || input.isBlank()) return "";
        String value = MINI_MESSAGE_TAG.matcher(LEGACY_COLOR.matcher(input).replaceAll(""))
                .replaceAll("");
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder normalized = new StringBuilder(decomposed.length());
        boolean pendingSpace = false;
        for (int offset = 0; offset < decomposed.length();) {
            int codePoint = decomposed.codePointAt(offset);
            offset += Character.charCount(codePoint);
            int type = Character.getType(codePoint);
            if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                    || type == Character.COMBINING_SPACING_MARK || type == Character.FORMAT) {
                continue;
            }
            if (Character.isLetterOrDigit(codePoint)) {
                if (pendingSpace && !normalized.isEmpty()) normalized.append(' ');
                normalized.appendCodePoint(codePoint);
                pendingSpace = false;
            } else {
                pendingSpace = true;
            }
        }
        return normalized.toString().trim();
    }

    private void updateChatGamesSchedule() {
        Plugin chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        if (chatGames == null || !chatGames.isEnabled()) return;
        File file = new File(chatGames.getDataFolder(), "config.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        boolean enabled = plugin.getConfig().getBoolean("chatgames.enabled", true);
        int intervalMinutes = Math.max(1,
                Math.min(10080, plugin.getConfig().getInt("chatgames.interval-minutes", 20)));
        int minimumPlayers = Math.max(1,
                Math.min(100, plugin.getConfig().getInt("chatgames.minimum-players", 1)));
        config.set("automatic-games", enabled);
        config.set("game-interval", intervalMinutes * 60);
        config.set("minimum-players", minimumPlayers);
        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Nepodařilo se uložit časování ChatGames/config.yml.", exception);
        }
    }

    private void installChristmasTrivia() {
        Plugin chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        if (chatGames == null || !chatGames.isEnabled()) {
            warnChatGamesOnce("ChatGames není načten. České vánoční otázky zůstávají pozastavené.");
            return;
        }
        cachedChatGamesPlugin = chatGames;

        if (!Bukkit.getPluginManager().isPluginEnabled(CRATES_PLUGIN)) {
            warnKeyOnce("ExcellentCrates není načten. Vánoční ChatGames hra zůstane pozastavená, dokud nebude dostupný existující Diamond Key.");
            return;
        }

        String keyName = plugin.getConfig().getString("integrations.chatgames.diamond-key-name", "Diamond Key");
        String configuredKeyId = plugin.getConfig().getString("integrations.chatgames.diamond-key-id", "diamond_key");
        String keyId = resolveExistingKeyId(keyName, configuredKeyId);
        if (keyId == null) {
            warnKeyOnce("Existující Diamond Key nebyl nalezen jednoznačně. Vánoční ChatGames hra nebyla vytvořena; žádný nový klíč se nevytváří.");
            return;
        }

        File gamesFolder = new File(chatGames.getDataFolder(), "games");
        if (!gamesFolder.exists() && !gamesFolder.mkdirs()) {
            plugin.getLogger().warning("Nelze vytvořit složku ChatGames/games; česká vánoční hra nebyla nainstalována.");
            return;
        }
        File triviaFile = new File(gamesFolder, "trivia.yml");
        if (triviaFile.isFile()) {
            YamlConfiguration existing = YamlConfiguration.loadConfiguration(triviaFile);
            if (!"ChristmasFeatures".equals(existing.getString("managed-by", ""))) {
                String backupName = "trivia.yml.pre-christmasfeatures-" + System.currentTimeMillis() + ".bak";
                File backup = new File(gamesFolder, backupName);
                try {
                    Files.copy(triviaFile.toPath(), backup.toPath());
                    plugin.getLogger().info("Původní ChatGames trivia.yml byla zazálohována jako " + backup.getName());
                } catch (IOException exception) {
                    plugin.getLogger().log(Level.SEVERE,
                            "Původní ChatGames trivia.yml se nepodařilo zazálohovat. Vánoční otázky nebyly nasazeny.",
                            exception);
                    return;
                }
            }
        }

        List<List<String>> questions = configuredQuestions();
        if (questions.isEmpty()) {
            plugin.getLogger().warning("V chatgames.questions nejsou žádné platné otázky; trivia.yml nebyla přepsána.");
            return;
        }

        YamlConfiguration game = new YamlConfiguration();
        game.set("managed-by", "ChristmasFeatures");
        game.set("name", "trivia");
        game.set("display-name", "<gradient:#F2142B:#D4AF37:#0F7B3A><bold>České Vánoce</bold></gradient>");
        int timeout = Math.max(15, Math.min(3600,
                plugin.getConfig().getInt("chatgames.duration-seconds", 60)));
        game.set("timeout", timeout);

        List<String> rewards = plugin.getConfig().getStringList("chatgames.reward-commands");
        if (rewards.isEmpty()) rewards = List.of("crate key give {player} " + keyId + " 1");
        List<String> resolvedRewards = rewards.stream()
                .map(command -> command.replace("{key}", keyId))
                .toList();
        game.set("reward-commands", resolvedRewards);
        game.set("messages.start",
                "\n<gradient:#F2142B:#D4AF37:#0F7B3A><bold>VÁNOČNÍ ZNALOSTNÍ VÝZVA</bold></gradient>\n"
                        + "<gray>Jen opravdový znalec českých Vánoc zná odpověď.</gray>\n\n{question}");
        game.set("messages.win",
                "\n<green><bold>✦ Správně!</bold></green> <white>{player}</white> zvládl/a vánoční otázku.\n"
                        + "<gold>Odměna: 1× Diamond Key</gold>");
        game.set("messages.timeout",
                "\n<red>Čas vypršel.</red> <gray>Správná odpověď: <white>{answer}</white></gray>");
        game.set("questions", questions);

        try {
            game.save(triviaFile);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Nelze uložit ChatGames/games/trivia.yml.", exception);
            return;
        }

        if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames reload")) {
            plugin.getLogger().warning("ChatGames nepřijal příkaz reload. Po ručním /chatgames reload se načte hra České Vánoce.");
        }
        plugin.getLogger().info("ChatGames: hra České Vánoce byla nastavena s existujícím Diamond Key (ID: "
                + keyId + ") a " + questions.size() + " otázkami.");
    }

    private List<List<String>> configuredQuestions() {
        List<List<String>> result = new ArrayList<>();
        for (Object value : plugin.getConfig().getList("chatgames.questions", List.of())) {
            if (!(value instanceof List<?> pair) || pair.size() < 2) continue;
            String question = String.valueOf(pair.get(0)).trim();
            String answer = String.valueOf(pair.get(1)).trim();
            if (!question.isEmpty() && !answer.isEmpty()) result.add(List.of(question, answer));
        }
        return List.copyOf(result);
    }

    private String resolveExistingKeyId(String configuredName, String configuredId) {
        File pluginFolder = plugin.getDataFolder();
        File serverPluginsFolder = pluginFolder.getParentFile();
        if (serverPluginsFolder == null) return null;
        File keysFolder = new File(new File(serverPluginsFolder, CRATES_PLUGIN), "keys");
        if (!keysFolder.isDirectory()) return null;

        Map<String, String> discovered = new LinkedHashMap<>();
        try (var paths = Files.walk(keysFolder.toPath())) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        String id = fileName.substring(0, fileName.length() - 4)
                                .toLowerCase(Locale.ROOT);
                        YamlConfiguration key = YamlConfiguration.loadConfiguration(path.toFile());
                        discovered.put(id, key.getString("Name", id));
                    });
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Nepodařilo se bezpečně načíst seznam klíčů ExcellentCrates.", exception);
            return null;
        }

        if (configuredId != null && SAFE_KEY_ID.matcher(configuredId.toLowerCase(Locale.ROOT)).matches()) {
            String actualName = discovered.get(configuredId.toLowerCase(Locale.ROOT));
            if (actualName != null && (configuredName == null || configuredName.isBlank()
                    || normalizeKeyName(actualName).equals(normalizeKeyName(configuredName)))) {
                return configuredId.toLowerCase(Locale.ROOT);
            }
        }
        return findUniqueKeyId(discovered, configuredName).orElse(null);
    }

    static Optional<String> findUniqueKeyId(Map<String, String> keyNames, String requestedName) {
        if (keyNames == null || keyNames.isEmpty() || requestedName == null || requestedName.isBlank()) {
            return Optional.empty();
        }
        String normalizedRequestedName = normalizeKeyName(requestedName);
        List<String> matches = new ArrayList<>();
        for (Map.Entry<String, String> entry : keyNames.entrySet()) {
            String id = entry.getKey();
            if (id == null || !SAFE_KEY_ID.matcher(id.toLowerCase(Locale.ROOT)).matches()) continue;
            if (normalizedRequestedName.equals(normalizeKeyName(entry.getValue()))) {
                matches.add(id.toLowerCase(Locale.ROOT));
            }
        }
        return matches.size() == 1 ? Optional.of(matches.get(0)) : Optional.empty();
    }

    private static String normalizeKeyName(String input) {
        if (input == null) return "";
        String value = MINI_MESSAGE_TAG.matcher(input).replaceAll("");
        value = value.replaceAll("(?i)&#[0-9a-f]{6}", "");
        value = LEGACY_COLOR.matcher(value).replaceAll("");
        return value.replace('§', ' ').replace('&', ' ')
                .replaceAll("\\s+", "")
                .strip()
                .toLowerCase(Locale.ROOT);
    }

    private void warnChatGamesOnce(String message) {
        if (chatGamesWarningLogged) return;
        plugin.getLogger().warning(message);
        chatGamesWarningLogged = true;
    }

    private void warnKeyOnce(String message) {
        if (keyWarningLogged) return;
        plugin.getLogger().warning(message);
        keyWarningLogged = true;
    }

    static String diamondKeyGiveCommand(String playerName, String keyId, int amount) {
        if (playerName == null || !playerName.matches("[A-Za-z0-9_]{1,16}")) {
            throw new IllegalArgumentException("Neplatné jméno hráče pro příkaz ExcellentCrates.");
        }
        if (keyId == null || !SAFE_KEY_ID.matcher(keyId).matches()) {
            throw new IllegalArgumentException("Neplatné ID klíče ExcellentCrates.");
        }
        return "crate key give " + playerName + " " + keyId + " " + Math.max(1, Math.min(5, amount));
    }

    private static Map<String, Set<String>> createAnswerAliases() {
        Map<String, Set<String>> aliases = new LinkedHashMap<>();
        addAliases(aliases, "svatá barbora", "barbora");
        addAliases(aliases, "26. prosince", "26 prosince", "dvacátého šestého prosince");
        addAliases(aliases, "cesta do světa", "do světa", "cestování");
        addAliases(aliases, "zůstane doma", "zůstává doma", "zůstat doma");
        addAliases(aliases, "zdraví a štěstí", "zdraví", "šťastný rok");
        addAliases(aliases, "rybí šupina", "šupina", "kapří šupina");
        addAliases(aliases, "sudý počet", "sudý", "sudý počet lidí");
        addAliases(aliases, "pro nečekaného hosta", "pro hosta", "pro pocestného");
        addAliases(aliases, "vstávat od stolu", "vstát od stolu", "odcházet od stolu", "odejít od stolu");
        addAliases(aliases, "zlaté prasátko", "zlaté prase");
        addAliases(aliases, "házení střevícem", "házení botou", "hod střevícem");
        addAliases(aliases, "ke dveřím", "špičkou ke dveřím", "špička ke dveřím");
        addAliases(aliases, "vánoční kuba", "kuba", "černý kuba");
        addAliases(aliases, "sušené houby", "houby", "sušené hřiby");
        addAliases(aliases, "štědrovečerní půst", "půst", "vánoční půst");
        addAliases(aliases, "česká mše vánoční", "missa pastoralis bohemica", "hej mistře");
        addAliases(aliases, "jakub jan ryba", "jakub ryba", "jan jakub ryba", "ryba");
        addAliases(aliases, "starý rožmitál", "rozmital", "starý rozmital");
        addAliases(aliases, "kostel povýšení svatého kříže", "povýšení svatého kříže",
                "kostel ve starém rožmitále");
        addAliases(aliases, "varhany", "varhany v kostele");
        addAliases(aliases, "narodil se kristus pán", "narodil se kristus pan");
        addAliases(aliases, "kašpar melichar baltazar", "kašpar melichar a baltazar",
                "kašpar, melichar, baltazar");
        addAliases(aliases, "více než dva tisíce", "více než 2000", "přes 2000", "více jak dva tisíce");
        addAliases(aliases, "třebechovice pod orebem", "trebechovice pod orebem", "třebechovice");
        addAliases(aliases, "třebechovické muzeum betlémů", "muzeum betlémů", "muzeum v třebechovicích");
        addAliases(aliases, "expo 67", "expo", "světová výstava expo 67");
        addAliases(aliases, "1999", "rok 1999");
        addAliases(aliases, "1906", "rok 1906");
        addAliases(aliases, "1505", "rok 1505");
        addAliases(aliases, "1796", "rok 1796");
        addAliases(aliases, "čtyři", "4", "čtyři svíčky", "čtyři adventní neděle");
        addAliases(aliases, "advent", "adventní období");
        addAliases(aliases, "svatá lucie", "lucie");
        return Map.copyOf(aliases);
    }

    private static void addAliases(Map<String, Set<String>> map, String canonical, String... variants) {
        Set<String> normalized = new LinkedHashSet<>();
        for (String variant : variants) normalized.add(normalizeAnswer(variant));
        map.put(normalizeAnswer(canonical), Set.copyOf(normalized));
    }
}
