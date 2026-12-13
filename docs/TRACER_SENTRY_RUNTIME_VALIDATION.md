# BanyaTimer — Tracer and Sentry runtime validation runbook

**Scope:** BT-087 / PR #95  
**App version guard:** V1.0.0 / versionCode 1  
**Licence:** All Rights Reserved  
**Status:** Procedure prepared; runtime evidence is not yet recorded.

## Safety boundary

- Never deliberately crash a production-installed BanyaTimer build or a user's active app data.
- Never include real user notes, session observations, profiles, identifiers or personal data in a diagnostic test.
- Any deliberate uncaught exception must run only in an isolated QA build/package and a disposable test profile.
- The QA-only trigger must be absent from the production source set and production APK. Verify the final APK contents before release.
- Do not paste Tracer tokens, plugin tokens or the Sentry DSN into chat, source files, issue comments or logs.

## Preflight

1. Confirm that the previously exposed Tracer app and plugin tokens have been rotated. The successful CI injection proves only that values exist; it does not prove rotation.
2. Confirm that the intended Tracer Android project and Sentry project exist and that the owner has appropriate dashboard access.
3. Review vendor project members, roles, data retention, deletion controls and IP/network-metadata settings.
4. Confirm the current app configuration from `BanyaTimerTracerApplication.kt`:
   - Tracer crash/ANR, crash-free, native-crash, OOM heap-dump, disk-usage and profiler modules are configured.
   - Tracer debug uploads are disabled.
   - Sentry is manually initialised only when `TRACER_SENTRY_DSN` is present.
   - Sentry ANR, NDK/native reporting, automatic sessions, screenshots, view hierarchy and automatic breadcrumbs are explicitly disabled.
   - No Sentry performance-tracing sample rate is configured in the reviewed app source; verify effective SDK/project settings.
5. Confirm that diagnostic tests use a separate QA application ID and disposable data. The current debug application ID has a `.debug` suffix, but Tracer debug uploads are disabled; do not treat a debug APK as a valid Tracer upload test.

## QA build availability

The CI workflow builds the separate `qa` variant and uploads it as `BanyaTimer-qa-diagnostics` for seven days. It uses application ID `com.banyatimer.app.qa`, a separate app data namespace, a `-qa` version suffix, the debug signing key and Tracer environment `qa` (Sentry environment is also `qa`). It is not a RuStore artifact and must never be distributed as the production release. The QA-only launcher activity is compiled from `app/src/qa` and is absent from the production release source set. The QA build is non-debuggable so Tracer's debug-upload suppression does not prevent telemetry upload. RuStore's Tracer documentation defines `setDebugUpload` as controlling uploads in a *debug build*; it is not a global upload switch. The release workflow also checks the production APK's DEX files for the QA-only `DiagnosticsActivity` class.

Install the QA APK alongside the production app. Open the separate **BanyaTimer QA Diagnostics** launcher entry. First submit the Tracer and Sentry non-fatal markers, then perform the explicitly confirmed uncaught-exception test. The QA process will terminate only for the QA package. After relaunching QA, check the vendor dashboards for the fixed marker strings and record event identifiers. Never enter user/session data into this harness.

## Controlled event tests

### Tracer upload-path test

Use the QA diagnostics screen button, which submits a synthetic non-fatal event using `TracerCrashReport.report(throwable)`. It uses the fixed marker `BanyaTimer-QA-TRACER-EVENT`; the harness adds no user or device identifiers.

Record:
- QA package/version and commit SHA;
- event timestamp and timezone;
- Tracer project and event/issue identifier;
- confirmation that the event appears in the intended project;
- the exact event fields and attached logs visible to the project owner.

The Tracer vendor documents standard device/OS fields and a circular 64 KB diagnostic log buffer for crash/non-fatal events. Review the received data; do not assume that the app's `sendDefaultPii=false` setting affects Tracer.

### Sentry upload-path test

Use the QA diagnostics screen button, which submits the fixed synthetic exception `BanyaTimer-QA-SENTRY-EVENT`. Confirm that the event appears in the intended Sentry project. Record the same evidence fields as above.

A direct Sentry capture validates the Sentry upload path but **does not** prove uncaught-exception-handler coexistence. Sentry's documented `UncaughtExceptionHandlerIntegration` sends the uncaught exception to Sentry and then passes it to the pre-existing handler. This is the expected chaining behaviour, but only the QA crash test can establish that the actual Tracer/Sentry ordering in this application delivers the event to both providers.

