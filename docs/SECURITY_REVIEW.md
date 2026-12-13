# BanyaTimer V1.0.0 — Security Engineering Review

**Review date:** 14 December 2026  
**Repository baseline:** PR #95 integration branch, head `6927024ba1ffdce396cd107b2cd8db3b03f668c6` (open; not merged)  
**Scope:** BT-066 Secure Local Storage, BT-075 RuStore release-readiness and RuStore Tracer diagnostics integration  
**Review type:** Source/configuration review and GitHub Actions evidence review; not an independent penetration test, live telemetry validation or device assessment.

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
- [x] Integration-branch workflow #307 built a signed release APK; `apksigner` verified v1 and v2 signatures, and the workflow's expected certificate fingerprint comparison passed.
- [x] Bilingual listing draft and privacy/data-handling notice exist.
- [x] Integration-branch signed release artifact and signing evidence confirmed in workflow #307; this does not make the unmerged PR a production release.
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
- OOM heap dumps may contain data resident in app memory. The actual report and any SDK sanitisation/rebuild behaviour have not yet been independently verified; do not assume user-entered values are guaranteed to be removed.
- Tracer documents 90-day retention for crash events. Its documentation also describes standard device/OS fields and a circular 64 KB diagnostic log buffer attached to crash/non-fatal events. The configured disk-usage probability is `1/100` per daily check (`setProbability(100)`), not 100%. Verify current vendor terms and project settings before public release.
- Sentry Android SDK 8.59.0 is integrated as a separate, complementary JVM-fatal-crash destination. It is initialised manually from the same Application class only when `TRACER_SENTRY_DSN` is present; the DSN is supplied through GitHub Actions and is not committed.
- Sentry ANR detection, NDK/native reporting, automatic sessions, screenshots, view hierarchies and automatic breadcrumbs are explicitly disabled in the Application configuration. No Sentry tracing sample rate is configured in the reviewed source; verify the effective SDK/project configuration before making a stronger claim that every performance-collection path is disabled. `sendDefaultPii=false` is set, but it must not be treated as proof that IP addresses are not processed; check Sentry project-level IP scrubbing.
- The intended design is for JVM fatal crashes to be reported to both Tracer and Sentry. Source inspection confirms both SDK configurations are present, but it does not prove their uncaught-exception-handler chaining or event delivery. Those remain unverified runtime gates.
- Sentry's DSN is a client-side project identifier, not an authentication secret; repository secret storage is used to keep configuration out of source control. Sentry's project retention and access controls must be reviewed separately.

**CI status (workflow #307):** GitHub Actions injected masked values for `TRACER_APP_TOKEN`, `TRACER_PLUGIN_TOKEN` and `TRACER_SENTRY_DSN`; the integration build, tests and signed release packaging passed. This does not prove that the previously exposed Tracer app/plugin tokens were rotated. Confirm rotation separately and keep replacement values only in repository Actions secrets. Do not put credentials or DSN values in source, issues or chat.


## SEC-07 — Runtime verification remains a release gate
**Priority:** High

Workflow #307 (13 December 2026) completed successfully on `feat/bt-tracer-integration` at `6927024ba1ffdce396cd107b2cd8db3b03f668c6`. The build and unit tests passed, the advisory Android Lint job passed, the three expected diagnostic configuration values were injected as masked environment variables, the signed release APK was produced, APK Signature Schemes v1 and v2 verified, and the workflow's expected signing-certificate fingerprint comparison passed. The signed artifact is `BanyaTimer-release-signed` (artifact ID `16694691290`).

This evidence establishes build/package integrity for the tested commit. It does **not** establish that a Tracer or Sentry event reached its vendor dashboard, that both uncaught-exception handlers coexist correctly, or that vendor-side payload/access/retention settings match the disclosure.

**Required closure evidence:**
- Controlled Tracer diagnostic event visible in the intended Tracer project.
- Controlled Sentry JVM fatal-crash event visible in the intended Sentry project.
- Demonstrated exception-handler coexistence (or a documented and tested alternative integration strategy).
- Actual event payload inspection for user content, identifiers, device/app metadata and accidental sensitive values.
- Vendor project access and retention settings checked against the privacy notice.
- Confirmation that previously exposed Tracer tokens have been rotated.
- Confirm no test-only crash trigger or diagnostic harness is included in the production release.

Do not mark BT-087 100%, merge PR #95, or describe the app as release-cleared until these gates have evidence. Keep V1.0.0 / versionCode 1 and All Rights Reserved unchanged.


## SEC-08 — Diagnostic metadata and sampling semantics
**Priority:** Medium

The current privacy notice now records the Tracer vendor-documented device/OS fields and 64 KB circular diagnostic log buffer that may accompany crash/non-fatal events. Application code should not place user-authored notes, observations or other sensitive user content in diagnostic logs. The Tracer disk-usage configuration uses `setProbability(100)`; the vendor defines this parameter as probability `1/n`, so this is a 1-in-100 daily sampling probability, not a 100% daily check.

Sentry's `sendDefaultPii=false` is configured, but vendor-side connection metadata/IP processing is a separate setting. Confirm IP scrubbing and project access controls in the Sentry project. Reconcile the final privacy disclosures with the actual vendor-side configuration before submission.


## SEC-09 — Isolated diagnostic QA build
**Priority:** High

A dedicated `qa` build variant uses application ID `com.banyatimer.app.qa`, a separate data namespace and Tracer/Sentry environment `qa`. Its diagnostic launcher and deliberate uncaught-exception control live only under `app/src/qa`; they are not part of the main or release source sets. The QA variant is non-debuggable so Tracer's debug-upload suppression does not disable telemetry upload. It is debug-key signed and must never be submitted to RuStore.

The CI workflow builds the QA variant and uploads a short-lived `BanyaTimer-qa-diagnostics` artifact. Latest PR workflow #49162451388 passed build/tests, advisory lint and QA artifact upload on head `4720ca22ee3179386dacd7ebd62e1d4290e9c42e`; artifact ID `16696597926` (17,342,953 bytes) expires 20 December 2026. The production release workflow scans DEX files and fails if `DiagnosticsActivity` is present. The latest signed production-artifact DEX exclusion check remains pending; the earlier signed artifact from workflow #307 predates the QA harness and is not evidence for this guard.

RuStore Tracer documents `setDebugUpload` as a switch for uploads in debug builds only. Sentry's `UncaughtExceptionHandlerIntegration` is documented to capture the uncaught exception and pass it to the pre-existing handler. These SDK semantics make handler coexistence plausible but do not establish the actual initialisation order and delivery in this app. The isolated QA fatal-event test remains mandatory.
