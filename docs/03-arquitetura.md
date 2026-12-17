# 03 — Arquitetura: TV Screen Control

> Etapa 3. Entrada: `docs/01-requisitos.md` (aprovado) e `docs/02-ux-ui.md` (aprovado).
> Fatos de plataforma verificados na documentação oficial (Context7, 2026-12-16): `TYPE_APPLICATION_OVERLAY` (API 26+), `SCHEDULE_EXACT_ALARM` (API 31+, concedida pelo usuário), `AppCompatDelegate.setApplicationLocales` (appcompat 1.6+), Compose `KeyEvent`/`onPreviewKeyEvent` para D-pad, Preferences DataStore.
> **Versões fixadas e validadas por build real (Etapa 4):** Gradle **9.5** (wrapper; AGP 8.x é incompatível com Gradle ≥9.6 conforme doc oficial), AGP **8.13.0**, Kotlin **2.2.0** (compatível com Gradle ≥8.14), Compose UI/Material3 **1.7.0/1.3.0**, DataStore **1.1.1**, `compileSdk 35`, `minSdk 28`, `targetSdk 35`, JVM target 21 (JDK 25 na máquina).

## 1. Stack proposta (com justificativa e alternativa)

| Camada | Escolha | Justificativa | Alternativa descartada |
|---|---|---|---|
| Linguagem | Kotlin | Padrão oficial Android; suporte completo a Compose | Java (menos idiomático p/ StateFlow) |
| UI | Jetpack Compose | D-pad viável: `KeyEvent` chega ao foco e `Modifier.onPreviewKeyEvent` permite interceptar (verificado); 10-foot UI sem toque; menos boilerplate de focus que Views | Views + Leanback (focus engine mais pesado, mais código de D-pad) |
| Persistência | Preferences DataStore | Key-value assíncrono e type-safe; substituto recomendado (verificado) | SharedPreferences (sync, I/O na main thread) |
| i18n | Recursos Android + `AppCompatDelegate.setApplicationLocales` | Troca de idioma em runtime sem recriar processo (verificado, appcompat 1.6+) | Override manual de `Configuration` (frágil) |
| Agendamento | `AlarmManager` exato | RNF-06 exige tolerância ≤1 min em background; exato é o único mecanismo que garante (verificado) | WorkManager (período mínimo ~15 min — viola RNF-06) |
| Efeito visual | `WindowManager` + `TYPE_APPLICATION_OVERLAY` | Brilho real exige root (fora de escopo); overlay é a decisão do usuário (premissa 1); API 26+ (verificado) | Ajuste de brilho de hardware (impossível sem root) |
| DI / módulos | Sem framework DI; **módulo único** `app` | App pequeno; DI adiciona acoplamento sem benefício | Hilt (overkill) |

**Mínimo:** `minSdk 28` (Android TV 9, requisito). `targetSdk`: a fixar no scaffolding (não verificado aqui).

## 2. Arquitetura (a mais simples que atende aos RNF)

Um processo, três componentes coordenados por estado compartilhado (StateFlow), dependências em uma direção:

```
ui (Compose)  ──▶  viewmodels  ──▶  settings (DataStore: SettingsRepository)
      │                 │
      │                 ├──▶  effects (EffectsController: janela de overlay + filtro)
      │                 └──▶  schedule (ScheduleController: AlarmManager + receivers)
      └─ boot receiver ──▶ schedule (reprograma após reboot/permissão concedida)
```

- **SettingsRepository:** única fonte de verdade (`Settings`); grava via DataStore; emite `StateFlow<Settings>`.
- **EffectsController:** dono da janela de overlay (`TYPE_APPLICATION_OVERLAY`) e do filtro noturno; aplica/remove conforme `Settings` + janela ativa; clamp RN-03; RN-04 (ajuste manual durante janela vale até a próxima ativação). **Singleton por processo (ADR-007):** a janela pertence ao processo — instância compartilhada via `EffectsController.instance(context)` evita empilhamento em "sair e voltar" (rodada 13).
- **ScheduleController:** agenda alarmes exatos para início/fim; ao disparar, pede a EffectsController aplicar/reverter; reprograma em boot e quando a permissão de alarme exato é concedida.
- **ui:** Hub (3 zonas) + dialog de permissão; navegação D-pad via key events; nada de lógica de negócio.

Sem filas, cache, rede ou microservices (RNF-05: sem internet; nenhum requisito justifica mais complexidade).

## 3. Modelo de dados

Entidade única `Settings` (linha única, sem índices; retenção: local, sem dados pessoais — LGPD):

