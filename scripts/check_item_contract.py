#!/usr/bin/env python3
"""Verify the active ChristmasGift integration and the remaining ornament model."""
from __future__ import annotations

import json
import sys
from pathlib import Path
from typing import Any

EXPECTED_MODEL = "christmasfeatures:item/christmas_ornament"
EXPECTED_CUSTOM_MODEL_DATA = 12023


class ContractError(Exception):
    """Raised when Java item creation and the resource-pack model disagree."""


def _json_file(pack_root: Path, relative_path: str) -> dict[str, Any]:
    path = pack_root / relative_path
    try:
        value = json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise ContractError(f"Chybí soubor resource packu: {relative_path}") from exc
    except (UnicodeDecodeError, json.JSONDecodeError) as exc:
        raise ContractError(f"Neplatný JSON v {relative_path}: {exc}") from exc
    if not isinstance(value, dict):
        raise ContractError(f"{relative_path} musí obsahovat JSON objekt.")
    return value


def verify_contract(ornament_java: str, gifts_java: str, pack_root: Path) -> list[str]:
    if "Material.AMETHYST_SHARD" not in ornament_java or "setCustomModelData(12023)" not in ornament_java:
        raise ContractError("Vánoční ozdoba musí používat AMETHYST_SHARD a CustomModelData 12023.")

    definition = _json_file(pack_root, "assets/minecraft/items/amethyst_shard.json")
    model = definition.get("model")
    if not isinstance(model, dict) or model.get("type") != "minecraft:range_dispatch":
        raise ContractError("Definice amethyst_shard.json nemá očekávaný range_dispatch.")
    if model.get("property") != "minecraft:custom_model_data" or model.get("index") != 0:
        raise ContractError("Definice ozdoby musí používat custom_model_data index 0.")

    entries = model.get("entries")
    matches = [
        entry for entry in entries if isinstance(entry, dict)
        and entry.get("threshold") == EXPECTED_CUSTOM_MODEL_DATA
    ] if isinstance(entries, list) else []
    if len(matches) != 1:
        raise ContractError("Pro CustomModelData 12023 musí existovat právě jeden modelový záznam.")
    reference = matches[0].get("model")
    if not isinstance(reference, dict) or reference.get("model") != EXPECTED_MODEL:
        raise ContractError("CustomModelData 12023 neukazuje na model vánoční ozdoby.")

    namespace, model_path = EXPECTED_MODEL.split(":", 1)
    model_file = pack_root / "assets" / namespace / "models" / f"{model_path}.json"
    if not model_file.is_file():
        raise ContractError("Chybí model vánoční ozdoby.")

    if "Material.CHEST" not in gifts_java:
        raise ContractError("WorldGiftManager musí předávat skutečný ChristmasGift předmět typu CHEST.")
    if ('"Christmas Gift"' not in gifts_java
            or "isChristmasGiftAvailable()" not in gifts_java
            or "isPluginEnabled(" not in gifts_java
            or "ChristmasGift" not in gifts_java):
        raise ContractError("Chybí rozpoznávací název nebo kontrola pluginu ChristmasGift.")
    if "Material.PAPER" in gifts_java or "12022" in gifts_java:
        raise ContractError("WorldGiftManager nesmí vytvářet vlastní papírové dárky.")
    if (pack_root / "assets/minecraft/items/paper.json").exists():
        raise ContractError("Resource pack už nemá přepisovat vanilla papír pro starý dárek.")

    return [
        "dárky: Material.CHEST -> ChristmasGift listener, původní loot a otevírání",
        f"ozdoby: AMETHYST_SHARD, CustomModelData {EXPECTED_CUSTOM_MODEL_DATA} -> {EXPECTED_MODEL}",
    ]


def main() -> int:
    import argparse

    parser = argparse.ArgumentParser(
        description="Verify ChristmasGift integration and the remaining ornament model."
    )
    parser.add_argument(
        "--java",
        default="src/main/java/cz/vanocni/features/HolidayEventManager.java",
        help="Path to the legacy class that still contains the ornament model.",
    )
    parser.add_argument(
        "--gifts-java",
        default="src/main/java/cz/vanocni/features/WorldGiftManager.java",
        help="Path to the active world gift integration.",
    )
    parser.add_argument("--pack", default="resourcepack", help="Resource-pack directory")
    args = parser.parse_args()

    try:
        ornament_java = Path(args.java).read_text(encoding="utf-8")
        gifts_java = Path(args.gifts_java).read_text(encoding="utf-8")
        for summary in verify_contract(ornament_java, gifts_java, Path(args.pack)):
            print(f"OK: {summary}")
    except (OSError, ContractError) as exc:
        print(f"CHYBA: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
