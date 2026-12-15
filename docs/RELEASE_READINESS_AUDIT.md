# BanyaTimer V1.0.0 — Implementation and Release Readiness Audit

**Audit branch:** `docs/reconcile-release-security-audit-dec-15`  
**Audited main commit:** `e0034b50e3bd8095badf7f336a4c6c89a9a6682a`  
**Application package:** `com.banyatimer.app`  
**Version:** `1.0.0` / versionCode `1`  
**Licence:** All Rights Reserved

## Executive result

The 86-item feature register remains at **86/86 implemented (100%)**. This is an implementation measure, not a combined release-readiness score. It does not conflate source implementation with CI, signed-artifact verification, physical-device acceptance, accessibility acceptance, store metadata or RuStore publication.

The previously identified BT-037 fractional-average defect was corrected in the implementation-audit work and is part of the established main baseline. Its source correction uses the locale-aware `SessionStatisticsFormatter.average` implementation rather than integer division.

## Source audit and implementation findings

| Feature | Source-level finding | Outcome / remaining validation |
|---|---|---|
| BT-014 | Manual capture, genuine ambient-temperature sensor detection and standard BLE Environmental Sensing temperature read path exist. BLE payload parsing, permission branching, timeout and callback guards have automated coverage. | Implementation complete. Device interoperability remains hardware-dependent. |
| BT-037 | All-session and per-session reports exist; all-session average completed rounds was corrected to locale-aware fractional formatting. | Source correction is in the main baseline; current main CI is tracked below. |
| BT-039 / BT-040 | Persistent light/dark palettes and contrast-aware filled-control foreground selection exist; palette contrast tests cover all three palettes. | Implementation complete. |
| BT-044 | Label validation includes NFC normalization, formatting-control rejection, control-character checks and a 32-code-point limit while retaining emoji joiner sequences. | Implementation complete; automated validation is part of the main baseline. |
| BT-054 | Storage accounting includes SQLite database/WAL/SHM, preferences, app files and cache; aggregation saturates on overflow. | Implementation complete; pure-policy regression tests exist. |
| BT-059 | Notifications use Android's system notification-routing path. | Implementation complete; actual wearable delivery depends on paired-device/OEM configuration. |
| BT-060 | Android audio attributes allow system-managed Bluetooth routing. | Implementation complete; physical accessory routing remains environment-dependent. |
| BT-064 | Latest-two and explicit selected-session comparison exist, with planned/completed metrics, signed deltas, localized dates and validation. | Implementation complete; formatter coverage exists. |
| BT-066 | AES-GCM encryption, authenticated associated data, ciphertext integrity checks and no replacement-key generation during decryption failure exist. | Implementation complete at source level; Android Keystore invalidation/recovery behaviour remains device-specific. |
| BT-075 | Package, version, SDK, permission posture and release signing certificate are checked by the release verifier. | Engineering guardrails implemented; current post-merge signed APK and owner binary review remain release gates. |
| BT-076 | Local temperature summaries and optional user-defined personal reference-band comparison exist with invalid-input handling and bilingual disclaimers. | Implementation complete; no universal banya safety threshold is inferred. |

## QA diagnostics isolation — merged engineering controls

The optional telemetry validation harness remains a separate QA Android application, not part of the production app.

- PR #118 created the separate `:diagnostics` application module and QA-only source/build configuration; production `:app` remains independent.
- PR #120 hardened Sentry privacy settings and added guards against QA harness access to user/device records.
- PR #121 removed crash-free-session and disk-usage collection while retaining controlled QA crash/ANR/native reporting.
- PR #122 removed public workflow artifact publication of the standalone QA APK.
- PR #123 reduced unnecessary cancellation of main-branch builds.
- PR #124 restricted Sentry DSN and Tracer credentials to QA-specific configuration and trusted main-branch workflow injection.
- PR #125 restricted secret-bearing QA builds to trusted `refs/heads/main` runs.
- PR #126 added per-event explicit confirmation, clarified synthetic-only transmission, and hardened QA manifest boundaries.
- PR #127 added a fail-closed source-tree scanner for every Kotlin source under `diagnostics/src/qa`.
- PR #128 extended that scanner to every Kotlin and Java source file, with regression tests for Java helpers and empty/missing source trees. It was squash-merged as `e0034b50e3bd8095badf7f336a4c6c89a9a6682a`.

