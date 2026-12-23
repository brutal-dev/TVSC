# Status — TV Screen Control

## Current stage
- **SDLC closed at Stage 7** (Stage 8 waived by user decision, 2026-12-16). Stage 7 approved with accepted risks.

## Approved
- **Stage 1 (requirements):** `docs/01-requirements.md`.
- **Stage 2 (UX/UI):** layout + revisions approved (`−` red / `+` blue buttons WCAG AA; hover/onclick/selected states across all classes; reimagined icon; day/night semantics).
- **Stage 3 (Architecture):** `docs/03-architecture.md` + ADR-001..006; versions validated (Gradle 9.5, AGP 8.13.0, Kotlin 2.2.0).
- **Stage 4 (Backend):** `core` 15/15 tests; `EffectsController` overlay; `ScheduleController` + receivers; APK + lint + tests passing.
- **Stage 5 (Frontend):** Compose hub + render set + fonts/segment fixed (user feedback 2026-12-16: slider 0% ok, segment "leave it like this", statusOff #707B8C kept).
- **Stage 6 (QA):** `docs/06-testing.md` — complete matrix, 36 tests 0 failures, defects D-01..D-06 fixed; manual script §3 pending hardware (acceptance recorded).
- **Stage 7 (Security):** `docs/07-security.md` — approved; **risks S-01/S-02/S-03 accepted by the user (2026-12-16)**; no high/critical failure.
- **Post-release rounds 5–6 (2026-12-17, user approval):** render set refreshed to the current UI on the TV emulator; GitHub About, release notes and doc filenames in English.
- **Post-release round 7 (2026-12-17, user approval):** open-source package — MIT `LICENSE`, README badges + License section, profile README updated with TVSC.

## Stage 5 — implemented (history)
- Tokens (`ui/theme/Tokens.kt`) and components with default/hover (focus)/pressed/selected states (`ui/components/Controls.kt`, `Icons.kt`).
- Compose hub (`ui/hub/HubScreen.kt` + `HubViewModel.kt`): 3 zones, topbar (chip + PT/EN segment), permission banner, dialog, ±30 min steppers, D-pad (arrows/OK), i18n pt/en via `AppCompatDelegate.setApplicationLocales`.
- **Earlier-stage fix recorded:** saved language was not applied on startup — `MainActivity` now loads the locale from DataStore before `setContent` (RF-08).
- **Typography implemented (user request 2026-12-16):** titles in **Google Sans Flex Bold** (OFL 1.1; static instance wght=700 in `res/font/google_sans_flex_bold.ttf`; OFL.txt + TRADEMARKS.md packaged in `assets/`); descriptions/labels in Roboto (system font). Applied to title/heading/steppers/dialog title.
- **PT|EN segment fixed (user request):** selection/focus ring with inner padding + per-option clip — loose accent bar at the border eliminated; states per the Stage 2 matrix.
- **Root cause of the unwanted "rings" (real bug fixed):** `Modifier.border(width = 0.dp)` draws a **1px hairline** in Skia — the conditional borders (`if (focus) 2.dp else 0.dp`) painted a ring in the control's color even without focus/selection (segment, toggle, primary). Fixed to conditional modifier (`.then(if (...) border else Modifier)`).
- **Geometry aligned to the Figma prototype (measured by pixel in the prototype PNG):** `radiusControl` 6→8dp; slider thumb white core 16dp + ring 2dp (total 20dp); selected segment = `surface-focus` background + **accent bracket on the selection side** (style of the Figma frame), focus = full ring.
- **User feedback (2026-12-16):** the slider's current appearance at 0% got better (kept); the segment's row/visual "can stay like this" — **no revision** of the matrix in `docs/02-ux-ui.md` (decision recorded). `statusOff` remains **#707B8C** (interpreted from the positive feedback on the off state; reversible in one line if the user asks).
- **Token adjusted (RNF-04):** `statusOff` #5B6472 → #707B8C (non-text component ≥3:1 on surface/raised/track).
- Tests: 9/9 app (4 ViewModels + 4 Screen pt + 1 Screen en, Robolectric `GraphicsMode.NATIVE`) + 15/15 core; lint and `assembleDebug` passing.
- Render set persisted in `docs/screenshots/etapa-5/`: `hub-pt.png` (default), `hub-agendamento-ativo.png` (active state), `hub-en.png` (English), `dialog-permissao.png` (dialog card) — regenerated with title font and segment fixed; tests normalize the DataStore state among themselves.
- RNF-01 measured: median interaction latency 25 ms (≤200 ms).

## Accessibility audit (RNF-04, WCAG 2.2 AA)
| Element | Colors | Ratio | Result |
|---|---|---|---|
| Primary text / surface | F7F1E3 / 10182B | 15.70:1 | pass |
| Primary text / raised | F7F1E3 / 1B2233 | 14.09:1 | pass |
| Secondary text / surface and raised | 9AA7BD / 10182B and 1B2233 | 7.27 / 6.53:1 | pass |
| Footer (textDisabled) / surface | 7D8896 / 10182B | 4.91:1 | pass |
| Disabled label / raised | 7D8896 / 1B2233 | 4.41:1 | exempt (inactive state, WCAG 1.4.3) |
| Primary button text / accent | 10182B / FFC24B | 11.01:1 | pass |
| Active chip / raised | FFC24B / 1B2233 | 9.88:1 | pass |
| Stepper + / − on raised | 4DA3FF and F87171 / 1B2233 | 6.04 / 5.74:1 | pass |
| Inactive chip + disabled track (new statusOff) / surface and track | 707B8C / 10182B and 232E45 | 4.13 / 3.17:1 | pass (≥3:1 component) |
- Visible focus on all interactives (2dp accent ring); minimum target 32dp (stepper) ≥ 24dp; focus order = visual order; nothing communicated by color alone (toggle has On/Off text).
- Not verifiable in JVM: screen reader and real D-pad navigation on TV — left for Stage 6 (QA on device/emulator).

## Stage 6 — QA (awaiting approval)
- `docs/06-testing.md`: RF/RNF matrix → criterion → test → result; coverage of happy paths, limits, permissions and extreme data.
- Gate: **36 tests, 0 failures** (app 18 + core 18) + lint + assemble; RNF-01 measured (median 26 ms); RNF-02 proxy <200 ms; RNF-06 alarm trigger ±5 s.
- New QA tests: `EffectsAlphaTest` (core), `EffectsControllerTest`, `ScheduleControllerTest`, +4 in `HubViewModelTest` (RF-02/03/06/07).
- Defects D-01..D-06 fixed with green regression; **no open high/critical defects**.
- Manual script §3 ready for Android TV hardware/emulator (RF-08, RF-09 partial, startup, background scheduling, CPU at idle).

## Stage 7 — Security (approved; risks accepted by the user 2026-12-16)
- `docs/07-security.md`: STRIDE mitigations verified; OWASP Top 10/ASVS review; malicious inputs tested (clamp, time limits, locale, broadcast extras); logs/secrets verified by grep; dependencies reviewed.
- Findings: S-01 (forgeable boot receiver, low, accepted), S-02 (release signing/R8 pending Stage 8), S-03 (debug build debuggable, normal). **No high/critical failure.**
- Recorded caveat: AI review does not replace a professional pentest.

## On-device test fixes (2026-12-16/17, post-SDLC — Stage 4 and 5 revisions)
The user tested the APK on the TV and reported problems; fixed and recorded as D-07..D-13 in `docs/06-testing.md`:
- **D-07 D-pad unresponsive (high):** initial focus retry (pattern proven on real TVs) + `Key.Enter` on all controls. **Verified on Android TV emulator (API 30 x86)**: initial focus, `←/→` adjust, `↓/←` move focus, `OK` activates.
- **D-08/D-09 icon (medium):** Figma export → mipmaps + `android:icon`; **rounded corners baked into the PNG** (radius 25%) + banner regenerated in all 5 densities.
- **D-10 alarms inside the window at non-transition hours (medium, efficiency) — STAGE 4 REVISION, for user review:** `ScheduleController.reschedule` armed elapsed time instead of the next transition. 1-line fix + deterministic test (red→green evidence).
- **D-11 English does not work (high):** `AppCompatDelegate.setApplicationLocales` (API < 33) only applies to active AppCompat delegates; `MainActivity` was `ComponentActivity`. Fix: `AppCompatActivity` + `Theme.AppCompat.NoActionBar` theme. **Verified on API 30 emulator:** startup applies the saved locale, live PT→EN switch, persistence after restart.
- **D-12 overlay dims with everything at 0 (medium):** `EffectsController` kept the window in the WM with alphas 0. Fix: alphas ≤ 0 → remove the window (RNF-07). **Verified on emulator:** window absent with everything 0, present at 10%, removed when back to 0.
- **D-13 focus/selection invisible (medium, usability):** focus bbox (background + 3dp ring) on slider/toggle; 3dp rings on the rest; focused primary = navy ring (WCAG). Design note in `docs/02-ux-ui.md`.
- Gate re-run: **39 tests, 0 failures** (app 20 + core 18... incl. new D-12 test) + lint + `assembleDebug` green. APK at `dist/TVSC-debug.apk` (25.7 MB).

## Post-SDLC round 2 (2026-12-17): strip navigation, user feedback and visible focus
User requests in this session: easier D-pad navigation (horizontal), the user's TV is 4K, haptic/audio feedback + floating notifications, and (condition to wrap up) update documentation + push the repo to GitHub.
- **New RF-10 (recorded in `docs/01-requirements.md`):** haptic feedback (system click) + audio feedback when activating controls; Toast for night mode on/off, scheduling on/off, save, invalid window and permission granted/denied (`HubEvent`/`SharedFlow`).
- **D-14 (redesign, user request):** hub from 3 vertical columns → **3 stacked horizontal strips** (title above the controls); Scheduling strip in 2 rows (6 controls do not fit in 960dp); vertical scrolling as a safety net (banner + 540dp); compact rhythm 16dp between strips so the footer fits at 540dp. **Deterministic navigation:** ↑/↓ by row anchor (FocusRequester + `hasFocus` tracking in the row container); ←/→ geometric within the row; the slider adjusts with ←/→ and exits with ↑/↓.
- **D-13 rounds 2 to 7:** ~1.05 scale + 4dp rings; focus visual bug (`onFocusChanged` observer after `focusable()`/two observers on the same node receiving `isFocused=false`) fixed with a single observer before `focusable()` + pixel regression; **r4:** scale removed from the slider (pushed the edges off screen — "broken layout"), kept only on compact controls; **r5:** translucent focus panel (45% alpha) with 120 ms fade + inner padding 12×5dp (feedback "softer transparency + more padding"); **r6:** ring at 70% alpha (not solid), inner padding 16×6dp, gaps restored to 8dp, card 14dp (feedback "ring still solid + improved padding"); **r7:** panel/ring breath in/out while focused (`FocusFx.breathEnabled` knob off in JVM tests), panel 35% alpha + ring 60% alpha, 10dp space between Start/End (feedback "breath + transparency + start/end spacing").
- **D-15 (user bug: "DOWN on Check again jumps to Night comfort"):** banner/topbar entered the row graph (rows −2/−1 with anchors); initial focus retry stops when row 0 is focused; regression in `HubScreenTest` + emulator screenshots (slider → banner → slider). Gate 42/42.
- **D-13 round 8 + D-16 (user feedback: "hour +/− spacing + slider does not escape to the neighbor"):** StepRow inner 4dp + time box `wrapContentWidth`; slider releases ←/→ at the extremes (0/100) so focus escapes to the row's neighbor; verified on emulator (70→100, escape, 30→20 on the neighbor). Gate 42/42. Clarification resolved: the user confirmed the current behavior (window sliders enable/disable via click on the Enable toggle) is desired — the incident was the focus that would not escape (D-16).
- **D-14r11 (user bug: "I can only move to Window brightness if Night intensity is at 100%"):** window sliders became virtual sub-rows of the ↑/↓ graph (↓/↑ alternates between them without the extreme ritual; own anchors + `schedSub`); header notices on the strips when the toggles are off; RF-10 Toast posted on the main looper (compose-test NPE on a thread without a looper). Regression in `HubScreenTest`; Gate 43/43.
- **D-14r12 (user decision: "increase/decrease only when the slider is clicked, with scheduling enabled"):** adjustment mode gated by OK on the window sliders — without a click, ←/→ navigates between the row's controls (end of "alternation only at 100%"); with a click, ←/→ adjusts; visual signal = panel accent tint + stable 0.85 ring + value in accent; footer mentions the gesture (pt/en). Regression in `HubScreenTest` (with `await` for async VM mutations); Gate 44/44.
- **D-14r13 (user bug: "when leaving/returning, intensities increase; night mode persists with everything at 0%"):** overlay window leaked/stacked between sessions with the process cached (controller per ViewModel); `EffectsController` is now a **per-process singleton** (new ADR-007); identity regression in `EffectsControllerTest`; emulator: tint before/after identical (Δ RGB < 1) and settings preserved. Gate 45/45.
- **D-14r14 (user decision: Active/Inactive chip = applied effect):** 5% threshold (brightness ≥5, night+intensity ≥5, scheduling+window slider ≥5); VM mutations serialized by Mutex (step lost with repeated ←/→); regression in `HubScreenTest`; Gate 46/46.
- **D-14r15 (user decision: night filter slider also gated by click):** `clickToAdjust` on the filter slider + footer "OK on the slider: adjust" (pt/en); verified on emulator (n0/n1/n2); JVM regression removed (geometric search unstable under Robolectric, no RequestFocus API in compose-test 1.7). Gate 46/46.
- **D-14r16 (user bug: "each D-pad press changes 10% instead of 5%"):** the slider's ←/→ reacted to the Down+Up pair (post-recomposition KeyUp recalculated the target → +10% timing-dependent); fix = only `KeyDown` adjusts; repeat keeps scrubbing; debounce not needed. Emulator: single press → exactly +5%. Gate 46/46.
- **Validation on Android TV 4K emulator:** 960×540dp (density 640 and override @320) and 1920×1080dp (override @160): strips intact, footer visible, row navigation 0→3 deterministic, Toast present, focus scrolling with banner, effect of the scheduled window within the time range (RF-04).
- Gate: **41 tests, 0 failures** (app 23 + core 18) + lint + `assembleDebug`. Docs updated: 01 (RF-10), 02 (strips/D-13/D-14), 06 (D-13r3/D-14/RF-10 + Robolectric note).

## Post-SDLC round 3 (2026-12-17): 1.0.0 pre-release review + user bugs

Preparation of release 1.0.0 (repo `TVSC` + APK in `dist/`). The pre-release code review found background scheduling failures; the user reported 2 UI bugs during testing. Fixes recorded as D-17..D-19.

- **D-17 (pre-release review — background scheduling, high):** `AlarmReceiver`/`BootReceiver` read the *default* settings (never called `load()`), which canceled the alarm chain and discarded the user's scheduling; the receiver also bypassed the overlay singleton (ADR-007). Fix **A1–A3**: receivers with `goAsync()` + `Dispatchers.Main`, `repo.load()` (persisted), `EffectsController.instance(context)` (singleton) and re-arming with the user's window; testable extracted logic (`runAlarmWork`/`runBootWork`/`resolveAppliedEffects`). **M6:** permission dialog body rewritten (pt/en) describing the permission flow's real steps. New `AlarmReceiverTest` (4 tests: pure effects derivation RN-04, A1 re-schedules with the user's window, A2 boot restores the scheduling, RN-02 does not arm with scheduling off).
- **D-17 test isolation (DataStore):** the `preferencesDataStore` delegate caches the instance **and the in-memory state** across test classes in Robolectric; `AlarmReceiverTest` leaked state and blocked `HubViewModelTest`'s `load()` (7 `await` timeouts). Fix: `SettingsRepository.clear()` + `@After` in `AlarmReceiverTest` and `@Before` in `HubViewModelTest` (clear preferences + remove the file).
- **D-18 (user bug: "ghost toast after language switch"):** `_events` (SharedFlow) used `replay=1`; `setApplicationLocales` recreates the Activity but the `HubViewModel` survives, so the last event was redelivered to `HubScreen`'s new collector (stale toast from an old action). Fix: `replay=0` — in production the collector subscribes at composition, before any user action, so no event is lost; RF-10 test adjusted to subscribe synchronously (`CoroutineStart.UNDISPATCHED`) before emitting. PT↔EN switch verified on emulator (UI recreates in English, no crash).
- **D-19 (user bug: "↑ on the window brightness slider lands on Enable, I expected Save"):** ↑ from row 3 (window sliders) gave the "step" ↑→Night intensity (same row), trapping focus. User decision (**symmetric**): each slider goes up to the corresponding control on the scheduling row — ↑ from "Night intensity" → **Enable**; ↑ from "Window brightness" → **Save**. Deterministic routing (`requestFocus` on `anchors[4]` / new `salvarAnchor`), **not** geometric — the geometric search landed on End's `+` button (closest to the center of the right slider) and is unstable under Robolectric. `salvarAnchor` + testTag `btn-salvar`; D-14r11 regression updated (↑ → `btn-salvar`). **Verified on emulator:** ↑ left→Enable `[83,770][458,820]`, ↑ right→Save `[1560,759][1860,831]`.
- Gate: **50 tests, 0 failures** (app 32 + core 18) + lint + `assembleDebug`. Release APK rebuilt: `dist/TVSC-1.0.0-debug.apk` (26.8 MB, versionName 1.0.0).

