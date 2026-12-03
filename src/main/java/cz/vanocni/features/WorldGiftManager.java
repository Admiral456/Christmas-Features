package cz.vanocni.features;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WorldGiftManager implements Listener {
    private static final byte CHUNK_ROLL_RESOLVED = 1;
    private static final byte CHUNK_ROLL_PENDING = 2;
    private static final Pattern SEMVER = Pattern.compile("^(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

    private static final Set<Material> UNSAFE = Set.of(
            Material.MAGMA_BLOCK, Material.CACTUS, Material.CAMPFIRE, Material.SOUL_CAMPFIRE,
            Material.FIRE, Material.SOUL_FIRE, Material.SWEET_BERRY_BUSH, Material.WITHER_ROSE,
            Material.POWDER_SNOW
    );

    private final ChristmasFeaturesPlugin plugin;
    private final org.bukkit.NamespacedKey marker;
    private final org.bukkit.NamespacedKey created;
    private final org.bukkit.NamespacedKey chunkRoll;
    private final org.bukkit.NamespacedKey counted;
    private final org.bukkit.NamespacedKey authenticGift;
    private final org.bukkit.NamespacedKey worldGiftCount;
    private final Random random = new Random();
    private final Map<UUID, ItemDisplay> gifts = new HashMap<>();
    private final Map<UUID, Long> fullInventoryNoticeAt = new HashMap<>();
    private final Set<String> queuedChunks = new HashSet<>();
    private final Set<String> warned = new HashSet<>();
    private BukkitTask collectTask;
    private BukkitTask cleanupTask;
    private BukkitTask pendingRetryTask;
    private boolean christmasGiftWarningLogged;
    private boolean giftFactoryWarningLogged;

    public WorldGiftManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        marker = new org.bukkit.NamespacedKey(plugin, "world_gift");
        created = new org.bukkit.NamespacedKey(plugin, "world_gift_created_at");
        chunkRoll = new org.bukkit.NamespacedKey(plugin, "world_gift_roll_done");
        counted = new org.bukkit.NamespacedKey(plugin, "world_gift_counted");
        authenticGift = new org.bukkit.NamespacedKey(plugin, "world_gift_authentic_item");
        worldGiftCount = new org.bukkit.NamespacedKey(plugin, "world_gift_active_count");
    }

    public void start() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                scanChunk(chunk);
                tryRollChunk(chunk);
            }
        }
        collectTask = Bukkit.getScheduler().runTaskTimer(plugin, this::collectNearby, 10L, 5L);
        cleanupTask = Bukkit.getScheduler().runTaskTimer(plugin, this::cleanupExpired, 1200L, 1200L);
        pendingRetryTask = Bukkit.getScheduler().runTaskTimer(plugin, this::retryPendingChunks, 1200L, 1200L);
        refresh();
    }

    public void refresh() {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true)) {
            plugin.getLogger().info("Náhodné vánoční dárky jsou vypnuté v konfiguraci.");
            return;
        }
        if (!isChristmasGiftAvailable()) {
            if (!christmasGiftWarningLogged) {
                plugin.getLogger().warning("ChristmasGift není načten. Dárky zůstávají pozastavené; vlastní loot ani náhradní truhly se nevytvářejí.");
                christmasGiftWarningLogged = true;
            }
            return;
        }
        // Also process chunks that were already loaded before Christmas Features started.
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) tryRollChunk(chunk);
        }
        plugin.getLogger().info("Dárky ChristmasGift: šance "
                + formatChance(spawnChancePercent()) + " % na každý dosud nevyhodnocený chunk.");
    }

    public boolean isChristmasGiftAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("ChristmasGift");
    }

    public double spawnChancePercent() {
        return Math.max(0.0, Math.min(100.0,
                plugin.getConfig().getDouble("gifts.spawn-chance-percent", 5.0)));
    }

    private String formatChance(double value) {
        if (value == Math.rint(value)) return Long.toString(Math.round(value));
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    public void shutdown() {
        if (collectTask != null) collectTask.cancel();
        if (cleanupTask != null) cleanupTask.cancel();
        if (pendingRetryTask != null) pendingRetryTask.cancel();
        gifts.clear();
        fullInventoryNoticeAt.clear();
        queuedChunks.clear();
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        scanChunk(chunk);
        tryRollChunk(chunk);
    }

    /**
     * Each chunk gets exactly one roll, including older chunks already present
     * in the world. The PDC marker survives unloads and server restarts.
     */
    private void tryRollChunk(Chunk chunk) {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true) || !isChristmasGiftAvailable()) return;

        byte state = chunk.getPersistentDataContainer()
                .getOrDefault(chunkRoll, PersistentDataType.BYTE, (byte) 0);
        if (state == CHUNK_ROLL_RESOLVED) return;

        // A successful probability roll is stored separately. If no safe location
        // or world capacity is available, the chunk can retry later without rerolling.
        if (state != CHUNK_ROLL_PENDING) {
            if (random.nextDouble() * 100.0 >= spawnChancePercent()) {
                chunk.getPersistentDataContainer().set(chunkRoll, PersistentDataType.BYTE, CHUNK_ROLL_RESOLVED);
                return;
            }
            chunk.getPersistentDataContainer().set(chunkRoll, PersistentDataType.BYTE, CHUNK_ROLL_PENDING);
        }

        queueQualifiedChunkSpawn(chunk);
    }

    private void queueQualifiedChunkSpawn(Chunk chunk) {
        String key = chunk.getWorld().getUID() + ":" + chunk.getX() + ":" + chunk.getZ();
        if (!queuedChunks.add(key)) return;

        Bukkit.getScheduler().runTask(plugin, () -> {
            try {
                if (!plugin.isEnabled() || !chunk.isLoaded()
                        || !plugin.getConfig().getBoolean("gifts.enabled", true)
                        || !isChristmasGiftAvailable()) return;

                if (hasGiftInChunk(chunk)) {
                    resolveChunkRoll(chunk);
                    return;
                }
                if (countInWorld(chunk.getWorld()) >= maxActivePerWorld()) return;

                Location spot = randomLocation(chunk);
                if (spot == null || tooClose(spot)) return;
                if (spawnGift(spot)) resolveChunkRoll(chunk);
            } finally {
                queuedChunks.remove(key);
            }
        });
    }

    private void retryPendingChunks() {
        if (!plugin.getConfig().getBoolean("gifts.enabled", true) || !isChristmasGiftAvailable()) return;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                byte state = chunk.getPersistentDataContainer()
                        .getOrDefault(chunkRoll, PersistentDataType.BYTE, (byte) 0);
                if (state == CHUNK_ROLL_PENDING) queueQualifiedChunkSpawn(chunk);
            }
        }
    }

    private void resolveChunkRoll(Chunk chunk) {
        chunk.getPersistentDataContainer().set(chunkRoll, PersistentDataType.BYTE, CHUNK_ROLL_RESOLVED);
    }

    private void scanChunk(Chunk chunk) {
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof ItemDisplay display && isGift(display)) {
                // Older releases stored a renamed vanilla chest here. It is not a
                // valid ChristmasGift 1.4 item, so retire it instead of preserving
                // a gift that players could never open.
                if (!display.getPersistentDataContainer().has(authenticGift, PersistentDataType.BYTE)
                        || display.getItemStack() == null || display.getItemStack().getType().isAir()
                        || isExpired(display)) {
                    removeGift(display);
                } else {
                    registerGiftCount(display);
                    gifts.put(display.getUniqueId(), display);
                }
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
        if (player == null || !player.isOnline()) return 0;
        int count = Math.max(1, Math.min(40, requested));
        if (countInWorld(player.getWorld()) >= maxActivePerWorld()) return 0;
        int spawned = 0;
        for (int i = 0; i < count && countInWorld(player.getWorld()) < maxActivePerWorld(); i++) {
            for (int attempt = 0; attempt < 64; attempt++) {
                Location spot = randomLocation(player);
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
                        removeGift(display);
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    public int activeCount() {
        int total = 0;
        for (World world : Bukkit.getWorlds()) total += countInWorld(world);
        return total;
    }

    private int countInWorld(World world) {
        return Math.max(0, world.getPersistentDataContainer()
                .getOrDefault(worldGiftCount, PersistentDataType.INTEGER, 0));
    }

    private void registerGiftCount(ItemDisplay display) {
        var entityData = display.getPersistentDataContainer();
        if (entityData.has(counted, PersistentDataType.BYTE)) return;

        var worldData = display.getWorld().getPersistentDataContainer();
        int current = Math.max(0, worldData.getOrDefault(worldGiftCount, PersistentDataType.INTEGER, 0));
        worldData.set(worldGiftCount, PersistentDataType.INTEGER, current + 1);
        entityData.set(counted, PersistentDataType.BYTE, (byte) 1);
    }

    private void unregisterGiftCount(ItemDisplay display) {
        var entityData = display.getPersistentDataContainer();
        if (!entityData.has(counted, PersistentDataType.BYTE)) return;

        var worldData = display.getWorld().getPersistentDataContainer();
        int current = Math.max(0, worldData.getOrDefault(worldGiftCount, PersistentDataType.INTEGER, 0));
        worldData.set(worldGiftCount, PersistentDataType.INTEGER, Math.max(0, current - 1));
        entityData.remove(counted);
    }

    private Location randomLocation(Chunk chunk) {
        World world = chunk.getWorld();
        for (int attempt = 0; attempt < 48; attempt++) {
            int x = chunk.getX() * 16 + random.nextInt(16);
            int z = chunk.getZ() * 16 + random.nextInt(16);
            Location spot = safeLocation(world, x, z);
            if (spot != null) return spot;
        }
        return null;
    }

    private Location randomLocation(Player anchor) {
        int radius = Math.max(16, Math.min(512, plugin.getConfig().getInt(
                "gifts.admin-spawn-radius", 40)));
        World world = anchor.getWorld();
        for (int attempt = 0; attempt < 64; attempt++) {
            int x = anchor.getLocation().getBlockX() + random.nextInt(radius * 2 + 1) - radius;
            int z = anchor.getLocation().getBlockZ() + random.nextInt(radius * 2 + 1) - radius;
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            Location spot = safeLocation(world, x, z);
            if (spot != null) return spot;
        }
        return null;
    }

    private Location safeLocation(World world, int x, int z) {
        if (!world.isChunkLoaded(x >> 4, z >> 4)) return null;

        int surfaceY = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        int floorY = surfaceY;
        if (random.nextDouble() < Math.max(0.0, Math.min(0.8,
                plugin.getConfig().getDouble("gifts.cave-chance", 0.25)))) {
            int minDepth = Math.max(4, Math.min(64, plugin.getConfig().getInt("gifts.cave-min-depth", 8)));
            int maxDepth = Math.max(minDepth, Math.min(96,
                    plugin.getConfig().getInt("gifts.cave-max-depth", 48)));
            floorY -= minDepth + random.nextInt(maxDepth - minDepth + 1);
        }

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
        Location result = new Location(world, x + 0.5, y + 0.015, z + 0.5);
        return isWilderness(result) ? result : null;
    }

    private int maxActivePerWorld() {
        return Math.max(1, Math.min(4096,
                plugin.getConfig().getInt("gifts.max-active-per-world", 256)));
    }

    private boolean hasGiftInChunk(Chunk chunk) {
        for (ItemDisplay display : gifts.values()) {
            if (display != null && display.isValid()
                    && display.getWorld().equals(chunk.getWorld())
                    && display.getLocation().getChunk().getX() == chunk.getX()
                    && display.getLocation().getChunk().getZ() == chunk.getZ()) return true;
        }
        return false;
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
        ItemStack giftItem = createAuthenticChristmasGiftItem(location);
        if (giftItem == null) return false;

        ItemDisplay display = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
            entity.setItemStack(giftItem);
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
            entity.getPersistentDataContainer().set(authenticGift, PersistentDataType.BYTE, (byte) 1);
            entity.getPersistentDataContainer().set(created, PersistentDataType.LONG, System.currentTimeMillis());
        });
        gifts.put(display.getUniqueId(), display);
        registerGiftCount(display);
        return true;
    }

    /**
     * Ask ChristmasGift's own registered command executor to create its real
     * gift item. This preserves the private validation tag introduced in
     * ChristmasGift 1.4.0; a renamed CHEST is deliberately never fabricated.
     *
     * The installed plugin does not expose a documented public item factory,
     * so we bridge its own gift-give routine reflectively and fail closed if
     * that implementation is not present.
     */
    private ItemStack createAuthenticChristmasGiftItem(Location location) {
        org.bukkit.plugin.Plugin giftPlugin = Bukkit.getPluginManager().getPlugin("ChristmasGift");
        if (giftPlugin == null || !giftPlugin.isEnabled()) {
            warnGiftFactoryOnce("ChristmasGift není dostupný; žádná náhradní truhla nebude vytvořena.");
            return null;
        }
        String giftVersion = giftPlugin.getDescription().getVersion();
        if (!supportsHiddenGiftTagVersion(giftVersion)) {
            warnGiftFactoryOnce("ChristmasGift " + giftVersion
                    + " je příliš starý nebo má neznámou verzi. Pro skutečné označené dárky je potřeba ChristmasGift 1.4.0 nebo novější.");
            return null;
        }

        // ChristmasGift 1.4.0 adds a private persistent tag to genuine gifts.
        // Its public command also sends a receipt message to the temporary carrier,
        // so we use the plugin's own item factory rather than spamming players.
        PluginCommand command = giftPlugin.getServer().getPluginCommand("christmasgift");
        CommandExecutor executor = command == null ? null : command.getExecutor();
        if (executor == null) {
            warnGiftFactoryOnce("ChristmasGift neregistroval executor příkazu christmasgift. Nelze bezpečně vytvořit pravý dárek.");
            return null;
        }

        Method giveMethod = findGiftGrantMethod(executor.getClass()).orElse(null);
        if (giveMethod == null) {
            warnGiftFactoryOnce("Nainstalovaná verze ChristmasGift neposkytuje očekávanou metodu giveGift(Player, int). Automatické dárky jsou pozastavené, aby se netvořily nefunkční napodobeniny.");
            return null;
        }

        Player carrier = location.getWorld().getPlayers().stream()
                .filter(Player::isOnline)
                .filter(player -> player.getInventory().firstEmpty() >= 0)
                .findFirst().orElse(null);
        if (carrier == null) {
            // Chunks may be loaded before anyone joins. The pending roll is retried
            // periodically, so the real item is created when a carrier is available.
            return null;
        }

        ItemStack[] before = cloneStorageContents(carrier.getInventory().getStorageContents());
        try {
            giveMethod.setAccessible(true);
            giveMethod.invoke(executor, carrier, 1);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            warnGiftFactoryOnce("ChristmasGift odmítl vytvořit skutečný dárek: "
                    + error.getClass().getSimpleName() + ": " + error.getMessage());
            return null;
        }

        ItemStack[] after = carrier.getInventory().getStorageContents();
        ItemStack extracted = extractSingleAddedItem(before, after, carrier);
        if (extracted == null) {
            warnGiftFactoryOnce("ChristmasGift metodu giveGift(Player, int) sice spustil, ale nově vytvořený předmět nešlo bezpečně oddělit z inventáře. Dárek nebyl umístěn.");
        }
        return extracted;
    }

    static boolean supportsHiddenGiftTagVersion(String version) {
        if (version == null) return false;
        Matcher matcher = SEMVER.matcher(version.trim());
        if (!matcher.find()) return false;
        try {
            int major = Integer.parseInt(matcher.group(1));
            int minor = Integer.parseInt(matcher.group(2));
            return major > 1 || (major == 1 && minor >= 4);
        } catch (NumberFormatException ignored) {
            return false;
        }
    }

    static java.util.Optional<Method> findGiftGrantMethod(Class<?> executorType) {
        if (executorType == null) return java.util.Optional.empty();
        for (Method method : executorType.getDeclaredMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (method.getName().equalsIgnoreCase("giveGift")
                    && method.getParameterCount() == 2
                    && Player.class.isAssignableFrom(parameters[0])
                    && (parameters[1] == int.class || parameters[1] == Integer.class)
                    && method.getReturnType() == void.class) {
                return java.util.Optional.of(method);
            }
        }
        return java.util.Optional.empty();
    }

    private static ItemStack[] cloneStorageContents(ItemStack[] contents) {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            copy[i] = contents[i] == null ? null : contents[i].clone();
        }
        return copy;
    }

    private static ItemStack extractSingleAddedItem(ItemStack[] before, ItemStack[] after, Player carrier) {
        int changedSlot = -1;
        ItemStack extracted = null;
        ItemStack original = null;

        for (int slot = 0; slot < Math.min(before.length, after.length); slot++) {
            ItemStack previous = before[slot];
            ItemStack current = after[slot];
            boolean newStack = previous == null && current != null && !current.getType().isAir();
            boolean incrementedStack = previous != null && current != null
                    && previous.isSimilar(current)
                    && current.getAmount() == previous.getAmount() + 1;
            if (!newStack && !incrementedStack) continue;
            if (changedSlot != -1) {
                // A give command must add exactly one stack/item. If an external
                // integration changes more than one slot, restore the snapshot
                // rather than leave an extra gift with the temporary carrier.
                carrier.getInventory().setStorageContents(before);
                return null;
            }

            changedSlot = slot;
            original = previous == null ? null : previous.clone();
            extracted = current.clone();
            extracted.setAmount(1);
        }

        if (changedSlot == -1) return null;
        carrier.getInventory().setItem(changedSlot, original);
        return extracted;
    }

    private void warnGiftFactoryOnce(String message) {
        if (!giftFactoryWarningLogged) {
            plugin.getLogger().warning(message);
            giftFactoryWarningLogged = true;
        }
    }

    private void collectNearby() {
        if (gifts.isEmpty() || !isChristmasGiftAvailable()) return;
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
                ItemStack giftItem = display.getItemStack();
                if (giftItem == null || giftItem.getType().isAir()
                        || !player.getInventory().addItem(giftItem.clone()).isEmpty()) {
                    long now = System.currentTimeMillis();
                    long lastNotice = fullInventoryNoticeAt.getOrDefault(player.getUniqueId(), 0L);
                    if (now - lastNotice >= 1800L) {
                        player.sendActionBar(RewardCommands.component("§cMáš plný inventář. Uvolni si místo pro dárek."));
                        fullInventoryNoticeAt.put(player.getUniqueId(), now);
                    }
                    continue;
                }
                fullInventoryNoticeAt.remove(player.getUniqueId());
                removeGift(display);
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.25f);
                player.getWorld().spawnParticle(Particle.FIREWORK, location, 8, 0.18, 0.2, 0.18, 0.02);
                player.getWorld().spawnParticle(Particle.SNOWFLAKE, location, 12, 0.25, 0.2, 0.25, 0.02);
                RewardCommands.send(plugin, player, "§aNašel jsi vánoční dárek! §7Otevřeš ho pravým tlačítkem a získáš odměnu.");
                break;
            }
        }
    }

    private void cleanupExpired() {
        fullInventoryNoticeAt.keySet().removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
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
        unregisterGiftCount(display);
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
