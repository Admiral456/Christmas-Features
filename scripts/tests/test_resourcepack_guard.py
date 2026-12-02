from __future__ import annotations

import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))
import resourcepack_guard as guard


def encoded(value):
    return json.dumps(value, separators=(",", ":")).encode("utf-8")


def metadata(description="test pack"):
    return encoded({
        "pack": {
            "description": description,
            "min_format": [69, 0],
            "max_format": [69, 0],
        }
    })


class ResourcePackGuardTests(unittest.TestCase):
    def test_repository_pack_passes_strict_validation_without_vanilla_overrides(self):
        files = guard.read_pack(ROOT / "resourcepack")
        report = guard.validate_pack(
            files,
            label="repository resourcepack",
            strict_layout=True,
            validate_pngs=True,
        )
        self.assertEqual(report["vanilla_overrides"], [])
        self.assertIn("assets/christmasfeatures/items/world_gift.json", files)
        self.assertEqual(report["format_min"], (69, 0))
        self.assertEqual(report["format_max"], (69, 0))

    def test_namespaced_item_definition_resolves_to_existing_model(self):
        files = {
            "pack.mcmeta": metadata(),
            "assets/christmasfeatures/items/world_gift.json": encoded({
                "model": {
                    "type": "minecraft:model",
                    "model": "christmasfeatures:item/christmas_gift",
                }
            }),
            "assets/christmasfeatures/models/item/christmas_gift.json": encoded({
                "parent": "minecraft:item/generated",
                "textures": {"layer0": "christmasfeatures:item/christmas_gift"},
            }),
            "assets/christmasfeatures/textures/item/christmas_gift.png": b"not validated in this test",
        }
        report = guard.validate_pack(
            files,
            label="test pack",
            strict_layout=True,
            validate_pngs=False,
        )
        self.assertEqual(report["vanilla_overrides"], [])

    def test_global_vanilla_override_is_rejected(self):
        files = {
            "pack.mcmeta": metadata(),
            "assets/minecraft/items/chest.json": encoded({
                "model": {"type": "minecraft:model", "model": "minecraft:item/chest"}
            }),
            "assets/christmasfeatures/items/world_gift.json": encoded({
                "model": {
                    "type": "minecraft:model",
                    "model": "christmasfeatures:item/christmas_gift",
                }
            }),
        }
        with self.assertRaisesRegex(guard.GuardError, "unexpected vanilla namespace override"):
            guard.validate_pack(
                files,
                label="test pack",
                strict_layout=True,
                validate_pngs=False,
            )

    def test_namespaced_resource_collision_stops_merge_without_modifying_input(self):
        path = "assets/christmasfeatures/items/world_gift.json"
        original = encoded({"model": {"type": "minecraft:model", "model": "server:item/custom"}})
        base = {
            "pack.mcmeta": metadata("server"),
            path: original,
        }
        addon = {
            "pack.mcmeta": metadata("addon"),
            path: encoded({"model": {"type": "minecraft:model", "model": "christmasfeatures:item/christmas_gift"}}),
        }
        with self.assertRaisesRegex(guard.GuardError, "Resource collision"):
            guard.merge_pack_files(base, addon)
        self.assertEqual(base[path], original)

    def test_missing_non_vanilla_namespace_reference_is_rejected(self):
        files = {
            "pack.mcmeta": metadata(),
            "assets/example/models/item/sample.json": encoded({
                "parent": "missing_namespace:item/base",
            }),
        }
        with self.assertRaisesRegex(guard.GuardError, "missing model referenced"):
            guard.validate_pack(
                files,
                label="test pack",
                strict_layout=False,
                validate_pngs=False,
            )

    def test_texture_variable_reference_is_not_treated_as_missing_file(self):
        files = {
            "pack.mcmeta": metadata(),
            "assets/example/models/item/parent.json": encoded({
                "textures": {"layer0": "example:item/texture"},
            }),
            "assets/example/models/item/child.json": encoded({
                "parent": "example:item/parent",
                "textures": {"layer0": "#layer0"},
            }),
            "assets/example/textures/item/texture.png": b"not validated in this test",
        }
        report = guard.validate_pack(
            files,
            label="test pack",
            strict_layout=False,
            validate_pngs=False,
        )
        self.assertEqual(report["files"], 4)

    def test_merge_dry_run_does_not_write_or_modify_inputs(self):
        import argparse
        import io
        import tempfile
        from contextlib import redirect_stdout

        with tempfile.TemporaryDirectory() as directory:
            base = Path(directory) / "server-pack"
            base.mkdir()
            metadata_path = base / "pack.mcmeta"
            metadata_path.write_bytes(metadata("existing server pack"))
            original_metadata = metadata_path.read_bytes()
            output_path = Path(directory) / "must-not-be-created.zip"

            args = argparse.Namespace(
                base=str(base),
                addon=str(ROOT / "resourcepack"),
                output=str(output_path),
                dry_run=True,
            )
            captured = io.StringIO()
            with redirect_stdout(captured):
                guard.command_merge(args)

            result = captured.getvalue()
            self.assertIn("DRY-RUN", result)
            self.assertIn("Žádný ZIP ani kontrolní součet nebyl vytvořen", result)
            self.assertFalse(output_path.exists())
            self.assertFalse(Path(str(output_path) + ".sha256").exists())
            self.assertEqual(metadata_path.read_bytes(), original_metadata)

    def test_merge_requires_output_when_not_dry_run(self):
        import argparse

        args = argparse.Namespace(
            base="unused-base",
            addon="unused-addon",
            output=None,
            dry_run=False,
        )
        with self.assertRaisesRegex(guard.GuardError, "--output is required"):
            guard.command_merge(args)

    def test_archive_path_traversal_is_rejected(self):
        import tempfile
        import zipfile

        with tempfile.TemporaryDirectory() as directory:
            archive_path = Path(directory) / "unsafe.zip"
            with zipfile.ZipFile(archive_path, "w") as archive:
                archive.writestr("../outside.txt", "unsafe")
            with self.assertRaisesRegex(guard.GuardError, "Unsafe archive path"):
                guard.read_pack(archive_path)


if __name__ == "__main__":
    unittest.main()
