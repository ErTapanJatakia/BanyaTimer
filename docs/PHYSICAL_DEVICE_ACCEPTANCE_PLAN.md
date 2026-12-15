# BanyaTimer V1.0.0 — Physical Device Acceptance Plan

This plan records owner-led physical acceptance of the signed Android APK. CI validates compilation, automated tests and signing; it cannot prove OEM-specific alarm scheduling, Bluetooth accessory behaviour or assistive-technology usability.

## Candidate identity

- Application ID: `com.banyatimer.app`
- Version name: `1.0.0`
- Version code: `1`
- Licence: All Rights Reserved
- Distribution: private physical test only; RuStore submission remains deferred.
- Current signed candidate: GitHub Actions workflow [#49512257632](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49512257632), application-code commit `0781ff6e5062f5fb79687ef7688df87ef2baaa85`.
- Artifact: `BanyaTimer-release-signed`, artifact ID `16864554477`.
- APK SHA-256: `e136f44be56e9e44703af659f5de2999785fecddcbe75109f3b2310022f45e4f`.

Install only the signed release APK, not the debug APK or any QA-suffixed diagnostics build. Keep the artifact's commit, signing certificate and SHA-256 evidence with the test record.

## Owner acceptance result

**Owner-reported result: PASS.** The owner has confirmed that all accessibility tests and physical device acceptance tests passed for the tested BanyaTimer build. This plan records the owner confirmation; individual device models, Android versions, accessory models and per-test evidence were not supplied in this update and are therefore not inferred here.

## Test sequence

### 1. Installation and identity
- Install the signed APK on a supported Android phone.
- Confirm package `com.banyatimer.app` and version `1.0.0 (1)`.
- Confirm launch, normal close/reopen and app update/install behaviour.
- Confirm no unexpected permission prompts.

### 2. Core timer lifecycle
- Start, pause, resume, skip a phase, add an extra round and complete a session.
- Confirm heat/rest transitions, countdown accuracy and final completion.
- Background the app during heat and rest; verify expected notification/alarm behaviour.
- Reopen after Android has reclaimed the process and confirm deadline-based recovery.
- Reboot with an active session and assess recovery.
- Repeat with battery optimisation enabled and record OEM/device behaviour. Android may defer inexact idle alarms.

### 3. Data integrity and recovery
- Complete multiple sessions and confirm no duplicate history entries.
- Review calendar, reports, personal records and session comparisons.
- Add temperature, humidity, notes and venik observations; confirm source labels and timestamps.
- Export CSV/JSON, cancel an export, and restore a valid backup after explicit confirmation.
- Confirm malformed restore data is rejected without replacing existing records.
- Review storage accounting and database integrity.

### 4. Language, appearance and accessibility
- Switch English/Russian and restart the app.
- Exercise light, dark and forest themes.
- Check large countdown text and Android font scaling.
- Navigate with TalkBack; verify labels, focus order, announcements and dialog controls.
- Review contrast and clipped content at small and large display sizes.

### 5. Notifications and device behaviour
- Test notification permission allowed and denied.
- Check notification settings, Android channel overrides, Do Not Disturb and vibration/sound preferences.
- Test screen-awake behaviour while running, paused and backgrounded.
- Record device model, Android version, battery-optimisation state and any delayed/missing alarm.

### 6. Optional integrations
- Test a supported BLE thermometer only with a real compatible accessory.
- Do not infer temperature-sensor availability from battery, CPU or GPU readings.
- Tracer/Sentry runtime tests, if separately enabled in a future candidate, must use the isolated QA APK and QA environment. Never deliberately crash a production build.

## Evidence record

For each device, record:
- Device model and Android version
- APK SHA-256 and certificate fingerprint
- Test date and language
- Pass/fail for each section
- Reproduction steps and relevant non-sensitive log identifiers for failures

Do not include personal notes, observation contents, secrets, access tokens or private telemetry payloads in evidence shared outside the device owner.

## Release gate

Accessibility and physical device acceptance are recorded as owner-reported PASS for the tested candidate. A successful physical test does not itself authorise a version bump or RuStore submission. Keep V1.0.0 / versionCode 1 until the owner confirms both RuStore upload and publication.
