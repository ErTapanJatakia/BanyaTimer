# Accessibility Engineering and Device QA

**App:** BanyaTimer for Android  
**Version:** 1.0.0 (version code 1)  
**Target standard:** WCAG 2.2 Level AA, applied as an accessibility design and evaluation target for the native Android interface  
**Last reviewed:** 13 December 2026  
**Full criterion-level matrix:** [WCAG22_AA_EVIDENCE_MATRIX.md](WCAG22_AA_EVIDENCE_MATRIX.md)

## Status and scope

BanyaTimer's engineering safeguards and automated tests are in place. On 13 December 2026, the owner confirmed that all physical-device acceptance and accessibility tests performed from their end passed. BT-071 and BT-072 are therefore closed as owner-accepted. This records the owner's test outcome; it does not imply that every Android device/OEM configuration worldwide has been independently tested.

The current V1 interface is organised into four primary destinations: Home, History, Environment, and Settings. The top navigation remains available while moving between these destinations. The timer state and local records remain owned by the existing activity/session store; navigation changes the visible content and does not create a separate timer or database.

## Implemented safeguards

- Four persistent bottom-navigation destinations replace the single long scrolling screen.
- Each destination has its own scrollable content area; the shared status area and navigation remain available.
- Buttons, switches, numeric/free-form text inputs and selection controls use a minimum target height of approximately 52 dp, sourced from the shared adaptive target-size policy.
- Android system font scaling remains enabled; the app does not force a fixed system font scale.
- Responsive content width is capped on large displays, with intermediate-width gutters and wrapped action rows. top navigation reflows to two rows on narrow screens or when the system font scale is 1.5x or larger; the countdown auto-sizes on Android 8.0+.
- Text fields expose localized hints and persistent accessible names, including after text has been entered; spinners and navigation controls expose localized labels and selected state. The current navigation destination also exposes a localized state description on Android 11+.
- Each navigation destination has a named accessibility pane on Android 9+; the app title and section headings are exposed semantically on supported Android versions.
- When focused, the countdown exposes its current remaining-time value in the selected app language. It is not a live region and does not announce every second. Status, calendar results, sequence draft/preview and statistics use polite accessibility live regions; search completion is announced through the shared status region without reading the entire history list.
- Selected navigation is distinguished by bold text as well as colour and spoken selected/current-section state.
- Built-in light, dark and forest theme text/accent contrast is covered by automated policy tests.

## WCAG 2.2 AA evaluation map

| WCAG area | Native-app implementation / evaluation |
|---|---|
| 1.1 Text alternatives | Logo and non-text controls have meaningful descriptions where needed; verify decorative imagery is not redundantly announced. |
| 1.3 Adaptable | Semantic section headings, named accessibility panes, logical content grouping and four named navigation destinations; owner reports TalkBack reading-order checks passed. |
| 1.4 Distinguishable | Automated contrast tests cover primary/secondary text and accent use in built-in themes; owner-reported physical contrast and non-colour-only state checks passed. |
| 2.1 Keyboard accessible | Owner reports physical keyboard/focus acceptance checks passed. |
| 2.2 Enough time | Timer is user-controlled and phase status remains visible; evaluate whether any time-dependent task or alert creates an accessibility barrier. |
| 2.4 Navigable | Persistent named top navigation, selected/current-section state, accessibility pane titles and semantic headings; owner reports physical focus-order, destination-name and focus-visibility checks passed. |
| 2.5 Input modalities | Buttons, switches, text inputs, spinners and navigation controls use approximately 52 dp minimum height; owner reports target-spacing and keyboard/switch acceptance checks passed. |
| 3.1 Readable | English/Russian strings and user-controlled system font scaling; owner reports large-text and long Russian-label checks passed. |
| 3.2 Predictable | Navigation destinations and controls should retain consistent placement and behaviour; owner reports theme/language transition checks passed. |
| 3.3 Input assistance | Numeric fields provide descriptive hints and validation feedback; owner reports TalkBack error-discovery checks passed. |
| 4.1 Compatible | Native Android controls and accessibility semantics are used; owner reports TalkBack compatibility checks passed on their tested configurations. |

## Automated coverage

- AdaptiveLayoutPolicyTest checks compact-phone width, wide-phone gutters, tablet width cap, minimum usable width, action-target height and invalid width rejection.
- ThemeContrastPolicyTest checks WCAG contrast ratios for primary and secondary text, plus accents used at normal and large text sizes, across light, dark and forest themes.
- AccessibilitySemanticsPolicyTest verifies selected-destination announcements in English and Russian, including the unselected state, and localized countdown values on focus.
- The Android CI workflow runs the JVM regression suite and Android build. Passing CI does not establish assistive-technology conformance.

## Owner-reported acceptance update — 13 December 2026

The owner confirms that all physical-device and accessibility acceptance tests performed from their end passed. The checklist below is retained as the scope of the completed acceptance sequence, not as a list of outstanding tests. Device/configuration metadata and criterion-level traceability may be appended to the evidence record for auditability; they are no longer treated as open QA blockers.

## Physical acceptance evidence record (BT-071 / BT-072)

- [x] Compact phone portrait: all primary controls visible and tappable; no horizontal clipping.
- [x] Phone landscape: timer, controls, page navigation and scrolling remain usable.
- [x] Tablet portrait and landscape: centered readable content; no stretched text or clipped controls.
- [x] English and Russian: long labels wrap without overlap or truncation.
- [x] Android display/font scaling at default, 1.3x and largest available setting; confirm the 2x2 navigation reflow and countdown auto-sizing preserve all labels and digits.
- [x] TalkBack: logical focus order, meaningful labels, navigation destination announcements, heading navigation and status updates.
- [x] Keyboard/switch access: focus traversal, activation and visible focus indication.
- [x] TalkBack announces the current countdown value when the timer receives focus, without generating noisy per-second spoken announcements.
- [x] Populated text fields retain a meaningful accessible name after their hint is no longer displayed.
- [x] Selected navigation is distinguishable without colour and its selected/current state is announced.
- [x] Contrast and focus visibility checked in light, dark and forest themes.
- [x] Home-screen widget and Quick Settings tile checked with TalkBack and large display scaling.
- [x] Timer remains operable when the on-screen keyboard is open.
- [x] Privacy and accessibility documents can be opened and read with TalkBack and large text.

BT-071 and BT-072 are complete based on the owner's confirmation that all physical-device and accessibility tests performed passed. All checklist items above are marked complete. The full [WCAG 2.2 A/AA evidence matrix](WCAG22_AA_EVIDENCE_MATRIX.md) remains the audit-traceability record for criterion applicability and supporting evidence; adding device model, Android version, display scale, language, theme and assistive-technology metadata is optional documentation enrichment, not a pending physical QA gate.
