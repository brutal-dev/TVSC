# 07 — Segurança: TV Screen Control

> Etapa 7. Entrada: `docs/03-arquitetura.md` §5 (modelo de ameaças STRIDE) e §6.
> Escopo: somente o ambiente do próprio projeto (código local + testes JVM/Robolectric). Nada de ataques a terceiros, testes destrutivos ou negação de serviço.
> **Aviso: esta revisão por IA não substitui um pentest profissional.**

## 1. Verificação das mitigações previstas (STRIDE, 03-arquitetura §5)

| Ameaça | Mitigação prevista | Verificação | Evidência |
|---|---|---|---|
| Spoofing | Sem IPC/rede; `exported=false` exceto launcher + boot | Confirmado | `AndroidManifest.xml`: `AlarmReceiver exported=false`; `MainActivity` só `LEANBACK_LAUNCHER`; sem `INTERNET` |
| Tampering | Settings em DataStore privado; sem backup em rede | Confirmado | `allowBackup=false`; DataStore no files dir do app (`tvsc_settings`) |
| Repudiation | N/A (sem contas/transações) | N/A | — |
| Info disclosure | Sem dados pessoais; overlay não captura entrada | Confirmado | `EffectsController`: `FLAG_NOT_TOUCHABLE or FLAG_NOT_FOCUSABLE`; LGPD: zero coleta (01-requisitos) |
| DoS | ≤2 alarmes por janela; reprogramação idempotente; overlay só desenha quando ativo | Confirmado | `ScheduleController.reschedule` cancela antes de armar; `EffectsController.clear()` remove a janela (teste `EffectsControllerTest`) |
| Elevation of privilege | Overlay e alarme exato concedidos pelo usuário; degradação não-exata documentada | Confirmado | `ScheduleController.set`: `canScheduleExactAlarms()` → fallback `setWindow` (ADR-002); fluxo de permissão UI (banner/dialog) |

## 2. Revisão OWASP Top 10 (2021) / ASVS como checklist

| Item | Applicável? | Status | Evidência |
|---|---|---|---|
| A01 Controle de acesso | Sim (componentes exportados) | OK com risco aceito S-01 | Manifest; receivers ignoram extras (abaixo) |
| A02 Criptografia | Não | N/A | Sem segredos/chaves; sem rede |
| A03 Injeção | Não | N/A | Sem SQL/eval/WebView; intents explícitos (`Intent(context, AlarmReceiver::class.java)`) |
| A04 Design | Sim | OK | Least privilege: 3 permissões justificadas; overlay flags; sem services permanentes |
| A05 Configuração | Sim | OK + pendência S-02 | `allowBackup=false`; sem `debuggable` em release (config release na Etapa 8) |
| A06 Componentes vulneráveis | Sim | Revisão manual feita; scan contínuo pendente (Etapa 8) | Lista de dependências fixadas (abaixo); busca de advisories sem CVE confirmado para o set runtime |
| A07 Identificação/autenticação | Não | N/A | Sem contas/sessão |
| A08 Integridade de software/dados | Sim | Parcial | Sem dynamic loading; **assinatura de release pendente (Etapa 8)** |
| A09 Logs/monitoramento | Sim | OK | Nenhum `Log.`/`println`/`printStackTrace` no código de produção (grep) |
| A10 SSRF/etc. | Não | N/A | Sem rede, sem fetch de URLs |

**Dependências runtime fixadas (APK):** `androidx.core:core-ktx 1.13.1`, `appcompat 1.7.0`, `activity-compose 1.9.2`, `lifecycle 2.8.7`, `compose ui/material3 1.7.0/1.3.0`, `datastore-preferences 1.1.1`. Test-only (Robolectric/coroutines-test/compose-test) **não** entram no APK. Busca de advisories públicos: nenhum CVE confirmado para essas versões; a verificação automatizada contínua (OSV/dependency-check) fica para o CI da Etapa 8.

## 3. Entradas maliciosas e acesso a recursos de outros usuários (ambiente autorizado)

