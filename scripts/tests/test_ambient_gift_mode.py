from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]


class SeasonalFeaturesTests(unittest.TestCase):
    def read(self, relative):
        return (ROOT / relative).read_text(encoding="utf-8")

    def test_world_gift_spawner_is_removed_and_old_displays_are_cleaned(self):
        plugin = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        command = self.read("src/main/java/cz/vanocni/features/ChristmasCommand.java")
        cleanup = self.read("src/main/java/cz/vanocni/features/WorldGiftCleanup.java")
        metadata = self.read("src/main/resources/plugin.yml")
        config = self.read("src/main/resources/config.yml")

        self.assertNotIn("WorldGiftManager", plugin)
        self.assertNotIn("ChristmasGift", metadata)
        self.assertNotIn("plugin.gifts()", command)
        self.assertNotIn("dárky spawn", command)
        self.assertNotIn("gifts:", config)
        self.assertIn('new NamespacedKey(plugin, "world_gift")', cleanup)
        self.assertIn("ItemDisplay", cleanup)
        self.assertIn("ChunkLoadEvent", cleanup)
        self.assertNotIn("world.spawn(", cleanup)

    def test_old_gift_config_is_removed_during_migration(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertIn('removeIfPresent(getConfig(), "gifts")', source)
        self.assertNotIn('setDefaultIfMissing(getConfig(), "gifts.', source)

    def test_chat_prefix_uses_ice_white_shades(self):
        config = self.read("src/main/resources/config.yml")
        self.assertIn("prefix: '<#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•'", config)
        self.assertNotIn("prefix: '<#F2142B>", config)

    def test_placeholder_expansion_no_longer_exposes_managed_gift_counts(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasPlaceholderExpansion.java")
        self.assertNotIn("gifts_count", source)
        self.assertNotIn("gifts_enabled", source)
        self.assertIn('case "event_active" -> "false"', source)
        self.assertNotIn("plugin.events()", source)

    def test_old_event_settings_are_removed_during_config_migration(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertIn('removeIfPresent(getConfig(), "events")', source)
        self.assertIn('removeIfPresent(getConfig(), "gifts")', source)

    def test_grinch_feature_is_retired_and_old_npcs_are_cleaned(self):
        plugin = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertNotIn("GrinchNpcManager", plugin)
        self.assertNotIn("GrinchMenuManager", plugin)
        self.assertIn("LegacyGrinchCleanup", plugin)
        self.assertNotIn("grinch:", self.read("src/main/resources/config.yml"))

    def test_chatgames_questions_rewards_and_schedule_are_configurable(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasChatGamesBridge.java")
        config = self.read("src/main/resources/config.yml")
        plugin = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")

        self.assertIn('new File(gamesFolder, "trivia.yml")', source)
        self.assertIn("trivia.yml.pre-christmasfeatures-", source)
        self.assertIn('getMapList("integrations.chatgames.questions")', source)
        self.assertIn('getStringList("integrations.chatgames.reward-commands")', source)
        self.assertIn('game.set("questions", questions)', source)
        self.assertIn('settings.set("game-interval", interval)', source)
        self.assertIn('settings.set("minimum-players", minimumPlayers)', source)
        self.assertIn('settings.set("automatic-games"', source)
        self.assertIn("applyChatGamesSchedulerSettings()", source)
        self.assertIn('game-interval-seconds: 300', config)
        self.assertIn('answer-timeout-seconds: 60', config)
        self.assertIn('cratekey give {player} diamond_klíč 1', config)
        self.assertEqual(50, len(re.findall(r"^\\s+- question:", config, re.MULTILINE)))
        self.assertIn("jakub jan ryba", config)
        self.assertIn("1796", config)
        self.assertIn("josef probošt", config)
        self.assertIn('getMapList("integrations.chatgames.questions")', source)
        self.assertIn('setDefaultIfMissing(', plugin)
        self.assertNotIn("createKey(", source)
        self.assertIn("cachedCorrectAnswer", source)

    def test_chatgames_uses_paper_async_chat_event_api(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasChatGamesBridge.java")
        self.assertIn("import io.papermc.paper.event.player.AsyncChatEvent;", source)
        self.assertNotIn("import org.bukkit.event.player.AsyncChatEvent;", source)

    def test_trails_open_native_trailstudio_category(self):
        bridge = self.read("src/main/java/cz/vanocni/features/TrailStudioBridge.java")
        cosmetics = self.read("src/main/java/cz/vanocni/features/CosmeticsManager.java")
        self.assertIn("trailstudio.category.trail", bridge)
        self.assertIn('player.performCommand("trails")', cosmetics)
        refresh = cosmetics.split("public void refresh()", 1)[1].split("public void openMain", 1)[0]
        self.assertIn("TrailStudio", refresh)
        self.assertNotIn("runTaskTimer", refresh)

    def test_seasonal_chat_tags_use_short_names_with_matching_color_gradients(self):
        source = self.read("src/main/java/cz/vanocni/features/CosmeticsManager.java")

        def tag_label(tag_id):
            match = re.search(
                rf'new Cosmetic\("{re.escape(tag_id)}", "([^"]+)"',
                source,
            )
            self.assertIsNotNone(match, f"Chybí vánoční tag {tag_id}")
            return re.sub(r"&#[0-9A-Fa-f]{6}", "", match.group(1))

        self.assertEqual("Vánoce", tag_label("santa_spirit"))
        self.assertEqual("Smaragd", tag_label("elf_royalty"))
        self.assertEqual("Vločka", tag_label("snowflake"))
        self.assertEqual("Zlato", tag_label("gift_master"))
        self.assertEqual("Rubín", tag_label("candy_cane"))
        self.assertEqual("Jantar", tag_label("reindeer"))
        self.assertEqual("Hvězda", tag_label("star_keeper"))
        self.assertEqual("Polární záře", tag_label("aurora_crown_tag"))
        self.assertEqual("Led", tag_label("winter_legend"))
        self.assertEqual("Půlnoc", tag_label("royal_christmas"))
        self.assertIn('santa_spirit", "&#C62828V', source)
        self.assertIn('elf_royalty", "&#064E3DS', source)


if __name__ == "__main__":
    unittest.main()
