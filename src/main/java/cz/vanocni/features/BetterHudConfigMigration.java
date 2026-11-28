package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal text-preserving migration for BetterHud's default-hud list.
 * Only ChristmasFeatures' own previous/current IDs are changed.
 */
final class BetterHudConfigMigration {
    static final String HUD_ID = "christmas_features_hud_v2";
    static final String LEGACY_HUD_ID = "christmas_features_hud";

    private BetterHudConfigMigration() {
    }

    static String migrateDefaultHud(String yaml) {
        Pattern inlineList = Pattern.compile(
                "(?m)^([ \\t]*)default-hud\\s*:\\s*\\[(.*?)\\]([ \\t]*(?:#.*)?)$"
        );
        Matcher inline = inlineList.matcher(yaml);
        if (inline.find()) {
            List<String> entries = parseInlineList(inline.group(2));
            String key = inline.group(1) + "default-hud:";
            String indent = inline.group(1) + "  ";
            StringBuilder replacement = new StringBuilder(key).append('\n');

            for (String entry : entries) {
                if (!entry.equals(LEGACY_HUD_ID) && !entry.equals(HUD_ID)) {
                    replacement.append(indent).append("- ").append(quoteYamlString(entry)).append('\n');
                }
            }
            replacement.append(indent).append("- ").append(HUD_ID).append(inline.group(3));
            return inline.replaceFirst(Matcher.quoteReplacement(replacement.toString()));
        }

        Pattern legacyEntry = listEntryPattern(LEGACY_HUD_ID);
        String updated = legacyEntry.matcher(yaml).replaceAll("");

        if (listEntryPattern(HUD_ID).matcher(updated).find()) {
            return updated;
        }

        Pattern key = Pattern.compile("(?m)^([ \\t]*)default-hud\\s*:(?:[ \\t]*(?:#.*)?)$");
        Matcher matcher = key.matcher(updated);
        if (matcher.find()) {
            String keyLine = matcher.group();
            String tail = updated.substring(matcher.end());
            Matcher existingEntry = Pattern.compile("(?m)^([ \\t]*)-[ \\t]+").matcher(tail);
            String indent = existingEntry.find() ? existingEntry.group(1) : matcher.group(1) + "  ";
            String insertion = keyLine + "\n" + indent + "- " + HUD_ID;
            return updated.substring(0, matcher.start()) + insertion + tail;
        }

        String separator = updated.endsWith("\n") ? "" : "\n";
        return updated + separator + "\ndefault-hud:\n  - " + HUD_ID + "\n";
    }

    private static List<String> parseInlineList(String contents) {
        YamlConfiguration parsed = new YamlConfiguration();
        try {
            parsed.loadFromString("default-hud: [" + contents + "]\n");
        } catch (InvalidConfigurationException exception) {
            throw new IllegalArgumentException("BetterHud default-hud inline list is invalid.", exception);
        }

        List<?> rawEntries = parsed.getList("default-hud");
        if (rawEntries == null) {
            throw new IllegalArgumentException("BetterHud default-hud must be a YAML list.");
        }

        List<String> entries = new ArrayList<>(rawEntries.size());
        for (Object entry : rawEntries) {
            if (!(entry instanceof String value)) {
                throw new IllegalArgumentException(
                        "BetterHud default-hud contains a non-string value; it was not migrated."
                );
            }
            entries.add(value);
        }
        return entries;
    }

    private static Pattern listEntryPattern(String id) {
        String scalar = "(?:" + Pattern.quote(id)
                + "|\"" + Pattern.quote(id) + "\""
                + "|'" + Pattern.quote(id) + "')";
        return Pattern.compile(
                "(?m)^[ \\t]*-[ \\t]*" + scalar + "[ \\t]*(?:#.*)?(?:\\r?\\n|$)"
        );
    }

    private static String quoteYamlString(String value) {
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t")
                + "\"";
    }
}
