import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / ".github" / "scripts"))
from verify_merged_manifest import verify_manifest


VALID = """<manifest xmlns:android="http://schemas.android.com/apk/res/android">
  <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
  <application android:allowBackup="false" android:usesCleartextTraffic="false">
    <activity android:name="com.banyatimer.app.MainActivity" android:exported="true" />
    <receiver android:name="com.banyatimer.app.BanyaTimerWidgetProvider" android:exported="true" />
    <receiver android:name="com.banyatimer.app.TimerBootReceiver" android:exported="true" android:permission="android.permission.RECEIVE_BOOT_COMPLETED" />
    <service android:name="com.banyatimer.app.BanyaTimerTileService" android:exported="true" android:permission="android.permission.BIND_QUICK_SETTINGS_TILE" />
    <receiver android:name="com.banyatimer.app.TimerAlarmReceiver" android:exported="false" />
  </application>
</manifest>"""


class MergedManifestSecurityTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.manifest = Path(self.temp.name) / "AndroidManifest.xml"
        self.manifest.write_text(VALID, encoding="utf-8")

    def verify_text(self, text):
        self.manifest.write_text(text, encoding="utf-8")
        verify_manifest(self.manifest)

    def test_accepts_expected_hardened_manifest(self):
        self.verify_text(VALID)

    def test_rejects_internet_permission_in_merged_manifest(self):
        bad = VALID.replace(
            '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
            '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />'
            '<uses-permission android:name="android.permission.INTERNET" />'
        )
        with self.assertRaisesRegex(SystemExit, "Prohibited"):
            self.verify_text(bad)

    def test_rejects_every_prohibited_network_permission(self):
        prohibited = (
            "INTERNET",
            "ACCESS_NETWORK_STATE",
            "CHANGE_NETWORK_STATE",
            "ACCESS_WIFI_STATE",
            "CHANGE_WIFI_STATE",
            "NEARBY_WIFI_DEVICES",
        )
        for permission in prohibited:
            with self.subTest(permission=permission):
                bad = VALID.replace(
                    '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
                    '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />'
                    f'<uses-permission android:name="android.permission.{permission}" />'
                )
                with self.assertRaisesRegex(SystemExit, "Prohibited"):
                    self.verify_text(bad)

    def test_rejects_prohibited_sdk_scoped_permission(self):
        bad = VALID.replace(
            '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
            '<uses-permission-sdk-23 android:name="android.permission.ACCESS_NETWORK_STATE" />'
        )
        with self.assertRaisesRegex(SystemExit, "Prohibited"):
            self.verify_text(bad)

    def test_rejects_prohibited_sdk_m_scoped_permission(self):
        bad = VALID.replace(
            '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
            '<uses-permission-sdk-m android:name="android.permission.NEARBY_WIFI_DEVICES" />'
        )
        with self.assertRaisesRegex(SystemExit, "Prohibited"):
            self.verify_text(bad)

    def test_rejects_unexpected_exported_component(self):
        bad = VALID.replace(
            '</application>',
            '<receiver android:name="com.banyatimer.app.UnexpectedReceiver" android:exported="true" /></application>'
        )
        with self.assertRaisesRegex(SystemExit, "Unexpected exported"):
            self.verify_text(bad)

    def test_rejects_component_without_explicit_exported(self):
        bad = VALID.replace(
            '<receiver android:name="com.banyatimer.app.TimerAlarmReceiver" android:exported="false" />',
            '<receiver android:name="com.banyatimer.app.TimerAlarmReceiver" />'
        )
        with self.assertRaisesRegex(SystemExit, "no explicit"):
            self.verify_text(bad)

    def test_rejects_duplicate_component_names(self):
        bad = VALID.replace(
            '</application>',
            '<receiver android:name="com.banyatimer.app.TimerAlarmReceiver" android:exported="false" /></application>'
        )
        with self.assertRaisesRegex(SystemExit, "duplicate"):
            self.verify_text(bad)

    def test_rejects_cleartext_traffic(self):
        bad = VALID.replace('android:usesCleartextTraffic="false"', 'android:usesCleartextTraffic="true"')
        with self.assertRaisesRegex(SystemExit, "cleartext"):
            self.verify_text(bad)

    def test_rejects_backup_enabled(self):
        bad = VALID.replace('android:allowBackup="false"', 'android:allowBackup="true"')
        with self.assertRaisesRegex(SystemExit, "backup"):
            self.verify_text(bad)


if __name__ == "__main__":
    unittest.main()
