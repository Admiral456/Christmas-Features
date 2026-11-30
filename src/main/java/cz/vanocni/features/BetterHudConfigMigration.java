package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal text-preserving migration for BetterHud's default-hud list.
 * Only ChristmasFeatures' own previous/current IDs inside this key are changed.
 */
final class BetterHudConfigMigration {
    static final String HUD_ID = "christmas_features_hud_v2";
    static final String LEGACY_HUD_ID = "christmas_features_hud";

    private BetterHudConfigMigration() {
    }

    static String migrateDefaultHud(String yaml) {
        Pattern keyPattern = Pattern.compile("(?m)^([ \t]*)default-hud[ \t]*:(.*)$");
        Matcher keyMatcher = keyPattern.matcher(yaml);
        if (!keyMatcher.find()) {
            String separator = yaml.endsWith("\n") ? "" : "\n";
            return yaml + separator + "\ndefault-hud:\n  - " + HUD_ID + "\n";
        }

        String indentation = keyMatcher.group(1);
        String value = keyMatcher.group(2);
        Pattern inlineValue = Pattern.compile("^[ \t]*\\[(.*)\\]([ \t]*(?:#.*)?)$");
        Matcher inlineMatcher = inlineValue.matcher(value);
        int keyLineEnd = findLineEnd(yaml, keyMatcher.end());
        int contentStart = afterLineEnding(yaml, keyLineEnd);

        if (inlineMatcher.matches()) {
            List<String> entries = parseInlineList(inlineMatcher.group(1));
            String lineEnding = lineEndingOf(yaml);
            String itemIndent = indentation + "  ";
            StringBuilder replacement = new StringBuilder(indentation)
                    .append("default-hud:")
                    .append(lineEnding);
            for (String entry : entries) {
                if (!entry.equals(LEGACY_HUD_ID) && !entry.equals(HUD_ID)) {
                    replacement.append(itemIndent)
                            .append("- ")
                            .append(quoteYamlString(entry))
                            .append(lineEnding);
                }
            }
            replacement.append(itemIndent)
                    .append("- ")
                    .append(HUD_ID)
                    .append(inlineMatcher.group(2));
            if (contentStart > keyLineEnd) {
                replacement.append(yaml, keyLineEnd, contentStart);
            }
            return yaml.substring(0, keyMatcher.start())
                    + replacement
                    + yaml.substring(contentStart);
        }

        if (!value.isBlank() && !value.trim().startsWith("#")) {
            throw new IllegalArgumentException(
                    "BetterHud default-hud must be a YAML list; unsupported scalar value was not migrated."
            );
        }

        int sectionEnd = findBlockSectionEnd(yaml, contentStart, indentation.length());
        String body = yaml.substring(contentStart, sectionEnd);
        String migratedBody = listEntryPattern(LEGACY_HUD_ID).matcher(body).replaceAll("");
        if (!listEntryPattern(HUD_ID).matcher(migratedBody).find()) {
            String itemIndent = findListIndent(migratedBody);
            if (itemIndent == null) {
                itemIndent = indentation + "  ";
            }
            String ending = lineEndingOf(yaml);
            if (!migratedBody.isEmpty() && !migratedBody.endsWith("\n") && !migratedBody.endsWith("\r")) {
                migratedBody += ending;
            }
            migratedBody += itemIndent + "- " + HUD_ID + ending;
        }

        String prefix = yaml.substring(0, contentStart);
        if (contentStart == keyLineEnd) {
            prefix += lineEndingOf(yaml);
        }
        return prefix + migratedBody + yaml.substring(sectionEnd);
    }

    private static int findLineEnd(String value, int from) {
        int newline = value.indexOf('\n', from);
        return newline < 0 ? value.length() : (newline > 0 && value.charAt(newline - 1) == '\r'
                ? newline - 1 : newline);
    }

    private static int afterLineEnding(String value, int lineEnd) {
        if (lineEnd >= value.length()) {
            return lineEnd;
        }
        if (value.charAt(lineEnd) == '\r') {
            return lineEnd + (lineEnd + 1 < value.length() && value.charAt(lineEnd + 1) == '\n' ? 2 : 1);
        }
        return value.charAt(lineEnd) == '\n' ? lineEnd + 1 : lineEnd;
    }

    private static int findBlockSectionEnd(String yaml, int start, int keyIndent) {
        int cursor = start;
        while (cursor < yaml.length()) {
            int lineEnd = yaml.indexOf('\n', cursor);
            if (lineEnd < 0) {
                lineEnd = yaml.length();
            }
            String line = yaml.substring(cursor, lineEnd);
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                int indent = leadingWhitespace(line);
                // YAML permits an indentless block sequence directly below a mapping key:
                //
                // default-hud:
                // - vanilla
                // - another_hud
                //
                // Treat a sequence entry at the key's indentation as part of the list,
                // not as the next top-level section. This is BetterHud's documented style.
                if (indent < keyIndent || (indent == keyIndent && !isSequenceEntryLine(trimmed))) {
                    return cursor;
                }
            }
            cursor = lineEnd < yaml.length() ? lineEnd + 1 : lineEnd;
        }
        return yaml.length();
    }

    private static boolean isSequenceEntryLine(String trimmed) {
        return trimmed.equals("-") || trimmed.startsWith("- ") || trimmed.startsWith("-\t");
    }

    private static int leadingWhitespace(String line) {
        int index = 0;
        while (index < line.length() && (line.charAt(index) == ' ' || line.charAt(index) == '\t')) {
            index++;
        }
        return index;
    }

    private static String findListIndent(String body) {
        Matcher matcher = Pattern.compile("(?m)^([ \t]*)-[ \t]+").matcher(body);
        return matcher.find() ? matcher.group(1) : null;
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
                "(?m)^[ \t]*-[ \t]*" + scalar + "[ \t]*(?:#.*)?(?:\\r?\n|$)"
        );
    }

    private static String quoteYamlString(String value) {
        StringBuilder quoted = new StringBuilder(value.length() + 2).append('"');
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '\\' -> quoted.append("\\\\");
                case '"' -> quoted.append("\\\"");
                case '\b' -> quoted.append("\\b");
                case '\t' -> quoted.append("\\t");
                case '\n' -> quoted.append("\\n");
                case '\f' -> quoted.append("\\f");
                case '\r' -> quoted.append("\\r");
                default -> {
                    if (Character.isISOControl(character)) {
                        quoted.append(String.format(java.util.Locale.ROOT, "\\x%02X", (int) character));
                    } else {
                        quoted.append(character);
                    }
                }
            }
        }
        return quoted.append('"').toString();
    }

    private static String lineEndingOf(String yaml) {
        return yaml.contains("\r\n") ? "\r\n" : "\n";
    }
}
