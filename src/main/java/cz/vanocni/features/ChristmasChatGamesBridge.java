package cz.vanocni.features;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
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

    private String matchingCanonicalAnswer(String message) {
        String expected = cachedCorrectAnswer;
        if (expected == null || expected.isBlank()) return null;
        return normalizeAnswer(message).equals(normalizeAnswer(expected)) ? expected : null;
    }

    private String activeCorrectAnswer() {
        Plugin chatGames = cachedChatGamesPlugin;
        if (chatGames == null || !chatGames.isEnabled()) {
            chatGames = Bukkit.getPluginManager().getPlugin(CHAT_GAMES_PLUGIN);
            if (chatGames == null || !chatGames.isEnabled()) return null;
            cachedChatGamesPlugin = chatGames;
        }

        try {
            Field coreField = findField(chatGames.getClass(), "core");
            coreField.setAccessible(true);
            Object core = coreField.get(chatGames);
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

            if (Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint)) {
                if (!previousWhitespace) normalized.append(' ');
                previousWhitespace = true;
            } else {
                normalized.appendCodePoint(codePoint);
                previousWhitespace = false;
            }
        }

        return normalized.toString().strip()
                .replaceAll("^[\\p{Punct}]+|[\\p{Punct}]+$", "")
                .strip();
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
        String command = "crate key give " + player.getName() + " " + keyId.get() + " " + amount;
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
        if (!Bukkit.getPluginManager().isPluginEnabled(CRATES_PLUGIN)) {
            warnKeyOnce("ExcellentCrates není načten. Vánoční ChatGames hra zůstane pozastavená, dokud nebude dostupný existující Diamond Key.");
            return;
        }
        String targetName = plugin.getConfig().getString("integrations.chatgames.diamond-key-name", "Diamond Key");
        if (targetName == null || targetName.isBlank()) targetName = "Diamond Key";
        String explicitId = plugin.getConfig().getString("integrations.chatgames.diamond-key-id", "").trim();
        Optional<String> keyId = resolveExistingKeyId(targetName, explicitId);
        if (keyId.isEmpty()) {
            warnKeyOnce("Existující Diamond Key nebyl nalezen jednoznačně. Vánoční ChatGames hra nebyla vytvořena; žádný nový klíč se nevytváří.");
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
                File backup = new File(gamesFolder, "trivia.yml.pre-christmasfeatures.bak");
                if (!backup.isFile()) {
                    try {
                        Files.copy(gameFile.toPath(), backup.toPath());
                        plugin.getLogger().info("Původní ChatGames trivia.yml byla zazálohována jako " + backup.getName() + ".");
                    } catch (IOException exception) {
                        plugin.getLogger().log(Level.SEVERE, "Původní ChatGames trivia.yml se nepodařilo zazálohovat. Vánoční otázky nebyly nasazeny.", exception);
                        return;
                    }
                }
            }
        }
        YamlConfiguration game = new YamlConfiguration();
        game.set("managed-by", "ChristmasFeatures");
        game.set("name", "trivia");
        game.set("display-name", "<gradient:#F2142B:#D4AF37:#0F7B3A><bold>České Vánoce</bold></gradient>");
        game.set("timeout", 60);
        game.set("reward-commands", List.of("crate key give {player} " + keyId.get() + " 1"));
        game.set("messages.start", "\n<gradient:#F2142B:#D4AF37:#0F7B3A><bold>VÁNOČNÍ ZNALOSTNÍ VÝZVA</bold></gradient>\n<gray>Jen opravdový znalec českých Vánoc zná odpověď.</gray>\n\n{question}");
        game.set("messages.win", "\n<green><bold>✦ Správně!</bold></green> <white>{player}</white> zvládl/a vánoční otázku.\n<gold>Odměna: 1× Diamond Key</gold>");
        game.set("messages.timeout", "\n<red>Čas vypršel.</red> <gray>Správná odpověď: <white>{answer}</white></gray>");
        game.set("questions", christmasQuestions());
        try {
            game.save(gameFile);
            boolean reloaded = Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames reload");
            if (!reloaded) {
                plugin.getLogger().warning("ChatGames nepřijal příkaz reload. Po ručním /chatgames reload se načte hra České Vánoce.");
            }
            plugin.getLogger().info("ChatGames: hra České Vánoce byla nastavena s existujícím Diamond Key (ID: " + keyId.get() + ").");
        } catch (IOException exception) {
            plugin.getLogger().log(Level.SEVERE, "Nelze uložit ChatGames/games/trivia.yml.", exception);
        }
    }

    private List<List<String>> christmasQuestions() {
        return List.of(
                List.of("<yellow>Který světec má svátek 4. prosince a podle tradice se toho dne řežou větvičky třešně?</yellow>", "svatá barbora"),
                List.of("<yellow>Jak se nazývá obchůzka dívek s ozdobenými větvičkami, která se v některých regionech konala na svatou Barboru?</yellow>", "barborky"),
                List.of("<yellow>Na který den připadá svátek svatého Štěpána?</yellow>", "26. prosince"),
                List.of("<yellow>Jak se nazývá tradiční česká vánoční věštba, při níž se pouštějí skořápky se svíčkami po vodě?</yellow>", "pouštění lodiček"),
                List.of("<yellow>Co podle lidové tradice předpovídá rozkrojené jablko s hvězdičkou z jadřince?</yellow>", "zdraví"),
                List.of("<yellow>Co se podle české štědrovečerní tradice vkládá pod talíř jako symbol hojnosti?</yellow>", "rybí šupina"),
                List.of("<yellow>Jak se jmenuje postava, která v české tradici obdarovává děti na Mikuláše spolu s čertem?</yellow>", "anděl"),
                List.of("<yellow>Který český světec je spojován s tradicí mikulášské nadílky 5. prosince?</yellow>", "svatý mikuláš"),
                List.of("<yellow>Jak se nazývá zvyk, při němž svobodná dívka na Štědrý den hází střevícem přes hlavu?</yellow>", "házení střevícem"),
                List.of("<yellow>Kam má podle tradice ukazovat špička hozeného střevíce, aby se dívka v příštím roce vdala?</yellow>", "ke dveřím"),
                List.of("<yellow>Jak se nazývá tradiční pečivo ve tvaru spleteného copu, které se peče na Vánoce?</yellow>", "vánočka"),
                List.of("<yellow>Kolik pramenů má klasická vánočka v nejčastěji uváděném tradičním pletení?</yellow>", "devět"),
                List.of("<yellow>Jak se jmenuje staročeský vánoční pokrm z krup, hub a česneku?</yellow>", "kuba"),
                List.of("<yellow>Jaká houba se tradičně používá do vánočního kuby?</yellow>", "sušené houby"),
                List.of("<yellow>Jak se nazývá půst, který se podle tradice drží do štědrovečerní večeře?</yellow>", "štědrovečerní půst"),
                List.of("<yellow>Jaké zvíře má podle známé české vánoční pověry spatřit ten, kdo vydrží celý Štědrý den půst?</yellow>", "zlaté prasátko"),
                List.of("<yellow>Jak se jmenuje česká mše, jejíž původní název je Missa pastoralis bohemica?</yellow>", "česká mše vánoční"),
                List.of("<yellow>Kdo je autorem České mše vánoční známé jako Hej mistře?</yellow>", "jakub jan ryba"),
                List.of("<yellow>Ve kterém roce byla poprvé provedena Česká mše vánoční Jakuba Jana Ryby?</yellow>", "1796"),
                List.of("<yellow>Ve kterém městě působil Jakub Jan Ryba jako učitel a varhaník, když složil svou slavnou mši?</yellow>", "rožmitál pod třemšínem"),
                List.of("<yellow>Jak se jmenuje česká koleda začínající slovy „Narodil se Kristus Pán“ v nejstarším známém zápisu z 15. století?</yellow>", "narodil se kristus pán"),
                List.of("<yellow>Jak se nazývá tradiční betlémská hra, která dramatizuje narození Ježíše a příchod pastýřů?</yellow>", "živý betlém"),
                List.of("<yellow>Kdo je autorem známého Proboštova betléma vystaveného v Třebechovicích pod Orebem?</yellow>", "josef probošt"),
                List.of("<yellow>Jak se jmenuje muzeum, které uchovává Proboštův betlém?</yellow>", "třebechovické muzeum betlémů"),
                List.of("<yellow>Jak se podle české tradice nazývá období dvanácti dnů mezi Vánocemi a Třemi králi?</yellow>", "vánoční dvanáctidenní"),
                List.of("<yellow>Na který den připadá svátek Tří králů?</yellow>", "6. ledna"),
                List.of("<yellow>Jaká tři jména tradičně nesou Tři králové?</yellow>", "kašpar melichar baltazar"),
                List.of("<yellow>Jak se jmenuje tradiční koleda, při níž koledníci píší křídou na dveře nápis K+M+B?</yellow>", "tříkrálová koleda"),
                List.of("<yellow>Co v původním liturgickém výkladu znamenají písmena C+M+B, která se někdy zapisují místo K+M+B?</yellow>", "christus mansionem benedicat"),
                List.of("<yellow>Jak se nazývá věštění budoucnosti z roztaveného kovu nalitého do vody?</yellow>", "lití olova"),
                List.of("<yellow>Který den se podle lidové tradice nemělo na Štědrý den vstávat od stolu před ostatními?</yellow>", "štědrý den"),
                List.of("<yellow>Proč se podle tradičního zvyku prostírá u štědrovečerního stolu jeden talíř navíc?</yellow>", "pro nečekaného hosta"),
                List.of("<yellow>Jak se nazývá tradiční česká vánoční píseň, jejíž refrén obsahuje „štědrej večer nastal“?</yellow>", "štědrej večer nastal"),
                List.of("<yellow>Jaký druh ryby se stal nejběžnější součástí české štědrovečerní večeře až v novější době?</yellow>", "kapr"),
                List.of("<yellow>Jak se jmenuje tradiční sladké pečivo z kynutého těsta, které se v některých regionech připravuje na svátek svaté Lucie?</yellow>", "lucky"),
                List.of("<yellow>Která světice má svátek 13. prosince a je spojena s pranostikou o nejdelší noci?</yellow>", "svatá lucie")
        );
    }

    private void warnKeyOnce(String message) {
        if (keyWarningLogged) return;
        plugin.getLogger().warning(message);
        keyWarningLogged = true;
    }
}
