# ADR-001 — Brightness via dark overlay, not via hardware

- **Status:** Accepted (2026-12-16, Stage 1 approval).
- **Context:** regular apps do not have access to the real system brightness without root/system permission (out of scope).
- **Decision:** we control brightness with an overlay window (`TYPE_APPLICATION_OVERLAY`) drawn over the screen; the night filter uses the same layer.
- **Consequences:** works on any Android TV 9+ without root; the user needs to grant `SYSTEM_ALERT_WINDOW` (guidance flow in the UI); brightness does not affect the backlight (limitation accepted by the user).