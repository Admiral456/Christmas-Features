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
        self.assertIn("Material.CHEST", source)
        self.assertIn('"Christmas Gift"', source)
        self.assertIn('isPluginEnabled("ChristmasGift")', source)
        self.assertIn("Pravým tlačítkem otevřeš dárek.", source)
        self.assertNotIn("Material.PAPER", source)
        self.assertNotIn("12022", source)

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

    def test_grinch_menu_describes_chunk_spawn_chance(self):
        source = self.read("src/main/java/cz/vanocni/features/GrinchMenuManager.java")
        self.assertIn("Každý nový chunk má", source)
        self.assertNotIn("přibližně každých", source)


if __name__ == "__main__":
    unittest.main()
