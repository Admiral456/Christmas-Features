package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Globální vizuální sněžení a zimní počasí.
 *
 * Vločky se zobrazují pouze v Overworldu a jen v okolí online hráčů.
 * V Overworldu se současně vynucuje počasí bez bouřky; všechny biomy jsou
 * samostatným správcem převáděny na zasněžené pláně.
 * Původní počasí se ukládá na disk, aby šlo bezpečně obnovit i po pádu serveru.
 */
public final class GlobalSnowfallManager implements Listener {
    private static final int FORCED_WEATHER_DURATION = 1_000_000;
    private static final long WEATHER_REFRESH_TICKS = 1_200L;

    private final ChristmasFeaturesPlugin plugin;
    private final File weatherBackupFile;
    private final Map<UUID, WeatherState> originalWeather = new LinkedHashMap<>();
    private BukkitTask particleTask;
    private BukkitTask weatherTask;
    private boolean backupLoaded;

    public GlobalSnowfallManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        this.weatherBackupFile = new File(plugin.getDataFolder(), "snowfall-weather.yml");
    }

    public void start() {
        loadWeatherBackup();
        refresh();
    }

    /** Bezpečně obnoví interval, hustotu vloček a počasí podle aktuální konfigurace. */
    public void refresh() {
        stopTasks();
        if (!isEnabled()) {
            restoreWeather();
            return;
        }

        forceWeather();
        long interval = Math.max(2L, Math.min(40L,
                plugin.getConfig().getLong("snowfall.interval-ticks", 4L)));
        particleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::spawnSnowfall, 1L, interval);
        weatherTask = Bukkit.getScheduler().runTaskTimer(plugin, this::forceWeather,
                WEATHER_REFRESH_TICKS, WEATHER_REFRESH_TICKS);
        plugin.getLogger().info("Trvalé sněžení je zapnuté ve všech světech Overworldu.");
        plugin.getLogger().info("Zimní počasí je vynuceno ve všech světech Overworldu.");
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("snowfall.enabled", true);
    }

    private void spawnSnowfall() {
        if (!isEnabled()) {
            stopTasks();
            return;
        }

        int particleCount = Math.max(0, Math.min(24,
                plugin.getConfig().getInt("snowfall.particles-per-player", 16)));
        if (particleCount == 0) return;

        double radius = Math.max(2.0, Math.min(32.0,
                plugin.getConfig().getDouble("snowfall.radius", 10.0)));
        double height = Math.max(3.0, Math.min(16.0,
                plugin.getConfig().getDouble("snowfall.height", 7.0)));
        boolean outdoorOnly = plugin.getConfig().getBoolean("snowfall.outdoor-only", true);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;

            World world = player.getWorld();
            if (!WinterManager.isOverworldEnvironment(world.getEnvironment())) continue;
            Location feet = player.getLocation();
            if (outdoorOnly
                    && world.getHighestBlockYAt(feet.getBlockX(), feet.getBlockZ()) > feet.getBlockY() + 1) {
                continue;
            }

            Location snowfallCenter = feet.clone().add(0.0, height, 0.0);
            world.spawnParticle(
                    Particle.SNOWFLAKE,
                    snowfallCenter,
                    particleCount,
                    radius / 2.0,
                    2.0,
                    radius / 2.0,
                    0.015
            );
        }
    }

    /** Vynucuje počasí ve všech běžných světech, které nespravuje zimní integrace. */
    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        World world = event.getWorld();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!plugin.isEnabled()) return;
            if (!isEnabled()) {
                restoreWorldIfPresent(world);
            } else {
                forceWeather();
            }
        });
    }

    private void forceWeather() {
        if (!isEnabled()) return;

        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;

            if (isWeatherManagedByWinter(world)) {
                restoreWorldIfPresent(world);
                continue;
            }

            UUID worldId = world.getUID();
            if (!originalWeather.containsKey(worldId)) {
                originalWeather.put(worldId, WeatherState.capture(world));
                saveWeatherBackup();
            }

            if (!world.hasStorm()) world.setStorm(true);
            if (world.isThundering()) world.setThundering(false);
            if (world.getWeatherDuration() < WEATHER_REFRESH_TICKS * 2) {
                world.setWeatherDuration(FORCED_WEATHER_DURATION);
            }
            if (world.getThunderDuration() < WEATHER_REFRESH_TICKS * 2) {
                world.setThunderDuration(FORCED_WEATHER_DURATION);
            }
        }
    }

    private boolean isWeatherManagedByWinter(World world) {
        if (!plugin.getConfig().getBoolean("winter.enabled", true)) return false;

        boolean externalManager = plugin.winter() != null && plugin.winter().isManagedExternally();
        if (!externalManager && !plugin.getConfig().getBoolean("winter.force-snow-weather", true)) {
            return false;
        }

        return WinterManager.isOverworldEnvironment(world.getEnvironment())
                && isConfiguredWinterWorld(world.getName(),
                plugin.getConfig().getStringList("winter.worlds"), true);
    }

    static boolean isConfiguredWinterWorld(String worldName, List<String> configuredWorlds,
                                           boolean normalEnvironment) {
        if (worldName == null) return false;
        if (configuredWorlds == null || configuredWorlds.isEmpty()) return normalEnvironment;
        return configuredWorlds.stream().anyMatch(name -> name != null && name.equalsIgnoreCase(worldName));
    }

    public void shutdown() {
        stopTasks();
        restoreWeather();
    }

    private void stopTasks() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        if (weatherTask != null) {
            weatherTask.cancel();
            weatherTask = null;
        }
    }

    private void loadWeatherBackup() {
        if (backupLoaded) return;
        backupLoaded = true;
        if (!weatherBackupFile.isFile()) return;

        YamlConfiguration data = new YamlConfiguration();
        try {
            data.load(weatherBackupFile);
        } catch (IOException | InvalidConfigurationException exception) {
            File backup = new File(weatherBackupFile.getParentFile(),
                    weatherBackupFile.getName() + ".corrupt-" + System.currentTimeMillis() + ".bak");
            boolean moved = weatherBackupFile.renameTo(backup);
            plugin.getLogger().severe("Zálohu původního počasí se nepodařilo načíst: "
                    + exception.getMessage() + (moved ? ". Poškozený soubor byl uložen jako " + backup.getName() : ". Původní soubor zůstal zachován."));
            return;
        }

        ConfigurationSection worlds = data.getConfigurationSection("worlds");
        if (worlds == null) return;

        for (String id : worlds.getKeys(false)) {
            try {
                ConfigurationSection state = worlds.getConfigurationSection(id);
                if (state == null) continue;
                UUID worldId = UUID.fromString(id);
                originalWeather.put(worldId, new WeatherState(
                        state.getBoolean("storm"),
                        state.getBoolean("thundering"),
                        state.getInt("weather-duration"),
                        state.getInt("thunder-duration"),
                        state.getLong("captured-at")
                ));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning("Neplatné UUID světa v záloze počasí: " + id);
            }
        }
    }

    private void saveWeatherBackup() {
        if (originalWeather.isEmpty()) {
            if (weatherBackupFile.exists() && !weatherBackupFile.delete()) {
                plugin.getLogger().warning("Nepodařilo se odstranit prázdnou zálohu snowfall-weather.yml.");
            }
            return;
        }

        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, WeatherState> entry : originalWeather.entrySet()) {
            String path = "worlds." + entry.getKey() + ".";
            WeatherState state = entry.getValue();
            data.set(path + "storm", state.storm());
            data.set(path + "thundering", state.thundering());
            data.set(path + "weather-duration", state.weatherDuration());
            data.set(path + "thunder-duration", state.thunderDuration());
            data.set(path + "captured-at", state.capturedAtMillis());
        }

        try {
            File parent = weatherBackupFile.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new IOException("Nelze vytvořit složku pluginu.");
            }
            data.save(weatherBackupFile);
        } catch (IOException exception) {
            plugin.getLogger().severe("Nepodařilo se uložit zálohu původního počasí: " + exception.getMessage());
        }
    }

    private void restoreWorldIfPresent(World world) {
        WeatherState state = originalWeather.remove(world.getUID());
        if (state == null) return;
        restoreWeather(world, state);
        saveWeatherBackup();
    }

    private void restoreWeather() {
        for (Map.Entry<UUID, WeatherState> entry : new ArrayList<>(originalWeather.entrySet())) {
            World world = Bukkit.getWorld(entry.getKey());
            if (world == null) continue;
            restoreWeather(world, entry.getValue());
            originalWeather.remove(entry.getKey());
        }
        saveWeatherBackup();
    }

    private void restoreWeather(World world, WeatherState state) {
        long elapsedTicks = Math.max(0L, (System.currentTimeMillis() - state.capturedAtMillis()) / 50L);
        int weatherDuration = (int) Math.max(0L, state.weatherDuration() - elapsedTicks);
        int thunderDuration = (int) Math.max(0L, state.thunderDuration() - elapsedTicks);
        world.setStorm(state.storm());
        world.setThundering(state.storm() && state.thundering());
        world.setWeatherDuration(weatherDuration);
        world.setThunderDuration(thunderDuration);
    }

    private record WeatherState(boolean storm, boolean thundering, int weatherDuration,
                                int thunderDuration, long capturedAtMillis) {
        private static WeatherState capture(World world) {
            return new WeatherState(world.hasStorm(), world.isThundering(),
                    world.getWeatherDuration(), world.getThunderDuration(), System.currentTimeMillis());
        }
    }
}
