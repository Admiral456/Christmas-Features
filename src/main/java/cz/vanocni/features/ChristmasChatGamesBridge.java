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
import org.bukkit.event.player.AsyncChatEvent;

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
    private static final Pattern SAFE_KEY_ID = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    private final ChristmasFeaturesPlugin plugin;
    private volatile Plugin cachedChatGamesPlugin;
    private volatile boolean chatGamesWarningLogged;
    private volatile boolean keyWarningLogged;

    public ChristmasChatGamesBridge(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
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
            plugin.getLogger().info("ChatGames bylo nalezeno; aktivní vánoční odpovědi se kontrolují i bez diakritických rozdílů a přebytečných mezer.");
        }
    }

    private String matchingCanonicalAnswer(String message) {
        String expected = activeCorrectAnswer();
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
        return clean.replace('§', ' ').replace('&', ' ').replaceAll("\\s+", " ").strip();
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

    private void warnKeyOnce(String message) {
        if (keyWarningLogged) return;
        plugin.getLogger().warning(message);
        keyWarningLogged = true;
    }
}
