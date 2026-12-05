package cz.vanocni.features;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.plugin.Plugin;
import io.papermc.paper.event.player.AsyncChatEvent;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Compatibility bridge for ChatGames 1.4.x and ExcellentCrates 6.x.
 *
 * ChatGames compares answers literally. This listener only rewrites a message
 * when its normalized text exactly matches the currently active game's answer.
 * The reward resolver only dispatches a give command for an already existing
 * ExcellentCrates key; it never creates or edits key definitions.
 */
public final class ChristmasChatGamesBridge implements Listener {
    private static final String CHAT_GAMES_PLUGIN = "ChatGames";
    private static final String CRATES_PLUGIN = "ExcellentCrates";
    private static final Pattern LEGACY_COLOR = Pattern.compile("(?i)[&§][0-9A-FK-ORX]");
    private static final Pattern MINI_MESSAGE_TAG = Pattern.compile("<[^>]*>");
    private static final Pattern SAFE_KEY_ID = Pattern.compile("[\\p{L}0-9][\\p{L}0-9_-]{0,63}");
    private static final Map<String, Set<String>> ANSWER_ALIASES = createAnswerAliases();

    private final ChristmasFeaturesPlugin plugin;
    private volatile Plugin cachedChatGamesPlugin;
    private volatile String cachedCorrectAnswer;
    private volatile boolean chatGamesWarningLogged;
    private volatile boolean keyWarningLogged;
    private org.bukkit.scheduler.BukkitTask answerRefreshTask;

