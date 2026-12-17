# ADR-002 — Exact AlarmManager for scheduling

- **Status:** Accepted.
- **Context:** RNF-06 requires triggering in the background with tolerance ≤1 minute. WorkManager has a minimum period of ~15 min and does not guarantee punctuality.
- **Decision:** exact `AlarmManager` (`setExactAndAllowWhileIdle`) for window start/end; rescheduling on BOOT_COMPLETED and when the exact permission is granted.
- **Consequences:** on API 31+ requires `SCHEDULE_EXACT_ALARM` (user grant; verified in the official docs). Without the grant: inexact fallback + rescheduling in the foreground (temporary degradation of RNF-06, communicated in the UI).