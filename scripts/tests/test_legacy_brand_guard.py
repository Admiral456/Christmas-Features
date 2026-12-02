from __future__ import annotations

import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RETIRED_BRAND = "".join(chr(code) for code in (86, 111, 105, 100))
RETIRED_TRAIL_ID = "".join(chr(code) for code in (118, 111, 105, 100)) + "_crown"


def repository_text_files():
    for path in ROOT.rglob("*"):
        if not path.is_file():
            continue
        if any(part in {".git", "target", "__pycache__"} for part in path.parts):
            continue
        try:
            yield path, path.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue


class RetiredBrandGuardTests(unittest.TestCase):
    def test_retired_brand_is_absent_from_repository_text(self):
        pattern = re.compile(r"\\b" + re.escape(RETIRED_BRAND) + r"\\b")
        matches = []
        for path, content in repository_text_files():
            if pattern.search(content):
                matches.append(str(path.relative_to(ROOT)))
        self.assertEqual([], matches, "Retired product branding remains in: " + ", ".join(matches))

    def test_old_wreath_identifier_is_not_publicly_referenced(self):
        matches = []
        for path, content in repository_text_files():
            if RETIRED_TRAIL_ID in content.casefold():
                matches.append(str(path.relative_to(ROOT)))
        self.assertEqual([], matches, "The old wreath ID remains in: " + ", ".join(matches))


if __name__ == "__main__":
    unittest.main()
