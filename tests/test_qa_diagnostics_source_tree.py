import shutil
import tempfile
import unittest
from pathlib import Path

from verify_qa_diagnostics_source_tree import verify


class QaDiagnosticsSourceTreeTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.source_root = self.root / "diagnostics/src/qa/java/com/banyatimer/diagnostics"
        self.source_root.mkdir(parents=True)
        (self.source_root / "DiagnosticsActivity.kt").write_text(
            "class DiagnosticsActivity { val marker = \"BanyaTimer-QA-TRACER-EVENT\" }",
            encoding="utf-8",
        )
        self.addCleanup(self.temp.cleanup)

    def test_clean_qa_source_tree_passes(self):
        self.assertEqual([], verify(self.root))

    def test_scans_additional_kotlin_files(self):
        (self.source_root / "UnexpectedHelper.kt").write_text(
            "class UnexpectedHelper { fun read() = getSharedPreferences(\"sessions\", 0) }",
            encoding="utf-8",
        )
        errors = verify(self.root)
        self.assertTrue(any("UnexpectedHelper.kt" in error for error in errors))

    def test_rejects_device_identifier_in_any_qa_file(self):
        (self.source_root / "DeviceProbe.kt").write_text(
            "val identifier = Settings.Secure.ANDROID_ID",
            encoding="utf-8",
        )
        self.assertTrue(any("device identifiers" in error for error in verify(self.root)))

    def test_rejects_raw_network_client_in_helper(self):
        (self.source_root / "NetworkProbe.kt").write_text(
            "val client = OkHttpClient()",
            encoding="utf-8",
        )
        self.assertTrue(any("raw network clients" in error for error in verify(self.root)))

    def test_missing_qa_source_set_fails_closed(self):
        shutil.rmtree(self.root / "diagnostics/src/qa")
        self.assertTrue(any("missing" in error for error in verify(self.root)))


if __name__ == "__main__":
    unittest.main()
