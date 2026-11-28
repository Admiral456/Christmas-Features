package cz.vanocni.features;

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
        Pattern inlineList = Pattern.compile("(?m)^([ \\t]*)default-hud\\s*:\\s*\\[(.*?)\\](\\s*(?:#.*)?)$");
        Matcher inline = inlineList.matcher(yaml);
        if (inline.find()) {
            String key = inline.group(1) + "default-hud:";
            String indent = inline.group(1) + "  ";
            String contents = inline.group(2).trim();
            StringBuilder replacement = new StringBuilder(key).append('\n');
            if (!contents.isEmpty()) {
                for (String entry : contents.split(",")) {
                    String value = entry.trim();
                    String plain = value.replace("\"", "").replace("'", "");
                    if (!value.isEmpty() && !plain.equals(LEGACY_HUD_ID) && !plain.equals(HUD_ID)) {
                        replacement.append(indent).append("- ").append(value).append('\n');
                    }
                }
            }
            replacement.append(indent).append("- ").append(HUD_ID).append(inline.group(3));
            return inline.replaceFirst(Matcher.quoteReplacement(replacement.toString()));
        }

        Pattern legacyEntry = Pattern.compile(
                "(?m)^[ \\t]*-[ \\t]*" + Pattern.quote(LEGACY_HUD_ID) + "[ \\t]*(?:\\r?\n|$)");
        String updated = legacyEntry.matcher(yaml).replaceAll("");

        Pattern activeEntry = Pattern.compile(
                "(?m)^[ \\t]*-[ \\t]*" + Pattern.quote(HUD_ID) + "[ \\t]*$");
        if (activeEntry.matcher(updated).find()) {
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
}
