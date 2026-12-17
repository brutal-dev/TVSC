# Status — TV Screen Control

## Etapa atual
- **SDLC encerrado na Etapa 7** (Etapa 8 dispensada por decisão do usuário, 2026-12-16). Etapa 7 aprovada com riscos aceitos.

## Aprovado
- **Etapa 1 (requisitos):** `docs/01-requisitos.md`.
- **Etapa 2 (UX/UI):** layout + revisões aprovadas (botões `−` vermelho / `+` azul WCAG AA; estados hover/onclick/selected em todas as classes; ícone reimaginado; semântica dia/noite).
- **Etapa 3 (Arquitetura):** `docs/03-arquitetura.md` + ADR-001..006; versões validadas (Gradle 9.5, AGP 8.13.0, Kotlin 2.2.0).
- **Etapa 4 (Backend):** `core` 15/15 testes; `EffectsController` overlay; `ScheduleController` + receivers; APK + lint + testes passando.
- **Etapa 5 (Frontend):** hub Compose + render set + fontes/segmento corrigidos (feedback do usuário 2026-12-16: slider 0% ok, segmento "deixar desse jeito", statusOff #707B8C mantido).
- **Etapa 6 (QA):** `docs/06-testes.md` — matriz completa, 36 testes 0 falhas, defeitos D-01..D-06 corrigidos; roteiro manual §3 pendente de hardware (aceite registrado).
- **Etapa 7 (Segurança):** `docs/07-seguranca.md` — aprovada; **riscos S-01/S-02/S-03 aceitos pelo usuário (2026-12-16)**; nenhuma falha alta/crítica.

## Etapa 5 — implementado (histórico)
- Tokens (`ui/theme/Tokens.kt`) e componentes com estados default/hover(foco)/pressed/selected (`ui/components/Controls.kt`, `Icons.kt`).
- Hub Compose (`ui/hub/HubScreen.kt` + `HubViewModel.kt`): 3 zonas, topbar (chip + segmento PT/EN), banner de permissão, dialog, steppers ±30 min, D-pad (setas/OK), i18n pt/en via `AppCompatDelegate.setApplicationLocales`.
- **Correção de etapa anterior registrada:** idioma salvo não era aplicado no startup — `MainActivity` agora carrega o locale do DataStore antes do `setContent` (RF-08).
- **Tipografia implementada (pedido do usuário 2026-12-16):** títulos em **Google Sans Flex Bold** (OFL 1.1; instância estática wght=700 em `res/font/google_sans_flex_bold.ttf`; OFL.txt + TRADEMARKS.md empacotados em `assets/`); descrições/labels em Roboto (fonte do sistema). Aplicada a title/heading/steppers/título do dialog.
- **Segmento PT|EN corrigido (pedido do usuário):** ring de seleção/foco com padding interno + clip por opção — barra accent solta na borda eliminada; estados conforme matriz da Etapa 2.
- **Causa raiz dos "anéis" indevidos (bug real corrigido):** `Modifier.border(width = 0.dp)` desenha **hairline de 1px** no Skia — os borders condicionais (`if (focus) 2.dp else 0.dp`) pintavam um anel na cor do controle mesmo sem foco/seleção (segmento, toggle, primário). Corrigido para modifier condicional (`.then(if (...) border else Modifier)`).
- **Geometria alinhada ao protótipo Figma (medido por pixel no PNG do prototype):** `radiusControl` 6→8dp; thumb do slider núcleo branco 16dp + ring 2dp (total 20dp); segmento selecionado = fundo `surface-focus` + **bracket accent no lado da seleção** (estilo do frame Figma), foco = ring completo.
- **Feedback do usuário (2026-12-16):** a aparência atual do slider em 0% ficou melhor (mantida); a linha/visual do segmento "pode deixar desse jeito" — **sem revisão** da matriz em `docs/02-ux-ui.md` (decisão registrada). `statusOff` permanece **#707B8C** (interpretado do feedback positivo do estado desativado; reversível em uma linha se o usuário pedir).
- **Token ajustado (RNF-04):** `statusOff` #5B6472 → #707B8C (componente não-texto ≥3:1 sobre surface/raised/track).
- Testes: 9/9 app (4 ViewModels + 4 Screen pt + 1 Screen en, Robolectric `GraphicsMode.NATIVE`) + 15/15 core; lint e `assembleDebug` passando.
- Render set persistido em `docs/screenshots/etapa-5/`: `hub-pt.png` (default), `hub-agendamento-ativo.png` (estado ativo), `hub-en.png` (inglês), `dialog-permissao.png` (cartão do dialog) — regenerados com fonte de títulos e segmento corrigidos; testes normalizam o estado do DataStore entre si.
- RNF-01 medido: latência mediana de interação 25 ms (≤200 ms).

## Auditoria de acessibilidade (RNF-04, WCAG 2.2 AA)
| Elemento | Cores | Razão | Resultado |
|---|---|---|---|
| Texto primário / surface | F7F1E3 / 10182B | 15.70:1 | passa |
| Texto primário / raised | F7F1E3 / 1B2233 | 14.09:1 | passa |
| Texto secundário / surface e raised | 9AA7BD / 10182B e 1B2233 | 7.27 / 6.53:1 | passa |
| Footer (textDisabled) / surface | 7D8896 / 10182B | 4.91:1 | passa |
| Label desabilitado / raised | 7D8896 / 1B2233 | 4.41:1 | isento (estado inativo, WCAG 1.4.3) |
| Texto do botão primário / accent | 10182B / FFC24B | 11.01:1 | passa |
| Chip ativo / raised | FFC24B / 1B2233 | 9.88:1 | passa |
| Stepper + / − sobre raised | 4DA3FF e F87171 / 1B2233 | 6.04 / 5.74:1 | passa |
| Chip inativo + trilha desativada (statusOff novo) / surface e track | 707B8C / 10182B e 232E45 | 4.13 / 3.17:1 | passa (≥3:1 componente) |
- Foco visível em todos os interativos (anel accent 2dp); alvo mínimo 32dp (stepper) ≥ 24dp; ordem de foco = ordem visual; nada comunicado apenas por cor (toggle tem texto On/Off).
- Não verificável em JVM: leitor de tela e navegação real por D-pad em TV — ficam para Etapa 6 (QA em dispositivo/emulador).

## Etapa 6 — QA (aguardando aprovação)
- `docs/06-testes.md`: matriz RF/RNF → critério → teste → resultado; cobertura de caminhos feliz, limites, permissões e dados extremos.
- Gate: **36 testes, 0 falhas** (app 18 + core 18) + lint + assemble; RNF-01 medido (mediana 26 ms); RNF-02 proxy <200 ms; RNF-06 gatilho de alarme ±5 s.
- Novos testes de QA: `EffectsAlphaTest` (core), `EffectsControllerTest`, `ScheduleControllerTest`, +4 no `HubViewModelTest` (RF-02/03/06/07).
- Defeitos D-01..D-06 corrigidos com regressão verde; **nenhum defeito alto/crítico aberto**.
- Roteiro manual §3 pronto para hardware Android TV/emulador (RF-08, RF-09 parcial, startup, agendamento em background, CPU em repouso).

## Etapa 7 — Segurança (aprovada; riscos aceitos pelo usuário 2026-12-16)
- `docs/07-seguranca.md`: mitigações STRIDE verificadas; revisão OWASP Top 10/ASVS; entradas maliciosas testadas (clamp, limites de horário, locale, extras de broadcast); logs/segredos verificados por grep; dependências revisadas.
- Achados: S-01 (boot receiver forjável, baixa, aceita), S-02 (assinatura release/R8 pendente Etapa 8), S-03 (debug build debuggable, normal). **Nenhuma falha alta/crítica.**
- Aviso registrado: revisão por IA não substitui pentest profissional.

## Correções do teste em dispositivo (2026-12-16/17, pós-SDLC — revisões das Etapas 4 e 5)
Usuário testou o APK na TV e reportou problemas; corrigidos e registrados como D-07..D-13 em `docs/06-testes.md`:
- **D-07 D-pad sem resposta (alta):** retry de foco inicial (padrão comprovado em TV reais) + `Key.Enter` em todos os controles. **Verificado em emulador Android TV (API 30 x86)**: foco inicial, `←/→` ajustam, `↓/←` movem foco, `OK` aciona.
- **D-08/D-09 ícone (média):** export do Figma → mipmaps + `android:icon`; **cantos arredondados embutidos no PNG** (raio 25%) + banner regenerado nas 5 densidades.
- **D-10 alarmes dentro da janela em horas não-transição (média, eficiência) — REVISÃO DA ETAPA 4, para revisão do usuário:** `ScheduleController.reschedule` armava tempo decorrido em vez da próxima transição. Correção de 1 linha + teste determinístico (evidência red→green).
- **D-11 inglês não funciona (alta):** `AppCompatDelegate.setApplicationLocales` (API < 33) só se aplica a delegates AppCompat ativos; `MainActivity` era `ComponentActivity`. Correção: `AppCompatActivity` + tema `Theme.AppCompat.NoActionBar`. **Verificado em emulador API 30:** startup aplica locale salvo, troca ao vivo PT→EN, persistência após restart.
- **D-12 overlay escurece com tudo em 0 (média):** `EffectsController` mantinha a janela no WM com alphas 0. Correção: alphas ≤ 0 → remove a janela (RNF-07). **Verificado em emulador:** janela ausente com tudo 0, presente a 10%, removida ao voltar a 0.
- **D-13 foco/selection invisível (média, usabilidade):** bbox de foco (fundo + anel 3dp) em slider/toggle; anéis 3dp nos demais; primário focado = anel navy (WCAG). Nota de design em `docs/02-ux-ui.md`.
- Gate re-executado: **39 testes, 0 falhas** (app 20 + core 18... incl. novo teste D-12) + lint + `assembleDebug` verdes. APK em `dist/TVSC-debug.apk` (25,7 MB).

## Rodada 2 pós-SDLC (2026-12-17): navegação por faixas, retorno ao usuário e foco visível
Pedido do usuário nesta sessão: navegação D-pad mais fácil (horizontal), TV do usuário é 4K, retorno tátil/sonoro + notificações flutuantes, e (condição para encerrar) atualizar documentação + subir o repo no GitHub.
- **RF-10 novo (registrado em `docs/01-requisitos.md`):** retorno tátil (háptico) + sonoro (clique do sistema) na ativação de controles; Toast para modo noturno on/off, agendamento on/off, salvar, janela inválida e permissão concedida/negada (`HubEvent`/`SharedFlow`).
- **D-14 (redesign, pedido do usuário):** hub de 3 colunas verticais → **3 faixas horizontais empilhadas** (título acima dos controles); faixa do Agendamento em 2 linhas (6 controles não cabem em 960dp); rolagem vertical como rede de segurança (banner + 540dp); ritmo compacto 16dp entre faixas para rodapé caber em 540dp. **Navegação determinística:** ↑/↓ por âncora de linha (FocusRequester + rastreamento `hasFocus` no container da linha); ←/→ geométrica dentro da linha; slider ajusta com ←/→ e sai com ↑/↓.
- **D-13 rodadas 2 a 7:** escala ~1.05 + anéis 4dp; bug do visual de foco (observador `onFocusChanged` depois de `focusable()`/dois observadores no mesmo nó recebiam `isFocused=false`) corrigido com observador único antes de `focusable()` + regressão por pixel; **r4:** escala removida do slider (empurrava as pontas para fora da tela — "layout quebrado"), mantida só em controles compactos; **r5:** painel de foco translúcido (45% alpha) com fade 120 ms + padding interno 12×5dp (feedback "suavizar transparência + aumentar padding"); **r6:** anel a 70% alpha (não sólido), padding interno 16×6dp, lacunas 8dp restauradas, cartão 14dp (feedback "anel ainda sólido + padding melhorado"); **r7:** breath in/out do painel/anel enquanto focado (knob `FocusFx.breathEnabled` desligado em testes JVM), painel 35% alpha + anel 60% alpha, espaço 10dp entre Início/Término (feedback "breath + transparência + espaço início/término").
- **D-15 (bug do usuário: "DOWN em Verificar novamente pula para Conforto noturno"):** banner/topbar entraram no grafo de linhas (rows −2/−1 com âncoras); retry de foco inicial para ao focar a linha 0; regressão em `HubScreenTest` + screenshots de emulador (slider → banner → slider). Gate 42/42.
- **D-13 rodada 8 + D-16 (feedback do usuário: "espaçamento +/− da hora + slider não sai pro vizinho"):** StepRow interno 4dp + caixa do tempo `wrapContentWidth`; slider libera ←/→ nas extremidades (0/100) para o foco escapar ao vizinho da linha; verificado em emulador (70→100, escape, 30→20 no vizinho). Gate 42/42. Esclarecimento resolvido: usuário confirmou que o comportamento atual (sliders da janela habilitam/desabilitam pelo click no toggle Ativar) é o desejado — o incidente era o foco que não escapava (D-16).
- **D-14r11 (bug do usuário: "só consigo mudar para o Brilho na janela se a Intensidade noturna estiver em 100%"):** sliders da janela viram sub-linhas virtuais do grafo ↑/↓ (↓/↑ alterna entre eles sem ritual de extremidade; âncoras próprias + `schedSub`); avisos de cabeçalho nas faixas quando os toggles estão desligados; Toast do RF-10 postado no main looper (NPE do compose-test em thread sem looper). Regressão em `HubScreenTest`; Gate 43/43.
- **D-14r12 (decisão do usuário: "aumentar/diminuir só quando o click no slider fosse feito, com agendamento ativado"):** modo de ajuste gated por OK nos sliders da janela — sem click, ←/→ navega entre os controles da linha (fim do "alternância só em 100%"); com click, ←/→ ajusta; sinal visual = painel tinta accent + anel 0.85 estável + valor em accent; rodapé menciona o gesto (pt/en). Regressão em `HubScreenTest` (com `await` para mutações assíncronas do VM); Gate 44/44.
- **D-14r13 (bug do usuário: "ao sair/voltar, intensidades aumentam; modo noturno persiste com tudo em 0%"):** janela de overlay vazava/empilhava entre sessões com processo em cache (controller por ViewModel); `EffectsController` agora é **singleton por processo** (ADR-007 novo); regressão de identidade em `EffectsControllerTest`; emulador: tint antes/depois idêntico (Δ RGB < 1) e configurações preservadas. Gate 45/45.
- **D-14r14 (decisão do usuário: chip Ativo/Inativo = efeito aplicado):** limiar 5% (brilho ≥5, noturno+intensidade ≥5, agendamento+slider janela ≥5); mutações do VM serializadas por Mutex (passo perdido com ←/→ repetido); regressão em `HubScreenTest`; Gate 46/46.
- **D-14r15 (decisão do usuário: filtro noturno também gated por click):** `clickToAdjust` no slider do filtro + rodapé "OK no slider: ajustar" (pt/en); verificado em emulador (n0/n1/n2); regressão JVM removida (busca geométrica instável em Robolectric, sem API de RequestFocus no compose-test 1.7). Gate 46/46.
- **D-14r16 (bug do usuário: "cada toque no D-pad altera 10% em vez de 5%"):** ←/→ do slider reagía ao par Down+Up (KeyUp pós-recomposição recalculava alvo → +10% timing-dependente); correção = somente `KeyDown` ajusta; repeat mantém scrub; debounce não necessário. Emulador: toque único → +5% exato. Gate 46/46.
- **Validação em emulador Android TV 4K:** 960×540dp (densidade 640 e override @320) e 1920×1080dp (override @160): faixas íntegras, rodapé visível, navegação linhas 0→3 determinística, Toast presente, rolagem de foco com banner, efeito da janela agendada dentro do horário (RF-04).
- Gate: **41 testes, 0 falhas** (app 23 + core 18) + lint + `assembleDebug`. Docs atualizados: 01 (RF-10), 02 (faixas/D-13/D-14), 06 (D-13r3/D-14/RF-10 + nota Robolectric).

## Rodada 3 pós-SDLC (2026-12-17): revisão pré-release 1.0.0 + bugs do usuário

Preparação do release 1.0.0 (repo `TVSC` + APK em `dist/`). A revisão de código pré-release encontrou falhas de agendamento em background; o usuário reportou 2 bugs de UI no teste. Correções registradas como D-17..D-19.

- **D-17 (revisão pré-release — agendamento em background, alta):** `AlarmReceiver`/`BootReceiver` liam as settings *default* (nunca chamavam `load()`), o que cancelava a cadeia de alarmes e descartava o agendamento do usuário; o receiver também bypassava o singleton do overlay (ADR-007). Correção **A1–A3**: receivers com `goAsync()` + `Dispatchers.Main`, `repo.load()` (persistidas), `EffectsController.instance(context)` (singleton) e rearme com a janela do usuário; lógica extraída testável (`runAlarmWork`/`runBootWork`/`resolveAppliedEffects`). **M6:** corpo do dialog de permissão reescrito (pt/en) descrevendo o fluxo real da permissão. Novo `AlarmReceiverTest` (4 testes: derivação pura de efeitos RN-04, A1 reagenda com a janela do usuário, A2 boot restaura o agendamento, RN-02 não arma com agendamento desligado).
- **D-17 isolamento de testes (DataStore):** o delegate `preferencesDataStore` cacheia a instância **e o estado em memória** entre classes de teste no Robolectric; o `AlarmReceiverTest` vazava estado e travava o `load()` do `HubViewModelTest` (7 timeouts de `await`). Correção: `SettingsRepository.clear()` + `@After` no `AlarmReceiverTest` e `@Before` no `HubViewModelTest` (limpar preferências + remover o arquivo).
- **D-18 (bug do usuário: "toast fantasma após troca de idioma"):** `_events` (SharedFlow) usava `replay=1`; `setApplicationLocales` recria a Activity mas o `HubViewModel` sobrevive, então o último evento era reentregue ao novo collector do `HubScreen` (toast stale de uma ação antiga). Correção: `replay=0` — em produção o collector assina na composição, antes de qualquer ação do usuário, então nenhum evento se perde; teste RF-10 ajustado para assinar de forma síncrona (`CoroutineStart.UNDISPATCHED`) antes de emitir. Troca PT↔EN verificada em emulador (UI recria em inglês, sem crash).
- **D-19 (bug do usuário: "↑ no slider de brilho da janela cai em Ativar, esperava Salvar"):** ↑ a partir da linha 3 (sliders da janela) dava o "degrau" ↑→Intensidade noturna (mesma linha), prendendo o foco. Decisão do usuário (**simétrico**): cada slider sobe para o controle correspondente da linha de agendamento — ↑ de "Intensidade noturna" → **Ativar**; ↑ de "Brilho na janela" → **Salvar**. Roteamento determinístico (`requestFocus` em `anchors[4]` / novo `salvarAnchor`), **não** geométrico — a busca geométrica aterrissava no botão `+` de Término (mais próximo do centro do slider direito) e é instável sob Robolectric. `salvarAnchor` + testTag `btn-salvar`; regressão D-14r11 atualizada (↑ → `btn-salvar`). **Verificado em emulador:** ↑ esq→Ativar `[83,770][458,820]`, ↑ dir→Salvar `[1560,759][1860,831]`.
- Gate: **50 testes, 0 falhas** (app 32 + core 18) + lint + `assembleDebug`. APK de release reconstruído: `dist/TVSC-1.0.0-debug.apk` (26,8 MB, versionName 1.0.0).

## Rodada 4 pós-SDLC (2026-12-17): ↓ posicional da linha de agendamento + toast de idioma (D-20)

Reteste do usuário sobre a rodada 3 reportou 2 problemas; corrigidos e registrados como D-20.

- **D-20a (bug do usuário: "↓ de Salvar seleciona Intensidade noturna; deveria selecionar Brilho na janela"):** ↓ a partir de qualquer controle da linha de agendamento (linha 2) caía sempre em "Intensidade noturna" (âncora genérica da linha 3). Decisão do usuário (**simétrico/posicional**, espelhando o ↑ do D-19): ↓ desce para o slider correspondente — Ativar/Início/Término (esquerda) → **Intensidade noturna**; Salvar (direita) → **Brilho na janela**. Implementação: rastreamento `topRightFocused` (observador `onFocusChanged` num wrapper do Salvar — nó próprio, pois o `PrimaryButton` já tem observador interno no mesmo nó, D-13r9) + roteamento determinístico `anchors[5]`/`anchors[6]` no `onPreviewKeyEvent`. testTag `toggle-agendamento` no toggle Ativar para regressão. Novo teste `HubScreenTest` ("down da linha de agendamento cai no slider correspondente"): Ativar→↓→Intensidade noturna; ↑ volta ao Ativar (D-19); → navega até Salvar; ↓→Brilho na janela.
- **D-20b (bug do usuário: "troca de idioma funciona mas falta o aviso de confirmação"):** não existia evento/toast ao trocar o idioma (todos os outros RF-10 tinham). Novo `HubEvent.LocaleChanged(tag)` emitido por `setLocale` **antes** de `setApplicationLocales` (a troca recria a Activity; com `replay=0` um evento emitido depois poderia ser perdido — o collector da Activity antiga seria cancelado antes do novo assinar). O toast é exibido **no idioma de destino**: contexto de aplicação com `Configuration` configurada para o novo locale (sobrevive à recriação — janela de sistema, não da Activity). Strings `toast_locale_changed` pt ("Idioma alterado") / en ("Language changed"). Novo teste `HubViewModelTest` ("troca de idioma emite confirmacao no idioma de destino").
- Gate: **52 testes, 0 falhas** (app 34 + core 18) + lint + `assembleDebug`.

## Pendências
- [ ] **Auditoria UX/UI gestaltiana (2026-12-17):** S3 corrigidos e verificados em emulador — F1 rodapé clipado (padding vertical dentro do conteúdo rolável), F2 scrim do dialog em faixa central (`usePlatformDefaultWidth = false`), F3 anel <3:1 no vale do breath (anel 0.48↔0.72, vale composto 3.18:1). S2 aprovados e implementados — F5 Salvar sempre habilitado + steppers ativos, F6 rodapé 16dp, F7 borda #64748E (3.73/3.35:1), F9 `minusOrange` #FFA057 (**revertido na rodada 10 a pedido do usuário:** `−` volta a `minusRed` #F87171); rodada 10 também tornou os sliders da janela/noturno **focáveis mesmo desabilitados** (ajuste gated por `enabled`). **Pendentes S2 (decisão/implementation futura):** F4 ring accent no thumb do slider desabilitado, F8 estado de carregamento ausente (flash dos defaults). Gate 42/42; capturas ux-a…ux-g7.
- [ ] **Reteste na TV** do usuário com `dist/TVSC-1.0.0-debug.apk`: navegação por faixas (↑/↓ previsível, ←/→ dentro da linha, **↑ simétrico D-19** dos sliders da janela → Ativar/Salvar, **↓ posicional D-20** da linha de agendamento → slider correspondente), foco visível (escala + anel + fundo), retorno tátil/sonoro + Toast (**sem toast fantasma após troca de idioma, D-18; com toast de confirmação de idioma, D-20b**), overlay com tudo em 0, idioma EN/PT, ícone arredondado.
- [ ] **Revisão do usuário da correção D-10 (Etapa 4)** — lógica de alarmes dentro da janela.
- [ ] **Revisão do usuário da rodada 2 (D-14/RF-10/D-13r3)** — faixas horizontais + retorno ao usuário + foco visível.
- [ ] **Revisão do usuário da rodada 3 (D-17..D-19)** — revisão pré-release (agendamento em background A1–A3 + M6), toast stale pós-idioma (D-18) e ↑ simétrico dos sliders da janela (D-19); **push do repo `TVSC` + release 1.0.0 após aprovação**.
- [ ] **Revisão do usuário da rodada 4 (D-20)** — ↓ posicional da linha de agendamento + toast de confirmação de idioma; rebuild do APK de release após aprovação.
- [ ] Demais itens do roteiro manual de `docs/06-testes.md` §3: startup ≤3 s, agendamento em background, CPU em repouso, TalkBack — requer hardware; responsável: usuário/QA.
- [ ] Itens de release (só se houver distribuição fora do device pessoal): assinatura de release + R8 (S-02), decisão sobre debuggable (S-03).
- [ ] Opcional (não criado): checklist de release local — propor sob demanda.

## Próximo passo
- **Aguardar reteste do usuário na TV** com `dist/TVSC-1.0.0-debug.apk` (rodada 4: ↓ posicional da linha de agendamento + toast de confirmação de idioma; rodada 3 também incluída). Após aprovação do usuário: **criar o repo `TVSC` no GitHub, push da `main` (3 commits) e release 1.0.0** com o APK — push só após aprovação (commits locais `f8e83e2`, `b49c946`, `f4e6851` registrados; tree limpo). Rodada 4 já verificada em emulador (↓ Salvar→Brilho na janela `[972,847][1860,960]`; toast "Idioma alterado" EN→PT, pid estável). Observação registrada (não corrigida, não reportada): a partir de Salvar, → além do fim da linha escapa geometricamente para o segmento de idioma da topbar. Demais: revisão de D-10; decisão F4/F8 (pendências S2 da auditoria). Sem passos dentro do SDLC (encerrado na Etapa 7).