# 03 — Architecture: TV Screen Control

> Stage 3. Inputs: `docs/01-requirements.md` (approved) and `docs/02-ux-ui.md` (approved).
> Platform facts verified in the official documentation (Context7, 2026-12-16): `TYPE_APPLICATION_OVERLAY` (API 26+), `SCHEDULE_EXACT_ALARM` (API 31+; **not pre-granted on fresh installs of apps targeting API 33+** — official alarms doc, verified 2026-12-22 during D-21; `USE_EXACT_ALARM`, API 33+, is auto-granted and not revocable), `AppCompatDelegate.setApplicationLocales` (appcompat 1.6+), Compose `KeyEvent`/`onPreviewKeyEvent` for D-pad, Preferences DataStore.
> **Versions pinned and validated by a real build (Stage 4):** Gradle **9.5** (wrapper; AGP 8.x is incompatible with Gradle ≥9.6 per official docs), AGP **8.13.0**, Kotlin **2.2.0** (compatible with Gradle ≥8.14), Compose UI/Material3 **1.7.0/1.3.0**, DataStore **1.1.1**, `compileSdk 35`, `minSdk 28`, `targetSdk 35`, JVM target 21 (JDK 25 on the machine).

## 1. Proposed stack (with rationale and alternative)

| Layer | Choice | Rationale | Rejected alternative |
|---|---|---|---|
| Language | Kotlin | Official Android standard; full Compose support | Java (less idiomatic for StateFlow) |
| UI | Jetpack Compose | D-pad feasible: `KeyEvent` reaches the focus and `Modifier.onPreviewKeyEvent` allows interception (verified); 10-foot UI without touch; less focus boilerplate than Views | Views + Leanback (heavier focus engine, more D-pad code) |
| Persistence | Preferences DataStore | Async, type-safe key-value; recommended replacement (verified) | SharedPreferences (sync, I/O on the main thread) |
| i18n | Android resources + `AppCompatDelegate.setApplicationLocales` | Runtime language switch without recreating the process (verified, appcompat 1.6+) | Manual `Configuration` override (fragile) |
| Scheduling | Exact `AlarmManager` | RNF-06 requires tolerance ≤1 min in background; exact is the only mechanism that guarantees it (verified) | WorkManager (minimum period ~15 min — violates RNF-06) |
| Visual effect | `WindowManager` + `TYPE_APPLICATION_OVERLAY` | Real brightness requires root (out of scope); overlay is the user's decision (assumption 1); API 26+ (verified) | Hardware brightness adjustment (impossible without root) |
| DI / modules | No DI framework; **single module** `app` | Small app; DI adds coupling without benefit | Hilt (overkill) |

**Minimum:** `minSdk 28` (Android TV 9, requirement). `targetSdk`: to be set in the scaffolding (not verified here).

## 2. Architecture (the simplest one that meets the RNF)

One process, three components coordinated by shared state (StateFlow), dependencies in one direction:

```
ui (Compose)  ──▶  viewmodels  ──▶  settings (DataStore: SettingsRepository)
      │                 │
      │                 ├──▶  effects (EffectsController: overlay window + filter)
      │                 └──▶  schedule (ScheduleController: AlarmManager + receivers)
      └─ boot receiver ──▶ schedule (reschedules after reboot/permission granted)
```

- **SettingsRepository:** single source of truth (`Settings`); writes via DataStore; emits `StateFlow<Settings>`.
- **EffectsController:** owner of the overlay window (`TYPE_APPLICATION_OVERLAY`) and of the night filter; applies/removes according to `Settings` + active window; clamp RN-03; RN-04 (manual adjustment during the window lasts until the next activation). **Singleton per process (ADR-007):** the window belongs to the process — a shared instance via `EffectsController.instance(context)` avoids stacking on "leave and return" (round 13).
- **ScheduleController:** schedules exact alarms for start/end; when triggered, asks EffectsController to apply/revert; reschedules on boot and when the exact alarm permission is granted.
- **ui:** Hub (3 zones) + permission dialog; D-pad navigation via key events; no business logic.

No queues, cache, network, or microservices (RNF-05: no internet; no requirement justifies more complexity).

## 3. Data model

Single entity `Settings` (single row, no indexes; retention: local, no personal data — LGPD):

| Field | Type | Constraint |
|---|---|---|
| `brightness` | Int | 0–100 (RN-03) |
| `nightEnabled` | Boolean | |
| `nightIntensity` | Int | 0–100 |
| `scheduleEnabled` | Boolean | |
| `startMinutes` | Int | 0–1439, step 30 (RN-01: window can cross midnight) |
| `endMinutes` | Int | 0–1439, step 30 |
| `windowNightIntensity` | Int | 0–100 |
| `windowBrightness` | Int | 0–100 |
| `locale` | String | "pt-BR" \| "en" |

