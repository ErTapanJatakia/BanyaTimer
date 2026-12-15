import sys, tempfile, unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/".github"/"scripts"))
from verify_qa_diagnostics_module import verify

class QaDiagnosticsModuleTests(unittest.TestCase):
 def setUp(self):
  self.temp=tempfile.TemporaryDirectory(); self.root=Path(self.temp.name)
  (self.root/"diagnostics/src/qa").mkdir(parents=True); (self.root/"app/src/main").mkdir(parents=True)
  (self.root/".github/workflows").mkdir(parents=True)
  (self.root/".github/workflows/android.yml").write_text("""name: Android CI
jobs:
  build:
    steps:
      - name: Build standalone QA diagnostics application (pull request, no secrets)
        if: github.event_name == 'pull_request'
        run: gradle --no-daemon :diagnostics:assembleQa
      - name: Build standalone QA diagnostics application (trusted event, secrets)
        if: github.event_name != 'pull_request' && github.ref == 'refs/heads/main'
        env:
          TRACER_APP_TOKEN: ${{ secrets.TRACER_APP_TOKEN }}
          TRACER_PLUGIN_TOKEN: ${{ secrets.TRACER_PLUGIN_TOKEN }}
          TRACER_SENTRY_DSN: ${{ secrets.TRACER_SENTRY_DSN }}
        run: gradle --no-daemon :diagnostics:assembleQa
""",encoding="utf-8")
  (self.root/"diagnostics/build.gradle.kts").write_text('plugins { id("com.android.application"); id("ru.ok.tracer") }\nandroid { defaultConfig { applicationId = "com.banyatimer.diagnostics" }; buildTypes { create("qa") { applicationIdSuffix = ".qa"; buildConfigField("String", "TRACER_SENTRY_DSN", "\\\"$escapedSentryDsn\\\"") } } }\ndependencies { add("qaImplementation", platform("io.sentry:sentry-bom:8.59.0")); add("qaImplementation", "ru.ok.tracer:tracer-crash-report:1.6.0") }\nval sentryDsn = providers.environmentVariable("TRACER_SENTRY_DSN")\nval tracerAppToken = providers.environmentVariable("TRACER_APP_TOKEN")\nval tracerPluginToken = providers.environmentVariable("TRACER_PLUGIN_TOKEN")\ntracer { create("defaultConfig") { appToken = ""; pluginToken = ""; isDisabled = true; uploadMapping = false; uploadNativeSymbols = false; dontFailOnUploadFailure = true }; create("qa") { appToken = tracerAppToken; pluginToken = tracerPluginToken; isDisabled = tracerAppToken.isBlank(); uploadMapping = false; uploadNativeSymbols = false; dontFailOnUploadFailure = true } }',encoding="utf-8")
  (self.root/"diagnostics/src/qa/AndroidManifest.xml").write_text('<manifest xmlns:android="http://schemas.android.com/apk/res/android"><uses-permission android:name="android.permission.INTERNET"/><application android:name=".BanyaTimerTracerApplication" android:allowBackup="false" android:fullBackupContent="false" android:usesCleartextTraffic="false"><activity android:name=".DiagnosticsActivity" android:exported="true"/></application></manifest>',encoding="utf-8")
  (self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics").mkdir(parents=True)
  (self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt").write_text("""class BanyaTimerTracerApplication {
 CoreTracerConfiguration.build { setDebugUpload(false) }
 options.isAttachScreenshot = false
 options.isAttachViewHierarchy = false
 options.enableAllAutoBreadcrumbs(false)
 options.isSendDefaultPii = false
 options.isAnrEnabled = false
 options.isEnableNdk = false
 options.isEnableAutoSessionTracking = false
 }""",encoding="utf-8")
  (self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/DiagnosticsActivity.kt").write_text("""BanyaTimer-QA-TRACER-EVENT BanyaTimer-QA-SENTRY-EVENT BanyaTimer-QA-FATAL-HANDLER-CHAIN\nfun confirmSyntheticSubmission() { setPositiveButton("Send synthetic event") }""",encoding="utf-8")
  (self.root/"app/build.gradle.kts").write_text('plugins { id("com.android.application") }',encoding="utf-8")
  (self.root/"app/src/main/AndroidManifest.xml").write_text('<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application android:name=".MainApplication"/></manifest>',encoding="utf-8")
  self.addCleanup(self.temp.cleanup)

 def test_valid_standalone_qa_module_passes(self): self.assertEqual([],verify(self.root))
 def test_rejects_telemetry_secrets_in_pull_request_step(self):
  p=self.root/".github/workflows/android.yml"
  content=p.read_text(encoding="utf-8")
  content=content.replace(
   "        run: gradle --no-daemon :diagnostics:assembleQa",
   "        env:\n          TRACER_APP_TOKEN: ${{ secrets.TRACER_APP_TOKEN }}\n        run: gradle --no-daemon :diagnostics:assembleQa",
   1,
  )
  p.write_text(content,encoding="utf-8")
  self.assertTrue(any("must never receive telemetry secrets" in e for e in verify(self.root)))

 def test_rejects_telemetry_secrets_on_non_main_trusted_events(self):
  p=self.root/".github/workflows/android.yml"
  content=p.read_text(encoding="utf-8").replace(
   "if: github.event_name != 'pull_request' && github.ref == 'refs/heads/main'",
   "if: github.event_name != 'pull_request'",
  )
  p.write_text(content,encoding="utf-8")
  self.assertTrue(any("protected main branch" in e for e in verify(self.root)))
 def test_rejects_public_qa_diagnostics_artifact_upload(self):
  p=self.root/".github/workflows/android.yml"
  p.write_text("name: Android CI\\nname: BanyaTimer-qa-diagnostics\\npath: diagnostics/build/outputs/apk/qa/*.apk",encoding="utf-8")
  self.assertTrue(any("must not upload" in e for e in verify(self.root)))
 def test_rejects_unnecessary_crashfree_or_disk_usage_collection(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text()+'\\ndependencies { add("qaImplementation", "ru.ok.tracer:tracer-disk-usage") }',encoding="utf-8")
  self.assertTrue(any("must not collect automatic crash-free session or disk-usage" in e for e in verify(self.root)))
 def test_rejects_telemetry_configuration_in_default_config(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text().replace('applicationId = "com.banyatimer.diagnostics"', 'applicationId = "com.banyatimer.diagnostics"; buildConfigField("String", "TRACER_SENTRY_DSN", "\\\"$escapedSentryDsn\\\"")'),encoding="utf-8")
  self.assertTrue(any("must not be configured in defaultConfig" in e for e in verify(self.root)))
 def test_rejects_environment_credentials_in_tracer_default_config(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text().replace('create("defaultConfig") { appToken = ""; pluginToken = ""; isDisabled = true;', 'create("defaultConfig") { appToken = tracerAppToken; pluginToken = tracerPluginToken; isDisabled = false;'),encoding="utf-8")
  self.assertTrue(any("environment credentials must never be inherited" in e for e in verify(self.root)))
 def test_rejects_missing_qa_scoped_tracer_credentials(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text().replace('appToken = tracerAppToken; pluginToken = tracerPluginToken; isDisabled = tracerAppToken.isBlank(); ',''),encoding="utf-8")
  self.assertTrue(any("scoped to the qa plugin configuration" in e for e in verify(self.root)))
 def test_rejects_gradle_property_secret_fallback(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text()+'\\nproviders.gradleProperty("sentryDsn")',encoding="utf-8")
  self.assertTrue(any("environment secret" in e for e in verify(self.root)))
 def test_rejects_tracer_debug_uploads(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt"
  p.write_text(p.read_text().replace("setDebugUpload(false)","setDebugUpload(true)"),encoding="utf-8")
  self.assertTrue(any("debug uploads" in e for e in verify(self.root)))
 def test_rejects_runtime_option_in_gradle_dsl(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text()+"\\nsetDebugUpload(false)",encoding="utf-8")
  self.assertTrue(any("belongs in CoreTracerConfiguration" in e for e in verify(self.root)))
 def test_rejects_missing_debug_upload_guard(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt"
  p.write_text(p.read_text().replace("CoreTracerConfiguration.build { setDebugUpload(false) }","CoreTracerConfiguration.build { }"),encoding="utf-8")
  self.assertTrue(any("setDebugUpload(false)" in e for e in verify(self.root)))
 def test_rejects_missing_secret_environment_injection(self):
  p=self.root/"diagnostics/build.gradle.kts"
  p.write_text(p.read_text().replace('providers.environmentVariable("TRACER_APP_TOKEN")','val tracerAppToken = ""'),encoding="utf-8")
  self.assertTrue(any("TRACER_APP_TOKEN" in e for e in verify(self.root)))
 def test_rejects_production_app_dependency(self):
  p=self.root/"diagnostics/build.gradle.kts"; p.write_text(p.read_text()+'\ndependencies { implementation(project(":app")) }',encoding="utf-8")
  self.assertTrue(any("must not depend" in e for e in verify(self.root)))
 def test_rejects_missing_qa_network_permission(self):
  p=self.root/"diagnostics/src/qa/AndroidManifest.xml"; p.write_text(p.read_text().replace('<uses-permission android:name="android.permission.INTERNET"/>',""),encoding="utf-8")
  self.assertTrue(any("INTERNET" in e for e in verify(self.root)))
 def test_rejects_network_permission_in_production_manifest(self):
  p=self.root/"app/src/main/AndroidManifest.xml"; p.write_text('<manifest xmlns:android="http://schemas.android.com/apk/res/android"><uses-permission android:name="android.permission.INTERNET"/><application/></manifest>',encoding="utf-8")
  self.assertTrue(any("Production app manifest" in e for e in verify(self.root)))
 def test_rejects_tracer_sdk_in_production_app_module(self):
  p=self.root/"app/build.gradle.kts"; p.write_text(p.read_text()+'\ndependencies { implementation("ru.ok.tracer:tracer:1.0") }',encoding="utf-8")
  self.assertTrue(any("Production app module" in e for e in verify(self.root)))
 def test_rejects_diagnostic_sdk_outside_qa_configuration(self):
  p=self.root/"diagnostics/build.gradle.kts"; p.write_text(p.read_text().replace('add("qaImplementation", "ru.ok.tracer:', 'add("implementation", "ru.ok.tracer:'),encoding="utf-8")
  self.assertTrue(any("qaImplementation" in e for e in verify(self.root)))
 def test_rejects_sentry_default_pii_enabled(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt"
  p.write_text("""class BanyaTimerTracerApplication {
 options.isAttachScreenshot = false
 options.isAttachViewHierarchy = false
 options.enableAllAutoBreadcrumbs(false)
 options.isSendDefaultPii = true
 options.isAnrEnabled = false
 options.isEnableNdk = false
 options.isEnableAutoSessionTracking = false
 }""",encoding="utf-8")
  self.assertTrue(any("must not enable PII" in e for e in verify(self.root)))
 def test_rejects_enabled_automatic_collection(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/BanyaTimerTracerApplication.kt"
  safe=p.read_text(encoding="utf-8")
  unsafe = (
   ("options.isAttachScreenshot = false","options.isAttachScreenshot = true"),
   ("options.isAttachViewHierarchy = false","options.isAttachViewHierarchy = true"),
   ("options.enableAllAutoBreadcrumbs(false)","options.enableAllAutoBreadcrumbs(true)"),
   ("options.isAnrEnabled = false","options.isAnrEnabled = true"),
   ("options.isEnableNdk = false","options.isEnableNdk = true"),
   ("options.isEnableAutoSessionTracking = false","options.isEnableAutoSessionTracking = true"),
  )
  for disabled, enabled in unsafe:
   with self.subTest(setting=enabled):
    p.write_text(safe.replace(disabled,enabled),encoding="utf-8")
    self.assertTrue(any("must not enable PII" in e for e in verify(self.root)))
  p.write_text(safe,encoding="utf-8")
 def test_rejects_missing_synthetic_marker(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/DiagnosticsActivity.kt"
  p.write_text("BanyaTimer-QA-TRACER-EVENT BanyaTimer-QA-SENTRY-EVENT",encoding="utf-8")
  self.assertTrue(any("FATAL-HANDLER-CHAIN" in e for e in verify(self.root)))
 def test_rejects_user_data_access_in_qa_harness(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/DiagnosticsActivity.kt"
  p.write_text('class DiagnosticsActivity { fun read() = getSharedPreferences("sessions", 0) }',encoding="utf-8")
  self.assertTrue(any("must not access user/device records" in e for e in verify(self.root)))


 def test_rejects_qa_backup_or_cleartext_network_defaults(self):
  p=self.root/"diagnostics/src/qa/AndroidManifest.xml"
  safe=p.read_text(encoding="utf-8")
  for old,new in (
   ('android:allowBackup="false"','android:allowBackup="true"'),
   ('android:fullBackupContent="false"','android:fullBackupContent="true"'),
   ('android:usesCleartextTraffic="false"','android:usesCleartextTraffic="true"'),
  ):
   with self.subTest(attribute=old):
    p.write_text(safe.replace(old,new),encoding="utf-8")
    self.assertTrue(any("Standalone QA application must set" in e for e in verify(self.root)))
  p.write_text(safe,encoding="utf-8")

 def test_rejects_additional_qa_components(self):
  p=self.root/"diagnostics/src/qa/AndroidManifest.xml"
  p.write_text(p.read_text(encoding="utf-8").replace("</application>", '<receiver android:name=".UnexpectedReceiver" android:exported="false"/></application>'),encoding="utf-8")
  self.assertTrue(any("no additional components" in e for e in verify(self.root)))

 def test_rejects_logging_and_device_identifier_collection(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/DiagnosticsActivity.kt"
  safe=p.read_text(encoding="utf-8")
  for marker in ('android.util.Log.d("QA", "marker")', "Settings.Secure.ANDROID_ID", "AdvertisingIdClient"):
   with self.subTest(marker=marker):
    p.write_text(safe+"\\n"+marker,encoding="utf-8")
    self.assertTrue(any("must not access user/device records" in e for e in verify(self.root)))
  p.write_text(safe,encoding="utf-8")

 def test_requires_explicit_confirmation_for_synthetic_network_events(self):
  p=self.root/"diagnostics/src/qa/java/com/banyatimer/diagnostics/DiagnosticsActivity.kt"
  safe=p.read_text(encoding="utf-8")
  self.assertIn("confirmSyntheticSubmission",safe)
  self.assertIn('setPositiveButton("Send synthetic event")',safe)
  self.assertIn("BanyaTimer-QA-TRACER-EVENT",safe)
  self.assertIn("BanyaTimer-QA-SENTRY-EVENT",safe)

if __name__=="__main__": unittest.main()
