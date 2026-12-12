# BanyaTimer Accessibility Statement

**App:** BanyaTimer for Android  
**Version:** 1.0.0 (version code 1)  
**Standard:** Web Content Accessibility Guidelines (WCAG) 2.2, Level AA  
**Statement date:** 12 December 2026

## Conformance status

BanyaTimer is being improved toward WCAG 2.2 Level AA. Full conformance has **not yet been established** through an independent audit or completed physical-device and assistive-technology testing. The app should therefore be regarded as **partially conformant** while the outstanding checks listed below remain open.

WCAG is a web-content standard. Its principles and applicable success criteria are used here as the target for evaluating the native Android user interface; this statement does not claim certification or formal legal compliance.

## Accessibility features

The current V1 interface provides four primary destinations—Home, History, Environment and Settings—with persistent bottom navigation. Each destination has its own scrollable content area. The timer and locally stored session data remain available across navigation.

The app also provides:
- Primary buttons and numeric inputs with a minimum target height of approximately 52 dp.
- Android system font scaling without an app-imposed maximum.
- Responsive content widths and wrapped action rows for different screen sizes.
- Descriptive labels for controls and semantic section headings on supported Android versions.
- A polite accessibility status region; the countdown does not announce every second.
- Automated contrast regression tests for primary text, secondary text and accent colours in the built-in light, dark and forest themes.
- English and Russian interface text.

## Known limitations and outstanding evaluation

The following acceptance checks are not yet complete and must not be represented as passed:
- TalkBack navigation order, heading navigation, control labels and status announcements on physical devices.
- Keyboard and switch-access traversal, including visible focus.
- Large system text, landscape orientation, phone/tablet layouts and long Russian labels.
- Contrast and focus visibility review on actual displays across all built-in themes.
- Accessibility of the home-screen widget and Quick Settings tile.
- End-to-end reading of the privacy and accessibility documents with TalkBack and large text.

Automated tests are useful regression checks but do not replace manual testing with assistive technology. Some Android system surfaces and behaviours vary by OS version and device manufacturer.

## Feedback and contact

If you encounter an accessibility barrier, please report the device model, Android version, selected language, feature involved and steps to reproduce it through the contact channel published with the official BanyaTimer app listing. Reports will be used to prioritise fixes.

## Technical documentation

The engineering checklist, WCAG evaluation map and outstanding device acceptance tasks are maintained in [ACCESSIBILITY_AND_DEVICE_QA.md](ACCESSIBILITY_AND_DEVICE_QA.md).

---

This statement describes the known capabilities and limitations of BanyaTimer 1.0.0 as of 12 December 2026. It is not a WCAG conformance certificate.
