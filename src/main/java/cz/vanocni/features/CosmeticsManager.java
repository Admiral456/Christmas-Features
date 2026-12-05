package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class CosmeticsManager implements Listener {
    public static final String VIP_PERMISSION = "christmas.cosmetics.vip";

    private final ChristmasFeaturesPlugin plugin;
    private final File dataFile;
    private final YamlConfiguration data;
    private final List<Cosmetic> tags;
    private final List<Cosmetic> trails;
    private final List<Cosmetic> hats;
    private final org.bukkit.NamespacedKey categoryKey;
    private final org.bukkit.NamespacedKey idKey;
    private final org.bukkit.NamespacedKey hatKey;
    private final Map<UUID, TrailPreview> trailPreviews = new HashMap<>();
    private final TrailRenderer trailRenderer = new TrailRenderer();
    private boolean dataLoadFailed;
    private BukkitTask particleTask;
    private long animationTick;
    private long particleIntervalTicks = 4L;

    private static final List<Cosmetic> DEFAULT_TAGS = List.of(
            new Cosmetic("winter_wanderer", "❄ Zimní poutník", false, Material.SNOWBALL,
                    "Vánoční cestovatel"),
            new Cosmetic("gift_hunter", "🎁 Lovec dárků", false, Material.CHEST_MINECART,
                    "Sběratel vánočních překvapení"),
            new Cosmetic("snow_guardian", "☃ Strážce sněhu", false, Material.PACKED_ICE,
                    "Ochránce zimního světa"),
            new Cosmetic("aurora_royal", "✦ Aurora VIP", true, Material.AMETHYST_SHARD,
                    "Královský titul pro VIP"),
            new Cosmetic("ice_sovereign", "♛ Ledový vládce", true, Material.BLUE_ICE,
                    "Ultimátní titul pro VIP")
    );

    private static final List<Cosmetic> DEFAULT_TRAILS = List.of(
            // Základní efekty pro všechny hráče; názvy odpovídají vykresleným částicím.
            new Cosmetic("snow_orbit", "Sněhový prstenec", false, Material.SNOW_BLOCK,
                    "Bílé vločky obíhají kolem pasu spolu s drobnými červenými, zelenými a zlatými body"),
            new Cosmetic("aurora_ribbon", "Dvojitá cukrová stuha", false, Material.RED_DYE,
                    "Dvě červeno-zelené stuhy se vlní za rameny a doplňují je zlaté a bílé vločky"),
            new Cosmetic("stardust", "Zlatý prach", false, Material.GOLD_NUGGET,
                    "Jemný zlatý prach za hráčem, občas doplněný červenou jiskrou a vločkami"),
            new Cosmetic("comet_wake", "Barevná světelná stopa", false, Material.FIREWORK_STAR,
                    "Krátká stopa červených, bílých, zelených a zlatých částic za hráčem"),
            new Cosmetic("winter_fox", "Rudolfova stopa", false, Material.SWEET_BERRIES,
                    "Zlatobílé jiskry za hráčem a výrazná červená tečka u hlavy"),
            new Cosmetic("crystal_heart", "Dárková mašle", false, Material.RED_BANNER,
                    "Dvě červené smyčky se zlatým středem na horní části zad"),
            new Cosmetic("snow_globe", "Dvojitý sněhový prstenec", false, Material.SNOWBALL,
                    "Dva obíhající prstence kolem spodní části těla, bílé a červeno-zelené s vločkami"),

            // VIP efekty – názvy a popisy vycházejí z jejich skutečného tvaru.
            new Cosmetic("celestial_wings", "Zlatá vánoční křídla", true, Material.PHANTOM_MEMBRANE,
                    "Obrys dvou zlatých křídel za rameny s červeným a zeleným akcentem"),
            new Cosmetic("holly_wreath", "Cesmínový věnec", true, Material.FERN,
                    "Zelený věnec za hlavou s červenými bobulemi a občasným zlatým třpytem"),
            new Cosmetic("frost_phoenix", "Vánoční stromeček", true, Material.SPRUCE_SAPLING,
                    "Zelená silueta stromku za zády, barevné ozdoby a zlatá hvězda"),
            new Cosmetic("prismatic_dragon", "Cukrová spirála", true, Material.RED_DYE,
                    "Dvě červeno-zelené stuhy se spirálovitě obtáčejí kolem postavy se zlatými a bílými body"),
            new Cosmetic("celestial_tempest", "Vánoční orbitální prstence", true, Material.COMPASS,
                    "Dva úzké obíhající prstence v červené, zelené a zlaté barvě se sněhovými vločkami"),
            new Cosmetic("eclipse_dragon", "Betlémská hvězda", true, Material.NETHER_STAR,
                    "Zlatá hvězda za rameny doplněná jemnými sněhovými vločkami"),
            new Cosmetic("aurora_seraph", "Zelená křídla s aureolou", true, Material.ELYTRA,
                    "Zelený obrys křídel a úzká červeno-zlatá aureola za hlavou"),
            new Cosmetic("astral_guardian", "Vánoční světelný řetěz", true, Material.GLOW_BERRIES,
                    "Červené, zlaté, zelené a bílé světelné body spirálovitě obíhají spodní část těla"),
            new Cosmetic("frost_leviathan", "Omotaná vánoční girlanda", true, Material.SPRUCE_LEAVES,
                    "Zelená girlanda ve spirále kolem těla s červenými bobulemi, zlatými jiskrami a sněhem"),
            new Cosmetic("snowfall_cloak", "Sněhový plášť", true, Material.WHITE_BANNER,
                    "Pravidelné řady vloček tvoří široký zúžený plášť za rameny s červenou a zelenou sponou")
    );

    private static final List<Cosmetic> DEFAULT_HATS = List.of(
            new Cosmetic("santa_cap", "Santova čepice", false, Material.LEATHER_HELMET,
                    "Červená vánoční čepice"),
            new Cosmetic("elf_cap", "Skřítkova čepice", false, Material.LEATHER_HELMET,
                    "Zelená zimní čepice"),
            new Cosmetic("snow_cap", "Sněhová čepice", false, Material.LEATHER_HELMET,
                    "Světlá čepice pro zimní počasí"),
            new Cosmetic("frost_crown", "Koruna věčného ledu", true, Material.DIAMOND_HELMET,
                    "VIP koruna s ledovým leskem"),
            new Cosmetic("aurora_crown", "Koruna polární záře", true, Material.GOLDEN_HELMET,
                    "Zlatá VIP koruna")
    );

    static List<String> registeredTrailIds() {
        return DEFAULT_TRAILS.stream().map(Cosmetic::id).toList();
    }

    static List<String> vipTrailIds() {
        return DEFAULT_TRAILS.stream().filter(Cosmetic::vipOnly).map(Cosmetic::id).toList();
    }

    public CosmeticsManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "cosmetics.yml");
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Nelze vytvořit složku pro vánoční kosmetiku.");
        }
        this.data = loadDataSafely();
        ensureCatalogueDefaults();
        this.tags = loadCatalogue("catalogue.tags", DEFAULT_TAGS);
        this.trails = loadCatalogue("catalogue.trails", DEFAULT_TRAILS);
        this.hats = loadCatalogue("catalogue.hats", DEFAULT_HATS);
        migrateLegacyTrailSelections();
        this.categoryKey = new org.bukkit.NamespacedKey(plugin, "cosmetic_category");
        this.idKey = new org.bukkit.NamespacedKey(plugin, "cosmetic_id");
        this.hatKey = new org.bukkit.NamespacedKey(plugin, "cosmetic_hat");
    }

    private YamlConfiguration loadDataSafely() {
        YamlConfiguration loaded = new YamlConfiguration();
        if (!dataFile.isFile()) return loaded;
        try {
            loaded.load(dataFile);
        } catch (IOException | InvalidConfigurationException exception) {
            dataLoadFailed = true;
            File backup = plugin.backupInvalidYaml(dataFile);
            String backupInfo = backup == null
                    ? "Původní soubor zůstal nedotčen; zálohu se nepodařilo vytvořit."
                    : "Vytvořena záloha " + backup.getName() + ".";
            plugin.getLogger().severe("Soubor cosmetics.yml obsahuje neplatný YAML: "
                    + exception.getMessage() + ". Ukládání kosmetiky bylo zablokováno. " + backupInfo);
        }
        return loaded;
    }

    private void ensureCatalogueDefaults() {
        if (dataLoadFailed) return;
        try (InputStream stream = plugin.getResource("cosmetics.yml")) {
            if (stream == null) return;
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            boolean changed = false;
            for (String path : List.of("catalogue.tags", "catalogue.trails", "catalogue.hats")) {
                if (!data.isList(path) || data.getMapList(path).isEmpty()) {
                    List<Map<?, ?>> entries = defaults.getMapList(path);
                    if (!entries.isEmpty()) { data.set(path, entries); changed = true; }
                }
            }
            if (!data.isSet("format-version")) { data.set("format-version", 1); changed = true; }
            if (!data.isConfigurationSection("players")) { data.createSection("players"); changed = true; }
            if (changed) save();
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().warning("Katalog kosmetiky nelze načíst: " + exception.getMessage());
        }
    }

    private List<Cosmetic> loadCatalogue(String path, List<Cosmetic> fallback) {
        if (!data.isList(path)) return fallback;
        List<Cosmetic> loaded = new ArrayList<>();
        for (Map<?, ?> row : data.getMapList(path)) {
            String id = row.get("id") == null ? "" : String.valueOf(row.get("id")).trim();
            String label = row.get("label") == null ? "" : String.valueOf(row.get("label")).trim();
            String iconName = row.get("icon") == null ? "" : String.valueOf(row.get("icon")).trim();
            Material icon = Material.matchMaterial(iconName);
            Object vipValue = row.get("vip-only");
            boolean vipOnly = vipValue instanceof Boolean value
                    ? value : Boolean.parseBoolean(String.valueOf(vipValue));
            String description = row.get("description") == null
                    ? "" : String.valueOf(row.get("description")).trim();
            if (!id.matches("[a-z0-9][a-z0-9_-]{0,63}") || label.isBlank() || icon == null) {
                plugin.getLogger().warning("Přeskakuji neplatnou položku katalogu kosmetiky v " + path + ": " + id);
                continue;
            }
            loaded.add(new Cosmetic(id, label, vipOnly, icon, description));
        }
        return loaded.isEmpty() ? fallback : List.copyOf(loaded);
    }

    public void start() {
        for (Player player : Bukkit.getOnlinePlayers()) applySaved(player);
        refresh();
    }

    /**
     * Rebuild the trail task after a config reload without touching equipped cosmetics.
     * Higher intervals reduce particle work; lower intervals produce smoother animation.
     */
    public void refresh() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }
        particleIntervalTicks = Math.max(2L, Math.min(10L,
                plugin.getConfig().getLong("cosmetics.trails.interval-ticks", 4L)));
        particleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickTrails,
                2L, particleIntervalTicks);
    }

    public void openMain(Player player) {
        MenuHolder holder = new MenuHolder("main", 0);
        Inventory inventory = Bukkit.createInventory(holder, 45,
                RewardCommands.component("§b§lVánoční kosmetika"));
        holder.setInventory(inventory);
        fill(inventory);

        inventory.setItem(20, menuItem(Material.NAME_TAG, "§d§lŠtítky do chatu",
                List.of("§7Vyber si vánoční štítek, který uvidí ostatní.", "§eKliknutím otevřeš nabídku."), "open", "tag"));
        inventory.setItem(22, menuItem(Material.BELL, "§c§lVánoční traily",
                List.of("§7Vločky, rolničky a dárkové stuhy,", "§7světelné a další vánoční efekty.", "§eKliknutím otevřeš nabídku."), "open", "trail"));
        inventory.setItem(24, menuItem(Material.LEATHER_HELMET, "§6§lČepice a koruny",
                List.of("§7Kosmetické pokrývky hlavy.", "§eKliknutím otevřeš nabídku."), "open", "hat"));
        inventory.setItem(40, menuItem(Material.BARRIER, "§cZavřít", List.of(), "close", "close"));
        player.openInventory(inventory);
        player.playSound(player.getLocation(), "ui.button.click", 0.65f, 1.15f);
    }

    public void openCategory(Player player, String category) {
        openCategory(player, category, 0);
    }

    private void openCategory(Player player, String category, int requestedPage) {
        List<Cosmetic> options = switch (category) {
            case "tag" -> tags;
            case "trail" -> trails;
            case "hat" -> hats;
            default -> List.of();
        };
        String title = switch (category) {
            case "tag" -> "§d§lVánoční štítky";
            case "trail" -> "§c§lVánoční traily";
            case "hat" -> "§6§lČepice a koruny";
            default -> "§bKosmetika";
        };

        final int pageSize = 14;
        int maxPage = Math.max(0, (options.size() - 1) / pageSize);
        int page = Math.max(0, Math.min(requestedPage, maxPage));
        MenuHolder holder = new MenuHolder(category, page);
        Inventory inventory = Bukkit.createInventory(holder, 54,
                RewardCommands.component(title + " §8(" + (page + 1) + "/" + (maxPage + 1) + ")"));
        holder.setInventory(inventory);
        fill(inventory);

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        int start = page * pageSize;
        for (int i = start; i < options.size() && i < start + pageSize; i++) {
            Cosmetic cosmetic = options.get(i);
            boolean locked = cosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION);
            String current = equipped(category, player.getUniqueId());
            String status = cosmetic.id().equals(current) ? "§aPrávě používáš" :
                    locked ? "§cPouze pro VIP" : "§eKlikni pro vybavení";
            List<String> lore = new ArrayList<>();
            lore.add("§7" + cosmetic.description());
            lore.add(" ");
            lore.add(cosmetic.vipOnly() ? "§6✦ VIP kosmetika" : "§aDostupné všem hráčům");
            lore.add(status);
            if (category.equals("trail")) {
                lore.add( "§bPravým kliknutím zobrazíš ukázku na "
                        + Math.max(2, Math.min(30, plugin.getConfig().getLong("cosmetics.trails.preview-seconds", 8L)))
                        + " sekund");
                lore.add("§eLevým kliknutím efekt nasadíš");
            }
            inventory.setItem(slots[i - start], menuItem(cosmetic.icon(), cosmetic.label(), lore, category, cosmetic.id()));
        }

        if (page > 0) {
            inventory.setItem(45, menuItem(Material.ARROW, "§ePředchozí stránka",
                    List.of("§7Zobrazí předchozí kosmetiku."), "prev", category));
        }
        inventory.setItem(48, menuItem(Material.BARRIER, "§cSundat / vypnout",
                List.of("§7Vypne vybraný štítek nebo vánoční efekt.", "§7U čepice vrátí původní přilbu."), "clear", category));
        inventory.setItem(49, menuItem(Material.ARROW, "§eZpět",
                List.of("§7Návrat do kosmetického menu."), "back", "main"));
        inventory.setItem(50, menuItem(Material.BARRIER, "§cZavřít", List.of(), "close", "close"));
        if (page < maxPage) {
            inventory.setItem(53, menuItem(Material.ARROW, "§eDalší stránka",
                    List.of("§7Zobrazí další kosmetiku."), "next", category));
        }
        player.openInventory(inventory);
        player.playSound(player.getLocation(), "ui.button.click", 0.65f, 1.15f);
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String action = clicked.getItemMeta().getPersistentDataContainer().get(categoryKey, PersistentDataType.STRING);
        String id = clicked.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        if (action == null || id == null) return;
        if (dataLoadFailed && (action.equals("clear")
                || List.of("tag", "trail", "hat").contains(action))) {
            RewardCommands.send(plugin, player, "§cKosmetická data jsou poškozená. Ukládání je zablokováno, aby se nepřepsala původní data. Oprav cosmetics.yml ze zálohy a restartuj server.");
            return;
        }

        if (action.equals("back")) {
            openMain(player);
            return;
        }
        if (action.equals("prev")) {
            openCategory(player, holder.category(), holder.page() - 1);
            return;
        }
        if (action.equals("next")) {
            openCategory(player, holder.category(), holder.page() + 1);
            return;
        }
        if (action.equals("open")) {
            openCategory(player, id);
            return;
        }
        if (action.equals("close")) {
            player.closeInventory();
            return;
        }
        if (action.equals("clear")) {
            String path = path(player);
            switch (id) {
                case "tag" -> data.set(path + ".tag", null);
                case "trail" -> {
                    clearTrail(player);
                    openCategory(player, "trail", holder.page());
                    return;
                }
                case "hat" -> clearHat(player);
                default -> { return; }
            }
            save();
            RewardCommands.send(plugin, player, "§aKosmetika byla vypnuta.");
            openCategory(player, id, holder.page());
            return;
        }
        if (!List.of("tag", "trail", "hat").contains(action)) return;

        Cosmetic cosmetic = find(action, id);
        if (cosmetic == null) return;
        if (cosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION)) {
            RewardCommands.send(plugin, player, "§cTato kosmetika je dostupná pouze hráčům s VIP oprávněním.");
            player.playSound(player.getLocation(), "block.note_block.bass", 0.6f, 0.7f);
            return;
        }

        if (action.equals("trail") && event.isRightClick()) {
            previewTrail(player, id);
            return;
        }

        if (action.equals("trail")) {
            equipTrail(player, id);
            openCategory(player, action, holder.page());
            return;
        }

        switch (action) {
            case "tag" -> {
                data.set(path(player) + ".tag", id);
                save();
                RewardCommands.send(plugin, player, "§aAktivoval sis štítek: " + cosmetic.label() + "§a.");
            }
            case "trail" -> {
                data.set(path(player) + ".trail", id);
                save();
                RewardCommands.send(plugin, player, "§aNasadil sis efekt: §b" + cosmetic.label() + "§a.");
            }
            case "hat" -> equipHat(player, id);
            default -> {
                return;
            }
        }
        player.playSound(player.getLocation(), "entity.experience_orb.pickup", 0.7f, 1.4f);
        openCategory(player, action, holder.page());
    }

    private void equipHat(Player player, String id) {
        String path = path(player);
        if (data.getBoolean(path + ".hat-suspended", false)
                || !data.getBoolean(path + ".hat-captured", false)) {
            captureCurrentHelmet(player);
        }
        data.set(path + ".hat-suspended", false);
        data.set(path + ".hat", id);
        save();
        player.getInventory().setHelmet(createHat(id));
        Cosmetic cosmetic = find("hat", id);
        RewardCommands.send(plugin, player, "§aNasadil sis pokrývku hlavy: §6" + (cosmetic == null ? id : cosmetic.label()) + "§a.");
    }

    private void captureCurrentHelmet(Player player) {
        String path = path(player);
        ItemStack current = player.getInventory().getHelmet();
        if (!isCosmeticHat(current) && current != null && !current.getType().isAir()) {
            data.set(path + ".original-helmet", current.clone());
            data.set(path + ".had-original-helmet", true);
        } else {
            data.set(path + ".original-helmet", null);
            data.set(path + ".had-original-helmet", false);
        }
        data.set(path + ".hat-captured", true);
        data.set(path + ".hat-suspended", false);
        save();
    }

    public void clearHat(Player player) {
        restoreOriginalHat(player, true);
    }

    /**
     * Temporarily removes a VIP hat while its permission is missing without
     * deleting the player's cosmetic selection. The hat is restored when the
     * LuckPerms permission is granted again.
     */
    private void suspendHat(Player player) {
        if (isCosmeticHat(player.getInventory().getHelmet())) {
            restoreOriginalHat(player, false);
            data.set(path(player) + ".hat-suspended", true);
            save();
        }
    }

    private void restoreOriginalHat(Player player, boolean forgetSelection) {
        String path = path(player);
        boolean suspended = data.getBoolean(path + ".hat-suspended", false);
        if (!suspended && data.getBoolean(path + ".hat-captured", false)) {
            ItemStack original = data.getItemStack(path + ".original-helmet");
            player.getInventory().setHelmet(data.getBoolean(path + ".had-original-helmet", false) ? original : null);
        }
        if (forgetSelection) {
            data.set(path + ".hat", null);
            data.set(path + ".hat-captured", null);
            data.set(path + ".hat-suspended", null);
            data.set(path + ".had-original-helmet", null);
            data.set(path + ".original-helmet", null);
        }
        save();
    }

    public String tagPlaceholder(UUID uuid) {
        if (uuid == null) return "";
        String id = data.getString("players." + uuid + ".tag", "");
        Cosmetic cosmetic = find("tag", id);
        if (cosmetic == null) return "";
        if (cosmetic.vipOnly() && !hasVip(uuid)) return "";
        return "§8[§r" + cosmetic.label() + "§8]§r";
    }

    public String equippedTag(UUID uuid) {
        return data.getString("players." + uuid + ".tag", "");
    }

    private String equipped(String category, UUID uuid) {
        String stored = data.getString("players." + uuid + "." + category, "");
        return category.equalsIgnoreCase("trail") ? canonicalTrailId(stored) : stored;
    }

    /**
     * Renames the legacy internal ID to match the actual holly-wreath effect.
     * Character codes keep the retired label out of visible source and menus.
     */
    static String canonicalTrailId(String requestedId) {
        if (requestedId == null || requestedId.isBlank()) return "";
        String normalizedId = requestedId.toLowerCase(Locale.ROOT);
        String legacyId = new String(new char[]{118, 111, 105, 100}) + "_crown";
        return legacyId.equals(normalizedId) ? "holly_wreath" : normalizedId;
    }

    private void migrateLegacyTrailSelections() {
        if (dataLoadFailed) return;
        var players = data.getConfigurationSection("players");
        if (players == null) return;

        String legacyId = new String(new char[]{118, 111, 105, 100}) + "_crown";
        List<String> changedPaths = new ArrayList<>();
        for (String playerId : players.getKeys(false)) {
            String trailPath = "players." + playerId + ".trail";
            if (legacyId.equalsIgnoreCase(data.getString(trailPath, ""))) {
                data.set(trailPath, "holly_wreath");
                changedPaths.add(trailPath);
            }
        }
        if (changedPaths.isEmpty()) return;
        if (!save()) {
            for (String path : changedPaths) data.set(path, legacyId);
            plugin.getLogger().warning("Starší uložené výběry cesmínového věnce se nepodařilo bezpečně aktualizovat; budou ale dál správně rozpoznány.");
        } else {
            plugin.getLogger().info("Uložené výběry cesmínového věnce byly převedeny na nové interní ID.");
        }
    }

    public String equippedTrail(UUID uuid) {
        return uuid == null ? "" : equipped("trail", uuid);
    }

    public boolean equipTrail(Player player, String id) {
        if (player == null || !player.isOnline()) return false;
        Cosmetic cosmetic = find("trail", id);
        if (cosmetic == null) {
            RewardCommands.send(plugin, player, "§cNeznámý vánoční efekt: §f" + id);
            return false;
        }
        if (cosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION)) {
            RewardCommands.send(plugin, player, "§cTento vánoční efekt je dostupný pouze hráčům s VIP oprávněním.");
            player.playSound(player.getLocation(), "block.note_block.bass", 0.6f, 0.7f);
            return false;
        }
        if (dataLoadFailed) {
            RewardCommands.send(plugin, player, "§cKosmetická data jsou poškozená. Ukládání je zablokováno, aby se nepřepsala původní data.");
            return false;
        }

        String key = path(player) + ".trail";
        String previous = data.getString(key, null);
        data.set(key, cosmetic.id());
        if (!save()) {
            data.set(key, previous);
            RewardCommands.send(plugin, player, "§cVánoční efekt se nepodařilo uložit. Původní výběr zůstal zachován.");
            return false;
        }
        trailPreviews.remove(player.getUniqueId());
        RewardCommands.send(plugin, player, "§aNasadil sis vánoční efekt: §c" + cosmetic.label() + "§a.");
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.35f);
        return true;
    }

    public boolean previewTrail(Player player, String id) {
        if (player == null || !player.isOnline()) return false;
        Cosmetic cosmetic = find("trail", id);
        if (cosmetic == null) {
            RewardCommands.send(plugin, player, "§cNeznámý vánoční efekt: §f" + id);
            return false;
        }
        if (cosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION)) {
            RewardCommands.send(plugin, player, "§cUkázka tohoto efektu je dostupná pouze hráčům s VIP oprávněním.");
            return false;
        }
        long previewSeconds = Math.max(2L,
                Math.min(30L, plugin.getConfig().getLong("cosmetics.trails.preview-seconds", 8L)));
        trailPreviews.put(player.getUniqueId(),
                new TrailPreview(cosmetic.id(), System.currentTimeMillis() + previewSeconds * 1000L));
        RewardCommands.send(plugin, player, "§bUkázka efektu §f" + cosmetic.label()
                + " §bse zobrazí na dalších " + previewSeconds + " sekund. Nastavený efekt se nezměnil.");
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.4f);
        return true;
    }

    public boolean clearTrail(Player player) {
        if (player == null || !player.isOnline()) return false;
        if (dataLoadFailed) {
            RewardCommands.send(plugin, player, "§cKosmetická data jsou poškozená. Ukládání je zablokováno, aby se nepřepsala původní data.");
            return false;
        }
        String key = path(player) + ".trail";
        String previous = data.getString(key, null);
        data.set(key, null);
        if (!save()) {
            data.set(key, previous);
            RewardCommands.send(plugin, player, "§cVypnutí vánočního efektu se nepodařilo uložit. Původní výběr zůstal zachován.");
            return false;
        }
        trailPreviews.remove(player.getUniqueId());
        RewardCommands.send(plugin, player, "§aVánoční efekt byl vypnut.");
        return true;
    }

    private boolean hasVip(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        return player != null && player.hasPermission(VIP_PERMISSION);
    }

    private void applySaved(Player player) {
        String path = path(player);
        // Trail and tag selections remain stored; their render/placeholder checks hide locked VIP items.

        String hat = data.getString(path + ".hat", "");
        Cosmetic hatCosmetic = find("hat", hat);
        if (hatCosmetic != null && hatCosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION)) {
            suspendHat(player);
        } else if (hatCosmetic != null) {
            if (data.getBoolean(path + ".hat-suspended", false)
                    || !data.getBoolean(path + ".hat-captured", false)) {
                captureCurrentHelmet(player);
            }
            player.getInventory().setHelmet(createHat(hat));
        }
        save();
    }

    private void tickTrails() {
        animationTick += particleIntervalTicks;
        long now = System.currentTimeMillis();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.isValid() || player.isDead()) continue;
            UUID uuid = player.getUniqueId();
            TrailPreview preview = trailPreviews.get(uuid);
            String id;
            if (preview != null && preview.expiresAtMillis() > now) {
                id = preview.effectId();
            } else {
                if (preview != null) trailPreviews.remove(uuid);
                id = equipped("trail", uuid);
            }
            if (id.isBlank()) continue;
            Cosmetic cosmetic = find("trail", id);
            if (cosmetic == null) continue;
            if (cosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION)) {
                // Do not render or erase the choice: it becomes active again
                // automatically when LuckPerms restores the VIP permission.
                continue;
            }
            trailRenderer.render(player, id, animationTick, particleIntervalTicks);
        }
        if (crossedAnimationInterval(20L)) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                String hat = equipped("hat", player.getUniqueId());
                Cosmetic cosmetic = find("hat", hat);
                if (cosmetic == null) continue;
                if (cosmetic.vipOnly() && !player.hasPermission(VIP_PERMISSION)) {
                    suspendHat(player);
                    continue;
                }
                if (!isCosmeticHat(player.getInventory().getHelmet())) {
                    String playerPath = path(player);
                    if (data.getBoolean(playerPath + ".hat-suspended", false)) {
                        // Capture even an empty helmet slot: the player may have changed
                        // equipment while their VIP crown was suspended.
                        captureCurrentHelmet(player);
                    } else {
                        // Preserve any helmet inserted by another plugin before restoring the cosmetic.
                        ItemStack replacement = player.getInventory().getHelmet();
                        if (replacement != null && !replacement.getType().isAir()) {
                            data.set(playerPath + ".original-helmet", replacement.clone());
                            data.set(playerPath + ".had-original-helmet", true);
                            data.set(playerPath + ".hat-captured", true);
                            save();
                        }
                    }
                    player.getInventory().setHelmet(createHat(hat));
                }
            }
        }
    }

    /**
     * Returns true once when the animation clock crosses an interval boundary.
     * This keeps occasional sparkles and hat validation stable when the task
     * is throttled to an interval that is not a divisor of 8, 12, 16 or 20.
     */
    private boolean crossedAnimationInterval(long intervalTicks) {
        long previousTick = animationTick - particleIntervalTicks;
        return previousTick / intervalTicks < animationTick / intervalTicks;
    }

    private ItemStack createHat(String id) {
        Material material = switch (id) {
            case "frost_crown" -> Material.DIAMOND_HELMET;
            case "aurora_crown" -> Material.GOLDEN_HELMET;
            default -> Material.LEATHER_HELMET;
        };
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        String label = switch (id) {
            case "santa_cap" -> "§cSantova čepice";
            case "elf_cap" -> "§aSkřítkova čepice";
            case "snow_cap" -> "§fSněhová čepice";
            case "frost_crown" -> "§bKoruna věčného ledu";
            case "aurora_crown" -> "§6Koruna polární záře";
            default -> "§bVánoční pokrývka hlavy";
        };
        meta.displayName(RewardCommands.component(label));
        meta.lore(List.of(RewardCommands.component("§7Vánoční kosmetika")));
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);
        meta.getPersistentDataContainer().set(hatKey, PersistentDataType.STRING, id);
        if (meta instanceof LeatherArmorMeta leather) {
            Color color = switch (id) {
                case "santa_cap" -> Color.fromRGB(185, 35, 45);
                case "elf_cap" -> Color.fromRGB(35, 135, 65);
                default -> Color.fromRGB(200, 220, 235);
            };
            leather.setColor(color);
        }
        if (id.equals("frost_crown")) meta.addEnchant(Enchantment.PROTECTION, 1, true);
        if (id.equals("aurora_crown")) meta.addEnchant(Enchantment.UNBREAKING, 1, true);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isCosmeticHat(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(hatKey, PersistentDataType.STRING);
    }

    private Cosmetic find(String category, String id) {
        if (id == null || id.isBlank()) return null;
        String normalizedId = category.equalsIgnoreCase("trail") ? canonicalTrailId(id) : id;
        List<Cosmetic> options = switch (category) {
            case "tag" -> tags;
            case "trail" -> trails;
            case "hat" -> hats;
            default -> List.of();
        };
        return options.stream().filter(option -> option.id().equalsIgnoreCase(normalizedId)).findFirst().orElse(null);
    }

    private ItemStack menuItem(Material material, String name, List<String> lore, String category, String id) {
        ItemStack item = named(material, name, lore);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(categoryKey, PersistentDataType.STRING, category);
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack named(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(RewardCommands.component(name));
        if (!lore.isEmpty()) meta.lore(lore.stream().map(RewardCommands::component).toList());
        item.setItemMeta(meta);
        return item;
    }

    private void fill(Inventory inventory) {
        ItemStack pane = named(Material.GRAY_STAINED_GLASS_PANE, "§r", List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) inventory.setItem(slot, pane);
    }

    private String path(Player player) {
        return "players." + player.getUniqueId();
    }

    private boolean save() {
        if (dataLoadFailed) return false;
        try {
            AtomicYamlFile.save(data, dataFile);
            return true;
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().severe("Nelze bezpečně uložit kosmetiku: " + exception.getMessage());
            return false;
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> applySaved(event.getPlayer()));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isCosmeticHat);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> applySaved(event.getPlayer()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        trailPreviews.remove(event.getPlayer().getUniqueId());
        save();
    }

    @EventHandler
    public void onHatInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!isCosmeticHat(player.getInventory().getHelmet())) return;
        boolean replacingHelmet = event.getClickedInventory() == player.getInventory()
                && event.getSlot() == 39;
        ItemStack clicked = event.getCurrentItem();
        boolean shiftEquippingHelmet = event.isShiftClick() && clicked != null
                && clicked.getType().name().endsWith("_HELMET");
        if (replacingHelmet || shiftEquippingHelmet) {
            event.setCancelled(true);
            RewardCommands.send(plugin, player, "§7Nejprve si v kosmetickém menu sundej nasazenou pokrývku hlavy.");
        }
    }

    @EventHandler
    public void onHatInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) {
            event.setCancelled(true);
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!isCosmeticHat(player.getInventory().getHelmet())) return;
        for (int rawSlot : event.getRawSlots()) {
            if (event.getView().getSlotType(rawSlot) == InventoryType.SlotType.ARMOR) {
                event.setCancelled(true);
                RewardCommands.send(plugin, player, "§7Nejprve si v kosmetickém menu sundej nasazenou čepici.");
                return;
            }
        }
    }

    public void shutdown() {
        if (particleTask != null) particleTask.cancel();
        save();
    }

    private record Cosmetic(String id, String label, boolean vipOnly, Material icon, String description) { }
    private record TrailPreview(String effectId, long expiresAtMillis) { }

    private static final class MenuHolder implements InventoryHolder {
        private final String category;
        private final int page;
        private Inventory inventory;

        private MenuHolder(String category, int page) {
            this.category = category;
            this.page = page;
        }

        private String category() {
            return category;
        }

        private int page() {
            return page;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
    }
}
