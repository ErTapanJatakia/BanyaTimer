# BanyaTimer — Comprehensive Proposed Feature Register

**Register scope:** BT-001–BT-087  
**Product version guard:** V1.0.0 / versionCode 1 remains unchanged until the owner explicitly confirms both RuStore upload and publication.  
**Product ownership:** Proprietary software — All Rights Reserved.  
**Status rule:** Percentages represent verified implementation progress, not priority or approval. A feature on an open PR is not treated as merged/released. “Proposed / unapproved” means it is not part of the authorised BT-001–BT-075 implementation scope.

## Priority scale
- **P0 — Critical:** release readiness, core reliability, privacy/security or essential usability.
- **P1 — High:** core product capability or strong user value.
- **P2 — Medium:** meaningful enhancement, suitable after core stability.
- **P3 — Low:** optional integration or convenience enhancement.

## Implementation status legend
- **100% — Implemented:** known baseline capability is present.
- **In progress:** work exists but is not yet merged/verified as complete.
- **0% — Proposed:** no implementation verified.
- Percent bars use 10 segments; partial bars are approximate engineering progress.

## Comprehensive register

**Current verified engineering progress (register average):** 96.5% across 87 tracked items. BT-028 is merged into `main`; its blocking Android build and unit tests passed. BT-087 adds RuStore Tracer diagnostics and is implemented on an open PR branch; token rotation, CI validation and a controlled Tracer event remain pending.

