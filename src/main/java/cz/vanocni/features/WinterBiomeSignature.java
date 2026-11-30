package cz.vanocni.features;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Stable marker for the biome-transforming parts of the winter configuration.
 * Cosmetic and unrelated plugin settings deliberately do not affect it.
 */
final class WinterBiomeSignature {
    static final String EXTERNAL_MANAGED = "winter-external-managed-v1";
    private static final String VERSION = "winter-biome-v3";

    private WinterBiomeSignature() {
    }

    static String create(String targetBiome, String worldId, List<String> preservedBiomes,
                         List<String> selectedWorlds) {
        StringBuilder canonical = new StringBuilder(VERSION).append('\n');
        appendValue(canonical, normalize(targetBiome));
        appendValue(canonical, normalize(worldId));
        appendList(canonical, preservedBiomes);
        // The selected-world set changes which chunks are supposed to be managed.
        // Include it so re-adding a world invalidates stale markers and reapplies winter.
        appendList(canonical, selectedWorlds);

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return VERSION + ":" + java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }

    private static void appendList(StringBuilder canonical, List<String> values) {
        TreeSet<String> normalized = new TreeSet<>();
        if (values != null) {
            for (String value : values) {
                String item = normalize(value);
                if (!item.isEmpty()) normalized.add(item);
            }
        }
        canonical.append(normalized.size()).append('\n');
        for (String value : normalized) {
            appendValue(canonical, value);
        }
    }

    private static void appendValue(StringBuilder canonical, String value) {
        canonical.append(value.length()).append(':').append(value).append('\n');
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
