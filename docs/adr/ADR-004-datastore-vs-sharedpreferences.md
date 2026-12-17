# ADR-004 — Preferences DataStore for persistence

- **Status:** Accepted.
- **Context:** RF-06 (persistence across sessions/reboots); SharedPreferences does synchronous I/O on the main thread.
- **Decision:** Preferences DataStore (async, type-safe key-value; verified in the official docs).
- **Consequences:** single entity `Settings` with StateFlow; no indexes (single row); no personal data (LGPD).