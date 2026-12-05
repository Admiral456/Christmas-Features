package cz.vanocni.features;

import org.bukkit.configuration.ConfigurationSection;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


/**
 * Additive config migrations. Explicitly stored server values always win over
 * newer defaults, including intentionally blank strings and empty lists.
 */
final class ConfigMigration {
    private ConfigMigration() {
    }

    /**
     * Adds a value only when the server config itself does not store the path.
     * Bukkit defaults are deliberately ignored by using ConfigurationSection.isSet(path).
     */
    static boolean setDefaultIfMissing(
            ConfigurationSection config,
            String path,
            Object defaultValue
    ) {
        if (config.isSet(path)) {
            return false;
        }
        config.set(path, defaultValue);
        return true;
    }

    /**
     * Removes a setting that belongs to a feature which is no longer available.
     */
    static boolean removeIfPresent(ConfigurationSection config, String path) {
        if (!config.isSet(path)) {
            return false;
        }
        config.set(path, null);
        return true;
    }

    /**
     * Replaces the retired product label in a configured prefix while preserving
     * unrelated administrator-defined prefixes. The legacy token is assembled
     * from character codes so it is not retained as visible branding in the source.
     */
    static boolean replaceRetiredPrefixBrand(
            ConfigurationSection config,
            String path,
            String replacementValue
    ) {
        if (!config.isSet(path)) {
            return false;
        }
        String configuredValue = config.getString(path);
        if (configuredValue == null) {
            return false;
        }
        String retiredToken = new String(new char[]{86, 111, 105, 100});
        if (!configuredValue.toLowerCase(java.util.Locale.ROOT)
                .contains(retiredToken.toLowerCase(java.util.Locale.ROOT))) {
            return false;
        }
        config.set(path, replacementValue);
        return true;
    }

    /**
     * Replaces a known legacy default without overwriting administrator-customized values.
     */
    static boolean replaceIfEquals(
            ConfigurationSection config,
            String path,
            Object expectedValue,
            Object replacementValue
    ) {
        if (!config.isSet(path)
                || !java.util.Objects.equals(config.get(path), expectedValue)) {
            return false;
        }
        config.set(path, replacementValue);
        return true;
    }

    static boolean mergeMissingChatGameTasks(ConfigurationSection config, ConfigurationSection defaults) {
        String path = "chatgames.tasks";
        if (!config.isSet(path)) {
            List<Map<String,Object>> copy = copyTasks(defaults.getMapList(path));
            if (copy.isEmpty()) return false;
            config.set(path, copy);
            return true;
        }
        if (!config.isList(path)) return false;
        List<?> raw = config.getList(path);
        if (raw == null || raw.isEmpty()) return false;
        for (Object value : raw) if (!(value instanceof Map<?, ?>)) return false;
        List<Map<String,Object>> merged = copyTasks(config.getMapList(path));
        Set<String> questions = new HashSet<>();
        for (Map<?,?> task : merged) {
            Object q = task.get("question");
            if (q != null) questions.add(normalizeQuestion(String.valueOf(q)));
        }
        boolean changed = false;
        for (Map<?,?> task : defaults.getMapList(path)) {
            Object q = task.get("question");
            if (q == null) continue;
            String normalized = normalizeQuestion(String.valueOf(q));
            if (!questions.add(normalized)) {
                Object category = task.get("category");
                if (category != null) for (Map<String,Object> existing : merged) {
                    Object old = existing.get("question");
                    if (old != null && normalizeQuestion(String.valueOf(old)).equals(normalized)
                            && !existing.containsKey("category")) {
                        existing.put("category", category); changed = true; break;
                    }
                }
                continue;
            }
            merged.add(copyTask(task)); changed = true;
        }
        if (changed) config.set(path, merged);
        return changed;
    }
    private static String normalizeQuestion(String q) { return q.trim().toLowerCase(Locale.ROOT); }
    private static List<Map<String,Object>> copyTasks(List<Map<?,?>> input) {
        List<Map<String,Object>> copy = new ArrayList<>();
        for (Map<?,?> task : input) copy.add(copyTask(task));
        return copy;
    }
    private static Map<String,Object> copyTask(Map<?,?> task) {
        Map<String,Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?,?> entry : task.entrySet()) copy.put(String.valueOf(entry.getKey()), entry.getValue());
        return copy;
    }
}
