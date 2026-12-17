# ADR-005 — Language switch via `AppCompatDelegate.setApplicationLocales`

- **Status:** Accepted.
- **Context:** RF-07 requires immediate pt-BR/en switching through the UI, without depending on the system language.
- **Decision:** Android resources (`values/`, `values-en/`) + `AppCompatDelegate.setApplicationLocales` (appcompat 1.6+; verified).
- **Consequences:** runtime switch without manually recreating the process; locale persistence in `Settings` + auto-reapply via `getApplicationLocales`.