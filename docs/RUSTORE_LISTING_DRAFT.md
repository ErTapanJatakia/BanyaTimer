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
- The application declares Android INTERNET permission for technical diagnostic uploads through RuStore Tracer and Sentry; the core timer and session-history features have no cloud-sync dependency.
- The application does not intentionally transmit session history, journal entries, saved profiles or user-authored notes as business records. Technical crash/ANR/heap-dump/profiling diagnostics may be sent to RuStore Tracer; JVM fatal-crash diagnostics may be sent to Sentry. Exception text and stack traces can still contain technical values surfaced by application code.
- Android boot-recovery permission is used to re-arm a locally scheduled timer after device restart.
- Android app backup is disabled in the manifest.
- The app has no in-app account deletion flow because it has no account system. Local app data can be cleared through Android system app settings; uninstalling removes app-private data.

**Submission verification required:** re-check the final merged APK, merged manifest and all packaged SDK dependencies before making formal RuStore privacy/data-safety declarations. The current diagnostics integration is on open PR #95 and is not merged. Store questionnaire answers must reflect the final merged binary, not this draft.

## Assets and owner actions still pending

- App icon / logo: intentionally not generated; owner asked to defer logo work.
- Store screenshots: not prepared.
- Final metadata and category: owner review pending.
- Final signed APK: generate from the merged P0 branch after CI passes, then owner downloads and uploads it.
- RuStore upload and publication: owner action pending.
- Do not change version name or version code until the owner confirms both upload and publication.
