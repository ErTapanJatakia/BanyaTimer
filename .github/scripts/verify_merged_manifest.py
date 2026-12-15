#!/usr/bin/env python3
"""Verify the merged Android debug manifest preserves BanyaTimer's security boundary."""
import argparse
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
COMPONENT_TAGS = ("activity", "activity-alias", "service", "receiver", "provider")
EXPECTED_EXPORTED = {
    ("com.banyatimer.app.MainActivity", "activity", None),
    ("com.banyatimer.app.BanyaTimerWidgetProvider", "receiver", None),
    ("com.banyatimer.app.TimerBootReceiver", "receiver", "android.permission.RECEIVE_BOOT_COMPLETED"),
    ("com.banyatimer.app.BanyaTimerTileService", "service", "android.permission.BIND_QUICK_SETTINGS_TILE"),
}
PROHIBITED_PERMISSIONS = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.CHANGE_NETWORK_STATE",
    "android.permission.ACCESS_WIFI_STATE",
    "android.permission.CHANGE_WIFI_STATE",
    "android.permission.NEARBY_WIFI_DEVICES",
}


def verify_manifest(path: Path) -> None:
    root = ET.parse(path).getroot()
    application = root.find("application")
    if application is None:
        raise SystemExit("Merged manifest has no application element.")

    components = [(tag, node) for tag in COMPONENT_TAGS for node in application.findall(tag)]
    if not components:
        raise SystemExit("Merged manifest contains no Android components.")

    names = [node.get(ANDROID + "name") for _, node in components]
    if any(not name for name in names):
        raise SystemExit("Merged manifest contains a component without android:name.")
    if len(names) != len(set(names)):
        raise SystemExit("Merged manifest contains duplicate component names.")

    for _, component in components:
        if ANDROID + "exported" not in component.attrib:
            raise SystemExit(
                f"Component {component.get(ANDROID + 'name')} has no explicit android:exported value."
            )

    exported = {
        (node.get(ANDROID + "name"), tag, node.get(ANDROID + "permission"))
        for tag, node in components
        if node.get(ANDROID + "exported") == "true"
    }
    if exported != EXPECTED_EXPORTED:
        raise SystemExit(f"Unexpected exported component set: {sorted(exported)}")

    permission_nodes = []
    for tag in ("uses-permission", "uses-permission-sdk-23", "uses-permission-sdk-m"):
        permission_nodes.extend(root.findall(tag))
    permissions = {node.get(ANDROID + "name") for node in permission_nodes}
    prohibited = permissions & PROHIBITED_PERMISSIONS
    if prohibited:
        raise SystemExit(f"Prohibited network/diagnostic permissions in merged manifest: {sorted(prohibited)}")

    if application.get(ANDROID + "usesCleartextTraffic") != "false":
        raise SystemExit("Merged manifest must explicitly disable cleartext traffic.")
    if application.get(ANDROID + "allowBackup") != "false":
        raise SystemExit("Merged manifest must explicitly disable application backup.")

    print(
        f"Merged manifest security verified: {len(components)} components, "
        f"{len(exported)} exported entry points, {len(permissions)} declared permissions."
    )


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--manifest", required=True, type=Path)
    args = parser.parse_args()
    verify_manifest(args.manifest)


if __name__ == "__main__":
    main()
