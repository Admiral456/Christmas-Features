package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class BetterHudConfigUpdaterTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsBackupBeforeAppendingTheChristmasHud() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        String original = "default-hud:\n  - vanilla\n  - scoreboard\nother-setting: true\n";
        Files.writeString(config, original);

        Path backup = BetterHudConfigUpdater.update(config);

        assertNotNull(backup);
        assertTrue(Files.isRegularFile(backup));
        assertEquals(original, Files.readString(backup));

        String updated = Files.readString(config);
        assertTrue(updated.contains("- vanilla"));
        assertTrue(updated.contains("- scoreboard"));
        assertTrue(updated.contains("- " + BetterHudConfigMigration.HUD_ID));
        assertTrue(updated.contains("other-setting: true"));
        new YamlConfiguration().loadFromString(updated);
    }

    @Test
    void safelyMigratesIndentlessBetterHudListAndCreatesBackup() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        String original = "debug: false\\n"
                + "default-hud:\\n"
                + "- test_hud\\n"
                + "- another_hud\\n"
                + "some-other-setting: true\\n";
        Files.writeString(config, original);

        Path backup = BetterHudConfigUpdater.update(config);

        assertNotNull(backup);
        assertEquals(original, Files.readString(backup));
        String updated = Files.readString(config);
        YamlConfiguration parsed = new YamlConfiguration();
        parsed.loadFromString(updated);
        assertEquals(List.of("test_hud", "another_hud", BetterHudConfigMigration.HUD_ID),
                parsed.getStringList("default-hud"));
        assertTrue(parsed.getBoolean("debug") == false);
        assertTrue(parsed.getBoolean("some-other-setting"));
    }

    @Test
    void doesNotWriteOrCreateBackupWhenConfigIsAlreadyCurrent() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        String original = "default-hud:\n  - vanilla\n  - "
                + BetterHudConfigMigration.HUD_ID + "\n";
        Files.writeString(config, original);

        assertNull(BetterHudConfigUpdater.update(config));
        assertEquals(original, Files.readString(config));
        try (Stream<Path> files = Files.list(temporaryDirectory)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void malformedYamlIsRejectedWithoutChangingOrBackingUpIt() throws Exception {
        Path config = temporaryDirectory.resolve("config.yml");
        String original = "default-hud: [unterminated\n";
        Files.writeString(config, original);

        assertThrows(IOException.class, () -> BetterHudConfigUpdater.update(config));
        assertEquals(original, Files.readString(config));
        try (Stream<Path> files = Files.list(temporaryDirectory)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void missingConfigFileIsRejectedWithoutCreatingAnything() {
        Path config = temporaryDirectory.resolve("missing.yml");

        assertThrows(IOException.class, () -> BetterHudConfigUpdater.update(config));
        assertFalse(Files.exists(config));
    }
}
