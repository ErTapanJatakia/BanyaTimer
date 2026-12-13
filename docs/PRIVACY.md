# BanyaTimer Privacy & Local Data Notice

**App:** BanyaTimer for Android  
**Version:** V1.0.0 (version code 1)  
**Owner:** Er. Tapan Jatakia  
**Licence:** All Rights Reserved  
**Last reviewed:** 14 December 2026

## 1. Privacy approach

BanyaTimer is designed to work offline without an account. The app does not require registration and does not include advertising, behavioural tracking, or product/marketing analytics. RuStore Tracer is used solely for technical reliability diagnostics. Core timer operation and session history remain on the device.

The app includes the RuStore Tracer Android SDK and Sentry Android SDK for technical reliability diagnostics. When network connectivity is available, Tracer may transmit crash and ANR reports, crash-free metrics, native-crash diagnostics, OOM heap-dump diagnostics, disk-usage diagnostics (configured at a 1-in-100 daily sampling probability), sampled profiler data and technical app/device metadata to the Tracer service. Vendor documentation lists fields such as event time, device board/brand/device/display/manufacturer/model, supported CPU ABI, Android API/release, CPU count and operator name where available. Tracer may attach recent diagnostic log-buffer content (documented as a circular 64 KB buffer) to crash/non-fatal events; the app must not log user-authored notes or observation values. Disk-usage checks use a configured 1-in-100 daily sampling probability (`setProbability(100)`). Sentry is configured as a complementary JVM-fatal-crash reporting destination; it does not collect ANRs, native crashes, automatic session metrics, screenshots, view hierarchies, session replay or automatic breadcrumbs in this app configuration. The reviewed app source does not set a performance-tracing sample rate; verify effective project/SDK settings before asserting that all tracing is disabled. Sentry may receive JVM exception details, stack traces and technical app/device context. The app does not intentionally transmit session history, journal entries, temperature/humidity observations, saved profiles or user-authored notes as application business records; exception messages and stack traces can still contain technical values surfaced by application code. OOM heap dumps may contain data that was resident in app memory. The actual report and any SDK sanitisation/rebuild behaviour have not yet been independently verified; do not assume user-entered values are guaranteed to be removed. Tracer documents 90-day retention for crash events; Sentry retention is governed by the configured Sentry project and service plan. Diagnostic vendors may process network connection metadata such as source IP addresses; verify project-level IP scrubbing, access permissions and retention settings before release. Core timer, session history and data-management functions remain local and usable offline; diagnostic upload requires network access.

## 2. Data stored on the device

Depending on the features used, BanyaTimer may store:

- Timer preferences, heat/rest durations, round count, language, appearance, display and alert preferences.
- Saved reusable session profiles.
- Completed session timestamps and configured/completed round counts.
- User-entered session notes, venik activity, temperature and humidity observations.
- Round/phase completion and skip events.
- App state needed to restore an active countdown after process termination or device reboot.

Session history and observations are stored in the app's private SQLite database. General preferences are stored in Android app-private preferences. Saved reusable session profiles, custom multi-phase session sequences, the durable active-timer state, and the user-entered value payloads for session observations (including notes, temperature, humidity and venik entries) are encrypted with AES-256-GCM; their encryption keys are generated and held by Android Keystore. Existing profile and timer state are migrated from their previous app-private preferences once, with legacy plaintext values removed only after the encrypted write succeeds. Existing plaintext observation values are migrated transactionally when the session store opens; observation timestamps, type/source metadata, completed-session records, round events and general app preferences remain in Android private application storage and are not separately encrypted by an app-managed key. The app does not request access to contacts, photos, microphone, camera, precise location, or call logs.

## 3. Permissions and device capabilities

The Android manifest and runtime flows use these capabilities:

