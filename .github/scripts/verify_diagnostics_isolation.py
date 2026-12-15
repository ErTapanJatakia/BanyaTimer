#!/usr/bin/env python3
"""Enforce that optional diagnostics remain isolated from the production variant."""
from __future__ import annotations

import argparse
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
DIAGNOSTIC_MARKERS = ("BanyaTimerTracerApplication", "DiagnosticsActivity")
DIAGNOSTIC_COORDINATES = ("io.sentry", "ru.ok.tracer")
SOURCE_EXTENSIONS = {".kt", ".java", ".xml"}
NON_PRODUCTION_SOURCE_SETS = {
    "qa", "test", "androidTest", "qaTest", "qaUnitTest", "qaAndroidTest"
}


def _diagnostic_sources(app_src: Path):
    """Yield production-compilable source files from every non-QA source set."""
    if not app_src.is_dir():
        return
    for source_set in app_src.iterdir():
        if not source_set.is_dir() or source_set.name in NON_PRODUCTION_SOURCE_SETS:
            continue
        for path in source_set.rglob("*"):
            if path.is_file() and path.suffix in SOURCE_EXTENSIONS:
                yield path


def verify(root: Path) -> list[str]:
    errors: list[str] = []
    gradle = root / "app/build.gradle.kts"
    app_src = root / "app/src"
    main_manifest = app_src / "main/AndroidManifest.xml"
    qa_manifest = app_src / "qa/AndroidManifest.xml"
    qa_sources = app_src / "qa"

    if not gradle.is_file() or not main_manifest.is_file():
        return ["Required Android Gradle or production manifest file is missing."]

    build_text = gradle.read_text(encoding="utf-8")
    # Match dependency declarations across line breaks as well as single-line DSL.
    dependency_pattern = re.compile(
        r"(?P<configuration>[A-Za-z][A-Za-z0-9_]*)\s*\(\s*"
        r"""["'](?:io\.sentry|ru\.ok\.tracer):""",
        re.MULTILINE,
    )
    for match in dependency_pattern.finditer(build_text):
        configuration = match.group("configuration")
        if configuration != "qaImplementation":
            line_no = build_text.count("\n", 0, match.start()) + 1
            errors.append(
                f"Diagnostic dependency at app/build.gradle.kts:{line_no} "
                "must use qaImplementation."
            )
    if re.search(r'id\s*\(\s*"ru\.ok\.tracer"\s*\)', build_text):
        errors.append("The Tracer Gradle plugin must not be applied to the production app module.")

    try:
        manifest = ET.parse(main_manifest).getroot()
    except ET.ParseError as exc:
        return errors + [f"Production manifest is malformed: {exc}"]

    for permission in manifest.findall("uses-permission"):
        if permission.get(ANDROID + "name") == "android.permission.INTERNET":
            errors.append("Production manifest must not declare android.permission.INTERNET.")

    application = manifest.find("application")
    if application is not None:
        app_class = application.get(ANDROID + "name", "")
        if any(marker in app_class for marker in DIAGNOSTIC_MARKERS):
            errors.append("Production manifest must not select a diagnostics Application class.")

    for path in _diagnostic_sources(app_src):
        try:
            content = path.read_text(encoding="utf-8")
        except (OSError, UnicodeDecodeError):
            continue
        for marker in DIAGNOSTIC_MARKERS:
            if marker in content:
                errors.append(
                    f"Production source {path.relative_to(root)} contains QA-only marker {marker}."
                )
                break

    has_qa_diagnostics = False
    if qa_sources.exists():
        has_qa_diagnostics = any(
            marker in path.read_text(encoding="utf-8", errors="ignore")
            for path in qa_sources.rglob("*")
            if path.is_file() and path.suffix in SOURCE_EXTENSIONS
            for marker in DIAGNOSTIC_MARKERS
        )
    if has_qa_diagnostics:
        if not qa_manifest.is_file():
            errors.append("QA diagnostics sources require app/src/qa/AndroidManifest.xml.")
        else:
            try:
                qa_root = ET.parse(qa_manifest).getroot()
                qa_permissions = {
                    node.get(ANDROID + "name")
                    for node in qa_root.findall("uses-permission")
                }
                if "android.permission.INTERNET" not in qa_permissions:
                    errors.append("QA manifest must explicitly declare INTERNET for diagnostics.")
                qa_app = qa_root.find("application")
                if qa_app is None or "BanyaTimerTracerApplication" not in qa_app.get(ANDROID + "name", ""):
                    errors.append("QA manifest must select the diagnostics Application class.")
            except ET.ParseError as exc:
                errors.append(f"QA manifest is malformed: {exc}")

    return errors


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", type=Path, default=Path.cwd())
    args = parser.parse_args()
    errors = verify(args.root.resolve())
    if errors:
        print("\n".join(f"FAIL: {error}" for error in errors), file=sys.stderr)
        return 1
    print("Production/QA diagnostics source-set isolation policy: passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
