# ADR-003 — Jetpack Compose for the TV UI

- **Status:** Accepted.
- **Context:** 10-foot UI operated by D-pad; the Views+Leanback alternative would bring more focus boilerplate.
- **Decision:** Jetpack Compose. D-pad feasible and verified: `KeyEvent` is sent to the focused item and `Modifier.onPreviewKeyEvent` allows interception by the parent (arrows/OK/back).
- **Consequences:** focus managed by `FocusRequester`/focus order; focus tests in Stage 5.