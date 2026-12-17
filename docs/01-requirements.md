# 01 — Requirements: TV Screen Control

## Overview
Android TV app that lets the user adjust the screen brightness level (via a dark overlay), enable a night mode (blue light/warm filter) with configurable intensity, and schedule the automatic activation of these effects from a start time and an end time.

## Users
- People who use Android TV (smart TVs, boxes, Chromecast with Google TV) and are uncomfortable with a screen that is too bright at night.
- Users who want to reduce eye strain and glare at specific times (night/early morning).

## Platform and constraints
- **Target:** Android TV 9+ (API 28+), universal compatibility.
- **Technical constraint (confirmed with the user):** regular apps do not have access to the real system brightness without root/system permission. Brightness will be controlled by a **dark overlay** (visual layer on top of the screen).
- **Languages:** interface in Portuguese (pt-BR) and English (en), with a user choice.

## Scope

### In scope
- Manual brightness adjustment (overlay) with a 0–100% slider.
- Night mode (warm filter) with an intensity slider of 0–100%.
- Scheduling with a start time and an end time, each with +/− buttons for adjustment, and a Save button.
- Automatic application of the effects (brightness + night mode) within the scheduled window.
- Persistence of settings across sessions/reboots.
- Bilingual (pt-BR/en) interface navigable with a remote control (D-pad).

### Out of scope
- Control of the real hardware brightness of the system (requires root/system permission).
- Scheduling by day of the week (different times per day).
- Support for Android below API 28 and for devices that are not Android TV.
- Cloud synchronization between devices.

## Functional Requirements

### RF-01 — Manual brightness adjustment (overlay) — Required
The user can adjust the screen dimming level with a slider from 0 to 100%.

**Acceptance criteria:**
- Given the app is open, When the user moves the brightness slider to 50%, Then a dark overlay is applied over the screen with intensity proportional to 50%.
- Given the slider is at 0%, When the user confirms, Then no overlay is applied (no visual change to the screen from the app).

### RF-02 — Night mode with intensity — Required
The user can enable/disable night mode (warm light filter) and adjust its intensity with a slider from 0 to 100%.

**Acceptance criteria:**
- Given night mode is disabled, When the user enables it, Then a warm-toned filter is applied to the screen.
- Given night mode is active with intensity 70%, When the user moves the slider to 30%, Then the filter intensity is reduced immediately to 30%.

### RF-03 — Time-based scheduling — Required
The user can configure a start time and an end time, each with + and − buttons to adjust the value, and a Save button to record the configuration. The window also defines the night mode intensity and brightness values applied within it.

**Acceptance criteria:**
- Given the scheduling form is open, When the user uses the +/− buttons to set start 22:00 and end 07:00 and taps Save, Then the configuration is recorded and displayed in saved state.
- Given the user taps + on the start time, Then the value advances by 30 minutes, with the value capped at 24h.
- Given the user taps − on the end time, Then the value goes back 30 minutes, without passing 00:00.

### RF-04 — Automatic application within the window — Required
Upon entering the scheduled window, the app automatically applies the brightness and night mode configured for it.

**Acceptance criteria:**
- Given a saved schedule with start 22:00 and configured effects, When the clock reaches 22:00 (even with the app in the background), Then the scheduled effects are applied automatically.

### RF-05 — Automatic deactivation at the end time — Required
When the end time is reached, the scheduled effects are turned off (or reverted to the previous state).

**Acceptance criteria:**
- Given an active schedule with end 07:00, When the clock reaches 07:00, Then the scheduled overlay and night filter are disabled.

### RF-06 — Settings persistence — Required
Brightness, night mode, scheduling, and language are kept after closing the app and restarting the device.

**Acceptance criteria:**
- Given the user saved a schedule and restarted the TV, When the app is reopened, Then the schedule and the latest intensity values appear as configured.

### RF-07 — Bilingual interface — Important
The app offers a language choice between Portuguese (pt-BR) and English (en), with the entire interface translated.

**Acceptance criteria:**
- Given the user selected "English", When navigating any screen, Then all texts appear in English.

### RF-08 — Remote control navigation (D-pad) — Required
All screens and controls (sliders, +/− buttons, Save) are operable with the TV remote control, without touching the screen.

