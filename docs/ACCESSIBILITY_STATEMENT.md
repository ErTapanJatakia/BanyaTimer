# BanyaTimer Accessibility Statement

**App:** BanyaTimer for Android  
**Version:** 1.0.0 (version code 1)  
**Standard:** Web Content Accessibility Guidelines (WCAG) 2.2, Level AA  
**Statement date:** 20 December 2026

## Self-assessment and acceptance status

BanyaTimer's native Android interface has been engineered and evaluated against applicable WCAG 2.2 Level AA criteria. The owner reported that the physical-device and accessibility acceptance checks performed on 13 December 2026 passed; the engineering QA record marks BT-071 and BT-072 complete on that basis. The criterion-level evidence matrix remains the audit-traceability record for applicability, implementation evidence and remaining evidence enrichment. This is an owner-led self-assessment, not an independent certification or a claim that every Android/OEM configuration has been tested.

WCAG is a web-content standard. Its principles and applicable success criteria are used here as the target for evaluating the native Android user interface; this statement does not claim certification or formal legal compliance.

## Accessibility features

The current V1 interface provides four primary destinations—Home, History, Environment and Settings—with persistent bottom navigation. Each destination has its own scrollable content area. The timer and locally stored session data remain available across navigation.

The app also provides:
- Buttons, switches, numeric and free-form text inputs, and selection controls use a minimum target height of approximately 52 dp.
- Text inputs use descriptive localized hints and retain accessible names after entry; selection controls and navigation destinations expose localized labels and selected state.
- Each primary destination has an accessibility pane title on supported Android versions; the current navigation destination exposes selected/current-section state.
- Android system font scaling without an app-imposed maximum, responsive content widths, wrapped action rows, and two-row bottom navigation on narrow screens or at large font scales.
- The countdown text auto-sizes on Android 8.0+ to reduce clipping at larger text settings; when focused, it exposes the current remaining-time value in the selected app language without announcing every second.
- Semantic section headings on supported Android versions.
- Polite accessibility live regions announce meaningful changes to status, calendar results, custom-sequence previews and statistics. Search completion is announced through the shared status region without reading the entire history list; the countdown does not announce every second.
- Automated contrast regression tests for primary text, secondary text and accent colours in the built-in light, dark and forest themes.
- English and Russian interface text.

## Continuing evidence and scope

The owner-reported acceptance sequence is recorded as passed in `ACCESSIBILITY_AND_DEVICE_QA.md`. The criterion-level matrix remains the detailed traceability record. Its remaining prompts identify evidence that can be enriched or rechecked across additional configurations; they do not override the recorded owner acceptance result:
- Device and Android-version metadata can be attached to the applicable TalkBack, keyboard and switch-access criteria.
- Large-text, landscape, phone/tablet and long-Russian-label results can be retained with configuration details.
- Contrast and focus-visibility evidence can be supplemented with display/theme-specific records.
- Widget and Quick Settings tile checks can be documented alongside the tested assistive-technology configuration.
- Privacy and accessibility document reading checks can be recorded with the tested text scale and assistive technology.

Automated tests are useful regression checks and do not replace manual testing with assistive technology. The owner-reported acceptance result applies to the configurations actually tested; Android system surfaces and behaviours can vary by OS version and device manufacturer. The criterion-level matrix must be used for any formal WCAG 2.2 AA conformance determination.

## Feedback and contact

If you encounter an accessibility barrier, please report the device model, Android version, selected language, feature involved and steps to reproduce it through the contact channel published with the official BanyaTimer app listing. Reports will be used to prioritise fixes.

## Technical documentation

The engineering checklist, WCAG evaluation map and outstanding device acceptance tasks are maintained in [ACCESSIBILITY_AND_DEVICE_QA.md](ACCESSIBILITY_AND_DEVICE_QA.md) and the [criterion-level WCAG 2.2 A/AA evidence matrix](WCAG22_AA_EVIDENCE_MATRIX.md).

---

This statement records the owner-led accessibility self-assessment and reported acceptance outcome for BanyaTimer 1.0.0 as of 20 December 2026. It is not an independent WCAG conformance certificate.


## Русская версия

