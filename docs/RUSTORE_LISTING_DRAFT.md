# RuStore V1.0.0 listing draft

**Package:** `com.banyatimer.app`  
**Version:** `1.0.0` / versionCode `1`  
**Ownership:** Proprietary — All Rights Reserved  
**Publication state:** Draft only. This file does not mean the app has been submitted or published.

## English listing

**Title:** BanyaTimer

**Short description:** A simple offline timer for traditional banya heat and rest sessions.

**Full description:**

BanyaTimer helps you organise a banya session with configurable heat periods, rest intervals and multiple rounds.

- Set heat and rest durations from 1 to 60 minutes.
- Configure up to 12 rounds.
- Start, pause, resume and reset your session.
- Follow automatic transitions between heat and rest phases.
- Recover the timer from its saved deadline after leaving and reopening the app.
- Review your recent completed sessions.
- Use the interface in English or Russian.
- Keep the core timer and session history available offline.

BanyaTimer is a timing and session-organisation aid. It does not measure room temperature, assess your health, or replace personal judgement. Leave the steam room if you feel unwell and follow appropriate hydration and cooling practices.

**Suggested category:** Lifestyle / Health & Fitness (confirm against the current RuStore category list before submission).

## Русское описание

**Название:** БаняТаймер

**Краткое описание:** Простой офлайн-таймер для заходов в баню и перерывов на отдых.

**Полное описание:**

БаняТаймер помогает организовать банный сеанс с настраиваемой продолжительностью заходов, перерывов и количеством раундов.

- Настраивайте время в парной и отдыха от 1 до 60 минут.
- Выбирайте до 12 раундов.
- Запускайте, приостанавливайте, продолжайте и сбрасывайте таймер.
- Используйте автоматическое переключение между заходами и отдыхом.
- Восстанавливайте отсчёт по сохранённому времени окончания после повторного открытия приложения.
- Просматривайте последние завершённые сеансы.
- Используйте интерфейс на русском или английском языке.
- Работайте с основными функциями без подключения к интернету.

БаняТаймер — это инструмент для отсчёта времени и организации сеанса. Приложение не измеряет температуру помещения, не оценивает состояние здоровья и не заменяет личную оценку самочувствия. Если вы почувствовали недомогание, выйдите из парной и соблюдайте разумные меры охлаждения и питьевого режима.

## Privacy and data-handling declaration — V1.0.0 production implementation

Based on the current V1.0.0 privacy notice, production source and verified Run #518 manifest/DEX checks:

- No account or registration is required. The production APK declares no INTERNET permission and contains no advertising, analytics or cloud-sync SDK.
- Timer preferences and general settings are held in Android app-private preferences. Completed-session records, observations and round/phase events are stored in the app-private SQLite database.
- Saved reusable profiles, custom multi-phase sequences, durable active-timer state and user-entered observation values (including notes, temperature, humidity and venik entries) are encrypted with AES-256-GCM using Android Keystore-held keys. The SQLite database as a whole, general preferences, session metadata, observation timestamps/type/source metadata and round events are not separately encrypted with an app-managed key.
- Users can explicitly export CSV/JSON data and create or restore a local JSON backup through Android's document picker. Files the user saves or shares are outside the app's deletion control.
- Boot-recovery, notifications and vibration support local timer operation and alerts. Optional Bluetooth thermometer discovery is user-initiated; Android 12+ may request Bluetooth Scan/Connect permissions, while Android 6–11 may require Fine Location permission for that scan flow. Scan results are not transmitted, and scanning/GATT connections stop when the app leaves the foreground.
- Optional voice announcements send short phase/round announcement text to the Android system Text-to-Speech engine selected on the device. That engine may have its own offline, network and privacy behaviour. Voice announcements are off by default.
- A separate internal QA diagnostics application has its own package identity, network permission and telemetry SDKs. It is not bundled into the production APK and is not intended for RuStore distribution.
- Formal RuStore privacy/data-safety answers must be checked against the exact APK being uploaded, its merged manifest and packaged dependencies, and the current RuStore questionnaire. These notes are an engineering reference, not a substitute for the store's binary-specific declaration.

## Release candidate and owner actions — 20 December 2026 (main workflow #518)

