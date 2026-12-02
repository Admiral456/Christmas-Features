#!/usr/bin/env python3
"""Verify the world-gift item contract against the Minecraft resource pack."""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any


MATERIAL = "CHEST"
CUSTOM_MODEL_DATA = 912022
ITEM_DEFINITION = "assets/minecraft/items/chest.json"
MODEL_ID = "christmasfeatures:item/christmas_gift"


class ContractError(Exception):
    """Raised when Java-created gifts and their resource-pack model disagree."""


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


def verify_contract(java_source: str, pack_root: Path) -> list[str]:
    if not re.search(r"new\\s+ItemStack\\s*\\(\\s*Material\\.CHEST\\s*\\)", java_source):
        raise ContractError("WorldGiftManager musí vytvářet dárkovou truhlu Material.CHEST.")

    model_values = re.findall(r"setCustomModelData\\s*\\(\\s*(\\d+)\\s*\\)", java_source)
    if len(model_values) != 1:
        raise ContractError(
            "WorldGiftManager musí pro dárkovou truhlu nastavit právě jednu hodnotu CustomModelData."
        )
    java_value = int(model_values[0])
    if java_value != CUSTOM_MODEL_DATA:
        raise ContractError(
            f"Java používá CustomModelData {java_value}, resource pack očekává {CUSTOM_MODEL_DATA}."
        )

    if "Christmas Gift" not in java_source or "christmasgift give 1" not in java_source:
        raise ContractError(
            "Sběr musí volat /christmasgift give 1 <hráč> a zachovat identifikátor Christmas Gift."
        )

    definition = _json_file(pack_root, ITEM_DEFINITION)
    model = definition.get("model")
    if not isinstance(model, dict):
        raise ContractError(f"{ITEM_DEFINITION} nemá objekt model.")
    if (
        model.get("type") != "minecraft:range_dispatch"
        or model.get("property") != "minecraft:custom_model_data"
        or model.get("index") != 0
    ):
        raise ContractError(
            f"{ITEM_DEFINITION} musí používat range_dispatch nad custom_model_data index 0."
        )

    entries = model.get("entries")
    if not isinstance(entries, list):
        raise ContractError(f"V {ITEM_DEFINITION} chybí entries.")
    matching = [
        entry for entry in entries
        if isinstance(entry, dict) and entry.get("threshold") == CUSTOM_MODEL_DATA
    ]
    if len(matching) != 1:
        raise ContractError(
            f"Pro CustomModelData {CUSTOM_MODEL_DATA} musí existovat právě jeden modelový záznam, "
            f"nalezeno {len(matching)}."
        )

    model_reference = matching[0].get("model")
    if (
        not isinstance(model_reference, dict)
        or model_reference.get("type") != "minecraft:model"
        or model_reference.get("model") != MODEL_ID
    ):
        raise ContractError(
            f"CustomModelData {CUSTOM_MODEL_DATA} neukazuje na {MODEL_ID}."
        )

    model_namespace, model_path = MODEL_ID.split(":", 1)
    model_file = pack_root / "assets" / model_namespace / "models" / f"{model_path}.json"
    if not model_file.is_file():
        raise ContractError(
            f"Chybí cílový model {model_file.relative_to(pack_root)}."
        )
    document = _json_file(pack_root, model_file.relative_to(pack_root).as_posix())
    textures = document.get("textures")
    if not isinstance(textures, dict) or textures.get("layer0") != "christmasfeatures:item/christmas_gift":
        raise ContractError("Model dárku musí používat texturu christmasfeatures:item/christmas_gift.")
    texture_file = (
        pack_root / "assets/christmasfeatures/textures/item/christmas_gift.png"
    )
    if not texture_file.is_file():
        raise ContractError("Chybí textura assets/christmasfeatures/textures/item/christmas_gift.png.")

    return [
        f"gifts: Material.{MATERIAL}, CustomModelData {java_value} -> {MODEL_ID}",
        "pickup: používá oficiální dárkový předmět ChristmasGift (CHEST) a jeho losování",
    ]


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Verify Java world gifts, ChristmasGift handoff and resource-pack model."
    )
    parser.add_argument(
        "--java",
        default="src/main/java/cz/vanocni/features/WorldGiftManager.java",
        help="Path to WorldGiftManager.java",
    )
    parser.add_argument("--pack", default="resourcepack", help="Resource-pack directory")
    args = parser.parse_args()

    try:
        for summary in verify_contract(Path(args.java).read_text(encoding="utf-8"), Path(args.pack)):
            print(f"OK: {summary}")
    except (OSError, ContractError) as exc:
        print(f"CHYBA: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
