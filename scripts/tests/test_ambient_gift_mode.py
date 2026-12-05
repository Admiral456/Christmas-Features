from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class AmbientGiftModeTests(unittest.TestCase):
    def read(self, relative):
        return (ROOT / relative).read_text(encoding="utf-8")

    def test_plugin_does_not_start_internal_gift_spawner(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertNotIn("new WorldGiftManager(this)", source)
        self.assertNotIn("giftManager.start()", source)
        self.assertNotIn("WorldGiftManager giftManager", source)
        self.assertIn("new ChatGameManager(this)", source)
        self.assertIn("chatGameManager.startScheduler()", source)
        self.assertNotIn("new HolidayEventManager(this)", source)

    def test_commands_expose_chatgames_but_not_gift_spawning(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasCommand.java")
        self.assertNotIn("plugin.gifts()", source)
        self.assertNotIn("handleGifts(", source)
        self.assertNotIn('case "gifts"', source)
        self.assertIn("handleChatGame(", source)
        self.assertIn("plugin.chatGames().start()", source)
        self.assertIn("plugin.chatGames().stop(", source)
        self.assertNotIn("plugin.events()", source)
        self.assertNotIn('case "event"', source)

    def test_grinch_menu_only_describes_ambient_gifts(self):
        source = self.read("src/main/java/cz/vanocni/features/GrinchMenuManager.java")
        self.assertIn("showGiftInfo", source)
        self.assertIn("showCaveInfo", source)
        self.assertNotIn("plugin.events()", source)
        self.assertNotIn("startOrnamentHunt", source)

    def test_legacy_gift_spawner_is_not_referenced_by_runtime(self):
        plugin = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        command = self.read("src/main/java/cz/vanocni/features/ChristmasCommand.java")
        self.assertNotIn("WorldGiftManager", plugin)
        self.assertNotIn("WorldGiftManager", command)

    def test_default_config_has_chatgames_and_no_gift_spawn_section(self):
        source = self.read("src/main/resources/config.yml")
        self.assertNotIn("\ngifts:\n", source)
        self.assertIn("chatgames:", source)
        self.assertIn("auto-start:", source)
        self.assertIn("interval-minutes:", source)
        self.assertIn("duration-seconds:", source)
        self.assertEqual(26, source.count("- question:"))
        self.assertIn("Kolik je 17 × 6?", source)
        self.assertIn("Jak se jmenuje blok, ze kterého se staví Nether portál?", source)
        self.assertIn('crate key give %player% diamond_key 1', source)
        self.assertNotIn("vip-winner-commands", source)
        self.assertNotIn("trailstudio-effect: wings-ice-dragon", source)
        self.assertNotIn("give %player% emerald 3", source)
        self.assertNotIn("\nevents:\n", source)
        self.assertNotIn("\nhud:\n", source)
        self.assertNotIn("cosmetics.events", source)

    def test_placeholder_expansion_does_not_access_removed_event_manager(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasPlaceholderExpansion.java")
        self.assertIn('"gifts_count"', source)
        self.assertIn('"gifts_enabled"', source)
        self.assertIn('case "gifts_count", "gift_count", "gifts_enabled" -> ""', source)
        self.assertIn('case "event_active" -> "false"', source)
        self.assertNotIn("plugin.events()", source)

    def test_old_gift_settings_are_removed_during_config_migration(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertIn('removeIfPresent(getConfig(), "gifts")', source)
        self.assertNotIn('setDefaultIfMissing(getConfig(), "gifts.', source)
        self.assertNotIn('removeIfPresent(getConfig(), "chatgames")', source)


if __name__ == "__main__":
    unittest.main()
