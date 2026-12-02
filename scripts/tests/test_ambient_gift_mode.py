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

    def test_gift_spawner_uses_the_real_christmasgift_legacy_item(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('getPlugin("ChristmasGift")', source)
        self.assertIn('gift.accept-legacy-items', source)
        self.assertIn("Material.CHEST", source)
        self.assertIn('gift.display-name', source)
        self.assertIn('gift.lore', source)
        self.assertIn("ItemDisplay.ItemDisplayTransform.GROUND", source)
        self.assertIn("hit.getHitPosition().getY()", source)
        self.assertNotIn("new ItemStack(Material.PAPER", source)
        self.assertNotIn("setCustomModelData(", source)
        self.assertNotIn("world.dropItem(", source)

    def test_each_chunk_receives_one_persistent_five_percent_roll(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn("christmas_gift_spawn_checked", source)
        self.assertIn("chunk.getPersistentDataContainer()", source)
        self.assertIn('"gifts.chunk-spawn-chance", 0.05', source)
        self.assertIn("markChunkChecked(chunk)", source)
        self.assertNotIn("spawnTask", source)
        self.assertNotIn("spawnCycle()", source)

    def test_chunky_pregeneration_does_not_roll_gifts(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        start = source.index("public void onChunkLoad")
        end = source.index("@EventHandler", start + 1)
        chunk_handler = source[start:end]
        self.assertIn("scanChunk(chunk)", chunk_handler)
        self.assertNotIn("trySpawnInChunk", chunk_handler)
        self.assertIn("public void onPlayerJoin", source)
        self.assertIn("public void onPlayerMove", source)
        self.assertIn("public void onPlayerRespawn", source)
        self.assertIn("processPlayerChunk", source)

    def test_gift_spawner_respects_claim_protection_plugins(self):
        source = self.read("src/main/java/cz/vanocni/features/WorldGiftManager.java")
        self.assertIn('isPluginEnabled("WorldGuard")', source)
        self.assertIn('isPluginEnabled("Residence")', source)
        self.assertIn('getField("BUILD")', source)
        self.assertIn('"use"', source)
        self.assertIn('"build"', source)


    def test_default_czech_branding_uses_festive_vanoce_colors(self):
        config = self.read("src/main/resources/config.yml")
        migration = self.read("src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java")
        messages = self.read("src/main/java/cz/vanocni/features/RewardCommands.java")
        self.assertIn("prefix: '<#F2142B>Vánoce &8•'", config)
        self.assertIn("brand-gradient: '&#F2142BV&#E84B41á&#E7A63Dn&#70A35Bo&#2B9650c&#F2142Be'", config)
        self.assertIn('"messages.prefix", "<#FFFFFF>Vánoce &8•", "<#F2142B>Vánoce &8•"', migration)
        self.assertIn('"<#F2142B>Vánoce &8•"', messages)
        self.assertIn('"&#F2142BV&#E84B41á&#E7A63Dn&#70A35Bo&#2B9650c&#F2142Be"', messages)

    def test_default_config_has_gifts_and_no_legacy_event_or_hud_sections(self):
        source = self.read("src/main/resources/config.yml")
        self.assertIn("gifts:", source)
        self.assertIn("enabled: true", source)
        self.assertIn("chunk-spawn-chance: 0.05", source)
        self.assertIn("cave-chance: 0.25", source)
        self.assertNotIn("spawn-interval-minutes", source)
        self.assertNotIn("spawn-per-cycle", source)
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
        self.assertIn('setDefaultIfMissing(getConfig(), "gifts.chunk-spawn-chance", 0.05)', source)
        self.assertIn('removeIfPresent(getConfig(), "gifts.spawn-interval-minutes")', source)
        self.assertIn('setDefaultIfMissing(getConfig(), "gifts.cave-chance", 0.25)', source)


if __name__ == "__main__":
    unittest.main()
