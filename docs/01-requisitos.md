# 01 — Requisitos: TV Screen Control

## Visão geral
Aplicativo para Android TV que permite ajustar o nível de brilho da tela (via overlay escuro), ativar um modo noturno (filtro de luz azul/quente) com intensidade configurável, e agendar a ativação automática desses efeitos a partir de um horário de início e de término.

## Usuários
- Pessoas que usam Android TV (smart TVs, boxes, Chromecast with Google TV) e desconfortam-se com tela muito clara à noite.
- Usuários que querem reduzir o cansaço visual e o ofuscamento em horários específicos (noite/início do dia).

## Plataforma e restrições
- **Alvo:** Android TV 9+ (API 28+), compatibilidade universal.
- **Restrição técnica (confirmada com o usuário):** apps comuns não têm acesso ao brilho real do sistema sem root/permissão de sistema. O brilho será controlado por **overlay escuro** (camada visual por cima da tela).
- **Idiomas:** interface em português (pt-BR) e inglês (en), com escolha pelo usuário.

## Escopo

### Dentro do escopo
- Ajuste manual de brilho (overlay) com slider 0–100%.
- Modo noturno (filtro quente) com slider de intensidade 0–100%.
- Agendamento com horário de início e término, cada um com botões +/− para ajuste, e botão Salvar.
- Aplicação automática dos efeitos (brilho + modo noturno) dentro da janela agendada.
- Persistência das configurações entre sessões/reinícios.
- Interface bilíngue (pt-BR/en) navegável por controle remoto (D-pad).

### Fora do escopo
- Controle do brilho real do hardware do sistema (exige root/permissão de sistema).
- Agendamento por dia da semana (horários diferentes por dia).
- Suporte a Android abaixo da API 28 e a dispositivos que não sejam Android TV.
- Sincronização em nuvem entre dispositivos.

## Requisitos Funcionais

### RF-01 — Ajuste manual de brilho (overlay) — Obrigatório
O usuário pode ajustar o nível de escurecimento da tela por um slider de 0 a 100%.

**Critérios de aceite:**
- Dado que o app está aberto, Quando o usuário move o slider de brilho para 50%, Então um overlay escuro é aplicado sobre a tela com intensidade proporcional a 50%.
- Dado que o slider está em 0%, Quando o usuário confirma, Então nenhum overlay é aplicado (tela sem alteração visual pelo app).

### RF-02 — Modo noturno com intensidade — Obrigatório
O usuário pode ativar/desativar o modo noturno (filtro de luz quente) e ajustar sua intensidade por slider de 0 a 100%.

**Critérios de aceite:**
- Dado que o modo noturno está desativado, Quando o usuário o ativa, Então um filtro de tonalidade quente é aplicado à tela.
- Dado que o modo noturno está ativo com intensidade 70%, Quando o usuário move o slider para 30%, Então a intensidade do filtro é reduzida imediatamente para 30%.

### RF-03 — Agendamento por horário — Obrigatório
O usuário pode configurar um horário de início e um horário de término, cada um com botões + e − para ajuste do valor, e um botão Salvar para gravar a configuração. A janela também define os valores de intensidade do modo noturno e de brilho aplicados dentro dela.

**Critérios de aceite:**
- Dado o formulário de agendamento aberto, Quando o usuário usa os botões +/− para definir início 22:00 e término 07:00 e toca em Salvar, Então a configuração é gravada e exibida em estado salvo.
- Dado que o usuário toca em + no horário de início, Então o valor avança 30 minutos, com valor limitado a 24h.
- Dado que o usuário toca em − no horário de término, Então o valor recua 30 minutos, sem ultrapassar 00:00.

### RF-04 — Aplicação automática dentro da janela — Obrigatório
Ao entrar na janela agendada, o app aplica automaticamente o brilho e o modo noturno configurados para ela.

**Critérios de aceite:**
- Dado um agendamento salvo com início 22:00 e efeitos configurados, Quando o relógio atinge 22:00 (mesmo com o app em segundo plano), Então os efeitos agendados são aplicados automaticamente.

### RF-05 — Desativação automática no término — Obrigatório
Ao atingir o horário de término, os efeitos agendados são desligados (ou revertidos ao estado anterior).

**Critérios de aceite:**
- Dado um agendamento ativo com término 07:00, Quando o relógio atinge 07:00, Então o overlay e o filtro noturno agendados são desativados.

### RF-06 — Persistência das configurações — Obrigatório
Brilho, modo noturno, agendamento e idioma são mantidos após fechar o app e reiniciar o dispositivo.

**Critérios de aceite:**
- Dado que o usuário salvou um agendamento e reiniciou a TV, Quando o app é reaberto, Então o agendamento e os últimos valores de intensidade aparecem como configurados.

### RF-07 — Interface bilíngue — Importante
O app oferece escolha de idioma entre português (pt-BR) e inglês (en), com toda a interface traduzida.

**Critérios de aceite:**
- Dado que o usuário selecionou "English", Quando navega por qualquer tela, Então todos os textos aparecem em inglês.

### RF-08 — Navegação por controle remoto (D-pad) — Obrigatório
Todas as telas e controles (sliders, botões +/−, Salvar) são operáveis pelo controle remoto da TV, sem toque na tela.