## Post-SDLC round 4 (2026-12-17): positional ↓ from the scheduling row + language toast (D-20)

The user's retest of round 3 reported 2 issues; fixed and recorded as D-20.

- **D-20a (user bug: "↓ from Save selects Night intensity; it should select Window brightness"):** ↓ from any control on the scheduling row (row 2) always landed on "Night intensity" (generic anchor of row 3). User decision (**symmetric/positional**, mirroring the ↑ of D-19): ↓ descends to the corresponding slider — Enable/Start/End (left) → **Night intensity**; Save (right) → **Window brightness**. Implementation: `topRightFocused` tracking (`onFocusChanged` observer on a wrapper of Save — its own node, since `PrimaryButton` already has an internal observer on the same node, D-13r9) + deterministic routing `anchors[5]`/`anchors[6]` in `onPreviewKeyEvent`. testTag `toggle-agendamento` on the Enable toggle for regression. New `HubScreenTest` ("down da linha de agendamento cai no slider correspondente"): Enable→↓→Night intensity; ↑ returns to Enable (D-19); → navigates to Save; ↓→Window brightness.
- **D-20b (user bug: "language switch works but the confirmation notice is missing"):** there was no event/toast when switching the language (all the other RF-10 had them). New `HubEvent.LocaleChanged(tag)` emitted by `setLocale` **before** `setApplicationLocales` (the switch recreates the Activity; with `replay=0` an event emitted afterwards could be lost — the old Activity's collector would be canceled before the new one subscribes). The toast is displayed **in the target language**: application context with `Configuration` set for the new locale (survives the recreation — system window, not the Activity's). Strings `toast_locale_changed` pt ("Idioma alterado") / en ("Language changed"). New `HubViewModelTest` ("troca de idioma emite confirmacao no idioma de destino").
- Gate: **52 tests, 0 failures** (app 34 + core 18) + lint + `assembleDebug`.

