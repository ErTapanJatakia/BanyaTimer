# BanyaTimer — Comprehensive Proposed Feature Register

**Register scope:** BT-001–BT-076  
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

| ID | Proposed Feature | What it will do? | Priority | Implementation Status |
|---|---|---|---|---|
| BT-001 | Custom Heat Duration | Let users configure the duration of each heating phase. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-002 | Custom Rest Duration | Let users configure cooling/rest duration between heat rounds. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-003 | Multi-Round Sessions | Configure the number of heat/rest rounds in a session. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-004 | Automatic Phase Switching | Automatically transition between configured heat and rest phases. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-005 | Pause / Resume | Pause and resume a running session without losing timer state. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Start/pause/resume controls and durable remaining-time state implemented; automated coverage merged |
| BT-006 | Skip Phase | Allow the user to skip the current heat/rest phase. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ PR #7 merged; CI passed; physical interaction QA pending |
| BT-007 | Add Extra Round | Add another round to an active session where permitted. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ PR #7 merged; CI passed; physical interaction QA pending |
| BT-008 | Session Presets | Save reusable combinations of heat duration, rest duration and rounds. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Built-in modes and device-local custom preset save/load merged in PR #7; CI passed |
| BT-009 | Quick Start | Start a session quickly using a saved or default configuration. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ One-tap quick-start action merged in PR #7; CI passed |
| BT-010 | Countdown Recovery | Restore accurate timer phase, elapsed time and remaining duration after backgrounding or process termination. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Durable deadline recovery, encrypted-state alarm/boot receiver integration and regression coverage merged in PR #16; physical process-death QA pending |
| BT-011 | Traditional Banya Mode | Provide a dedicated traditional banya session configuration. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ Traditional 10/5/3 preset merged in PR #7; CI passed |
| BT-012 | Gentle Session Mode | Offer shorter, configurable intervals for a gentler session format. | P2 | **100%** ▰▰▰▰▰▰▰▰▰▰ Gentle 6/4/2 preset merged in PR #7; CI passed |
| BT-013 | Extended Session Mode | Offer longer, configurable intervals for users who choose them. | P3 | **100%** ▰▰▰▰▰▰▰▰▰▰ Extended 15/8/4 preset merged in PR #7; CI passed |
| BT-014 | Temperature Recording — Manual, Device Sensor & External Thermometer | Record banya temperature manually or from a genuine built-in ambient sensor when present; external Bluetooth thermometer integration remains a future extension. Store timestamp, value, session association and source. Never substitute battery or processor temperature for ambient temperature. | P1 | **70%** ▰▰▰▰▰▰▰▱▱▱ Manual °C entry and optional genuine ambient-sensor capture merged in PR #8; external Bluetooth device support remains future work
| BT-015 | Humidity Log | Allow manual recording of banya humidity, with timestamp and session association. | P2 | **95%** ▰▰▰▰▰▰▰▰▰▱ Manual 0–100% humidity entry, timestamp/session association and AES-GCM encrypted observation value; PR #20 merged, CI passed, physical QA pending
| BT-016 | Session Notes | Let users attach observations or notes to a session or individual round. | P2 | **95%** ▰▰▰▰▰▰▰▰▰▱ Local notes journal with timestamp/session association and AES-GCM encrypted note value; PR #20 merged, CI passed, physical QA pending
| BT-017 | Venik Session Tracking | Record venik use/activity within a session. | P2 | **95%** ▰▰▰▰▰▰▰▰▰▱ Venik-use event logging with AES-GCM encrypted observation value; PR #20 merged, CI passed, physical QA pending
| BT-018 | Cooling Break Reminders | Provide configurable prompts to take cooling breaks between heat rounds. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Configurable cooling prompts at heat-to-rest transitions; physical timing/notification QA pending
| BT-019 | Hydration Guidance & Reminders | Provide hydration guidance and optional reminders during/around sessions. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Existing guidance plus configurable hydration prompts on rest transitions; timed reminder QA pending
| BT-020 | Session Completion Summary | Present a concise recap when a session is completed. | P2 | **95%** ▰▰▰▰▰▰▰▰▰▱ Completion headline includes rounds and elapsed minutes; localized recap now adds session-linked journal-entry count and phase-event totals with completed/skipped breakdown, without exposing observation contents; PR #23 CI passed, device UX QA pending
| BT-021 | Audio Alerts | Play sound alerts at phase transitions and timer completion. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Configurable system-notification sound for phase and completion alerts; physical channel/device QA pending
| BT-022 | Vibration Alerts | Use device vibration for phase transitions and timer completion, where supported. | P2 | **80%** ▰▰▰▰▰▰▰▰▱▱ Configurable notification-channel vibration for phase and completion alerts; physical QA pending
| BT-023 | Custom Alert Sounds | Let users choose among available alert sounds. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ System notification-sound picker, persisted selection and channel identity update merged in PR #13; CI passed, device/channel QA pending |
| BT-024 | Voice Announcements | Announce phase changes and remaining time using on-device text-to-speech. | P3 | **60%** ▰▰▰▰▰▰▱▱▱▱ Optional English/Russian system TTS announcements for phase changes and completion merged in PR #13; CI passed, engine/language availability and device QA pending |
| BT-025 | Background Notifications | Deliver timer alerts when the app is not in the foreground. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Alarm-receiver notifications for phase transitions/completion with Android 13+ permission flow; device/OEM validation pending
| BT-026 | Screen Wake Control | Let users choose whether the display stays awake during an active session. | P2 | **80%** ▰▰▰▰▰▰▰▰▱▱ Optional keep-screen-awake setting while timer runs; phone/tablet behaviour QA pending
| BT-027 | Notification Controls | Provide user controls for notification categories and alert behaviour. | P2 | **70%** ▰▰▰▰▰▰▰▱▱▱ In-app toggles for notifications, reminders, sound and vibration; Android channel override/permission QA pending
| BT-028 | Alert Volume Control | Provide in-app control or clear system-volume guidance for timer alerts. | P3 | **60%** ▰▰▰▰▰▰▱▱▱▱ Shortcut to Android sound settings and clear global-volume behaviour; no unsafe automatic system-volume changes
| BT-029 | Session History | Persist completed session history locally for later review. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline (local SQLite) |
| BT-030 | Session Statistics | Summarise session counts, durations and round totals. | P2 | **75%** ▰▰▰▰▰▰▰▱▱▱ Local session totals, completed rounds and planned minutes
| BT-031 | Weekly Statistics | Show aggregated session activity by week. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ Seven-day session aggregation implemented
| BT-032 | Monthly Statistics | Show aggregated session activity by month. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ Thirty-day session aggregation implemented
| BT-033 | Round-by-Round History | Preserve and display the details of each round within a session. | P2 | **75%** ▰▰▰▰▰▰▰▱▱▱ Schema v5 phase-event journal, completed/skipped events, idempotent event keys, alarm/process-recovery catch-up and local history view merged in PR #11; CI passed
| BT-034 | Session Calendar | Display session history in a calendar view. | P3 | **85%** ▰▰▰▰▰▰▰▰▱▱ Interactive Android month calendar with per-day session lookup; month summaries and QA remain
| BT-035 | Session Search | Search and filter saved sessions. | P3 | **70%** ▰▰▰▰▰▰▰▱▱▱ Local search by timestamp fragment or round count
| BT-036 | Session Export CSV/JSON | Export session history, observations and round-by-round events in portable CSV and JSON formats. | P2 | **95%** ▰▰▰▰▰▰▰▰▰▱ CSV/JSON now include sessions, decrypted observation values and every round/phase event; RFC-4180 quoting, spreadsheet-formula neutralisation and complete JSON escaping are covered by regression tests; device interoperability QA pending
| BT-037 | Session Reports | Generate readable summaries of historical session activity. | P3 | **60%** ▰▰▰▰▰▰▱▱▱▱ Local report with session totals, phase-event/journal counts and latest-session summary merged in PR #11; CI passed
| BT-038 | Personal Records | Highlight user-defined or automatically calculated personal session records. | P3 | **60%** ▰▰▰▰▰▰▱▱▱▱ Automatic records for completed rounds and configured phase/session durations merged in PR #11; CI passed
| BT-039 | Light Theme | Provide a light appearance option. | P2 | **80%** ▰▰▰▰▰▰▰▰▱▱ Persistent light appearance theme; UI-wide visual audit remains
| BT-040 | Dark Theme | Provide a dark appearance option suitable for low-light environments. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Persistent dark appearance theme; UI-wide visual audit remains
| BT-041 | Multiple Colour Themes | Offer additional user-selectable colour schemes. | P3 | **65%** ▰▰▰▰▰▰▱▱▱▱ Light, dark and forest colour palettes; broader customisation remains
| BT-042 | English/Russian Localisation | Provide English and Russian user-interface strings. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-043 | Language Persistence | Remember the user's selected language across app restarts. | P1 | **90%** ▰▰▰▰▰▰▰▰▰▱ Explicit English/Russian selection persisted locally and applied on screen rebuild; language QA remains
| BT-044 | Custom Timer Labels | Allow users to customise labels for phases or rounds. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ User-defined heat/rest labels persisted locally and displayed in phase header; validation/QA remains
| BT-045 | Haptic Interaction | Add optional tactile feedback to important interactions. | P3 | **70%** ▰▰▰▰▰▰▰▱▱▱ Optional haptic feedback for action controls via Android view feedback; device QA remains
| BT-046 | Accessibility Improvements | Improve screen-reader support, contrast, scalable text and accessible controls. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Polite status live region, no per-second countdown announcements, descriptive controls, semantic section headings, 52dp minimum action/input targets, responsive action rows and theme-aware text contrast for history/statistics labels; PR #21 and PR #27 merged with CI passed; TalkBack/physical contrast QA pending
| BT-047 | Tablet Optimisation | Adapt layouts and controls for tablet-sized screens and orientations. | P1 | **75%** ▰▰▰▰▰▰▰▱▱▱ Adaptive centered content width capped at 760dp, intermediate-width support, compact/wide-screen gutters, and equal-width wrapped action controls; PR #21 merged and CI passed; physical tablet QA pending |
| BT-048 | Large Countdown Display | Provide a highly legible countdown display for at-a-glance viewing. | P1 | **75%** ▰▰▰▰▰▰▰▱▱▱ Optional large countdown display with saved preference; device QA remains
| BT-049 | Offline Operation | Keep core timer and local-history functionality usable without an internet connection. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-050 | Local Database Management / SQLite | Store session history in a local SQLite database. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Implemented baseline |
| BT-051 | Local Data Backup | Allow users to create a local backup of app data. | P1 | **90%** ▰▰▰▰▰▰▰▰▰▱ Versioned JSON backup includes sessions, observations and round/phase events; compatibility envelope, duplicate session identity and bounded restored text-field checks in merged PR #26 and PR #27; physical file round-trip QA remains
| BT-052 | Data Restore | Restore app data from a compatible user-created backup. | P1 | **95%** ▰▰▰▰▰▰▰▰▰▱ Transactional restore validates V1 envelope, unique positive session starts, completion/event identities, observation timestamps and bounded text fields; PR #26 and PR #27 merged with CI passed and boundary tests; physical backup round-trip QA pending
| BT-053 | Data Integrity Checks | Detect malformed, incomplete or inconsistent local session data. | P1 | **95%** ▰▰▰▰▰▰▰▰▰▱ Expanded local diagnostics check SQLite integrity, invalid session/observation/event rows, orphan phase events, plaintext observation values and unreadable AES-GCM payloads; localized report formatter and regression tests added; physical database-corruption QA pending
| BT-054 | Storage Management | Show local storage usage and provide safe data-management controls. | P3 | **80%** ▰▰▰▰▰▰▰▰▱▱ Local SQLite database plus WAL/SHM footprint, page allocation and available data-partition space; clearly excludes preferences and app binaries
| BT-055 | Privacy Controls / Clear Session History | Let users review and delete locally stored session data. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Transactional whole-history deletion plus selective deletion of a chosen completed session and its linked journal/phase records with a bilingual confirmation; PR #28 merged with CI passed; physical workflow QA pending
| BT-056 | No Account Requirement | Keep the core app usable without registration or a cloud account. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Existing offline/local architecture; no account required |
| BT-057 | Home Screen Widget | Provide a widget for at-a-glance timer status and supported quick actions. | P3 | **80%** ▰▰▰▰▰▰▰▰▱▱ Native resizable widget with countdown, phase/round status, start/resume/pause and app launch; launcher/device QA pending |
| BT-058 | Quick Settings Tile | Provide an Android Quick Settings tile for supported timer actions. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ Native Quick Settings tile with encrypted timer-state start/pause, deadline alarm scheduling and live phase/countdown subtitle; Android device/system-panel QA pending |
| BT-059 | Wearable Notifications | Deliver compatible timer alerts to paired wearables through Android notification routing. | P3 | **0%** ▱▱▱▱▱▱▱▱▱▱ Proposed |
| BT-060 | Bluetooth Audio Support | Support appropriate Bluetooth audio routing for alerts and announcements. | P3 | **0%** ▱▱▱▱▱▱▱▱▱▱ Proposed |
| BT-061 | Multiple Preset Profiles | Maintain separate reusable profiles for different users or session preferences. | P2 | **85%** ▰▰▰▰▰▰▰▰▱▱ Up to 12 named profiles with create/load/replace/delete; profile payloads now AES-256-GCM encrypted via Android Keystore in PR #14; device QA pending |
| BT-062 | Guided Session Mode | Guide users through configured phases with contextual prompts. | P2 | **65%** ▰▰▰▰▰▰▱▱▱▱ Optional English/Russian heat/rest prompts with comfort-first reminders and round context merged in PR #12; CI passed, usability QA pending |
| BT-063 | Custom Session Builder | Build, name, validate, preview and save ordered multi-phase session sequences. | P2 | **85%** ▰▰▰▰▰▰▰▰▱▱ Builder UI, encrypted saved sequences, custom timer execution, phase-by-phase deadline recovery, skip handling and regression tests implemented in PR #17; end-to-end device QA pending |
| BT-064 | Session Comparison | Compare selected historical sessions using recorded metrics. | P3 | **75%** ▰▰▰▰▰▰▰▱▱▱ Compare latest two sessions with localized dates, each session's completed rounds, planned minutes, heat/rest configuration and signed deltas; automated formatter coverage added
| BT-065 | Device Compatibility Diagnostics | Report relevant device capabilities and app compatibility limitations. | P1 | **95%** ▰▰▰▰▰▰▰▰▰▌ Local read-only report includes app version, screen px/dp/density, ambient sensor, notification permission/state and blocked BanyaTimer alert channels, vibration hardware, battery saver, current Doze state, battery optimisation exemption, exact-alarm access, and Android's app-level background-restriction state on API 28+, plus the most recent alarm-scheduling failure marker; background scheduling failure is now shown as a delivery warning without incorrectly describing the active countdown as paused; transient alarm-receiver recovery warnings are separately surfaced; deterministic policy tests cover supported/unsupported states; OEM QA pending |
| BT-066 | Secure Local Storage | Apply appropriate safeguards to locally stored user/session data. | P1 | **80%** ▰▰▰▰▰▰▰▰▱▱ Android Keystore AES-256-GCM protects active timer state, saved profiles, custom multi-phase sequences and user-entered session observation values; legacy observation values migrate transactionally; session metadata, completed-session records and general preferences remain sandbox-protected but not app-encrypted; PR #20 CI passed, device QA pending |
| BT-067 | Database Migration Safety | Make schema upgrades safe, validated and recoverable. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Versioned additive SQLite migrations through schema v5, transaction-backed upgrade, unique completion-key index, downgrade/future-version rejection and regression tests merged; CI passing |
| BT-068 | Crash Recovery | Recover safely from unexpected app termination and preserve valid session state. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Persisted deadline recovery and idempotent SQLite completion are implemented; PR #16 aligns background/reboot receivers with encrypted state and merged after CI; physical OEM acceptance is tracked separately under BT-071 |
| BT-069 | Battery Optimisation Compatibility | Handle Android background/battery restrictions without silently losing timer reliability. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Best-effort alarms are implemented; encrypted-state alarm/boot receiver integration merged in PR #16; alarm scheduling failures are recorded and surfaced without changing the authoritative running timer state; OEM-specific acceptance remains part of BT-071 |
| BT-070 | Automated Regression Tests | Add automated tests for timer logic, persistence, data handling and critical flows. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ Timer lifecycle, phase-boundary/catch-up/completion, malformed state/configuration, additive migrations through schema v5, downgrade/future-version rejection and idempotent completion/event-key schema coverage merged; CI passed |
| BT-071 | Phone and Tablet QA | Validate supported workflows on physical phones and tablets. | P0 | **0%** ▱▱▱▱▱▱▱▱▱▱ Pending physical acceptance |
| BT-072 | Accessibility QA | Validate accessibility behaviour with appropriate checks and assistive technology. | P1 | **0%** ▱▱▱▱▱▱▱▱▱▱ Proposed / QA pending |
| BT-073 | Privacy Documentation | Document local data handling, permissions, retention and privacy behaviour. | P1 | **100%** ▰▰▰▰▰▰▰▰▰▰ `docs/PRIVACY.md` documents local records, permissions, sensor handling, backup/restore, deletion, retention and network posture |
| BT-074 | Proprietary Licensing Notice | Clearly declare ownership and All Rights Reserved terms; avoid open-source licensing claims. | P0 | **100%** ▰▰▰▰▰▰▰▰▰▰ All Rights Reserved LICENSE and README notice merged via PR #1 |
| BT-075 | RuStore Compatibility | Validate package, signing, release artefact and store submission requirements. | P0 | **80%** ▰▰▰▰▰▰▰▰▱▱ Signed APK generated in main CI Run #11; bilingual listing/privacy draft prepared; final binary validation, icon/screenshots, owner review and RuStore submission/publication pending |
| BT-076 | Temperature Intelligence & Guidance *(new proposal; not authorised)* | Build on BT-014's temperature capture with clearly qualified banya-specific context, user-configurable temperature awareness/alerts, and optional trend insights. Any guidance must distinguish traditional banya conditions from dry-sauna assumptions, avoid universal safety claims, and never imply that a phone without an ambient sensor can measure room temperature. | P2 | **0%** ▱▱▱▱▱▱▱▱▱▱ Discoverability/feasibility proposal only; not approved for implementation |

