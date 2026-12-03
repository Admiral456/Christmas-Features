from pathlib import Path
import re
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

    def test_each_chunk_gets_one_persistent_probability_roll(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        config = self.read("src/main/resources/config.yml")
        self.assertIn("ChunkLoadEvent", source)
        self.assertIn("getPersistentDataContainer()", source)
        self.assertIn("spawnChancePercent()", source)
        self.assertIn("random.nextDouble() * 100.0", source)
        self.assertIn("spawn-chance-percent: 5.0", config)
        self.assertNotIn("spawn-interval-minutes", config)
        self.assertNotIn("spawn-per-cycle", config)
        self.assertNotIn("spawnCycle", source)

    def test_successful_chunk_roll_retries_placement_without_rerolling(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn("CHUNK_ROLL_PENDING", source)
        self.assertIn("CHUNK_ROLL_RESOLVED", source)
        self.assertIn("queueQualifiedChunkSpawn(chunk)", source)
        self.assertIn("queuedChunks", source)
        self.assertIn("resolveChunkRoll(chunk)", source)

    def test_world_gift_limit_uses_persistent_world_counter(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn("worldGiftCount", source)
        self.assertIn("PersistentDataType.INTEGER", source)
        self.assertIn("registerGiftCount(display)", source)
        self.assertIn("unregisterGiftCount(display)", source)
        self.assertIn("world.getPersistentDataContainer()", source)

    def test_full_inventory_notice_is_rate_limited(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn("fullInventoryNoticeAt", source)
        self.assertIn("1800L", source)

    def test_chat_prefix_uses_ice_white_shades(self):
        config = self.read("src/main/resources/config.yml")
        self.assertIn("prefix: '<#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•'", config)
        self.assertNotIn("prefix: '<#F2142B>", config)

    def test_world_gifts_use_christmasgift_item_contract(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('getPlugin("ChristmasGift")', source)
        self.assertIn("supportsHiddenGiftTagVersion(giftVersion)", source)
        self.assertIn("findGiftGrantMethod(executor.getClass())", source)
        self.assertIn("giveMethod.invoke(executor, carrier, 1)", source)
        self.assertIn("authenticGift", source)
        self.assertIn("display.getItemStack()", source)
        self.assertNotIn("new ItemStack(Material.CHEST)", source)
        self.assertNotIn("Material.PAPER", source)
        self.assertNotIn("12022", source)
        snippet = self.read("ChristmasGift-CZ-snippet.yml")
        self.assertIn("Vánoční dárek", snippet)
        self.assertIn("Pravým tlačítkem otevři dárek.", snippet)

    def test_gift_spawner_respects_claim_protection_plugins(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('isPluginEnabled("WorldGuard")', source)
        self.assertIn('isPluginEnabled("Residence")', source)
        self.assertIn('getField("BUILD")', source)
        self.assertIn('"use"', source)
        self.assertIn('"build"', source)

    def test_gifts_have_world_limit_safe_locations_and_pickup(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn("maxActivePerWorld()", source)
        self.assertIn("HeightMap.MOTION_BLOCKING_NO_LEAVES", source)
        self.assertIn("rayTraceBlocks", source)
        self.assertIn("collectNearby", source)
        self.assertIn("min-distance-between-gifts", source)

    def test_default_config_has_gifts_and_no_legacy_event_or_hud_sections(self):
        source = self.read("src/main/resources/config.yml")
        self.assertIn("gifts:", source)
        self.assertIn("enabled: true", source)
        self.assertIn("spawn-chance-percent: 5.0", source)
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
        self.assertIn('setDefaultIfMissing(getConfig(), "gifts.spawn-chance-percent", 5.0)', source)
        self.assertIn('removeIfPresent(getConfig(), "gifts.spawn-interval-minutes")', source)

    def test_grinch_feature_is_retired_and_old_npcs_are_cleaned(self):
        plugin = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        self.assertNotIn("GrinchNpcManager", plugin)
        self.assertNotIn("GrinchMenuManager", plugin)
        self.assertIn("LegacyGrinchCleanup", plugin)
        self.assertNotIn("grinch:", self.read("src/main/resources/config.yml"))

    def test_chatgames_uses_hard_czech_christmas_questions_and_existing_diamond_key(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasChatGamesBridge.java")
        self.assertIn('new File(gamesFolder, "trivia.yml")', source)
        self.assertIn('trivia.yml.pre-christmasfeatures-', source)
        self.assertIn('cratekey give {player} ', source)
        self.assertIn('resolveExistingKeyId(targetName, explicitId)', source)
        self.assertIn('game.set("questions", christmasQuestions())', source)
        self.assertIn('jakub jan ryba', source)
        self.assertIn('1796', source)
        self.assertIn('josef probošt', source)
        self.assertNotIn('createKey(', source)
        self.assertIn('cachedCorrectAnswer', source)

    def test_chatgames_uses_paper_async_chat_event_api(self):
        source = self.read("src/main/java/cz/vanocni/features/ChristmasChatGamesBridge.java")
        self.assertIn("import io.papermc.paper.event.player.AsyncChatEvent;", source)
        self.assertNotIn("import org.bukkit.event.player.AsyncChatEvent;", source)

    def test_trails_open_native_trailstudio_category(self):
        bridge = self.read("src/main/java/cz/vanocni/features/TrailStudioBridge.java")
        cosmetics = self.read("src/main/java/cz/vanocni/features/CosmeticsManager.java")
        self.assertIn('trailstudio.category.trail', bridge)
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
