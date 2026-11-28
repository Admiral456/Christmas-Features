package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

/**
 * Validates a YAML file without replacing or mutating any live configuration.
 */
final class ConfigFileSafety {
    private ConfigFileSafety() {
    }

    static void validateYaml(File file) throws IOException, InvalidConfigurationException {
        new YamlConfiguration().load(file);
    }
}
