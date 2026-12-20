# BanyaTimer tablet compatibility and QA matrix

## Compatibility target

BanyaTimer is designed to remain usable on Android phones and Android tablets across portrait, landscape, rotation, and resizable/multi-window use. Tablet classification follows the Android smallest-width convention (600 dp and above); layouts use the current app-window width so split-screen and freeform windows do not force content wider than the available viewport.

## Representative device classes

| Device class | Representative display class | Expected layout behaviour |
|---|---:|---|
| Compact 7–8 inch tablet | 600–800 dp smallest width | Tablet gutters, readable capped content, scrollable pages |
| Mainstream 9–11 inch tablet | 800–960 dp smallest width | Centred content, wide navigation, readable line length |
| Large 12–13 inch tablet | 960 dp and above | Centred content capped at 760 dp; no uncontrolled line length |
| Landscape tablet | Window width varies by device | Recomputed width and navigation after configuration change |
| Split-screen / freeform tablet | Narrow or changing app window | Content width constrained to actual window; no forced 280 dp overflow |
| Foldable / large phone | Window and smallest-width vary | Layout follows Android-reported window metrics rather than model name |


## Representative pixel-resolution coverage

The following are representative Android tablet resolution classes, not hard-coded layout targets. Each should be checked in both native landscape and portrait orientation; actual available dp width depends on display density, system display scaling, taskbar and window mode.

| Resolution class (pixels) | Typical device segment | Validation focus |
|---|---|---|
| 1280 × 800 | Entry/compact 7–8 inch tablets | Minimum-width layout, scroll, touch target spacing |
| 1920 × 1200 | Mainstream 10–11 inch tablets | Centred content, navigation spacing, Russian labels |
| 2000 × 1200 | Mainstream 10–11 inch high-density tablets | Density-independent sizing and portrait reflow |
| 2560 × 1600 | Premium 11–12 inch tablets | Content max-width, whitespace and readable line length |
| 2880 × 1800 and higher | Large premium 12–13 inch tablets | Window resizing, content cap and multi-window behaviour |

Representative device families for eventual hands-on coverage include Samsung Galaxy Tab A and Tab S, Lenovo Tab M and P, Xiaomi/Redmi Pad, and OnePlus Pad. Compatibility is based on Android-reported configuration and density-independent sizing, not a model-name allowlist.

## UI and interaction checks

- Home timer, phase controls, round controls and large countdown remain reachable.
- History, calendar, statistics, environment journal and settings remain vertically scrollable.
- Navigation adapts to available width and large font scale.
- Dialogs and launch overlays remain centred and bounded by the available display.
- System bars, display cutouts and gesture areas retain safe insets.
- English and Russian text remain visible at supported system font scales.
- Touch targets retain a minimum height of 52 dp.
- Rotation and window resizing rebuild the screen while preserving active timer state and selected page.
- Bluetooth, notifications, reboot recovery, local database and offline operation are unaffected by display-size changes.

## Automated coverage

AdaptiveLayoutPolicyTest covers common tablet smallest-width breakpoints (600, 640, 720, 800 and 960 dp), phone/foldable boundaries, readable maximum content width, landscape/split-window narrow widths, navigation breakpoints and touch-target sizing.

## Validation boundary

The automated unit tests and Android build verify responsive sizing policy and manifest declarations. They do not constitute hands-on testing on every commercial tablet model. Final device acceptance should include at least one compact tablet, one mainstream 10–11 inch tablet and one large tablet, in portrait and landscape, using real hardware or representative Android emulator profiles.
