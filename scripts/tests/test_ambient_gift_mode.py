from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class AmbientGiftModeTests(unittest.TestCase):
    def read(self, relative):
        return (ROOT / relative).read_text(encoding="utf-8")

    def test_plugin_uses_original_external_chatgames_bridge(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertNotIn("new WorldGiftManager(this)", source)
        self.assertNotIn("giftManager.start()", source)
        self.assertNotIn("WorldGiftManager giftManager", source)
        self.assertIn("new ChristmasChatGamesBridge(this)", source)
        self.assertIn("chatGamesBridge.startScheduler()", source)
        self.assertNotIn("ChatGameManager", source)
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
        self.assertNotIn("ChatGameManager", plugin)

    def test_default_config_contains_original_50_question_bank(self):
        source = self.read("src/main/resources/config.yml")
        self.assertNotIn("\\ngifts:\\n", source)
        self.assertIn("chatgames:", source)
        self.assertIn("interval-minutes: 20", source)
        self.assertIn("duration-seconds: 60", source)
        self.assertEqual(50, source.count("<yellow>"))
        self.assertIn("Jak se nazývají třešňové větvičky řezané na svatou Barboru?", source)
        self.assertIn("Jak se jmenuje česká mše Jakuba Jana Ryby známá pod zvoláním Hej, mistře?", source)
        self.assertIn("Třebechovický Proboštův betlém", source)
        self.assertIn('crate key give {player} {key} 1', source)
        self.assertIn('diamond-key-id: "diamond_key"', source)
        self.assertNotIn("chatgames:\\n  auto-start:", source)
        self.assertNotIn("Kolik je 17 × 6?", source)
        self.assertNotIn("Nether portál", source)
        self.assertNotIn("vip-winner-commands", source)
        self.assertNotIn("emerald", source)
        self.assertNotIn("cosmetics.chatgames", source)
        self.assertNotIn("tasks:", source)

    def test_bridge_preserves_original_answer_aliases_and_external_plugin_rounds(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasChatGamesBridge.java")
        self.assertIn('addAliases(aliases, "zlaté prasátko", "zlaté prase")', source)
        self.assertIn('addAliases(aliases, "česká mše vánoční", "missa pastoralis bohemica", "hej mistře")', source)
        self.assertIn('Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames reload")', source)
        self.assertIn('Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames start trivia")', source)
        self.assertIn('Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "chatgames stop trivia")', source)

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
        self.assertIn('removeIfPresent(getConfig(), "chatgames.tasks")', source)


if __name__ == "__main__":
    unittest.main()
