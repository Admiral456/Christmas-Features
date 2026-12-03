package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class WorldGiftManager implements Listener {
    private static final Set<Material> UNSAFE = Set.of(
            Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.FIRE, Material.SOUL_FIRE, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE,
            Material.POWDER_SNOW
    );

    private final ChristmasFeaturesPlugin plugin;
    private final org.bukkit.NamespacedKey marker;
    private final org.bukkit.NamespacedKey created;
    private final org.bukkit.NamespacedKey chunkAttempted;
    private final org.bukkit.NamespacedKey itemVersion;
    private final ChristmasGiftBridge christmasGiftBridge;
    private final Random random = new Random();
    private final Map<UUID, ItemDisplay> gifts = new HashMap<>();
    private final Set<String> warned = new HashSet<>();
    private BukkitTask spawnTask;
    private BukkitTask collectTask;
    private BukkitTask cleanupTask;

    public WorldGiftManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        marker = new org.bukkit.NamespacedKey(plugin, "world_gift");
        created = new org.bukkit.NamespacedKey(plugin, "world_gift_created_at");
        chunkAttempted = new org.bukkit.NamespacedKey(plugin, "world_gift_spawn_attempted");
        itemVersion = new org.bukkit.NamespacedKey(plugin, "world_gift_item_version");
        christmasGiftBridge = new ChristmasGiftBridge(plugin);
    }

    public void start() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                scanChunk(chunk);
                attemptChunkSpawn(chunk);
            }
        }
        collectTask = Bukkit.getScheduler().runTaskTimer(plugin, this::collectNearby, 10L, 5L);
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, this::cleanupExpired, 1200L, 1200L);
        refresh();
    }

    public void refresh() {
        if (spawnTask != null) spawnTask.cancel();
        spawnTask = null;
        if (!plugin.getConfig().getBoolean("gifts.enabled", true)) return;
        // Chunks which were deferred because a world reached its active-gift cap
        // are checked again later. A chunk is otherwise rolled only once.
        spawnTask = Bukkit.getScheduler().runTaskTimer(plugin, this::processLoadedChunks, 200L, 1200L);
        if (!isChristmasGiftAvailable()) {
            plugin.getLogger().warning("ChristmasGift není načten. Náhodné dárky se začnou objevovat až po jeho zapnutí.");
        } else {
            plugin.getLogger().info("Náhodné dárky jsou aktivní: 5% šance při prvním načtení chunku.");
        }
    }

    public void shutdown() {
        if (spawnTask != null) spawnTask.cancel();
        if (collectTask != null) collectTask.cancel();
        if (cleanupTask != null) cleanupTask.cancel();
        gifts.clear();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        scanChunk(event.getChunk());
        attemptChunkSpawn(event.getChunk());
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (!"ChristmasGift".equalsIgnoreCase(event.getPlugin().getName())) return;
        Bukkit.getScheduler().runTask(plugin, this::processLoadedChunks);
        plugin.getLogger().info("ChristmasGift bylo načteno; propojení dárků je aktivní.");
    }

    private void scanChunk(Chunk chunk) {
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof ItemDisplay display && isGift(display)) {
                if (isExpired(display)) {
                    display.remove();
                    continue;
                }

                Byte version = display.getPersistentDataContainer()
                        .get(itemVersion, PersistentDataType.BYTE);
                if (version == null || version != 2) {
                    // Upgrade legacy placeholders once. The replacement is created
                    // by ChristmasGift itself, not reconstructed by this plugin.
                    Player recipient = nearestPlayer(chunk.getWorld(), display.getLocation());
                    ItemStack authenticGift = recipient == null
                            ? null : christmasGiftBridge.createGift(recipient);
                    if (authenticGift == null) continue;
                    display.setItemStack(authenticGift);
                    display.getPersistentDataContainer().set(
                            itemVersion, PersistentDataType.BYTE, (byte) 2
                    );
                }
                gifts.put(display.getUniqueId(), display);
            } else if (entity instanceof Item item && isLegacyGift(item)) {
                item.remove();
            }
        }
    }

    private boolean isGift(ItemDisplay display) {
        return display.getPersistentDataContainer().has(marker, PersistentDataType.BYTE);
    }

    private boolean isLegacyGift(Item item) {
        ItemMeta meta = item.getItemStack().getItemMeta();
        return meta != null && meta.getPersistentDataContainer()
                .has(plugin.eventItemToken(), PersistentDataType.STRING);
    }

    public int spawnNear(Player player, int requested) {
        if (player == null || !player.isOnline() || !isChristmasGiftAvailable()) return 0;
        int count = Math.max(1, Math.min(40, requested));
        int maxPerWorld = Math.max(1, Math.min(128,
                plugin.getConfig().getInt("gifts.max-active-per-world", 24)));
        int spawned = 0;

        for (int i = 0; i < count && countInWorld(player.getWorld()) < maxPerWorld; i++) {
            for (int attempt = 0; attempt < 64; attempt++) {
                Location spot = randomLocation(player);
                if (spot == null || tooClose(spot)) continue;

                ItemStack authenticGift = christmasGiftBridge.createGift(player);
                if (authenticGift == null) break;
                if (spawnGift(spot, authenticGift)) {
                    spawned++;
                } else {
                    player.getInventory().addItem(authenticGift);
                }
                break;
            }
        }
        return spawned;
    }

    public int removeLoadedGifts() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                for (Entity entity : chunk.getEntities()) {
                    if (entity instanceof ItemDisplay display && isGift(display)) {
                        gifts.remove(display.getUniqueId());
                        display.remove();
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    public int activeCount() {
        gifts.entrySet().removeIf(entry -> entry.getValue() == null || !entry.getValue().isValid());
        return gifts.size();
    }

    private int countInWorld(World world) {
        int count = 0;
        for (ItemDisplay display : gifts.values()) {
            if (display != null && display.isValid() && display.getWorld().equals(world)) count++;
        }
        return count;
    }

    private void processLoadedChunks() {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true) || !isChristmasGiftAvailable()) return;
        int maxPerWorld = Math.max(1, Math.min(128,
                plugin.getConfig().getInt("gifts.max-active-per-world", 24)));
        for (World world : Bukkit.getWorlds()) {
            if (countInWorld(world) >= maxPerWorld) continue;
            for (Chunk chunk : world.getLoadedChunks()) {
                if (countInWorld(world) >= maxPerWorld) break;
                scanChunk(chunk);
                attemptChunkSpawn(chunk);
            }
        }
    }

    private void attemptChunkSpawn(Chunk chunk) {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true) || !isChristmasGiftAvailable()) return;

        Byte state = chunk.getPersistentDataContainer()
                .get(chunkAttempted, PersistentDataType.BYTE);
        if (state == null) {
            int maxPerWorld = Math.max(1, Math.min(128,
                    plugin.getConfig().getInt("gifts.max-active-per-world", 24)));
            if (countInWorld(chunk.getWorld()) >= maxPerWorld) return;

            double chance = Math.max(0.0, Math.min(1.0,
                    plugin.getConfig().getDouble("gifts.chunk-spawn-chance", 0.05)));
            if (random.nextDouble() >= chance) {
                chunk.getPersistentDataContainer().set(
                        chunkAttempted, PersistentDataType.BYTE, (byte) 1
                );
                return;
            }

            // 2 = successful roll waiting for a suitable place/player/item.
            // 1 = completed roll; both values persist with the chunk.
            chunk.getPersistentDataContainer().set(
                    chunkAttempted, PersistentDataType.BYTE, (byte) 2
            );
            state = 2;
        }
        if (state != 2) return;

        int maxPerWorld = Math.max(1, Math.min(128,
                plugin.getConfig().getInt("gifts.max-active-per-world", 24)));
        if (countInWorld(chunk.getWorld()) >= maxPerWorld) return;

        Location spot = null;
        for (int attempt = 0; attempt < 48; attempt++) {
            Location candidate = randomLocation(chunk);
            if (candidate != null && !tooClose(candidate)) {
                spot = candidate;
                break;
            }
        }
        if (spot == null) {
            // The roll was successful, but this chunk has no safe, usable spot.
            chunk.getPersistentDataContainer().set(
                    chunkAttempted, PersistentDataType.BYTE, (byte) 1
            );
            return;
        }

        Player recipient = nearestPlayer(chunk.getWorld(), spot);
        if (recipient == null) return; // Retry later; do not consume the successful roll.

        ItemStack authenticGift = christmasGiftBridge.createGift(recipient);
        if (authenticGift == null) return; // Keep the chunk pending if the item could not be issued.

        if (spawnGift(spot, authenticGift)) {
            chunk.getPersistentDataContainer().set(
                    chunkAttempted, PersistentDataType.BYTE, (byte) 1
            );
        } else {
            recipient.getInventory().addItem(authenticGift);
        }
    }

    private boolean isChristmasGiftAvailable() {
        return christmasGiftBridge.isAvailable();
    }

    private Player nearestPlayer(World world, Location location) {
        Player nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Player player : world.getPlayers()) {
            if (!player.isOnline() || !hasFreeStorageSlot(player)) continue;
            double distance = player.getLocation().distanceSquared(location);
            if (distance < nearestDistance) {
                nearest = player;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private boolean hasFreeStorageSlot(Player player) {
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.getType().isAir()) return true;
        }
        return false;
    }

    private Location randomLocation(Player anchor) {
        int radius = Math.max(16, Math.min(512,
                plugin.getConfig().getInt("gifts.admin-spawn-radius", 40)));
        int x = anchor.getLocation().getBlockX() + random.nextInt(radius * 2 + 1) - radius;
        int z = anchor.getLocation().getBlockZ() + random.nextInt(radius * 2 + 1) - radius;
        World world = anchor.getWorld();
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;
        return randomLocation(world, x, z);
    }

    private Location randomLocation(Chunk chunk) {
        World world = chunk.getWorld();
        int baseX = chunk.getX() << 4;
        int baseZ = chunk.getZ() << 4;
        int x = baseX + random.nextInt(16);
        int z = baseZ + random.nextInt(16);
        return randomLocation(world, x, z);
    }

    private Location randomLocation(World world, int x, int z) {
        int surfaceY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        double caveChance = Math.max(0.0, Math.min(0.8,
                plugin.getConfig().getDouble("gifts.cave-chance", 0.25)));

        if (random.nextDouble() < caveChance) {
            int minDepth = Math.max(4, Math.min(64,
                    plugin.getConfig().getInt("gifts.cave-min-depth", 8)));
            int maxDepth = Math.max(minDepth, Math.min(96,
                    plugin.getConfig().getInt("gifts.cave-max-depth", 48)));
            for (int attempt = 0; attempt < 8; attempt++) {
                int depth = minDepth + random.nextInt(maxDepth - minDepth + 1);
                Location cave = safeGroundLocation(world, x, z, surfaceY - depth);
                if (cave != null) return cave;
            }
        }
        return safeGroundLocation(world, x, z, surfaceY);
    }

    private Location safeGroundLocation(World world, int x, int z, int floorY) {
        if (floorY < world.getMinHeight() || floorY + 3 >= world.getMaxHeight()) return null;

        Block ground = world.getBlockAt(x, floorY, z);
        Block feet = world.getBlockAt(x, floorY + 1, z);
        Block head = world.getBlockAt(x, floorY + 2, z);
        if (!ground.getType().isSolid() || ground.isLiquid() || UNSAFE.contains(ground.getType())) return null;
        if (!feet.isPassable() || feet.isLiquid() || !head.isPassable() || head.isLiquid()) return null;
        if (UNSAFE.contains(feet.getType()) || UNSAFE.contains(head.getType())) return null;

        RayTraceResult hit = world.rayTraceBlocks(
                new Location(world, x + 0.5, floorY + 2.9, z + 0.5),
                new Vector(0, -1, 0), 3.0, FluidCollisionMode.NEVER, true);
        if (hit == null || hit.getHitBlock() == null || !ground.equals(hit.getHitBlock())) return null;
        double y = hit.getHitPosition().getY();
        if (!Double.isFinite(y) || y < floorY || y > floorY + 1.0001) return null;

        // Use the exact collision surface height. No artificial vertical offset.
        Location result = new Location(world, x + 0.5, y, z + 0.5);
        return isWilderness(result) ? result : null;
    }

    private boolean tooClose(Location location) {
        double radius = Math.max(8.0, Math.min(128.0,
                plugin.getConfig().getDouble("gifts.min-distance-between-gifts", 24.0)));
        for (ItemDisplay other : gifts.values()) {
            if (other != null && other.isValid() && other.getWorld().equals(location.getWorld())
                    && other.getLocation().distanceSquared(location) < radius * radius) return true;
        }
        return false;
    }

    private boolean spawnGift(Location location, ItemStack authenticGift) {
        if (authenticGift == null || authenticGift.getType().isAir()) return false;
        try {
            ItemStack displayItem = authenticGift.clone();
            displayItem.setAmount(1);
            ItemDisplay display = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
                entity.setItemStack(displayItem);
                entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GROUND);
                entity.setBillboard(Display.Billboard.FIXED);
                entity.setPersistent(true);
                entity.setInvulnerable(true);
                entity.setSilent(true);
                entity.setGlowing(true);
                entity.setGlowColorOverride(Color.fromRGB(255, 215, 120));
                entity.setShadowRadius(0.25f);
                entity.setShadowStrength(0.5f);
                entity.setViewRange(1.0f);
                entity.getPersistentDataContainer().set(marker, PersistentDataType.BYTE, (byte) 1);
                entity.getPersistentDataContainer().set(created, PersistentDataType.LONG, System.currentTimeMillis());
                entity.getPersistentDataContainer().set(itemVersion, PersistentDataType.BYTE, (byte) 2);
            });
            gifts.put(display.getUniqueId(), display);
            return true;
        } catch (RuntimeException | LinkageError exception) {
            warnOnce("ItemDisplay", exception);
            return false;
        }
    }

    private void collectNearby() {
        if (gifts.isEmpty()) return;
        double radius = Math.max(1.0, Math.min(5.0,
                plugin.getConfig().getDouble("gifts.pickup-radius", 2.0)));
        for (ItemDisplay display : new ArrayList<>(gifts.values())) {
            if (display == null || !display.isValid()) {
                if (display != null) gifts.remove(display.getUniqueId());
                continue;
            }
            if (isExpired(display)) {
                removeGift(display);
                continue;
            }

            Location location = display.getLocation();
            for (Player player : display.getWorld().getPlayers()) {
                if (player.getLocation().distanceSquared(location) > radius * radius) continue;
                if (!canCollect(player, location)) continue;

                ItemStack authenticGift = display.getItemStack();
                if (authenticGift == null || authenticGift.getType().isAir()) {
                    plugin.getLogger().warning("Světový dárek nemá platný předmět; zůstává na místě.");
                    continue;
                }

                ItemStack pickup = authenticGift.clone();
                pickup.setAmount(1);
                Map<Integer, ItemStack> leftovers = player.getInventory().addItem(pickup);
                if (!leftovers.isEmpty()) {
                    player.sendActionBar(RewardCommands.component(
                            "§cMáš plný inventář. Uvolni si místo, dárek tu na tebe počká."
                    ));
                    continue;
                }

                removeGift(display);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.25f);
                player.getWorld().spawnParticle(Particle.FIREWORK, location, 8, 0.18, 0.2, 0.18, 0.02);
                player.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 12, 0.25, 0.2, 0.25, 0.02);
                RewardCommands.send(plugin, player,
                        "§aNašel jsi vánoční dárek! §7Otevři ho pravým tlačítkem a vyzvedni si odměnu.");
                break;
            }
        }
    }

    private void cleanupExpired() {
        for (ItemDisplay display : new ArrayList<>(gifts.values())) {
            if (display == null || !display.isValid()) {
                if (display != null) gifts.remove(display.getUniqueId());
            } else if (isExpired(display)) removeGift(display);
        }
    }

    private boolean isExpired(ItemDisplay display) {
        long hours = Math.max(1L, Math.min(720L, plugin.getConfig().getLong("gifts.max-age-hours", 48L)));
        long createdAt = display.getPersistentDataContainer().getOrDefault(created, PersistentDataType.LONG, 0L);
        return createdAt > 0L && System.currentTimeMillis() - createdAt > hours * 3_600_000L;
    }

    private void removeGift(ItemDisplay display) {
        gifts.remove(display.getUniqueId());
        display.remove();
    }

    private boolean canCollect(Player player, Location location) {
        return worldGuardAllows(location, player) && residenceAllows(location, player);
    }

    private boolean isWilderness(Location location) {
        return worldGuardAllows(location, null) && residenceAllows(location, null);
    }

    private boolean worldGuardAllows(Location location, Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) return true;
        try {
            Class<?> wgClass = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object wg = wgClass.getMethod("getInstance").invoke(null);
            Object platform = wgClass.getMethod("getPlatform").invoke(wg);
            Object container = platform.getClass().getMethod("getRegionContainer").invoke(platform);
            Class<?> adapter = Class.forName("com.sk89q.worldguard.bukkit.BukkitAdapter");
            Object adaptedWorld = adapter.getMethod("adapt", World.class).invoke(null, location.getWorld());
            Object manager = invokeOne(container, "get", adaptedWorld);
            if (manager == null) return true;
            Class<?> vectorClass = Class.forName("com.sk89q.worldedit.math.BlockVector3");
            Object vector = vectorClass.getMethod("at", int.class, int.class, int.class)
                    .invoke(null, location.getBlockX(), location.getBlockY(), location.getBlockZ());
            Object set = invokeOne(manager, "getApplicableRegions", vector);
            if (set == null) return false;

            if (player == null) {
                Object regions = set.getClass().getMethod("getRegions").invoke(set);
                if (!(regions instanceof Iterable<?> values)) return false;
                for (Object region : values) {
                    Object id = region.getClass().getMethod("getId").invoke(region);
                    if (id != null && !"__global__".equalsIgnoreCase(id.toString())) return false;
                }
                return true;
            }
            Class<?> wgPluginClass = Class.forName("com.sk89q.worldguard.bukkit.WorldGuardPlugin");
            Object wgPlugin = wgPluginClass.getMethod("inst").invoke(null);
            Object localPlayer = wgPluginClass.getMethod("wrapPlayer", Player.class).invoke(wgPlugin, player);
            Object buildFlag = Class.forName("com.sk89q.worldguard.protection.flags.Flags").getField("BUILD").get(null);
            for (Method method : set.getClass().getMethods()) {
                if (method.getName().equals("testState") && method.getParameterCount() == 2
                        && method.getParameterTypes()[0].isInstance(localPlayer)
                        && method.getParameterTypes()[1].isArray()) {
                    Object flags = Array.newInstance(method.getParameterTypes()[1].getComponentType(), 1);
                    Array.set(flags, 0, buildFlag);
                    return Boolean.TRUE.equals(method.invoke(set, localPlayer, flags));
                }
            }
            return false;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            warnOnce("WorldGuard", error);
            return false;
        }
    }

    private boolean residenceAllows(Location location, Player player) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Residence")) return true;
        try {
            Class<?> type = Class.forName("com.bekvon.bukkit.residence.Residence");
            Object manager = type.getMethod("getResidenceManager").invoke(null);
            Object claim = invokeOne(manager, "getByLoc", location);
            if (claim == null) return true;
            if (player == null) return false;
            Object permissions = claim.getClass().getMethod("getPermissions").invoke(claim);
            for (Method method : permissions.getClass().getMethods()) {
                if (method.getName().equals("playerHas") && method.getParameterCount() == 3
                        && method.getParameterTypes()[0] == String.class
                        && method.getParameterTypes()[1] == String.class) {
                    boolean use = Boolean.TRUE.equals(method.invoke(permissions, player.getName(), "use", true));
                    boolean build = Boolean.TRUE.equals(method.invoke(permissions, player.getName(), "build", true));
                    return use && build;
                }
            }
            return false;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            warnOnce("Residence", error);
            return false;
        }
    }

    private Object invokeOne(Object target, String name, Object argument) throws ReflectiveOperationException {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == 1
                    && method.getParameterTypes()[0].isInstance(argument)) {
                return method.invoke(target, argument);
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "." + name);
    }

    private void warnOnce(String integration, Throwable error) {
        if (warned.add(integration)) {
            plugin.getLogger().warning(integration + " API se nepodařilo bezpečně ověřit; sběr v chráněných oblastech a spawn v rezidencích je zablokovaný: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
        }
    }
}