**Acceptance criteria:**
- Given the app is open, When the user navigates with the remote's arrows and confirms with OK, Then they can adjust brightness, night mode, and scheduling without touching the screen.
- Given the hub in horizontal strips (D-14), When the user uses ↑/↓, Then focus moves between strips and rows of controls in a predictable way (nearest neighbor), and ←/→ walks through the controls in the row or adjusts the focused slider. (Revision 2026-12-17: strip-based navigation model. Revision 2026-12-17, D-14r11: the two sliders in the Scheduling strip's window are virtual sub-rows of the ↑/↓ graph — ↓ exits "Night Intensity" for "Brightness in Window" without requiring the value to reach 100%; when the corresponding toggle (Enable/Night Mode) is off, the strip header shows a warning that adjusting the sliders depends on it.)
- Given the window slider is focused with scheduling enabled, When the user presses OK on the slider, Then they enter/exit the adjustment mode: with the mode active ←/→ changes the value; without the mode active ←/→ moves focus between the controls in the row (without a click, the slider does not consume the arrows). (Revision 2026-12-17, D-14r12: click-gated adjustment, user's decision.)

### RF-09 — Quick activation from the home screen — Important
The app appears in the Android TV launcher with its own icon and starts on the main controls screen.

**Acceptance criteria:**
- Given the TV launcher, When the user selects the app icon, Then the app opens directly on the controls screen.

### RF-10 — Feedback to the user on actions and events — Important
(Requested by the user on 2026-12-17, post-SDLC.) The app confirms actions and informs the user of events through three channels: tactile (haptic) and sound (system click) feedback when controls are activated, and a floating notification (Toast) for results and states the user needs to know without looking at the screen.

**Acceptance criteria:**
- Given the hub is open, When the user activates a toggle, steppers, Save, a language switch, or checks a permission, Then the device emits tactile + sound feedback (devices without vibration ignore the haptic).
- Given any result event (night mode on/off, scheduling on/off, save, invalid window, permission granted/denied), When the event occurs, Then a floating notification (Toast, ~2.5 s) shows the message in the current language.
- No personal data is exposed in notifications; no internet is used.

## Non-Functional Requirements

- **RNF-01 (Performance):** the app starts in up to 3 seconds on a mid-range Android TV; each UI interaction responds in up to 200 ms.
- **RNF-02 (Effect latency):** overlay/filter applied in up to 1 second after the intensity change or activation.
- **RNF-03 (Compatibility):** works on Android TV 9 (API 28) or higher; minimum memory and storage as defined in the architecture stage.
- **RNF-04 (Accessibility):** all controls reachable and operable via D-pad; text contrast per WCAG 2.2 AA (4.5:1 for normal text).
- **RNF-05 (Security/privacy):** the app does not request internet access and does not collect personal data; the only UI permission needed is the overlay permission.
- **RNF-06 (Scheduling reliability):** the scheduling trigger works with the app in the background (mechanism defined in the architecture stage), with an error tolerance of at most 1 minute.
- **RNF-07 (Resource usage):** the app at rest uses less than 1% CPU on average and does not degrade the TV's video playback.

## Business rules

- **RN-01:** the scheduled window can cross midnight (e.g.: 22:00 → 07:00 the next day).
- **RN-02:** with scheduling disabled/not saved, effects are applied only manually.
- **RN-03:** all intensity and brightness values are limited (clamped) between 0% and 100%.
- **RN-04:** while the scheduled window is active, the scheduled values prevail; manual adjustments made during the window last until the next scheduling activation. *(Confirmed by the user at the approval of Stage 1.)*

## Personal data (LGPD)
The app **does not collect, store, or transmit personal data**. There is no registration, login, or telemetry.

## Assumptions
1. Brightness control will be done via a visual overlay, not via the real hardware brightness (user's decision).
2. The overlay permission may require manual granting in Android Settings on some devices; the app should guide the user through this flow.
3. The system clock is the source of truth for scheduling.

## Open questions
- None. Confirmed at the approval of Stage 1:
  - RN-04: manual adjustment during the window lasts until the next scheduling activation.
  - Increment of the +/− buttons on the times: **30 minutes** (corrected by the user after the initial approval; RF-03 reflects this value).