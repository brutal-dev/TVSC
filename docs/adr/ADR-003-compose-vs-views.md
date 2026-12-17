# ADR-003 — Jetpack Compose para a UI da TV

- **Status:** Aceito.
- **Contexto:** UI 10-foot operada por D-pad; alternativa Views+Leanback traria mais boilerplate de foco.
- **Decisão:** Jetpack Compose. D-pad viável e verificado: `KeyEvent` é enviado ao item focado e `Modifier.onPreviewKeyEvent` permite interceptação por pai (setas/OK/voltar).
- **Consequências:** foco gerido por `FocusRequester`/ordem de foco; testes de foco na Etapa 5.