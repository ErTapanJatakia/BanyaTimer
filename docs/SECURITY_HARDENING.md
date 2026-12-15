# BanyaTimer V1.0.0 — Security Hardening Follow-up

**Assessment date:** 15 December 2026  
**Baseline scanned APK SHA-256:** `e136f44be56e9e44703af659f5de2999785fecddcbe75109f3b2310022f45e4f`  
**Application ID:** `com.banyatimer.app`  
**Version guard:** `1.0.0` / versionCode `1`  
**Licence:** All Rights Reserved

## Executive summary

The Zenbox Android report classified the supplied APK as **Non Malicious (3/100)**. Its behavioural flags were compared with the source and documented application features. The scan does not establish malware. This follow-up implements defence-in-depth improvements where the source exposed an avoidable attack surface; it does not remove legitimate capabilities merely to reduce heuristic scores.

The changes in this document are being prepared after the scanned APK was generated. They do **not** retroactively alter the binary identified by the SHA-256 above. A new APK must be built and verified from the merged commit before it replaces that binary for any future scan or distribution.

## Implemented in this engineering change

### 1. Widget action receiver isolation

**Finding:** The app-widget provider was exported for Android's widget update broadcasts and also declared the custom `com.banyatimer.app.WIDGET_TOGGLE` action in its intent filter. Although the widget itself creates an explicit immutable PendingIntent, declaring the custom action on an exported receiver made the action unnecessarily discoverable and widened the broadcast surface.

**Change:**
- The exported `BanyaTimerWidgetProvider` now accepts only the platform `APPWIDGET_UPDATE` action.
- The widget's explicit toggle PendingIntent now targets a dedicated `BanyaTimerWidgetActionReceiver`.
- The new action receiver is declared `android:exported="false"`, so other applications cannot address it as a public component.
- The timer start/pause/reconcile and widget-refresh behaviour is retained.

### 2. Cleartext network traffic disabled

The application manifest now explicitly sets `android:usesCleartextTraffic="false"`. This is defence in depth. The app still has no `INTERNET` permission, and this change does not add a network client or remote dependency.

### 3. Security regression tests

A lightweight Python unittest suite parses the Android manifest and checks nine security invariants:
- Cleartext traffic remains disabled and the application does not request `INTERNET`.
- The widget action receiver remains non-exported and the exported widget provider exposes only the Android platform update action.
- The boot receiver remains protected by `RECEIVE_BOOT_COMPLETED`.
- The alarm receiver remains private.
- The Quick Settings service remains guarded by Android's `BIND_QUICK_SETTINGS_TILE` permission.
- Android app-data backup remains disabled.
- The only exported activity remains the launcher entry point with the expected MAIN/LAUNCHER intent filter.

These checks run inside the existing CI test command and do not add a new CI job or gate unrelated workflows.

## Indicators intentionally retained

| Scanner indicator | Engineering disposition |
|---|---|
| Boot receiver / boot survival | Retained. It accepts only Android's boot-completed action and restores an active local countdown. Removing it would regress timer recovery. It remains permission-protected. |
| Bluetooth permissions | Retained for optional user-initiated BLE thermometer discovery and connection. |
| Legacy Fine Location permission | Retained only through API 30 for Android 6–11 BLE scan compatibility; it is not a background-location feature. |
| Notifications and vibration | Retained for timer alerts and user-configured feedback. |
| Sensor listener | Retained only for a genuine ambient-temperature sensor when available. |
| Shared preferences / SQLite | Retained for local settings, timer recovery, session history and reports. |
| Reflection / method-name obfuscation | No blanket obfuscation or anti-analysis code added. The release build has minification disabled; the scanner's heuristic alone does not identify a malicious reflective call path. |
| High entropy | Treated as informational for a compiled APK containing compressed resources and encrypted user data. |
| Build-field reads | Retained for local device compatibility diagnostics; the report stays on-device. |
| Static URLs and IP observations | No network connection is inferred from embedded strings or sandbox resolver observations. The app manifest does not grant Internet access. |

## Validation and release handling

- Run the existing Android build, JVM unit tests and Python verifier suite on the pull request.
- Confirm the new manifest regression tests pass.
- Review the resulting PR diff and CI workflow before merge.
- After merge, build a fresh signed release APK and record its SHA-256, package, version, signing certificate and signature-verification result.
- Re-run the external scan against that exact new binary if a comparison is desired.

## Explicit non-goals

- Do not remove boot recovery, BLE thermometer support, notifications, vibration, local persistence or genuine sensor support to chase a lower heuristic score.
- Do not add fake traffic, anti-analysis tricks or arbitrary obfuscation.
- Do not add `INTERNET`, analytics, telemetry, cloud services or paid dependencies.
- Do not change package ID, signing identity, licence, versionName or versionCode.
- Do not claim that a static manifest test is a substitute for dynamic analysis or an independent penetration test.

## Current release posture

The owner has reported that accessibility tests and physical device acceptance tests passed for the supplied candidate. The owner confirmation is recorded in `docs/PHYSICAL_DEVICE_ACCEPTANCE_PLAN.md`. This engineering hardening change requires its own CI result and a new signed APK before it can be treated as part of the tested release candidate. RuStore upload and publication remain owner-controlled and have not been performed.
