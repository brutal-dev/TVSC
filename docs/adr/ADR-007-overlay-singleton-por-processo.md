# ADR-007 — Janela de overlay: singleton por processo

- **Data:** 2026-12-17
- **Status:** Aceita (revisão pós-SDLC, rodada 13)

## Contexto

A janela de overlay (`TYPE_APPLICATION_OVERLAY`) pertence ao **processo** do app, não à
Activity/ViewModel. Com o `EffectsController` instanciado por ViewModel (ADR-006), o
fluxo "sair e voltar" com o processo em cache deixava a janela antiga no WindowManager
(sem hook de limpeza na morte da Activity) e o novo ViewModel criava uma **segunda**
janela: tint duplicado ("níveis de intensidade aumentam ao voltar") e, com todas as
configurações em 0%, a janela vazada mantinha o modo noturno aplicado
(bug reportado pelo usuário em 2026-12-17).

## Decisão

`EffectsController` passa a ser **singleton por `applicationContext`**
(`EffectsController.instance(context)`); `HubViewModel` consome a instância compartilhada.
Na relaunch (processo em cache) a mesma janela é reutilizada — alphas reposicionados
*in place* ("só aplicar o que fosse alterado"); `clear()` (tudo 0 / inativo) remove a
janela de fato; com morte do processo o WM descarta as janelas naturalmente.

## Consequências

- Sem empilhamento de overlays em sair/voltar; configurações preservadas (RF-06).
- Overlay continua ativo em segundo plano para o agendamento (RF-04/05) — a janela
  sobrevive à Activity enquanto o processo vive.
- Teste de regressão de identidade de instância em `EffectsControllerTest`; verificação
  visual em emulador (média RGB antes/depois de sair-voltar ≈ idêntica).

## Alternativas descartadas

- Remover overlay no `onStop`: quebra RF-04/05 (efeitos em segundo plano).
- Janela por Activity: mantém o vazamento/empilhamento (causa do bug).