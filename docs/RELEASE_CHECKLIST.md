# BanyaTimer V1.0.0 release-readiness checklist

## Engineering and build
- [x] Application ID fixed: `com.banyatimer.app`.
- [x] Version fixed: `1.0.0`, version code `1`.
- [x] Offline-first scope; no network permission or runtime service dependencies.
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


## Release evidence reconciliation — 15 December 2026

This dated section supersedes older checklist snapshots where their CI run numbers or owner-device status differ from the current project record. Historical entries above are retained for traceability.

### Current engineering baseline
- [x] Main contains PR #107 Android component/network hardening (commit `8d75ea0fa8e511cc1983f2c196d30a13a154c068`).
- [x] Main contains PR #108 release APK debuggable-artifact rejection (commit `6c6f1042ddd3ccc5f22dffb885168c9c29c750b9`).
- [x] Release verifier rejects the `application-debuggable` marker and records `Debuggable: false` in the artifact manifest.
- [ ] Post-PR-#108 main CI run #421 is the current validation gate; do not treat its APK as verified until the workflow succeeds and the resulting artifact is independently inspected.
- [x] The previous signed APK from commit `8d75ea0fa8e511cc1983f2c196d30a13a154c068` was verified: package `com.banyatimer.app`, version `1.0.0` / code `1`, min SDK 23, target SDK 35, no INTERNET permission, v1/v2 signature verification passed, and the expected release certificate fingerprint matched. This is the pre-PR-#108 artifact, not the current post-guard build.
- [x] Production manifest remains offline-first and does not request `android.permission.INTERNET`.
- [x] Production manifest hardening includes private widget/alarm components, constrained exported components, cleartext traffic disabled, and backup disabled.
- [x] The diagnostics proposal PR #95 remains unmerged and is not part of the production release baseline.

### Owner-reported acceptance
- [x] Owner reports physical-device acceptance checks passed.
- [x] Owner reports automated accessibility verification passed.
- [ ] These owner-reported results are not represented as independently re-executed by CI or by this document update.

### Remaining release handoff
- [ ] Complete and inspect the post-PR-#108 main CI run and signed artifact, including checksum, package/version, certificate and debuggable status.
- [ ] Final RuStore listing/icon/screenshots and store metadata review.
- [ ] Owner downloads and retains the final signed APK.
- [ ] Owner submits V1.0.0 to RuStore and confirms publication.

Version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. No store submission is authorised by this checklist update.
