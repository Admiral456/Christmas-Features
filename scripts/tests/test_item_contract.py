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
        cls.ornament_java = (
            ROOT / "src/main/java/cz/vanocni/features/HolidayEventManager.java"
        ).read_text(encoding="utf-8")
        cls.pack_root = ROOT / "resourcepack"

    def test_ornament_java_and_resource_pack_contract_match(self):
        summaries = verify_contract(self.ornament_java, self.pack_root)
        self.assertEqual(len(summaries), 1)
        self.assertTrue(any("CustomModelData 12023" in line for line in summaries))

    def test_ornament_custom_model_data_mismatch_fails(self):
        changed = self.ornament_java.replace(
            "setCustomModelData(12023)", "setCustomModelData(12024)", 1
        )
        with self.assertRaisesRegex(ContractError, "CustomModelData 12023"):
            verify_contract(changed, self.pack_root)

    def test_old_paper_gift_model_is_absent(self):
        self.assertFalse((self.pack_root / "assets/minecraft/items/paper.json").exists())


if __name__ == "__main__":
    unittest.main()