# Заявление о доступности BanyaTimer

**Приложение:** BanyaTimer для Android  
**Версия:** 1.0.0 (код версии 1)  
**Стандарт:** Руководство по доступности веб-контента (WCAG) 2.2, уровень AA  
**Дата заявления:** 20 декабря 2026 г.

### Самооценка и результат приёмки

Интерфейс BanyaTimer для Android разработан и оценивается с учётом применимых критериев WCAG 2.2 уровня AA. Владелец сообщил, что проведённые 13 декабря 2026 года проверки доступности и приёмочные испытания на физических устройствах завершились успешно; в инженерной документации BT-071 и BT-072 отмечены как выполненные. Матрица критериев WCAG остаётся основным документом для отслеживания применимости критериев и подтверждающих материалов. Это самооценка владельца, а не независимая сертификация и не утверждение о проверке всех устройств и версий Android.

WCAG разработан для веб-контента. Его принципы и применимые критерии используются здесь как ориентир для оценки собственного интерфейса Android. Это заявление не является сертификатом соответствия или утверждением о формальном юридическом соответствии.

### Функции доступности

В версии 1.0.0 предусмотрены четыре основных раздела — Главная, История, Условия и Настройки — с постоянной нижней навигацией. Каждый раздел имеет собственную прокручиваемую область. Состояние таймера и локальные записи сохраняются при переходе между разделами.

Также предусмотрены:
- Кнопки, переключатели, числовые и текстовые поля, а также списки выбора имеют минимальную высоту около 52 dp.
- Текстовые поля используют локализованные подсказки и сохраняют доступные имена после ввода; списки выбора и навигация имеют понятные подписи и объявляют выбранное состояние.
- Основные разделы имеют названия областей доступности на поддерживаемых версиях Android; заголовки размечаются семантически.
- Системное масштабирование шрифта Android не ограничивается приложением; ширина содержимого адаптируется, строки действий переносятся, а нижняя навигация переходит в два ряда на узких экранах или при крупном шрифте.
- На Android 8.0 и новее размер цифр таймера автоматически подстраивается, чтобы уменьшить риск обрезки; при получении фокуса таймер сообщает текущее оставшееся время на выбранном языке без объявления каждую секунду.
- Изменения статуса, календаря, предварительного просмотра последовательности и статистики объявляются вежливо. Завершение поиска сообщается без чтения всего списка истории; обратный отсчёт не объявляется каждую секунду и сообщает текущее значение при получении фокуса.
- Автоматические регрессионные тесты проверяют контрастность основного, вторичного текста и акцентных цветов светлой, тёмной и лесной тем.
- Интерфейс на английском и русском языках.

### Дополнительная фиксация доказательств

Результат проведённой владельцем приёмки зафиксирован как успешный в `ACCESSIBILITY_AND_DEVICE_QA.md`. Матрица критериев остаётся подробным документом для отслеживания подтверждений. Дополнительная фиксация параметров конфигурации может повысить аудируемость и не отменяет уже записанный результат приёмки:
- Модель устройства и версия Android для проверок TalkBack, клавиатуры и переключателей.
- Масштаб текста, ориентация экрана, тип устройства и длинные русские подписи.
- Тема, контрастность и видимость фокуса на проверенных дисплеях.
- Версия вспомогательной технологии для виджета и плитки быстрых настроек.
- Масштаб текста и используемая вспомогательная технология при чтении документов о конфиденциальности и доступности.

Автоматические тесты помогают предотвращать регрессии, но не заменяют ручную проверку со вспомогательными технологиями. Некоторые системные интерфейсы Android и их поведение зависят от версии ОС и производителя устройства.

### Обратная связь

Если вы обнаружили барьер доступности, сообщите модель устройства, версию Android, выбранный язык, используемую функцию и шаги воспроизведения через контактный канал, опубликованный в официальной карточке приложения. Эти сведения помогут определить приоритет исправлений.

Это заявление фиксирует самооценку доступности и сообщённый владельцем результат приёмки BanyaTimer 1.0.0 по состоянию на 20 декабря 2026 г. Оно не является независимым сертификатом соответствия WCAG.
