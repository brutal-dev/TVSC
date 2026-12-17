# ADR-001 — Brilho via overlay escuro, não via hardware

- **Status:** Aceito (2026-12-16, aprovação Etapa 1).
- **Contexto:** apps comuns não têm acesso ao brilho real do sistema sem root/permissão de sistema (fora de escopo).
- **Decisão:** controlamos o brilho com uma janela de overlay (`TYPE_APPLICATION_OVERLAY`) desenhada sobre a tela; o filtro noturno usa a mesma camada.
- **Consequências:** funciona em qualquer Android TV 9+ sem root; o usuário precisa conceder `SYSTEM_ALERT_WINDOW` (fluxo de orientação na UI); brilho não afeta o backlight (limitação aceita pelo usuário).