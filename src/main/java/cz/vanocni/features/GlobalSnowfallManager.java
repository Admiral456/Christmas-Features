package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Trvalé vizuální sněžení nezávislé na biomech a externích správcích zimy.
 * Vločky se zobrazují pouze v okolí online hráčů a nemění terén ani počasí.
 */
public final class GlobalSnowfallManager {
    private final ChristmasFeaturesPlugin plugin;
    private BukkitTask task;

    public GlobalSnowfallManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        refresh();
    }

    /** Bezpečně obnoví interval i hustotu vloček podle aktuální konfigurace. */
    public void refresh() {
        stop();
        if (!isEnabled()) return;

        long interval = Math.max(2L, Math.min(40L,
                plugin.getConfig().getLong("snowfall.interval-ticks", 4L)));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::spawnSnowfall, 1L, interval);
        plugin.getLogger().info("Trvalé sněžení je zapnuté pro všechny světy a biomy.");
    }

    public boolean isEnabled() {
        return plugin.getConfig().getBoolean("snowfall.enabled", true);
    }

    private void spawnSnowfall() {
        if (!isEnabled()) {
            stop();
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

    public void shutdown() {
        stop();
    }

    private void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }
}
