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
        cls.gifts_java = (
            ROOT / "src/main/java/cz/vanocni/features/WorldGiftManager.java"
        ).read_text(encoding="utf-8")
        cls.pack_root = ROOT / "resourcepack"

    def test_christmasgift_and_ornament_contracts_match(self):
        summaries = verify_contract(self.ornament_java, self.gifts_java, self.pack_root)
        self.assertEqual(len(summaries), 2)
        self.assertTrue(any("ChristmasGift" in line for line in summaries))
        self.assertTrue(any("CustomModelData 12023" in line for line in summaries))

    def test_ornament_custom_model_data_mismatch_fails(self):
        changed = self.ornament_java.replace(
            "setCustomModelData(12023)", "setCustomModelData(12024)", 1
        )
        with self.assertRaisesRegex(ContractError, "CustomModelData 12023"):
            verify_contract(changed, self.gifts_java, self.pack_root)

    def test_gift_factory_contract_must_be_present(self):
        changed = self.gifts_java.replace(
            "giveMethod.invoke(executor, carrier, 1)", "executor.execute()", 1
        )
        with self.assertRaisesRegex(ContractError, "úplný tok skutečného předmětu"):
            verify_contract(self.ornament_java, changed, self.pack_root)

    def test_world_gift_must_not_fabricate_a_renamed_chest(self):
        changed = self.gifts_java.replace(
            "createAuthenticChristmasGiftItem(location)",
            "new ItemStack(Material.CHEST)",
            1,
        )
        with self.assertRaisesRegex(ContractError, "falešné dárky"):
            verify_contract(self.ornament_java, changed, self.pack_root)

    def test_old_paper_gift_model_is_absent(self):
        self.assertFalse((self.pack_root / "assets/minecraft/items/paper.json").exists())
        self.assertNotIn("Material.PAPER", self.gifts_java)
        self.assertNotIn("12022", self.gifts_java)


if __name__ == "__main__":
    unittest.main()