### Verified production release candidate
- Main workflow [#518](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/50542862491) completed successfully on the post-merge main commit `5e355e53ed4448e66390d482e6ba0cdbb3fa6b70`.
- Signed production APK artifact: `BanyaTimer-release-signed`, artifact ID `17331359794`.
- APK SHA-256: `cec1f240c33902c4cfbefba3c6d491572835ff1fa128cf176a3293a26985952f`.
- APK size: 12,273,956 bytes.
- Package: `com.banyatimer.app`; version `1.0.0`; versionCode `1`; minimum SDK 23; target SDK 35; `debuggable=false`.
- Production manifest and DEX verification passed: prohibited network/diagnostic permissions are absent and the QA-only DiagnosticsActivity is absent from production DEX.
- Signing certificate SHA-256: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`. v1 and v2 signature verification passed.
- Signature verification reported two META-INF metadata entries not protected by the JAR signature: `app-metadata.properties` and `version-control-info.textproto`. Overall APK signature verification passed; these warnings are disclosed rather than represented as a warning-free result.
- The APK and generated release manifest were made available to the owner for review. This does not establish that the owner has independently downloaded or retained them. The GitHub artifact expires 2 January 2027.
- The owner reports that the Run #518 APK completed all performed phone test areas. This is owner-reported acceptance, not an independently reproduced device test.

### Privacy declaration reference

- The production data-handling summary above has been reconciled with `docs/PRIVACY.md`. The exact submitted APK, merged manifest and packaged dependencies must still be checked against the current RuStore questionnaire before submission.

### Remaining store preparation and owner actions

- App icon/logo: `assets/branding/BanyaTimer_Logo.png` exists and is packaged through launcher mipmap resources. Final store icon crop and visual review remain pending.
- Screenshots: not prepared. Capture genuine screenshots from the tested Run #518 build/device; do not fabricate or simulate them.
- Listing copy: English and Russian drafts are present. Owner review of title, category, descriptions, age rating, keywords, developer/contact details and any current RuStore metadata fields remains pending.
- Owner should download and retain the signed APK and release manifest outside GitHub Actions before artifact expiry.
- RuStore upload and publication remain owner-controlled and have not occurred.
- Do not change version name or version code until the owner confirms both upload and publication.

**Release state:** Run #518 is the owner-tested V1.0.0 release candidate. Store assets, final metadata review, genuine screenshots and owner retention remain outstanding. This document does not authorise or perform RuStore submission.


## Latest signed release candidate — 20 December 2026 (post-PR #147)

This section supersedes the older Run #518 candidate details above. Earlier candidate records are retained as history.

- Main-branch Android CI [run 50557872430](https://github.com/ErTapanJatakia/BanyaTimer/actions/runs/50557872430) completed successfully for merge commit `1394fc04ac157d34d2ccd3adc66e84d4bfbb5129`.
- Signed production artifact: `BanyaTimer-release-signed`, artifact ID `17337239940`; it contains the APK and generated release manifest.
- Release APK SHA-256: `4234293d520ebf22e857a2092939aed67f03bdfc98245165909060d0c1ea27eb`.
- Verified identity: `com.banyatimer.app`, version `1.0.0`, versionCode `1`, minimum SDK 23, target SDK 35, debuggable=false.
- Release signing certificate SHA-256 matched the pinned certificate: `59:36:88:19:87:A0:2B:06:89:04:78:CC:15:EB:C8:4E:6B:3C:54:14:CE:65:44:55:87:13:2B:C7:28:EF:2A:05`.
- The APK metadata/signature verifier passed. This is automated release verification, not a new physical-device test.
- Owner-reported Run #518 device acceptance remains the recorded physical acceptance evidence; the latest build was not independently re-tested on physical hardware by this CI run.

### RuStore listing requirements to complete

The current RuStore developer instructions specify a unique app name of no more than 30 characters; a short description of no more than 80 characters; a detailed description of no more than 4,000 characters; a category and age rating; up to five optional search tags; and at least one developer contact field (email, VK group, website or MAX). The mobile listing requires at least three genuine screenshots. The mobile icon must be PNG/JPG, 512 × 512 px, no more than 3 MB, and have a fully filled background. Phone screenshots must be PNG/JPG, no more than 3 MB each, maximum 2160 × 3840 px; at least three are required. See [RuStore's official publication instructions](https://www.rustore.ru/help/en/developers/publishing-and-verifying-apps/app-publication).

- [ ] Verify the store icon's exact dimensions, file size and crop against the 512 × 512 px requirement and ensure it matches the installed launcher icon.
- [ ] Capture at least three authentic phone screenshots from the tested app; do not create mock screenshots. Tablet screenshots are optional; if supplied, at least three are required.
- [ ] Confirm category, age rating, optional tags, contact details and final bilingual descriptions in the RuStore Console.
- [ ] Complete the RuStore data-safety and sensitive-permission declarations against the exact APK being submitted. The production app's offline posture and local-only data handling do not remove the need to answer the store's questionnaire accurately.
- [ ] Owner retains the signed APK and release manifest outside GitHub Actions before artifact expiry.
- [ ] Explicit owner approval and RuStore upload; publication confirmation remains a separate later event.

**Current state:** signed V1.0.0 candidate verified by CI; listing and store package are not yet complete. No RuStore upload or submission has been performed. Keep versionName `1.0.0` and versionCode `1` until the owner confirms both upload and publication.


### Confirmed preflight findings
- The current committed logo `assets/branding/BanyaTimer_Logo.png` is a 1254 × 1254 PNG, 2,363,605 bytes. Its size is below RuStore's 3 MB ceiling, but its dimensions do not meet the required 512 × 512 px listing-icon specification. A store-sized derivative must be prepared and checked against the installed launcher icon.
- The current `docs/PRIVACY.md` contains English text only. Prepare a Russian-language privacy notice and make it available from the store card and in-product where required. RuStore's moderation guidance states that a Russian privacy policy must be posted when an app collects personal data.