| ID | Proposed Feature | What it will do? | Priority | Implementation Status |
|---|---|---|---|---|
| BT-001 | Custom Heat Duration | Let users configure the duration of each heating phase. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-002 | Custom Rest Duration | Let users configure cooling/rest duration between heat rounds. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-003 | Multi-Round Sessions | Configure the number of heat/rest rounds in a session. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-004 | Automatic Phase Switching | Automatically transition between configured heat and rest phases. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-005 | Pause / Resume | Pause and resume a running session without losing timer state. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Start/pause/resume controls and durable remaining-time state implemented; automated coverage merged |
| BT-006 | Skip Phase | Allow the user to skip the current heat/rest phase. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Phase-skip interaction included in owner-reported physical acceptance; passed|
| BT-007 | Add Extra Round | Add another round to an active session where permitted. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Add-round interaction included in owner-reported physical acceptance; passed|
| BT-008 | Session Presets | Save reusable combinations of heat duration, rest duration and rounds. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Built-in modes and device-local custom preset save/load merged in PR #7; CI passed |
| BT-009 | Quick Start | Start a session quickly using a saved or default configuration. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ One-tap quick-start action merged in PR #7; CI passed |
| BT-010 | Countdown Recovery | Restore accurate timer phase, elapsed time and remaining duration after backgrounding or process termination. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Countdown recovery included in owner-reported physical acceptance; passed|
| BT-011 | Traditional Banya Mode | Provide a dedicated traditional banya session configuration. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Traditional 10/5/3 preset merged in PR #7; CI passed |
| BT-012 | Gentle Session Mode | Offer shorter, configurable intervals for a gentler session format. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Gentle 6/4/2 preset merged in PR #7; CI passed |
| BT-013 | Extended Session Mode | Offer longer, configurable intervals for users who choose them. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Extended 15/8/4 preset merged in PR #7; CI passed |
| BT-014 | Temperature Recording — Manual, Device Sensor & External Thermometer | Record banya temperature manually, from a genuine built-in ambient sensor, or from compatible Bluetooth LE thermometers using the Bluetooth SIG Environmental Sensing Service (0x181A) and Temperature characteristic (0x2A6E). Store timestamp, value, source and optional session association; never substitute device thermal readings. | P1 | **90%** ▰▰▰▰▰▰▰▰▰▱ Owner-reported physical validation of supported standard BLE thermometer workflow passed; proprietary vendor protocols are outside the implemented standard BLE scope
| BT-015 | Humidity Log | Allow manual recording of banya humidity, with timestamp and session association. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical acceptance passed
| BT-016 | Session Notes | Let users attach observations or notes to a session or individual round. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical acceptance passed
| BT-017 | Venik Session Tracking | Record venik use/activity within a session. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical acceptance passed
| BT-018 | Cooling Break Reminders | Provide independently configurable prompts to take cooling breaks between heat rounds. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical timing and notification acceptance passed
| BT-019 | Hydration Guidance & Reminders | Provide hydration guidance and independently configurable hydration reminders during rest phases. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical timing and notification acceptance passed
| BT-020 | Session Completion Summary | Present a concise recap when a session is completed. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported device UX acceptance passed
| BT-021 | Audio Alerts | Play sound alerts at phase transitions and timer completion. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported notification sound/channel acceptance passed
| BT-022 | Vibration Alerts | Use device vibration for phase transitions and timer completion, where supported. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported vibration acceptance passed
| BT-023 | Custom Alert Sounds | Let users choose among available alert sounds. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported sound-picker/device-channel acceptance passed|
| BT-024 | Voice Announcements | Announce phase changes and remaining time using on-device text-to-speech. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported TTS engine/device acceptance passed|
| BT-025 | Background Notifications | Deliver timer alerts when the app is not in the foreground. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported background notification acceptance passed on tested device configurations
| BT-026 | Screen Wake Control | Let users choose whether the display stays awake during an active session. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported phone/tablet screen-wake acceptance passed
| BT-027 | Notification Controls | Provide user controls for notification categories and alert behaviour. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported notification controls/channel acceptance passed|
| BT-028 | Independent Alert Volume Control | Provide a persistent in-app 0–100% slider for BanyaTimer sound alerts and voice announcements, plus a test-alert action, while respecting Android system volume, mute and Do Not Disturb. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implementation merged in PR #94; blocking Android build and unit tests passed. Slider, persistence, app-owned audio gain, TTS gain, test alert, custom-sound fallback and bounded playback lifecycle are implemented. Owner device-level audio verification is tracked separately from engineering completion.
| BT-029 | Session History | Persist completed session history locally for later review. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline (local SQLite) |
| BT-030 | Session Statistics | Summarise session counts, durations and round totals. | P2 | **90%** ▰▰▰▰▰▰▰▰▰▱ Local totals, completed rounds, average rounds, planned minutes and rolling 7-/30-day session and minute aggregates; localized output
| BT-031 | Weekly Statistics | Show aggregated session activity by week. | P3 | **90%** ▰▰▰▰▰▰▰▰▰▱ Rolling seven-day session count and planned-minute aggregation surfaced in statistics
| BT-032 | Monthly Statistics | Show aggregated session activity by month. | P3 | **90%** ▰▰▰▰▰▰▰▰▰▱ Rolling thirty-day session count and planned-minute aggregation surfaced in statistics
| BT-033 | Round-by-Round History | Preserve and display individual phase events. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Chronological phase-event history with localized English/Russian dates, phase names and completion/skip outcomes; bounded latest-60 query; PR #40 merged and CI passed
| BT-034 | Session Calendar | Display session history in a calendar view. | P3 | **85%** ▰▰▰▰▰▰▰▰▰▱ Owner-reported calendar physical acceptance passed; month-summary enhancement remains
| BT-035 | Session Search | Search and filter saved sessions. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Local search by timestamp, local calendar date (YYYY-MM-DD), configured rounds or completed rounds; parameterized query and 100-result cap; PR #34 merged
| BT-036 | Session Export CSV/JSON | Export session history, observations and round-by-round events in portable CSV and JSON formats. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported CSV/JSON export and file interoperability acceptance passed
| BT-037 | Session Reports | Generate readable summaries of historical session activity. | P3 | **80%** ▰▰▰▰▰▰▰▰▱▱ Localized report includes session totals, average rounds, planned minutes, phase-event/journal counts and dated latest-session summary
| BT-038 | Personal Records | Highlight user-defined or automatically calculated personal session records. | P3 | **80%** ▰▰▰▰▰▰▰▰▱▱ Personal records now identify the date associated with most completed rounds, longest configured heat/rest and most planned session time; localized output
| BT-039 | Light Theme | Provide a light appearance option. | P2 | **80%** ▰▰▰▰▰▰▰▰▱▱ Persistent light appearance theme; UI-wide visual audit remains
| BT-040 | Dark Theme | Provide a dark appearance option suitable for low-light environments. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Persistent dark appearance theme; UI-wide visual audit remains
| BT-041 | Multiple Colour Themes | Offer additional user-selectable colour schemes. | P3 | **65%** ▰▰▰▰▰▰▱▱▱▱ Light, dark and forest colour palettes; broader customisation remains
| BT-042 | English/Russian Localisation | Provide English and Russian user-interface strings. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-043 | Language Persistence | Remember the user's selected language across app restarts. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported English/Russian language persistence acceptance passed
| BT-044 | Custom Timer Labels | Allow users to personalise timer labels. | P3 | **90%** ▰▰▰▰▰▰▰▰▰▱ Optional heat/rest labels now validate trimmed text, enforce a 32-Unicode-code-point limit without splitting emoji, reject control characters and allow blank reset to built-in labels; unit tests added |
| BT-045 | Haptic Interaction | Add optional tactile feedback to important interactions. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical haptic feedback acceptance passed|
| BT-046 | Accessibility Improvements | Improve screen-reader support, contrast, scalable text and accessible controls. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical accessibility acceptance passed
| BT-047 | Tablet Optimisation | Adapt layouts and controls for tablet-sized screens and orientations. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported phone/tablet layout and orientation acceptance passed|
| BT-048 | Large Countdown Display | Provide a highly legible countdown display for at-a-glance viewing. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported large-countdown display acceptance passed
| BT-049 | Offline Operation | Keep core timer and local-history functionality usable without an internet connection. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-050 | Local Database Management / SQLite | Store session history in a local SQLite database. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-051 | Local Data Backup | Allow users to create a local backup of app data. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported local backup file round-trip acceptance passed
| BT-052 | Data Restore | Restore app data from a compatible user-created backup. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported backup/restore round-trip acceptance passed
| BT-053 | Data Integrity Checks | Detect malformed, incomplete or inconsistent local session data. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported data-integrity workflow acceptance passed
| BT-054 | Storage Management | Help users understand and manage the space used by local app data. | P3 | **90%** ▰▰▰▰▰▰▰▰▰▱ Local SQLite, WAL and SHM file sizes are itemised; total footprint uses overflow-safe aggregation and locale-stable byte formatting; preferences and app binaries remain explicitly excluded
| BT-055 | Privacy Controls / Clear Session History | Let users review and delete locally stored session data. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported history deletion and confirmation workflow acceptance passed
| BT-056 | No Account Requirement | Keep the core app usable without registration or a cloud account. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Existing offline/local architecture; no account required |
| BT-057 | Home Screen Widget | Provide a widget for at-a-glance timer status and supported quick actions. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported launcher/widget acceptance passed|
| BT-058 | Quick Settings Tile | Provide an Android Quick Settings tile for supported timer actions. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported Quick Settings system-panel acceptance passed|
| BT-059 | Wearable Notifications | Deliver compatible timer alerts to paired wearables through Android notification routing. | P3 | **90%** ▰▰▰▰▰▰▰▰▰▱ PR #92 merged; system notification routing enabled; delivery depends on Android and paired wearable configuration |
| BT-060 | Bluetooth Audio Support | Support appropriate Bluetooth audio routing for alerts and announcements. | P3 | **90%** ▰▰▰▰▰▰▰▰▰▱ PR #90 merged; Android audio attributes permit system-managed Bluetooth routing |
| BT-061 | Multiple Preset Profiles | Maintain separate reusable profiles for different users or session preferences. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported profile workflow acceptance passed|
| BT-062 | Guided Session Mode | Guide users through configured phases with contextual prompts. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported guided-session usability acceptance passed|
| BT-063 | Custom Session Builder | Build, name, validate, preview and save ordered multi-phase session sequences. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported end-to-end custom sequence acceptance passed|
| BT-064 | Session Comparison | Compare selected historical sessions using recorded metrics. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ Compare latest two sessions with localized dates, each session's completed rounds, planned minutes, heat/rest configuration and signed deltas; automated formatter coverage added
| BT-065 | Device Compatibility Diagnostics | Report relevant device capabilities and app compatibility limitations. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported device compatibility diagnostics acceptance passed|
| BT-066 | Secure Local Storage | Apply appropriate safeguards to locally stored user/session data. | P1 | **90%** ▰▰▰▰▰▰▰▰▰▱ Owner-reported physical key-recovery acceptance passed; cryptographic AAD/key-invalidation hardening remains an engineering follow-up|
| BT-067 | Database Migration Safety | Make schema upgrades safe, validated and recoverable. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Versioned additive SQLite migrations through schema v5, transaction-backed upgrade, unique completion-key index, downgrade/future-version rejection and regression tests merged; CI passing |
| BT-068 | Crash Recovery | Recover safely from unexpected app termination and preserve valid session state. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical recovery acceptance passed|
| BT-069 | Battery Optimisation Compatibility | Handle Android background/battery restrictions without silently losing timer reliability. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported physical background/alarm acceptance passed on tested configurations|
| BT-070 | Automated Regression Tests | Add automated tests for timer logic, persistence, data handling and critical flows. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Timer lifecycle, phase-boundary/catch-up/completion, malformed state/configuration, additive migrations through schema v5, downgrade/future-version rejection and idempotent completion/event-key schema coverage merged; CI passed |
| BT-071 | Phone and Tablet QA | Validate supported workflows on physical phones and tablets. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Complete: owner confirms all physical-device acceptance tests performed passed|
| BT-072 | Accessibility QA | Validate accessibility behaviour with appropriate checks and assistive technology. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Complete: owner confirms all accessibility and assistive-technology acceptance tests performed passed|
| BT-073 | Privacy Documentation | Document local data handling, permissions, retention and privacy behaviour. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ `docs/PRIVACY.md` documents local records, permissions, sensor handling, backup/restore, deletion, retention and network posture |
| BT-074 | Proprietary Licensing Notice | Clearly declare ownership and All Rights Reserved terms; avoid open-source licensing claims. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ All Rights Reserved LICENSE and README notice merged via PR #1 |
| BT-075 | RuStore Compatibility | Validate package, signing, release artefact and store submission requirements. | P0 | **85%** ▰▰▰▰▰▰▰▰▌▱ Main CI Run #177 passed build/tests and signed release APK creation; artifact SHA-256 verified in run output; bilingual listing/privacy draft and release checklist documented in merged PR #59; owner binary review, store assets and RuStore submission/publication pending |
| BT-076 | Temperature Intelligence & Guidance | Build on BT-014 temperature capture with local trend summaries and carefully qualified banya context; distinguish measurement source and avoid universal safety claims or unsupported device readings. | P2 | **70%** ▰▰▰▰▰▰▰▱▱▱ Owner-reported physical acceptance passed; optional alert enhancement remains|
| BT-077 | App Navigation & Screen Architecture | Replace the single long scrolling interface with persistent Home, History, Environment and Settings destinations while preserving timer state, database records, and existing feature behaviour. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported navigation and state-preservation acceptance passed|
| BT-078 | WCAG 2.2 AA Accessibility Improvements | Apply accessible navigation, target sizing, semantic labels/headings, scalable text, contrast, predictable focus and assistive-technology support across all screens and themes. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Owner-reported WCAG 2.2 AA physical accessibility checks passed; criterion-level traceability retained as documentation evidence|
| BT-079 | Accessibility Statement | Provide a user-facing, bilingual WCAG 2.2 AA accessibility statement that accurately reports current features, limitations, conformance status and feedback route. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Bilingual repository and in-app accessibility statement; owner-reported document readability/accessibility acceptance passed|
| BT-080 | In-App Privacy & Data Transparency | Make the existing privacy policy accessible inside the app and explain actual local data, encryption boundaries, permissions, exports, retention, deletion and system TTS/Bluetooth behaviour. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Source-verified bilingual in-app privacy disclosure; owner-reported document accessibility acceptance passed|
| BT-081 | WCAG 2.2 AA Gold Reference Mark | Display the supplied gold WCAG 2.2 AA reference artwork in Settings with localized accessible text and an explicit owner-led self-assessment-in-progress qualifier; never imply certification or completed conformance. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Gold asset, bilingual accessible in-app presentation and explicit non-conformance qualifier merged in PR #69; PR CI passed |
| BT-082 | Advisory Android Accessibility Lint in CI/CD | Run Android Lint as supplemental accessibility-oriented static analysis in the existing CI job, publish its outcome, and ensure findings or tool failures never block builds, pull requests or releases. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Non-blocking `:app:lintDebug` step and always-published advisory summary merged in PR #70; PR CI passed; existing build and unit-test gates remain blocking |
| BT-083 | Quick Settings Android API Compatibility | Guard native Quick Settings Tile APIs by supported Android version and use the modern PendingIntent launch overload on Android 14+, while retaining the compatible legacy overload for Android 7–13. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Quick Settings API guards and Android 14+ PendingIntent overload; owner-reported physical system-panel acceptance passed|
| BT-084 | Home-screen Widget Accessibility Refinements | Localise widget status and action labels in English/Russian and provide 52dp interactive controls for more accessible touch interaction. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Bilingual widget resources and 52dp touch targets; owner-reported physical launcher/widget acceptance passed|
| BT-085 | Locale-aware Timer Number Formatting | Format numeric timer inputs and phase/round status using the app's selected English or Russian language, keeping displayed numbers consistent with the user's in-app language choice. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Locale-aware integer formatting and localized phase-status resources; owner-reported device locale acceptance passed|
| BT-086 | Localised Formatted Status and History Messages | Present sequence/profile errors, personal temperature comparisons, history observations and backup feedback with properly formatted, bilingual English/Russian messages that follow the app's selected language. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Bilingual formatted status/history messages; owner-reported language/device acceptance passed|
| BT-087 | RuStore Tracer Diagnostics Integration | Integrate crash/ANR reporting, crash-free metrics, native crash diagnostics, OOM heap-dump analysis, disk-usage monitoring and production profiling, with secret-managed build credentials and accurate privacy disclosures. | P1 | **85%** ▰▰▰▰▰▰▰▰▌▱ SDK modules, application initialisation, CI secret wiring and bilingual privacy disclosures implemented in PR branch; rotated owner tokens, clean CI validation and controlled Tracer event verification pending |