## Temperature feature design notes (BT-014)
1. **Manual entry is the guaranteed path** and must work on every supported phone/tablet without sensor permissions.
2. **Built-in automatic sensing is conditional:** query Android for a genuine ambient-temperature sensor (for example, `Sensor.TYPE_AMBIENT_TEMPERATURE`) and expose the option only when the hardware reports it.
3. Do not use battery, CPU, GPU, charging or other device-internal thermal readings as room-temperature measurements.
4. **External Bluetooth thermometer support remains an architectural extension**, subject to compatible device/protocol discovery and the relevant Android Bluetooth permissions.
5. Store the reading value/unit, timestamp, source type, and optional session/round association. Label the source visibly and identify stale readings.
6. Do not require location permission for the built-in ambient sensor path. Request only permissions required for a user-selected external accessory.
7. Warn users not to leave phones/tablets in hot banya environments to obtain readings; a purpose-built external thermometer is the preferred instrument for sustained monitoring.

## Governance and reporting rules
- This register is the single source of truth for proposed feature IDs BT-001–BT-076. Preserve IDs and update this table rather than creating duplicate IDs.
- In every BanyaTimer progress response, reproduce the complete single-table register with the five columns: **ID, Proposed Feature, What it will do?, Priority, Implementation Status**. Update progress bars only when supported by repository, CI or user-provided physical-test evidence.
- Keep **BT-076** marked as a proposal and unapproved unless the owner explicitly authorises it. The user's authorisation currently covers BT-001–BT-075, sequenced after release-readiness closure.
- Do not change app version name **1.0.0** or versionCode **1** until the owner explicitly confirms both RuStore upload and publication.
- Physical phone/tablet acceptance and RuStore publication are not inferred from successful CI.
- Proprietary licence category: **All Rights Reserved**.
