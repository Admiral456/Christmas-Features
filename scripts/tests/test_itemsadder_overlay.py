from __future__ import annotations

import shutil
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))
from check_itemsadder_overlay import OverlayError, verify_overlay


class ItemsAdderOverlayTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.destination = (
            Path(self.temp.name)
            / "ItemsAdder"
            / "contents"
            / "christmasfeatures"
            / "resourcepack"
            / "assets"
        )
        self.destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copytree(ROOT / "resourcepack" / "assets", self.destination)

    def test_overlay_is_an_identical_itemsadder_content_copy(self):
        result = verify_overlay(ROOT / "resourcepack" / "assets", self.destination)
        self.assertTrue(any("shodným SHA-256" in line for line in result))
        self.assertTrue(any("pack.mcmeta: nepřibaleno" in line for line in result))

    def test_changed_asset_is_rejected(self):
        asset = self.destination / "christmasfeatures" / "models" / "item" / "christmas_ornament.json"
        asset.write_text('{"parent":"minecraft:item/handheld"}', encoding="utf-8")
        with self.assertRaisesRegex(OverlayError, "změněné"):
            verify_overlay(ROOT / "resourcepack" / "assets", self.destination)

    def test_pack_metadata_is_not_allowed_inside_overlay(self):
        (self.destination.parent / "pack.mcmeta").write_text("{}", encoding="utf-8")
        with self.assertRaisesRegex(OverlayError, "pack.mcmeta"):
            verify_overlay(ROOT / "resourcepack" / "assets", self.destination)

    def test_non_itemsadder_output_location_is_rejected(self):
        wrong = Path(self.temp.name) / "wrong" / "assets"
        shutil.copytree(ROOT / "resourcepack" / "assets", wrong)
        with self.assertRaisesRegex(OverlayError, "ItemsAdder/contents"):
            verify_overlay(ROOT / "resourcepack" / "assets", wrong)


if __name__ == "__main__":
    unittest.main()