**Critérios de aceite:**
- Dado o app aberto, Quando o usuário navega com as setas do controle e confirma com OK, Então consegue ajustar brilho, modo noturno e agendamento sem tocar na tela.
- Dado o hub em faixas horizontais (D-14), Quando o usuário usa ↑/↓, Então o foco se move entre faixas e linhas de controles de forma previsível (vizinho mais próximo), e ←/→ percorre os controles da linha ou ajusta o slider focado. (Revisão 2026-12-17: modelo de navegação por faixas. Revisão 2026-12-17, D-14r11: os dois sliders da janela da faixa Agendamento são sub-linhas virtuais do grafo ↑/↓ — ↓ sai de "Intensidade noturna" para "Brilho na janela" sem exigir que o valor chegue a 100%; quando o toggle correspondente (Ativar/Modo noturno) está desligado, o cabeçalho da faixa exibe aviso de que o ajuste dos sliders depende dele.)
- Dado o slider da janela focado com agendamento ativado, Quando o usuário pressiona OK no slider, Então entra/sai do modo de ajuste: com o modo ativo ←/→ altera o valor; sem o modo ativo ←/→ move o foco entre os controles da linha (sem click, o slider não consome as setas). (Revisão 2026-12-17, D-14r12: ajuste gated por click, decisão do usuário.)

### RF-09 — Ativação rápida pela tela inicial — Importante
O app aparece no launcher do Android TV com ícone próprio e inicia na tela principal de controles.

**Critérios de aceite:**
- Dado o launcher da TV, Quando o usuário seleciona o ícone do app, Então o app abre diretamente na tela de controles.

### RF-10 — Retorno ao usuário de ações e eventos — Importante
(Obrigado pelo usuário em 2026-12-17, pós-SDLC.) O app confirma ações e informa eventos ao usuário por três vias: retorno tátil (hápptico) e sonoro (clique do sistema) na ativação de controles, e notificação flutuante (Toast) para resultados e estados que o usuário precisa saber sem olhar a tela.

**Critérios de aceite:**
- Dado o hub aberto, Quando o usuário ativa um toggle, steppers, Salvar, troca de idioma ou verifica permissão, Então o dispositivo emite retorno tátil + sonoro (dispositivos sem vibração ignoram o háptico).
- Dado qualquer evento de resultado (modo noturno on/off, agendamento on/off, salvar, janela inválida, permissão concedida/negada), Quando o evento ocorre, Então uma notificação flutuante (Toast, ~2,5 s) mostra a mensagem no idioma atual.
- Nenhum dado pessoal é exposto nas notificações; nenhuma internet é usada.

## Requisitos Não Funcionais

- **RNF-01 (Desempenho):** o app inicia em até 3 segundos em um Android TV intermediário; cada interação de UI responde em até 200 ms.
- **RNF-02 (Latência dos efeitos):** overlay/filtro aplicado em até 1 segundo após a mudança de intensidade ou ativação.
- **RNF-03 (Compatibilidade):** funciona em Android TV 9 (API 28) ou superior; mínimo de memória e armazenamento conforme definido na etapa de arquitetura.
- **RNF-04 (Acessibilidade):** todos os controles alcançáveis e operáveis por D-pad; contraste de texto conforme WCAG 2.2 AA (4,5:1 para texto normal).
- **RNF-05 (Segurança/privacidade):** o app não requisita acesso à internet nem coleta dados pessoais; única permissão de UI necessária é a de sobreposição (overlay).
- **RNF-06 (Confiabilidade do agendamento):** o disparo do agendamento funciona com o app em segundo plano (mecanismo definido na etapa de arquitetura), com tolerância de erro de no máximo 1 minuto.
- **RNF-07 (Consumo de recursos):** o app em repouso consome menos de 1% de CPU em média e não degrada a reprodução de vídeo da TV.

## Regras de negócio

- **RN-01:** a janela agendada pode cruzar a meia-noite (ex.: 22:00 → 07:00 do dia seguinte).
- **RN-02:** com o agendamento desativado/não salvo, os efeitos são aplicados apenas manualmente.
- **RN-03:** todos os valores de intensidade e brilho são limitados (clampados) entre 0% e 100%.
- **RN-04:** enquanto a janela agendada estiver ativa, os valores agendados prevalecem; ajustes manuais feitos durante a janela valem até a próxima ativação do agendamento. *(Confirmado pelo usuário na aprovação da Etapa 1.)*

## Dados pessoais (LGPD)
O app **não coleta, não armazena e não transmite dados pessoais**. Não há cadastro, login nem telemetria.

## Premissas
1. O controle de brilho será feito por overlay visual, não pelo brilho real do hardware (decisão do usuário).
2. A permissão de sobreposição (overlay) pode exigir concessão manual nas Configurações do Android em alguns aparelhos; o app deve orientar o usuário nesse fluxo.
3. O relógio do sistema é a fonte de verdade para o agendamento.

## Dúvidas em aberto
- Nenhuma. Confirmado na aprovação da Etapa 1:
  - RN-04: ajuste manual durante a janela vale até a próxima ativação do agendamento.
  - Incremento dos botões +/− nos horários: **30 minutos** (corrigido pelo usuário após a aprovação inicial; RF-03 reflete esse valor).
