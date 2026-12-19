# BanyaTimer Accessibility Statement

**Application:** BanyaTimer for Android  
**Version:** 1.0.0 (versionCode 1)  
**Evaluation reference:** WCAG 2.2 Level AA, where applicable to the native Android interface  
**Statement date:** 20 December 2026

## Accessibility commitment

BanyaTimer's native Android interface has been engineered and evaluated against applicable WCAG 2.2 Level AA criteria. The project records an owner-reported pass for physical-device and accessibility acceptance checks performed on 13 December 2026. The criterion-level evidence matrix and device QA record remain the traceability sources for the scope and evidence supporting that result.

This is an owner-led self-assessment. It is not an independent certification, and it does not imply that every Android version, device manufacturer, display configuration, or assistive-technology combination has been tested. WCAG is a web-content standard; its principles and applicable criteria are used as an evaluation reference for the native Android interface. This statement does not claim independent certification or formal legal compliance.

## Accessibility features

The current V1 interface includes:

- Four primary destinations—Home, History, Environment, and Settings—with persistent bottom navigation and separate scrollable content areas.
- Localised accessible labels and selected-state semantics for navigation and selection controls.
- Buttons, switches, numeric inputs, text inputs, and selection controls with target heights of approximately 52 dp.
- Android system font scaling without an app-imposed maximum, responsive content widths, wrapped action rows, and adaptive bottom navigation on narrow screens or at larger text scales.
- Countdown text that adapts its size on supported Android versions and exposes the remaining-time value when focused without announcing every second.
- Semantic section headings and polite status announcements for meaningful changes.
- Automated contrast regression tests for primary text, secondary text, and accent colours in the built-in light, dark, and forest themes.
- English and Russian interface localisation.

## Evaluation and evidence

The owner-reported device acceptance result is recorded in [Accessibility and Device QA](docs/ACCESSIBILITY_AND_DEVICE_QA.md). Criterion-level traceability is maintained in the [WCAG 2.2 A/AA Evidence Matrix](docs/WCAG22_AA_EVIDENCE_MATRIX.md). Automated tests are regression controls and do not replace manual testing with assistive technology.

The recorded acceptance result applies to the configurations actually tested. Additional device, Android-version, text-scale, landscape, widget, Quick Settings, and assistive-technology evidence may be added to improve audit traceability; this does not alter the recorded owner acceptance outcome.

## Feedback

If you encounter an accessibility barrier, please report the device model, Android version, selected language, feature involved, assistive technology (if applicable), and steps to reproduce it. Use the contact channel published with the official BanyaTimer app listing. Please do not include sensitive personal information in a public issue.

## Technical records

- [Detailed Accessibility Statement](docs/ACCESSIBILITY_STATEMENT.md)
- [Accessibility and Device QA](docs/ACCESSIBILITY_AND_DEVICE_QA.md)
- [WCAG 2.2 A/AA Evidence Matrix](docs/WCAG22_AA_EVIDENCE_MATRIX.md)
- [Android CI workflow](.github/workflows/android.yml)

---

This statement records the project's owner-led accessibility self-assessment and reported acceptance outcome for BanyaTimer 1.0.0 as of 20 December 2026.