- **Receive boot completed:** re-arms the local timer alarm after device restart so an active countdown can be reconciled.
- **Post notifications:** optional on Android 13 and newer; used for timer and reminder notifications. Users can deny or disable notifications in Android settings. Timer timing remains local.
- **Vibrate:** used for configured alert vibration and optional tactile control feedback.
- **Built-in ambient-temperature sensor:** queried only when Android reports a genuine ambient-temperature sensor. No permission is requested for this sensor path. Manual temperature entry remains available when the sensor is absent.
- **Optional Bluetooth thermometer discovery:** when the user explicitly starts a scan, Android 12+ requests Bluetooth Scan and Connect permissions; Android 6–11 uses the platform-required nearby-device scan permission (Fine Location) only for that scan flow. The app does not request location for the built-in sensor or manual entry, does not derive location, and does not transmit scan results. BLE support reads only the Bluetooth SIG Environmental Sensing Service (0x181A) Temperature characteristic (0x2A6E); proprietary thermometer protocols may not be supported. Scanning and GATT connections stop when the app leaves the foreground.
- **Battery optimisation and alarm capability checks:** read-only diagnostics used to explain possible background-delivery limitations; they do not change system settings or request exemption automatically. The optional local compatibility report also snapshots app version, display dimensions/density, notification-channel availability/blocking, battery-saver and current Doze state. The report is displayed on-device and is not transmitted.

BanyaTimer does not treat battery, CPU, GPU, charging, or other internal device thermal readings as room temperature. Do not leave a phone or tablet inside a hot steam room to obtain readings; use a purpose-built thermometer for sustained monitoring.

## 4. Backup, export, restore and deletion

Users can explicitly export session history, observations and round/phase events as CSV or JSON, create a versioned local JSON backup, and restore a compatible backup through Android's document picker. The selected destination and any subsequent sharing are controlled by the user and Android's document provider.

CSV exports quote user-controlled fields and prefix spreadsheet formula-like values so opening a session export in common spreadsheet software does not directly evaluate notes or other text as formulas. JSON exports escape quotation marks, backslashes and control characters before writing user-entered values. Both formats include the round/phase event journal; observation values are decrypted only for the explicit export operation.

Restore replaces current session records, observations, and round events after an explicit confirmation. Before the database transaction begins, the app validates the supported schema and V1 app-version metadata, positive and unique session identities, completion and phase-event identities, observation timestamps, record-count limits, and bounded text-field lengths. All records are parsed and observation values are encrypted before existing rows are deleted; a rejected or malformed backup therefore leaves the current database unchanged. Users should export a backup first if they need to retain existing data. Restore remains limited to the supported V1 backup schema and V1 app major version.

The in-app clear-history action deletes session records, observations, and round events from the local database after confirmation. Users can also select an individual completed session for deletion; its matching session row, associated journal entries, and phase events are removed together in one SQLite transaction after a separate confirmation. These controls do not delete active timer state or exported files that the user previously saved or shared. Android's app-info screen can be used to clear all app data or uninstall the app.

## 5. Storage protection and retention

Data is held within Android's private application storage and is not intentionally shared with other apps by BanyaTimer. The SQLite session database and general preferences remain in Android private application storage and are not encrypted as a whole. User-entered observation values, saved reusable session profiles, custom multi-phase session sequences and the durable active-timer state are encrypted with AES-256-GCM using keys held by Android Keystore. Observation timestamps and classification/source metadata, completed-session records, round events and other general preferences remain unencrypted within the app-private sandbox. This is not end-to-end encryption and does not protect data after a user exports or shares it. Users should protect device access with Android's screen-lock and device-security controls.

Session records remain until the user clears them, clears app data, or uninstalls the app. Exported files remain wherever the user chose to save or share them and are outside the app's deletion control.

## 6. Network and third parties

The app does not require internet access for its core features and does not include a remote account, cloud database, ad network or behavioural/product analytics. RuStore Tracer and Sentry are used only for technical reliability diagnostics and require network access to upload diagnostic events. Tracer handles ANR/native-crash/heap-dump/profiling diagnostics; Sentry is limited to JVM fatal-crash reports. The Sentry DSN is supplied through the CI environment and is not committed to the repository. Optional voice announcements are handed to the Android system Text-to-Speech engine selected on the device. BanyaTimer sends only the short phase/round announcement text to that system engine; the selected engine may have its own offline, network and privacy behaviour. Voice announcements are off by default and can be disabled in BanyaTimer. Android system components and the document provider selected by the user may operate under their own platform or provider privacy terms when the user invokes those functions.

## 7. Changes and contact

This notice may be updated when app functionality, permissions, or data handling changes. For privacy questions about BanyaTimer, contact the app owner through the contact channel published with the official app listing.

---

This document describes the current V1 implementation. It is not a claim that the app has completed independent privacy, legal, or store-review certification.
