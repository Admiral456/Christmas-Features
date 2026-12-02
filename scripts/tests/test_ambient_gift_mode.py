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
        self.assertIn("Material.CHEST", source)
        self.assertIn('meta.setItemModel(new org.bukkit.NamespacedKey(plugin, "world_gift"))', source)
        self.assertIn("christmasgift give 1", source)
        self.assertIn("Christmas Gift", source)
        self.assertNotIn("world.dropItem(", source)

    def test_gifts_are_rolled_once_per_chunk_at_five_percent(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('getDouble("gifts.chunk-spawn-chance", 0.05)', source)
        self.assertIn('NamespacedKey(plugin, "world_gift_spawn_attempted")', source)
        self.assertIn("chunk.getPersistentDataContainer().set(chunkAttempted", source)
        self.assertIn("attemptChunkSpawn(event.getChunk())", source)

    def test_collected_gift_is_given_by_christmasgift_not_a_fake_item(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('"christmasgift give 1 " + player.getName()', source)
        self.assertIn('new ItemStack(Material.CHEST)', source)
        self.assertNotIn("player.getInventory().addItem(giftStack())", source)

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
        self.assertIn("chunk-spawn-chance: 0.05", source)
        self.assertNotIn("spawn-interval-minutes", source)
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
