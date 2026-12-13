# BanyaTimer V1.0.0 release-readiness checklist

## Engineering and build
- [x] Application ID fixed: `com.banyatimer.app`.
- [x] Version fixed: `1.0.0`, version code `1`.
- [x] Offline-first core scope; RuStore Tracer technical diagnostics use Android INTERNET permission and the Tracer service.
- [x] Release signing workflow checks the expected certificate fingerprint.
- [x] Latest recorded main-branch GitHub Actions build and unit-test job passed (Run #11).
- [x] Signed APK artifact generated, signature verified and uploaded as a CI artifact (Run #11).
- [x] Timer state and absolute phase deadline persisted independently of Activity lifetime.
- [x] Recovery logic catches up through elapsed heat/rest phases after process recreation.
- [x] Best-effort Doze-compatible phase alarm re-arms from persisted deadlines.
- [x] Active phase alarm is restored after Android boot.
- [x] SQLite schema version 4 uses additive, transaction-backed migrations; downgrade and unknown future schema versions are rejected.
- [x] Completed-session history writes use a persisted completion key and unique SQLite index, so process death/retry cannot create duplicate history rows or lose a pending completion before the database commit.
- [ ] Validate alarm delivery and reboot recovery across physical OEM devices; `setAndAllowWhileIdle` is intentionally inexact and may be deferred by Android.
- [x] Unit tests cover start/pause, phase transitions, multi-phase catch-up, completion, resume, malformed persisted deadlines and invalid timer configuration.
- [x] Migration tests cover v1→v4 additive migration order, v2→v3 completion-key migration and v3→v4 observation-journal migration, current-version no-op, downgrade rejection and unknown future-version rejection.
- [x] Fresh CI build and timer unit tests pass on the merged timer-recovery change (PR #3 / Run #13).
- [ ] Physical-device process-death and background recovery test on a phone.
- [ ] Physical-device process-death and background recovery test on a tablet.
- [ ] Device reboot / manual clock-change behaviour assessed.
- [ ] English and Russian UI review on physical devices.
- [ ] Accessibility and layout review on phone and tablet.

## P0 engineering closure\n- [x] BT-067 database migration safety implementation complete.\n- [x] BT-068 crash-recovery and idempotent session-history finalisation implementation complete.\n- [x] BT-069 best-effort Doze alarm and reboot re-arming implementation complete.\n- [x] BT-070 automated timer/configuration/migration regression coverage implemented.\n- [ ] BT-071 physical phone/tablet acceptance remains owner-device validation.\n- [ ] BT-075 final RuStore binary/assets/listing and owner submission actions remain separate release acceptance.\n\n## Known engineering limitations
- [ ] Evaluate wall-clock changes. Timer recovery persists an epoch deadline; manual clock changes can affect reconstructed remaining time.
- [ ] Verify Doze alarm delivery and battery-restriction behaviour on supported physical OEM devices; CI cannot prove OEM scheduling policy.
- [ ] Validate process-death recovery on physical phone and tablet hardware; CI cannot establish Android OEM background behaviour.

## Store and ownership
- [x] Proprietary ownership notice added: All Rights Reserved.
- [x] Bilingual RuStore listing text and preliminary privacy/data-handling draft prepared in `docs/RUSTORE_LISTING_DRAFT.md`.
- [ ] RuStore listing assets (icon/screenshots) and final metadata reviewed; logo work remains deferred per owner instruction.
- [ ] Final signed APK downloaded and retained by owner.
- [ ] Owner uploads V1.0.0 to RuStore.
- [ ] Owner confirms RuStore publication.

Do not change `versionName = "1.0.0"` or `versionCode = 1` until the owner explicitly confirms that the app has been uploaded to RuStore and published. This checklist does not authorise a version change.


## Session controls and preset implementation (PR #7)
- [x] Add a skip-current-phase action with safe heat→rest, rest→next-round and final-phase completion transitions.
- [x] Add an extra-round action with the existing 12-round upper bound.
- [x] Add one device-local custom preset with explicit save/load feedback.
- [x] Add one-tap quick start and Traditional, Gentle and Extended preset configurations.
- [x] Add automated tests for running/paused phase skipping, final-phase completion and extra-round boundaries.
- [ ] Verify UI interaction, accessibility, and phone/tablet layout on physical devices under BT-071.


## Session environment and journal batch (PR #8)
- [x] Add additive SQLite schema v4 for timestamped session observations without rewriting existing session rows.
- [x] Add manual temperature entry with numeric validation and Celsius source labelling.
- [x] Offer built-in temperature capture only when Android reports a genuine ambient-temperature sensor; no battery/CPU/GPU proxy readings.
- [x] Keep manual temperature entry available when no ambient sensor exists; no sensor permission required.
- [x] Add manual humidity entry with 0–100% validation.
- [x] Add session notes with bounded text length and local persistence.
- [x] Add venik-use event tracking.
- [x] Show recent observations with timestamp, type, value and source.
- [x] Add concise completion recap with configured rounds and elapsed minutes.
- [x] Unregister ambient sensor listener when the app is backgrounded.
- [x] Validate migration and new journal workflows through CI (PR #8 / Run #28).
- [ ] Perform physical phone/tablet UI and sensor availability checks under BT-071.
- [ ] External Bluetooth thermometer support remains a future BT-014 extension.


## Alerts, reminders and background notifications batch (PR #9)
- [x] Add opt-out controls for background notifications, cooling/hydration prompts, sound and vibration.
- [x] Add Android 13+ notification runtime-permission request flow.
- [x] Deliver phase-transition and completion notifications from the timer alarm receiver when the app is backgrounded.
- [x] Deliver corresponding alerts while the app is foregrounded.
- [x] Use distinct Android notification channels for sound/vibration preferences; Android channel settings remain authoritative.
- [ ] Verify permission denial, Do Not Disturb, channel overrides, background delivery and OEM battery restrictions on physical devices.
- [ ] Verify alert audibility/vibration and cooling/hydration prompt timing on phone and tablet.


## History, analytics and display-control batch (PR #10)
- [x] Add opt-in keep-screen-awake behaviour only while a session is running; clear the flag when paused, completed or backgrounded.
- [x] Provide a shortcut to Android sound settings; do not modify global device volume automatically.
- [x] Add local total-session, completed-round and planned-duration statistics.
- [x] Add seven-day and thirty-day session-count summaries.
- [x] Add chronological date grouping for a lightweight session-calendar view.
- [x] Add local search by timestamp fragment and round count.
- [x] Add CSV and JSON export of sessions and observations through Android's document picker.
- [ ] Validate keep-awake behaviour, exports, search and statistics on physical phone/tablet devices.
- [ ] Implement round-by-round event history (BT-033) and a full month-grid calendar (BT-034 follow-up).
- [ ] Validate export cancellation, storage-provider failures and large-history performance.


## Round history, reporting and local data management batch (PR #11)
- [x] Add additive SQLite schema v5 for individual heat/rest phase events with unique event keys.
- [x] Record completed phase events and explicitly skipped phase events without duplicate inserts.
- [x] Add a local round-by-round history view.
- [x] Add session reports and automatically calculated personal-record summaries.
- [x] Add SQLite integrity and unmatched round-event checks.
- [x] Add local SQLite storage-size estimate.
- [x] Add a confirmation-protected clear-history action that removes sessions, observations and round events transactionally.
- [ ] CI validation and physical-device interaction QA.
- [ ] Local backup/restore remains a separate follow-up batch; CSV/JSON export remains available.

- [x] Add local JSON backup for sessions, observations and round events.
- [x] Add validated JSON restore with schema version, record-count and field-range checks.
- [x] Replace local records transactionally only after explicit confirmation.
- [ ] Validate backup/restore on physical phone/tablet, including malformed files, cancellation and large histories.

## Appearance, calendar and accessibility implementation batch
- [x] Persist explicit English/Russian language selection locally.
- [x] Add persistent light, dark and forest colour palettes.
- [x] Add optional user-defined heat/rest phase labels.
- [x] Add optional large countdown typography.
- [x] Add optional control haptics using Android view feedback (no extra permission).
- [x] Add countdown accessibility description/live-region metadata and control descriptions.
- [x] Add interactive calendar date selection with daily session lookup.
- [x] Add a simple comparison of the two latest completed sessions.
- [ ] Complete TalkBack, contrast, font scaling, phone/tablet and physical-device QA.


## RuStore Tracer and Sentry diagnostics integration
- [x] Add the official Tracer Maven repository and SDK Gradle plugin (1.6.0).
- [x] Add the stable Sentry Android SDK (8.59.0) without a second Gradle plugin; keep DSN out of source control.
- [x] Initialise Sentry from the existing Application class only when the CI-injected `TRACER_SENTRY_DSN` is present.
- [x] Disable Sentry ANR, NDK/native, auto-session, screenshot, view-hierarchy and automatic-breadcrumb collection; no performance-tracing sample rate is configured in the reviewed app source, with effective SDK/project settings still requiring verification.
- [x] Integrate crash/ANR, crash-free, native-crash, OOM heap-dump, disk-usage, sampling-profiler and Systrace modules.
- [x] Register the BanyaTimer Application class and enable Tracer configuration.
- [x] Keep debug uploads disabled; release mapping/native-symbol uploads require CI secrets.
- [x] Make Tracer upload failures non-blocking for build/release workflows.
- [x] Update the in-app bilingual privacy notice and repository privacy policy to disclose diagnostic collection and retention.
- [ ] Owner rotates exposed Tracer app/plugin tokens and stores replacements in GitHub Actions secrets `TRACER_APP_TOKEN` and `TRACER_PLUGIN_TOKEN`.
- [x] `TRACER_SENTRY_DSN` was present as a masked GitHub Actions environment value in workflow #307; this confirms configuration availability, not credential rotation or event delivery.
- [x] Earlier integration-head build, unit tests, advisory lint and signed release packaging passed in workflow #307, commit `6927024ba1ffdce396cd107b2cd8db3b03f668c6`; this predates the isolated QA harness.
- [x] Android Lint advisory job passed in workflow #307; it remains non-blocking.
- [x] Signed release APK built in workflow #307; `apksigner` verified APK Signature Schemes v1 and v2, and the workflow's expected signing-certificate SHA-256 fingerprint check passed.
- [x] Earlier integration-head signed release artifact uploaded as `BanyaTimer-release-signed` (artifact ID `16694691290`; expires 27 December 2026). This artifact predates subsequent in-app privacy-copy and source-comment refinements; it is not the final current-head binary.
- [x] CI builds and uploads the isolated QA artifact `BanyaTimer-qa-diagnostics` (workflow #326, PR head `e6ecd7111541836cd2526bc989f3386cffbc8552`). Runtime installation and vendor event verification remain pending.
- [ ] Confirm one isolated QA uncaught JVM exception appears in both vendor dashboards; record event identifiers and inspect payloads. The harness is present in the QA APK; CI does not execute this runtime test.
- [ ] Verify a controlled JVM fatal-crash event arrives in Sentry and confirm that ANR/native/performance/replay features remain disabled there.
- [ ] Review both vendors' event payloads, access controls, IP handling and retention settings before RuStore release.
- [ ] Complete the controlled runtime tests in [TRACER_SENTRY_RUNTIME_VALIDATION.md](TRACER_SENTRY_RUNTIME_VALIDATION.md); no deliberate crash may be triggered in a production build.


### Integration-branch release evidence — workflow #307

- Workflow: https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49157694904
- Branch/commit: `feat/bt-tracer-integration` / `6927024ba1ffdce396cd107b2cd8db3b03f668c6`.
- Build and unit tests: passed; Android Lint advisory job: passed.
- Secret injection: `TRACER_APP_TOKEN`, `TRACER_PLUGIN_TOKEN` and `TRACER_SENTRY_DSN` were present as masked environment values. This confirms configuration availability, not credential rotation or vendor-side event delivery.
- Release signing: APK v1 and v2 verification passed; workflow expected signing-certificate fingerprint comparison passed.
- Artifact: `BanyaTimer-release-signed`, ID `16694691290`. The artifact is temporary and expires 27 December 2026; download and retain it if required.
- This is integration-branch evidence, not a merge or RuStore release approval. PR #95 remains open pending runtime, handler-chain and privacy/vendor validation.


- [ ] Generate a new signed release artifact from the final PR #95 head after the latest PR CI passes; workflow #307's artifact is not current-head evidence.
- [ ] Confirm the release workflow's DEX scan reports that QA-only `DiagnosticsActivity` is absent from the production APK.
