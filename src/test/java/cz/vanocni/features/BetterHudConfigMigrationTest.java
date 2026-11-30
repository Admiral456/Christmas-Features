package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BetterHudConfigMigrationTest {
    @Test
    void migratesInlineListWithoutDroppingOtherHudsOrCommaValues() throws Exception {
        String source = "default-hud: [vanilla, \"custom,hud\", christmas_features_hud, scoreboard]\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertEquals(List.of("vanilla", "custom,hud", "scoreboard",
                BetterHudConfigMigration.HUD_ID), parseHudList(migrated));
        assertValidYaml(migrated);
    }

    @Test
    void migratesBlockListAndKeepsUnrelatedEntriesAndComments() throws Exception {
        String source = "default-hud:\n  # keep this comment\n  - vanilla\n"
                + "  - \"christmas_features_hud\" # previous entry\n  - another_hud\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertTrue(migrated.contains("# keep this comment"));
        assertEquals(List.of("vanilla", "another_hud", BetterHudConfigMigration.HUD_ID),
                parseHudList(migrated));
        assertValidYaml(migrated);
    }

    @Test
    void safelyRequotesEscapedControlCharactersAndSpecialCharacters() throws Exception {
        String source = "default-hud: [\\"line\\\\nfeed\\", \\"tab\\\\tentry\\", "
                + "\\"quote\\\\\\"value\\", \\"slash\\\\\\\\value\\"]\\n";

        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertEquals(List.of("line\\nfeed".replace("\\n", "\n"),
                        "tab\\tentry".replace("\\t", "\t"),
                        "quote\\"value", "slash\\\\value",
                        BetterHudConfigMigration.HUD_ID), parseHudList(migrated));
        assertValidYaml(migrated);
    }

    @Test
    void doesNotRemoveSameTextFromUnrelatedYamlLists() throws Exception {
        String source = "default-hud:\n  - vanilla\n"
                + "custom-list:\n  - christmas_features_hud\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertEquals(List.of("vanilla", BetterHudConfigMigration.HUD_ID), parseHudList(migrated));
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(migrated);
        assertEquals(List.of(BetterHudConfigMigration.LEGACY_HUD_ID),
                configuration.getStringList("custom-list"));
    }

    @Test
    void isIdempotentWhenCurrentHudAlreadyExists() {
        String source = "default-hud:\n  - vanilla\n  - "
                + BetterHudConfigMigration.HUD_ID + "\n";
        assertEquals(source, BetterHudConfigMigration.migrateDefaultHud(source));
    }

    @Test
    void createsDefaultHudListWhenMissing() throws Exception {
        String source = "some-setting: true\n";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertTrue(migrated.contains("some-setting: true"));
        assertEquals(List.of(BetterHudConfigMigration.HUD_ID), parseHudList(migrated));
        assertValidYaml(migrated);
    }

    @Test
    void handlesBlockListWithoutTrailingNewline() throws Exception {
        String source = "default-hud:";
        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);
        assertEquals(List.of(BetterHudConfigMigration.HUD_ID), parseHudList(migrated));
        assertValidYaml(migrated);
    }

    @Test
    void rejectsInlineListsContainingNonStringValues() {
        String source = "default-hud: [vanilla, { name: nested }]\n";
        assertThrows(IllegalArgumentException.class,
                () -> BetterHudConfigMigration.migrateDefaultHud(source));
    }

    @Test
    void migratesBetterHudIndentlessBlockSequenceAndKeepsFollowingRootKeys() throws Exception {
        String source = "debug: false\n"
                + "default-hud:\n"
                + "- test_hud\n"
                + "- another_hud\n"
                + "some-other-setting: true\n";

        String migrated = BetterHudConfigMigration.migrateDefaultHud(source);

        assertEquals(List.of("test_hud", "another_hud", BetterHudConfigMigration.HUD_ID),
                parseHudList(migrated));
        assertTrue(migrated.contains("some-other-setting: true"));
        assertValidYaml(migrated);
    }

    private List<String> parseHudList(String yaml) throws InvalidConfigurationException {
        YamlConfiguration configuration = new YamlConfiguration();
        configuration.loadFromString(yaml);
        return configuration.getStringList("default-hud");
    }

    private void assertValidYaml(String yaml) throws InvalidConfigurationException {
        new YamlConfiguration().loadFromString(yaml);
    }
}
