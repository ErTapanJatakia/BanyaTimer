# BanyaTimer

**A calm, reliable companion for Russian banya sessions.**

BanyaTimer is an offline-first Android application for organising heat and rest intervals, tracking sessions, and keeping personal session records on the device. The interface is available in English (India) and Russian.

**V1.0.0 · Android · Offline-first · All Rights Reserved**

## At a glance

- Configurable heat and rest durations with multi-round sessions and automatic phase transitions.
- Pause, resume, skip-phase, quick-start, and reusable session profiles.
- Local session history, statistics, notes, temperature and humidity observations, and venik activity.
- Hydration and cooling-break reminders, audio and vibration alerts, and optional voice announcements.
- Optional Bluetooth LE thermometer support using the Bluetooth SIG Environmental Sensing Service.
- Local CSV/JSON export and validated backup/restore.
- English (India) and Russian localisation, light/dark/forest themes, adaptive layouts, and accessibility support.
- No account, advertising, analytics SDK, cloud service, or paid-service dependency in the production app.

## Product principles

- **Offline-first:** core timer, session history, and preferences operate locally.
- **Privacy-conscious:** no account or mandatory network connection; production manifest does not request `INTERNET`.
- **Local control:** session records remain in app-private storage unless the user explicitly exports or shares them.
- **Production/QA separation:** telemetry libraries and network permissions are isolated in a separate internal QA diagnostics application and are not bundled into the production app.
- **Proprietary:** BanyaTimer is not open source. Repository visibility does not grant general reuse rights; all rights are reserved.

## Platform and release identity

| Property | Value |
|---|---|
| Android application ID | `com.banyatimer.app` |
| Version | `1.0.0` |
| Version code | `1` |
| Minimum Android | Android 6.0 (API 23) |
| Target Android | API 35 |
| Java/Kotlin target | 17 |
| Languages | English (India) `en-IN`, Russian `ru-RU` |
| Distribution target | RuStore |
| Licence | Proprietary — All Rights Reserved |

The version remains V1.0.0 until the owner explicitly confirms both that the app has been uploaded to RuStore and that it has been published. Repository work does not itself authorize store submission or publication.

## Privacy and security

BanyaTimer does not require registration and does not include advertising, third-party analytics, behavioural tracking, or a cloud account in the production app. Session records and observations are stored locally. Selected sensitive payloads are encrypted with AES-256-GCM using Android Keystore-backed keys; the SQLite database and general preferences are not encrypted as a whole.

The app uses only the Android capabilities required for timer recovery, notifications, vibration, and optional user-initiated Bluetooth thermometer discovery. See the [Privacy & Local Data Notice](docs/PRIVACY.md) for data categories, permission rationale, retention, backup, export, deletion, and encryption boundaries.

Security controls are checked through the repository's Android CI workflow, including production/QA diagnostics isolation, manifest policy, release verifier tests, and signing identity verification on eligible trusted events. These are targeted engineering controls—not a penetration test or independent security certification.

## Accessibility

The native Android interface has been engineered and evaluated against applicable WCAG 2.2 Level AA criteria. The project records an owner-reported pass for physical-device and accessibility acceptance checks performed on 13 December 2026. This is an owner-led self-assessment, not an independent certification. See the [Accessibility Statement](ACCESSIBILITY.md), [detailed evaluation](docs/ACCESSIBILITY_STATEMENT.md), and [WCAG evidence matrix](docs/WCAG22_AA_EVIDENCE_MATRIX.md).

## Build and validation

The GitHub Actions workflow builds and tests the Android application, builds the isolated QA diagnostics application, checks production/QA separation, validates merged manifest security policy, runs release-verifier tests, and performs advisory Android Lint. On eligible trusted branch events, it can build and verify a signed release APK using repository Actions secrets.

The repository CI provisions Gradle 8.14 and Java 17, with Android SDK platform/build tools 35.

For build and release details, see [Release Checklist](docs/RELEASE_CHECKLIST.md) and [Release Readiness Audit](docs/RELEASE_READINESS_AUDIT.md). A successful CI run is not equivalent to owner device acceptance or RuStore publication.

## Project documentation

| Document | Purpose |
|---|---|
| [Code of Conduct](CODE_OF_CONDUCT.md) | Participation and community expectations |
| [Contributing](CONTRIBUTING.md) | Contribution conditions and engineering standards |
| [Licence](LICENSE) | Proprietary terms — All Rights Reserved |
| [Security](SECURITY.md) | Vulnerability reporting and security boundaries |
| [Accessibility](ACCESSIBILITY.md) | Accessibility statement and evaluation scope |
| [Privacy & Local Data](docs/PRIVACY.md) | Data handling, permissions, storage, and user controls |
| [Feature Register](docs/FEATURE_REGISTER.md) | BT-001–BT-086 feature implementation tracker |
| [Accessibility & Device QA](docs/ACCESSIBILITY_AND_DEVICE_QA.md) | Device acceptance and accessibility QA record |
| [WCAG 2.2 Evidence Matrix](docs/WCAG22_AA_EVIDENCE_MATRIX.md) | Criterion-level traceability |
| [Security Hardening](docs/SECURITY_HARDENING.md) | Source-level security design and controls |
| [Security Review](docs/SECURITY_REVIEW.md) | Engineering security review |
| [Security Scan Triage](docs/SECURITY_SCAN_TRIAGE.md) | Scanner finding analysis and limitations |
| [QA Diagnostics Isolation](docs/QA_DIAGNOSTICS_SOURCE_POLICY.md) | Production and QA-only separation |
| [Release Checklist](docs/RELEASE_CHECKLIST.md) | Release engineering checks |
| [Release Readiness Audit](docs/RELEASE_READINESS_AUDIT.md) | Outstanding release evidence and acceptance gates |

## Repository workflow

1. Read the [Code of Conduct](CODE_OF_CONDUCT.md) and [Contributing Guide](CONTRIBUTING.md).
2. For a defect or enhancement, open a focused issue with reproducible details.
3. For security-sensitive reports, follow [Security](SECURITY.md) and avoid public disclosure.
4. Submit focused pull requests with relevant tests and CI evidence.
5. Preserve production privacy boundaries, release identity, and the V1.0.0 version guard.

## Ownership and contact

Copyright © 2026 Er. Tapan Jatakia. All Rights Reserved. BanyaTimer is proprietary software. No permission is granted to copy, modify, distribute, sublicense, or commercially exploit the application or its source code without prior written permission from the copyright owner. See [LICENSE](LICENSE).

For project, privacy, security, or accessibility enquiries, use the contact channel published with the official BanyaTimer app listing.
