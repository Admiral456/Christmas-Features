#!/usr/bin/env python3
"""Verify the ItemsAdder overlay is copied without changing assets or pack metadata."""
from __future__ import annotations

import argparse
import hashlib
import sys
from pathlib import Path


class OverlayError(Exception):
    """Raised when an ItemsAdder overlay is incomplete or modified."""


def _files(root: Path) -> dict[str, str]:
    if not root.is_dir():
        raise OverlayError(f"Chybí složka assetů: {root}")
    result: dict[str, str] = {}
    resolved_root = root.resolve()
    for path in sorted(root.rglob("*")):
        if path.is_symlink():
            raise OverlayError(f"Symlink není povolen: {path}")
        if not path.is_file():
            continue
        resolved = path.resolve()
        if not resolved.is_relative_to(resolved_root):
            raise OverlayError(f"Cesta assetu opouští kořen: {path}")
        relative = path.relative_to(root).as_posix()
        result[relative] = hashlib.sha256(path.read_bytes()).hexdigest()
    if not result:
        raise OverlayError(f"Prázdný ItemsAdder overlay: {root}")
    return result


def verify_overlay(source: Path, output_assets: Path) -> list[str]:
    source_files = _files(source)
    output_files = _files(output_assets)

    if source_files != output_files:
        missing = sorted(set(source_files) - set(output_files))
        extra = sorted(set(output_files) - set(source_files))
        changed = sorted(
            name for name in set(source_files) & set(output_files)
            if source_files[name] != output_files[name]
        )
        raise OverlayError(
            "ItemsAdder assets se neshodují se zdrojovým packem. "
            f"Chybí: {missing}; navíc: {extra}; změněné: {changed}"
        )

    required = {
        "minecraft/items/amethyst_shard.json",
        "christmasfeatures/models/item/christmas_ornament.json",
        "christmasfeatures/textures/item/christmas_ornament.png",
    }
    missing_required = sorted(required - set(output_files))
    if missing_required:
        raise OverlayError(
            "ItemsAdder overlay nemá požadované soubory: "
            + ", ".join(missing_required)
        )

    # ItemsAdder generates the final merged pack metadata when /iazip is run.
    if (output_assets.parent / "pack.mcmeta").exists():
        raise OverlayError(
            "Do ItemsAdder overlay se nesmí kopírovat pack.mcmeta; "
            "výsledná metadata generuje ItemsAdder."
        )

    if not str(output_assets).replace("\\", "/").endswith(
        "ItemsAdder/contents/christmasfeatures/resourcepack/assets"
    ):
        raise OverlayError(
            "Výstup musí být v ItemsAdder/contents/christmasfeatures/resourcepack/assets."
        )

    return [
        f"ItemsAdder overlay: {len(output_files)} souborů se shodným SHA-256",
        "cesta: ItemsAdder/contents/christmasfeatures/resourcepack/assets",
        "pack.mcmeta: nepřibaleno (vytvoří ItemsAdder při /iazip)",
    ]


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Verify the generated ItemsAdder resource-pack overlay."
    )
    parser.add_argument("--source", required=True, help="Validated resourcepack/assets directory")
    parser.add_argument("--output", required=True, help="ItemsAdder contents/.../resourcepack/assets")
    args = parser.parse_args()
    try:
        for line in verify_overlay(Path(args.source), Path(args.output)):
            print(f"OK: {line}")
    except (OSError, OverlayError) as exc:
        print(f"CHYBA: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
