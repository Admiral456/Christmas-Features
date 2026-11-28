package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BetterHudConfigMigrationTest {
    @Test
    void migratesInlineListWithoutDroppingOtherHuds() throws Exception {
        String source = "default-hud: [vanilla, christmas_features_hud, scoreboard]\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertTrue(migrated.contains("- vanilla"));
        assertTrue(migrated.contains("- scoreboard"));
        assertTrue(migrated.contains("- " + BetterHudConfigMigration.HUD_ID));
        assertFalse(migrated.contains(BetterHudConfigMigration.LEGACY_HUD_ID));
        assertValidYaml(migrated);
    }

    @Test
    void migratesBlockListAndKeepsUnrelatedEntriesAndComments() throws Exception {
        String source = "default-hud:\n  # keep this comment\n  - vanilla\n  - christmas_features_hud\n  - another_hud\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertTrue(migrated.contains("# keep this comment"));
        assertTrue(migrated.contains("- vanilla"));
        assertTrue(migrated.contains("- another_hud"));
        assertTrue(migrated.contains("- " + BetterHudConfigMigration.HUD_ID));
        assertFalse(migrated.contains(BetterHudConfigMigration.LEGACY_HUD_ID));
        assertValidYaml(migrated);
    }

    @Test
    void isIdempotentWhenCurrentHudAlreadyExists() {
        String source = "default-hud:\n  - vanilla\n  - " + BetterHudConfigMigration.HUD_ID + "\n";
        assertEquals(source, BetterHudConfigMigration.migrateDefaultHud(source));
    }

    @Test
    void createsDefaultHudListWhenMissing() throws Exception {
        String source = "some-setting: true\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertTrue(migrated.contains("some-setting: true"));
        assertTrue(migrated.contains("default-hud:\n  - " + BetterHudConfigMigration.HUD_ID));
        assertValidYaml(migrated);
    }

    private void assertValidYaml(String yaml) throws InvalidConfigurationException {
        new YamlConfiguration().loadFromString(yaml);
    }
}