## Post-release repo polish (2026-12-17)

User feedback after the release: app icon missing at the top of the repository; documentation must be in English; badges and tags requested.

- **README (English):** app icon (`prototype/icon-export.png`) centered at the top; 8 shields.io badges (release v1.0.0, Android TV API 28+, Kotlin 2.2.0, Jetpack Compose, 52 tests passing, WCAG 2.2 AA, i18n pt-BR + EN, no internet/telemetry — URLs verified to render); hub screenshots (pt/en); LocalSend install instructions kept (English).
- **Documentation fully translated to English:** `docs/01-requirements.md`, `02-ux-ui.md`, `03-architecture.md`, `06-testing.md`, `07-security.md`, `adr/ADR-001..007` and `docs/STATUS.md`. Identifiers preserved verbatim (RF/RNF/RN codes, D-xx/D-14rN rounds, ADR numbers, test names/testTags in backticks, screenshot paths, colors, coordinates, commands, dates). **Filenames renamed to English in round 6** (2026-12-17, user approval): see below.
- **Tags/topics added to the repo (13):** android-tv, android, kotlin, jetpack-compose, tv-app, overlay, brightness, night-mode, scheduler, accessibility, localization, dpad, wcag. The git tag `v1.0.0` already exists with the release.
- **Documentation language policy:** all repository documentation is now in English; future updates (including STATUS) must be written in English.

