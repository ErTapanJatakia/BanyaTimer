#!/usr/bin/env python3
"""Verify a signed BanyaTimer release APK and write a traceability manifest."""
import argparse
import hashlib
import os
import re
import subprocess
import zipfile
from pathlib import Path

PROHIBITED_RELEASE_PERMISSIONS = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.CHANGE_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.CHANGE_WIFI_STATE",
    "android.permission.NEARBY_WIFI_DEVICES",
}


def verify_release(apk: Path, build_tools: Path, expected: dict[str, str],
                   expected_cert: str, commit: str, manifest: Path) -> str:
    aapt = build_tools / "aapt"
    apksigner = build_tools / "apksigner"
    badging = subprocess.check_output([str(aapt), "dump", "badging", str(apk)], text=True)
    package = re.search(r"^package: name='([^']+)' versionCode='([^']+)' versionName='([^']*)'", badging, re.M)
    if not package:
        raise SystemExit("Could not read release APK package/version metadata.")
    actual_package, actual_code, actual_name = package.groups()
    actual = {"package": actual_package, "versionCode": actual_code, "versionName": actual_name}
    expected_identity = {key: expected[key] for key in ("package", "versionCode", "versionName")}
    if actual != expected_identity:
        raise SystemExit(f"Release APK identity mismatch: expected {expected_identity}, got {actual}")

    min_sdk = re.search(r"^sdkVersion:'([^']+)'", badging, re.M)
    target_sdk = re.search(r"^targetSdkVersion:'([^']+)'", badging, re.M)
    if not min_sdk or min_sdk.group(1) != expected["minSdk"]:
        raise SystemExit("Release APK minimum SDK does not match the approved baseline.")
    if not target_sdk or target_sdk.group(1) != expected["targetSdk"]:
        raise SystemExit("Release APK target SDK does not match the approved baseline.")

    # aapt emits this marker when the packaged application is debuggable.
    # Treat any occurrence as a release-policy failure.
    if re.search(r"^application-debuggable$", badging, re.M):
        raise SystemExit("Release APK is marked debuggable; refusing release verification.")

    permissions = subprocess.check_output([str(aapt), "dump", "permissions", str(apk)], text=True)
    declared_permissions = set(re.findall(r"name='([^']+)'", permissions))
    prohibited_permissions = declared_permissions & PROHIBITED_RELEASE_PERMISSIONS
    if prohibited_permissions:
        raise SystemExit(
            "Unexpected network/diagnostic permissions found in the release APK: "
            + ", ".join(sorted(prohibited_permissions))
        )

    # QA-only diagnostics entry points must never ship in the production APK.
    # Inspect every DEX payload rather than relying on source-set or manifest assumptions.
    try:
        with zipfile.ZipFile(apk) as archive:
            dex_entries = [name for name in archive.namelist()
                           if re.fullmatch(r"classes(?:[0-9]+)?\\.dex", name)]
            if not dex_entries:
                raise SystemExit("Release APK contains no DEX payload to inspect.")
            for dex_name in dex_entries:
                if b"DiagnosticsActivity" in archive.read(dex_name):
                    raise SystemExit(
                        "QA-only DiagnosticsActivity is present in the production APK."
                    )
    except zipfile.BadZipFile as exc:
        raise SystemExit("Release APK is not a valid ZIP/APK archive.") from exc

    cert_output = subprocess.check_output(["keytool", "-printcert", "-jarfile", str(apk)], text=True)
    cert_match = re.search(r"SHA256:\s*([0-9A-Fa-f:]+)", cert_output)
    if not cert_match or cert_match.group(1).upper() != expected_cert.upper():
        raise SystemExit("Release APK signing certificate fingerprint mismatch.")

    signature_output = subprocess.check_output(
        [str(apksigner), "verify", "--verbose", str(apk)], text=True, stderr=subprocess.STDOUT
    ).strip()
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    manifest.parent.mkdir(parents=True, exist_ok=True)
    manifest.write_text("\n".join([
        "BanyaTimer release artifact verification", f"Commit: {commit}",
        f"Package: {actual_package}", f"Version: {actual_name}", f"Version code: {actual_code}",
        f"Minimum SDK: {min_sdk.group(1)}", f"Target SDK: {target_sdk.group(1)}",
        "Debuggable: false", "Prohibited network/diagnostic permissions: absent",
        "QA-only DiagnosticsActivity: absent from DEX payloads",
        f"Signing certificate SHA-256: {cert_match.group(1).upper()}",
        f"APK SHA-256: {digest}", f"APK size bytes: {apk.stat().st_size}",
        "Signature verification: passed", "Signature verifier output:", signature_output, ""
    ]), encoding="utf-8")
    return digest


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk", default="app/build/outputs/apk/release/app-release.apk")
    parser.add_argument("--build-tools", required=True)
    parser.add_argument("--manifest", default="app/build/outputs/apk/release/release-manifest.txt")
    args = parser.parse_args()
    expected = {
        "package": os.environ["EXPECTED_PACKAGE"],
        "versionCode": os.environ["EXPECTED_VERSION_CODE"],
        "versionName": os.environ["EXPECTED_VERSION_NAME"],
        "minSdk": os.environ["EXPECTED_MIN_SDK"],
        "targetSdk": os.environ["EXPECTED_TARGET_SDK"],
    }
    digest = verify_release(Path(args.apk), Path(args.build_tools), expected,
                            os.environ["EXPECTED_CERT_SHA256"], os.environ.get("GITHUB_SHA", "unknown"),
                            Path(args.manifest))
    print(f"Release APK verified. SHA-256: {digest}")


if __name__ == "__main__":
    main()
