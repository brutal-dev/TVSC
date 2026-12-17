# ADR-004 — Preferences DataStore para persistência

- **Status:** Aceito.
- **Contexto:** RF-06 (persistência entre sessões/reboots); SharedPreferences faz I/O síncrono na thread principal.
- **Decisão:** Preferences DataStore (key-value assíncrono, type-safe; verificado na doc oficial).
- **Consequências:** entidade única `Settings` com StateFlow; sem índices (linha única); sem dados pessoais (LGPD).