package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Files;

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

            // Register custom placeholders before BetterHud parses the HUD files.
            // Otherwise the config parser reports "placeholder not found" and skips
            // the Christmas HUD even though the placeholders are added later.
            Method registerMethod = apiBridge.getMethod("register", ChristmasFeaturesPlugin.class);
            refreshMethod = apiBridge.getMethod("refresh", ChristmasFeaturesPlugin.class);
            clearMethod = apiBridge.getMethod("clear");
            registerMethod.invoke(null, plugin);

            Method reloadMethod = apiBridge.getMethod("reload");
            Object reloadResult = reloadMethod.invoke(null);
            if (!Boolean.TRUE.equals(reloadResult)) {
                throw new IllegalStateException("BetterHud API did not confirm a successful reload.");
            }

            available = true;
            refreshNow();
            if (!available) return;
            refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshNow, 1L, 20L);
            plugin.getLogger().info("BetterHud integrace v2 je aktivní; HUD a vánoční proměnné byly načteny.");
        } catch (IOException | ReflectiveOperationException | LinkageError | RuntimeException error) {
            failIntegration("BetterHud integraci se nepodařilo inicializovat; použije se náhradní HUD.", error);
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
        Path backup = BetterHudConfigUpdater.update(configPath);
        if (backup != null) {
            plugin.getLogger().info("BetterHud config.yml byla rozšířena pouze o vánoční HUD. "
                    + "Původní soubor je zálohován jako " + backup.getFileName() + ".");
        }
    }

    private void refreshNow() {
        if (!available || refreshMethod == null) return;
        try {
            refreshMethod.invoke(null, plugin);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            failIntegration("Aktualizace BetterHud selhala; přepínám na náhradní HUD.", error);
        }
    }

    private void failIntegration(String message, Throwable error) {
        available = false;
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        try {
            if (clearMethod != null) clearMethod.invoke(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException cleanupError) {
            plugin.getLogger().fine("BetterHud snapshot cleanup failed: " + cleanupError.getMessage());
        }
        refreshMethod = null;
        clearMethod = null;
        plugin.getLogger().log(java.util.logging.Level.WARNING, message, error);
        if (plugin.hud() != null) plugin.hud().refresh();
    }

    public boolean isAvailable() {
        return available;
    }

    public void shutdown() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        if (clearMethod != null) {
            try {
                clearMethod.invoke(null);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
                plugin.getLogger().fine("BetterHud snapshot cleanup failed: " + error.getMessage());
            }
        }
        available = false;
        refreshMethod = null;
        clearMethod = null;
    }
}
