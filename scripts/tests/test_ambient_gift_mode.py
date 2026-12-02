from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class AmbientGiftModeTests(unittest.TestCase):
    def read(self, relative):
        return (ROOT / relative).read_text(encoding="utf-8")

    def test_plugin_starts_world_gifts_instead_of_timed_events(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertIn("new WorldGiftManager(this)", source)
        self.assertIn("giftManager.start()", source)
        self.assertNotIn("new HolidayEventManager(this)", source)
        self.assertNotIn("eventManager.startScheduler()", source)

    def test_commands_do_not_expose_timed_event_controls(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasCommand.java")
        self.assertIn("plugin.gifts().spawnNear", source)
        self.assertNotIn("plugin.events()", source)
        self.assertNotIn('case "event"', source)
        self.assertNotIn("handleEvent(", source)

    def test_grinch_menu_only_describes_ambient_gifts(self):
        source = self.read("src/main/java/cz/vanocni/features/GrinchMenuManager.java")
        self.assertIn("showGiftInfo", source)
        self.assertIn("showCaveInfo", source)
        self.assertNotIn("plugin.events()", source)
        self.assertNotIn("startOrnamentHunt", source)

    def test_gift_spawner_uses_grounded_display_and_matching_model_data(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn("ItemDisplay.class", source)
        self.assertIn("HeightMap.MOTION_BLOCKING_NO_LEAVES", source)
        self.assertIn("rayTraceBlocks", source)
        self.assertIn("Material.PAPER", source)
        self.assertIn("meta.setCustomModelData(12022)", source)
        self.assertNotIn("world.dropItem(", source)

    def test_gift_spawner_respects_claim_protection_plugins(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('isPluginEnabled("WorldGuard")', source)
        self.assertIn('isPluginEnabled("Residence")', source)
        self.assertIn('getField("BUILD")', source)
        self.assertIn('"use"', source)
        self.assertIn('"build"', source)


    def test_default_config_has_gifts_and_no_legacy_event_or_hud_sections(self):
        source = self.read("src/main/resources/config.yml")
        self.assertIn("gifts:", source)
        self.assertIn("enabled: true", source)
        self.assertIn("cave-chance: 0.25", source)
        self.assertNotIn("\nevents:\n", source)
        self.assertNotIn("\nhud:\n", source)
        self.assertNotIn("cosmetics.events", source)
        self.assertNotIn("gift-start-cooldown-seconds", source)

    def test_placeholder_expansion_does_not_access_removed_event_manager(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasPlaceholderExpansion.java")
        self.assertIn('"gifts_count"', source)
        self.assertIn('"gifts_enabled"', source)
        self.assertIn('case "event_active" -> "false"', source)
        self.assertNotIn("plugin.events()", source)

    def test_old_event_settings_are_removed_during_config_migration(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertIn('removeIfPresent(getConfig(), "events")', source)
        self.assertIn('setDefaultIfMissing(getConfig(), "gifts.cave-chance", 0.25)', source)


if __name__ == "__main__":
    unittest.main()
