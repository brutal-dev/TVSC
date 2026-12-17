# 02 — UX/UI: TV Screen Control (rebuild do zero)

> Este documento substitui integralmente a versão anterior (excluída a pedido do usuário em 2026-12-16). As telas antigas foram removidas do Figma, do protótipo e deste doc; a reconstrução não usou o layout antigo como molde.

## Plataforma e contexto
- **Alvo:** Android TV, 10-foot UI, resolução base **1920×1080** (safe area 5%: 96px H / 54px V).
- **Entrada:** controle remoto (D-pad): ↑/↓ movem o foco entre faixas e linhas (vizinho mais próximo); ←/→ percorrem os controles da linha ou ajustam o slider focado (sair de um slider = ↑/↓); OK aciona; Voltar sai. Sem toque, sem hover. (D-14, revisão 2026-12-17.)
- **Tema:** único, escuro.
- **Idiomas:** pt-BR e en, com controle segmentado (PT | EN) na topbar.
- **Meio:** design no Figma (página "TV Screen Control (Etapa 2)", frames `Hub / Painel` e `Dialog / Permissão`). Protótipo HTML interativo será espelhado em etapa posterior.

## Composição (nova — Gestalt primeiro)
Hub de tela única, sem profundidade de navegação:
- **Topbar:** título à esquerda; à direita chip de status do agendamento + controle segmentado de idioma.
- **Banner condicional** de permissão de sobreposição (acima das faixas; oculto quando concedida).
- **Três faixas horizontais empilhadas** (D-14, revisão 2026-12-17 — antes: três colunas verticais; usuário pediu navegação mais fácil por D-pad): cada menu é uma faixa de largura total com o título acima dos controles; ↑/↓ alternam faixas/linhas, ←/→ percorrem a linha.
  1. **Tela** — slider de brilho (escurecimento) com valor em % e dica de uso (linha única).
  2. **Conforto noturno** — toggle do modo noturno + slider de intensidade (linha única).
  3. **Agendamento** — duas linhas: linha 1 = toggle de ativação + steppers de início/término (+/− 30 min) + botão Salvar (primário, à direita); linha 2 = sliders de intensidade da janela (em 960dp de largura os 6 controles não cabem em uma linha só).
- **Rede de segurança vertical:** o hub rola verticalmente quando o conteúdo excede a viewport (ex.: banner de permissão visível em 540dp de altura); o foco rola até o item. Em TVs sem banner o conteúdo cabe inteiro.
- **Rodapé:** dica de navegação por D-pad.

Aplicação dos princípios:
- **Proximidade:** lacuna entre faixas (32px, ritmo compacto D-14 para caber em 540dp) ≥ 2× lacuna interna dos grupos (8–16px); grupos de controle agrupados por função.
- **Semelhança:** um único padrão de slider (track + fill + thumb), um de toggle (pill + estado textual), um de stepper (− valor +) em todas as faixas.
- **Região comum:** cada faixa é um cartão (`surface-raised` + borda sutil); sem divisores redundantes.
- **Continuidade:** títulos de faixa na mesma coluna (x); trilhas de slider alinhadas ao padding interno; valores alinhados à direita.
- **Figura-fundo:** ring de foco e dialog com scrim destacam o elemento ativo do fundo.
- **Destino comum:** desligar o agendamento desativa seus campos juntos (toggle + steppers + sliders da janela).
- **Simplicidade/pregnância:** nenhuma decoração além da função; estados comunicados por texto + cor + posição.

## Fluxos (ligados aos RF)
| Fluxo | RF | Descrição |
|---|---|---|
| Ajuste de brilho | RF-01, RF-08 | Zona Tela → slider (←/→) |
| Modo noturno | RF-02, RF-08 | Zona Conforto noturno → toggle + slider (slider desabilitado com toggle off) |
| Agendamento | RF-03, RF-04, RF-05 | Zona Agendamento → toggle, steppers +/− (30 min), sliders da janela, Salvar |
| Permissão de overlay | RF-01/RF-02 (pré-condição) | Banner na topbar-baixo → "Abrir configurações" (dialog) / "Verificar novamente" |
| Idioma | RF-07 | Segmento PT | EN na topbar, aplicação imediata |
| Launcher | RF-09 | App abre direto no Hub |

