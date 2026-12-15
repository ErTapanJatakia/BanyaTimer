# BanyaTimer V1.0.0 — Physical Device Acceptance Plan

This plan is for the owner-led physical acceptance of the signed Android APK. It is not a substitute for CI, and it does not claim that OEM-specific behaviour can be proven by automated builds.

## Candidate identity

- Application ID: `com.banyatimer.app`
- Version name: `1.0.0`
- Version code: `1`
- Licence: All Rights Reserved
- Distribution: private test only; RuStore submission remains deferred
- Install only a signed release artifact whose SHA-256 and signing certificate are recorded by the release workflow.

The signed main-branch artifact from workflow run #49162058368 is an earlier V1.0.0 baseline candidate. It predates the currently open feature branches. For consolidated acceptance, use a fresh signed artifact generated after the selected feature PRs are integrated and the release-verification workflow passes.

## Test sequence

### 1. Installation and identity
- Install the signed APK on a supported Android phone.
- Confirm the installed package is `com.banyatimer.app` and version is 1.0.0 (1).
- Confirm the app launches, survives a normal close/reopen, and does not request unnecessary network access.
- Confirm a debug/QA-suffixed APK is not being used as the production release candidate.

### 2. Core timer lifecycle
- Start, pause, resume, skip a phase, add an extra round and complete a session.
- Confirm heat/rest transitions and countdown accuracy.
- Background the app during both heat and rest; confirm the expected notification/alarm behaviour.
- Reopen after Android has reclaimed the process and confirm recovery from the persisted deadline.
- Reboot the device with an active session and assess recovery.
- Repeat with battery optimisation enabled and record OEM/device behaviour. Android may defer inexact idle alarms.

### 3. Data integrity and recovery
- Complete multiple sessions and confirm no duplicate history entries.
- Review calendar, reports, personal records and session comparisons.
- Add temperature, humidity, notes and venik observations; confirm source labels and timestamps.
- Export CSV/JSON, cancel an export, and restore a valid backup after explicit confirmation.
- Check that malformed restore data is rejected without replacing existing records.
- Review storage accounting and database integrity.

### 4. Language, appearance and accessibility
- Switch English/Russian and restart the app.
- Exercise light, dark and forest themes.
- Check large countdown text and Android font scaling.
- Navigate with TalkBack; verify labels, focus order, announcements and dialog controls.
- Review contrast and clipped content at small and large display sizes.

### 5. Notifications and device behaviour
- Test notification permission allowed and denied.
- Check app notification settings, Android channel overrides, Do Not Disturb and vibration/sound preferences.
- Test screen-awake behaviour while running, paused and backgrounded.
- Record device model, Android version, battery-optimisation state and any delayed/missing alarm.

### 6. Optional integrations
- Test a supported BLE thermometer only with a real compatible accessory.
- Do not infer sensor availability from battery, CPU or GPU sensors.
- Tracer/Sentry telemetry must be tested using the separate QA-suffixed diagnostics APK and QA environment. Never use a production release APK to trigger fatal diagnostics tests.

## Evidence record

For each device, record:
- Device model and Android version
- APK SHA-256 and certificate fingerprint
- Test date and language
- Pass/fail for each section
- Reproduction steps and relevant non-sensitive log/event identifiers for failures

Do not include personal notes, observation contents, secrets, access tokens or private telemetry payloads in evidence shared outside the device owner.

## Release gate

Physical testing can begin with the earlier signed V1.0.0 baseline APK for core lifecycle and UI smoke testing. Final acceptance of the consolidated feature set must use a newly generated signed artifact whose commit, package/version identity, SDK levels, permission posture, certificate fingerprint and APK digest are recorded by CI.

Physical-device acceptance does not itself authorise a version bump or RuStore submission. Keep V1.0.0 / versionCode 1 until the owner confirms both RuStore upload and publication.
