# BanyaTimer V1.0.0 — External APK Scan Triage

**Assessment date:** 2026-12-15  
**APK:** `BanyaTimer-1.0.0-release.apk`  
**Application ID:** `com.banyatimer.app`  
**Version:** `1.0.0` / versionCode `1`  
**SHA-256:** `e136f44be56e9e44703af659f5de2999785fecddcbe75109f3b2310022f45e4f`  
**Application source revision recorded in APK:** `0781ff6e5062f5fb79687ef7688df87ef2baaa85`

## Executive assessment

The supplied Zenbox report classifies the APK as **Non Malicious** with a score of 3/100. The separately supplied Hybrid Analysis overview classifies it as **Suspicious** with a score of 35/100, while reporting 0/24 antivirus engines flagging the file. These are different vendor scoring systems and should not be treated as equivalent verdicts.

The reported indicators reviewed against the application source are explainable by documented BanyaTimer features. The indicators do not, on their own, establish malicious behaviour. No production code change is recommended solely to reduce heuristic scores.

## Indicator disposition

| Indicator | Source-level explanation | Disposition |
|---|---|---|
| `RECEIVE_BOOT_COMPLETED` / boot persistence | `TimerBootReceiver` reloads the persisted timer state after Android boot and re-arms the alarm only when a session is still running. | Retain; required for active-session recovery. |
| `BLUETOOTH` / `BLUETOOTH_ADMIN` | Legacy Bluetooth permissions are capped at API 30. | Retain for legacy Android compatibility. |
| `ACCESS_FINE_LOCATION` | Declared with `maxSdkVersion=30`, supporting BLE scanning permission requirements on Android 6–11. | Retain for legacy BLE scanning; not a background-location permission. |
| `BLUETOOTH_SCAN` | Used for optional BLE thermometer discovery and marked `neverForLocation`. | Retain; scan is for the standard Environmental Sensing Service. |
| `BLUETOOTH_CONNECT` | Used to connect to a selected compatible BLE thermometer and read its temperature characteristic. | Retain. |
| Sensor listener | Device diagnostics checks for a genuine ambient-temperature sensor; the app registers a listener only when that sensor exists and the relevant feature path is used. | Retain; no unrelated sensor collection identified in reviewed source. |
| Shared preferences | Local timer/session persistence and reboot recovery state. | Expected local storage. |
| SQLite queries | Session history, observations, statistics, reports and integrity checks. | Expected local database operations. |
| Reflection / method-name obfuscation | Scanner heuristic without a demonstrated malicious call path in the reviewed source. Release build has minification disabled. | No code change justified by this indicator alone; retain for deeper vendor-detail review if it persists. |
| High entropy | APK resources and compiled/compressed content can naturally have high entropy. | Informational; not proof of encryption used to conceal malware. |
| Android build-field access | Local device diagnostics reports manufacturer/model and Android/API version for compatibility context. | Expected diagnostic behaviour. |
| Static URLs | Strings include public documentation/schema and profile links. Static strings do not prove that the app connects to those destinations. | Informational; no outbound endpoint is established by the supplied report. |

## Permission and network review

The current source manifest declares:
- `RECEIVE_BOOT_COMPLETED`
- `POST_NOTIFICATIONS`
- `VIBRATE`
- legacy `BLUETOOTH`, `BLUETOOTH_ADMIN`, and `ACCESS_FINE_LOCATION`, each capped at API 30
- `BLUETOOTH_SCAN` with `usesPermissionFlags="neverForLocation"`
- `BLUETOOTH_CONNECT`

The reviewed source manifest does **not** declare `android.permission.INTERNET`. Consequently, ordinary application network access is not granted through that permission. Static URL strings and IPs shown by a sandbox must not be described as confirmed application network traffic without supporting runtime evidence.

The boot receiver is non-exported? No: it is declared exported to receive the system boot broadcast, and protected with `android.permission.RECEIVE_BOOT_COMPLETED`. Its implementation accepts only `ACTION_BOOT_COMPLETED`, loads local timer state, and re-arms an alarm only for an active session.

## Recommended handling

1. Keep the functional boot and Bluetooth permissions; removing them would break documented timer-recovery or optional BLE thermometer functionality.
2. Do not remove legacy location permission while supporting BLE scanning on Android 6–11.
3. Do not add anti-analysis tricks, fake network traffic, or arbitrary code transformations to manipulate scanner scores.
4. Retain the scan reports and this source-level rationale in the release evidence package.
5. If a future scanner identifies a concrete endpoint, suspicious API call, unexpected exported component, or sensitive data flow, investigate that specific evidence before changing code.

## Scope and limitations

This is a source-to-indicator triage based on the supplied first-layer reports and the source revision recorded in the APK. The supplied Hybrid Analysis export explicitly says it is not exhaustive and does not include full process events or all expanded indicator details. It also reports that it could not instrument or execute the APK. Therefore this document is not a claim of exhaustive dynamic malware analysis or a third-party security certification.

## Release posture

- Accessibility acceptance: owner-reported passed.
- Physical device acceptance: owner-reported passed.
- Zenbox verdict: Non Malicious, 3/100.
- Hybrid Analysis overview: Suspicious, 35/100; 0/24 antivirus engines flagged the sample.
- No code-level malware indicator has been established from the supplied evidence.
- Version remains 1.0.0 / versionCode 1; licence remains All Rights Reserved.
- RuStore submission/publication remains a separate owner-controlled decision.
