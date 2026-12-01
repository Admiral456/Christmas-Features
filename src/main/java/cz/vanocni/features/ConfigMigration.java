package cz.vanocni.features;

import org.bukkit.configuration.ConfigurationSection;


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

}
