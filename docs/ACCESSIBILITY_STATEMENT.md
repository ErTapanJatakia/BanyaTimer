# BanyaTimer Accessibility Statement

**App:** BanyaTimer for Android  
**Version:** 1.0.0 (version code 1)  
**Standard:** Web Content Accessibility Guidelines (WCAG) 2.2, Level AA  
**Statement date:** 13 December 2026

## Conformance status

The app owner is conducting a self-assessment against WCAG 2.2 Level AA, using the applicable criteria for the native Android interface. The evaluation and supporting evidence are still in progress. A conformance claim will be made only after the app owner completes and records the assessment across applicable criteria and supported Android/device configurations. Until then, this statement does not claim conformance or certification.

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

## Known limitations and outstanding evaluation

The following acceptance checks are not yet complete and must not be represented as passed:
- TalkBack navigation order, accessibility pane announcements, heading navigation, text-field hints, selection state, control labels and status announcements on physical devices.
- Keyboard and switch-access traversal, including visible focus.
- Large system text, landscape orientation, phone/tablet layouts and long Russian labels.
- Contrast and focus visibility review on actual displays across all built-in themes.
- Accessibility of the home-screen widget and Quick Settings tile.
- End-to-end reading of the privacy and accessibility documents with TalkBack and large text.

Automated tests are useful regression checks but do not replace manual testing with assistive technology. Some Android system surfaces and behaviours vary by OS version and device manufacturer.

## Feedback and contact

If you encounter an accessibility barrier, please report the device model, Android version, selected language, feature involved and steps to reproduce it through the contact channel published with the official BanyaTimer app listing. Reports will be used to prioritise fixes.

## Technical documentation

The engineering checklist, WCAG evaluation map and outstanding device acceptance tasks are maintained in [ACCESSIBILITY_AND_DEVICE_QA.md](ACCESSIBILITY_AND_DEVICE_QA.md) and the [criterion-level WCAG 2.2 A/AA evidence matrix](WCAG22_AA_EVIDENCE_MATRIX.md).

---

This statement describes the known capabilities and limitations of BanyaTimer 1.0.0 as of 13 December 2026. It is not a WCAG conformance certificate.


## Русская версия

# Заявление о доступности BanyaTimer

**Приложение:** BanyaTimer для Android  
**Версия:** 1.0.0 (код версии 1)  
**Стандарт:** Руководство по доступности веб-контента (WCAG) 2.2, уровень AA  
**Дата заявления:** 13 декабря 2026 г.

### Статус соответствия

BanyaTimer совершенствуется с учётом требований WCAG 2.2 уровня AA. Полное соответствие пока **не подтверждено** независимым аудитом, завершённым тестированием на физических устройствах и проверкой вспомогательных технологий. До завершения перечисленных проверок приложение следует считать **частично соответствующим требованиям**.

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
- Автоматические тесты проверяют контрастность основного, вторичного текста и акцентных цветов встроенных тем.
- Автоматические регрессионные тесты контрастности основного и вторичного текста и акцентных цветов светлой, тёмной и лесной тем.
- Интерфейс на английском и русском языках.

### Известные ограничения и незавершённые проверки

Пока не завершены и не должны считаться пройденными:
- Проверка TalkBack: порядок навигации, заголовки, подписи элементов и объявления статуса на физических устройствах.
- Навигация с клавиатуры и переключателей, включая видимость фокуса.
- Крупный системный шрифт, альбомная ориентация, телефоны/планшеты и длинные русские подписи.
- Проверка контрастности и видимости фокуса на реальных экранах во всех встроенных темах.
- Доступность виджета главного экрана и плитки быстрых настроек.
- Чтение документов о конфиденциальности и доступности с TalkBack и крупным шрифтом.

Автоматические тесты помогают предотвращать регрессии, но не заменяют ручную проверку со вспомогательными технологиями. Некоторые системные интерфейсы Android и их поведение зависят от версии ОС и производителя устройства.

### Обратная связь

Если вы обнаружили барьер доступности, сообщите модель устройства, версию Android, выбранный язык, используемую функцию и шаги воспроизведения через контактный канал, опубликованный в официальной карточке приложения. Эти сведения помогут определить приоритет исправлений.

Это заявление описывает известные возможности и ограничения BanyaTimer 1.0.0 по состоянию на 13 декабря 2026 г. Оно не является сертификатом соответствия WCAG.
