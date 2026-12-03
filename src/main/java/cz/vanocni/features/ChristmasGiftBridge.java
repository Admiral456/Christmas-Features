package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;

/**
 * Obtains the real, tagged reward item through ChristmasGift's public give command.
 * No clone chest is constructed here; the exact ItemStack created by ChristmasGift
 * is moved from a temporary inventory slot into the world ItemDisplay.
 */
final class ChristmasGiftBridge {
    private final ChristmasFeaturesPlugin plugin;
    private boolean warned;

    ChristmasGiftBridge(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("ChristmasGift")
                && Bukkit.getPluginCommand("christmasgift") != null;
    }

    ItemStack createGift(Player recipient) {
        if (recipient == null || !recipient.isOnline() || !isAvailable()) {
            warnOnce("ChristmasGift není dostupný. Světové dárky zůstanou zatím nevyhodnocené.");
            return null;
        }

        PlayerInventory inventory = recipient.getInventory();
        if (!hasEmptyStorageSlot(inventory)) {
            return null;
        }

        ItemStack[] before = cloneItems(inventory.getStorageContents());
        PluginCommand command = Bukkit.getPluginCommand("christmasgift");
        if (command == null) {
            warnOnce("ChristmasGift nenašel příkaz /christmasgift. Světové dárky zůstávají pozastavené.");
            return null;
        }

        try {
            Player silentSender = silentAdminSender(recipient);
            boolean handled = command.execute(
                    silentSender,
                    "christmasgift",
                    new String[]{"give", "1", recipient.getName()}
            );
            if (!handled) {
                warnOnce("Příkaz ChristmasGift /christmasgift give nebyl přijat. Světové dárky zůstávají pozastavené.");
                return null;
            }
        } catch (RuntimeException | LinkageError exception) {
            warnOnce("Předání dárku přes ChristmasGift selhalo: "
                    + exception.getClass().getSimpleName() + ": " + exception.getMessage());
            return null;
        }

        ItemStack[] after = inventory.getStorageContents();
        for (int slot = 0; slot < after.length; slot++) {
            ItemStack current = after[slot];
            if (current == null || current.getType() != Material.CHEST || !current.hasItemMeta()) {
                continue;
            }

            ItemStack previous = slot < before.length ? before[slot] : null;
            int previousAmount = previous == null ? 0 : previous.getAmount();
            boolean changed = previous == null
                    || !previous.isSimilar(current)
                    || current.getAmount() > previousAmount;
            if (!changed) continue;

            // This stack was just created by ChristmasGift itself. Keep its
            // persistent tag and all plugin metadata intact while styling it.
            ItemStack gift = current.clone();
            gift.setAmount(1);
            localizeAppearance(gift);

            if (current.getAmount() <= 1) {
                inventory.setItem(slot, null);
            } else {
                ItemStack remainder = current.clone();
                remainder.setAmount(current.getAmount() - 1);
                inventory.setItem(slot, remainder);
            }
            return gift;
        }

        warnOnce("ChristmasGift příkaz proběhl, ale v inventáři hráče "
                + recipient.getName() + " nebyla nalezena nová dárková truhla. "
                + "Pro jistotu nebyl vytvořen žádný náhradní předmět.");
        return null;
    }

    private void localizeAppearance(ItemStack gift) {
        ItemMeta meta = gift.getItemMeta();
        if (meta == null) return;

        meta.setDisplayName("§c§lVánoční dárek");
        meta.setLore(List.of(
                "§7Pravým tlačítkem dárek otevřeš.",
                "§7Uvnitř na tebe čeká vánoční odměna."
        ));
        meta.setItemModel(new NamespacedKey(plugin, "world_gift"));
        gift.setItemMeta(meta);
    }

    private boolean hasEmptyStorageSlot(PlayerInventory inventory) {
        for (ItemStack item : inventory.getStorageContents()) {
            if (item == null || item.getType().isAir()) return true;
        }
        return false;
    }

    private ItemStack[] cloneItems(ItemStack[] contents) {
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            copy[i] = contents[i] == null ? null : contents[i].clone();
        }
        return copy;
    }

    private Player silentAdminSender(Player recipient) {
        InvocationHandler handler = (proxy, method, args) -> {
            String name = method.getName();
            if (name.equals("hasPermission") || name.equals("isPermissionSet") || name.equals("isOp")) {
                return true;
            }
            if (name.equals("sendMessage")) return null;
            if (name.equals("equals")) {
                return args != null && args.length == 1
                        && (args[0] == recipient || recipient.equals(args[0]));
            }
            if (name.equals("hashCode")) return recipient.hashCode();
            if (name.equals("toString")) return "ChristmasFeatures silent command sender";
            try {
                return method.invoke(recipient, args);
            } catch (InvocationTargetException exception) {
                throw exception.getCause();
            }
        };

        return (Player) Proxy.newProxyInstance(
                Player.class.getClassLoader(),
                new Class<?>[]{Player.class},
                handler
        );
    }

    private void warnOnce(String message) {
        if (warned) return;
        warned = true;
        plugin.getLogger().warning(message);
    }
}
