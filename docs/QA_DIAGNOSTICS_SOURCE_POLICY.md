# QA diagnostics source-tree policy

The QA diagnostics module is intentionally separate from the production application. Its Kotlin and Java source tree is constrained to a small, explicit telemetry test harness.

The automated source-tree verifier scans **every** Kotlin and Java source file under `diagnostics/src/qa`, not only the currently known Application and Activity classes. It rejects direct use of:

- Android logging APIs and console output;
- app preferences, SQLite/Room and session repository entities;
- content providers, telephony/location services and analytics SDK identifiers;
- Android/device/advertising identifiers;
- external app storage access; and
- raw HTTP/WebSocket client implementations.

The scanner fails closed if the QA source directory is missing or contains no supported source files. Regression tests exercise Kotlin helper files, Java helper files, device-identifier probes, raw network clients and missing/empty source trees.

This is a conservative static guard, not a complete taint analysis or proof that third-party SDK payloads contain no metadata. New Kotlin and Java source files are covered automatically. CI runs the regression suite through the existing unit-test discovery step, so this policy adds no separate build job and does not turn Android accessibility lint into a blocking gate.

The existing diagnostics isolation verifier remains authoritative for build-variant scoping, permissions, manifest components, secret injection, SDK dependencies and Sentry configuration. The source-tree scanner supplements those checks; it does not replace runtime payload inspection, vendor retention review or owner-controlled QA event verification.
