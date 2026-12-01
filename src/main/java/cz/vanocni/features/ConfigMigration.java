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

    /**
     * Appends new default ChatGames tasks to an existing non-empty custom list.
     *
     * A missing list is initialized from defaults. An intentionally empty list,
     * a malformed list, or a list containing non-map entries is left untouched.
     */
    static boolean mergeMissingChatGameTasks(
            ConfigurationSection config,
            ConfigurationSection defaults
    ) {
        final String path = "chatgames.tasks";
        if (!config.isSet(path)) {
            List<Map<String, Object>> defaultTasks = copyTasks(defaults.getMapList(path));
            if (defaultTasks.isEmpty()) {
                return false;
            }
            config.set(path, defaultTasks);
            return true;
        }

        if (!config.isList(path)) {
            return false;
        }

        List<?> rawExisting = config.getList(path);
        if (rawExisting == null || rawExisting.isEmpty()) {
            return false;
        }
        for (Object task : rawExisting) {
            if (!(task instanceof Map<?, ?>)) {
                return false;
            }
        }

        List<Map<String, Object>> merged = copyTasks(config.getMapList(path));
        Set<String> existingQuestions = new HashSet<>();
        for (Map<?, ?> task : merged) {
            Object question = task.get("question");
            if (question != null) {
                existingQuestions.add(normalizeQuestion(String.valueOf(question)));
            }
        }

        boolean changed = false;
        for (Map<?, ?> task : defaults.getMapList(path)) {
            Object question = task.get("question");
            if (question == null) {
                continue;
            }
            String normalized = normalizeQuestion(String.valueOf(question));
            if (!existingQuestions.add(normalized)) {
                // Older defaults may already be present without category metadata.
                // Keep their server-owned answers/aliases but tag matching Christmas
                // questions so the new runtime filter does not discard them.
                Object category = task.get("category");
                if (category != null) {
                    for (Map<String, Object> existing : merged) {
                        Object existingQuestion = existing.get("question");
                        if (existingQuestion == null
                                || !normalizeQuestion(String.valueOf(existingQuestion)).equals(normalized)
                                || existing.containsKey("category")) {
                            continue;
                        }
                        existing.put("category", category);
                        changed = true;
                        break;
                    }
                }
                continue;
            }
            merged.add(copyTask(task));
            changed = true;
        }

        if (changed) {
            config.set(path, merged);
        }
        return changed;
    }

    private static String normalizeQuestion(String question) {
        return question.trim().toLowerCase(Locale.ROOT);
    }

    private static List<Map<String, Object>> copyTasks(List<Map<?, ?>> tasks) {
        List<Map<String, Object>> copies = new ArrayList<>(tasks.size());
        for (Map<?, ?> task : tasks) {
            copies.add(copyTask(task));
        }
        return copies;
    }

    private static Map<String, Object> copyTask(Map<?, ?> task) {
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : task.entrySet()) {
            copy.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return copy;
    }
}
