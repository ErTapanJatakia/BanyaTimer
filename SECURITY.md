# BanyaTimer Security Policy

## Supported versions

Security fixes are applied to the current development line. The current product version is **1.0.0 (versionCode 1)**. Older builds may not receive fixes; no long-term support guarantee is made.

## Reporting a vulnerability

Please do not disclose suspected vulnerabilities in a public issue before coordinating with the project owner.

Use the private contact channel published in the official BanyaTimer privacy notice or app listing. Include, where possible:

- A concise description and potential impact;
- Affected app version, device model, Android version, and relevant accessory or browser version;
- Reproduction steps or a proof of concept that does not access another person's data;
- Relevant logs with credentials, tokens, personal data, and other secrets removed;
- Any suggested mitigation.

Do not include real user data, credentials, private keys, signing material, or information belonging to another person. Reports will be reviewed in good faith. Response and remediation timing depends on severity, reproducibility, affected versions, available evidence, and release constraints; no fixed response deadline is guaranteed.

## Security design and boundaries

BanyaTimer is designed for offline-first use. The production application:

- Does not require an account or remote service for core operation;
- Does not declare the Android `INTERNET` permission in its production manifest;
- Stores session records locally in app-private SQLite storage;
- Uses Android Keystore-backed AES-256-GCM encryption for selected sensitive local payloads, including saved profiles, custom multi-phase sequences, durable active-timer state, and user-entered observation values;
- Uses narrowly scoped Android capabilities for notifications, reboot recovery, vibration, and optional Bluetooth thermometer discovery;
- Keeps signing credentials outside the repository and verifies the expected release signing identity in the release workflow.

The app's local database and general preferences are not encrypted as a whole. Refer to [Privacy & Local Data Notice](docs/PRIVACY.md) for the precise data-handling and encryption boundaries.

A separate internal QA diagnostics application is used for controlled synthetic telemetry testing. It has a distinct package identity and its own network permission and telemetry dependencies. It is not part of the production application and is not intended for RuStore distribution. Do not merge QA diagnostics permissions, SDKs, or code into the production app.

## Coordinated disclosure and testing boundaries

Please allow reasonable time for investigation and remediation before public disclosure. Coordinated disclosure is preferred.

Do not perform destructive testing, denial-of-service testing, social engineering, attacks against other users, or testing against infrastructure or devices you do not own or have explicit permission to assess. Avoid tests that could expose personal data or disrupt production signing and release assets.

## Security assurance and repository controls

The repository maintains security hardening and review records under `docs/`, along with automated checks in the [Android CI workflow](.github/workflows/android.yml). These checks cover selected build, manifest, diagnostics-isolation, release-verifier, and dependency controls. Their scope is limited to the checks actually executed in each workflow run.

A successful workflow does not imply zero vulnerabilities. Automated source and build checks do not replace review of findings, runtime testing, or assessment of the exact release artifact. Scanner labels and heuristic detections must be triaged against source and runtime evidence; they must not be presented as confirmed application behaviour without supporting evidence.

GitHub repository settings such as private vulnerability reporting, Dependabot alerts, secret scanning, push protection, branch protection, and privileged MFA are not asserted here unless separately verified. Their status must be recorded as verified, disabled, or unverified based on direct evidence.

## Additional security and privacy documentation

- [Privacy & Local Data Notice](docs/PRIVACY.md)
- [Security hardening notes](docs/SECURITY_HARDENING.md)
- [Security review](docs/SECURITY_REVIEW.md)
- [Security scan triage](docs/SECURITY_SCAN_TRIAGE.md)
- [QA diagnostics isolation policy](docs/QA_DIAGNOSTICS_SOURCE_POLICY.md)
- [Android CI workflow](.github/workflows/android.yml)