## Matriz de estados (ux-ui-states)
| Componente | Estados | Observação |
|---|---|---|
| Slider | default, foco (ring + thumb), desabilitado (modo noturno off / agendamento off) | Valor numérico sempre visível |
| Toggle | on (pill verde + "Ativado"), off (pill cinza + "Desativado"), foco, desabilitado | Estado por cor + texto + posição da alça |
| Stepper +/− | default, hover(foco), pressed(onclick), selected, desabilitado (agendamento off) — ver quadro `Spec / Steppers` | Alvo 64×64px; `−` vermelho, `+` azul (WCAG AA) |
| Salvar | default (primário accent), foco | Ação primária da zona Agendamento |
| Segmento idioma | selecionado (fundo + borda accent), não selecionado, foco | |
| Banner permissão | visível (borda danger), oculto | Oculto após concessão |
| Dialog permissão | aberto (scrim 70%), fechado | Foco no primeiro botão ao abrir |
| Chip agendamento | ativo (verde), inativo (cinza) | Texto sempre presente |
| Toast | visível (2,5s), oculto | RF-10: salvar, janela inválida, modo noturno on/off, agendamento on/off, permissão concedida/negada, idioma alterado (D-20b, no idioma de destino) |

**Ajuste de visibilidade de foco (D-13, feedback do usuário 2026-12-17):** os indicadores de foco originais (anel 2dp na trilha/pill) eram sutis à distância de TV, e o botão primário focado usava anel accent sobre fundo accent (invisível). Rodada 1: bbox de foco (fundo `surface-focus` #263248 + anel `accent` 3dp) no slider e no toggle; anéis 2→3dp nos demais; primário focado = anel `accent-contrast` navy #10182B (≥3:1 sobre o fundo accent — WCAG 2.2 AA 1.4.11/2.4.11). **Rodada 2 (mesma data, após feedback do usuário):** o cue clássico de TV foi reforçado — item focado **escala ~1.05** (animação ~120 ms), anéis 3→**4dp** e bbox de foco mantido em slider/toggle; steppers/secundário/segmento com anel 4dp accent; primário focado mantém anel navy 4dp. Tokens de cor inalterados. **Rodada 4 (mesma data, após feedback "layout quebrado"):** a escala foi **removida do slider** — por ocupar a largura toda da faixa, o 1.05× empurrava label/valor/pontas do anel para fora da tela; o cue do slider passa a ser só fundo `Tv.focus` + anel 4dp. A escala permanece nos controles compactos (toggle, steppers, botões, segmento), onde o overflow é de 1–3dp. **Rodada 5 (mesma data, após feedback "suavizar transparência + aumentar padding"):** painel de foco virou **preenchimento translúcido** (`Tv.focus` a 45% de alpha) com **fade in/out de 120 ms** no fundo e no anel (aparecimento seco eliminado); **padding interno aumentado para 12×5dp** em slider e toggle (anel não colapsa nos glifos). Orçamento vertical compensado: lacunas internas reduzidas para 4dp (hint do slider, entre linhas do Agendamento, rodapé) para manter o rodapé visível em 540dp. **Rodada 6 (mesma data, após feedback "anel amarelo ainda sólido + padding melhorado"):** anel accent com **alpha 70%** (amarelo deixa de ser sólido; fade se mantém); padding interno **16×6dp**; lacunas internas restauradas para 8dp (hint, entre linhas do Agendamento, rodapé); padding do cartão de faixa compensado para **14dp** — rodapé continua visível em 540dp (medição em emulador). **Rodada 7 (mesma data, após feedback "breath in/out + transparência + espaço início/término" e bug de navegação do D-pad):** indicador de selecionado ganhou **breath in/out leve** (oscilação do painel/anel 1.0↔0.55, ciclos de 900 ms, só enquanto focado — knob `FocusFx.breathEnabled` desliga em testes JVM); painel de foco reduzido para **35% alpha** e anel para **60% alpha** (transparência efetivamente percebida); **espaço extra de 10dp entre os grupos Início/Término** e lacunas horizontais das faixas em 12dp (StepRow interno 8dp) para não colapsar em 960dp. **Navegação D-pad (bug reportado):** o banner de permissão e a topbar entraram no grafo de linhas (rows −1/−2 com âncoras próprias); antes, DOWN a partir de "Verificar novamente"/"Abrir configurações" pulava direto para a faixa Conforto noturno porque `focusedRow` desincronizava com o container focado; agora ↑/↓ percorrem −2→−1→0→3 sem pular faixas, e o retry de foco inicial para de roubar o foco assim que a linha 0 é focada. **Rodada 8 (mesma data, após feedback "espaçamento agendamento + slider não sai pro vizinho"):** espaçamento interno do StepRow reduzido para 4dp e a caixa do tempo passa a **envolver o conteúdo** (antes 80dp fixos criavam vazio entre os botões +/− da hora); o slider **libera ←/→ nas extremidades** (0 e 100) para a busca geométrica mover o foco ao vizinho da linha — antes o slider consumia todas as setas e o foco não saía de "Intensidade noturna" para "Brilho na janela" (feedback do usuário). Sliders da janela seguem habilitados/desabilitados pelo toggle Ativar (click). **Rodada 9 — auditoria UX/UI gestaltiana (2026-12-17, gates A/A2/B/B2/C + Gestalt):** correções aprovadas pelo usuário — breath do indicador com anel oscilando **0.48↔0.72** (vale ≥3:1, Gate A2); padding vertical migrado para dentro do conteúdo rolável (viewport de rolagem = tela cheia; rodapé deixou de ser clipado em lançamento fresco); dialog com `usePlatformDefaultWidth = false` (scrim tela cheia, figura-fundo); **Salvar sempre habilitado** (steppers seguem ativos — destino comum do grupo); token `border` reforçado para **#64748E** (3.73:1 vs surface / 3.35:1 vs raised) e novo token **`minusOrange` #FFA057** para o decremento (matiz própria, sem colidir com `danger`) — **revertido a pedido do usuário (rodada 10, 2026-12-17):** o botão `−` volta ao vermelho anterior `#F87171` (token `minusRed`); a semelhança com `danger` é aceita conscientemente; lacuna do rodapé 16dp (proximidade). **Rodada 10 (decisão do usuário: "sliders da janela focáveis mesmo desligados"):** `TvSlider` passa a ser **focável mesmo desabilitado** — a navegação ←/→ entre os sliders da linha funciona com Agendamento/Modo noturno desligados; o ajuste continua gated por `enabled` (handler retorna false quando desabilitado, deixando a busca geométrica mover o foco). Vale para os sliders da janela e do filtro noturno (semelhança/destino comum). **Rodada 11 (bug do usuário: "só consigo mudar para o Brilho na janela se a Intensidade noturna estiver em 100%"):** o grafo ↑/↓ passa a tratar os dois sliders da janela como **sub-linhas virtuais** (3 e 4, âncoras próprias): ↓/↑ alterna entre eles de forma determinística, eliminando o ritual de levar o valor à extremidade; ←/→ segue ajustando (com liberação nas extremidades mantida como caminho alternativo). **Aviso de UX:** cabeçalho das faixas Conforto noturno e Agendamento exibe mensagem (`warn_slider_night`/`warn_slider_sched`) quando o toggle correspondente está desligado, explicando que o ajuste dos sliders depende dele — sem custo de altura vertical. Correção colateral: Toast do RF-10 postado no main looper (em teste JVM o collector do compose-test retomava numa thread sem looper → NPE em ShadowToast). **Rodada 12 (decisão do usuário: "aumentar/diminuir só quando o click no slider fosse feito, com agendamento ativado"):** sliders da janela ganham **modo de ajuste gated por OK/click**: focado sem click, ←/→ move o foco entre os controles da linha (busca geométrica — resolve definitivamente o "alternância só em 100%"); OK alterna o modo; com o modo ativo, ←/→ ajusta o valor. Sinal visual do modo: painel com tinta accent (12%), anel accent 0.85 estável e valor em accent; legenda do rodapé menciona "OK no slider da janela: ajustar" (pt/en). Sliders de brilho e do filtro noturno mantêm ajuste direto por ←/→ (sem colisão horizontal naquela linha). **Rodada 15 (decisão do usuário: "o slider do conforto noturno também deve ser onclick"):** o slider do filtro noturno passa ao **mesmo gate por click (OK)** dos sliders da janela; legenda do rodapé generalizada para "OK no slider: ajustar" (pt/en). Verificado em dispositivo real (emulador 960×540dp): RIGHT do toggle alcança o filtro, segundo RIGHT não ajusta, OK ativa o modo e RIGHT aumenta (capturas n0/n1/n2). **Rodada 16 (bug do usuário: "cada toque no D-pad altera 10% em vez de 5%"):** o handler de ←/→ do slider reagía ao `KeyDown` **e** ao `KeyUp` de cada toque físico; quando a recomposição caía entre os dois eventos, o `KeyUp` recalculava o alvo a partir do valor já atualizado e o toque valia +10% (timing-dependente — no emulador rápido saía +5, em TV real saía +10). Correção: **somente `KeyEventType.KeyDown` ajusta**; repeat de tecla segurada continua fazendo scrub de 5% em 5%. **Debounce/delay não é necessário** — a causa é dupla reação ao par Down/Up, não rajada de eventos; filtro de tipo torna o passo determinístico por toque. Pendências S2 registradas: ring do thumb desabilitado ainda accent (F4) e estado de carregamento ausente (F8). **Rodada 3 (2026-12-17 — D-19, bug do usuário: "↑ no slider de brilho da janela cai em Ativar, esperava Salvar"):** ↑ a partir dos sliders da janela (linha 3) deixa de dar o "degrau" ↑→slider vizinho e passa a ser **simétrico** (decisão do usuário): cada slider sobe ao controle correspondente da linha de agendamento — ↑ de "Intensidade noturna" → **Ativar**, ↑ de "Brilho na janela" → **Salvar**. Roteamento determinístico por âncora (`requestFocus` em `anchors[4]` / novo `salvarAnchor`), **não** geométrico — a busca geométrica aterrissava no botão `+` de Término (mais próximo do centro do slider direito) e é instável em Robolectric. ↓ entre os dois sliders e ←/→ (ajuste por click OK) permanecem (Rodada 11/12). Colateral (D-18): o Toast do RF-10 não é reentregue após troca de idioma (evento não retido — `replay=0` no fluxo do hub), eliminando o "toast fantasma" na recriação da Activity. **Rodada 4 (2026-12-17 — D-20, bugs do usuário no reteste da rodada 3):** **(a)** ↓ a partir da linha de agendamento passa a ser **posicional/simétrico** (decisão do usuário, espelhando o ↑ do D-19): ↓ de Ativar/Início/Término → **Intensidade noturna** (slider esquerdo); ↓ de **Salvar** → **Brilho na janela** (slider direito) — antes, o ↓ da linha inteira caía sempre no slider esquerdo ("degrau" que prendia o foco no destino errado). Roteamento determinístico por âncora (`anchors[5]`/`anchors[6]`) com rastreamento do controle direito da linha (`topRightFocused`, observador em wrapper próprio do Salvar — D-13r9). **(b)** a troca de idioma ganha **toast de confirmação** (`toast_locale_changed`, pt "Idioma alterado" / en "Language changed"), exibido **no idioma de destino**: o evento `HubEvent.LocaleChanged(tag)` é emitido antes de `setApplicationLocales` (a recriação da Activity cancelaria o collector antigo — com `replay=0` o evento se perderia) e o toast usa contexto de aplicação com a `Configuration` do novo locale, sobrevivendo à recriação (janela de sistema). A matriz da linha "Toast" passa a incluir a confirmação de idioma.

**Revisão D-14 — faixas horizontais (pedido do usuário 2026-12-17):** o hub passou de 3 colunas verticais para 3 faixas horizontais empilhadas (título acima dos controles), porque a busca de foco geométrica do Compose tornava a navegação entre colunas imprevisível (ex.: ↓ a partir do slider de Brilho saltava para o stepper do Agendamento). Modelo de navegação: ↑/↓ = faixa/linha vizinha mais próxima; ←/→ = dentro da linha (slider ajusta o valor; sair do slider = ↑/↓). A faixa do Agendamento usa 2 linhas em 960dp de largura (6 controles não cabem em uma linha). O hub ganha rolagem vertical como rede de segurança para o caso banner+540dp. Geometria verificada por teste (`HubStripGeometryTest`: faixas empilhadas, largura total, sliders da linha 2 abaixo dos steppers) e por screenshots em emulador.
| Vazio/erro | agendamento off → campos desabilitados + chip "Inativo"; permissão negada → banner + efeitos bloqueados | Recuperação pelo dialog |

## Tokens (semânticos derivado do ícone — tema "noite/luz")
Paleta retrabalhada a partir das cores do ícone (céu noturno + luz âmbar + branco quente + cinza estrela), como pedido do usuário (2026-12-16):

| Token | Valor | Papel |
|---|---|---|
| `surface` | #10182B | fundo (céu noturno do ícone) |
| `surface-raised` | #1B2233 | zonas/cartões/dialog (metade escurecida da tela do ícone) |
| `surface-focus` | #263248 | fundo sob foco / segmento selecionado |
| `border-subtle` | #2E3A52 | bordas (suporte da TV do ícone) |
| `text-primary` | #F7F1E3 | texto principal e valores (branco quente derivado da luz #FFDE8A) |
| `text-secondary` | #9AA7BD | dicas e textos secundários (cinza azulado) |
| `text-disabled` | #7D8896 | desabilitados e dica de rodapé (≥4.5:1 sobre `surface`) |
| `accent-primary` / ring | #FFC24B | interação, foco, seleção, slider (luz âmbar de lua/sol do ícone) |
| `accent-contrast` | #10182B | texto sobre accent |
| `status-on` | #FFC24B | ativo/ligado — "luz acesa" (mesma luz do ícone) |
| `status-off` | #5B6472 | inativo/desligado (cinza estrela do ícone) |
| `danger` | #F87171 | banner bloqueante de permissão e botão **−** (vermelho) |
| `plus-blue` | #4DA3FF | botão **+** (azul) — contraste sobre `surface-raised` ≈6.1:1 (≥3:1 WCAG AA não-textual) |
| `track` | #232E45 | trilhas de slider/pill off |

**Semântica dos botões +/− (revisão 2026-12-16):** `−` em vermelho (`danger`), `+` em azul (`plus-blue`), ambos WCAG AA: borda/glyph colorido sobre `surface-raised` ≥3:1 (− ≈5.8:1, + ≈6.1:1); nos estados sólidos (pressed/selected) o glyph usa `accent-contrast` (#10182B) sobre a cor cheia (≥6:1). Estados definidos no quadro `Spec / Steppers`:
| Estado | Aparência |
|---|---|
| default | fundo `surface-raised`, borda 2px na cor do botão, glyph na cor |
| hover (→ **foco** no TV) | fundo com tinte da cor (25%), borda na cor, glyph na cor, ring accent 2px |
| onclick (→ **pressed**) | fundo sólido na cor, glyph `accent-contrast` |
| selected (→ engajado) | fundo sólido na cor + ring accent |

Mapeamento TV: não há ponteiro — `hover` materializa como foco D-pad, `onclick` como pressionado transitório, `selected` como foco engajado.

**Estenda a todos os botões (consistência Nielsen #4, pedido do usuário 2026-12-16):** o mesmo sistema de 4 estados aplica às classes **primário** (Salvar / Conceder permissão), **secundário** (Abrir configurações / Verificar novamente / Cancelar / Configurar) e **segmento** (PT | EN), documentadas no quadro `Spec / Steppers`:
| Classe | default | hover (foco) | onclick (pressed) | selected |
|---|---|---|---|---|
| primário | accent sólido + glyph `accent-contrast` | accent + ring accent | accent escurecido (#E0A836) | accent + ring |
| secundário | `surface-raised` + borda subtle + texto claro | `surface-focus` + borda accent + ring | accent sólido + glyph escuro | accent sólido + ring |
| segmento | transparente + borda subtle + texto secondary | `surface-focus` + borda accent + ring | accent sólido + glyph escuro | `surface-focus` + borda accent (seleção atual) |

**Semântica (narrativa dia/noite):** *luz* = interação/ativo (amber acende o que está ligado: slider, toggle, chip, botão primário); *noite* = superfície (navy); *branco quente* = dado/legibilidade; *cinza estrela* = secundário/inativo. Accent nunca comunica estado de dado. Contrastes verificados: `accent` sobre `surface` ≈ 10:1; `text-primary` sobre `surface` ≈ 15:1; `text-secondary` ≈ 7:1; todos ≥4.5:1.

## Tipografia
- **Fontes (decisão do usuário, reforçada em 2026-12-16):** títulos em **Google Sans Flex** (sucessora da Google Sans, Bold — title 56, heading 36, steppers 48); descrições/labels/valores em **Roboto** (Regular/Medium/Bold — labels 28, corpo 28, valores 28, small 24). Roboto é a fonte do sistema Android TV, reforçando a coerência de plataforma.
- **Verificado nesta sessão:** a família "Google Sans" não existe no sandbox do Figma MCP (erro confirmado: family does not exist); "Google Sans Flex" carrega com todos os estilos (Thin→Black). Estilos de texto `gs-*` já declarados com as fontes finais, line-height (115–145%) e letter-spacing (title −0.5px, heading −0.2px).
- Números comparáveis com tabular-nums no protótipo HTML.

## Rodada de melhoria a fundo (concluída)
Correções de causa raiz sobre as queixas do usuário (ícone, espaçamento, centralização, tipografia):
1. **Ícone do app (revisão 6):** corte diagonal suave **bottom-left→top-right** (borda de círculo gigante R=300, sem serrilhado/rotação/gradiente); **sol com 4 raios simétricos e gap uniforme de 2px** (bug corrigido: raios direita/base tocavam o círculo enquanto topo/esquerda tinham gap); **lua crescente bottom-right**; **5 estrelas** no céu noturno posicionadas fora da linha divisória e da lua. Sem frame da TV. Screenshot dedicado: `prototype/screenshots/figma-icon.png`.
2. **Paleta derivada do ícone:** semântica dia/noite retrabalhada (ver tabela de tokens) — luz âmbar = aceso/interação; navy = superfície; branco quente = texto; cinza estrela = secundário/inativo.
3. **Espaçamento (causa raiz encontrada):** a lacuna entre zonas (32px) era **menor que 2×** a lacuna interna — violava o critério de aceite 2. Corrigido: zonas de 544px com lacuna **48px = 3× a lacuna interna de 16px**; ritmo interno uniforme de 16 (auditado por Plugin API: gaps 16–17px, arredondamento de linha).
4. **Centralização (causa raiz encontrada):** textos posicionados com y fixo não centravam (height varia por fonte/idioma). Introduzidos helpers `vc()`/`ctr2()` que centram pela **altura medida** do texto — chip, segmentos PT/EN, botões do banner, steppers, toggles e rodapé agora centralizados por medição. **Reforço (2026-12-16):** o chip "Ativo" tinha grupo dot+texto em x fixo (16/48) → margens assimétricas (16 vs 52); corrigido para centralização horizontal do grupo por medição (margens 42/42 simétricas).
5. **Tipografia:** Google Sans Flex (títulos) + Roboto (descrições) — ver seção acima.
6. **Scan completo de layout (auditoria automatizada via Plugin API):** ritmo interno (gaps 16 medidos, não assumidos), padding de zona 32, valores alinhados à direita, ícone centrado no heading, eixo óptico da topbar, centro dos botões do banner (coords relativas), gap do rodapé 32 + safe area, ausência de glifos emoji. Duas rodadas de correção de fórmulas do próprio scan (coords absolutas vs relativas; ícones 28px filtrados do conjunto de controles) → resultado final: **0 inconsistências**.
7. **Ícones nativos (estilo Material, desenhados com primitivos vetoriais):** sol (Tela), lua (Conforto noturno), relógio (Agendamento), círculo de alerta (banner), plus/minus (steppers), cadeado (dialog). Racional: a plataforma Android TV usa iconografia Material; ícones nativos melhoram reconhecimento (heurística 6) sem depender de texto. Hint do slider reescrito sem glifos emoji ("Use as setas para ajustar").
8. **Falha do scan identificada e corrigida (2026-12-16):** o usuário apontou que o scan "falhou" — auditoria numérica revelou que as **linhas de steppers e o botão Salvar** da zona Agendamento estavam em `x=0` (sem o padding 32 da zona), enquanto toggle/sliders usavam `x=32` → labels colados à borda esquerda do cartão e botão `+` desalinhado da borda direita comum (`Ativado`/`70%`). Causa da falha do scan: checava ritmo vertical e valores *dentro* dos grupos, mas não o **padding horizontal das linhas relativas à zona**. Scan estendido (todas as linhas: `x=32` e `x+width=512`) → **0 inconsistências**; nós movidos e screenshot re-inspecionado.
- **Verificação pós-rodada:** scan completo de layout com **0 inconsistências** + gate B/B2 via Plugin API com **0 violações** + auditoria de ritmo; screenshots `figma-hub.png` / `figma-dialog.png` / `figma-icon.png` re-inspecionados (ícones nativos legíveis, banner com alerta, steppers com plus/minus, zonas alinhadas, rodapé na safe area).

## Gates de verificação (resultado)
Executados na sessão atual via Figma MCP (Plugin API) e screenshots.

| Gate | Resultado | Detalhes |
|---|---|---|
| A (contraste texto) | **Passa** | Paleta derivada do ícone revalidada: `text-primary` sobre `surface` ≈15:1; `text-secondary` ≈7:1; `text-disabled` (#7D8896) ≈4.9:1; `accent-contrast` sobre `accent-primary` ≈10:1. Todos ≥4.5:1. |
| A2 (não textual) | **Passa** | Ring/foco (accent âmbar) ≥3:1 contra fundos adjacentes; fill accent vs track ≥3:1; borda pill/status ≥3:1. |
| B (geometria) | **Passa** | Verificação por Plugin API: nenhum filho excede pai/tela; nenhum texto transborda. Ciclos de correção: slider/thumb, steppers 48px, toggle estado, banner wrap, dialog wrap (violCount final = 0). |
| B2 (sobreposição) | **Passa** | Nenhuma interseção >25% entre textos; exceção registrada: scrim do dialog sobre o hub (figure-ground intencional) e camada de pré-visualização no protótipo HTML. |
| C (visual) | **Passa** | Screenshots `prototype/screenshots/figma-hub.png` e `figma-dialog.png` inspecionados: banner com quebra correta, toggles sem colisão, steppers centralizados, zonas alinhadas. |

**Critério de parada atendido:** gates A/A2/B/B2/C passando, critérios de aceite atendidos, nenhuma severidade 3/4. Ciclos de correção: 3 (limite).

## Auditoria heurística (manual)
A skill `ux-heuristics` está negada pela permissão de config (`ux-*` deny); a auditoria foi feita manualmente pelas 10 heurísticas de Nielsen:
1. Visibilidade do status: chip, toggles, valores e banner comunicam estado ✓
2. Linguagem do usuário: termos cotidianos ("Brilho da tela (escurecimento)") ✓
3. Controle e liberdade: Voltar, Cancelar no dialog, toggles reversíveis ✓
4. Consistência: padrões únicos de slider/toggle/stepper; convenção D-pad ✓
5. Prevenção de erro: steppers clampados (RN-03); banner evita falha silenciosa ✓
6. Reconhecimento: valores e estados sempre visíveis ✓
7. Flexibilidade: N/A (usuário único de TV)
8. Minimalismo: sem divisores/decoração redundante ✓
9. Reconhecer/recuperar erros: banner + dialog orientam; toast confirma ✓
10. Ajuda: dica de navegação no rodapé ✓
Nenhuma severidade > 2.

## Notas de implementação
- Figma: frames sem fill explícito ficam brancos na Plugin API → usar `fills=[]` em containers transparentes; centralização de labels por medição de largura do texto; `setCurrentPageAsync` obrigatório; paints não aceitam alias de variável (hex fiel aos tokens, variáveis `color/*` na coleção "TVSC Tokens" como referência).
- Protótipo HTML espelhado será reconstruído em etapa posterior (decisão de 2026-12-16: rebuild no Figma primeiro).
