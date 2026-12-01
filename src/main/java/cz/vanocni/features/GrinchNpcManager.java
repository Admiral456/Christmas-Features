package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.ZombieVillager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.logging.Level;

/**
 * Owns the Christmas Grinch NPC lifecycle and its clickable menu interaction.
 *
 * MythicMobs is an optional integration and is loaded reflectively so the core
 * plugin does not require MythicMobs at compile time. Both Mythic and native
 * entities receive the same persistent marker and use the same menu listener.
 */
public final class GrinchNpcManager implements Listener {
    private static final String MYTHIC_MOB_CLASS = "io.lumine.mythic.bukkit.MythicBukkit";
    private static final String MYTHIC_API_HELPER_CLASS = "io.lumine.mythic.bukkit.BukkitAPIHelper";
    private static final String MYTHIC_ACTIVE_MOB_CLASS = "io.lumine.mythic.core.mobs.ActiveMob";
    private static final String MYTHIC_MOB_TYPE_CLASS = "io.lumine.mythic.api.mobs.MythicMob";
    private static final String MYTHIC_MOB_ID = "ChristmasGrinch";
    private static final String DISPLAY_NAME = "§2§lGRINCH §8• §fVánoční průvodce";

    private final ChristmasFeaturesPlugin plugin;

    private boolean mythicApiInitialized;
    private Object mythicApiHelper;
    private Method mythicSpawnMethod;
    private Method mythicIsMobMethod;
    private Method mythicGetActiveMobMethod;
    private Method activeMobGetTypeMethod;
    private Method mythicMobGetInternalNameMethod;
    private boolean mythicLookupFailureLogged;

