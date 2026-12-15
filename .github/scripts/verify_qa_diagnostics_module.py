#!/usr/bin/env python3
"""Verify telemetry SDKs and network access exist only in the standalone QA app."""
from __future__ import annotations
import argparse, sys, xml.etree.ElementTree as ET
from pathlib import Path
ANDROID = "{http://schemas.android.com/apk/res/android}"

def verify(root: Path) -> list[str]:
    errors=[]
    gradle=root/"diagnostics/build.gradle.kts"
    manifest_path=root/"diagnostics/src/qa/AndroidManifest.xml"
    app_gradle=root/"app/build.gradle.kts"
    app_manifest=root/"app/src/main/AndroidManifest.xml"
    if not gradle.is_file() or not manifest_path.is_file():
        return ["Standalone diagnostics module or its manifest is missing."]
    build=gradle.read_text(encoding="utf-8")
    for token in ('id("com.android.application")','id("ru.ok.tracer")','applicationId = "com.banyatimer.diagnostics"','applicationIdSuffix = ".qa"'):
        if token not in build: errors.append(f"Diagnostics module is missing required isolation setting: {token}")
    if 'project(":app")' in build or 'project(path = ":app")' in build:
        errors.append("Standalone diagnostics module must not depend on the production :app module.")
    import re
    flattened_build = build.replace("\n", " ")
    sdk_declarations = re.findall(
        r'(?:(?P<configuration>[A-Za-z][A-Za-z0-9_]*)[ ]*[(][ ]*["]|add[(]["](?P<added_configuration>[A-Za-z][A-Za-z0-9_]*)["],[ ]*["])(?:ru[.]ok[.]tracer|io[.]sentry):',
        flattened_build,
    )
    sdk_declarations = [configuration or added for configuration, added in sdk_declarations]
    if not sdk_declarations:
        errors.append("Diagnostics module must declare its Tracer and Sentry SDKs.")
    elif any(configuration != "qaImplementation" for configuration in sdk_declarations):
        errors.append("Every Tracer/Sentry SDK dependency must use qaImplementation.")
    qa_sources = root/"diagnostics/src/qa"
    if not (qa_sources/"java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt").is_file():
        errors.append("Tracer/Sentry Application initializer must exist only in the QA source set.")
    if not (qa_sources/"java/com/banyatimer/diagnostics/DiagnosticsActivity.kt").is_file():
        errors.append("Diagnostics launcher must exist only in the QA source set.")
    main_sources = root/"diagnostics/src/main"
    if main_sources.exists() and any(main_sources.rglob("*.kt")):
        for source in main_sources.rglob("*.kt"):
            text = source.read_text(encoding="utf-8", errors="ignore")
            if "Tracer" in text or "Sentry" in text or "DiagnosticsActivity" in text:
                errors.append("Telemetry implementation must not exist in diagnostics main source set.")
    if app_gradle.is_file():
        app_build=app_gradle.read_text(encoding="utf-8")
        if "ru.ok.tracer:" in app_build or "io.sentry:" in app_build or 'id("ru.ok.tracer")' in app_build:
            errors.append("Production app module must not declare Tracer/Sentry SDKs or the Tracer plugin.")
    try: manifest=ET.parse(manifest_path).getroot()
    except ET.ParseError as exc: return errors+[f"Diagnostics manifest is malformed: {exc}"]
    permissions={x.get(ANDROID+"name") for x in manifest.findall("uses-permission")}
    if "android.permission.INTERNET" not in permissions: errors.append("Standalone diagnostics manifest must declare INTERNET explicitly.")
    app=manifest.find("application")
    if app is None or not app.get(ANDROID+"name","").endswith("BanyaTimerTracerApplication"):
        errors.append("Standalone diagnostics manifest must select BanyaTimerTracerApplication.")
    activities=[] if app is None else app.findall("activity")
    if not any(x.get(ANDROID+"name","").endswith("DiagnosticsActivity") and x.get(ANDROID+"exported")=="true" for x in activities):
        errors.append("Standalone diagnostics app must expose its QA-only launcher activity.")
    if app_manifest.is_file():
        try:
            prod=ET.parse(app_manifest).getroot()
            perms={x.get(ANDROID+"name") for x in prod.findall("uses-permission")}
            if "android.permission.INTERNET" in perms: errors.append("Production app manifest must remain free of INTERNET permission.")
            prod_app=prod.find("application")
            if prod_app is not None and "BanyaTimerTracerApplication" in prod_app.get(ANDROID+"name",""):
                errors.append("Production app manifest must not select the diagnostics Application class.")
        except ET.ParseError as exc: errors.append(f"Production app manifest is malformed: {exc}")
    return errors

def main() -> int:
    p=argparse.ArgumentParser(); p.add_argument("--root",type=Path,default=Path.cwd()); args=p.parse_args()
    errors=verify(args.root.resolve())
    if errors: print("\n".join(f"FAIL: {e}" for e in errors),file=sys.stderr); return 1
    print("Standalone QA diagnostics module isolation policy: passed."); return 0
if __name__=="__main__": raise SystemExit(main())
