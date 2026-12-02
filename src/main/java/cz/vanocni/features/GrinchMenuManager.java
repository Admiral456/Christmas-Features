package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Map;

public final class GrinchMenuManager implements Listener {
    private final ChristmasFeaturesPlugin plugin;

    public GrinchMenuManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        GrinchMenuHolder holder = new GrinchMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, 45,
                RewardCommands.component("§2§lGRINCH §8| §fVánoční průvodce"));
        holder.setInventory(inventory);
        decorate(inventory);

        inventory.setItem(11, giftItem(player));
        inventory.setItem(15, item(Material.LANTERN, "§b§lDárky v jeskyních",
                List.of("§7Některé balíčky se objeví také",
                        "§7pod zemí, v jeskyních a dutinách.",
                        "§eVydej se je hledat.")));
        inventory.setItem(22, item(Material.NETHER_STAR, "§6§lGrinchův stánek",
                List.of("§7Vítej v Grinchově vánočním koutku.", "§7Najdi ukryté dárky a vyber si", "§7vánoční vzhled podle svého gusta.")));
        inventory.setItem(29, item(Material.NAME_TAG, "§d§lVánoční štítky do chatu",
                List.of("§7Vyber si vánoční štítek, který uvidí ostatní.", "§eKliknutím otevřeš nabídku.")));
        inventory.setItem(31, item(Material.BELL, "§c§lVánoční traily",
                List.of("§7Sněhové vločky, rolničky a dárkové stuhy.", "§7Vyber si efekt, který tě bude doprovázet.", "§eKliknutím otevřeš nabídku trailů.")));
        inventory.setItem(33, questItem());
        inventory.setItem(40, item(Material.BARRIER, "§cZavřít", List.of("§7Zavře vánoční menu.")));

        player.openInventory(inventory);
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_CHEST_OPEN, 0.7f, 1.2f);
    }

    private void decorate(Inventory inventory) {
        ItemStack center = named(Material.GRAY_STAINED_GLASS_PANE, "§r", List.of());
        ItemStack green = named(Material.GREEN_STAINED_GLASS_PANE, "§r", List.of());
        ItemStack red = named(Material.RED_STAINED_GLASS_PANE, "§r", List.of());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            int row = slot / 9;
            int column = slot % 9;
            boolean edge = row == 0 || row == 4 || column == 0 || column == 8;
            inventory.setItem(slot, !edge ? center : ((slot + row) % 2 == 0 ? green : red));
        }
    }

    private ItemStack giftItem(Player player) {
        boolean enabled = plugin.getConfig().getBoolean("gifts.enabled", true);
        int chance = plugin.gifts().chunkSpawnChancePercent();
        boolean giftReady = plugin.gifts().isChristmasGiftReady();
        return item(Material.CHEST, "§c§lVánoční dárky",
                List.of(
                        enabled ? "§7Dárky se náhodně objevují po světě." : "§cNáhodné objevování je vypnuté.",
                        "§7Šance při prvním načtení chunku: §f" + chance + " %",
                        "§7Aktuálně načtené: §f" + plugin.gifts().activeCount(),
                        "§7Některé dárky najdeš také v jeskyních.",
                        giftReady ? "§aOdměny zajišťuje ChristmasGift." : "§cChristmasGift není připravený.",
                        "§eDárek sebereš přiblížením a otevřeš pravým tlačítkem."
                ));
    }

    private ItemStack questItem() {
        String command = plugin.getConfig().getString("grinch.menu.quests-command", "").trim();
        if (command.isEmpty()) {
            return item(Material.WRITABLE_BOOK, "§a§lGrinchovy úkoly",
                    List.of("§7Tato nabídka zatím není propojená", "§7systémem vánočních úkolů.", "§8Nabídka zatím není dostupná."));
        }
        return item(Material.WRITABLE_BOOK, "§a§lGrinchovy úkoly",
                List.of("§7Otevře nabídku vánočních úkolů.", "§eKlikni pro otevření."));
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof GrinchMenuHolder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        switch (event.getRawSlot()) {
            case 11 -> showGiftInfo(player);
            case 15 -> showCaveInfo(player);
            case 29 -> dispatchConfiguredPage(player, "grinch.menu.tags-command",
                    "§eVánoční štítky do chatu zatím nejsou nastavené.");
            case 31 -> openTrailMenu(player);
            case 33 -> dispatchConfiguredPage(player, "grinch.menu.quests-command",
                    "§eGrinchovy úkoly zatím nejsou dostupné.");
            case 40 -> {
                player.closeInventory();
                player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 0.6f, 1.0f);
            }
            default -> { }
        }
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof GrinchMenuHolder) {
            event.setCancelled(true);
        }
    }

    private void showGiftInfo(Player player) {
        player.closeInventory();
        int chance = plugin.gifts().chunkSpawnChancePercent();
        RewardCommands.send(plugin, player,
                "§cV každém nově načteném chunku je §f" + chance
                        + "% §cšance na vánoční dárek. Přibliž se k němu a seber ho.");
        if (plugin.gifts().isChristmasGiftReady()) {
            RewardCommands.send(plugin, player,
                    "§7V inventáři ho otevři pravým tlačítkem. O ruletu a odměny se postará ChristmasGift.");
        } else {
            RewardCommands.send(plugin, player,
                    "§cChristmasGift není připravený, nové dárky se proto zatím neobjevují.");
        }
    }

    private void showCaveInfo(Player player) {
        player.closeInventory();
        RewardCommands.send(plugin, player,
                "§bProzkoumej i jeskyně. Některé dárky se objeví pod zemí, vždy na bezpečném povrchu.");
    }

    private void openTrailMenu(Player player) {
        String command = plugin.getConfig().getString("grinch.menu.trails-command", "").trim();
        if (Bukkit.getPluginManager().isPluginEnabled("DeluxeMenus") && !command.isEmpty()) {
            String resolved = command
                    .replace("%player%", player.getName())
                    .replace("%uuid%", player.getUniqueId().toString());
            if (resolved.startsWith("/")) resolved = resolved.substring(1);
            player.closeInventory();
            if (Bukkit.dispatchCommand(Bukkit.getConsoleSender(), resolved)) return;
            RewardCommands.send(plugin, player, "§eNabídku DeluxeMenus se nepodařilo otevřít. Zobrazím vestavěný výběr.");
        }
        player.closeInventory();
        plugin.cosmetics().openCategory(player, "trail");
    }

    private void dispatchConfiguredPage(Player player, String configPath, String missingMessage) {
        String command = plugin.getConfig().getString(configPath, "").trim();
        if (command.isEmpty()) {
            RewardCommands.send(plugin, player, missingMessage);
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.8f);
            return;
        }
        if (command.startsWith("/")) command = command.substring(1);
        // Close the Grinch screen first. The configured command may open another GUI
        // (for example DeluxeMenus), which must not be closed immediately afterwards.
        player.closeInventory();
        RewardCommands.dispatch(plugin, List.of(command), player, Map.of());
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(RewardCommands.component(name));
        if (!lore.isEmpty()) meta.lore(lore.stream().map(RewardCommands::component).toList());
        stack.setItemMeta(meta);
        return stack;
    }

    private ItemStack named(Material material, String name, List<String> lore) {
        return item(material, name, lore);
    }

    private static final class GrinchMenuHolder implements InventoryHolder {
        private Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }

        private void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }
    }
}
