# ADR-005 — Troca de idioma via `AppCompatDelegate.setApplicationLocales`

- **Status:** Aceito.
- **Contexto:** RF-07 exige troca imediata de pt-BR/en pela UI, sem depender do idioma do sistema.
- **Decisão:** recursos Android (`values/`, `values-en/`) + `AppCompatDelegate.setApplicationLocales` (appcompat 1.6+; verificado).
- **Consequências:** troca em runtime sem recriar processo manualmente; persistência do locale em `Settings` + auto-reapply em `getApplicationLocales`.