## Temperature intelligence design notes (BT-076 — owner authorised 12 December 2026)\n0. The third increment is under review in PR #62: optional user-defined lower/upper reference values are saved in app-private settings; users can compare the latest valid saved reading or clear their range. No recommended default is supplied.\n1. The first increment is merged in PR #60: descriptive latest/range/trend summaries over up to 100 valid saved readings, with English/Russian output and a non-medical disclaimer.\n2. The second increment adds a pure policy for comparing a reading with a user-defined personal reference range. The comparison is strictly relative to the user's own values; it is not a recommended banya range, medical threshold or safety classification.\n3. A reference range must be finite, ordered and within the existing capture bounds. Missing, malformed or invalid readings/ranges produce an unavailable state.\n4. Insights use local data only; no network, account, new permission, cloud service or paid dependency is introduced.\n5. Never label a temperature as safe/unsafe or recommend exposure duration from temperature alone. Do not import dry-sauna thresholds as universal banya guidance.\n6. Preserve measurement source and sensor caveats. A phone without a genuine ambient sensor must never be represented as measuring room temperature.\n7. Any alerting remains opt-in and informational, and must not imply safety monitoring.\n\n## Temperature feature design notes (BT-014)
1. **Manual entry is the guaranteed path** and must work on every supported phone/tablet without sensor permissions.
2. **Built-in automatic sensing is conditional:** query Android for a genuine ambient-temperature sensor (for example, `Sensor.TYPE_AMBIENT_TEMPERATURE`) and expose the option only when the hardware reports it.
3. Do not use battery, CPU, GPU, charging or other device-internal thermal readings as room-temperature measurements.
4. **External Bluetooth thermometer support:** standard BLE Environmental Sensing Service (0x181A) and Temperature characteristic (0x2A6E) support is implemented and merged in PR #57. Proprietary/vendor-specific protocols and continuous notification streaming are not supported; verify with compatible physical hardware.
5. Store the reading value/unit, timestamp, source type, and optional session/round association. Label the source visibly and identify stale readings.
6. Do not require location permission for the built-in ambient sensor path. Request only permissions required for a user-selected external accessory.
7. Warn users not to leave phones/tablets in hot banya environments to obtain readings; a purpose-built external thermometer is the preferred instrument for sustained monitoring.

