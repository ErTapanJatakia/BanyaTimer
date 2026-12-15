# BanyaTimer V1.0.0 — Security Engineering Review

**Review date:** 12 December 2026  
**Repository baseline:** `b6353624953fd00caad7af098f6a9810c7567ce9` (PR #58 merge)  
**Scope:** BT-066 Secure Local Storage and BT-075 RuStore release-readiness  
**Review type:** Source/configuration review; not an independent penetration test or device assessment.

## Executive result

The current app has meaningful local-data protections: Android Keystore-backed AES-256-GCM encryption is used for active timer state, saved profiles, custom multi-phase sequences and user-entered observation values. The manifest disables Android app backup, and the app has no declared Internet permission or remote account dependency.

BT-066 is improved but not considered fully closed. The PR branch adds versioned AES-GCM AAD for new ciphertext, preserves legacy v1 decryption, prevents replacement-key generation during decryption, and adds JVM regression coverage for envelope framing, authentication, tampering, payload handling and key-availability policy. The SQLite database is not encrypted as a whole, observation AAD is not yet bound to individual row identity, and Android Keystore runtime behaviour still needs device/instrumentation validation. These are documented limitations, not evidence of an exploitable compromise.

## Verified controls

| Area | Verified implementation | Assessment |
|---|---|---|
| Cryptography | `SecureLocalStorage` uses `AES/GCM/NoPadding`, a 256-bit AES key generated in Android Keystore, randomized encryption and a 128-bit GCM authentication tag. | Positive baseline |
| Key custody | Key material is generated/stored by Android Keystore; app code does not persist raw key bytes. | Positive baseline |
| Encrypted data classes | Timer state, saved session profiles, custom phase sequences and user-entered observation values are encrypted. | Partial coverage |
| Legacy migration | Timer/profile and observation migration paths preserve legacy data until encrypted writes succeed; observation migration is transactional. | Positive baseline; exercise on device |
| Backup posture | Android manifest sets `allowBackup=false`. | Positive baseline; review device-transfer behaviour |
| Network posture | No `INTERNET` permission appears in the app manifest; README/privacy notice describe offline operation. | Positive baseline |
| Notification permission | Android 13+ notification permission and app-level notification state are checked before posting. | Positive baseline; physical QA pending |
| Release identity | Application ID `com.banyatimer.app`, versionName `1.0.0`, versionCode `1`; release signing is wired to repository secrets and a CI fingerprint check. | Guardrails present |

## Findings and follow-up controls

### SEC-01 — Cryptographic context binding is implemented with a remaining granularity limitation
**Priority:** Medium  
The current PR branch implements a versioned `enc:v2:` encrypted-value format. AES-GCM additional authenticated data (AAD) is derived from a domain separator, the Android Keystore alias and the supplied storage context. Preference values use key-specific contexts (for example, `preferences:<key>`). The v1 read path remains available for compatibility and does not claim AAD protection; new writes use v2. Observation values currently share the observation store's default context rather than binding AAD to each SQLite row ID, observation kind and field identity. Thus v2 prevents cross-alias and cross-context substitution, but does not yet provide per-observation row binding.

**Remaining hardening:** A future per-record context migration would need a stable row identity before encryption, transactional updates for existing rows, and an explicit legacy-read/rollback strategy. Do not introduce that migration casually or discard ciphertext that fails authentication. Current v2 context binding is a meaningful improvement; the remaining row-level granularity is documented rather than represented as complete.

### SEC-02 — Cryptographic framing and policy regression coverage expanded
**Priority:** High  
The PR branch now includes JVM tests for envelope framing, nonce/tag length validation, truncated input, non-empty alias/context enforcement, alias/context separation, AES-GCM AAD authentication, wrong-context rejection, ciphertext/tag tampering, empty and Unicode payloads, and the non-destructive missing-Keystore-key policy. These pure-JVM tests exercise cryptographic framing and policy but do not emulate Android Keystore itself or constitute an end-to-end `SecureLocalStorage` instrumentation test.

**Remaining validation:** Add Android instrumentation/device coverage for Keystore key generation, encrypt/decrypt round-trip, key invalidation and reinstall/restore behaviour where supported. Keep runtime failures non-destructive and preserve ciphertext for recovery.

### SEC-03 — Key invalidation and ciphertext recovery need explicit handling
**Priority:** Medium  
The current decrypt path surfaces authentication/decryption failures as an exception and preserves the stored value. This is safer than silently overwriting data, but the app-level recovery and user messaging for Keystore key invalidation, OS restore/device transfer or corrupted ciphertext must be validated.

**Recommended remediation:** Define a non-destructive recovery state that explains that protected data cannot currently be decrypted, preserves the original ciphertext, and offers only safe options (for example, restore a user-held export or clear affected data after explicit confirmation). Never auto-regenerate a missing key and overwrite encrypted user data.

### SEC-04 — Database and metadata are not encrypted as a whole
**Priority:** Medium / accepted V1 limitation pending owner decision  
The SQLite database, session metadata, round events, observation timestamps/type/source metadata and general preferences remain in Android app-private storage rather than being encrypted with an app-managed database key. Android sandboxing and device-level encryption provide a baseline, but this is not equivalent to full-database encryption.

**Recommended remediation:** Keep the current limitation accurately disclosed in `docs/PRIVACY.md`. Assess a vetted encrypted-database strategy only if it can be delivered without paid dependencies, cloud services, destructive schema migration or destabilising V1. Do not claim whole-database encryption.

### SEC-05 — Explicit export is outside the app's encrypted-at-rest boundary
**Priority:** Medium / user-controlled behaviour  
CSV/JSON exports and user-created backup files contain readable data so they can be used by the user and compatible tools. Once written to a user-selected document provider or shared, these files are outside the app's private-storage protection.

**Recommended remediation:** Keep export opt-in, explain that exports may contain readable personal notes and observations, and preserve the current formula-neutralisation/escaping safeguards. Do not imply exported files remain encrypted.

## BT-075 — RuStore release-readiness controls

- [x] Proprietary licence and All Rights Reserved ownership notice.
- [x] Application ID fixed to `com.banyatimer.app`.
- [x] V1.0.0 / versionCode 1 guardrail documented.
- [x] CI release workflow configured for secret-backed signing and certificate fingerprint verification.
- [x] A signed release APK was generated and signature-verified in the previously confirmed main CI run #174.
- [x] Bilingual listing draft and privacy/data-handling notice exist.
- [ ] Reconfirm the signed APK from the latest post-PR-#58 main-branch CI run before release handoff.
- [ ] Owner download/retention and final binary identity check.
- [ ] Final icon/listing asset review and screenshots, if required by RuStore.
- [ ] RuStore owner submission and moderation.
- [ ] Owner confirms publication; do not change versionName/versionCode before both upload and publication are confirmed.

## Non-goals and constraints

- No paid API, paid infrastructure, cloud/server dependency or billing.
- No new network permission or telemetry.
- No package ID, signing identity, licence or version change.
- BT-076 remains unapproved and is not implemented by this review.
- This review does not certify legal compliance, cryptographic certification, RuStore acceptance or physical-device reliability.

## Release decision

**Engineering status: conditional / not yet release-cleared.** The reminder batch is merged and CI validation for that PR passed. The latest main-branch CI run after the merge must complete successfully before its build can be treated as the current release candidate. BT-066 remains partially complete until the high-priority cryptographic regression coverage and agreed hardening are addressed. Physical phone/tablet and OEM notification validation remain tracked separately under BT-071/BT-072 and the relevant feature rows.


## Security review addendum — 15 December 2026

This addendum records changes merged after the original review baseline. It does not silently reclassify the earlier findings or claim a penetration test.

### Merged production controls
- PR #107 (`8d75ea0fa8e511cc1983f2c196d30a13a154c068`) hardened the Android manifest: widget action receiver is private; widget provider exposure is limited to the platform update action; alarm receiver is private; boot receiver is guarded by `RECEIVE_BOOT_COMPLETED`; Quick Settings service is guarded by `BIND_QUICK_SETTINGS_TILE`; cleartext traffic is disabled; app backup is disabled; launcher activity is the only exported activity; and automated manifest-invariant tests cover these boundaries.
- PR #108 (`6c6f1042ddd3ccc5f22dffb885168c9c29c750b9`) adds a release-artifact guard that rejects APKs carrying the `application-debuggable` marker, records `Debuggable: false` in the release manifest, and tests rejection before artifact acceptance.
- The current production manifest continues to omit `android.permission.INTERNET`; the current production Gradle file does not add Tracer or Sentry dependencies.

### Diagnostics integration remains gated
PR #95 is an open, unmerged proposal based on an older main commit. Its proposed changes add the INTERNET permission, Tracer/Sentry SDK dependencies and an Application initialiser. It must not be merged as-is into the hardened production baseline.

Before reconsidering diagnostics integration:
1. Rebase/reconcile the proposal against current main and separate QA-only diagnostic capabilities from the production source set and release manifest.
2. Prove the production APK remains free of diagnostic network permission/dependencies unless a separately approved product/privacy decision changes that baseline.
3. Review Tracer/Sentry collection settings, event payloads, retention, access, IP handling and data minimisation.
4. Verify QA-only synthetic event delivery and fatal-handler coexistence using the documented controlled runtime harness.
5. Confirm previously exposed Tracer credentials have been rotated; never place secret values in source, logs, comments or artifacts.
6. Disable heap dumps and profiling in production unless there is a specific, reviewed need and explicit approval.
7. Update bilingual privacy disclosures before any diagnostics-enabled build is considered for distribution.

Build success or masked secret injection alone does not prove event delivery, credential rotation or privacy configuration. BT-087 remains incomplete and excluded from the production release.

### Current verification boundary
The post-PR-#108 main workflow #421 is in progress as of this addendum. The previously inspected signed APK belongs to pre-PR-#108 commit `8d75ea0fa8e511cc1983f2c196d30a13a154c068`; it must not be represented as the artifact produced from the new main commit. Reconfirm package identity, version, certificate fingerprint, APK signature, INTERNET permission absence and debuggable status on the new artifact after CI succeeds.

The owner has reported physical acceptance and automated accessibility checks as passed. This is owner-reported evidence, not independent security validation. No RuStore submission or publication is implied.


## Manifest regression coverage expansion — 15 December 2026

A follow-up test-only hardening batch adds regression checks to `tests/test_manifest_security.py` for:
- Explicit `android:exported` declarations on every declared Android component.
- An exact allowlist of exported platform entry points and their required system permissions.
- Absence of common network/diagnostic permissions, including INTERNET, network-state, Wi-Fi-state and nearby-Wi-Fi permissions.
- Uniqueness of component class names.

These checks are intended to prevent accidental exposure or a future diagnostics integration from silently expanding the production permission surface. They do not replace APK-level verification, runtime security testing or a review of merged manifests from product flavours. This batch does not add permissions, network access, SDKs or runtime collection.


## Security review addendum — 15 December 2026 (QA isolation reconciliation)

This addendum supersedes the older diagnostics-integration status above where it describes PR #95 as an open proposal or diagnostics as a production integration. The current implementation is a separate QA-only Android application module; the production `:app` remains isolated.

### Merged QA-only controls

- **PR #118:** Created the standalone `:diagnostics` application module, separate QA application ID/data namespace, QA-only dependencies/initializer/launcher and QA-only INTERNET permission. The production app does not depend on the diagnostics module.
- **PR #120:** Disabled Sentry default PII, screenshots, view hierarchy, automatic breadcrumbs, ANR, NDK/native reporting and automatic session tracking; added source guards against access to app/device records.
- **PR #121:** Removed crash-free-session metrics and disk-usage collection; retained only controlled QA crash/ANR/native reporting.
- **PR #122:** Prohibited public workflow artifact publication of the QA diagnostics APK.
- **PR #123:** Changed workflow cancellation policy to avoid cancelling main-branch builds merely because a later commit arrives.
- **PR #124–#125:** Scoped Sentry DSN and Tracer credentials to QA configuration and trusted main-branch builds; PR builds compile without secrets.
- **PR #126:** Requires explicit per-event confirmation before sending synthetic non-fatal markers; cancel sends nothing. QA manifest backup and cleartext protections are enforced.
- **PR #127–#128:** Added a fail-closed static source-tree scanner covering every Kotlin and Java file under `diagnostics/src/qa`, with regression tests for prohibited APIs, helper files and missing/empty source sets.

PR #128 was squash-merged to main as `e0034b50e3bd8095badf7f336a4c6c89a9a6682a`. Its PR validation workflow #49578505670 passed. The post-merge main workflow #49579385318 was queued/in progress when this addendum was prepared; do not call its release build successful until the workflow reports success.

### Production boundary

The QA harness is not linked as a project dependency of production `:app`. Its INTERNET permission, telemetry SDKs, launcher and diagnostics initialization remain isolated in the separate QA application. Production must retain the offline/no-INTERNET/no-telemetry baseline, package `com.banyatimer.app`, version `1.0.0` / code `1`, release signing identity and All Rights Reserved licence. The QA APK is not published as a workflow artifact and must not be submitted to RuStore.

### Remaining security validation — still open

1. Inspect actual Tracer/Sentry payloads and vendor-side metadata, IP handling, retention, deletion and access controls.
2. Verify synthetic QA event delivery and fatal-handler coexistence in a controlled, owner-controlled runtime test.
3. Confirm that previously exposed Tracer credentials have been rotated; never share token values in chat, source, logs or artifacts.
4. Verify no credentials or generated telemetry configuration leak into logs or artifacts.
5. Update bilingual privacy disclosure before any diagnostics-enabled distribution decision.

Static source scanning and successful compilation are defence-in-depth controls, not complete taint analysis and not proof of SDK payload privacy. Do not claim runtime delivery, payload minimisation, vendor retention review or credential rotation as complete without evidence.

### Release build evidence boundary

Main workflow #49578045772 succeeded and generated signed artifacts for pre-PR-#128 commit `be8a594a493d6aa1a4117346cc1d015f21204ac0`. The post-PR-#128 main workflow is #49579385318 for commit `e0034b50e3bd8095badf7f336a4c6c89a9a6682a`; its final signed artifact must be inspected before it is named as the current release candidate.

The owner has reported physical-device and accessibility acceptance as passed. This review records that as owner-reported evidence, not as an independent penetration test or fresh device assessment. No RuStore submission or publication is implied.


## Post-PR-#128 main release verification — 15 December 2026

The previous QA-isolation addendum's statement that main workflow #49579385318 was pending is superseded. Workflow [#49579385318](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/49579385318) completed successfully for commit `e0034b50e3bd8095badf7f336a4c6c89a9a6682a`. Build/tests, standalone QA diagnostics compilation, QA isolation verification, release APK verifier tests, merged debug/release manifest security checks, advisory Android Lint, signed APK build and release-manifest/signature verification all passed.

The signed artifact is `BanyaTimer-release-signed`, ID `16897499633`, expires 29 December 2026. Artifact ZIP SHA-256: `b3f9eba59a10be2cc446a9fc0449a09656b386266acb39103e168490639a7246`. APK SHA-256: `8d9c132e38fff24cbc2c5c60c90042fa3142cb680718fc685abf8bc784359503`.

The workflow manifest confirms package `com.banyatimer.app`, version `1.0.0` / code `1`, min SDK 23 / target SDK 35, `Debuggable: false`, absence of prohibited network/diagnostic permissions, absence of QA-only DiagnosticsActivity from DEX, and signing certificate SHA-256 `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`. The workflow verifier reported APK signature verification passed, including v1 and v2 schemes.

The artifact ZIP was downloaded and inspected; it contains the signed APK and release manifest. The workflow artifact inventory contains the release APK, debug APK and Android Lint report; no standalone QA diagnostics APK artifact was published.

This verification does not close the separate telemetry runtime/privacy gates listed above and does not represent RuStore submission or publication. The owner has reported physical-device and accessibility acceptance as passed; this review continues to record that as owner-reported evidence.