Overlay/exact alarm granting is **runtime state** (not persisted): queried via `Settings.canDrawOverlays` / `AlarmManager.canScheduleExactAlarms`.

## 4. API contract

**There is no HTTP API** (RNF-05: no internet, no telemetry). OpenAPI: N/A. The internal "contract" between components is the interface below (fixed for Stage 4):

```kotlin
interface SettingsRepository { val settings: StateFlow<Settings>; suspend fun update(patch: SettingsPatch) }
interface EffectsController { fun apply(settings: Settings, windowActive: Boolean) }
interface ScheduleController { fun reschedule(settings: Settings) }  // calls EffectsController via alarm
```

## 5. Threat model (STRIDE)

Assets: `Settings` (integrity), overlay permission (abuse by third parties is out of our control), absence of personal data.

| Threat | Relevance | Mitigation |
|---|---|---|
| Spoofing | Low | No IPC/network; components `exported=false` (except launcher + boot + exact-alarm-permission receivers — the latter receive system broadcasts; forgery benign: idempotent reschedule) |
| Tampering | Low | Settings in the app's private DataStore; no network backup |
| Repudiation | N/A | No transactions/accounts |
| Info disclosure | Low | No personal data; no telemetry; overlay does not capture input |
| DoS | Low | Alarms limited to 2 per window; idempotent rescheduling; overlay only draws when active (RNF-07) |
| Elevation of privilege | Medium | Overlay is a user-granted permission (app guides granting via banner/dialog); exact alarms: `USE_EXACT_ALARM` auto-granted on API 33+ (D-21 — user-specified, time-critical window); non-exact fallback remains when `canScheduleExactAlarms==false` |

Permissions in the manifest: `SYSTEM_ALERT_WINDOW`; `SCHEDULE_EXACT_ALARM` (31+, checked; fallback `canScheduleExactAlarms==false` → inexact alarm + rescheduling in the foreground, documented as RNF-06 degradation until granted); `USE_EXACT_ALARM` (33+, auto-granted, not revocable — **D-21**: fresh installs targeting API 33+ do not get `SCHEDULE_EXACT_ALARM` pre-granted and Android TV has no "Alarms & reminders" screen to grant it manually, so without `USE_EXACT_ALARM` every alarm degraded to inexact and background scheduling only fired when the app was opened).

## 6. RNF → decision

| RNF | Decision |
|---|---|
| 01 Performance | Compose + single module; overlay only draws when active; no heavy initialization (no DI/network) |
| 02 Effect latency | EffectsController applies directly in the window (no extra IPC); target ≤200ms per interaction |
| 03 Compatibility | minSdk 28; `TYPE_APPLICATION_OVERLAY` (26+) and alarm permission fallback (28–30 unrestricted) |
| 04 Accessibility | D-pad via key events + focus; WCAG 2.2 AA contrast already validated in Stage 2 |
| 05 Security/privacy | No internet/telemetry; only UI permission = overlay |
| 06 Scheduling reliability | Exact AlarmManager + rescheduling on boot/grant; tolerance ≤1min |
| 07 Resource usage | Overlay removed when inactive; no permanent services at rest |

## 7. Implementation slices (linked to the RF)

| Slice | Content | RF/RNF |
|---|---|---|
| F1 | Gradle/Compose scaffolding, theme/tokens, launcher, static hub | RF-09 |
| F2 | SettingsRepository (DataStore) + clamp RN-01/03 | RF-06 |
| F3 | EffectsController overlay + brightness slider + permission flow (banner/dialog) | RF-01, RNF-02/07 |
| F4 | Night mode (toggle + intensity) | RF-02 |
| F5 | Scheduling UI (steppers +/− 30min, save, chip) | RF-03 |
| F6 | ScheduleController (exact alarms, boot, window crossing midnight, RN-04) | RF-04/05, RNF-06 |
| F7 | i18n pt-BR/en via appcompat locales | RF-07 |
| F8 | Full D-pad polish + footer/safe area | RF-08, RNF-04 |

## 8. ADRs

Decisions recorded in `docs/adr/`: ADR-001 (overlay vs hardware brightness), ADR-002 (AlarmManager vs WorkManager), ADR-003 (Compose vs Views for TV), ADR-004 (DataStore vs SharedPreferences), ADR-005 (locales via appcompat), ADR-006 (single module without DI), ADR-007 (overlay singleton per process).