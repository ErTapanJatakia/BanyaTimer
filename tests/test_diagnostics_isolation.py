import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / ".github" / "scripts"))
from verify_diagnostics_isolation import verify


class DiagnosticsIsolationTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        (self.root / "app/src/main").mkdir(parents=True)
        (self.root / "app/src/qa").mkdir(parents=True)
        (self.root / "app/build.gradle.kts").write_text(
            'plugins { id("com.android.application") }\n'
            'dependencies { testImplementation("junit:junit:4.13.2") }\n',
            encoding="utf-8",
        )
        (self.root / "app/src/main/AndroidManifest.xml").write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
            '<application android:allowBackup="false" /></manifest>',
            encoding="utf-8",
        )
        self.addCleanup(self.temp.cleanup)

    def test_clean_offline_production_variant_passes(self):
        self.assertEqual([], verify(self.root))

    def test_rejects_internet_permission_in_production_manifest(self):
        path = self.root / "app/src/main/AndroidManifest.xml"
        path.write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
            '<uses-permission android:name="android.permission.INTERNET" />'
            '<application /></manifest>',
            encoding="utf-8",
        )
        self.assertTrue(any("INTERNET" in error for error in verify(self.root)))

    def test_rejects_diagnostics_sdk_on_production_configuration(self):
        path = self.root / "app/build.gradle.kts"
        path.write_text(
            'dependencies { implementation("io.sentry:sentry-android:8.59.0") }',
            encoding="utf-8",
        )
        self.assertTrue(any("qaImplementation" in error for error in verify(self.root)))

    def test_rejects_multiline_diagnostics_dependency_on_production_configuration(self):
        path = self.root / "app/build.gradle.kts"
        path.write_text(
            'dependencies {\n'
            '    implementation(\n'
            '        "io.sentry:sentry-android:8.59.0"\n'
            '    )\n'
            '}',
            encoding="utf-8",
        )
        self.assertTrue(any("qaImplementation" in error for error in verify(self.root)))

    def test_accepts_diagnostics_sdk_on_qa_configuration(self):
        path = self.root / "app/build.gradle.kts"
        path.write_text(
            'dependencies { qaImplementation("io.sentry:sentry-android:8.59.0") }',
            encoding="utf-8",
        )
        self.assertEqual([], verify(self.root))

    def test_rejects_tracer_gradle_plugin_on_app_module(self):
        path = self.root / "app/build.gradle.kts"
        path.write_text('plugins { id("ru.ok.tracer") version "1.6.0" }', encoding="utf-8")
        self.assertTrue(any("Gradle plugin" in error for error in verify(self.root)))

    def test_rejects_diagnostics_application_in_production_manifest(self):
        path = self.root / "app/src/main/AndroidManifest.xml"
        path.write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
            '<application android:name=".BanyaTimerTracerApplication" /></manifest>',
            encoding="utf-8",
        )
        self.assertTrue(any("diagnostics Application" in error for error in verify(self.root)))

    def test_rejects_diagnostics_class_in_main_production_sources(self):
        path = self.root / "app/src/main/Diagnostics.kt"
        path.write_text("class DiagnosticsActivity", encoding="utf-8")
        self.assertTrue(any("DiagnosticsActivity" in error for error in verify(self.root)))

    def test_rejects_diagnostics_class_in_release_source_set(self):
        path = self.root / "app/src/release"
        path.mkdir(parents=True)
        (path / "Diagnostics.kt").write_text("class DiagnosticsActivity", encoding="utf-8")
        self.assertTrue(any("DiagnosticsActivity" in error for error in verify(self.root)))

    def test_requires_qa_manifest_for_qa_diagnostics(self):
        path = self.root / "app/src/qa/DiagnosticsActivity.kt"
        path.write_text("class DiagnosticsActivity", encoding="utf-8")
        self.assertTrue(any("QA diagnostics sources require" in error for error in verify(self.root)))

    def test_qa_manifest_must_contain_internet_and_diagnostics_application(self):
        (self.root / "app/src/qa/DiagnosticsActivity.kt").write_text(
            "class DiagnosticsActivity", encoding="utf-8"
        )
        (self.root / "app/src/qa/AndroidManifest.xml").write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
            '<application android:name=".BanyaTimerTracerApplication" /></manifest>',
            encoding="utf-8",
        )
        errors = verify(self.root)
        self.assertTrue(any("INTERNET" in error for error in errors))

    def test_accepts_complete_qa_manifest_overlay(self):
        (self.root / "app/src/qa/DiagnosticsActivity.kt").write_text(
            "class DiagnosticsActivity", encoding="utf-8"
        )
        (self.root / "app/src/qa/AndroidManifest.xml").write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
            '<uses-permission android:name="android.permission.INTERNET" />'
            '<application android:name=".BanyaTimerTracerApplication" /></manifest>',
            encoding="utf-8",
        )
        self.assertEqual([], verify(self.root))


if __name__ == "__main__":
    unittest.main()