| Campo | Tipo | Restrição |
|---|---|---|
| `brightness` | Int | 0–100 (RN-03) |
| `nightEnabled` | Boolean | |
| `nightIntensity` | Int | 0–100 |
| `scheduleEnabled` | Boolean | |
| `startMinutes` | Int | 0–1439, passo 30 (RN-01: janela pode cruzar meia-noite) |
| `endMinutes` | Int | 0–1439, passo 30 |
| `windowNightIntensity` | Int | 0–100 |
| `windowBrightness` | Int | 0–100 |
| `locale` | String | "pt-BR" \| "en" |

A concessão de overlay/alarme exato é **estado de runtime** (não persistido): consultada via `Settings.canDrawOverlays` / `AlarmManager.canScheduleExactAlarms`.

## 4. Contrato da API

**Não há API HTTP** (RNF-05: sem internet, sem telemetria). OpenAPI: N/A. O "contrato" interno entre componentes é o interface abaixo (fixado para a Etapa 4):

```kotlin
interface SettingsRepository { val settings: StateFlow<Settings>; suspend fun update(patch: SettingsPatch) }
interface EffectsController { fun apply(settings: Settings, windowActive: Boolean) }
interface ScheduleController { fun reschedule(settings: Settings) }  // chama EffectsController via alarm
```

## 5. Modelo de ameaças (STRIDE)

Ativos: `Settings` (integridade), permissão de overlay (abuso por terceiros é fora do nosso controle), ausência de dados pessoais.

| Ameaça | Relevância | Mitigação |
|---|---|---|
| Spoofing | Baixa | Sem IPC/rede; componentes `exported=false` (exceto launcher + receivers de alarme/boot) |
| Tampering | Baixa | Settings em DataStore privado do app; sem backup em rede |
| Repudiation | N/A | Sem transações/contas |
| Info disclosure | Baixa | Nenhum dado pessoal; sem telemetria; overlay não captura entrada |
| DoS | Baixa | Alarmes limitados a 2 por janela; reprogramação idempotente; overlay só desenha quando ativo (RNF-07) |
| Elevation of privilege | Média | Overlay e alarme exato são permissões concedidas pelo usuário; app orienta concessão (banner/dialog) e degrada com fallback não-exato quando não concedido |

Permissões no manifest: `SYSTEM_ALERT_WINDOW`; `SCHEDULE_EXACT_ALARM` (31+, verificada; fallback `canScheduleExactAlarms==false` → alarme inexacto + reprogramação no foreground, documentado como degradação do RNF-06 até concessão).

## 6. RNF → decisão

| RNF | Decisão |
|---|---|
| 01 Desempenho | Compose + módulo único; overlay só desenha quando ativo; sem inicialização pesada (sem DI/rede) |
| 02 Latência efeitos | EffectsController aplica direto na janela (sem IPC extra); alvo ≤200ms por interação |
| 03 Compatibilidade | minSdk 28; `TYPE_APPLICATION_OVERLAY` (26+) e fallback de permissão de alarme (28–30 sem restrição) |
| 04 Acessibilidade | D-pad via key events + focus; contraste WCAG 2.2 AA já validado na Etapa 2 |
| 05 Segurança/privacidade | Sem internet/telemetria; única permissão de UI = overlay |
| 06 Confiabilidade agendamento | AlarmManager exato + reprogramação em boot/concessão; tolerância ≤1min |
| 07 Consumo | Overlay removido quando inativo; sem services permanentes em repouso |

## 7. Fatias de implementação (ligadas aos RF)

| Fatia | Conteúdo | RF/RNF |
|---|---|---|
| F1 | Scaffolding Gradle/Compose, tema/tokens, launcher, hub estático | RF-09 |
| F2 | SettingsRepository (DataStore) + clamp RN-01/03 | RF-06 |
| F3 | EffectsController overlay + slider brilho + fluxo de permissão (banner/dialog) | RF-01, RNF-02/07 |
| F4 | Modo noturno (toggle + intensidade) | RF-02 |
| F5 | UI de agendamento (steppers +/− 30min, salvar, chip) | RF-03 |
| F6 | ScheduleController (alarmes exatos, boot, janela cruzar meia-noite, RN-04) | RF-04/05, RNF-06 |
| F7 | i18n pt-BR/en via appcompat locales | RF-07 |
| F8 | Polimento D-pad completo + rodapé/safe area | RF-08, RNF-04 |

## 8. ADRs

Decisões registradas em `docs/adr/`: ADR-001 (overlay vs brilho de hardware), ADR-002 (AlarmManager vs WorkManager), ADR-003 (Compose vs Views para TV), ADR-004 (DataStore vs SharedPreferences), ADR-005 (locales via appcompat), ADR-006 (módulo único sem DI), ADR-007 (overlay singleton por processo).