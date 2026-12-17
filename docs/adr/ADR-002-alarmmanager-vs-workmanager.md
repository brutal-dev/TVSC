# ADR-002 — AlarmManager exato para o agendamento

- **Status:** Aceito.
- **Contexto:** RNF-06 exige disparo em background com tolerância ≤1 minuto. WorkManager tem período mínimo ~15 min e não garante pontualidade.
- **Decisão:** `AlarmManager` exato (`setExactAndAllowWhileIdle`) para início/fim da janela; reprogramação em BOOT_COMPLETED e quando a permissão exata é concedida.
- **Consequências:** em API 31+ exige `SCHEDULE_EXACT_ALARM` (concessão do usuário; verificada na doc oficial). Sem a concessão: fallback inexacto + reprogramação no foreground (degradação temporária do RNF-06, comunicada na UI).