## Post-release round 5 (2026-12-17): screenshot refresh + repo About in English

User request: the remote repo was pushed with stale screenshots (stage-5 three-column layout, prototype-era dialog card); the documentation language looked divergent; the GitHub About section was still in Portuguese.

- **Documentation language verified — no divergence found:** README and all docs (`01-requirements`, `02-ux-ui`, `03-architecture`, `06-testing`, `07-security`, ADR-001..007, STATUS) are 100% English since commits `c94a2b5`/`f174a4b`/`1d97582`; local `main` and `origin/main` are the same SHA. The only Portuguese left is verbatim identifiers (test names/testTags in backticks, file paths, quoted Figma frame names, quoted user bug reports), preserved by the translation policy.
- **Render set refreshed** on the Android TV emulator (`tvtest`, 1920×1080 @320, API 30 x86, D-pad via `adb input keyevent`) with the current UI (strips D-14, focus rings D-13, D-17 dialog body, RF-10 footer): `hub-pt.png` (overlay permission granted, defaults 0%/off/off, window 70/30), `hub-en.png` (EN), `hub-agendamento-ativo.png` (schedule enabled, chip Active, window sliders enabled, focus on Enable), `dialog-permissao.png` (current dialog card over the scrimmed hub). Same filenames/paths — README and doc references unchanged. `probe-seg.png` left untouched (orphan audit probe, not referenced by any doc).
- **GitHub About description translated to English:** "Android TV 9+ app: screen dimming overlay, night mode and time-window scheduling. D-pad, pt-BR/EN, WCAG 2.2 AA, no root, no internet."
- **Release `v1.0.0` notes translated to English** (were Portuguese; consistent with the repo language policy — the likely source of the user-perceived divergence next to the English docs/README).

