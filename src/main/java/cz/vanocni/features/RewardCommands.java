package cz.vanocni.features;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RewardCommands {
    private static final Pattern MINI_HEX = Pattern.compile("<#([A-Fa-f0-9]{6})>");
    private static final Pattern BIRDFLOP_HEX = Pattern.compile("&#([A-Fa-f0-9]{6})");

    private RewardCommands() {}

    static void dispatch(ChristmasFeaturesPlugin plugin, List<String> commands, Player player,
                         Map<String, String> extraPlaceholders) {
        if (player == null) return;
        dispatch(plugin, commands, player.getName(), player.getUniqueId().toString(), extraPlaceholders);
    }

    static void dispatch(ChristmasFeaturesPlugin plugin, List<String> commands, String playerName,
                         String uuid, Map<String, String> extraPlaceholders) {
        if (commands == null || commands.isEmpty()) return;
        ConsoleCommandSender console = Bukkit.getConsoleSender();
        for (String raw : commands) {
            if (raw == null || raw.isBlank()) continue;
            String command = raw.replace("%player%", playerName)
                    .replace("%uuid%", uuid)
                    .replace("%display_name%", playerName);
            if (extraPlaceholders != null) {
                for (Map.Entry<String, String> entry : extraPlaceholders.entrySet()) {
                    command = command.replace("%" + entry.getKey() + "%", entry.getValue());
                }
            }
            try {
                Bukkit.dispatchCommand(console, command);
            } catch (RuntimeException exception) {
                plugin.getLogger().warning("Nepodařilo se spustit odměnový příkaz: " + command);
                plugin.getLogger().warning(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            }
        }
    }

    static void send(ChristmasFeaturesPlugin plugin, CommandSender recipient, String message) {
        if (recipient != null) recipient.sendMessage(prefixed(plugin, message));
    }

    static void broadcast(ChristmasFeaturesPlugin plugin, String message) {
        Component component = prefixed(plugin, message);
        for (Player player : Bukkit.getOnlinePlayers()) player.sendMessage(component);
        Bukkit.getConsoleSender().sendMessage(LegacyComponentSerializer.legacySection().serialize(component));
    }

    static Component prefixed(ChristmasFeaturesPlugin plugin, String message) {
        String prefix = plugin.getConfig().getString("messages.prefix", "<#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•");
        if (prefix == null || prefix.isBlank()) prefix = "<#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•";
        return component(prefix + " §7" + (message == null ? "" : message));
    }

    static String brand(ChristmasFeaturesPlugin plugin) {
        String brand = plugin.getConfig().getString(
                "messages.brand-gradient",
                "&#F2142BV&#D7263Dá&#D4AF37n&#0F7B3Ao&#2E8B57c&#F2142Be"
        );
        return brand == null || brand.isBlank() ? "Vánoce" : brand;
    }

    static String color(String input) {
        if (input == null) return "";
        String value = replaceHex(input, MINI_HEX);
        value = replaceHex(value, BIRDFLOP_HEX);
        return value.replace('&', '§');
    }

    private static String replaceHex(String input, Pattern pattern) {
        Matcher matcher = pattern.matcher(input);
        StringBuffer output = new StringBuffer();
        while (matcher.find()) {
            StringBuilder legacy = new StringBuilder("§x");
            for (char digit : matcher.group(1).toCharArray()) {
                legacy.append('§').append(digit);
            }
            matcher.appendReplacement(output, Matcher.quoteReplacement(legacy.toString()));
        }
        matcher.appendTail(output);
        return output.toString();
    }

    static Component component(String input) {
        return LegacyComponentSerializer.legacySection().deserialize(color(input));
    }
}
