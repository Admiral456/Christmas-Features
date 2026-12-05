package cz.vanocni.features;

import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.Objects;

/** Small, conservative helpers for migrating plugin-owned configuration. */
final class ConfigMigration {
    private ConfigMigration() {
    }

    static boolean setDefaultIfMissing(ConfigurationSection config, String path, Object defaultValue) {
        if (config.isSet(path)) return false;
        config.set(path, defaultValue);
        return true;
    }

    static boolean removeIfPresent(ConfigurationSection config, String path) {
        if (!config.isSet(path)) return false;
        config.set(path, null);
        return true;
    }

    static boolean replaceRetiredPrefixBrand(
            ConfigurationSection config,
            String path,
            String replacementValue
    ) {
        if (!config.isSet(path)) return false;
        String configuredValue = config.getString(path);
        if (configuredValue == null) return false;
        String retiredToken = new String(new char[]{86, 111, 105, 100});
        if (!configuredValue.toLowerCase(Locale.ROOT).contains(retiredToken.toLowerCase(Locale.ROOT))) {
            return false;
        }
        config.set(path, replacementValue);
        return true;
    }

    static boolean replaceIfEquals(
            ConfigurationSection config,
            String path,
            Object expectedValue,
            Object replacementValue
    ) {
        if (!config.isSet(path) || !Objects.equals(config.get(path), expectedValue)) return false;
        config.set(path, replacementValue);
        return true;
    }

    static boolean removeIfEquals(ConfigurationSection config, String path, Object expectedValue) {
        if (!config.isSet(path) || !Objects.equals(config.get(path), expectedValue)) return false;
        config.set(path, null);
        return true;
    }
}
