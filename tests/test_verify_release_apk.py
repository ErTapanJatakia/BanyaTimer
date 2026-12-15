import hashlib
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / ".github" / "scripts"))
from verify_release_apk import verify_release


class ReleaseVerifierTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.apk = self.root / "app-release.apk"
        self.apk.write_bytes(b"test-apk-bytes")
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
        self.assertEqual(hashlib.sha256(b"test-apk-bytes").hexdigest(), digest)
        content = self.manifest.read_text(encoding="utf-8")
        self.assertIn("Package: com.banyatimer.app", content)
        self.assertIn("INTERNET permission: absent", content)
        self.assertIn("Commit: test-commit", content)

    def test_rejects_wrong_package_or_version(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("versionCode='1'", "versionCode='2'"))

    def test_rejects_internet_permission(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(permissions="uses-permission: name='android.permission.INTERNET'")

    def test_rejects_wrong_signing_certificate(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(cert="SHA256: 00:11")

    def test_rejects_wrong_sdk_level(self):
        with self.assertRaises(SystemExit):
            self.run_verifier(badging=self.badging.replace("targetSdkVersion:'35'", "targetSdkVersion:'34'"))


if __name__ == "__main__":
    unittest.main()