### Uncaught-exception-handler coexistence test

Use the QA diagnostics screen fatal-test button, confirm the warning dialog, and trigger one deliberate uncaught JVM exception in the isolated QA process. Confirm that the same test occurrence is received by both Tracer and Sentry. Do not trigger this in the production application ID or production release APK.

If one provider misses the event, do not assume handler chaining is correct. Investigate initialisation order and the SDK handlers, then repeat the test on a fresh QA install. Do not add a production crash trigger to work around a failed test.

## Payload and privacy review

For each provider, inspect a real received test event and record whether it contains:
- stack traces, exception messages and event timestamps;
- app version/build type and device/OS metadata;
- recent diagnostic log lines;
- memory/heap information, if an OOM report is generated;
- IP address or other connection metadata;
- any user-authored text, session values, observations, profile data or unique identifiers.

Any user-authored content or unexpected sensitive value in a diagnostic payload is a release blocker until collection is removed or appropriately redacted and the privacy notice is reconciled.

For Tracer disk usage, `setProbability(100)` means a 1-in-100 daily sampling probability according to the vendor documentation; it is not a guaranteed daily report. Do not use the absence of a disk-usage event as evidence that upload is broken.

For OOM heap dumps, do not assume sanitisation has removed user data until the actual uploaded report and the SDK's effective sanitisation behaviour have been verified.

## Production-artifact exclusion check

- Verify that the QA-only event trigger is not present in the production source set.
- Inspect the final production APK for QA trigger classes, test activities, debug-only strings and test-only configuration.
- Confirm the production manifest does not expose a QA entry point.
- Rebuild and sign the production release from the final reviewed PR head.
- Confirm APK signature schemes and the expected signing-certificate fingerprint again.

## Evidence and closure criteria

| Gate | Required evidence | Closure |
|---|---|---|
| Tracer project identity | App visible in intended project | Pending |
| Tracer event delivery | Synthetic non-fatal event ID in dashboard | Pending |
| Sentry event delivery | Synthetic exception event ID in dashboard | Pending |
| Handler coexistence | One isolated uncaught JVM exception visible in both dashboards | Pending |
| Payload review | Captured payload reviewed; no unexpected user content | Pending |
| Heap-dump handling | Effective sanitisation and actual payload verified | Pending |
| Vendor controls | Retention, project access and IP/network metadata settings recorded | Pending |
| Token rotation | Owner confirms exposed Tracer credentials were rotated | Pending |
| Production isolation | No QA trigger or test entry point in production APK | Pending |
| Final signed artifact | Signed APK built from final PR head and verified | Pending |

## Current CI reference

Workflow #326 passed on PR #95 head `e6ecd7111541836cd2526bc989f3386cffbc8552`: build/tests, advisory lint and the isolated `qa` APK build completed successfully, and the `BanyaTimer-qa-diagnostics` artifact was uploaded. This proves QA artifact generation, not live Tracer/Sentry delivery or fatal-handler coexistence. The QA artifact is debug-key signed, expires after seven days and is not a RuStore release.

Workflow #307 passed on the earlier integration head `6927024ba1ffdce396cd107b2cd8db3b03f668c6` and produced a signed release artifact with v1/v2 signature and certificate-fingerprint checks. That binary predates the QA harness and later privacy/source refinements; it must **not** be treated as the final binary for the current PR head.

PR-triggered workflow runs build/test and do not run the release-signing steps. The workflow supports `workflow_dispatch`, but the connected GitHub actions available here do not expose a dispatch operation. After the final PR head is approved for release validation, dispatch the workflow from GitHub Actions or merge the approved change to `main` so the repository's configured main-branch release workflow can run. Do not produce or approve a production artifact before runtime and privacy gates pass.

## Release guard

PR #95 remains unmerged until the runtime and privacy gates above are evidenced. Do not change package ID `com.banyatimer.app`, versionName `1.0.0`, versionCode `1`, signing identity or All Rights Reserved licence.


## Vendor implementation references

- RuStore Tracer quick start and `setDebugUpload`: https://apptracer.ru/doc/android/quick-start/
- RuStore Tracer crash/non-fatal reporting: https://www.rustore.ru/help/en/developers/tools/analytics-tools/app-tracer/android/modules/crash-anr
- Sentry uncaught-exception handler chaining API: https://javadoc.io/doc/io.sentry/sentry/8.59.0/io/sentry/UncaughtExceptionHandlerIntegration.html
