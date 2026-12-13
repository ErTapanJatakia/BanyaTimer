# BanyaTimer V1.0.0 — Security Engineering Review

**Review date:** 12 December 2026  
**Repository baseline:** `b6353624953fd00caad7af098f6a9810c7567ce9` (PR #58 merge)  
**Scope:** BT-066 Secure Local Storage, BT-075 RuStore release-readiness and RuStore Tracer diagnostics integration  
**Review type:** Source/configuration review; not an independent penetration test or device assessment.

## Executive result

The current app has meaningful local-data protections: Android Keystore-backed AES-256-GCM encryption is used for active timer state, saved profiles, custom multi-phase sequences and user-entered observation values. The manifest disables Android app backup. Internet permission is present solely for opt-in technical diagnostic uploads to RuStore Tracer and Sentry; there is no remote account or BanyaTimer-owned backend dependency.

BT-066 is not considered fully closed. The current source review identified hardening and validation work below. In particular, the SQLite database is not encrypted as a whole, several metadata classes remain unencrypted in app-private storage, and the cryptographic storage wrapper has no dedicated automated test suite in the current JVM test tree. These are documented limitations, not evidence of an exploitable compromise.

## Verified controls

| Area | Verified implementation | Assessment |
|---|---|---|
| Cryptography | `SecureLocalStorage` uses `AES/GCM/NoPadding`, a 256-bit AES key generated in Android Keystore, randomized encryption and a 128-bit GCM authentication tag. | Positive baseline |
| Key custody | Key material is generated/stored by Android Keystore; app code does not persist raw key bytes. | Positive baseline |
| Encrypted data classes | Timer state, saved session profiles, custom phase sequences and user-entered observation values are encrypted. | Partial coverage |
| Legacy migration | Timer/profile and observation migration paths preserve legacy data until encrypted writes succeed; observation migration is transactional. | Positive baseline; exercise on device |
| Backup posture | Android manifest sets `allowBackup=false`. | Positive baseline; review device-transfer behaviour |
| Network posture | `INTERNET` permission is limited to technical diagnostic uploads through Tracer and Sentry; core timer/history remains local and offline-first. | Disclosed external data flow |
| Notification permission | Android 13+ notification permission and app-level notification state are checked before posting. | Positive baseline; physical QA pending |
| Release identity | Application ID `com.banyatimer.app`, versionName `1.0.0`, versionCode `1`; release signing is wired to repository secrets and a CI fingerprint check. | Guardrails present |

## Findings and follow-up controls

### SEC-01 — Cryptographic context binding is absent
**Priority:** Medium  
The encrypted-value format stores a random GCM IV followed by ciphertext/tag and a version prefix. The current encryption calls do not provide GCM additional authenticated data (AAD). As a result, ciphertext authenticity is checked, but the ciphertext is not cryptographically bound to a particular logical preference key, database row, observation type or record identity. This is not a demonstrated exploit, but context binding would reduce the risk of valid encrypted values being copied between logical fields that share the same key alias.

**Recommended remediation:** Introduce a versioned v2 envelope that authenticates a stable context string (for example, namespace + record identity + field purpose) as AAD. Keep v1 decryption for migration, write v2 only after successful encryption, and retain transactional migration/rollback guarantees. Do not silently discard records that fail authentication.

### SEC-02 — Secure storage wrapper lacks dedicated regression tests
**Priority:** High  
The current JVM test tree contains no dedicated `SecureLocalStorage` test. JVM unit tests cannot fully exercise Android Keystore behaviour, but pure envelope parsing/format validation and Android instrumentation tests can cover distinct layers.

**Recommended remediation:** Add tests for version/prefix rejection, malformed Base64, truncated IV/tag, ciphertext tampering, wrong context (after SEC-01), empty and Unicode payloads, and migration preservation. Add device/instrumentation coverage for key generation, encrypt/decrypt round-trip, key invalidation and reinstall/restore behaviour where supported.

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
- No cloud/server dependency or paid infrastructure. Technical diagnostics through Tracer and Sentry are explicitly authorised and disclosed.
- No package ID, signing identity, licence or version change.
- BT-076 remains unapproved and is not implemented by this review.
- This review does not certify legal compliance, cryptographic certification, RuStore acceptance or physical-device reliability.

## Release decision

**Engineering status: conditional / not yet release-cleared.** The reminder batch is merged and CI validation for that PR passed. The latest main-branch CI run after the merge must complete successfully before its build can be treated as the current release candidate. BT-066 remains partially complete until the high-priority cryptographic regression coverage and agreed hardening are addressed. Physical phone/tablet and OEM notification validation remain tracked separately under BT-071/BT-072 and the relevant feature rows.


## SEC-06 — RuStore Tracer diagnostic data and credential handling
**Priority:** Medium  
RuStore Tracer is integrated for technical crash/ANR reporting, crash-free metrics, native crash diagnostics, OOM heap dumps, disk-usage analysis and production profiling. The integration adds Android INTERNET permission. Core timer and user-history features remain local/offline; Tracer is not used for advertising or behavioural analytics.

- Tracer `appToken` and `pluginToken` are supplied only through GitHub Actions secrets / local Gradle environment properties. They must never be committed to the repository, printed in CI logs, or embedded in source.
- The app token is necessarily embedded by the Tracer Gradle plugin as SDK configuration in the built application; treat it as a client identifier rather than a server-side secret.
- The plugin token is used by the build plugin for mapping/native-symbol uploads and must remain CI-only.
- Debug uploads are disabled. Release mapping and native-symbol upload is enabled only when both owner-managed secrets are configured. Upload failure is configured as non-fatal so Tracer availability cannot block the Android build.
- OOM heap dumps use Tracer's documented sanitisation/rebuild process before upload. They remain diagnostic data and are disclosed in the privacy notice.
- Tracer documents 90-day retention for crash events. Verify current vendor terms and project settings before public release.
- Sentry Android SDK 8.59.0 is integrated as a separate, complementary JVM-fatal-crash destination. It is initialised manually from the same Application class only when `TRACER_SENTRY_DSN` is present; the DSN is supplied through GitHub Actions and is not committed.
- Sentry ANR detection, NDK/native reporting, automatic sessions, performance tracing, screenshots, view hierarchies and automatic breadcrumbs are disabled to avoid duplicating Tracer's diagnostics and reduce data collection.
- JVM fatal crashes are intentionally reported to both Tracer and Sentry. Verify uncaught-exception-handler chaining and controlled event delivery in CI/device validation before release.
- Sentry's DSN is a client-side project identifier, not an authentication secret; repository secret storage is used to keep configuration out of source control. Sentry's project retention and access controls must be reviewed separately.

**Owner action before CI activation:** rotate the app and plugin tokens that were pasted into the conversation, then add the replacement values as repository Actions secrets named `TRACER_APP_TOKEN` and `TRACER_PLUGIN_TOKEN`. Never put the replacement values in a GitHub file or issue.
