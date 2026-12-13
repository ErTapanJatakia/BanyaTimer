# Accessibility Engineering and Device QA

**App:** BanyaTimer for Android  
**Version:** 1.0.0 (version code 1)  
**Target standard:** WCAG 2.2 Level AA, applied as an accessibility design and evaluation target for the native Android interface  
**Last reviewed:** 13 December 2026  
**Full criterion-level matrix:** [WCAG22_AA_EVIDENCE_MATRIX.md](WCAG22_AA_EVIDENCE_MATRIX.md)

## Status and scope

BanyaTimer's engineering safeguards and automated tests are in place. On 13 December 2026, the owner reported that the physical-device and accessibility checks performed from their end passed. The owner-reported result is recorded in the feature register. The detailed device/configuration matrix and criterion-level pass/N/A evidence still need to be entered below and in the WCAG evidence matrix; this document therefore does not independently assert that every supported device configuration or every criterion has been verified.

The current V1 interface is organised into four primary destinations: Home, History, Environment, and Settings. The bottom navigation remains available while moving between these destinations. The timer state and local records remain owned by the existing activity/session store; navigation changes the visible content and does not create a separate timer or database.

## Implemented safeguards

- Four persistent bottom-navigation destinations replace the single long scrolling screen.
- Each destination has its own scrollable content area; the shared status area and navigation remain available.
- Buttons, switches, numeric/free-form text inputs and selection controls use a minimum target height of approximately 52 dp, sourced from the shared adaptive target-size policy.
- Android system font scaling remains enabled; the app does not force a fixed system font scale.
- Responsive content width is capped on large displays, with intermediate-width gutters and wrapped action rows. Bottom navigation reflows to two rows on narrow screens or when the system font scale is 1.5x or larger; the countdown auto-sizes on Android 8.0+.
- Text fields expose localized hints and persistent accessible names, including after text has been entered; spinners and navigation controls expose localized labels and selected state. The current navigation destination also exposes a localized state description on Android 11+.
- Each navigation destination has a named accessibility pane on Android 9+; the app title and section headings are exposed semantically on supported Android versions.
- When focused, the countdown exposes its current remaining-time value in the selected app language. It is not a live region and does not announce every second. Status, calendar results, sequence draft/preview and statistics use polite accessibility live regions; search completion is announced through the shared status region without reading the entire history list.
- Selected navigation is distinguished by bold text as well as colour and spoken selected/current-section state.
- Built-in light, dark and forest theme text/accent contrast is covered by automated policy tests.

## WCAG 2.2 AA evaluation map

| WCAG area | Native-app implementation / evaluation |
|---|---|
| 1.1 Text alternatives | Logo and non-text controls have meaningful descriptions where needed; verify decorative imagery is not redundantly announced. |
| 1.3 Adaptable | Semantic section headings, named accessibility panes, logical content grouping and four named navigation destinations; verify TalkBack reading order. |
| 1.4 Distinguishable | Automated contrast tests cover primary/secondary text and accent use in built-in themes; manual contrast and non-colour-only state checks remain. |
| 2.1 Keyboard accessible | Android focus navigation and external keyboard operation require physical acceptance. |
| 2.2 Enough time | Timer is user-controlled and phase status remains visible; evaluate whether any time-dependent task or alert creates an accessibility barrier. |
| 2.4 Navigable | Persistent named bottom navigation, selected/current-section state, accessibility pane titles and semantic headings; test focus order, destination names and focus visibility. |
| 2.5 Input modalities | Buttons, switches, text inputs, spinners and navigation controls use approximately 52 dp minimum height; test target spacing and keyboard/switch operation on devices. |
| 3.1 Readable | English/Russian strings and user-controlled system font scaling; verify large text and long Russian labels. |
| 3.2 Predictable | Navigation destinations and controls should retain consistent placement and behaviour; verify after theme/language changes. |
| 3.3 Input assistance | Numeric fields provide descriptive hints and validation feedback; verify errors are understandable and discoverable with TalkBack. |
| 4.1 Compatible | Native Android controls and accessibility semantics are used; verify with TalkBack and supported Android versions. |

## Automated coverage

- AdaptiveLayoutPolicyTest checks compact-phone width, wide-phone gutters, tablet width cap, minimum usable width, action-target height and invalid width rejection.
- ThemeContrastPolicyTest checks WCAG contrast ratios for primary and secondary text, plus accents used at normal and large text sizes, across light, dark and forest themes.
- AccessibilitySemanticsPolicyTest verifies selected-destination announcements in English and Russian, including the unselected state, and localized countdown values on focus.
- The Android CI workflow runs the JVM regression suite and Android build. Passing CI does not establish assistive-technology conformance.

## Owner-reported acceptance update — 13 December 2026

The owner reports that all physical-device and accessibility tests performed from their end passed. This is recorded as a successful owner-reported test outcome. The exact device models, Android versions, display scales, languages, themes, assistive-technology versions and criterion-level results were not included in that confirmation, so the checklist below remains available to capture the detailed evidence without inventing test coverage. Complete the matrix before publishing a criterion-by-criterion conformance claim.

## Physical acceptance evidence record (BT-071 / BT-072)

- [ ] Compact phone portrait: all primary controls visible and tappable; no horizontal clipping.
- [ ] Phone landscape: timer, controls, page navigation and scrolling remain usable.
- [ ] Tablet portrait and landscape: centered readable content; no stretched text or clipped controls.
- [ ] English and Russian: long labels wrap without overlap or truncation.
- [ ] Android display/font scaling at default, 1.3x and largest available setting; confirm the 2x2 navigation reflow and countdown auto-sizing preserve all labels and digits.
- [ ] TalkBack: logical focus order, meaningful labels, navigation destination announcements, heading navigation and status updates.
- [ ] Keyboard/switch access: focus traversal, activation and visible focus indication.
- [ ] TalkBack announces the current countdown value when the timer receives focus, without generating noisy per-second spoken announcements.
- [ ] Populated text fields retain a meaningful accessible name after their hint is no longer displayed.
- [ ] Selected navigation is distinguishable without colour and its selected/current state is announced.
- [ ] Contrast and focus visibility checked in light, dark and forest themes.
- [ ] Home-screen widget and Quick Settings tile checked with TalkBack and large display scaling.
- [ ] Timer remains operable when the on-screen keyboard is open.
- [ ] Privacy and accessibility documents can be opened and read with TalkBack and large text.

Use the full [WCAG 2.2 A/AA evidence matrix](WCAG22_AA_EVIDENCE_MATRIX.md) to review all 55 Level A/AA criteria and record each criterion's applicability and evidence. Record device model, Android version, display size/font scale, language, theme, assistive technology/version, result and reproducible defects before marking BT-071/BT-072 accepted.
