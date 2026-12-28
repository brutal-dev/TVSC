<p align="center">
  <img src="prototype/icon-export.png" alt="TV Screen Control icon" width="128">
</p>

<h1 align="center">TV Screen Control (TVSC)</h1>

<p align="center">
  <a href="https://github.com/brutal-dev/TVSC/releases/tag/v1.2.5"><img src="https://img.shields.io/badge/release-v1.2.5-FFC24B?style=flat-square" alt="Release v1.2.5"></a>
  <img src="https://img.shields.io/badge/Android%20TV-API%2028%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android TV API 28+">
  <img src="https://img.shields.io/badge/Kotlin-2.2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.2.0">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/tests-61%20passing-brightgreen?style=flat-square" alt="61 tests passing">
  <img src="https://img.shields.io/badge/WCAG-2.2%20AA-1F6FEB?style=flat-square" alt="WCAG 2.2 AA">
  <img src="https://img.shields.io/badge/i18n-pt--BR%20%2B%20EN-4DA3FF?style=flat-square" alt="pt-BR + English">
  <img src="https://img.shields.io/badge/privacy-no%20internet%20or%20telemetry-lightgrey?style=flat-square" alt="No internet, no telemetry">
  <img src="https://img.shields.io/badge/license-MIT-2EA44F?style=flat-square" alt="MIT License">
  <img src="https://img.shields.io/badge/PRs-welcome-EA4AAA?style=flat-square" alt="PRs welcome">
</p>

Android TV **9+ (API 28+)** app that adjusts on-screen visual comfort through a **dark overlay** (no root): dimming brightness, night mode (warm filter with intensity) and time-window scheduling with its own effects inside the window. 100% **D-pad** navigable (remote control), **pt-BR and English** interface, dark theme with WCAG 2.2 AA contrast, **no internet and no telemetry**.

<p align="center">
  <img src="docs/screenshots/etapa-5/hub-pt.png" width="460" alt="Hub screen (pt-BR)">
  <img src="docs/screenshots/etapa-5/hub-en.png" width="460" alt="Hub screen (English)">
</p>

## Release 1.2.5

- Sideload APK: `TVSC-1.2.5-debug.apk` attached to the [v1.2.5 release](https://github.com/brutal-dev/TVSC/releases/tag/v1.2.5). **Debug** build (personal sideload/test); formal release signing is a future distribution step (see `docs/07-security.md` §6, S-02/S-03).
- New in 1.2.0: **About dialog** — the info icon in the topbar shows the development credits and the APK version. 1.2.1: topbar icon spacing (D-27) + focus-cue suppression while the dialog is open (D-28). 1.2.2/1.2.3: dialog close button follows the project action metric — fixed 160 dp, centered in the card (D-29). 1.2.5: dialog close button uses the primary class — same effect as Save (D-31; the 1.2.4 focus-unification experiment was reverted).
- The only permission required is **overlay** (the app guides the grant flow via banner + dialog).

### Install on the TV via LocalSend (recommended)

**LocalSend** (free and open source, local network, similar to AirDrop) lets you send the APK straight to the TV, without a pendrive or ADB:

1. Install **LocalSend** on the TV and on the computer (or phone). On Android TV, if the app does not appear in the device store, sideload the LocalSend APK (official site: localsend.org).
2. Make sure the TV and the computer are on the **same network** (LocalSend discovers devices on the local network).
3. On the computer, download `TVSC-1.2.5-debug.apk` from the [v1.2.5 release](https://github.com/brutal-dev/TVSC/releases/tag/v1.2.5).
4. In LocalSend on the computer, select the file and send it to the TV (the TV appears in the device list).
5. On the TV, **accept the received file** in LocalSend and complete the installation (allow installing from external sources if the device warns).
6. Open **TV Screen Control** and grant the overlay permission through the banner the app shows.

Alternative sideload methods: `adb install -r TVSC-1.2.5-debug.apk` (USB/ADB over network) or a file on a pendrive/network share, depending on the device.

## What the app does (and does not do) to the screen

The app **does not harm the TV screen**: the layer is translucent and uniform across the full screen (no static burn-in patterns), it does not change hardware brightness or backlight, it does not intercept touch, it is removed from the WindowManager when everything is at 0%/inactive and — thanks to the per-process singleton (ADR-007) — it never stacks between sessions. On OLED/AMOLED the lower emission even reduces wear; on LCD there is no backlight effect. Full analysis in `docs/07-security.md` §8 (**Screen health**).

## Main features

- **Screen:** dimming slider 0–100% (overlay), adjusted via D-pad.
- **Night comfort:** toggle + filter intensity slider; adjustment gated by click (OK) on the slider.
- **Scheduling:** start/end with ±15 min steppers, Save, and dedicated window sliders (Window night intensity / Window brightness), also click-gated; ↓/↑ navigation between the window-row sliders (symmetric ↑ and positional ↓, D-19/D-20).
- **Status chip:** Active/Inactive reflects the applied effect (5% threshold).
- **User feedback (RF-10):** haptic + sound on activation and toasts for results/events, including language-change confirmation in the destination language.
- **Persistence (RF-06):** settings kept between sessions; leaving/returning never changes values nor stacks the overlay.

## Documentation

All documentation is in English.

| Doc | Content |
|---|---|
| `docs/01-requirements.md` | RF/RNF requirements, business rules, acceptance criteria |
| `docs/02-ux-ui.md` | Layout (strips D-14), tokens, refinement rounds 1–16, gestaltian audit |
| `docs/03-architecture.md` | Stack, modules, threat model, ADRs |
| `docs/06-testing.md` | Gates A/A2/B/B2/C, defects D-07…D-20, round log |
| `docs/07-security.md` | STRIDE/OWASP, findings, **screen health (§8)** |
| `docs/adr/` | ADR-001…ADR-007 (overlay vs hardware, AlarmManager, Compose, DataStore, locales, single module, overlay singleton) |
| `docs/STATUS.md` | SDLC stages, post-SDLC rounds, open items |

## Build and tests

Requires JDK 21 + Android SDK. Full gate:

```
gradlew.bat :app:testDebugUnitTest :core:test :app:assembleDebug :app:lintDebug
```

61 unit tests (Robolectric/compose-test), 0 failures (post-SDLC rounds D-07…D-26; the 1.0.0 release shipped with 52).

## License

TVSC is licensed under the [MIT License](LICENSE) — free to use, modify and distribute, with no warranty.