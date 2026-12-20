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
- [ ] RuStore listing assets (icon crop/screenshots) and final metadata reviewed; the launcher logo asset is present and packaged, with final store-crop/visual review still pending.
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


## Release evidence reconciliation — 15 December 2026 (latest)

This update supersedes the earlier dated reconciliation above. Older implementation history is retained for traceability; its run numbers and open/closed PR statements are historical snapshots.

### Current merged engineering baseline
- [x] PR #116 production/QA diagnostics source-set isolation guard is merged.
- [x] PR #117 multiline Gradle dependency-guard coverage is merged.
- [x] PR #118 standalone QA diagnostics application is merged in commit `6d4fcc7822d721f7f1aeff5278a80a5d32ee89b2`.
- [x] Production `:app` remains free of Tracer/Sentry SDK dependencies, the Tracer Gradle plugin, diagnostics initialisation and the INTERNET permission.
- [x] Tracer/Sentry QA dependencies, QA launcher, diagnostics Application and INTERNET permission are confined to the separate `:diagnostics` QA application. The QA package identity is `com.banyatimer.diagnostics.qa`.
- [x] The standalone QA diagnostics APK is a CI test utility only and must never be uploaded to RuStore.
- [x] The superseded production-integrated diagnostics PR #95 was closed without merging; PR #118 is the approved replacement architecture.