    public ChristmasChatGamesBridge(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Plugin chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        if (chatGames != null && chatGames.isEnabled()) {
            cachedChatGamesPlugin = chatGames;
            installChristmasTrivia();
        }
        answerRefreshTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            String answer = activeCorrectAnswer();
            cachedCorrectAnswer = answer == null || answer.isBlank() ? null : answer;
        }, 1L, 2L);
    }

    public void shutdown() {
        if (answerRefreshTask != null) answerRefreshTask.cancel();
        answerRefreshTask = null;
        cachedCorrectAnswer = null;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSpigotChat(AsyncPlayerChatEvent event) {
        String canonical = matchingCanonicalAnswer(event.getMessage());
        if (canonical != null) event.setMessage(canonical);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPaperChat(AsyncChatEvent event) {
        String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
        String canonical = matchingCanonicalAnswer(plain);
        if (canonical != null) event.message(Component.text(canonical));
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (CHAT_GAMES_PLUGIN.equalsIgnoreCase(event.getPlugin().getName())) {
            cachedChatGamesPlugin = event.getPlugin();
            chatGamesWarningLogged = false;
            installChristmasTrivia();
            plugin.getLogger().info("ChatGames bylo nalezeno; česká vánoční soutěž je připravena.");
        }
    }

    /**
     * Rebuild the managed trivia game and scheduler after /vanoce reload.
     * This keeps config.yml as the single source of truth for questions and rewards.
     */
    public void refresh() {
        Plugin chatGames = cachedChatGamesPlugin;
        if (chatGames == null || !chatGames.isEnabled()) {
            chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
        }
        if (chatGames == null || !chatGames.isEnabled()) {
            cachedCorrectAnswer = null;
            plugin.getLogger().info("ChatGames není načten; vánoční otázky budou synchronizovány při jeho zapnutí.");
            return;
        }

        cachedChatGamesPlugin = chatGames;
        chatGamesWarningLogged = false;
        keyWarningLogged = false;
        installChristmasTrivia();
        String answer = activeCorrectAnswer();
        cachedCorrectAnswer = answer == null || answer.isBlank() ? null : answer;
    }

    private String matchingCanonicalAnswer(String message) {
        String expected = cachedCorrectAnswer;
        if (expected == null || expected.isBlank()) return null;
        return isAcceptedAnswer(message, expected) ? expected : null;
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

    static String diamondKeyGiveCommand(String playerName, String keyId, int amount) {
        if (playerName == null || !playerName.matches("[A-Za-z0-9_]{1,16}")) {
            throw new IllegalArgumentException("Neplatné jméno hráče pro příkaz ExcellentCrates.");
        }
        if (keyId == null || !SAFE_KEY_ID.matcher(keyId.toLowerCase(Locale.ROOT)).matches()) {
            throw new IllegalArgumentException("Neplatné ID klíče ExcellentCrates.");
        }
        int safeAmount = Math.max(1, Math.min(5, amount));
        return "cratekey give " + playerName + " " + keyId + " " + safeAmount;
    }

    static String readActiveCorrectAnswer(Object chatGamesPlugin) throws ReflectiveOperationException {
        Field coreField = findField(chatGamesPlugin.getClass(), "core");
        coreField.setAccessible(true);
        Object core = coreField.get(chatGamesPlugin);
        if (core == null) return null;

        Object gameManager = core.getClass().getMethod("gameManager").invoke(core);
        if (gameManager == null) return null;
        Object activeGame = gameManager.getClass().getMethod("getActiveGame").invoke(gameManager);
        if (activeGame == null) return null;

        Object result = activeGame.getClass().getMethod("getCorrectAnswer").invoke(activeGame);
        if (result instanceof Optional<?> optional && optional.isPresent()) {
            Object answer = optional.get();
            return answer instanceof String value ? value : null;
        }
        return result instanceof String value ? value : null;
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(type.getName() + "." + name);
    }

    static boolean isAcceptedAnswer(String raw, String expected) {
        String normalized = normalizeAnswer(raw);
        String canonical = normalizeAnswer(expected);
        if (canonical.isEmpty()) return false;
        return normalized.equals(canonical)
                || ANSWER_ALIASES.getOrDefault(canonical, Set.of()).contains(normalized);
    }

    private static Map<String, Set<String>> createAnswerAliases() {
        Map<String, Set<String>> aliases = new LinkedHashMap<>();
        aliases.put(normalizeAnswer("svatá barbora"), Set.of(normalizeAnswer("barbora")));
        aliases.put(normalizeAnswer("26. prosince"), Set.of(
                normalizeAnswer("26 prosince"), normalizeAnswer("dvacátého šestého prosince")));
        aliases.put(normalizeAnswer("cesta do světa"), Set.of(
                normalizeAnswer("do světa"), normalizeAnswer("cestování")));
        aliases.put(normalizeAnswer("zůstane doma"), Set.of(
                normalizeAnswer("zůstává doma"), normalizeAnswer("zůstat doma")));
        aliases.put(normalizeAnswer("zdraví a štěstí"), Set.of(
                normalizeAnswer("zdraví"), normalizeAnswer("šťastný rok")));
        aliases.put(normalizeAnswer("rybí šupina"), Set.of(
                normalizeAnswer("šupina"), normalizeAnswer("kapří šupina")));
        aliases.put(normalizeAnswer("sudý počet"), Set.of(
                normalizeAnswer("sudý"), normalizeAnswer("sudý počet lidí")));
        aliases.put(normalizeAnswer("pro nečekaného hosta"), Set.of(
                normalizeAnswer("pro hosta"), normalizeAnswer("pro pocestného")));
        aliases.put(normalizeAnswer("vstávat od stolu"), Set.of(
                normalizeAnswer("vstát od stolu"), normalizeAnswer("odcházet od stolu"),
                normalizeAnswer("odejít od stolu")));
        aliases.put(normalizeAnswer("zlaté prasátko"), Set.of(
                normalizeAnswer("zlaté prase")));
        aliases.put(normalizeAnswer("házení střevícem"), Set.of(
                normalizeAnswer("házení botou"), normalizeAnswer("hod střevícem")));
        aliases.put(normalizeAnswer("ke dveřím"), Set.of(
                normalizeAnswer("špičkou ke dveřím"), normalizeAnswer("špička ke dveřím")));
        aliases.put(normalizeAnswer("vánoční kuba"), Set.of(
                normalizeAnswer("kuba"), normalizeAnswer("černý kuba")));
        aliases.put(normalizeAnswer("sušené houby"), Set.of(
                normalizeAnswer("houby"), normalizeAnswer("sušené hřiby")));
        aliases.put(normalizeAnswer("štědrovečerní půst"), Set.of(
                normalizeAnswer("půst"), normalizeAnswer("vánoční půst")));
        aliases.put(normalizeAnswer("česká mše vánoční"), Set.of(
                normalizeAnswer("missa pastoralis bohemica"), normalizeAnswer("hej mistře")));
        aliases.put(normalizeAnswer("jakub jan ryba"), Set.of(
                normalizeAnswer("jakub ryba"), normalizeAnswer("jan jakub ryba"),
                normalizeAnswer("ryba")));
        aliases.put(normalizeAnswer("starý rožmitál"), Set.of(
                normalizeAnswer("rozmital"), normalizeAnswer("starý rozmital")));
        aliases.put(normalizeAnswer("kostel povýšení svatého kříže"), Set.of(
                normalizeAnswer("povýšení svatého kříže"), normalizeAnswer("kostel ve starém rožmitále")));
        aliases.put(normalizeAnswer("varhany"), Set.of(
                normalizeAnswer("varhany v kostele")));
        aliases.put(normalizeAnswer("narodil se kristus pán"), Set.of(
                normalizeAnswer("narodil se kristus pan")));
        aliases.put(normalizeAnswer("kašpar melichar baltazar"), Set.of(
                normalizeAnswer("kašpar melichar a baltazar"),
                normalizeAnswer("kašpar, melichar, baltazar")));
        aliases.put(normalizeAnswer("více než dva tisíce"), Set.of(
                normalizeAnswer("více než 2000"), normalizeAnswer("přes 2000"),
                normalizeAnswer("více jak dva tisíce")));
        aliases.put(normalizeAnswer("třebechovice pod orebem"), Set.of(
                normalizeAnswer("trebechovice pod orebem"), normalizeAnswer("třebechovice")));
        aliases.put(normalizeAnswer("třebechovické muzeum betlémů"), Set.of(
                normalizeAnswer("muzeum betlémů"), normalizeAnswer("muzeum v třebechovicích")));
        aliases.put(normalizeAnswer("expo 67"), Set.of(
                normalizeAnswer("expo"), normalizeAnswer("světová výstava expo 67")));
        aliases.put(normalizeAnswer("1999"), Set.of(
                normalizeAnswer("rok 1999")));
        aliases.put(normalizeAnswer("1906"), Set.of(
                normalizeAnswer("rok 1906")));
        aliases.put(normalizeAnswer("1505"), Set.of(
                normalizeAnswer("rok 1505")));
        aliases.put(normalizeAnswer("1796"), Set.of(
                normalizeAnswer("rok 1796")));
        aliases.put(normalizeAnswer("čtyři"), Set.of(
                normalizeAnswer("4"), normalizeAnswer("čtyři svíčky"),
                normalizeAnswer("čtyři adventní neděle")));
        aliases.put(normalizeAnswer("advent"), Set.of(
                normalizeAnswer("adventní období")));
        aliases.put(normalizeAnswer("svatá lucie"), Set.of(
                normalizeAnswer("lucie")));
        return Map.copyOf(aliases);
    }

    /**
     * Case-, diacritic-, Unicode-composition- and whitespace-insensitive
     * normalization. Surrounding punctuation is ignored; internal characters
     * must still match.
     */
    static String normalizeAnswer(String raw) {
        if (raw == null || raw.isBlank()) return "";
        String decomposed = Normalizer.normalize(raw, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder normalized = new StringBuilder(decomposed.length());
        boolean previousWhitespace = true;

        for (int offset = 0; offset < decomposed.length();) {
            int codePoint = decomposed.codePointAt(offset);
            offset += Character.charCount(codePoint);

            int type = Character.getType(codePoint);
            if (type == Character.NON_SPACING_MARK
                    || type == Character.COMBINING_SPACING_MARK
                    || type == Character.ENCLOSING_MARK) {
                continue;
            }

            boolean punctuation = type == Character.CONNECTOR_PUNCTUATION
                    || type == Character.DASH_PUNCTUATION
                    || type == Character.START_PUNCTUATION
                    || type == Character.END_PUNCTUATION
                    || type == Character.INITIAL_QUOTE_PUNCTUATION
                    || type == Character.FINAL_QUOTE_PUNCTUATION
                    || type == Character.OTHER_PUNCTUATION;
            if (Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) || punctuation) {
                if (!previousWhitespace) normalized.append(' ');
                previousWhitespace = true;
            } else {
                normalized.appendCodePoint(codePoint);
                previousWhitespace = false;
            }
        }

        return normalized.toString().strip();
    }

    /**
     * Resolves one unique existing key by its configured visible name.
     * Returning empty on zero or multiple matches avoids awarding a guessed key.
     */
    static Optional<String> findUniqueKeyId(Map<String, String> keyNames, String targetName) {
        if (keyNames == null || keyNames.isEmpty() || targetName == null || targetName.isBlank()) {
            return Optional.empty();
        }
        String expected = normalizeKeyName(targetName);
        List<String> matches = new ArrayList<>();
        for (Map.Entry<String, String> entry : keyNames.entrySet()) {
            String id = entry.getKey();
            if (id == null || !SAFE_KEY_ID.matcher(id.toLowerCase(Locale.ROOT)).matches()) continue;
            if (expected.equals(normalizeKeyName(entry.getValue()))) matches.add(id.toLowerCase(Locale.ROOT));
        }
        return matches.size() == 1 ? Optional.of(matches.get(0)) : Optional.empty();
    }

    private static String normalizeKeyName(String name) {
        if (name == null) return "";
        String clean = MINI_MESSAGE_TAG.matcher(name).replaceAll("");
        clean = clean.replaceAll("(?i)&#[0-9a-f]{6}", "");
        clean = LEGACY_COLOR.matcher(clean).replaceAll("");
        return clean.replace('§', ' ').replace('&', ' ').replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }

    public boolean giveDiamondKey(Player player) {
        if (player == null || !player.isOnline()) return false;
        if (!Bukkit.getPluginManager().isPluginEnabled(CRATES_PLUGIN)) {
            warnKeyOnce("ExcellentCrates není načten. Diamond Key nebyl vydán.");
            RewardCommands.send(plugin, player, "§cOdměnu nelze vydat: ExcellentCrates není načtený.");
            return false;
        }

        String targetName = plugin.getConfig().getString("integrations.chatgames.diamond-key-name", "Diamond Key");
        if (targetName == null || targetName.isBlank()) targetName = "Diamond Key";
        String explicitId = plugin.getConfig().getString("integrations.chatgames.diamond-key-id", "").trim();
        Optional<String> keyId = resolveExistingKeyId(targetName, explicitId);
        if (keyId.isEmpty()) {
            warnKeyOnce("Existující ExcellentCrates klíč '" + targetName
                    + "' nebyl nalezen jednoznačně. Žádný nový klíč nebyl vytvořen a odměna nebyla vydána.");
            RewardCommands.send(plugin, player, "§cDiamond Key nebyl nalezen v ExcellentCrates/keys. Správce musí ověřit jeho název nebo ID; jiný klíč nebyl vydán.");
            return false;
        }

        int amount = Math.max(1, Math.min(5,
                plugin.getConfig().getInt("integrations.chatgames.diamond-key-amount", 1)));
        String command = diamondKeyGiveCommand(player.getName(), keyId.get(), amount);
        boolean dispatched = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        if (!dispatched) {
            plugin.getLogger().warning("ExcellentCrates nepřijal příkaz pro existující Diamond Key: " + command);
            RewardCommands.send(plugin, player, "§cExcellentCrates odmítl vydat Diamond Key. Kontaktuj správce.");
            return false;
        }

        RewardCommands.send(plugin, player, "§aZa správnou odpověď získáváš §f" + amount + "× Diamond Key§a!");
        return true;
    }

    private Optional<String> resolveExistingKeyId(String displayName, String explicitId) {
        File pluginFolder = plugin.getDataFolder().getParentFile();
        File keysFolder = new File(new File(pluginFolder, CRATES_PLUGIN), "keys");
        if (!keysFolder.isDirectory()) return Optional.empty();

        Map<String, String> keys = new LinkedHashMap<>();
        try (var paths = Files.walk(keysFolder.toPath())) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".yml"))
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        String id = fileName.substring(0, fileName.length() - 4).toLowerCase(Locale.ROOT);
                        YamlConfiguration keyConfig = YamlConfiguration.loadConfiguration(path.toFile());
                        String name = keyConfig.getString("Name", id);
                        keys.put(id, name);
                    });
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Nelze přečíst existující klíče ExcellentCrates z " + keysFolder.getPath() + ".", exception);
            return Optional.empty();
        }

        if (explicitId != null && !explicitId.isBlank()) {
            String id = explicitId.toLowerCase(Locale.ROOT);
            String actualName = keys.get(id);
            if (actualName == null || !normalizeKeyName(displayName).equals(normalizeKeyName(actualName))
                    || !SAFE_KEY_ID.matcher(id).matches()) {
                return Optional.empty();
            }
            return Optional.of(id);
        }

        return findUniqueKeyId(keys, displayName);
    }

    private void installChristmasTrivia() {
        if (!plugin.getConfig().getBoolean("integrations.chatgames.enabled", true)) {
            plugin.getLogger().info("Vánoční ChatGames integrace je vypnutá v config.yml.");
            return;
        }

        applyChatGamesSchedulerSettings();

        List<List<String>> questions = parseQuestions(
                plugin.getConfig().getMapList("integrations.chatgames.questions"));
        if (questions.isEmpty()) {
            plugin.getLogger().warning("Vánoční ChatGames nemá žádné platné otázky v config.yml; trivia.yml nebyla přepsána.");
            return;
        }

        List<String> rewards = plugin.getConfig()
                .getStringList("integrations.chatgames.reward-commands")
                .stream()
                .filter(command -> command != null && !command.isBlank())
                .toList();
        if (rewards.isEmpty()) {
            plugin.getLogger().warning("Vánoční ChatGames nemá nastavené reward-commands; trivia.yml nebyla přepsána.");
            return;
        }

        File gamesFolder = new File(cachedChatGamesPlugin.getDataFolder(), "games");
        if (!gamesFolder.exists() && !gamesFolder.mkdirs()) {
            plugin.getLogger().warning("Nelze vytvořit složku ChatGames/games; česká vánoční hra nebyla nainstalována.");
            return;
        }
        File gameFile = new File(gamesFolder, "trivia.yml");
        if (gameFile.isFile()) {
            YamlConfiguration existing = YamlConfiguration.loadConfiguration(gameFile);
            if (!"ChristmasFeatures".equals(existing.getString("managed-by", ""))) {
                String backupSuffix = System.currentTimeMillis() + "-" + Long.toHexString(System.nanoTime());
                File backup = new File(gamesFolder,
                        "trivia.yml.pre-christmasfeatures-" + backupSuffix + ".bak");
                try {
                    Files.copy(gameFile.toPath(), backup.toPath());
                    plugin.getLogger().info("Původní ChatGames trivia.yml byla zazálohována jako "
                            + backup.getName() + ".");
                } catch (IOException exception) {
                    plugin.getLogger().log(Level.SEVERE,
                            "Původní ChatGames trivia.yml se nepodařilo zazálohovat. Vánoční otázky nebyly nasazeny.",
                            exception);
                    return;
                }
            }
        }

        int timeout = Math.max(10, Math.min(600,
                plugin.getConfig().getInt("integrations.chatgames.answer-timeout-seconds", 60)));
        YamlConfiguration game = new YamlConfiguration();
        game.set("managed-by", "ChristmasFeatures");
        game.set("name", "trivia");
        game.set("display-name", plugin.getConfig().getString(
                "integrations.chatgames.messages.display-name",
                "<gradient:#F2142B:#D4AF37:#0F7B3A><bold>České Vánoce</bold></gradient>"));
        game.set("timeout", timeout);
        game.set("reward-commands", rewards);
        game.set("messages.start", plugin.getConfig().getString(
                "integrations.chatgames.messages.start", "{question}"));
        game.set("messages.win", plugin.getConfig().getString(
                "integrations.chatgames.messages.win", "<green>{player} vyhrál/a!"));
        game.set("messages.timeout", plugin.getConfig().getString(
                "integrations.chatgames.messages.timeout", "<red>Čas vypršel. Odpověď: {answer}"));
        game.set("questions", questions);
        try {
            game.save(gameFile);
            boolean reloaded = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames reload");
            if (!reloaded) {
                plugin.getLogger().warning("ChatGames nepřijal příkaz reload. Po ručním /chatgames reload se načte hra České Vánoce.");
            }
            plugin.getLogger().info("ChatGames: hra České Vánoce byla nastavena (" + questions.size()
                    + " otázek, timeout " + timeout + " s, " + rewards.size() + " odměn).");
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Nelze uložit ChatGames/games/trivia.yml.", exception);
        }
    }

    /**
     * Synchronize only the documented ChatGames scheduler keys. Other ChatGames
     * settings are preserved, and the original file is backed up once.
     */
    private void applyChatGamesSchedulerSettings() {
        File settingsFile = new File(cachedChatGamesPlugin.getDataFolder(), "config.yml");
        if (!settingsFile.isFile()) {
            plugin.getLogger().warning("ChatGames/config.yml nebyl nalezen; interval automatických kol nebyl změněn.");
            return;
        }

        YamlConfiguration settings = new YamlConfiguration();
        settings.options().parseComments(true);
        try {
            settings.load(settingsFile);
        } catch (IOException | InvalidConfigurationException exception) {
            plugin.getLogger().log(Level.SEVERE,
                    "ChatGames/config.yml je neplatný; plánovač nebyl změněn a soubor zůstal zachován.",
                    exception);
            return;
        }

        int timeout = Math.max(10, Math.min(600,
                plugin.getConfig().getInt("integrations.chatgames.answer-timeout-seconds", 60)));
        int requestedInterval = Math.max(10, Math.min(86400,
                plugin.getConfig().getInt("integrations.chatgames.game-interval-seconds", 300)));
        int interval = Math.max(requestedInterval, timeout + 10);
        if (interval != requestedInterval) {
            plugin.getLogger().warning("ChatGames interval byl zvýšen na " + interval
                    + " s, protože musí být delší než čas na odpověď (" + timeout + " s).");
        }
        int minimumPlayers = Math.max(0, Math.min(200,
                plugin.getConfig().getInt("integrations.chatgames.minimum-players", 1)));

        settings.set("game-interval", interval);
        settings.set("minimum-players", minimumPlayers);
        settings.set("automatic-games",
                plugin.getConfig().getBoolean("integrations.chatgames.automatic-games", true));

        File backup = new File(settingsFile.getParentFile(), "config.yml.pre-christmasfeatures.bak");
        try {
            if (!backup.exists()) {
                Files.copy(settingsFile.toPath(), backup.toPath());
            }
            AtomicYamlFile.save(settings, settingsFile);
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE,
                    "Nepodařilo se bezpečně uložit nastavení plánovače ChatGames; původní soubor je zachován.",
                    exception);
            return;
        }
        plugin.getLogger().info("ChatGames plánovač: interval " + interval + " s, minimum hráčů "
                + minimumPlayers + ", automatická kola "
                + settings.getBoolean("automatic-games") + ".");
    }

    static List<List<String>> parseQuestions(List<Map<?, ?>> entries) {
        if (entries == null || entries.isEmpty()) return List.of();
        List<List<String>> questions = new ArrayList<>();
        for (Map<?, ?> entry : entries) {
            if (entry == null) continue;
            Object question = entry.get("question");
            Object answer = entry.get("answer");
            if (question instanceof String questionText && !questionText.isBlank()
                    && answer instanceof String answerText && !answerText.isBlank()) {
                questions.add(List.of(questionText, answerText));
            }
        }
        return List.copyOf(questions);
    }

    static List<Map<String, String>> defaultQuestionConfig() {
        return christmasQuestions().stream()
                .map(pair -> Map.of("question", pair.get(0), "answer", pair.get(1)))
                .toList();
    }

    static List<List<String>> christmasQuestions() {
        return List.of(
                List.of("<yellow>Která světice má svátek 4. prosince a podle tradice se v tento den řežou třešňové větvičky?</yellow>", "svatá barbora"),
                List.of("<yellow>Jak se nazývají třešňové větvičky řezané na svatou Barboru?</yellow>", "barborky"),
                List.of("<yellow>Co podle pověry znamená, když barborka vykvete do Štědrého dne?</yellow>", "svatba v příštím roce"),
                List.of("<yellow>Na který den připadá svátek svatého Štěpána?</yellow>", "26. prosince"),
                List.of("<yellow>Jak se nazývá vánoční věštba s polovinami skořápek vlašských ořechů a malými svíčkami?</yellow>", "pouštění lodiček"),
                List.of("<yellow>Co podle tradice znamená, když ořechová lodička dopluje do středu nádoby?</yellow>", "cesta do světa"),
                List.of("<yellow>Co podle jedné z výkladových tradic znamená lodička, která zůstane u kraje nádoby?</yellow>", "zůstane doma"),
                List.of("<yellow>Co podle lidové tradice předpovídá hvězdička z jadřince po rozkrojení jablka napříč?</yellow>", "zdraví a štěstí"),
                List.of("<yellow>Co se podle české štědrovečerní tradice vkládá pod talíř pro přivolání peněz?</yellow>", "rybí šupina"),
                List.of("<yellow>Jaký počet osob měl podle jedné štědrovečerní pověry sedět u stolu?</yellow>", "sudý počet"),
                List.of("<yellow>Pro koho se podle tradice prostírá u štědrovečerního stolu talíř navíc?</yellow>", "pro nečekaného hosta"),
                List.of("<yellow>Co se podle staré štědrovečerní tradice nesmělo během večeře dělat?</yellow>", "vstávat od stolu"),
                List.of("<yellow>Jaké zvíře měl podle známé české vánoční pověry spatřit ten, kdo vydržel celý Štědrý den půst?</yellow>", "zlaté prasátko"),
                List.of("<yellow>Jak se nazývá věštění budoucnosti z roztaveného kovu nalitého do vody?</yellow>", "lití olova"),
                List.of("<yellow>Jak se nazývá zvyk, při němž svobodná dívka na Štědrý den hází střevícem přes hlavu?</yellow>", "házení střevícem"),
                List.of("<yellow>Kam má podle tradice ukazovat špička hozeného střevíce, aby se dívka do roka vdala?</yellow>", "ke dveřím"),
                List.of("<yellow>Jak se nazývá tradiční české vánoční pečivo z kynutého těsta pletené do copů?</yellow>", "vánočka"),
                List.of("<yellow>Jak se jmenuje staročeský vánoční pokrm připravovaný z krup, hub a česneku?</yellow>", "vánoční kuba"),
                List.of("<yellow>Jaký druh hub se obvykle používá do tradičního vánočního kuby?</yellow>", "sušené houby"),
                List.of("<yellow>Jak se nazývá půst dodržovaný podle tradice až do štědrovečerní večeře?</yellow>", "štědrovečerní půst"),
                List.of("<yellow>Jaký druh ryby se stal nejběžnější součástí české štědrovečerní večeře?</yellow>", "kapr"),
                List.of("<yellow>Jak se jmenuje česká mše Jakuba Jana Ryby známá pod zvoláním Hej, mistře?</yellow>", "česká mše vánoční"),
                List.of("<yellow>Kdo složil Českou mši vánoční?</yellow>", "jakub jan ryba"),
                List.of("<yellow>Ve kterém roce byla poprvé provedena Česká mše vánoční Jakuba Jana Ryby?</yellow>", "1796"),
                List.of("<yellow>V jaké části Rožmitálu pod Třemšínem zazněla podle tradice poprvé Rybova Česká mše vánoční?</yellow>", "starý rožmitál"),
                List.of("<yellow>Ve kterém kostele ve Starém Rožmitále měla být poprvé provedena Rybova Česká mše vánoční?</yellow>", "kostel povýšení svatého kříže"),
                List.of("<yellow>Na jaký hudební nástroj hrál Jakub Jan Ryba v rožmitálském kostele jako regenschori?</yellow>", "varhany"),
                List.of("<yellow>Jaká česká koleda je známá latinským incipitem En virgo parit filium?</yellow>", "narodil se kristus pán"),
                List.of("<yellow>Ve kterém roce byl ve Franusově kancionálu zaznamenán notový incipit koledy Narodil se Kristus Pán?</yellow>", "1505"),
                List.of("<yellow>Jak se jmenuje kancionál z Hradce Králové, v němž je roku 1505 doložen incipit koledy Narodil se Kristus Pán?</yellow>", "franusův kancionál"),
                List.of("<yellow>Jak se nazývá tradiční česká betlémská hra s postavami pastýřů a narozením Ježíše?</yellow>", "živý betlém"),
                List.of("<yellow>S kterým lidovým řezbářem je nejčastěji spojován Třebechovický Proboštův betlém?</yellow>", "josef probošt"),
                List.of("<yellow>S kým Josef Probošt na betlému spolupracoval kromě Josefa Frimla?</yellow>", "josef kapucián"),
                List.of("<yellow>Kdo vytvořil mechanismus Třebechovického Proboštova betléma?</yellow>", "josef friml"),
                List.of("<yellow>Ve kterém roce byl Třebechovický Proboštův betlém poprvé vystaven?</yellow>", "1906"),
                List.of("<yellow>Ve kterém městě byl Třebechovický Proboštův betlém poprvé vystaven?</yellow>", "chrast"),
                List.of("<yellow>V kterém roce byl Třebechovický Proboštův betlém prohlášen národní kulturní památkou?</yellow>", "1999"),
                List.of("<yellow>Ve kterém městě sídlí muzeum, které uchovává Proboštův betlém?</yellow>", "třebechovice pod orebem"),
                List.of("<yellow>Jak se jmenuje instituce, která spravuje Třebechovický Proboštův betlém?</yellow>", "třebechovické muzeum betlémů"),
                List.of("<yellow>Jak se jmenovala světová výstava v Montrealu, na níž betlém zaznamenal velký úspěch?</yellow>", "expo 67"),
                List.of("<yellow>Kolik vyřezávaných dílů obsahuje Třebechovický Proboštův betlém přibližně?</yellow>", "více než dva tisíce"),
                List.of("<yellow>Na který den připadá svátek Tří králů?</yellow>", "6. ledna"),
                List.of("<yellow>Jaká tři jména tradičně nesou Tři králové?</yellow>", "kašpar melichar baltazar"),
                List.of("<yellow>Jak se nazývá tradiční koleda, při níž koledníci píší křídou na dveře nápis K+M+B?</yellow>", "tříkrálová koleda"),
                List.of("<yellow>Co znamenají písmena C+M+B v tradičním liturgickém výkladu nápisu na dveřích?</yellow>", "christus mansionem benedicat"),
                List.of("<yellow>Jaká světice má svátek 13. prosince?</yellow>", "svatá lucie"),
                List.of("<yellow>Jak zní známá pranostika spojená se svátkem svaté Lucie?</yellow>", "lucie noci upije ale dne nepřidá"),
                List.of("<yellow>Kolik svíček mívá tradiční adventní věnec?</yellow>", "čtyři"),
                List.of("<yellow>Kolik nedělí zahrnuje adventní období?</yellow>", "čtyři"),
                List.of("<yellow>Jak se nazývá období čtyř neděl před Vánocemi?</yellow>", "advent")
        );
    }

    private void warnKeyOnce(String message) {
        if (keyWarningLogged) return;
        plugin.getLogger().warning(message);
        keyWarningLogged = true;
    }
}
