# 07 — Security: TV Screen Control

> Stage 7. Inputs: `docs/03-architecture.md` §5 (STRIDE threat model) and §6.
> Scope: only the project's own environment (local code + JVM/Robolectric tests). No attacks on third parties, destructive tests, or denial of service.
> **Notice: this AI review does not replace a professional pentest.**

## 1. Verification of the planned mitigations (STRIDE, 03-architecture §5)

| Threat | Planned mitigation | Verification | Evidence |
|---|---|---|---|
| Spoofing | No IPC/network; `exported=false` except launcher + boot | Confirmed | `AndroidManifest.xml`: `AlarmReceiver exported=false`; `MainActivity` only `LEANBACK_LAUNCHER`; no `INTERNET` |
| Tampering | Settings in private DataStore; no network backup | Confirmed | `allowBackup=false`; DataStore in the app's files dir (`tvsc_settings`) |
| Repudiation | N/A (no accounts/transactions) | N/A | — |
| Info disclosure | No personal data; overlay does not capture input | Confirmed | `EffectsController`: `FLAG_NOT_TOUCHABLE or FLAG_NOT_FOCUSABLE`; LGPD: zero collection (01-requirements) |
| DoS | ≤2 alarms per window; idempotent rescheduling; overlay only draws when active | Confirmed | `ScheduleController.reschedule` cancels before arming; `EffectsController.clear()` removes the window (test `EffectsControllerTest`) |
| Elevation of privilege | Overlay and exact alarm granted by the user; non-exact degradation documented | Confirmed | `ScheduleController.set`: `canScheduleExactAlarms()` → fallback `setWindow` (ADR-002); permission UI flow (banner/dialog) |

## 2. OWASP Top 10 (2021) / ASVS review as checklist

| Item | Applicable? | Status | Evidence |
|---|---|---|---|
| A01 Access control | Yes (exported components) | OK with accepted risk S-01 | Manifest; receivers ignore extras (below) |
| A02 Cryptography | No | N/A | No secrets/keys; no network |
| A03 Injection | No | N/A | No SQL/eval/WebView; explicit intents (`Intent(context, AlarmReceiver::class.java)`) |
| A04 Design | Yes | OK | Least privilege: 3 justified permissions; overlay flags; no permanent services |
| A05 Configuration | Yes | OK + open item S-02 | `allowBackup=false`; no `debuggable` in release (release config in Stage 8) |
| A06 Vulnerable components | Yes | Manual review done; continuous scan pending (Stage 8) | List of pinned dependencies (below); advisory search with no confirmed CVE for the runtime set |
| A07 Identification/authentication | No | N/A | No accounts/session |
| A08 Software/data integrity | Yes | Partial | No dynamic loading; **release signature pending (Stage 8)** |
| A09 Logging/monitoring | Yes | OK | No `Log.`/`println`/`printStackTrace` in production code (grep) |
| A10 SSRF/etc. | No | N/A | No network, no URL fetching |

**Pinned runtime dependencies (APK):** `androidx.core:core-ktx 1.13.1`, `appcompat 1.7.0`, `activity-compose 1.9.2`, `lifecycle 2.8.7`, `compose ui/material3 1.7.0/1.3.0`, `datastore-preferences 1.1.1`. Test-only (Robolectric/coroutines-test/compose-test) do **not** end up in the APK. Public advisory search: no confirmed CVE for these versions; continuous automated verification (OSV/dependency-check) is left for the CI in Stage 8.

## 3. Malicious inputs and access to other users' resources (authorized environment)

| Input | Malice tested | Result |
|---|---|---|
| Percentages (slider/settings) | −50, 250, 999 | Clamp 0–100 (`SettingsTest`, `EffectsAlphaTest`, `HubViewModelTest`) — no NaN/overflow |
| Time minutes | −15 at 00:00, +15 at 23:45, 2000 | Limits 00:00/24:00 (`SettingsTest.stepTime`, `clampMinutes`) |
| Locale | "fr", "en-US" | Normalized to pt-BR/en (`SettingsTest.locale`) |
| Intent extras in receivers | manual broadcast with extras | Receivers do **not read** extras (`AlarmReceiver`, `BootReceiver`); they recompute from `Settings` + system clock |
| Access to another user's data | — | N/A: no ContentProvider, no IPC, no network; DataStore is private per UID |

## 4. Headers, CORS, rate limiting, limits, logs

- **Headers/CORS/rate limiting:** N/A — the app makes no network requests (no `INTERNET` in the manifest; RNF-05).
- **Size limits:** the only persistence is local key-value (Settings); no uploads.
- **Logs:** no production logs; nothing sensitive in stderr (tests do not log user data).

## 5. Secrets in code and history