| Entrada | Malícia testada | Resultado |
|---|---|---|
| Percentuais (slider/settings) | −50, 250, 999 | Clamp 0–100 (`SettingsTest`, `EffectsAlphaTest`, `HubViewModelTest`) — sem NaN/overflow |
| Minutos dos horários | −30 em 00:00, +30 em 23:30, 2000 | Limites 00:00/24:00 (`SettingsTest.stepTime`, `clampMinutes`) |
| Locale | "fr", "en-US" | Normalizado p/ pt-BR/en (`SettingsTest.locale`) |
| Intent extras em receivers | broadcast manual com extras | Receivers **não leem** extras (`AlarmReceiver`, `BootReceiver`); recomputam de `Settings` + relógio do sistema |
| Acesso a dados de outro usuário | — | N/A: sem ContentProvider, sem IPC, sem rede; DataStore é privado por UID |

## 4. Cabeçalhos, CORS, rate limiting, limites, logs

- **Cabeçalhos/CORS/rate limiting:** N/A — o app não faz nenhuma requisição de rede (sem `INTERNET` no manifest; RNF-05).
- **Limites de tamanho:** única persistência é key-value local (Settings); sem uploads.
- **Logs:** nenhum log de produção; nada sensível em stderr (tests não logam dados do usuário).

## 5. Segredos no código e no histórico

- Grep por `api_key|secret|token|password|credential` no código-fonte: **nenhum occurrence** (apenas nomes de classes de biblioteca em artefatos de build, irrelevantes).
- O git foi inicializado no release **1.0.0** (repositório GitHub `brutal-dev/TVSC`); secret scanning contínuo (ex.: gitleaks) fica para quando houver CI (pendência de release).

## 6. Achados

| ID | Achado | Severidade | Correção / aceite | Reteste |
|---|---|---|---|---|
| S-01 | `BootReceiver exported=true` aceita `BOOT_COMPLETED` forjado por qualquer app; efeito: reprogramação idempotente dos próprios alarmes (sem exposição de dados) | Baixa | Aceito como risco (prática comum; sem impacto de confidencialidade/integridade) | Revisão de código + teste de cancelamento (`ScheduleControllerTest`) |
| S-02 | Assinatura de release e R8/minify não configurados | Média (release) | O release 1.0.0 distribui APK de **debug** (sideload pessoal/teste); signing config + minify + secret scanning ficam para uma etapa futura de distribuição formal | Aberto (backlog pós-1.0.0) |
| S-03 | Build de debug é `debuggable` por padrão | Baixa | Normal para dev; o APK publicado no release 1.0.0 é debug (sideload); release assinado não existe ainda | Aberto (backlog pós-1.0.0) |

**Falhas altas/críticas abertas: nenhuma.** Riscos restantes (S-01 aceito; S-02/S-03 backlog pós-1.0.0) registrados no STATUS.

## 7. Regressão

Gate re-executado após as mudanças de segurança/QA da Etapa 6: `:app:testDebugUnitTest :core:test :app:lintDebug :app:assembleDebug` → BUILD SUCCESSFUL. Contagem atual no release 1.0.0: **46 testes, 0 falhas** (rodadas 9–16 registradas em `06-testes.md`).

## 8. Saúde da tela (análise 2026-12-17, antes do release 1.0.0)

Pergunta do usuário: o app pode comprometer a saúde da tela do dispositivo? **Não — pelo desenho atual não há risco direto:**

1. **Camada translúcida uniforme em tela cheia** — sem padrões estáticos de alto brilho; burn-in/retention exige conteúdo estático repetido por longos períodos, e a overlay escura uniforme não cria padrão.
2. **Não altera brilho de hardware nem backlight** — o escurecimento é puramente visual (camada por cima, sem root). Em **OLED/AMOLED**, reduzir a emissão diminui o desgaste dos pixels; em **LCD**, não há efeito sobre o backlight.
3. **`FLAG_NOT_TOUCHABLE`/`FLAG_NOT_FOCUSABLE`** — a camada nunca intercepta toque ou foco.
4. **Sem camada residual** — com 0%/inativo a janela é removida do WindowManager (D-12/RNF-07); desde a rodada 13 (singleton por processo, ADR-007) não há empilhamento entre sessões; com morte do processo, as janelas somem.
5. **Filtro noturno é tint visual** — sem filtro de hardware, sem flicker/PWM adicional.

Considerações residuais (não são defeito do app): UI do app aberta e estática por horas em brilho alto é risco genérico de qualquer app estático — o tema escuro (emissão baixa) mitiga; usuário pode compensar a sensação de escuro aumentando o backlight da TV (fora do escopo); o agendamento aplica a mesma camada uniforme, sem riscos adicionais.