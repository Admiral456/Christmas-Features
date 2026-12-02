from __future__ import annotations

import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))
from check_item_contract import ContractError, verify_contract


class ItemContractTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.java_source = (
            ROOT / "src/main/java/cz/vanocni/features/WorldGiftManager.java"
        ).read_text(encoding="utf-8")
        cls.pack_root = ROOT / "resourcepack"

    def test_world_gift_matches_namespaced_model_and_christmasgift(self):
        summaries = verify_contract(self.java_source, self.pack_root)
        self.assertEqual(len(summaries), 2)
        self.assertTrue(any("christmasfeatures:world_gift" in line for line in summaries))
        self.assertTrue(any("ChristmasGift" in line for line in summaries))

    def test_wrong_item_model_key_fails(self):
        changed = self.java_source.replace(
            'setItemModel(new org.bukkit.NamespacedKey(plugin, "world_gift"))',
            'setItemModel(new org.bukkit.NamespacedKey(plugin, "incorrect_model"))', 1
        )
        with self.assertRaisesRegex(ContractError, "namespaced item model"):
            verify_contract(changed, self.pack_root)

    def test_wrong_item_material_fails(self):
        changed = self.java_source.replace(
            "new ItemStack(Material.CHEST)", "new ItemStack(Material.BOOK)", 1
        )
        with self.assertRaisesRegex(ContractError, "Material.CHEST"):
            verify_contract(changed, self.pack_root)


if __name__ == "__main__":
    unittest.main()