## Post-release round 6 (2026-12-17): doc filenames in English

User approval after round 5: rename the Portuguese doc filenames to English and update every reference.

- `git mv`: `01-requisitos.md` → `01-requirements.md`, `03-arquitetura.md` → `03-architecture.md`, `06-testes.md` → `06-testing.md`, `07-seguranca.md` → `07-security.md`, `ADR-006-modulo-unico-sem-di.md` → `ADR-006-single-module-no-di.md`, `ADR-007-overlay-singleton-por-processo.md` → `ADR-007-overlay-singleton-per-process.md`.
- References updated in README, STATUS, doc cross-references and the v1.0.0 release notes (GitHub). `02-ux-ui.md` and `STATUS.md` were already English; `docs/screenshots/etapa-5/` kept as-is (historical directory name referenced by README/docs/tests).
- No code change needed: comments cite docs only by the unchanged `02-ux-ui.md` path or ADR numbers.

## Post-release round 7 (2026-12-17): open-source package (MIT license + badges + profile)

User question: is it worth carrying an open-source identity across the repo portfolio (FOHCC MIT, Refrata4TV GPL-3.0, TVSC without license)? Decision: yes — user approved the full package with **MIT** for TVSC.

- `LICENSE` added (MIT, © 2026 Caique Rodrigues Soares — name taken from the user's profile README); GitHub now shows the license on the repo page.
- README: `license-MIT` and `PRs-welcome` badges added to the badge row; `## License` section added at the end.
- Profile README (`brutal-dev/brutal-dev`): TVSC added to Featured projects (pin card + description line) and an `OPEN SOURCE` badge added to the profile badge row (`TVSC | FOHCC | Refrata4TV`).
- Rationale recorded: badges are cosmetic; the license is what makes the project formally open source. Portfolio licenses now: TVSC MIT, FOHCC MIT, Refrata4TV GPL-3.0 (upstream constraint).

## Post-release round 8 (2026-12-22): user bug — background scheduling only worked when the app was opened (D-21)

User report on the TV: *"o agendamento do modo noturno só funciona se eu agendar e após o horário de agendamento, abrir o app, mesmo com ele rodando em segundo plano."* Manual script §3.5 (background scheduling) had never been executed — this was its first device test, and it failed (RNF-06: background trigger, tolerance ≤1 min).

- **Reproduction/investigation on the TV emulator (API 30, `tvtest`):** current APK installed; `SYSTEM_ALERT_WINDOW` allowed (appops); scheduling enabled with the default window (22:00–07:00); app backgrounded (TV launcher focused, activity stopped). The entry alarm — exact `RTC` + `allowWhileIdle` (`dumpsys alarm` `flags=0x5`) — fired at the scheduled moment (22:00:37); `AlarmReceiver` loaded the persisted settings and applied the window effect: overlay `TYPE_APPLICATION_OVERLAY` visible over the launcher while the app was in the background (pixel A/B: warm tint, average R 43.6→102.8 with B low) and re-armed the chain exactly as computed (exit 07:00:36.989 + next entry 22:00:36.990). No crash in logcat. **The D-17 chain is intact** — the failure is environmental/degradational on real devices, not receiver logic.
- **Root cause (two code-level defects, both violating RNF-06):**
  1. `ScheduleController.set` armed `AlarmManager.RTC` (non-wakeup — `dumpsys alarm` `type=1`): if the TV suspends screen/SoC before the transition, the alarm only fires when the device wakes. The official docs recommend the wakeup variant for time-critical alarms.
  2. The app targets API 35 and declared only `SCHEDULE_EXACT_ALARM`, which per the official alarms doc is **not pre-granted on fresh installs of apps targeting API 33+**; Android TV has no "Alarms & reminders" screen for a manual grant and the app has no request flow (`ACTION_REQUEST_SCHEDULE_EXACT_ALARM` appears nowhere). On Android 13+ TVs `canScheduleExactAlarms()==false` → every alarm degrades to inexact `setWindow`, deferred by Doze/standby/OEM — possibly indefinitely until the app is opened, where `HubViewModel.refresh` applies the window effect (the "works when I open the app" symptom).
- **Fix (minimal, addresses both):** `RTC` → `RTC_WAKEUP` in both paths (exact and degraded); declare `USE_EXACT_ALARM` alongside `SCHEDULE_EXACT_ALARM` (API 33+: auto-granted, not revocable, no settings UI needed — works on TV; acceptable exact-alarm use case per the official docs — user-specified time-critical action; app distributed outside Play via LocalSend; ignored on API 28–32).
- **Regression + red→green evidence:** new `ScheduleControllerTest` `alarme usa RTC_WAKEUP nos caminhos exato e degradado (RNF-06, D-21)` — with the old code it failed (`expected:<0> but was:<1>`), with the fix it passes. Gate **53/53** (app 35 + core 18) + lint (0 errors) + `assembleDebug`.
- **Docs:** D-21 recorded in `docs/06-testing.md`; ADR-002 amended (grant model + wakeup type); platform facts in `03-architecture.md` updated.
- **Retest APK:** `dist/TVSC-fix-D21-debug.apk` (versionName still 1.0.0 — bump to 1.0.1 only if the user approves a release).

## Post-release round 9 (2026-12-22): user request — fix the round 8 open items (D-22..D-24)

The user asked to also fix the items recorded as open in round 8 (the ADR-002 divergences + the chain auto-heal observation).

- **D-22 — permission-state receiver (ADR-002):** new `ExactAlarmPermissionReceiver` (manifest `exported=true`; system broadcast `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`; forgery benign — idempotent reschedule, same risk class as S-01) + `runPermissionWork` (persisted settings → `reschedule`, re-evaluating exact↔inexact per alarm). Relevant on API 31–32 (revocable `SCHEDULE_EXACT_ALARM`); on 33+ `USE_EXACT_ALARM` (D-21) is not revocable. Regression: `AlarmReceiverTest` ×2 (re-arm with the user's window; manifest registration via `queryBroadcastReceivers`). On-device (API 30 emulator): the system resolves the action to the receiver (`dumpsys package`); per the official javadoc the real broadcast is sent as a **foreground broadcast** → delivered even in background (the shell-simulated broadcast was blocked by `BroadcastQueue` — not representative); it fires **only on grant** — revocation deletes the exact alarms without notifying (covered by the boot/settings/app-open re-arm paths).
- **D-23 — degraded mode communicated in the UI (ADR-002):** `HubUiState.exactAlarmsGranted` + `ScheduleController.canScheduleExactAlarms(context)` (single source, shared with `set()`); the scheduling strip warns "Sem permissão de alarme exato: o agendamento pode atrasar" / "No exact-alarm permission: scheduling may be delayed" (`warn_degraded_sched`, pt/en) when schedule is on without exact permission. Regression: `HubViewModelTest` (state reflects the permission; `recheck` re-evaluates) + `HubScreenTest` (warning appears/disappears).
- **D-24 — chain auto-heal:** `runAlarmWork` re-arms **before** applying (the chain survives an `apply` failure — e.g., an OEM WindowManager glitch); `HubViewModel.refresh(initial=true)` reschedules from the persisted settings (opening the app repairs a broken chain). Regression: `HubViewModelTest` `refresh inicial rearma a cadeia de alarmes (D-24)` (cancel the chain → new VM → re-armed).
- Gate **58/58** (app 40 + core 18) + lint (0 errors) + `assembleDebug`. Retest APK regenerated: `dist/TVSC-fix-D21-D24-debug.apk`.

## Post-release round 10 (2026-12-22): on-device diagnosis on the user's TV box — background scheduling verified; D-25 (alarm inherits arming seconds)

The user retested the fixed APK (`dist/TVSC-fix-D21-D24-debug.apk`) on their own TV — **Kinhank G1 (SDMC), Android 14 (SDK 34), firmware `20250313:user release-keys`** — and reported the night mode not applying in background at the scheduled time (window 20:00–07:00, fresh install 19:47). `sdlc-debug` active; evidence via network adb (`10.0.0.195:5555`): `dumpsys alarm` history, events/main/system logcat, `appops`, `dumpsys window`. Cause confirmed by the controlled retest; the 20:00 forensics revealed a new defect (D-25).

- **Evidence timeline (box clock, America/Sao_Paulo):**
  - 18:43 — user uninstalled the app (`am_kill … deletePackageX`): uninstall cancels the alarm chain and wipes settings (explains the empty pending list mid-diagnosis);
  - 19:47 — fresh reinstall + first open; window 20:00–07:00 set (last reschedule 19:54:06 → entry alarm armed for **20:00:06**, inheriting the arming seconds — D-25); `USE_EXACT_ALARM granted=true`; app closed 19:55:51 (process frozen 19:56:02);
  - 20:00 — the user waited for the transition: nothing at 20:00:00 (the alarm was armed for 20:00:06, not 20:00:00); **20:00:05.185 — the user opened the app via the TV launcher** (`wm_create_activity`, from uid 10052), preempting the background moment by ~1 s;
  - ~20:00:06.05 — **the alarm fired on time** (app already awake — no unfreeze needed): `runAlarmWork` rescheduled (history: old exit alarm cancelled 20:00:06.090) and applied the effect (overlay added 20:00:06.113; the system clamps the overlay alpha 1.0 → 0.8 — informational); `refresh` (D-24) also ran (cancellations 20:00:06.466/.468 + re-arm). The effect reached the screen only through the already-open app — reinforcing the "works only when I open it" perception;
  - 20:04:22 — user turned scheduling **off** (double cancellation, no re-arm → no pending alarms at ~20:18) and closed the app;
  - 20:21 — reinstall + schedule re-enabled (window 20:30–07:00); `dumpsys alarm` showed both tokens exact `RTC_WAKEUP` (`type 0`, `*walarm*`) — **D-21 confirmed on the real box**;
  - **20:30:28.244 — decisive controlled test (app frozen in background; user did NOT open the app):** `am_unfreeze [dev.tvsc]` woke the frozen process; **overlay `TYPE_APPLICATION_OVERLAY` fullscreen 1920×1080 VISIBLE (`mViewVisibility=0x0`, `HAS_DRAWN`, `appop=SYSTEM_ALERT_WINDOW`)**; chain re-armed immediately (exit 07:00 + next entry 20:30). **User confirmed visually: night mode applied on screen** ("Sim, estou. Agora aplicou.").
- **Conclusion — RNF-06 + manual §3.5 verified on real hardware:** exact wakeup alarm fires in background (frozen → unfrozen by the alarm), overlay drawn and visible over any foreground app, chain auto-re-arms. The 20:00 "failure" was not a chain failure: the alarm fired 6 s after the set minute (D-25) and the user opened the app ~1 s before it fired.
- **D-25 (new defect — fixed this round): alarm inherits the arming seconds.** `ScheduleController.set` computed `trigger = System.currentTimeMillis() + minutes * 60_000L` — the trigger inherited the seconds/millis of the moment of arming → the alarm fires at HH:MM:SS (SS = seconds at save time, 0–59), consuming almost the whole RNF-06 tolerance (≤1 min) and breaking the "at the set minute" expectation (20:00 incident: armed 19:54:06 → fired 20:00:06). The 65 s slack of the existing `ScheduleControllerTest` masked the deviation (≤59 s). **Fix:** align the trigger to the transition minute — `trigger = now + minutes*60000 - now % 60000` (HH:MM:00.000). **Red→green:** new `ScheduleControllerTest` `alarme alinha ao minuto da transicao sem herdar segundos do armar (RNF-06, D-25)` — failed with the old code (`triggerAtTime % 60000` = arming seconds), passes after the fix. Gate **59/59** (app 41 + core 18) + lint (0 errors) + `assembleDebug`. Retest APK regenerated: `dist/TVSC-fix-D21-D25-debug.apk` (old D21-D24 APK removed).
- **Hypotheses ruled out with evidence:** stale APK (fixed APK installed; fresh installs 19:47/20:21); standby/Doze (screen on; the alarm woke the frozen process at 20:30:28); degraded exact alarms (`USE_EXACT_ALARM granted=true`; no D-23 warning in-app); timezone mismatch (box clock = America/Sao_Paulo); background-draw block (overlay drawn fine at 20:30 — `AlertWindowNotification` is informational, not a block); OEM firmware killing the receiver (the alarm fired on time at 20:00:06 and 20:30:28.244); empty/wrong settings (opening the app applied the effect; persisted window decoded from the alarm history). `run-as` blocked (app on adopted storage `/mnt/expand/…`) — settings inferred from the alarm history instead.
- **Known gaps recorded (not fixed — user decisions):** (a) uninstall/`force-stop` cancels the chain and nothing re-arms until the app is opened (stock experiment: update does NOT cancel; `force-stop` DOES) — candidate hardening: `ACTION_MY_PACKAGE_REPLACED` receiver (exempt broadcast → reschedule); (b) the overlay permission must be granted once per install (`SYSTEM_ALERT_WINDOW` install-grant `false`; the in-app banner guides the grant) — after the grant, background application works (proven at 20:30).
- **Optional follow-up on the box:** the exit alarm is armed for tomorrow 07:00 (window 20:30–07:00 active on the current install) — natural verification of effect removal at the end (current install fires 07:00:28 — inherits arming seconds; the D-25 APK would fire 07:00:00; both within RNF-06 tolerance). An APK update over the existing install does NOT cancel the chain (stock experiment).

## Post-release round 11 (2026-12-22): user request — 15-minute time step + release 1.1.0

User request: change the default time-stepper increment from 30 to **15 minutes**, bump the version to **1.1**, update the remote repository and docs.

- **Step 30 → 15 min (RF-03 revision, user request):** `HubScreen.StepRow` hardcoded `onStep(±30)`; `stepTime` defaulted `deltaMinutes = 30`. Introduced the single-source constant `STEP_MINUTES = 15` (core `Settings.kt`) used by the `stepTime` default and `StepRow` (±`STEP_MINUTES`); comments updated (`Settings.kt`, `Schedule.kt`). Limits unchanged (00:00/24:00; + capped at 24h ≡ 0:00, − capped at 00:00). **Red→green:** `SettingsTest` `stepTime avanca 15 minutos (RF-03, round 11)` failed with the old default (30) and passes after; `stepStart`/`stepEnd` VM tests retargeted to −15. Gate **59/59** (app 41 + core 18) + lint (0 errors) + `assembleDebug`.
- **Version bump:** `versionName` 1.0.0 → **1.1.0**, `versionCode` 1 → 2 (`app/build.gradle.kts`; verified in the APK via `aapt dump badging`).
- **Docs:** RF-03 revised in `01-requirements.md` (scenario + design note); `02-ux-ui.md` (steppers ±15 min); `06-testing.md` (RF-03 row + gate + round bullet); `07-security.md` (boundary inputs −15/+15); README (±15 min steppers, release badge/section → v1.1.0, tests count 59).
- **Release 1.1.0:** commit + push `main`; GitHub release `v1.1.0` with `TVSC-1.1.0-debug.apk` (sideload via LocalSend) + English notes; tag `v1.1.0`.

## Open items
- [x] **Retest on the TV** by the user (2026-12-17): approved — "everything working as expected" (positional/symmetric D-pad ↑/↓ navigation, toasts, language, overlay).
- [x] **Release 1.0.0 on GitHub** (2026-12-17): public repo `brutal-dev/TVSC`, push of `main` (5 commits) and release `v1.0.0` with `TVSC-1.0.0-debug.apk` + installation instructions via LocalSend in the README and the release notes.
- [ ] **User review of the D-10 fix (Stage 4)** — alarm logic inside the window.
- [ ] **User review of rounds 2–4** — strips/feedback/focus (round 2), D-17..D-19 (round 3) and D-20 (round 4) — round 4 retest approved; formal doc reviews pending the user's reading.
- [ ] **Navigation observation (not reported, not fixed):** from Save, → past the end of the row escapes geometrically to the topbar's language segment; containing it would be a future round (user decision).
- [ ] Remaining items of the manual script in `docs/06-testing.md` §3: startup ≤3 s, CPU at idle, TalkBack — requires hardware; **background scheduling (§3.5) executed: API 30 emulator (D-21 investigation) + the user's TV box (round 10, 2026-12-22, user-confirmed)**; owner: user/QA.
- [x] ~~**User retest report (round 10, 2026-12-22): night mode did NOT apply in background after waiting for the scheduled time**~~ — **resolved: diagnosis complete on the user's TV box (network adb + logcat + `dumpsys alarm` history); the mechanism works on real hardware (controlled 20:30 retest, user-confirmed); the 20:00 attempt failed because the alarm fired 6 s after the set minute (D-25 — alarm inherits the arming seconds) and the user opened the app ~1 s before it fired (see "Post-release round 10" above). D-25 fixed with red→green regression; gate 59/59.** Known gaps recorded for user decision: reinstall/`force-stop` cancels the chain until the app is opened (candidate fix `ACTION_MY_PACKAGE_REPLACED` receiver); overlay permission must be granted once per install (Android design; banner guides).
- [x] ~~**ADR-002 divergences**~~ — fixed in round 9: permission-state receiver (D-22) + UI notice for the degraded mode (D-23).
- [x] ~~**Robustness observation**~~ — fixed in round 9 (D-24): `runAlarmWork` re-arms before applying; `refresh(initial=true)` reschedules.
- [ ] Release items (only if there is distribution beyond the personal device): release signing + R8 (S-02), decision on debuggable (S-03). ~~Version bump pending~~ — done in round 11 (1.1.0, released).
- [ ] Optional (not created): local release checklist — offer on demand.

## Next step
- **Round 11 closed (2026-12-22): 15-min time step (RF-03 revision) + version 1.1.0 implemented (red→green; gate 59/59 + lint + assemble); committed, pushed `main`, GitHub release `v1.1.0` + `TVSC-1.1.0-debug.apk`.** Pending optional items (user decisions): (1) hardening `ACTION_MY_PACKAGE_REPLACED` receiver (re-arm the chain after reinstall/update without opening the app — the only proven gap); (2) install `TVSC-1.1.0-debug.apk` on the user's box (update does NOT cancel the chain) + optional 07:00 exit follow-up; (3) remaining manual §3 items (startup ≤3 s, CPU idle, TalkBack). No steps inside the SDLC (closed at Stage 7).