These controls do not prove third-party SDK payload minimisation, vendor retention/access settings, live event delivery, credential rotation or fatal-handler coexistence. Those remain explicit QA runtime/privacy gates. The QA APK must not be distributed publicly or submitted to RuStore.

## Automated verification and current release build

- PR #128 validation workflow [#49578505670](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49578505670) completed successfully. Build/tests, QA diagnostics compilation, isolation verifiers, release APK verifier tests, merged manifest checks and advisory Android Lint all passed.
- The immediately preceding main workflow [#49578045772](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49578045772) completed successfully, including signed APK build and release metadata/signature verification. It ran against commit `be8a594a493d6aa1a4117346cc1d015f21204ac0`, before PR #128 was merged; its artifact is therefore not the post-PR-#128 release candidate.
- The post-merge main workflow [#49579385318](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49579385318) was triggered for commit `e0034b50e3bd8095badf7f336a4c6c89a9a6682a`. Its final conclusion and signed release artifact must be recorded after the run completes. Do not treat a queued/in-progress run as a successful release build.
- Android Accessibility Lint remains advisory/non-blocking. No additional CI job was introduced for the QA source-tree policy; its regression tests run in the existing test discovery path.

## Physical-device and accessibility acceptance

The owner has reported physical-device acceptance and accessibility acceptance as passed. This is owner-reported acceptance evidence, not a fresh independent test performed by this source/CI audit.

Source/CI cannot independently reproduce accessory and device-specific checks such as BLE sensor pairing, wearable notification receipt, Bluetooth audio routing, Android Keystore invalidation/recovery, or screen-reader/display behaviour across physical phone/tablet configurations. Retain the owner's acceptance record separately; do not infer new test results from a successful CI build.

## RuStore release readiness

### Verified engineering baseline

- App icon/branding asset: `assets/branding/BanyaTimer_Logo.png`, used by launcher mipmap resources.
- Application package: `com.banyatimer.app`.
- Version guard: `1.0.0`, versionCode `1`.
- Licence: All Rights Reserved.
- Listing copy draft: `docs/RUSTORE_LISTING_DRAFT.md`.
- Production app remains offline-first and must not acquire telemetry SDKs or INTERNET permission through the QA harness work.
- The QA diagnostics APK is not a release artifact and must never be submitted to RuStore.

### Remaining owner/store gates

- Complete and inspect the post-PR-#128 signed release artifact from workflow #49579385318, including exact package/version, manifest permissions, debuggable state, signing certificate and APK signature.
- Record the exact APK SHA-256 and artifact ID only after that workflow succeeds and the artifact is inspected.
- Owner review/retention of the exact final binary.
- Genuine screenshots captured from the final app build/device; do not fabricate screenshots.
- Owner review of listing copy, category and store metadata.
- RuStore upload and publication remain owner-controlled actions and have not been performed.
- Keep versionName `1.0.0` and versionCode `1` unchanged until the owner explicitly confirms both upload and publication.

## Release decision

**Feature implementation:** 86/86 (100%).  
**QA isolation engineering:** PRs #118–#128 merged; PR #128 validation passed.  
**Current signed release candidate:** post-merge workflow #49579385318 pending final result at the time of this audit update.  
**Physical/accessibility acceptance:** owner-reported passed; not independently reproduced by this audit.  
**Store readiness:** final post-merge binary review and store assets/metadata remain owner gates.  
**RuStore publication:** not submitted and not published.

This document intentionally separates implementation, automated verification, physical acceptance and owner-controlled distribution.
