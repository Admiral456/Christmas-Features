package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Optional BetterHud integration. BetterHud API classes are loaded reflectively
 * only after BetterHud has been detected, so the plugin remains optional.
 */
public final class BetterHudBridge {
    private final ChristmasFeaturesPlugin plugin;
    private BukkitTask refreshTask;
    private Method refreshMethod;
    private Method clearMethod;
    private boolean available;

    public BetterHudBridge(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        Plugin betterHud = Bukkit.getPluginManager().getPlugin("BetterHud");
        if (betterHud == null || !betterHud.isEnabled()) {
            plugin.getLogger().info("BetterHud nebyl nalezen; použije se náhradní vánoční HUD.");
            return;
        }

        try {
            Path dataFolder = betterHud.getDataFolder().toPath();
            installVersionedFiles(dataFolder);
            ensureDefaultHud(dataFolder.resolve("config.yml"));

            Class<?> apiBridge = Class.forName(
                    "cz.vanocni.features.BetterHudApiBridge", true, plugin.getClass().getClassLoader());

            // BetterHud loads configuration during its own enable phase. Our versioned
            // files are added after that, so reload before registering custom placeholders.
            Method reloadMethod = apiBridge.getMethod("reload");
            Object reloadResult = reloadMethod.invoke(null);
            if (!Boolean.TRUE.equals(reloadResult)) {
                throw new IllegalStateException("BetterHud API did not confirm a successful reload.");
            }

            Method registerMethod = apiBridge.getMethod("register", ChristmasFeaturesPlugin.class);
            refreshMethod = apiBridge.getMethod("refresh", ChristmasFeaturesPlugin.class);
            clearMethod = apiBridge.getMethod("clear");

            // Register after reload so placeholders are attached to the live manager.
            registerMethod.invoke(null, plugin);
            available = true;
            refreshNow();
            refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshNow, 1L, 20L);
            plugin.getLogger().info("BetterHud integrace v2 je aktivní; HUD a vánoční proměnné byly načteny.");
        } catch (Throwable error) {
            available = false;
            refreshMethod = null;
            clearMethod = null;
            plugin.getLogger().log(java.util.logging.Level.WARNING,
                    "BetterHud integraci se nepodařilo inicializovat; použije se náhradní HUD.", error);
        }
    }

    private void installVersionedFiles(Path dataFolder) throws IOException {
        // Versioned filenames let us upgrade the integration without overwriting
        // administrator customizations or leaving players stuck on an old layout.
        copyIfMissing("betterhud/v2/texts/christmas-font-v2.yml",
                dataFolder.resolve("texts/christmas-font-v2.yml"));
        copyIfMissing("betterhud/v2/layouts/christmas-layout-v2.yml",
                dataFolder.resolve("layouts/christmas-layout-v2.yml"));
        copyIfMissing("betterhud/v2/huds/christmas-hud-v2.yml",
                dataFolder.resolve("huds/christmas-hud-v2.yml"));
    }

    private void copyIfMissing(String resource, Path target) throws IOException {
        if (Files.exists(target)) return;
        Files.createDirectories(target.getParent());
        try (InputStream input = plugin.getResource(resource)) {
            if (input == null) throw new IOException("Chybí zabalený resource: " + resource);
            Files.copy(input, target);
        }
    }

    private void ensureDefaultHud(Path configPath) throws IOException {
        if (!Files.isRegularFile(configPath)) {
            throw new IOException("BetterHud config.yml nebyl nalezen; nelze bezpečně aktivovat vánoční HUD.");
        }

        String original = Files.readString(configPath, StandardCharsets.UTF_8);
        validateBetterHudYaml(original, configPath);

        String updated = BetterHudConfigMigration.migrateDefaultHud(original);
        if (updated.equals(original)) {
            return;
        }
        validateBetterHudYaml(updated, configPath);

        String suffix = System.currentTimeMillis() + "-" + Long.toHexString(System.nanoTime());
        Path backup = configPath.resolveSibling(configPath.getFileName() + ".christmasfeatures-" + suffix + ".bak");
        Files.copy(configPath, backup);

        Path temporary = Files.createTempFile(
                configPath.getParent(),
                configPath.getFileName() + ".",
                ".tmp"
        );
        try {
            Files.writeString(
                    temporary,
                    updated,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );
            try {
                Files.move(temporary, configPath, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
            plugin.getLogger().info("BetterHud config.yml byla rozšířena pouze o vánoční HUD. Původní soubor: "
                    + backup.getFileName());
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void validateBetterHudYaml(String yaml, Path source) throws IOException {
        try {
            new YamlConfiguration().loadFromString(yaml);
        } catch (InvalidConfigurationException exception) {
            throw new IOException("BetterHud YAML je neplatný (" + source.getFileName()
                    + "); konfigurace nebyla změněna.", exception);
        }
    }

    private void refreshNow() {
        if (!available || refreshMethod == null) return;
        try {
            refreshMethod.invoke(null, plugin);
        } catch (ReflectiveOperationException error) {
            plugin.getLogger().warning("Nepodařilo se aktualizovat vánoční BetterHud proměnné: " + error.getMessage());
        }
    }

    public boolean isAvailable() {
        return available;
    }

    public void shutdown() {
        if (refreshTask != null) refreshTask.cancel();
        if (available && clearMethod != null) {
            try {
                clearMethod.invoke(null);
            } catch (ReflectiveOperationException error) {
                plugin.getLogger().fine("BetterHud snapshot cleanup failed: " + error.getMessage());
            }
        }
        available = false;
    }
}
