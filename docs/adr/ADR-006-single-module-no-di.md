# ADR-006 — Single module `app`, no DI framework

- **Status:** Accepted.
- **Context:** small app (one hub, three components); no requirement justifies multi-module or DI.
- **Decision:** single Gradle module `app`; manual injection via constructors; dependencies in one direction (ui → viewmodels → settings/effects/schedule).
- **Consequences:** simple build (RNF-01); refactoring into modules only if justified in Stage 6/8.