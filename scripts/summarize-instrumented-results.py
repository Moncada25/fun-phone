#!/usr/bin/env python3
"""Summarize instrumented test results and the incoming-call smoke as Markdown."""

from __future__ import annotations

import argparse
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from dataclasses import dataclass, field
from pathlib import Path
from typing import Dict, List

RESULTS_GLOB = "**/build/outputs/androidTest-results/connected/**/*.xml"
SUITE_DIR = Path("build/instrumented-suite")
MAX_LISTED_FAILURES = 60


@dataclass
class ModuleResult:
    tests: int = 0
    failures: int = 0
    skipped: int = 0
    seconds: float = 0.0
    failed_tests: List[str] = field(default_factory=list)


def module_name(root: Path, report: Path) -> str:
    parts = report.relative_to(root).parts
    return ":" + ":".join(parts[: parts.index("build")])


def collect(root: Path) -> Dict[str, ModuleResult]:
    modules: Dict[str, ModuleResult] = defaultdict(ModuleResult)
    for report in sorted(root.glob(RESULTS_GLOB)):
        try:
            tree = ET.parse(report)
        except ET.ParseError:
            continue
        suites = [tree.getroot()] if tree.getroot().tag == "testsuite" else tree.getroot().iter("testsuite")
        result = modules[module_name(root, report)]
        for suite in suites:
            for case in suite.iter("testcase"):
                result.tests += 1
                result.seconds += float(case.get("time") or 0)
                if case.find("failure") is not None or case.find("error") is not None:
                    result.failures += 1
                    class_name = (case.get("classname") or "").rsplit(".", 1)[-1]
                    result.failed_tests.append(f"{class_name}.{case.get('name')}")
                elif case.find("skipped") is not None:
                    result.skipped += 1
    return modules


def read_properties(path: Path) -> Dict[str, str]:
    if not path.is_file():
        return {}
    pairs = (line.split("=", 1) for line in path.read_text().splitlines() if "=" in line)
    return {key: value for key, value in pairs}


def smoke_lines(suite_dir: Path) -> List[str]:
    status_file = suite_dir / "smoke-status.txt"
    if not status_file.is_file():
        return ["- Incoming-call smoke: **did not run**"]
    passed = status_file.read_text().strip() == "0"
    lines = [f"- Incoming-call smoke: **{'passed' if passed else 'FAILED'}**"]
    output = suite_dir / "smoke-output.txt"
    if output.is_file():
        last = [line for line in output.read_text().splitlines() if line.strip()][-1:]
        lines += [f"  - `{line.strip()}`" for line in last]
    if not passed and (suite_dir / "smoke").is_dir():
        lines.append("  - Telecom, notification and logcat dumps are in the uploaded artifact.")
    return lines


def render(root: Path) -> str:
    modules = collect(root)
    suite_dir = root / SUITE_DIR
    device = read_properties(suite_dir / "device.txt")
    total = ModuleResult()
    lines = ["## Instrumented tests", ""]
    if device:
        lines += [
            f"Device: {device.get('model', '?')}, Android {device.get('release', '?')} "
            f"(API {device.get('sdk', '?')}), `{device.get('fingerprint', '?')}`",
            "",
        ]
    if modules:
        lines += ["| Module | Tests | Failed | Skipped | Time |", "| --- | ---: | ---: | ---: | ---: |"]
        for name, result in sorted(modules.items()):
            lines.append(
                f"| `{name}` | {result.tests} | {result.failures} | {result.skipped} | {result.seconds:.0f} s |"
            )
            total.tests += result.tests
            total.failures += result.failures
            total.skipped += result.skipped
            total.seconds += result.seconds
            total.failed_tests += [f"{name} {test}" for test in result.failed_tests]
        lines.append(
            f"| **Total** | **{total.tests}** | **{total.failures}** | **{total.skipped}** | **{total.seconds:.0f} s** |"
        )
    else:
        lines.append("No instrumented test results were found.")
    lines += ["", *smoke_lines(suite_dir)]
    if total.failed_tests:
        lines += ["", "### Failed tests", ""]
        lines += [f"- `{test}`" for test in total.failed_tests[:MAX_LISTED_FAILURES]]
        hidden = len(total.failed_tests) - MAX_LISTED_FAILURES
        if hidden > 0:
            lines.append(f"- and {hidden} more in the uploaded reports")
    return "\n".join(lines) + "\n"


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path.cwd())
    parser.add_argument("--output", type=Path, help="append the summary to this file instead of printing it")
    arguments = parser.parse_args()
    summary = render(arguments.root.resolve())
    if arguments.output:
        with arguments.output.open("a", encoding="utf-8") as handle:
            handle.write(summary)
    else:
        sys.stdout.write(summary)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
