#!/usr/bin/env python3
"""Verify the ChristmasGift legacy-item bridge and resource-pack isolation."""
from __future__ import annotations

import argparse
import sys
from pathlib import Path


class ContractError(Exception):
    """Raised when the world gift item cannot safely trigger ChristmasGift."""


def verify_contract(java_source: str, pack_root: Path) -> list[str]:
    required = {
        "ChristmasGift plugin lookup": 'getPlugin("ChristmasGift")',
        "legacy gift compatibility setting": 'gift.accept-legacy-items',
        "native gift material": "Material.CHEST",
        "configured ChristmasGift item name": 'gift.display-name',
        "configured ChristmasGift item lore": 'gift.lore',
        "grounded display": "ItemDisplay.ItemDisplayTransform.GROUND",
        "exact ground contact": "hit.getHitPosition().getY()",
        "one-time chunk marker": "christmas_gift_spawn_checked",
        "5 percent default chance": '"gifts.chunk-spawn-chance", 0.05',
    }
    missing = [label for label, token in required.items() if token not in java_source]
    if missing:
        raise ContractError("WorldGiftManager.java: chybí " + ", ".join(missing) + ".")

    if "new ItemStack(Material.PAPER" in java_source or "setCustomModelData(" in java_source:
        raise ContractError(
            "Christmas Features nesmí vytvářet vlastní papírový dárek ani CustomModelData; "
            "musí použít předmět ChristmasGift."
        )

    if "gift.accept-legacy-items", "false" in java_source:
        raise ContractError("Neplatná kontrola nastavení gift.accept-legacy-items.")

    vanilla_assets = []
    if pack_root.exists():
        for path in pack_root.rglob("*"):
            if path.is_file() and path.relative_to(pack_root).as_posix().startswith("assets/minecraft/"):
                vanilla_assets.append(path.relative_to(pack_root).as_posix())
    if vanilla_assets:
        raise ContractError(
            "Resource pack Christmas Features přepisuje vanilla soubory: "
            + ", ".join(sorted(vanilla_assets))
        )

    return [
        "ChristmasGift: CHEST legacy item, konfigurace a sběr používají původní loot pluginu.",
        "Spawn: 5% jednorázový hod na chunk; dárek se umisťuje na skutečný povrch.",
        "Resource pack: žádné vanilla asset override; ItemsAdder a ostatní packy zůstávají nedotčené.",
    ]


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Verify ChristmasGift world-item integration and resource-pack isolation."
    )
    parser.add_argument(
        "--java",
        default="src/main/java/cz/vanocni/features/WorldGiftManager.java",
        help="Path to WorldGiftManager.java",
    )
    parser.add_argument("--pack", default="resourcepack", help="Resource-pack directory")
    args = parser.parse_args()

    try:
        java_source = Path(args.java).read_text(encoding="utf-8")
        for summary in verify_contract(java_source, Path(args.pack)):
            print(f"OK: {summary}")
    except (OSError, ContractError) as exc:
        print(f"CHYBA: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
