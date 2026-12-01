package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.HeightMap;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

public final class HolidayEventManager implements Listener {
    private final ChristmasFeaturesPlugin plugin;
    private static final Set<Material> UNSAFE_SURFACES = Set.of(
            Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.FIRE, Material.SOUL_FIRE, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE,
            Material.POWDER_SNOW
    );

    private final Random random = new Random();
    private final Map<UUID, Integer> scores = new HashMap<>();
    private final Map<UUID, String> playerNames = new HashMap<>();
    private final Map<UUID, Long> firstScoreOrder = new HashMap<>();
    private long nextScoreOrder;
    private final Set<UUID> eventItems = new HashSet<>();
    private final Queue<ChunkRef> cleanupQueue = new ArrayDeque<>();

    private EventState active;
    private BukkitTask autoTask;
    private BukkitTask endTask;
    private BukkitTask visualTask;
    private BukkitTask cleanupTask;

    public HolidayEventManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    public void startScheduler() {
        cleanupOrphanedLoadedItems();
        scheduleAutoStart();
    }

    private void cleanupOrphanedLoadedItems() {
        cleanupQueue.clear();
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                cleanupQueue.add(new ChunkRef(world.getUID(), chunk.getX(), chunk.getZ()));
            }
        }
        if (cleanupQueue.isEmpty()) return;

        int[] removed = {0};
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // Startup cleanup is deliberately incremental to avoid one large synchronous scan.
            for (int processed = 0; processed < 4 && !cleanupQueue.isEmpty(); processed++) {
                ChunkRef ref = cleanupQueue.poll();
                World world = Bukkit.getWorld(ref.worldId());
                if (world == null || !world.isChunkLoaded(ref.x(), ref.z())) continue;
                removed[0] += removeOrphanedItems(world.getChunkAt(ref.x(), ref.z()));
            }

            if (cleanupQueue.isEmpty()) {
                if (cleanupTask != null) {
                    cleanupTask.cancel();
                    cleanupTask = null;
                }
                if (removed[0] > 0) {
                    plugin.getLogger().info("Bylo odstraněno " + removed[0]
                            + " nepřiřazených vánočních předmětů z načtených chunků.");
                }
            }
        }, 1L, 1L);
    }

    private int removeOrphanedItems(Chunk chunk) {
        int removed = 0;
        for (org.bukkit.entity.Entity entity : chunk.getEntities()) {
            if (!(entity instanceof Item item) || !hasEventToken(item)) continue;
            ItemMeta meta = item.getItemStack().getItemMeta();
            String itemEventId = meta == null ? null : meta.getPersistentDataContainer()
                    .get(plugin.eventItemToken(), PersistentDataType.STRING);
            if (itemEventId != null && (active == null || !itemEventId.equals(active.eventId()))) {
                item.remove();
                removed++;
            }
        }
        return removed;
    }

    /**
     * Cancels all event-owned tasks and silently removes an active event during plugin shutdown.
     */
    public void shutdown() {
        if (autoTask != null) {
            autoTask.cancel();
            autoTask = null;
        }
        if (cleanupTask != null) {
            cleanupTask.cancel();
            cleanupTask = null;
        }
        cleanupQueue.clear();
        if (active != null) {
            finish(null, null, false);
        }
    }

    private boolean hasEventToken(Item item) {
        ItemMeta meta = item.getItemStack().getItemMeta();
        return meta != null && meta.getPersistentDataContainer()
                .has(plugin.eventItemToken(), PersistentDataType.STRING);
    }

    public void scheduleAutoStart() {
        if (autoTask != null) autoTask.cancel();
        if (!plugin.getConfig().getBoolean("events.auto-start.enabled", true)) return;
        long intervalTicks = TaskTiming.autoStartIntervalTicks(
                plugin.getConfig().getLong("events.auto-start.interval-minutes", 90L)
        );
        autoTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (active == null && !Bukkit.getOnlinePlayers().isEmpty()) {
                start(random.nextBoolean() ? "gifts" : "ornaments");
            }
        }, intervalTicks, intervalTicks);
    }

    public boolean start(String requestedType) {
        return startInternal(requestedType, null, null, false);
    }

    /**
     * Starts an event using the normal configuration rules. A configured
     * fixed centre takes precedence over the initiating player's location.
     */
    public boolean start(String requestedType, Location preferredCenter) {
        return startInternal(requestedType, preferredCenter, null, false);
    }

    /**
     * Starts an event around the exact location supplied by an administrator.
     * This deliberately ignores a fixed centre configured for scheduled events.
     */
    public boolean startAt(String requestedType, Location center, Integer requestedCount) {
        if (center == null || center.getWorld() == null) return false;
        return startInternal(requestedType, center, requestedCount, true);
    }

    private boolean startInternal(String requestedType, Location preferredCenter,
                                  Integer requestedCount, boolean forcePreferredCenter) {
        if (active != null) return false;
        String type = requestedType == null ? "" : requestedType.toLowerCase(Locale.ROOT);
        if (!type.equals("gifts") && !type.equals("ornaments")) return false;

        String path = "events." + type;
        boolean fixedCenterConfigured = !forcePreferredCenter
                && plugin.getConfig().contains(path + ".center.x")
                && plugin.getConfig().contains(path + ".center.y")
                && plugin.getConfig().contains(path + ".center.z");
        List<String> winterWorlds = plugin.getConfig().getStringList("winter.worlds");
        String defaultWorld = winterWorlds.isEmpty() ? "world" : winterWorlds.get(0);
        String worldName = plugin.getConfig().getString(path + ".world", defaultWorld);
        World world = preferredCenter != null && preferredCenter.getWorld() != null
                && (forcePreferredCenter || !fixedCenterConfigured)
                ? preferredCenter.getWorld()
                : Bukkit.getWorld(worldName);
        if (world == null) {
            world = winterWorlds.stream().map(Bukkit::getWorld).filter(candidate -> candidate != null)
                    .findFirst().orElseGet(() -> Bukkit.getWorlds().stream().findFirst().orElse(null));
            if (world == null) {
                plugin.getLogger().warning("Vánoční soutěž nelze spustit: server nemá načtený žádný svět.");
                return false;
            }
            plugin.getLogger().warning("Nastavený svět '" + worldName + "' není načten. Soutěž použije svět '"
                    + world.getName() + "'. Oprav events." + type + ".world v config.yml.");
        }

        // Guard against accidental extreme values in server configuration.
        int configuredCount = plugin.getConfig().getInt(path + ".spawn-count", 12);
        int count = Math.min(128, Math.max(1, requestedCount == null ? configuredCount : requestedCount));
        int radius = Math.min(128, Math.max(5, plugin.getConfig().getInt(path + ".radius", 28)));
        int duration = TaskTiming.eventDurationSeconds(
                plugin.getConfig().getInt(path + ".duration-seconds", 300)
        );
        int target = Math.min(count,
                Math.max(1, plugin.getConfig().getInt(path + ".target-score", 5)));
        double minDistance = Math.max(0.0, Math.min(32.0,
                plugin.getConfig().getDouble(path + ".min-distance-between-items",
                        type.equals("gifts") ? 9.0 : 7.0)));
        Location center = forcePreferredCenter && preferredCenter != null
                ? preferredCenter.clone()
                : resolveCenter(world, path, preferredCenter);

        scores.clear();
        playerNames.clear();
        firstScoreOrder.clear();
        nextScoreOrder = 0L;
        eventItems.clear();
        String eventId = UUID.randomUUID().toString();
        long endsAtMillis = System.currentTimeMillis() + duration * 1000L;
        active = new EventState(type, eventId, endsAtMillis, target, world);

        List<Location> spawnLocations = findSafeLocations(world, center, radius, count, minDistance);
        int spawned = 0;
        for (Location location : spawnLocations) {
            ItemStack stack = createEventItem(type, eventId);
            Item item = world.dropItem(location, stack);
            // The spawn position is already aligned to the real collision surface.
            // Disable gravity so the collectible stays on the ground instead of
            // bobbing, drifting or falling after the event starts.
            item.setGravity(false);
            item.setVelocity(new Vector(0, 0, 0));
            item.setPickupDelay(0);
            item.setGlowing(true);
            item.setInvulnerable(true);
            item.setUnlimitedLifetime(true);
            item.setCanMobPickup(false);
            eventItems.add(item.getUniqueId());
            spawned++;
        }

        if (spawned == 0) {
            active = null;
            plugin.getLogger().warning("Vánoční soutěž nebyla zahájena: nepodařilo se najít bezpečné místo pro žádný předmět.");
            return false;
        }
        if (type.equals("gifts") && spawned < count) {
            for (UUID entityId : new HashSet<>(eventItems)) {
                org.bukkit.entity.Entity entity = Bukkit.getEntity(entityId);
                if (entity != null) entity.remove();
            }
            eventItems.clear();
            active = null;
            plugin.getLogger().warning("Hledání dárků nebylo zahájeno: v okolí se nepodařilo najít dost bezpečných míst ("
                    + spawned + " z " + count + "). Zkus otevřenější místo nebo zvětši poloměr hledání.");
            return false;
        }
        if (spawned < target) {
            plugin.getLogger().warning("Soutěž rozmístila pouze " + spawned + " z " + count
                    + " předmětů. Výherní limit byl upraven z " + target + " na " + spawned + ".");
            target = spawned;
            active = new EventState(type, eventId, endsAtMillis, target, world);
        }

        visualTask = Bukkit.getScheduler().runTaskTimer(plugin, this::animateEventItems, 5L, 10L);

        String label = displayName(type);
        RewardCommands.broadcast(plugin, "§b§l✦ VÁNOČNÍ SOUTĚŽ ✦ §f" + label + " právě začíná!");
        RewardCommands.broadcast(plugin, "§7Najdi a posbírej co nejvíce předmětů. Vyhrává první hráč, který získá §e" + target
                + "§7 kusů. Zbývá §b" + TimeFormat.mmss(duration) + "§7.");
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle("§b❄ " + label, "§fHledej dárky po okolí!", 10, 50, 10);
        }

        endTask = Bukkit.getScheduler().runTaskLater(plugin, this::finishByScore, duration * 20L);
        return true;
    }

    private Location resolveCenter(World world, String path, Location preferredCenter) {
        if (plugin.getConfig().contains(path + ".center.x")
                && plugin.getConfig().contains(path + ".center.y")
                && plugin.getConfig().contains(path + ".center.z")) {
            return new Location(world,
                    plugin.getConfig().getDouble(path + ".center.x"),
                    plugin.getConfig().getDouble(path + ".center.y"),
                    plugin.getConfig().getDouble(path + ".center.z"));
        }
        if (preferredCenter != null && preferredCenter.getWorld() == world) {
            return preferredCenter.clone();
        }
        List<Player> players = world.getPlayers();
        if (!players.isEmpty()) {
            return players.get(0).getLocation().clone();
        }
        return world.getSpawnLocation();
    }

    /**
     * Searches every column inside already-loaded chunks around the event centre.
     * Unlike the old 240 random probes, this cannot miss a usable area just
     * because the random samples landed in unloaded chunks or unsuitable terrain.
     * No chunk is force-loaded or generated by this scan.
     */
    private List<Location> findSafeLocations(World world, Location center, int radius,
                                             int desiredCount, double minDistance) {
        List<Location> candidates = new ArrayList<>();
        int centerX = center.getBlockX();
        int centerZ = center.getBlockZ();
        int radiusSquared = radius * radius;
        int minChunkX = (centerX - radius) >> 4;
        int maxChunkX = (centerX + radius) >> 4;
        int minChunkZ = (centerZ - radius) >> 4;
        int maxChunkZ = (centerZ + radius) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) continue;

                int minX = Math.max(centerX - radius, chunkX << 4);
                int maxX = Math.min(centerX + radius, (chunkX << 4) + 15);
                int minZ = Math.max(centerZ - radius, chunkZ << 4);
                int maxZ = Math.min(centerZ + radius, (chunkZ << 4) + 15);

                for (int x = minX; x <= maxX; x++) {
                    int dx = x - centerX;
                    for (int z = minZ; z <= maxZ; z++) {
                        int dz = z - centerZ;
                        if (dx * dx + dz * dz > radiusSquared) continue;

                        int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                        if (y < world.getMinHeight() || y + 2 >= world.getMaxHeight()) continue;

                        org.bukkit.block.Block ground = world.getBlockAt(x, y, z);
                        if (!ground.getType().isSolid() || ground.isLiquid()
                                || UNSAFE_SURFACES.contains(ground.getType())) continue;

                        org.bukkit.block.Block feet = world.getBlockAt(x, y + 1, z);
                        org.bukkit.block.Block head = world.getBlockAt(x, y + 2, z);
                        if (!feet.isPassable() || feet.isLiquid() || UNSAFE_SURFACES.contains(feet.getType())
                                || !head.isPassable() || head.isLiquid()
                                || UNSAFE_SURFACES.contains(head.getType())) continue;

                        // Height maps only identify a candidate column. They do
                        // not give the exact top face of stairs, slabs and other
                        // partial blocks. Trace straight down through the two
                        // clear blocks and use the actual collision hit position.
                        RayTraceResult surfaceHit = world.rayTraceBlocks(
                                new Location(world, x + 0.5, y + 2.9, z + 0.5),
                                new Vector(0, -1, 0),
                                3.0,
                                FluidCollisionMode.NEVER,
                                true
                        );
                        if (surfaceHit == null || !ground.equals(surfaceHit.getHitBlock())) continue;

                        double surfaceY = surfaceHit.getHitPosition().getY();
                        if (!Double.isFinite(surfaceY) || surfaceY < y || surfaceY > y + 1.0001) continue;

                        // Entity Y is its feet position. A tiny clearance avoids
                        // starting the item inside the support block's collision box.
                        candidates.add(new Location(world, x + 0.5, surfaceY + 0.01, z + 0.5));
                    }
                }
            }
        }

        // Randomize positions with equal distance, but prefer safe spots closest
        // to the requested centre. A manual spawn therefore stays around the
        // administrator's current position instead of drifting to the edge.
        Collections.shuffle(candidates, random);
        candidates.sort(Comparator.comparingDouble(location -> location.distanceSquared(center)));
        List<GiftLocationSelector.Candidate> coordinates = candidates.stream()
                .map(location -> new GiftLocationSelector.Candidate(location.getBlockX(), location.getBlockZ()))
                .toList();
        List<Integer> selectedIndices = GiftLocationSelector.selectIndices(coordinates, desiredCount, minDistance);
        return selectedIndices.stream().map(candidates::get).toList();
    }

    private void animateEventItems() {
        if (active == null) return;
        Color accent = active.type().equals("gifts")
                ? Color.fromRGB(255, 95, 105) : Color.fromRGB(115, 220, 255);
        int animated = 0;
        for (UUID entityId : new HashSet<>(eventItems)) {
            if (animated >= 64) break;
            org.bukkit.entity.Entity entity = Bukkit.getEntity(entityId);
            if (!(entity instanceof Item item) || !item.isValid() || item.isDead()) continue;
            Location point = item.getLocation().add(0, 0.28, 0);
            World world = point.getWorld();
            if (world == null) continue;

            world.spawnParticle(Particle.END_ROD, point, 0);
            world.spawnParticle(Particle.DUST, point.getX(), point.getY(), point.getZ(),
                    0, 0, 0, 0, 0, new Particle.DustOptions(accent, 0.9f));
            world.spawnParticle(Particle.SNOWFLAKE, point, 1, 0.08, 0.10, 0.08, 0.005);
            animated++;
        }
    }

    private ItemStack createEventItem(String type, String eventId) {
        Material base = type.equals("gifts") ? Material.PAPER : Material.AMETHYST_SHARD;
        ItemStack stack = new ItemStack(base);
        ItemMeta meta = stack.getItemMeta();
        if (type.equals("gifts")) {
            meta.displayName(RewardCommands.component("§c✦ §fVánoční dárek §c✦"));
            meta.lore(List.of(RewardCommands.component("§7Seber ho a přidej bod do soutěže.")));
            meta.setCustomModelData(12022);
        } else {
            meta.displayName(RewardCommands.component("§b✧ §fVánoční ozdoba §b✧"));
            meta.lore(List.of(RewardCommands.component("§7Seber ji a přidej bod do soutěže.")));
            meta.setCustomModelData(12023);
        }
        meta.getPersistentDataContainer().set(plugin.eventItemToken(), PersistentDataType.STRING, eventId);
        meta.getPersistentDataContainer().set(plugin.eventItemTypeToken(), PersistentDataType.STRING, type);
        // Distinct metadata prevents nearby collectibles from merging into a single stack.
        meta.getPersistentDataContainer().set(plugin.eventItemUniqueToken(), PersistentDataType.STRING,
                UUID.randomUUID().toString());
        stack.setItemMeta(meta);
        return stack;
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        // Also clean orphaned items in chunks that were unloaded during startup cleanup.
        removeOrphanedItems(event.getChunk());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryPickup(InventoryPickupItemEvent event) {
        if (hasEventToken(event.getItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEventItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Item item = event.getItem();
        ItemMeta meta = item.getItemStack().getItemMeta();
        if (meta == null) return;
        String itemEventId = meta.getPersistentDataContainer().get(plugin.eventItemToken(), PersistentDataType.STRING);
        if (itemEventId == null) return;
        if (active == null || !itemEventId.equals(active.eventId())) {
            event.setCancelled(true);
            item.remove();
            eventItems.remove(item.getUniqueId());
            return;
        }

        event.setCancelled(true);
        Location pickupLocation = item.getLocation();
        World pickupWorld = pickupLocation.getWorld();
        if (pickupWorld != null) {
            pickupWorld.spawnParticle(Particle.FIREWORK, pickupLocation, 1, 0.12, 0.18, 0.12, 0.01);
            pickupWorld.spawnParticle(Particle.SNOWFLAKE, pickupLocation, 10, 0.28, 0.28, 0.28, 0.02);
            pickupWorld.spawnParticle(Particle.END_ROD, pickupLocation, 5, 0.20, 0.22, 0.20, 0.01);
        }
        item.remove();
        eventItems.remove(item.getUniqueId());
        UUID playerId = player.getUniqueId();
        int score = scores.merge(playerId, 1, Integer::sum);
        if (!firstScoreOrder.containsKey(playerId)) {
            firstScoreOrder.put(playerId, nextScoreOrder++);
        }
        playerNames.put(playerId, player.getName());
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.65f, 1.5f);
        player.sendActionBar(RewardCommands.component("§b✦ " + displayName(active.type()) + " §8| §f"
                + score + "/" + active.targetScore() + " §8| §7Zbývá dárků: §f" + eventItems.size()));
        RewardCommands.broadcast(plugin, "§b[ Vánoční soutěž ] §f" + player.getName() + " §7našel předmět! (§e" + score
                + "§7/" + active.targetScore() + "§7) • Zbývá: §b" + eventItems.size());

        if (score >= active.targetScore()) {
            finishWithWinner(player.getUniqueId(), player.getName(), score);
        } else if (eventItems.isEmpty()) {
            finishByScore();
        }
    }

    public void finishByScore() {
        if (active == null) return;
        List<UUID> ranking = EventRanking.rank(scores, firstScoreOrder);
        if (ranking.isEmpty()) {
            finish("§7Soutěž skončila, ale nikdo nenašel žádný předmět.", null, false);
            return;
        }
        UUID first = ranking.get(0);
        finishWithWinner(first, playerNames.getOrDefault(first, "hráč"), scores.get(first));
    }

    private void finishWithWinner(UUID uuid, String name, int score) {
        if (active == null) return;
        String type = active.type();
        String trailEffect = plugin.getConfig().getString("cosmetics.events." + type + ".trailstudio-effect", "");
        if (trailEffect != null && !trailEffect.isBlank()) plugin.trailStudio().grant(uuid, trailEffect);
        List<String> commands = plugin.getConfig().getStringList("cosmetics.events." + type + ".first-place-commands");
        RewardCommands.dispatch(plugin, commands, name, uuid.toString(), Map.of(
                "event", type,
                "score", Integer.toString(score),
                "rank", "1"));
        finish("§a§l" + name + " vyhrál vánoční soutěž! §7Získal " + score + " bodů.", uuid, true);
    }

    public void stop(String reason, boolean announce) {
        if (active == null) return;
        finish(announce ? reason : null, null, announce);
    }

    /**
     * Removes the active gift hunt, or any leftover gift entities in loaded chunks.
     * Other event types, such as ornaments, are left untouched.
     *
     * @return number of gifts removed
     */
    public int hideGifts() {
        if (active != null && "gifts".equals(active.type())) {
            int removed = eventItems.size();
            finish(null, null, false);
            return removed;
        }

        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                for (org.bukkit.entity.Entity entity : chunk.getEntities()) {
                    if (!(entity instanceof Item item)) continue;
                    ItemMeta meta = item.getItemStack().getItemMeta();
                    if (meta == null) continue;
                    String type = meta.getPersistentDataContainer().get(
                            plugin.eventItemTypeToken(), PersistentDataType.STRING);
                    if (!"gifts".equals(type)) continue;
                    item.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    public int activeItemCount() {
        return eventItems.size();
    }

    private void finish(String message, UUID winner, boolean announce) {
        if (active == null) return;
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        if (visualTask != null) {
            visualTask.cancel();
            visualTask = null;
        }
        for (UUID entityId : new HashSet<>(eventItems)) {
            org.bukkit.entity.Entity entity = Bukkit.getEntity(entityId);
            if (entity != null) entity.remove();
        }
        eventItems.clear();
        scores.clear();
        playerNames.clear();
        firstScoreOrder.clear();
        nextScoreOrder = 0L;
        active = null;
        if (announce && message != null) RewardCommands.broadcast(plugin, "§b§l✦ VÁNOČNÍ SOUTĚŽ ✦ §f" + message);
        else if (message != null && !message.isBlank()) RewardCommands.broadcast(plugin, "§7" + message);
    }

    public boolean isActive() {
        return active != null;
    }

    public String hudType() {
        return active == null ? "" : displayName(active.type());
    }

    public String hudScore(Player player) {
        if (active == null) return "";
        return scores.getOrDefault(player.getUniqueId(), 0) + "/" + active.targetScore();
    }

    public long remainingSeconds() {
        if (active == null) return 0L;
        return Math.max(0L, (active.endsAtMillis() - System.currentTimeMillis() + 999L) / 1000L);
    }

    public World activeWorld() {
        return active == null ? null : active.world();
    }

    private String displayName(String type) {
        return type.equals("gifts") ? "Hledání dárků" : "Hledání ozdob";
    }

    private record ChunkRef(UUID worldId, int x, int z) { }

    private record EventState(String type, String eventId, long endsAtMillis, int targetScore, World world) { }
}
