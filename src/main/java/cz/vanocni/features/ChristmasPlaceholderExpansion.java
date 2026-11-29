package cz.vanocni.features;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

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
        if (player == null) return "";
        return switch (params.toLowerCase(java.util.Locale.ROOT)) {
            case "tag" -> plugin.cosmetics().tagPlaceholder(player.getUniqueId());
            case "event_active" -> Boolean.toString(plugin.events().isActive());
            case "event_name" -> plugin.events().isActive() ? plugin.events().hudType() : "";
            case "event_score" -> plugin.events().isActive() && player.isOnline()
                    ? plugin.events().hudScore(player.getPlayer()) : "";
            case "event_time" -> plugin.events().isActive()
                    ? TimeFormat.mmss(plugin.events().remainingSeconds()) : "";
            case "chatgame_active" -> Boolean.toString(plugin.chatGames().isActive());
            case "chatgame_question" -> plugin.chatGames().isActive()
                    ? plugin.chatGames().hudQuestionText() : "";
            case "chatgame_time" -> plugin.chatGames().isActive()
                    ? TimeFormat.mmss(plugin.chatGames().remainingSeconds()) : "";
            default -> null;
        };
    }
}
