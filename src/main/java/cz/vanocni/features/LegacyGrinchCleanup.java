package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.logging.Level;

/**
 * Removes NPCs created by old Christmas Features versions. It does not spawn,
 * protect or expose any NPC feature; it only prevents old Grinches from
 * remaining in loaded or newly loaded chunks after the feature was retired.
 */
public final class LegacyGrinchCleanup implements Listener {
    private static final String LEGACY_MOB_ID = "ChristmasGrinch";

    private final ChristmasFeaturesPlugin plugin;
    private final NamespacedKey legacyMarker;
    private boolean mythicWarningLogged;

    public LegacyGrinchCleanup(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        this.legacyMarker = new NamespacedKey(plugin, "grinch_npc");
    }

    public void start() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) removed += cleanChunk(chunk);
        }
        if (removed > 0) {
            plugin.getLogger().info("Bylo odstraněno " + removed
                    + " starých Grinch NPC z načtených částí světa.");
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        cleanChunk(event.getChunk());
    }

    private int cleanChunk(Chunk chunk) {
        int removed = 0;
        for (Entity entity : chunk.getEntities()) {
            if (isMarked(entity) || isLegacyMythicGrinch(entity)) {
                entity.remove();
                removed++;
            }
        }
        return removed;
    }

    private boolean isMarked(Entity entity) {
        return entity.getPersistentDataContainer().has(legacyMarker, PersistentDataType.BYTE);
    }

    private boolean isLegacyMythicGrinch(Entity entity) {
        if (!Bukkit.getPluginManager().isPluginEnabled("MythicMobs")) return false;
        Plugin mythic = Bukkit.getPluginManager().getPlugin("MythicMobs");
        if (mythic == null) return false;

        try {
            ClassLoader loader = mythic.getClass().getClassLoader();
            Class<?> mythicClass = Class.forName("io.lumine.mythic.bukkit.MythicBukkit", true, loader);
            Object instance = mythicClass.getMethod("inst").invoke(null);
            Object helper = mythicClass.getMethod("getAPIHelper").invoke(instance);
            Class<?> helperClass = Class.forName("io.lumine.mythic.bukkit.BukkitAPIHelper", true, loader);
            Method isMob = helperClass.getMethod("isMythicMob", Entity.class);
            Method getActive = helperClass.getMethod("getMythicMobInstance", Entity.class);
            if (!Boolean.TRUE.equals(isMob.invoke(helper, entity))) return false;

            Object activeMob = getActive.invoke(helper, entity);
            if (activeMob == null) return false;
            Method getType = activeMob.getClass().getMethod("getType");
            Object type = getType.invoke(activeMob);
            if (type == null) return false;
            Method internalName = type.getClass().getMethod("getInternalName");
            Object id = internalName.invoke(type);
            return id != null && LEGACY_MOB_ID.equalsIgnoreCase(id.toString().trim());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            if (!mythicWarningLogged) {
                plugin.getLogger().log(Level.WARNING,
                        "Nepodařilo se rozpoznat staré Grinch NPC přes MythicMobs; další kontrola proběhne při načtení chunku.",
                        exception);
                mythicWarningLogged = true;
            }
            return false;
        }
    }
}
