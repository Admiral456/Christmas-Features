package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Removes ItemDisplay gifts created by older Christmas Features releases.
 * Gift spawning is now handled entirely by the separate gift plugin.
 */
public final class WorldGiftCleanup implements Listener {
    private final NamespacedKey marker;

    public WorldGiftCleanup(ChristmasFeaturesPlugin plugin) {
        this.marker = new NamespacedKey(plugin, "world_gift");
    }

    public void start() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                removed += removeLegacyDisplays(chunk);
            }
        }
        if (removed > 0) {
            Bukkit.getLogger().info("[ChristmasFeatures] Odstraněno starých dárkových entit: " + removed);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        removeLegacyDisplays(event.getChunk());
    }

    private int removeLegacyDisplays(Chunk chunk) {
        int removed = 0;
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof ItemDisplay
                    && entity.getPersistentDataContainer().has(marker, PersistentDataType.BYTE)) {
                entity.remove();
                removed++;
            }
        }
        return removed;
    }
}
