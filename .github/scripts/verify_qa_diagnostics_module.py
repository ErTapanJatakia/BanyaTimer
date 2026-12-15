#!/usr/bin/env python3
"""Verify telemetry SDKs and network access exist only in the standalone QA app."""
from __future__ import annotations
import argparse, re, sys, xml.etree.ElementTree as ET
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
    workflow_path = root/".github/workflows/android.yml"
    if workflow_path.is_file():
        workflow = workflow_path.read_text(encoding="utf-8")
        if "BanyaTimer-qa-diagnostics" in workflow or "diagnostics/build/outputs/apk/qa" in workflow:
            errors.append("Public CI must not upload the standalone QA diagnostics APK as an artifact.")
        pr_build = re.search(
            r'- name: Build standalone QA diagnostics application \(pull request, no secrets\)(?P<body>.*?)(?=\n      - name:|\Z)',
            workflow, re.S,
        )
        if not pr_build or "if: github.event_name == 'pull_request'" not in pr_build.group("body"):
            errors.append("Pull requests must build QA diagnostics in a dedicated uncredentialed step.")
        elif re.search(r'TRACER_(?:APP_TOKEN|PLUGIN_TOKEN|SENTRY_DSN)\s*:', pr_build.group("body")):
            errors.append("Pull-request QA diagnostics builds must never receive telemetry secrets.")
        trusted_build = re.search(
            r'- name: Build standalone QA diagnostics application \(trusted event, secrets\)(?P<body>.*?)(?=\n      - name:|\Z)',
            workflow, re.S,
        )
        if not trusted_build:
            errors.append("Trusted QA diagnostics builds must use a separate secret-bearing step.")
        else:
            trusted_body = trusted_build.group("body")
            if "if: github.event_name != 'pull_request' && github.ref == 'refs/heads/main'" not in trusted_body:
                errors.append("Telemetry secrets may be injected only for non-pull-request events on the protected main branch.")
            for secret in ("TRACER_APP_TOKEN", "TRACER_PLUGIN_TOKEN", "TRACER_SENTRY_DSN"):
                if f"{secret}: ${{{{ secrets.{secret} }}}}" not in trusted_body:
                    errors.append(f"Trusted QA diagnostics build must inject {secret} from Actions secrets.")
    required_build_safeguards = (
        'providers.environmentVariable("TRACER_SENTRY_DSN")',
        'providers.environmentVariable("TRACER_APP_TOKEN")',
        'providers.environmentVariable("TRACER_PLUGIN_TOKEN")',
        "uploadMapping = false",
        "uploadNativeSymbols = false",
        "dontFailOnUploadFailure = true",
    )
    for safeguard in required_build_safeguards:
        if safeguard not in build:
            errors.append(f"QA diagnostics build is missing secret-handling or upload safeguard: {safeguard}")
    default_config = re.search(r"defaultConfig\s*\{(?P<body>.*?)\}", build, re.S)
    if default_config and any(token in default_config.group("body") for token in (
        "TRACER_SENTRY_DSN", "appToken", "pluginToken",
    )):
        errors.append("QA telemetry DSN and Tracer credentials must not be configured in defaultConfig.")
    qa_blocks = re.findall(r'create\("qa"\)\s*\{(?P<body>.*?)\}', build, re.S)
    if not any('buildConfigField("String", "TRACER_SENTRY_DSN"' in body for body in qa_blocks):
        errors.append("Sentry DSN BuildConfig field must be scoped to the qa build type.")
    if not any(all(token in body for token in (
        "appToken = tracerAppToken",
        "pluginToken = tracerPluginToken",
        "isDisabled = tracerAppToken.isBlank()",
    )) for body in qa_blocks):
        errors.append("Tracer credentials and disabled-by-default handling must be scoped to the qa plugin configuration.")
    default_tracer = re.search(r'create\("defaultConfig"\)\s*\{(?P<body>.*?)\}', build, re.S)
    if not default_tracer:
        errors.append("Tracer plugin must define a credential-free defaultConfig for non-QA variants.")
    else:
        default_tracer_body = default_tracer.group("body")
        for safeguard in ('appToken = ""', 'pluginToken = ""', "isDisabled = true"):
            if safeguard not in default_tracer_body:
                errors.append(f"Tracer defaultConfig must remain credential-free and disabled: {safeguard}")
        if "tracerAppToken" in default_tracer_body or "tracerPluginToken" in default_tracer_body:
            errors.append("Tracer environment credentials must never be inherited by the defaultConfig plugin scope.")
    if 'providers.gradleProperty("sentryDsn")' in build:
        errors.append("QA Sentry DSN must be supplied only through the Actions environment secret.")
    if "setDebugUpload(" in build:
        errors.append("Tracer debug-upload policy belongs in CoreTracerConfiguration, not the Gradle plugin DSL.")
    if re.search(r'(?:appToken|pluginToken|sentryDsn)\s*=\s*["][^"]{8,}', build):
        errors.append("QA diagnostics credentials/DSN must not be hard-coded in Gradle source.")
    if any(token in build for token in ("CrashFreeConfiguration", "DiskUsageConfiguration", "tracer-disk-usage")):
        errors.append("QA diagnostics must not collect automatic crash-free session or disk-usage telemetry.")
    for token in ('id("com.android.application")','id("ru.ok.tracer")','applicationId = "com.banyatimer.diagnostics"','applicationIdSuffix = ".qa"'):
        if token not in build: errors.append(f"Diagnostics module is missing required isolation setting: {token}")
    if 'project(":app")' in build or 'project(path = ":app")' in build:
        errors.append("Standalone diagnostics module must not depend on the production :app module.")
    flattened_build = build.replace("\n", " ")
    sdk_declarations = re.findall(
        r'(?:([A-Za-z][A-Za-z0-9_]*)[ ]*[(][ ]*|add[(]["]([A-Za-z][A-Za-z0-9_]*)["],[ ]*(?:platform[(])?)[\"\'](?:ru[.]ok[.]tracer|io[.]sentry):',
        flattened_build,
    )
    sdk_declarations = [configuration or added for configuration, added in sdk_declarations]
    if not sdk_declarations:
        errors.append("Diagnostics module must declare its Tracer and Sentry SDKs.")
    elif any(configuration != "qaImplementation" for configuration in sdk_declarations):
        errors.append("Every Tracer/Sentry SDK dependency must use qaImplementation.")
    qa_sources = root/"diagnostics/src/qa"
    initializer_path = qa_sources/"java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt"
    activity_path = qa_sources/"java/com/banyatimer/diagnostics/DiagnosticsActivity.kt"
    if initializer_path.is_file() and activity_path.is_file():
        initializer = initializer_path.read_text(encoding="utf-8", errors="ignore")
        activity = activity_path.read_text(encoding="utf-8", errors="ignore")
        required_sentry_guards = (
            "setDebugUpload(false)",
            "options.isAttachScreenshot = false",
            "options.isAttachViewHierarchy = false",
            "options.enableAllAutoBreadcrumbs(false)",
            "options.isSendDefaultPii = false",
            "options.isAnrEnabled = false",
            "options.isEnableNdk = false",
            "options.isEnableAutoSessionTracking = false",
        )
        for guard in required_sentry_guards:
            if guard not in initializer:
                errors.append(f"QA Sentry privacy guard is missing: {guard}")
        unsafe_sentry_settings = (
            r"\bsetDebugUpload\s*\(\s*true\s*\)",
            r"\bisSendDefaultPii\s*=\s*true\b",
            r"\bisAttachScreenshot\s*=\s*true\b",
            r"\bisAttachViewHierarchy\s*=\s*true\b",
            r"\benableAllAutoBreadcrumbs\s*\(\s*true\s*\)",
            r"\bisAnrEnabled\s*=\s*true\b",
            r"\bisEnableNdk\s*=\s*true\b",
            r"\bisEnableAutoSessionTracking\s*=\s*true\b",
        )
        if any(re.search(pattern, initializer) for pattern in unsafe_sentry_settings):
            errors.append("QA diagnostics must not enable PII, screenshots, view hierarchy, automatic breadcrumbs, ANR, native reporting, automatic session tracking or debug uploads.")
        forbidden_data_access = (
            r"getSharedPreferences\s*\(", r"SharedPreferences", r"SQLiteDatabase",
            r"android\.database\.sqlite", r"ContentResolver", r"TelephonyManager",
            r"LocationManager", r"Settings\.Secure", r"Build\.",
            r"getExternalFilesDir\s*\(", r"sessionRepository", r"SessionDao",
            r"SessionEntity", r"RoomDatabase", r"android\.util\.Log",
            r"\bLog\.[vdiwe]\s*\(", r"\bprintln\s*\(",
            r"ANDROID_ID", r"AdvertisingIdClient", r"FirebaseAnalytics",
            r"AppSetId", r"getDeviceId\s*\(", r"getImei\s*\(",
            r"getSubscriberId\s*\(", r"getLine1Number\s*\(",
            r"getMacAddress\s*\(",
        )
        qa_source = initializer + "\n" + activity
        for pattern in forbidden_data_access:
            if re.search(pattern, qa_source):
                errors.append(f"QA diagnostics must not access user/device records: {pattern}")
        for marker in ("BanyaTimer-QA-TRACER-EVENT", "BanyaTimer-QA-SENTRY-EVENT", "BanyaTimer-QA-FATAL-HANDLER-CHAIN"):
            if marker not in activity:
                errors.append(f"QA diagnostics must retain the fixed synthetic marker: {marker}")
    if not initializer_path.is_file():
        errors.append("Tracer/Sentry Application initializer must exist only in the QA source set.")
    if not activity_path.is_file():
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
    if app is not None:
        required_app_flags = {
            ANDROID + "allowBackup": "false",
            ANDROID + "fullBackupContent": "false",
            ANDROID + "usesCleartextTraffic": "false",
        }
        for attribute, expected in required_app_flags.items():
            if app.get(attribute) != expected:
                errors.append(f"Standalone QA application must set {attribute.rsplit('}', 1)[-1]}={expected}.")
    activities=[] if app is None else app.findall("activity")
    if not any(x.get(ANDROID+"name","").endswith("DiagnosticsActivity") and x.get(ANDROID+"exported")=="true" for x in activities):
        errors.append("Standalone diagnostics app must expose its QA-only launcher activity.")
    if app is not None:
        if len(activities) != 1 or any(app.findall(tag) for tag in ("service", "receiver", "provider")):
            errors.append("Standalone QA app must expose only its single launcher activity; no additional components are permitted.")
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
