package cz.vanocni.features;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Locale;

public final class ChristmasPlaceholderExpansion extends PlaceholderExpansion {
    private final ChristmasFeaturesPlugin plugin;

    public ChristmasPlaceholderExpansion(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "christmas";
    }

    @Override
    public String getAuthor() {
        return "ChristmasFeatures";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (params == null) return null;
        String key = params.toLowerCase(Locale.ROOT);
        return switch (key) {
            case "tag" -> player == null ? "" : plugin.cosmetics().tagPlaceholder(player.getUniqueId());
            case "gifts_count", "gift_count" -> Integer.toString(plugin.gifts().activeCount());
            case "gifts_enabled" -> Boolean.toString(plugin.getConfig().getBoolean("gifts.enabled", true));
            // Retain legacy placeholder names for external menus, but event hunts no longer exist.
            case "event_active" -> "false";
            case "event_name", "event_score", "event_time" -> "";
            default -> null;
        };
    }
}
