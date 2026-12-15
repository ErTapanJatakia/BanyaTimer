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


def verify(root: Path) -> list[str]:
    errors: list[str] = []
    gradle = root / "app/build.gradle.kts"
    main_manifest = root / "app/src/main/AndroidManifest.xml"
    qa_manifest = root / "app/src/qa/AndroidManifest.xml"
    main_sources = root / "app/src/main"
    qa_sources = root / "app/src/qa"

    if not gradle.is_file() or not main_manifest.is_file():
        return ["Required Android Gradle or production manifest file is missing."]

    build_text = gradle.read_text(encoding="utf-8")
    # Dependencies must be attached to a QA-only configuration, never a production
    # configuration such as implementation/api/runtimeOnly/compileOnly.
    for line_no, line in enumerate(build_text.splitlines(), 1):
        if any(coordinate in line for coordinate in DIAGNOSTIC_COORDINATES):
            if not re.search(r"\\bqaImplementation\\s*\\(", line):
                errors.append(
                    f"Diagnostic dependency at app/build.gradle.kts:{line_no} "
                    "must use qaImplementation."
                )
    if re.search(r'id\\s*\\(\\s*"ru\\.ok\\.tracer"\\s*\\)', build_text):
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

    if main_sources.exists():
        for path in main_sources.rglob("*"):
            if path.is_file() and path.suffix in {".kt", ".java", ".xml"}:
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

    # If diagnostics are introduced, their entry point and permission must live in
    # the QA source set. A clean production-only tree needs no QA overlay.
    has_qa_diagnostics = False
    if qa_sources.exists():
        has_qa_diagnostics = any(
            marker in path.read_text(encoding="utf-8", errors="ignore")
            for path in qa_sources.rglob("*")
            if path.is_file() and path.suffix in {".kt", ".java", ".xml"}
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
                if qa_app is None or not any(
                    marker in qa_app.get(ANDROID + "name", "")
                    for marker in ("BanyaTimerTracerApplication",)
                ):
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
        print("\\n".join(f"FAIL: {error}" for error in errors), file=sys.stderr)
        return 1
    print("Production/QA diagnostics source-set isolation policy: passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
