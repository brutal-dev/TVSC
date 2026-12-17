# ADR-006 — Módulo único `app`, sem framework de DI

- **Status:** Aceito.
- **Contexto:** app pequeno (um hub, três componentes); nenhum requisito justifica multi-módulo ou DI.
- **Decisão:** módulo Gradle único `app`; injeção manual via construtores; dependências em uma direção (ui → viewmodels → settings/effects/schedule).
- **Consequências:** build simples (RNF-01); refatoração para módulos só se justificar na Etapa 6/8.