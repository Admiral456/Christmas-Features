package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigFileSafetyTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void acceptsValidYamlWithoutChangingItsContents() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        String original = "winter:\n  enabled: true\nevents:\n  gifts:\n    spawn-count: 10\n";
        Files.writeString(config, original);

        assertDoesNotThrow(() -> ConfigFileSafety.validateYaml(config.toFile()));
        assertEquals(original, Files.readString(config));
    }

    @Test
    void rejectsMalformedYamlWithoutChangingItsContents() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        String original = "winter: [unterminated\n";
        Files.writeString(config, original);

        assertThrows(
                InvalidConfigurationException.class,
                () -> ConfigFileSafety.validateYaml(config.toFile())
        );
        assertEquals(original, Files.readString(config));
    }

    @Test
    void rejectsMissingConfigFile() {
        File missing = temporaryDirectory.resolve("missing.yml").toFile();
        assertThrows(IOException.class, () -> ConfigFileSafety.validateYaml(missing));
    }
}
