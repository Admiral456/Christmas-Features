from __future__ import annotations

import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
PLUGIN_SOURCE = (
    ROOT / "src/main/java/cz/vanocni/features/ChristmasFeaturesPlugin.java"
).read_text(encoding="utf-8")
COMMAND_SOURCE = (
    ROOT / "src/main/java/cz/vanocni/features/ChristmasCommand.java"
).read_text(encoding="utf-8")


class PluginReloadLifecycleTests(unittest.TestCase):
    def test_enable_reloads_validated_config_before_creating_managers(self):
        start = PLUGIN_SOURCE.index("public void onEnable()")
        end = PLUGIN_SOURCE.index("private boolean validateMainConfig()", start)
        on_enable = PLUGIN_SOURCE[start:end]

        validate = on_enable.index("if (!validateMainConfig())")
        reload_config = on_enable.index("reloadConfig();")
        migrate = on_enable.index("migrateConfig();")
        manager_creation = on_enable.index("winterManager = new WinterManager(this);")

        self.assertLess(validate, reload_config)
        self.assertLess(reload_config, migrate)
        self.assertLess(migrate, manager_creation)

    def test_disable_runs_independent_cleanup_and_cancels_remaining_tasks(self):
        start = PLUGIN_SOURCE.index("public void onDisable()")
        end = PLUGIN_SOURCE.index("private void shutdownSafely(", start)
        on_disable = PLUGIN_SOURCE[start:end]

        for subsystem in (
            "zimní systém",
            "trvalé sněžení",
            "TrailStudio integrace",
            "kosmetika",
            "vánoční ChatGames",
            "PlaceholderAPI integrace",
            "plánované úlohy",
        ):
            with self.subTest(subsystem=subsystem):
                self.assertIn(f'"{subsystem}"', on_disable)

        self.assertNotIn("náhodné vánoční dárky", on_disable)
        self.assertIn("cancelTasks(this)", on_disable)
        self.assertIn("shutdownSafely(", on_disable)

    def test_in_plugin_reload_command_refreshes_all_config_driven_managers(self):
        self.assertIn('case "reload" -> {', COMMAND_SOURCE)
        self.assertIn("plugin.reloadConfigSafely()", COMMAND_SOURCE)
        for refresh_call in (
            "plugin.winter().refresh()",
            "plugin.snowfall().refresh()",
            "plugin.cosmetics().refresh()",
            "plugin.chatGames().refresh()",
        ):
            with self.subTest(refresh_call=refresh_call):
                self.assertIn(refresh_call, COMMAND_SOURCE)
        self.assertNotIn("plugin.gifts().refresh()", COMMAND_SOURCE)


if __name__ == "__main__":
    unittest.main()
