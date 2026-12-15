# BanyaTimer — Standalone QA diagnostics harness

**Purpose:** Validate optional RuStore Tracer and Sentry delivery without adding either SDK, network permission, or telemetry initialisation to the production BanyaTimer application.

## Isolation architecture

- Production application: `:app`, package `com.banyatimer.app`.
- Diagnostic harness: separate Android application module, `:diagnostics`.
- QA variant: application ID `com.banyatimer.diagnostics.qa`, separate app-data namespace, non-debuggable QA build, debug signing identity.
- Tracer/Sentry dependencies, Tracer Gradle plugin, QA launcher, diagnostics Application and INTERNET permission exist only in `:diagnostics`.
- The diagnostics module has no project dependency on `:app`; it cannot be bundled into the production application.
- Production package, version `1.0.0`, versionCode `1`, signing identity, All Rights Reserved licence and offline baseline remain unchanged.

## Build and artifact

GitHub Actions builds `:diagnostics:assembleQa` independently for compile/package validation, but deliberately does **not** upload the QA APK as a workflow artifact. This repository is public, and a QA APK built with telemetry configuration should not be exposed through a publicly accessible artifact. The QA APK is a test utility, not a RuStore release. Do not weaken this restriction merely to make the binary convenient to download.

Tracer credentials and the Sentry DSN are injected only into the trusted-event QA build step from GitHub Actions secrets, and that step is restricted to refs/heads/main. Pull-request builds compile the QA harness in a separate uncredentialed step; workflow-dispatch runs or other trusted events targeting a non-main ref also receive no telemetry secrets. This prevents a manually selected feature branch from using the secret-bearing diagnostics build path. The QA APK is not uploaded, and no QA binary or generated build output containing telemetry configuration should be published as a workflow artifact or release asset. Never put credentials in source control, chat, build logs, issue comments or artifacts. Rotate previously exposed Tracer credentials if this has not already been completed.

## Build-variant credential scope

The Sentry DSN BuildConfig field and Tracer plugin credentials are attached only to the explicit `qa` build type/plugin configuration. The Tracer plugin's required shared `defaultConfig` is explicitly assigned empty app/plugin tokens and `isDisabled = true`; real environment credentials are assigned only to its `qa` configuration. The DSN is not declared in Android `defaultConfig`. The Tracer plugin is disabled when its QA app token is absent. This reduces accidental inheritance of telemetry configuration by the diagnostics module's ordinary debug/release variants; it does not make credentials safe to distribute in a QA APK. The QA APK remains private, is not uploaded as a GitHub Actions artifact, and must never be attached to a public release.

The CI policy verifier has regression coverage for default-scope leakage, missing QA-scoped credential wiring, and the existing public-artifact prohibition.

## Collection minimisation

The harness uses fixed synthetic markers only. Each non-fatal event requires an explicit confirmation dialog immediately before transmission; cancelling sends nothing. The screen identifies the app as a private QA utility and warns against public distribution. The QA manifest disables Android backup and cleartext traffic and exposes only the single launcher activity. The source-tree policy verifier scans every Kotlin and Java source under `diagnostics/src/qa` and rejects logging APIs, app-data access, common account/device identifiers, external app storage and raw network-client implementations. See [`QA_DIAGNOSTICS_SOURCE_POLICY.md`](QA_DIAGNOSTICS_SOURCE_POLICY.md) for the exact static guard and its limitations. It does not read BanyaTimer's database, preferences, session history, notes, temperature/humidity records or exports. Heap dumps and both profiler modules are disabled in the QA Application configuration. Tracer crash/ANR and native crash reporting remain enabled for controlled QA validation. Automatic crash-free session metrics and disk-usage collection are excluded to avoid unrelated usage/device telemetry. Sentry screenshots, view hierarchy, automatic breadcrumbs, ANR, NDK/native reporting, automatic session tracking and default PII are disabled. Tracer/Sentry credentials and DSN are read from GitHub Actions environment secrets; Gradle source contains no literal credentials. Mapping/native-symbol uploads and debug upload are disabled.

## Runtime validation gates

1. Obtain the QA APK only through an owner-controlled, non-public build/distribution route; the public repository workflow intentionally does not publish it. Confirm installation under the separate `com.banyatimer.diagnostics.qa` identity.
2. On the private QA build, explicitly confirm the fixed Tracer non-fatal marker and verify it in the intended Tracer QA project; cancelling must send nothing.
3. Explicitly confirm the fixed Sentry non-fatal marker and verify it in the intended Sentry QA project; cancelling must send nothing.
4. Review actual payloads, attached logs, device/network metadata, project access, retention and deletion controls.
5. Only after the owner confirms the test is safe, trigger the deliberate uncaught JVM exception in the standalone QA app and verify delivery in both dashboards.
6. Record event IDs and payload review evidence in the private QA evidence record. Do not commit tokens, DSNs, personal data, raw heap dumps or user/session records.

A successful build proves packaging and source-policy isolation only. It does not establish that every SDK-generated field is harmless or that vendor-side retention/access controls are correct. It does not prove live event delivery, handler coexistence, vendor retention settings or payload minimisation. Those gates remain pending until dashboard evidence is reviewed.

## Release guard

Never upload this QA APK to RuStore. Never add Tracer/Sentry, INTERNET permission or diagnostics initialisation to production `:app`. Production release validation remains governed by existing manifest and APK verification workflows.
