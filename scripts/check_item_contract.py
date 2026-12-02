#!/usr/bin/env python3
"""Verify the world-gift item model and ChristmasGift handoff."""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path
from typing import Any


MODEL_DEFINITION = "assets/christmasfeatures/items/world_gift.json"
MODEL_ID = "christmasfeatures:item/christmas_gift"
ITEM_MODEL_KEY = "christmasfeatures:world_gift"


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

    key_pattern = (
        r"setItemModel\\s*\\(\\s*new\\s+org\\.bukkit\\.NamespacedKey"
        r"\\s*\\(\\s*plugin\\s*,\\s*\"world_gift\"\\s*\\)\\s*\\)"
    )
    if not re.search(key_pattern, java_source):
        raise ContractError(
            f"WorldGiftManager musí nastavit namespaced item model {ITEM_MODEL_KEY}."
        )

    if "Christmas Gift" not in java_source or "christmasgift give 1" not in java_source:
        raise ContractError(
            "Sběr musí volat /christmasgift give 1 <hráč> a zachovat identifikátor Christmas Gift."
        )

    definition = _json_file(pack_root, MODEL_DEFINITION)
    model = definition.get("model")
    if (
        not isinstance(model, dict)
        or model.get("type") != "minecraft:model"
        or model.get("model") != MODEL_ID
    ):
        raise ContractError(
            f"{MODEL_DEFINITION} musí odkazovat na {MODEL_ID}."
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
        f"item_model: {ITEM_MODEL_KEY} -> {MODEL_ID}",
        "pickup: používá oficiální dárkový předmět ChristmasGift (CHEST) a jeho losování",
    ]


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Verify Java world gifts, ChristmasGift handoff and namespaced item model."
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