- Grep for `api_key|secret|token|password|credential` in the source code: **no occurrence** (only library class names in build artifacts, irrelevant).
- Git was initialized at release **1.0.0** (GitHub repo `brutal-dev/TVSC`); continuous secret scanning (e.g.: gitleaks) is left for when there is CI (release open item).

## 6. Findings

| ID | Finding | Severity | Fix / acceptance | Retest |
|---|---|---|---|---|
| S-01 | `BootReceiver exported=true` accepts `BOOT_COMPLETED` forged by any app; effect: idempotent rescheduling of its own alarms (no data exposure) | Low | Accepted as risk (common practice; no confidentiality/integrity impact) | Code review + cancellation test (`ScheduleControllerTest`) |
| S-02 | Release signature and R8/minify not configured | Medium (release) | Release 1.0.0 distributes a **debug** APK (personal/test sideload); signing config + minify + secret scanning are left for a future formal distribution stage | Open (post-1.0.0 backlog) |
| S-03 | Debug build is `debuggable` by default | Low | Normal for dev; the APK published in release 1.0.0 is debug (sideload); a signed release does not exist yet | Open (post-1.0.0 backlog) |

**Open high/critical failures: none.** Remaining risks (S-01 accepted; S-02/S-03 post-1.0.0 backlog) recorded in STATUS.

## 7. Regression

Gate re-executed after the Stage 6 security/QA changes: `:app:testDebugUnitTest :core:test :app:lintDebug :app:assembleDebug` → BUILD SUCCESSFUL. Current count at release 1.0.0: **46 tests, 0 failures** (rounds 9–16 recorded in `06-testing.md`).

## 8. Screen health (analysis 2026-12-17, before release 1.0.0)

User's question: can the app compromise the device's screen health? **No — with the current design there is no direct risk:**

1. **Uniform translucent full-screen layer** — no static high-brightness patterns; burn-in/retention requires static content repeated for long periods, and the uniform dark overlay does not create a pattern.
2. **Does not change hardware brightness or backlight** — the dimming is purely visual (layer on top, without root). On **OLED/AMOLED**, reducing emission decreases pixel wear; on **LCD**, there is no effect on the backlight.
3. **`FLAG_NOT_TOUCHABLE`/`FLAG_NOT_FOCUSABLE`** — the layer never intercepts touch or focus.
4. **No residual layer** — at 0%/inactive the window is removed from WindowManager (D-12/RNF-07); since round 13 (singleton per process, ADR-007) there is no stacking between sessions; on process death, the windows disappear.
5. **Night filter is a visual tint** — no hardware filter, no additional flicker/PWM.

Residual considerations (not app defects): app UI left open and static for hours at high brightness is a generic risk for any static app — the dark theme (low emission) mitigates; the user can compensate for the feeling of darkness by increasing the TV's backlight (out of scope); scheduling applies the same uniform layer, with no additional risks.

## 9. Overlay visibility vs system windows (round 12, 2026-12-28)

User report (on their TV box): the overlay effect "stops for a few seconds" every time the box's Settings app is opened. On-device diagnosis via network adb (Kinhank G1, Android 14; round 10 forensics pattern): the `TYPE_APPLICATION_OVERLAY` window stays in the WindowManager and above the Settings window in z-order (`mBaseLayer=111000` > Settings' `21000`), but while Settings has focus WMS force-hides its surface by policy (`mPolicyVisibility=false`, `mForceHideNonSystemOverlayWindow=true`, `Surface: shown=false`, `mLastHidden=true`, `isOnScreen=false`); readiness returns automatically when Settings closes (A/B measured on the device — `isReadyForDisplay()` false only with Settings focused, true with the launcher or TVSC itself; the cached-app freezer and z-order were ruled out: `isFrozen=false`, `/proc/<pid>/status` = `S`).

**Root cause — platform security behavior, not an app defect:** the system Settings window carries `privateFlags |= SYSTEM_FLAG_HIDE_NON_SYSTEM_OVERLAY_WINDOWS` (with the session capability `mCanHideNonSystemOverlayWindows`); while it is visible, WMS keeps `mHidingNonSystemOverlayWindows` non-empty and calls `WindowState.setForceHideNonSystemOverlayWindowIfNeeded(true)` on every non-system overlay window (system-alert types from non-internal sessions) → `hide()` → policy visibility false → surface hidden. When Settings closes the flag clears and WMS `show()`s the overlay again. This is Android's anti-overlay-jacking protection (the same mechanism analyzed in CVE-2025-32349). The escape paths require system privileges (`mCanAddInternalSystemWindow`; `isSystemApplicationOverlay()` + `mCanCreateSystemApplicationOverlay`); the other alert types (`TYPE_TOAST`, system overlays) are blocked for apps targeting 35. **No app-side workaround exists**; the effect disappears only while the system window is on screen and returns automatically when it closes. Recorded so future rounds do not re-investigate this as a TVSC defect.