**Feature completion average:** 96.5% across 87 registered features (arithmetic mean of the recorded feature percentages).

## Governance and reporting rules
- This register is the single source of truth for proposed feature IDs BT-001–BT-087. Preserve IDs and update this table rather than creating duplicate IDs.
- In every BanyaTimer progress response, reproduce the complete single-table register with the five columns: **ID, Proposed Feature, What it will do?, Priority, Implementation Status**. Update progress bars only when supported by repository, CI or user-provided physical-test evidence.
- **BT-076 is authorised by the owner on 12 December 2026** and may proceed under the same offline, free-only, privacy-preserving and All Rights Reserved constraints. Keep it separate from BT-014's measurement-capture scope.
- Do not change app version name **1.0.0** or versionCode **1** until the owner explicitly confirms both RuStore upload and publication.
- Physical phone/tablet acceptance and RuStore publication are not inferred from successful CI.
- Proprietary licence category: **All Rights Reserved**.


## BT-087 — RuStore Tracer integration notes
1. Use the native Android Tracer SDK, not a parallel Sentry SDK. The owner-provided Sentry DSN is not required by this Android integration.
2. App and plugin tokens must be rotated after exposure and supplied only through GitHub Actions secrets `TRACER_APP_TOKEN` and `TRACER_PLUGIN_TOKEN`.
3. Debug uploads remain disabled. Release mapping and native-symbol uploads are conditional on both secrets; Tracer upload failures must not block build/test/release jobs.
4. Disclose crash/ANR, crash-free, native crash, OOM heap-dump, disk-usage and profiler telemetry in both the repository and in-app privacy notices.
5. Core timer and session-data features remain offline-first. Tracer diagnostics require network connectivity; do not claim the application has no network permission or telemetry.
6. Validate a controlled test event and inspect the Tracer project before marking BT-087 fully complete. Keep versionName 1.0.0, versionCode 1 and All Rights Reserved unchanged.
