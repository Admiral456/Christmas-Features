package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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
    private final org.bukkit.NamespacedKey chunkChecked;
    private final Random random = new Random();
    private final Map<UUID, ItemDisplay> gifts = new HashMap<>();
    private final Set<String> warned = new HashSet<>();
    private BukkitTask collectTask;
    private BukkitTask cleanupTask;
    private JavaPlugin christmasGift;
    private boolean giftIntegrationReady;

    public WorldGiftManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        marker = new org.bukkit.NamespacedKey(plugin, "world_gift");
        created = new org.bukkit.NamespacedKey(plugin, "world_gift_created_at");
        chunkChecked = new org.bukkit.NamespacedKey(plugin, "christmas_gift_spawn_checked");
    }

    public void start() {
        collectTask = Bukkit.getScheduler().runTaskTimer(plugin, this::collectNearby, 10L, 5L);
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, this::cleanupExpired, 1200L, 1200L);
        refresh();
    }

    /**
     * Re-checks the optional ChristmasGift integration and processes chunks
     * that are already loaded. A chunk is given one persistent 5% roll.
     */
    public void refresh() {
        giftIntegrationReady = resolveChristmasGift();
        if (!plugin.getConfig().getBoolean("gifts.enabled", true)) {
            plugin.getLogger().info("Náhodné vánoční dárky jsou vypnuté v config.yml.");
            return;
        }
        if (!giftIntegrationReady) {
            plugin.getLogger().warning("Dárky se nespawnují: není dostupný kompatibilní plugin ChristmasGift. "
                    + "Ostatní vánoční funkce zůstávají zapnuté.");
            return;
        }

        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                scanChunk(chunk);
            }
        }
        // Only chunks actually visited by players get a roll. This prevents
        // Chunky and other pre-generation tools from scattering gifts everywhere.
        for (Player player : Bukkit.getOnlinePlayers()) {
            processPlayerChunk(player);
        }
        plugin.getLogger().info("Náhodné dárky ChristmasGift jsou aktivní (5% šance při první návštěvě chunku).");
    }

    public void shutdown() {
        if (collectTask != null) collectTask.cancel();
        if (cleanupTask != null) cleanupTask.cancel();
        gifts.clear();
        giftIntegrationReady = false;
        christmasGift = null;
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (chunk.isLoaded()) scanChunk(chunk);
        });
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> processPlayerChunk(event.getPlayer()));
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getWorld() == to.getWorld()
                && (from.getBlockX() >> 4) == (to.getBlockX() >> 4)
                && (from.getBlockZ() >> 4) == (to.getBlockZ() >> 4)) return;
        Bukkit.getScheduler().runTask(plugin, () -> processPlayerChunk(event.getPlayer()));
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> processPlayerChunk(event.getPlayer()));
    }

    private void processPlayerChunk(Player player) {
        if (player == null || !player.isOnline() || !plugin.getConfig().getBoolean("gifts.enabled", true)
                || !giftIntegrationReady) return;
        Chunk chunk = player.getLocation().getChunk();
        if (!chunk.isLoaded()) return;
        scanChunk(chunk);
        trySpawnInChunk(chunk);
    }

    private boolean resolveChristmasGift() {
        Plugin candidate = Bukkit.getPluginManager().getPlugin("ChristmasGift");
        if (!(candidate instanceof JavaPlugin javaPlugin) || !candidate.isEnabled()) {
            christmasGift = null;
            return false;
        }

        FileConfiguration config = javaPlugin.getConfig();
        if (!config.getBoolean("gift.accept-legacy-items", true)) {
            warnOnce("ChristmasGift", "ChristmasGift má vypnuté gift.accept-legacy-items. "
                    + "World spawn je pozastaven, aby nevznikaly dárky, které plugin neotevře.");
            christmasGift = null;
            return false;
        }

        Material material = Material.matchMaterial(config.getString("gift.material", "CHEST"));
        if (material != Material.CHEST) {
            warnOnce("ChristmasGift", "ChristmasGift používá jiný materiál než CHEST. "
                    + "Legacy dárky nejsou bezpečně kompatibilní; spawn je pozastaven.");
            christmasGift = null;
            return false;
        }

        String configuredName = config.getString("gift.display-name", "&c&lChristmas Gift");
        String plainName = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', configuredName));
        if (plainName == null || !plainName.toLowerCase(Locale.ROOT).contains("christmas gift")) {
            warnOnce("ChristmasGift", "Název dárku v ChristmasGift neobsahuje text 'Christmas Gift'. "
                    + "Legacy dárky by nemusel rozpoznat jeho listener; spawn je pozastaven.");
            christmasGift = null;
            return false;
        }

        christmasGift = javaPlugin;
        return true;
    }

    private ItemStack christmasGiftStack() {
        if (!giftIntegrationReady || christmasGift == null || !christmasGift.isEnabled()) return null;

        FileConfiguration config = christmasGift.getConfig();
        Material material = Material.matchMaterial(config.getString("gift.material", "CHEST"));
        if (material != Material.CHEST) return null;

        ItemStack stack = new ItemStack(material, 1);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return null;

        String displayName = config.getString("gift.display-name", "&c&lChristmas Gift");
        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', displayName));

        List<String> lore = config.getStringList("gift.lore");
        if (lore.isEmpty()) {
            lore = List.of(
                    "&7Right click to open!",
                    "&7✦ Contains special rewards!",
                    "&7✦ From Common to Mythic"
            );
        }
        meta.setLore(lore.stream()
                .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                .toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private void scanChunk(Chunk chunk) {
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof ItemDisplay display && isGift(display)) {
                if (isExpired(display)) {
                    display.remove();
                    gifts.remove(display.getUniqueId());
                } else {
                    ItemStack currentGift = christmasGiftStack();
                    if (currentGift != null) display.setItemStack(currentGift);
                    gifts.put(display.getUniqueId(), display);
                }
            } else if (entity instanceof Item item && isLegacyChristmasFeaturesGift(item)) {
                item.remove();
            }
        }
    }

    private boolean isGift(ItemDisplay display) {
        return display.getPersistentDataContainer().has(marker, PersistentDataType.BYTE);
    }

    private boolean isLegacyChristmasFeaturesGift(Item item) {
        ItemMeta meta = item.getItemStack().getItemMeta();
        return meta != null && meta.getPersistentDataContainer()
                .has(plugin.eventItemToken(), PersistentDataType.STRING);
    }

    private void trySpawnInChunk(Chunk chunk) {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true) || !giftIntegrationReady) return;
        if (!chunk.isLoaded()) return;

        if (chunk.getPersistentDataContainer().has(chunkChecked, PersistentDataType.BYTE)) return;

        // A gift from an earlier version in this chunk counts as its one gift.
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof ItemDisplay display && isGift(display) && display.isValid()) {
                markChunkChecked(chunk);
                return;
            }
        }

        int maxPerWorld = Math.max(1, Math.min(256,
                plugin.getConfig().getInt("gifts.max-active-per-world", 24)));
        if (countInWorld(chunk.getWorld()) >= maxPerWorld) {
            // Do not consume the chunk roll while the world is at its active-gift cap.
            return;
        }

        double chance = Math.max(0.0, Math.min(1.0,
                plugin.getConfig().getDouble("gifts.chunk-spawn-chance", 0.05)));
        markChunkChecked(chunk);
        if (random.nextDouble() >= chance) return;

        for (int attempt = 0; attempt < 64; attempt++) {
            Location location = randomLocation(chunk);
            if (location != null && !tooClose(location) && spawnGift(location)) {
                return;
            }
        }
        plugin.getLogger().fine("V chunku " + chunk.getX() + "," + chunk.getZ()
                + " nebylo nalezeno bezpečné místo pro vánoční dárek.");
    }

    private void markChunkChecked(Chunk chunk) {
        chunk.getPersistentDataContainer().set(chunkChecked, PersistentDataType.BYTE, (byte) 1);
    }

    private Location randomLocation(Chunk chunk) {
        World world = chunk.getWorld();
        int x = (chunk.getX() << 4) + random.nextInt(16);
        int z = (chunk.getZ() << 4) + random.nextInt(16);

        int surfaceY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        boolean tryCave = random.nextDouble() < Math.max(0.0, Math.min(0.8,
                plugin.getConfig().getDouble("gifts.cave-chance", 0.25)));

        if (tryCave) {
            int minDepth = Math.max(4, Math.min(64,
                    plugin.getConfig().getInt("gifts.cave-min-depth", 8)));
            int maxDepth = Math.max(minDepth, Math.min(96,
                    plugin.getConfig().getInt("gifts.cave-max-depth", 48)));
            int depth = minDepth + random.nextInt(maxDepth - minDepth + 1);
            Location cave = safeGroundLocation(world, x, z, surfaceY - depth);
            if (cave != null) return cave;
        }

        return safeGroundLocation(world, x, z, surfaceY);
    }

    private Location randomLocation(Player anchor, boolean manual) {
        int radius = Math.max(16, Math.min(512, plugin.getConfig().getInt(
                manual ? "gifts.admin-spawn-radius" : "gifts.spawn-radius", 40)));
        World world = anchor.getWorld();
        int x = anchor.getLocation().getBlockX() + random.nextInt(radius * 2 + 1) - radius;
        int z = anchor.getLocation().getBlockZ() + random.nextInt(radius * 2 + 1) - radius;
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;

        int surfaceY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        boolean tryCave = random.nextDouble() < Math.max(0.0, Math.min(0.8,
                plugin.getConfig().getDouble("gifts.cave-chance", 0.25)));
        if (tryCave) {
            int minDepth = Math.max(4, Math.min(64, plugin.getConfig().getInt("gifts.cave-min-depth", 8)));
            int maxDepth = Math.max(minDepth, Math.min(96,
                    plugin.getConfig().getInt("gifts.cave-max-depth", 48)));
            int depth = minDepth + random.nextInt(maxDepth - minDepth + 1);
            Location cave = safeGroundLocation(world, x, z, surfaceY - depth);
            if (cave != null) return cave;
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

        double groundY = hit.getHitPosition().getY();
        if (!Double.isFinite(groundY) || groundY < floorY || groundY > floorY + 1.0001) return null;
        Location result = new Location(world, x + 0.5, groundY, z + 0.5);
        return isWilderness(result) ? result : null;
    }

    public int spawnNear(Player player, int requested) {
        if (player == null || !player.isOnline() || !giftIntegrationReady) return 0;
        int count = Math.max(1, Math.min(40, requested));
        int maxPerWorld = Math.max(1, Math.min(256,
                plugin.getConfig().getInt("gifts.max-active-per-world", 24)));
        int spawned = 0;
        for (int i = 0; i < count && countInWorld(player.getWorld()) < maxPerWorld; i++) {
            for (int attempt = 0; attempt < 64; attempt++) {
                Location spot = randomLocation(player, true);
                if (spot != null && !tooClose(spot) && spawnGift(spot)) {
                    spawned++;
                    break;
                }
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

    public boolean isChristmasGiftReady() {
        return giftIntegrationReady;
    }

    public int chunkSpawnChancePercent() {
        double chance = Math.max(0.0, Math.min(1.0,
                plugin.getConfig().getDouble("gifts.chunk-spawn-chance", 0.05)));
        return (int) Math.round(chance * 100.0);
    }

    private int countInWorld(World world) {
        int count = 0;
        for (ItemDisplay display : gifts.values()) {
            if (display != null && display.isValid() && display.getWorld().equals(world)) count++;
        }
        return count;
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

    private boolean spawnGift(Location location) {
        ItemStack gift = christmasGiftStack();
        if (gift == null) return false;

        ItemDisplay display = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
            entity.setItemStack(gift);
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
        });
        gifts.put(display.getUniqueId(), display);
        return true;
    }

    private void collectNearby() {
        if (gifts.isEmpty() || !giftIntegrationReady) return;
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

                ItemStack gift = christmasGiftStack();
                if (gift == null) continue;
                if (!player.getInventory().addItem(gift).isEmpty()) {
                    player.sendActionBar(RewardCommands.component("§cMáš plný inventář. Dárek zatím zůstává na místě."));
                    continue;
                }

                removeGift(display);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.25f);
                player.getWorld().spawnParticle(Particle.FIREWORK, location, 8, 0.18, 0.2, 0.18, 0.02);
                player.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 12, 0.25, 0.2, 0.25, 0.02);
                RewardCommands.send(plugin, player,
                        "§aNašel jsi vánoční dárek! §7Otevřeš ho pravým tlačítkem.");
                break;
            }
        }
    }

    private void cleanupExpired() {
        for (ItemDisplay display : new ArrayList<>(gifts.values())) {
            if (display == null || !display.isValid()) {
                if (display != null) gifts.remove(display.getUniqueId());
            } else if (isExpired(display)) {
                removeGift(display);
            }
        }
    }

    private boolean isExpired(ItemDisplay display) {
        long hours = Math.max(1L, Math.min(720L, plugin.getConfig().getLong("gifts.max-age-hours", 48L)));
        long createdAt = display.getPersistentDataContainer()
                .getOrDefault(created, PersistentDataType.LONG, 0L);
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
            warnOnce("WorldGuard", "API se nepodařilo bezpečně ověřit; spawn a sběr v chráněné oblasti je zablokovaný: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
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
            warnOnce("Residence", "API se nepodařilo bezpečně ověřit; spawn a sběr v rezidenci je zablokovaný: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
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

    private void warnOnce(String integration, String message) {
        if (warned.add(integration)) plugin.getLogger().warning(message);
    }
}
