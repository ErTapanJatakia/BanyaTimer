# Contributing to BanyaTimer

Thank you for your interest in improving BanyaTimer. BanyaTimer is proprietary software; repository visibility does not grant a general right to reuse, redistribute, or create derivative works. Contributions are subject to the conditions below and the [All Rights Reserved licence](LICENSE).

## Before proposing a change

1. Read the [README](README.md), [Code of Conduct](CODE_OF_CONDUCT.md), [Security Policy](SECURITY.md), [Accessibility Statement](ACCESSIBILITY.md), and [Privacy & Local Data Notice](docs/PRIVACY.md).
2. Open an issue or contact the maintainer to discuss substantial changes before implementation.
3. Explain the problem, proposed change, user impact, and any compatibility or migration implications.
4. Do not assume that public repository visibility grants permission to reuse project code, assets, branding, or documentation.

## Contribution permission and ownership

Do not submit copied third-party code, assets, documentation, or other materials unless you have the rights required for the project to review and use them. By submitting a patch or contribution, you confirm that you have the right to submit it and grant the project owner permission to review and incorporate it into BanyaTimer. No broader public licence is granted by this guide.

For substantial external contributions, obtain written agreement on intended use and ownership/licensing terms before submission. The project owner may decline contributions that have unclear provenance or incompatible licensing.

## Engineering expectations

- Preserve offline-first operation; do not introduce mandatory network services, paid APIs, advertising, telemetry, accounts, or cloud dependencies into the production application.
- Keep QA-only diagnostics isolated from the production app, its manifest, permissions, dependencies, and distributable artifacts.
- Preserve Bluetooth thermometer support, timer notifications, reboot recovery, local SQLite storage, and existing user-facing functionality.
- Keep English (India) and Russian localisation complete and consistent.
- Preserve the Android package identity `com.banyatimer.app` and the V1.0.0 / versionCode 1 release guard unless the owner explicitly authorizes a version change.
- Keep Android permissions and exported components to the minimum required.
- Protect signing keys, credentials, tokens, personal data, and local machine configuration. Never commit secrets.
- Add or update tests for behaviour changes. Do not delete, weaken, or bypass tests merely to obtain a passing result.
- Keep accessibility checks useful and proportionate; advisory static analysis must not silently become a development-blocking gate.
- Update relevant documentation and the feature register when an approved product feature changes.

## Validation

Run the applicable checks documented in the repository and use the GitHub Actions workflow as the authoritative CI record for the submitted revision. Report exactly which checks were run and distinguish automated results from owner/device acceptance.

Never describe automated tests as a penetration test, independent security certification, or independent WCAG certification. Do not claim hardware compatibility beyond the configurations actually tested.

## Pull requests

A useful pull request includes:

- A concise problem statement and proposed solution;
- Scope and user-visible impact;
- Tests and CI evidence;
- Privacy, security, accessibility, and localisation considerations;
- Database migration and backup/restore implications, where applicable;
- Screenshots or device observations for substantial UI changes, where appropriate.

Keep changes focused. Avoid unrelated formatting, broad dependency churn, or changes to signing and release configuration without a clear need and authorization.
