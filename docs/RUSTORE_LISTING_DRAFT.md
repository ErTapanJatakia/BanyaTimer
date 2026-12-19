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

## Privacy and data-handling declaration — engineering draft

Based on the current application manifest and source:
- No account or registration is required.
- Core timer settings and session state are stored locally using Android preferences.
- Completed session history is stored in a local SQLite database.
- The application declares no Internet permission and has no cloud-sync feature.
- The application does not intentionally transmit session history to a developer-controlled server.
- Android boot-recovery permission is used to re-arm a locally scheduled timer after device restart.
- Android app backup is disabled in the manifest.
- The app has no in-app account deletion flow because it has no account system. Local app data can be cleared through Android system app settings; uninstalling removes app-private data.

**Submission verification required:** re-check the final merged APK, merged manifest and all packaged SDK dependencies before making formal RuStore privacy/data-safety declarations. Store questionnaire answers must reflect the final binary, not this draft.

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

### Privacy and data-handling declaration — aligned with current V1 documentation

- No account or registration is required. The production app declares no INTERNET permission and has no cloud account, cloud sync, advertising SDK or analytics SDK.
- Timer preferences, general settings and app state are stored in Android app-private storage. Session history, observations and round/phase events are held in the app-private SQLite database.
- Saved profiles, custom multi-phase sequences, durable active-timer state and user-entered observation values (including notes, temperature, humidity and venik entries) are encrypted with AES-256-GCM using Android Keystore-held keys. Other session metadata, general preferences and the SQLite database as a whole are not separately encrypted with an app-managed key.
- Users can explicitly export CSV/JSON data or create/restore a local JSON backup through Android's document picker. Files saved or shared by the user are outside the app's deletion control.
- The app uses boot-recovery, notification and vibration capabilities for local timer operation and alerts. Optional Bluetooth thermometer discovery is user-initiated; supported Android versions may request Bluetooth scan/connect permissions, while Android 6–11 may require the platform Fine Location permission for that scan flow. Scan results are not transmitted and scanning stops when the app leaves the foreground.
- Optional voice announcements pass short phase/round announcement text to the Android system Text-to-Speech engine selected on the device; that engine's own privacy/network behaviour is governed by its provider/platform.
- The standalone QA diagnostics application is a separate internal test utility and is not part of the production RuStore APK.
- Formal RuStore privacy/data-safety answers must be checked against the exact APK being submitted and the current RuStore questionnaire. This draft is not a substitute for that final binary-specific declaration.

### Remaining store preparation and owner actions

- App icon/logo: `assets/branding/BanyaTimer_Logo.png` exists and is packaged through launcher mipmap resources. Final store icon crop and visual review remain pending.
- Screenshots: not prepared. Capture genuine screenshots from the tested Run #518 build/device; do not fabricate or simulate them.
- Listing copy: English and Russian drafts are present. Owner review of title, category, descriptions, age rating, keywords, developer/contact details and any current RuStore metadata fields remains pending.
- Owner should download and retain the signed APK and release manifest outside GitHub Actions before artifact expiry.
- RuStore upload and publication remain owner-controlled and have not occurred.
- Do not change version name or version code until the owner confirms both upload and publication.

**Release state:** Run #518 is the owner-tested V1.0.0 release candidate. Store assets, final metadata review, genuine screenshots and owner retention remain outstanding. This document does not authorise or perform RuStore submission.