    public GrinchNpcManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Tags any Grinches spawned by older versions before players can interact
     * with them. MythicMobs' own active-mob type is used for this one-time
     * migration; normal event handlers then use only our fast PDC marker.
     */
    public void start() {
        int migrated = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                migrated += migrateLegacyGrinches(chunk);
            }
        }
        if (migrated > 0) {
            plugin.getLogger().info("Bylo rozpoznáno a zabezpečeno " + migrated
                    + " Grinch NPC z předchozí verze.");
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        migrateLegacyGrinches(event.getChunk());
    }

    private int migrateLegacyGrinches(Chunk chunk) {
        int migrated = 0;
        for (Entity entity : chunk.getEntities()) {
            if (isGrinch(entity) || !isLegacyMythicGrinch(entity)) continue;
            markAsGrinch(entity);
            applyNpcProtection(entity);
            migrated++;
        }
        return migrated;
    }

    /**
     * Moves the existing Grinch if one is already loaded. Otherwise it attempts
     * the real MythicMobs API and falls back to the built-in NPC on any safe failure.
     */
    public void spawn(Player player) {
        if (player == null || !player.isOnline()) return;

        Entity existing = findAndDeduplicateExisting();
        if (existing != null) {
            if (!existing.teleport(player.getLocation())) {
                RewardCommands.send(plugin, player, "§cGrinche se nepodařilo přesunout na nové místo.");
                return;
            }
            applyNpcProtection(existing);
            playSpawnFeedback(existing.getLocation());
            RewardCommands.send(plugin, player, "§aExistující Grinch byl přesunut na tvou pozici.");
            RewardCommands.send(plugin, player, "§7Pravým kliknutím otevřeš jeho vánoční menu.");
            return;
        }

        Entity grinch = spawnMythic(player.getLocation());
        boolean modelled = grinch != null;
        if (grinch == null) {
            grinch = spawnNative(player.getLocation());
        }

        if (grinch == null) {
            RewardCommands.send(plugin, player, "§cGrinche se nepodařilo vytvořit. Zkontroluj konzoli serveru.");
            return;
        }

        markAsGrinch(grinch);
        applyNpcProtection(grinch);
        playSpawnFeedback(grinch.getLocation());

        if (modelled) {
            boolean modelEngine = Bukkit.getPluginManager().isPluginEnabled("ModelEngine");
            RewardCommands.send(plugin, player, modelEngine
                    ? "§a3D Grinch s 3D modelem byl vytvořen pomocí MythicMobs a ModelEngine."
                    : "§aGrinch byl vytvořen pomocí MythicMobs. ModelEngine není zapnutý.");
        } else {
            RewardCommands.send(plugin, player, "§aGrinch byl vytvořen pomocí základního systému pluginu.");
        }
        RewardCommands.send(plugin, player, "§7Pravým kliknutím otevřeš jeho vánoční menu.");
    }

    /**
     * Removes all currently loaded Christmas Grinch entities. Unloaded chunks are
     * intentionally not force-loaded just to locate a persistent NPC.
     *
     * @return the number of removed entities
     */
    public int removeAll() {
        int removed = 0;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                for (Entity entity : chunk.getEntities()) {
                    if (!isGrinch(entity) && !isLegacyMythicGrinch(entity)) continue;
                    entity.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    private Entity findAndDeduplicateExisting() {
        Entity retained = null;
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                for (Entity entity : chunk.getEntities()) {
                    if (!isGrinch(entity) && !isLegacyMythicGrinch(entity)) continue;
                    markAsGrinch(entity);
                    applyNpcProtection(entity);
                    if (retained == null) {
                        retained = entity;
                    } else {
                        entity.remove();
                        plugin.getLogger().warning("Byl odstraněn duplicitní Grinch NPC ("
                                + entity.getUniqueId() + ").");
                    }
                }
            }
        }
        return retained;
    }

    /**
     * Uses MythicMobs' supported BukkitAPIHelper rather than dispatching a text
     * command as the player. The returned Bukkit entity is tagged by this plugin,
     * so its interaction opens the same GUI as the native fallback.
     */
    private Entity spawnMythic(Location location) {
        if (!prepareMythicApi()) return null;
        try {
            Object result = mythicSpawnMethod.invoke(mythicApiHelper, MYTHIC_MOB_ID, location.clone());
            if (result instanceof Entity entity && entity.isValid()) {
                return entity;
            }
            plugin.getLogger().warning("MythicMobs nevrátilo entitu '" + MYTHIC_MOB_ID
                    + "'. Ověř, že je mob definovaný a načtený. Používám nativního Grinche.");
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause() == null ? exception : exception.getCause();
            plugin.getLogger().log(Level.WARNING,
                    "MythicMobs nedokázalo vytvořit '" + MYTHIC_MOB_ID
                            + "'. Používám nativního Grinche.", cause);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.WARNING,
                    "Volání MythicMobs Bukkit API selhalo. Používám nativního Grinche.", exception);
        }
        return null;
    }

    /**
     * Loads the optional MythicMobs API once and caches its public helper methods.
     * This keeps per-entity legacy migration checks cheap and avoids a compile-time
     * dependency on MythicMobs.
     */
    private boolean prepareMythicApi() {
        Plugin mythicPlugin = Bukkit.getPluginManager().getPlugin("MythicMobs");
        if (mythicPlugin == null || !mythicPlugin.isEnabled()) return false;
        if (mythicApiInitialized) return mythicApiHelper != null;
        mythicApiInitialized = true;

        try {
            ClassLoader loader = mythicPlugin.getClass().getClassLoader();
            Class<?> mythicClass = Class.forName(MYTHIC_MOB_CLASS, true, loader);
            Object instance = mythicClass.getMethod("inst").invoke(null);
            if (instance == null) throw new IllegalStateException("MythicMobs instance is null.");

            mythicApiHelper = mythicClass.getMethod("getAPIHelper").invoke(instance);
            if (mythicApiHelper == null) throw new IllegalStateException("BukkitAPIHelper is null.");

            Class<?> helperClass = Class.forName(MYTHIC_API_HELPER_CLASS, true, loader);
            mythicSpawnMethod = helperClass.getMethod("spawnMythicMob", String.class, Location.class);
            mythicIsMobMethod = helperClass.getMethod("isMythicMob", Entity.class);
            mythicGetActiveMobMethod = helperClass.getMethod("getMythicMobInstance", Entity.class);

            Class<?> activeMobClass = Class.forName(MYTHIC_ACTIVE_MOB_CLASS, true, loader);
            activeMobGetTypeMethod = activeMobClass.getMethod("getType");
            Class<?> mythicMobClass = Class.forName(MYTHIC_MOB_TYPE_CLASS, true, loader);
            mythicMobGetInternalNameMethod = mythicMobClass.getMethod("getInternalName");
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            mythicApiHelper = null;
            if (!mythicLookupFailureLogged) {
                plugin.getLogger().log(Level.WARNING,
                        "MythicMobs API není dostupné pro Grinch a migraci starších NPC; použije se nativní fallback.",
                        exception);
                mythicLookupFailureLogged = true;
            }
            return false;
        }
    }

    /**
     * Detects Grinch entities created by ChristmasFeatures 1.5.4 and earlier,
     * which used MythicMobs commands and therefore did not carry our PDC marker.
     */
    private boolean isLegacyMythicGrinch(Entity entity) {
        if (!(entity instanceof LivingEntity) || isGrinch(entity) || !prepareMythicApi()) return false;
        try {
            if (!Boolean.TRUE.equals(mythicIsMobMethod.invoke(mythicApiHelper, entity))) return false;
            Object activeMob = mythicGetActiveMobMethod.invoke(mythicApiHelper, entity);
            if (activeMob == null) return false;
            Object mobType = activeMobGetTypeMethod.invoke(activeMob);
            if (mobType == null) return false;
            Object internalName = mythicMobGetInternalNameMethod.invoke(mobType);
            return isGrinchMobId(internalName == null ? null : internalName.toString());
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            if (!mythicLookupFailureLogged) {
                plugin.getLogger().log(Level.WARNING,
                        "Nepodařilo se rozpoznat starší MythicMobs Grinch NPC.", exception);
                mythicLookupFailureLogged = true;
            }
            return false;
        }
    }

    static boolean isGrinchMobId(String internalName) {
        return internalName != null && MYTHIC_MOB_ID.equalsIgnoreCase(internalName.trim());
    }

    private Entity spawnNative(Location location) {
        try {
            ZombieVillager grinch = location.getWorld().spawn(location, ZombieVillager.class);
            grinch.setAdult();
            grinch.setAI(false);
            grinch.setSilent(true);
            grinch.setInvulnerable(true);
            grinch.setPersistent(true);
            grinch.setRemoveWhenFarAway(false);
            grinch.setCanPickupItems(false);
            grinch.setCollidable(false);
            grinch.setCustomName(DISPLAY_NAME);
            grinch.setCustomNameVisible(true);

            EntityEquipment equipment = grinch.getEquipment();
            if (equipment != null) {
                // Keep the face visible; a full helmet hid the most recognizable part
                // of the fallback Grinch's green zombie-villager appearance.
                equipment.setHelmet(null);
                equipment.setChestplate(leather(Material.LEATHER_CHESTPLATE,
                        Color.fromRGB(36, 132, 52), "§aGrinchův kabátek"));
                equipment.setLeggings(leather(Material.LEATHER_LEGGINGS,
                        Color.fromRGB(25, 82, 38), "§2Zelené kalhoty"));
                equipment.setBoots(leather(Material.LEATHER_BOOTS,
                        Color.fromRGB(92, 48, 34), "§6Kožené boty"));
                equipment.setItemInMainHand(named(Material.RED_SHULKER_BOX, "§cGrinchův dárek"));
                equipment.setChestplateDropChance(0.0f);
                equipment.setLeggingsDropChance(0.0f);
                equipment.setBootsDropChance(0.0f);
                equipment.setItemInMainHandDropChance(0.0f);
            }

            markAsGrinch(grinch);
            return grinch;
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE, "Nativního Grinche se nepodařilo vytvořit.", exception);
            return null;
        }
    }

    private void markAsGrinch(Entity entity) {
        entity.getPersistentDataContainer().set(
                plugin.grinchNpcToken(), PersistentDataType.BYTE, (byte) 1);
    }

    private void applyNpcProtection(Entity entity) {
        entity.setInvulnerable(true);
        if (entity instanceof Mob mob) {
            mob.setAI(false);
            mob.setPersistent(true);
            mob.setRemoveWhenFarAway(false);
            mob.setCanPickupItems(false);
        }
        if (entity instanceof LivingEntity living) {
            living.setCollidable(false);
        }
    }

    private void playSpawnFeedback(Location location) {
        World world = location.getWorld();
        if (world == null) return;
        world.spawnParticle(Particle.SNOWFLAKE,
                location.clone().add(0, 1.0, 0), 16, 0.32, 0.45, 0.32, 0.008);
        world.spawnParticle(Particle.END_ROD, location.clone().add(0, 1.15, 0), 3,
                0.18, 0.20, 0.18, 0.002);
        world.playSound(location, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 0.45f, 1.45f);
    }

    private ItemStack leather(Material material, Color color, String name) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof LeatherArmorMeta leather) leather.setColor(color);
        meta.displayName(RewardCommands.component(name));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_DYE);
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack named(Material material, String name) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(RewardCommands.component(name));
        stack.setItemMeta(meta);
        return stack;
    }

    private boolean isGrinch(Entity entity) {
        return entity != null && entity.getPersistentDataContainer()
                .has(plugin.grinchNpcToken(), PersistentDataType.BYTE);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent event) {
        Entity clicked = event.getRightClicked();
        if (!isGrinch(clicked)) return;

        // Cancel both hands to prevent off-hand items, especially golden apples,
        // from being used on the native zombie-villager fallback.
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        World world = clicked.getWorld();
        world.playSound(clicked.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.55f, 1.25f);
        world.spawnParticle(Particle.SNOWFLAKE,
                clicked.getLocation().add(0, 1.45, 0), 6, 0.18, 0.20, 0.18, 0.004);
        plugin.grinchMenu().open(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        if (isGrinch(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCombust(EntityCombustEvent event) {
        if (isGrinch(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (isGrinch(event.getEntity())) event.setCancelled(true);
    }
}
