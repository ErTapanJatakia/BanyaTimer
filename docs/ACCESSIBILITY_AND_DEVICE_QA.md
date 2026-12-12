# Accessibility and Device QA Checklist

This checklist distinguishes implemented safeguards and automated checks from acceptance that requires a physical Android device. No physical-device, TalkBack, or contrast acceptance is implied by the code changes alone.

## Implemented layout and accessibility safeguards

- Main content uses a readable centered width on large displays and remains full-width on compact phones.
- Intermediate-width devices use a consistent gutter; large-screen content is capped at 760dp.
- Primary action rows distribute controls evenly so long English/Russian labels can wrap rather than force fixed-width overflow.
- Buttons and numeric inputs use a 52dp minimum height.
- Controls expose descriptive content descriptions; section headings are marked semantically on Android 9 and newer.
- Timer countdown does not announce every second; status updates use a polite accessibility live region.
- Android font scaling remains system-controlled.

## Automated coverage

- `AdaptiveLayoutPolicyTest` verifies compact-phone width, wide-phone gutters, tablet width cap, minimum usable width, action-target height and invalid width rejection.
- `ThemeContrastPolicyTest` verifies WCAG contrast ratios for primary text, secondary text and large-text accents across light, dark and forest themes. The forest accent is intentionally darkened to meet the 3:1 large-text threshold; primary and secondary text are checked against the 4.5:1 normal-text threshold.

## Required physical acceptance (BT-071 / BT-072)

- [ ] Compact phone portrait: all primary controls visible and tappable; no horizontal clipping.
- [ ] Phone landscape: timer, controls and scrolling remain usable.
- [ ] Tablet portrait and landscape: centered readable content; no stretched text or clipped buttons.
- [ ] English and Russian: long labels wrap without overlap or truncation.
- [ ] Android display/font scaling at default, 1.3x and largest available setting.
- [ ] TalkBack: logical focus order, meaningful labels, heading navigation and announced status changes.
- [ ] Countdown does not generate noisy per-second spoken announcements.
- [ ] Contrast and focus visibility checked in both light and dark themes.
- [ ] Home-screen widget and Quick Settings tile checked with TalkBack and large display scaling.
- [ ] Timer remains operable when the on-screen keyboard is open.

Record device model, Android version, display size/font scale, language, result and reproducible defects before marking BT-071/BT-072 accepted.
