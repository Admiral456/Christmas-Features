package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AtomicYamlFileTest {
    @TempDir
    Path tempDir;

    @Test
    void replacesExistingYamlWithCompleteValidContent() throws Exception {
        Path target = tempDir.resolve("cosmetics.yml");
        Files.writeString(target, "legacy: value\n", StandardCharsets.UTF_8);

        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("players.example.tag", "frost");
        configuration.set("players.example.hat", "winter_crown");

        AtomicYamlFile.save(configuration, target.toFile());

        YamlConfiguration restored = new YamlConfiguration();
        restored.load(target.toFile());
        assertEquals("frost", restored.getString("players.example.tag"));
        assertEquals("winter_crown", restored.getString("players.example.hat"));
        assertNull(restored.get("legacy"));

        try (Stream<Path> files = Files.list(tempDir)) {
            assertEquals(1L, files.count(), "Temporary files must be removed after a successful save.");
        }
    }

    @Test
    void createsMissingParentDirectories() throws Exception {
        Path target = tempDir.resolve("nested/data/trail-unlocks.yml");
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.set("unlocks.example", java.util.List.of("trail-aurora-braid"));

        AtomicYamlFile.save(configuration, target.toFile());

        YamlConfiguration restored = new YamlConfiguration();
        restored.load(target.toFile());
        assertEquals(java.util.List.of("trail-aurora-braid"), restored.getStringList("unlocks.example"));
    }
}
