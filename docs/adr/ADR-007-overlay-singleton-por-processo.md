# ADR-007 — Overlay window: singleton per process

- **Date:** 2026-12-17
- **Status:** Accepted (post-SDLC review, round 13)

## Context

The overlay window (`TYPE_APPLICATION_OVERLAY`) belongs to the app's **process**, not to the
Activity/ViewModel. With `EffectsController` instantiated per ViewModel (ADR-006), the
"leave and return" flow with the process cached left the old window in the WindowManager
(no cleanup hook on Activity death) and the new ViewModel created a **second**
window: duplicated tint ("intensity levels increase when returning") and, with all
settings at 0%, the transparent window kept night mode applied
(bug reported by the user on 2026-12-17).

## Decision

`EffectsController` becomes a **singleton per `applicationContext`**
(`EffectsController.instance(context)`); `HubViewModel` consumes the shared instance.
On relaunch (process cached) the same window is reused — alphas repositioned
*in place* ("only apply what changed"); `clear()` (all 0 / inactive) actually removes the
window; on process death the WM discards the windows naturally.

## Consequences

- No overlay stacking on leave/return; settings preserved (RF-06).
- The overlay stays active in the background for scheduling (RF-04/05) — the window
  survives the Activity as long as the process lives.
- Instance identity regression test in `EffectsControllerTest`; visual
  verification on an emulator (average RGB before/after leave-return ≈ identical).

## Rejected alternatives

- Removing the overlay in `onStop`: breaks RF-04/05 (background effects).
- Window per Activity: keeps the leak/stacking (cause of the bug).