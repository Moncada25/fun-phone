#!/usr/bin/env python3
"""Fail when a document restates a value that release.properties or Room already owns."""

from __future__ import annotations

import re
import sys
import tempfile
from pathlib import Path
from typing import Dict, List, Tuple

CONVENTION = "docs/conventions/single-source-versions.md"
VERSION = r"\d+\.\d+\.\d+"
CURRENT_STATE_CLAIMS: Dict[str, List[Tuple[str, str]]] = {
    "PRD.md": [
        (rf"\*\*Version\*\*:.*{VERSION}", "the Version field states a release"),
        (rf"PRD reflects Fun Phone v?{VERSION}", "the closing note states a release"),
        (r"Current Capabilities \(v\d", "the capabilities heading states a release"),
        (r"AppDatabase`?\s*v\d+", "the Room version is restated"),
    ],
    "FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md": [
        (rf"Current source metadata.*{VERSION}", "the current metadata line states a release"),
        (r"Room remains at (version )?\**\d+", "the current Room version is restated"),
    ],
}
SDK_CLAIMS = [
    (r"\*\*Minimum SDK\*\*: (\d+)", "MIN_SDK"),
    (r"\*\*Target/Compile SDK\*\*: (\d+)", "TARGET_SDK"),
]


def read_release(root: Path) -> Dict[str, str]:
    lines = (root / "release.properties").read_text(encoding="utf-8").splitlines()
    return dict(line.split("=", 1) for line in lines if "=" in line)


def check(root: Path) -> List[str]:
    release = read_release(root)
    failures: List[str] = []
    for name, claims in CURRENT_STATE_CLAIMS.items():
        document = root / name
        if not document.is_file():
            continue
        for number, line in enumerate(document.read_text(encoding="utf-8").splitlines(), start=1):
            for pattern, reason in claims:
                if re.search(pattern, line):
                    failures.append(f"{name}:{number}: {reason}; point to its source instead")
            if name == "PRD.md":
                for pattern, key in SDK_CLAIMS:
                    match = re.search(pattern, line)
                    if match and match.group(1) != release.get(key):
                        failures.append(
                            f"{name}:{number}: says {match.group(1)}, release.properties has {key}={release.get(key)}"
                        )
    return failures


def self_test() -> List[str]:
    cases = [
        ("- **Version**: 3.21.1 (Build 270)\n", "", 1),
        ("- **Version**: the one in `release.properties`\n- **Minimum SDK**: 29 (Android 10).\n", "", 0),
        ("- **Minimum SDK**: 26 (Android 8).\n", "", 1),
        ("- Room (`AppDatabase` v32) with exported schemas\n", "", 1),
        ("", "**Current source metadata:** `3.20.2` / code `262`\n", 1),
        ("", "- [ ] Room remains at version 31 (current executable baseline).\n", 1),
        ("", "## Release 3.17.8 / 238 — Stable rollback\n- [x] Version `3.17.8` generated.\n", 0),
    ]
    problems: List[str] = []
    for prd, spec, expected in cases:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "release.properties").write_text("VERSION_NAME=9.9.9\nMIN_SDK=29\nTARGET_SDK=37\n")
            (root / "PRD.md").write_text(prd)
            (root / "FUN_PHONE_PROGRESSIVE_RELEASE_SPEC.md").write_text(spec)
            found = len(check(root))
            if found != expected:
                problems.append(f"self-test: expected {expected} failure(s), found {found}: {(prd + spec)!r}")
    return problems


def main() -> int:
    root = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent
    failures = self_test() + check(root)
    if failures:
        print("\n".join(failures))
        print(f"Convention: {CONVENTION}")
        return 1
    print("Documents point to release.properties and Room instead of restating them.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
