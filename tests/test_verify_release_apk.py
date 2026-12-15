import hashlib
import subprocess
import sys
import tempfile
import zipfile
import unittest
from pathlib import Path
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / ".github" / "scripts"))
from verify_release_apk import verify_release


class ReleaseVerifierTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.apk = self.root / "app-release.apk"
        with zipfile.ZipFile(self.apk, "w") as archive:
            archive.writestr("classes.dex", b"baseline-app-dex")
        self.manifest = self.root / "release-manifest.txt"
        self.tools = self.root / "build-tools"
        self.expected = {
            "package": "com.banyatimer.app", "versionCode": "1",
            "versionName": "1.0.0", "minSdk": "23", "targetSdk": "35",
        }
        self.badging = (
            "package: name='com.banyatimer.app' versionCode='1' versionName='1.0.0'\n"
            "sdkVersion:'23'\ntargetSdkVersion:'35'\n"
        )

    def run_verifier(self, badging=None, permissions="", cert="SHA256: AA:BB", signer="Verified"):
        def check_output(command, **kwargs):
            if command[0].endswith("aapt") and command[1] == "dump" and command[2] == "badging":
                return self.badging if badging is None else badging
            if command[0].endswith("aapt") and command[1] == "dump" and command[2] == "permissions":
                return permissions
            if command[0] == "keytool":
                return cert
            return signer
        with patch("verify_release_apk.subprocess.check_output", side_effect=check_output):
            return verify_release(self.apk, self.tools, self.expected, "AA:BB", "test-commit", self.manifest)

    def test_valid_release_writes_digest_and_manifest(self):
        digest = self.run_verifier()
        self.assertEqual(hashlib.sha256(self.apk.read_bytes()).hexdigest(), digest)
        content = self.manifest.read_text(encoding="utf-8")
        self.assertIn("Package: com.banyatimer.app", content)
        self.assertIn("Debuggable: false", content)
        self.assertIn("Prohibited network/diagnostic permissions: absent", content)
        self.assertIn("QA-only DiagnosticsActivity: absent from DEX payloads", content)
        self.assertIn("Commit: test-commit", content)

    def test_rejects_debuggable_release(self):
        with self.assertRaisesRegex(SystemExit, "marked debuggable"):
            self.run_verifier(badging=self.badging + "application-debuggable\n")
        self.assertFalse(self.manifest.exists())

    def test_rejects_wrong_package_or_version(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("versionCode='1'", "versionCode='2'"))

    def test_rejects_each_prohibited_network_permission(self):
        prohibited = (
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.CHANGE_NETWORK_STATE",
            "android.permission.ACCESS_WIFI_STATE",
            "android.permission.CHANGE_WIFI_STATE",
            "android.permission.NEARBY_WIFI_DEVICES",
        )
        for permission in prohibited:
            with self.subTest(permission=permission):
                with self.assertRaisesRegex(SystemExit, "network/diagnostic permissions"):
                    self.run_verifier(permissions=f"uses-permission: name='{permission}'")

    def test_rejects_qa_diagnostics_activity_in_any_dex_payload(self):
        with zipfile.ZipFile(self.apk, "w") as archive:
            archive.writestr("classes.dex", b"normal-dex")
            archive.writestr("classes2.dex", b"prefix DiagnosticsActivity suffix")
        with self.assertRaisesRegex(SystemExit, "QA-only DiagnosticsActivity"):
            self.run_verifier()
        self.assertFalse(self.manifest.exists())

    def test_rejects_apk_without_dex_payload(self):
        with zipfile.ZipFile(self.apk, "w") as archive:
            archive.writestr("resources.arsc", b"resources")
        with self.assertRaisesRegex(SystemExit, "no DEX payload"):
            self.run_verifier()
        self.assertFalse(self.manifest.exists())

    def test_rejects_malformed_apk_archive(self):
        self.apk.write_bytes(b"not-a-zip")
        with self.assertRaisesRegex(SystemExit, "valid ZIP/APK"):
            self.run_verifier()
        self.assertFalse(self.manifest.exists())

    def test_rejects_wrong_signing_certificate(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(cert="SHA256: 00:11")

    def test_rejects_wrong_sdk_level(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("targetSdkVersion:'35'", "targetSdkVersion:'34'"))

    def test_rejects_missing_minimum_sdk_metadata(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("sdkVersion:'23'", ""))

    def test_rejects_missing_target_sdk_metadata(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("targetSdkVersion:'35'", ""))

    def test_rejects_malformed_certificate_fingerprint(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(cert="SHA256: not-a-fingerprint")

    def test_does_not_write_manifest_when_identity_validation_fails(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("com.banyatimer.app", "com.example.other"))
        self.assertFalse(self.manifest.exists())

    def test_rejects_failed_apk_signature_verification(self):
        def check_output(command, **kwargs):
            if command[0].endswith("aapt") and command[2] == "badging":
                return self.badging
            if command[0].endswith("aapt") and command[2] == "permissions":
                return ""
            if command[0] == "keytool":
                return "SHA256: AA:BB"
            if command[0].endswith("apksigner"):
                raise subprocess.CalledProcessError(1, command, output="DOES NOT VERIFY")
            return ""
        with patch("verify_release_apk.subprocess.check_output", side_effect=check_output):
            with self.assertRaises(subprocess.CalledProcessError):
                verify_release(self.apk, self.tools, self.expected, "AA:BB", "test-commit", self.manifest)
        self.assertFalse(self.manifest.exists())


if __name__ == "__main__":
    unittest.main()