### Latest main-branch CI and signed artifact
- [x] Main workflow [#452](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49536183639) passed on commit `6d4fcc7822d721f7f1aeff5278a80a5d32ee89b2`.
- [x] Build and unit tests, standalone QA diagnostics build, QA module verifier, production/QA isolation verifier, release APK verifier tests, merged debug/release manifest checks and advisory Android Lint completed successfully.
- [x] Release keystore decoding, signed release APK build and signed APK metadata verification completed successfully.
- [x] Latest signed artifact: `BanyaTimer-release-signed`, artifact ID `16879100374`, 12,267,347 bytes. GitHub artifact ZIP digest: `sha256:497c18c399d5cebd70bd2545be6325bc22ed849056047416039fe8eaba30cf7a`. This digest identifies the uploaded artifact archive, not the APK file's own SHA-256.
- [x] Artifact was created 15 December 2026 and is scheduled to expire 29 December 2026. Owner should download and retain the signed APK and its generated release manifest before expiry.
- [ ] The APK's internal SHA-256 and certificate/package/version metadata have not been independently re-read from the downloaded artifact in this reconciliation; use the generated release manifest and APK verifier output for that final owner binary review.

### Owner-reported acceptance
- [x] Owner reports physical-device acceptance checks passed.
- [x] Owner reports automated accessibility verification passed.
- [ ] These are owner-reported outcomes; this checklist does not claim they were re-executed by GitHub Actions.

### Diagnostics runtime and privacy gates
- [ ] Validate synthetic Tracer and Sentry event delivery in the isolated QA app and inspect the actual event payloads, attached metadata, retention, access and deletion settings.
- [ ] Confirm fatal-handler coexistence only through the deliberate, isolated QA-app test; never crash the production app for this test.
- [ ] Confirm previously exposed Tracer credentials were rotated. Never place tokens or DSNs in source, chat, logs or committed evidence.
- [ ] Do not enable telemetry in the production app or change its offline permission posture as part of this QA work.

### Remaining release handoff
- [ ] Owner downloads and retains the latest signed V1.0.0 APK and release manifest.
- [ ] Final RuStore listing copy, app icon, screenshots and store metadata are reviewed. Screenshots must be authentic captures from the final app build; do not fabricate them.
- [ ] Owner uploads V1.0.0 to RuStore.
- [ ] Owner confirms RuStore publication.

Application ID remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. No RuStore upload or publication has been performed or authorised by this engineering update.


## Engineering evidence reconciliation — 15 December 2026 (PR #120 and QA minimisation follow-up)

- [x] PR #120 merged in commit `c1c824ec9e5c07dbdae42018e27dca35c2922598`.
- [x] QA diagnostics privacy verifier now rejects enabled Sentry automatic collection settings, including PII, screenshots, view hierarchy, automatic breadcrumbs, ANR, NDK/native reporting and automatic session tracking.
- [x] QA regression tests cover the privacy settings, synthetic markers, user/device data access, QA-only dependencies and production network isolation.
- [x] PR #120 validation workflow #458 passed. It validated build/tests, standalone QA diagnostics build, module isolation, release verifier tests, manifest checks and advisory lint. Signing was not part of this PR validation.
- [ ] Main workflow #459 for merge commit `c1c824ec9e5c07dbdae42018e27dca35c2922598` is queued/pending at this reconciliation.
- [ ] PR #121 follow-up removes automatic crash-free session metrics and disk-usage collection from the QA harness, adds Gradle secret-handling safeguards, and updates the privacy/QA evidence documents. Do not treat it as merged until CI passes.
- [ ] Actual Tracer/Sentry event payloads, attached metadata, vendor retention/access/deletion controls and controlled fatal-handler coexistence remain runtime validation gates.
- [ ] Confirm previously exposed Tracer credentials have been rotated; never request or expose their values in chat or repository evidence.

The production app remains offline, with no INTERNET permission or telemetry SDK. Version remains `1.0.0`, versionCode `1`; package remains `com.banyatimer.app`; licence remains **All Rights Reserved**. No RuStore upload or publication is authorised by this engineering update.



## Engineering evidence reconciliation — 15 December 2026 (PR #121 and PR #122)

- [x] PR #121 QA telemetry minimisation merged; crash-free session metrics and disk-usage collection removed from the standalone QA harness.
- [x] PR #121 validation run #49544857932 passed.
- [x] Main workflow #49545520459 passed on commit `ae94089078308d54dc6ddc122dea54de775d0490`, including Android build/tests, QA diagnostics compile and isolation checks, production manifest checks, advisory lint, release keystore decode, signed APK build and signed metadata verification.
- [x] PR #122 merged in commit `8881d481c51125363609cfdf9f9bd0a461e8eae6`.
- [x] PR #122 removes the standalone QA diagnostics APK artifact upload from the public workflow while retaining QA APK compilation and static validation.
- [x] PR #122 adds a regression guard and test to reject reintroduction of public QA diagnostics APK artifact uploads.
- [x] PR #122 validation passed before merge.
- [ ] Main workflow #49559157923 for merge commit `8881d481c51125363609cfdf9f9bd0a461e8eae6` was superseded/cancelled by a newer main-branch run. The current post-PR-#122 validation is workflow #49559281171 on documentation reconciliation commit `fd286b1df5503b2f4d85d4f7e38efef7590acaa1`; it is running. Do not mark its signed APK as verified until it completes and its outputs are reviewed.
- [ ] Earlier workflow artifacts created before PR #122 may still be publicly accessible until their expiry. This workflow change prevents future uploads; it does not retroactively revoke earlier artifacts.
- [ ] Independently inspect the latest signed APK's internal SHA-256, package/version, signing certificate and manifest after the post-PR-#122 workflow succeeds.
- [ ] Actual Tracer/Sentry event payloads, attached metadata, vendor retention/access/deletion controls and controlled fatal-handler coexistence remain runtime validation gates.
- [ ] Confirm previously exposed Tracer credentials have been rotated; never place tokens or DSNs in source, chat, logs or committed evidence.

Production remains offline with no INTERNET permission or telemetry SDK. Package remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. No RuStore upload or publication is authorised by this engineering update.


## Engineering evidence reconciliation — 15 December 2026 (post-PR #122 production verification)

### Main production workflow #49559281171
- [x] Main workflow completed successfully on commit `fd286b1df5503b2f4d85d4f7e38efef7590acaa1`.
- [x] Android debug build and unit tests passed.
- [x] Standalone QA diagnostics application compiled; QA module isolation and production/QA isolation verifiers passed.
- [x] Release verifier regression tests, merged debug/release manifest security checks and advisory Android Lint completed successfully.
- [x] Release keystore decoded; signed production APK built; signature and release metadata verifier passed.
- [x] Workflow artifact list contains `BanyaTimer-release-signed` (ID `16891171516`), `BanyaTimer-debug` (ID `16891161497`) and advisory lint report (ID `16890476997`). No `BanyaTimer-qa-diagnostics` artifact was uploaded.
- [x] Signed artifact ZIP SHA-256 independently recomputed: `e4b74d2cbc09ee8c483566d80346441056680b2b70f8254e6a07e6786b703775`.
- [x] APK extracted from the exact artifact and independently inspected. APK SHA-256: `f075de8df08f3bcba79d2cd39839f3e595f11fb8d82c773cd1f56714aacfa52e`; size 12,272,339 bytes.
- [x] APK identity: package `com.banyatimer.app`, version `1.0.0`, version code `1`, min SDK 23, target SDK 35, debuggable false.
- [x] Generated manifest and independent inspection agree: prohibited network/diagnostic permissions absent; QA-only DiagnosticsActivity absent from DEX.
- [x] Signing certificate SHA-256 matches the pinned expected fingerprint: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`. APK v1 and v2 signature verification passed.
- [ ] Owner downloads and retains the signed APK and release manifest before artifact expiry on 29 December 2026.

### CI concurrency reliability
- [x] PR #123 preserves main-branch release validation runs across later main pushes while retaining cancellation for superseded pull-request runs.
- [x] PR #123 regression workflow #49561606789 passed on its head commit.
- [x] PR #123 merged by squash as commit `7c76dfa95d71da576259ef3f3539be6e53dc0df2`.
- [ ] Confirm a subsequent main push workflow on the merged commit completes successfully.

### Remaining diagnostics privacy gates
- [ ] Validate synthetic Tracer/Sentry event delivery in the isolated QA app and inspect actual event payloads, attached metadata, retention, access and deletion controls.
- [ ] Validate fatal-handler coexistence only in the isolated QA app; never crash the production app for this test.
- [ ] Confirm previously exposed Tracer credentials have been rotated; never store tokens or DSNs in source, chat, logs or committed evidence.
- [ ] Keep production free of telemetry SDKs, INTERNET permission and diagnostics initialisation.

### Release handoff
- [ ] Owner-reported physical-device and accessibility acceptance remains recorded as owner-reported, not independently reproduced by CI.
- [ ] Final RuStore listing metadata, logo/icon and authentic device screenshots reviewed.
- [ ] Owner downloads and retains V1.0.0 signed APK.
- [ ] Owner uploads V1.0.0 to RuStore and confirms publication.

Package remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. No RuStore upload or publication has been performed or authorised by this engineering update.


## Engineering evidence reconciliation — 15 December 2026 (PR #123 merged)

- [x] PR #123 merged by squash as `7c76dfa95d71da576259ef3f3539be6e53dc0df2`; main-branch CI concurrency now preserves main validation runs across later pushes while still allowing superseded pull-request runs to be cancelled.
- [x] PR #123 validation run #49561606789 passed.
- [x] Main workflow #49562252323 passed on the merged PR #123 commit. Android build/tests, standalone QA diagnostics build, isolation verifiers, release verifier tests, debug/release manifest checks, advisory lint, release signing and signed metadata verification all passed.
- [x] Artifact `BanyaTimer-release-signed` ID `16893085846` created from the merged main commit; archive SHA-256 independently recomputed as `07e1f44888b72ae6a8a74797670fb14511a77c0a9595a74baa634fdd32ddbf2b`. Expires 29 December 2026.
- [x] Extracted APK SHA-256 independently recomputed as `63ef379723c6af30f31564c11d9f96e3132e337f3362ba2f5a74aeb971227ca9`; APK size 12,272,348 bytes.
- [x] APK metadata: package `com.banyatimer.app`, version `1.0.0`, version code `1`, min SDK 23, target SDK 35, debuggable false.
- [x] Generated release manifest confirms prohibited network/diagnostic permissions absent and QA-only DiagnosticsActivity absent from DEX. Certificate fingerprint matches pinned release certificate; v1/v2 signature checks passed in the workflow verifier. Independent keytool inspection confirms the same SHA-256 certificate fingerprint and 4096-bit RSA key.
- [x] Artifact list for main workflow #49562252323 contains signed production APK, debug APK and advisory lint report only; no public QA diagnostics APK artifact.
- [ ] A documentation-only evidence reconciliation commit followed the successful merged-main build. It does not alter app code or build configuration; retain workflow #49562252323 as the independently validated app-code baseline until a later main run is recorded.

### Still open
- [ ] Owner downloads and retains the latest signed APK and release manifest before artifact expiry.
- [ ] Controlled QA runtime test of synthetic Tracer/Sentry event delivery, payload contents, metadata minimisation, vendor retention/access/deletion controls and fatal-handler coexistence.
- [ ] Confirm previously exposed Tracer credentials were rotated; do not put secrets in source, chat, logs or committed evidence.
- [ ] Owner-reported physical-device/accessibility acceptance remains owner-reported, not re-executed by CI.
- [ ] Final RuStore listing, icon and authentic device screenshots review; owner upload and publication confirmation.

Package remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. No RuStore upload or publication has been performed or authorised.


## Engineering evidence reconciliation — 15 December 2026 (PR #124 merged)

- [x] PR #124 merged by squash as `1310e93b558f9352be33f07d6a42ac1316c8136f`.
- [x] PR validation workflow #49567969589 passed on head commit `1f50433e524c45ea37446420580c9ea0d5b7990e`. Android build/unit tests, uncredentialed standalone QA diagnostics build, QA isolation policy verifier, release APK verifier tests, production/QA isolation, debug/release merged-manifest checks and advisory Android Lint all passed.
- [x] Pull-request QA diagnostics build received no Tracer credentials or Sentry DSN; the trusted-event secret-bearing step was skipped as intended.
- [x] PR validation artifact inventory contains no `BanyaTimer-qa-diagnostics` artifact. The existing eight historical QA diagnostics artifacts remain listed with expiry timestamps on 22 December 2026; the current workflow did not create another.
- [ ] Main workflow #49568535010 on merge commit `1310e93b558f9352be33f07d6a42ac1316c8136f` must complete successfully before treating the merged commit as fully validated on main.
- [ ] Confirm previously exposed Tracer credentials have been rotated; this cannot be established from build/test evidence. Never place tokens or DSNs in source, chat, logs or committed evidence.
- [ ] Controlled QA runtime test of synthetic Tracer/Sentry event delivery, payload contents, metadata minimisation, vendor retention/access/deletion controls and fatal-handler coexistence remains pending.

The changes affect only the isolated diagnostics build configuration, GitHub Actions secret handling, verifier tests and QA documentation. Production application code, package, permissions, release signing, version and licence remain unchanged. No RuStore upload or publication has been performed or authorised.


## Current release evidence reconciliation — 20 December 2026 (main commit `80d57506b065403198658b41693a50b84ce8d2c0`)

This section is the current release snapshot and supersedes older run numbers, artifact references and outstanding-work snapshots above. Historical engineering entries remain for traceability.

### Main-branch build and signed production APK
- [x] Main branch contains merged PR #131 (Activity-level edge-to-edge/system-bar inset handling) and PR #132 (launch-dialog safe-area inset handling).
- [x] GitHub Actions Android CI workflow #513 completed successfully on 19 December 2026 at 21:06:49 UTC for commit `80d57506b065403198658b41693a50b84ce8d2c0`.
- [x] Build and unit tests passed; standalone QA diagnostics app compiled; QA module isolation, production/QA isolation, release verifier tests, merged debug/release manifest checks and advisory Android Lint completed successfully.
- [x] Release keystore decoded; signed production APK built; signing certificate fingerprint and release metadata verifier passed.
- [x] Android Lint remains advisory and non-blocking. It is not a WCAG conformance assessment.
- [x] Workflow artifact inventory contains the signed production APK, debug APK and advisory lint report. No standalone QA diagnostics APK was uploaded.
- [x] Signed APK artifact: `BanyaTimer-release-signed`, artifact ID `17330830874`, created 19 December 2026 and expires 2 January 2027. Artifact ZIP SHA-256: `1f6c15961ff199c111300e1c668b2ba6e201e947194757aa622d7daffc37ad45`.
- [x] APK extracted and independently inspected from that artifact. APK SHA-256: `5f6f765d0b29929e52e56c8f3834cd355520189c1b4e6e22e0adaa4ba842ce5e`; size 12,273,957 bytes.
- [x] APK identity: package `com.banyatimer.app`, version `1.0.0`, versionCode `1`, minimum SDK 23, target SDK 35, debuggable false.
- [x] Production manifest/DEX verification: prohibited network/diagnostic permissions absent; QA-only DiagnosticsActivity absent from DEX payloads.
- [x] Signing certificate SHA-256 matches the pinned release certificate: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`. v1 and v2 signature verification passed. The verifier also reported that two Gradle metadata files inside META-INF are not covered by the JAR signature; overall APK signature verification passed.
- [ ] Owner independently downloads and retains the signed APK and release manifest. The CI artifact currently expires on 2 January 2027; retain the APK and manifest outside GitHub Actions before expiry.

### Accessibility and physical acceptance
- [x] BT-071 physical-device acceptance and BT-072 accessibility QA are closed on the basis of the owner's 13 December 2026 confirmation that the tests performed passed.
- [x] `docs/ACCESSIBILITY_AND_DEVICE_QA.md` records the owner-reported test scope and pass outcome.
- [x] The criterion-level WCAG 2.2 A/AA evidence matrix remains the traceability record. A broad owner acceptance confirmation is not, by itself, a claim of independently certified or universally applicable WCAG conformance.
- [ ] Optional evidence enrichment: record device models, Android versions, display scales, language/theme and assistive-technology versions against the applicable criteria.

### Privacy and isolated QA diagnostics
- [x] Production application remains offline-first and does not request INTERNET permission or package telemetry SDKs.
- [x] QA diagnostics remain a separate application and are compiled for CI validation only; the public workflow does not publish the QA APK artifact.
- [ ] Controlled QA runtime verification of synthetic Tracer/Sentry delivery, actual payload fields, attached metadata, vendor retention/access/deletion controls and fatal-handler coexistence.
- [ ] Owner confirmation that previously exposed Tracer credentials have been rotated. Do not request or expose token values. Static CI checks do not establish rotation or vendor-side privacy settings.

### RuStore handoff
- [x] Bilingual listing draft exists; launcher logo asset is present and packaged.
- [ ] Final store icon/crop and metadata review.
- [ ] Capture authentic screenshots from the final app build/device; no screenshots are fabricated or claimed complete.
- [ ] Owner downloads and retains the signed V1.0.0 APK and release manifest.
- [ ] Owner uploads V1.0.0 to RuStore.
- [ ] Owner confirms RuStore publication.

Package remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. This reconciliation does not authorise or perform a RuStore upload or publication. Do not change the version until the owner explicitly confirms both upload and publication.


## Current release evidence reconciliation — 20 December 2026 (main workflow #516)

This section supersedes the 20 December workflow #513 snapshot above. Earlier release history remains for traceability.

### Main-branch build and signed production APK
- [x] Main workflow [#516](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/50540748133) completed successfully on 19 December 2026 at 21:20:24 UTC for commit `f79be12fed2c7510fbb76631d290f5e31028c1dd` (PR #133 documentation reconciliation).
- [x] Android build and unit tests passed; standalone QA diagnostics app compiled; QA module isolation, production/QA isolation, release verifier tests, merged debug/release manifest checks and advisory Android Lint completed successfully.
- [x] Release keystore decoded; signed production APK built; signed APK metadata verification passed.
- [x] Workflow artifact inventory contains `BanyaTimer-release-signed` (artifact ID `17330703055`), `BanyaTimer-debug` (artifact ID `17330932419`) and advisory lint report (artifact ID `17330707322`). No standalone QA diagnostics APK artifact was uploaded.
- [x] Signed artifact ZIP SHA-256: `2615a7345e5bedc59b501d12c7eaebf7899b1ed3713b387c876b500602e4b566`.
- [x] APK extracted from the exact workflow artifact; extracted bytes and owner-review copy were compared and are byte-identical. APK SHA-256: `ffac2b678bfe630dd6f79409c214339e8196855a5992517752ce21ca76c1e78a`; size 12,273,950 bytes.
- [x] APK identity from generated release manifest: package `com.banyatimer.app`, version `1.0.0`, version code `1`, minimum SDK 23, target SDK 35, debuggable false.
- [x] Production manifest/DEX verification: prohibited network/diagnostic permissions absent; QA-only DiagnosticsActivity absent from DEX payloads.
- [x] Signing certificate SHA-256 matches the pinned release certificate: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`. v1 and v2 signature verification passed; one signer reported.
- [x] Signature verifier reported two unsigned META-INF metadata entries: `app-metadata.properties` and `version-control-info.textproto`. Overall APK signature verification passed; the warnings are retained here for transparency.
- [ ] Owner independently retains the APK and release manifest outside GitHub Actions. Artifact expires 2 January 2027.

### Remaining release and assurance gates
- [x] Owner-review APK generated and made available separately; this does not establish that the owner has downloaded or retained it.
- [ ] Optional accessibility evidence enrichment: device models, Android versions, display scales, language/theme and assistive-technology versions against applicable criteria.
- [ ] Controlled QA runtime verification of synthetic Tracer/Sentry delivery, actual payload fields, attached metadata, vendor retention/access/deletion controls and fatal-handler coexistence.
- [ ] Owner confirmation that previously exposed Tracer credentials have been rotated. Do not request or expose token values. Static CI checks do not establish rotation or vendor-side privacy settings.
- [ ] Final RuStore icon/crop and metadata review.
- [ ] Capture authentic screenshots from the final app build/device; no screenshots are fabricated or claimed complete.
- [ ] Owner uploads V1.0.0 to RuStore and confirms publication.

Package remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. This reconciliation does not authorise or perform a RuStore upload or publication. Do not change the version until the owner explicitly confirms both upload and publication.


## Current release evidence reconciliation — 20 December 2026 (main workflow #518)

This section supersedes the previous 20 December workflow #516 snapshot above. Earlier engineering and release history is retained for traceability.

### Main-branch build and signed production APK
- [x] Main workflow [#518](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/50542862491) completed successfully on post-merge commit `5e355e53ed4448e66390d482e6ba0cdbb3fa6b70`.
- [x] Android build and unit tests passed; standalone QA diagnostics app compiled; QA module isolation, production/QA isolation, release verifier tests, merged debug/release manifest checks and advisory Android Lint completed successfully.
- [x] Release keystore decoded; signed production APK built; APK metadata and signature verification passed.
- [x] Signed production artifact: `BanyaTimer-release-signed`, artifact ID `17331359794`.
- [x] APK SHA-256: `cec1f240c33902c4cfbefba3c6d491572835ff1fa128cf176a3293a26985952f`; size 12,273,956 bytes.
- [x] APK identity: package `com.banyatimer.app`, version `1.0.0`, versionCode `1`, minimum SDK 23, target SDK 35, debuggable false.
- [x] Production manifest/DEX verification: prohibited network/diagnostic permissions absent; QA-only DiagnosticsActivity absent from production DEX.
- [x] Signing certificate SHA-256 matches the pinned release certificate: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`. v1 and v2 signature verification passed.
- [x] Signature verifier reported two META-INF metadata entries not protected by the JAR signature: `app-metadata.properties` and `version-control-info.textproto`. Overall APK signature verification passed; these warnings remain disclosed.
- [ ] Owner independently downloads and retains the APK and release manifest outside GitHub Actions. Artifact expires 2 January 2027.

### Owner-reported device acceptance
- [x] Owner reports the Run #518 APK successfully completed all performed phone test areas, including installation, launch, timer/session behaviour, notifications, languages, appearance/text scaling, history, offline operation, recovery and available integrations.
- [ ] This is owner-reported acceptance; it is not represented as independently reproduced by CI or this documentation update.

### Privacy and production/QA separation
- [x] Production app remains offline-first with no INTERNET permission and no telemetry SDKs.
- [x] Production app's local data-handling description is aligned with `docs/PRIVACY.md` and the current RuStore listing draft: app-private preferences and SQLite records; AES-256-GCM protection for selected profile, timer-state and user-entered observation payloads; local export/backup; user-initiated optional Bluetooth thermometer discovery; system Text-to-Speech handoff when enabled.
- [x] Standalone QA diagnostics remains a separate internal application and is not part of the production APK.
- [ ] Before submission, compare the exact APK being uploaded, its merged manifest and packaged dependencies against the current RuStore privacy/data-safety questionnaire. Do not treat this document as a substitute for the store's binary-specific declaration.
- [ ] Controlled QA runtime verification of synthetic Tracer/Sentry delivery, actual payload fields, attached metadata, vendor retention/access/deletion controls and fatal-handler coexistence remains a separate QA assurance task; it is not a production APK release blocker.
- [ ] Owner confirmation that previously exposed Tracer credentials have been rotated remains outstanding for telemetry-enabled QA distribution. Never request or expose token values.

### RuStore handoff
- [x] English and Russian listing drafts exist and have been reconciled with Run #518 evidence.
- [x] Launcher logo asset exists and is packaged.
- [ ] Final store icon/crop and visual review.
- [ ] Owner review of final listing metadata, category, age rating, keywords and developer/contact details against the current RuStore submission interface.
- [ ] Capture authentic screenshots from the tested Run #518 build/device; no screenshots are fabricated or claimed complete.
- [ ] Owner downloads and retains the signed V1.0.0 APK and release manifest outside GitHub Actions.
- [ ] Final submission-package review and explicit upload-readiness sign-off.
- [ ] Owner uploads V1.0.0 to RuStore.
- [ ] Owner confirms RuStore publication.

Package remains `com.banyatimer.app`; version remains `1.0.0`, versionCode `1`; licence remains **All Rights Reserved**. This reconciliation does not authorise or perform a RuStore upload or publication. Do not change the version until the owner explicitly confirms both upload and publication.


## Current release evidence reconciliation — 20 December 2026 (post-PR #147)

This section supersedes earlier CI snapshots above. Historical entries remain for traceability.

### Main-branch build and signed production APK
- [x] PR [#147](https://github.com/ErTapanJatakia/BanyaTimer/pull/147) was squash-merged into `main`; merge commit: `1394fc04ac157d34d2ccd3adc66e84d4bfbb5129`.
- [x] Post-merge Android CI [run 50557872430](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/50557872430) completed successfully for the merge commit. Android build/tests, QA diagnostics compilation and isolation, release verifier tests, production/QA separation, merged debug/release manifest checks, advisory Android Lint, release signing and APK metadata verification all passed.
- [x] Signed production artifact `BanyaTimer-release-signed` uploaded; artifact ID `17337239940`. The artifact contains the signed APK and generated release manifest.
- [x] Release APK verifier reported SHA-256: `4234293d520ebf22e857a2092939aed67f03bdfc98245165909060d0c1ea27eb`.
- [x] Verified release identity: package `com.banyatimer.app`, version `1.0.0`, versionCode `1`, minimum SDK 23, target SDK 35, and debuggable=false.
- [x] APK signing certificate SHA-256 matched the pinned release certificate: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`.
- [x] Gradle dependency submission [run 50557871699](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/50557871699) completed successfully.
- [ ] Owner independently downloads and retains the APK and release manifest outside GitHub Actions. The artifact uses the workflow's 14-day retention setting; retain it before expiry.

### Store preparation and owner-controlled gates
- [x] English and Russian listing drafts and the privacy/data-handling engineering reference are present.
- [x] Proprietary licence remains All Rights Reserved; application version remains 1.0.0 / versionCode 1.
- [x] BanyaTimer logo and WCAG branding assets are present in `assets/branding`; launcher mipmap resources are present in the Android app.
- [ ] Confirm the listing icon is a 512 × 512 px PNG/JPG, no larger than 3 MB, with a fully filled background and composition matching the installed app icon.
- [ ] Capture at least three genuine phone screenshots from the final tested app build. Each must be PNG/JPG, no larger than 3 MB, within 2160 × 3840 px maximum resolution; do not fabricate or simulate app screens. Tablet screenshots are optional, but if supplied, provide at least three.
- [ ] Finalise app name (maximum 30 characters), category, age rating, up to five optional search tags, short description (maximum 80 characters), full description (maximum 4,000 characters), and at least one developer contact field in the RuStore Console.
- [ ] Review the Russian privacy notice and complete RuStore's data-safety/permission questionnaire against the exact APK, merged manifest and packaged dependencies being uploaded.
- [ ] Owner downloads and retains the signed V1.0.0 APK and release manifest outside GitHub Actions.
- [ ] Owner completes final submission-package review and explicitly authorises upload.
- [ ] Owner uploads V1.0.0 to RuStore and separately confirms publication.

RuStore upload and publication have not occurred. This checklist does not authorise either action. Do not change versionName or versionCode until the owner explicitly confirms both upload and publication.


### Asset and privacy preflight findings — 20 December 2026
- [ ] The committed logo `assets/branding/BanyaTimer_Logo.png` is a 1254 × 1254 PNG (2,363,605 bytes). It is below RuStore's 3 MB file-size ceiling, but it does not meet the exact 512 × 512 px listing-icon dimensions. Prepare a 512 × 512 px store icon derived from the same visual identity and verify it matches the installed launcher icon before upload.
- [ ] `docs/PRIVACY.md` is currently English-only. Prepare and review a Russian-language privacy notice and ensure the required notice is accessible from the RuStore app card and within the product if applicable to the app's personal-data handling. RuStore's moderation guidance requires a Russian privacy policy when an app collects personal data.
