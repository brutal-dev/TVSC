# 02 — UX/UI: TV Screen Control (rebuild from scratch)

> This document fully replaces the previous version (removed at the user's request on 2026-12-16). The old screens were removed from Figma, from the prototype, and from this doc; the rebuild did not use the old layout as a mold.

## Platform and context
- **Target:** Android TV, 10-foot UI, base resolution **1920×1080** (safe area 5%: 96px H / 54px V).
- **Input:** remote control (D-pad): ↑/↓ move focus between strips and rows (nearest neighbor); ←/→ traverse the row's controls or adjust the focused slider (exiting a slider = ↑/↓); OK activates; Back exits. No touch, no hover. (D-14, revision 2026-12-17.)
- **Theme:** single, dark.
- **Languages:** pt-BR and en, with a segmented control (PT | EN) in the topbar.
- **Medium:** design in Figma (page "TV Screen Control (Etapa 2)", frames `Hub / Painel` and `Dialog / Permissão`). The interactive HTML prototype will be mirrored in a later stage.

## Composition (new — Gestalt first)
Single-screen hub, no navigation depth:
- **Topbar:** title on the left; on the right, scheduling status chip + language segmented control.
- **Conditional overlay permission banner** (above the strips; hidden when granted).
- **Three stacked horizontal strips** (D-14, revision 2026-12-17 — before: three vertical columns; the user asked for easier D-pad navigation): each menu is a full-width strip with the title above the controls; ↑/↓ switch strips/rows, ←/→ traverse the row.
  1. **Screen** — brightness slider (dimming) with value in % and usage hint (single row).
  2. **Night comfort** — night mode toggle + intensity slider (single row).
  3. **Scheduling** — two rows: row 1 = enable toggle + start/end steppers (+/− 15 min) + Save button (primary, on the right); row 2 = window intensity sliders (at 960dp width the 6 controls do not fit in a single row).
- **Vertical safety net:** the hub scrolls vertically when the content exceeds the viewport (e.g., permission banner visible at 540dp height); focus scrolls to the item. On TVs without the banner the content fits entirely.
- **Footer:** D-pad navigation hint.

Application of the principles:
- **Proximity:** gap between strips (32px, compact D-14 rhythm to fit in 540dp) ≥ 2× the groups' inner gap (8–16px); control groups grouped by function.
- **Similarity:** a single slider pattern (track + fill + thumb), one toggle pattern (pill + textual state), one stepper pattern (− value +) across all strips.
- **Common region:** each strip is a card (`surface-raised` + subtle border); no redundant dividers.
- **Continuity:** strip titles in the same column (x); slider tracks aligned to the inner padding; values aligned to the right.
- **Figure-ground:** the focus ring and the dialog with scrim set the active element apart from the background.
- **Common fate:** turning scheduling off disables its fields together (toggle + steppers + window sliders).
- **Simplicity/pragnanz:** no decoration beyond function; states communicated by text + color + position.

## Flows (linked to the RF)
| Flow | RF | Description |
|---|---|---|
| Brightness adjustment | RF-01, RF-08 | Screen zone → slider (←/→) |
| Night mode | RF-02, RF-08 | Night comfort zone → toggle + slider (slider disabled with toggle off) |
| Scheduling | RF-03, RF-04, RF-05 | Scheduling zone → toggle, steppers +/− (15 min), window sliders, Save |
| Overlay permission | RF-01/RF-02 (prerequisite) | Banner below the topbar → "Open settings" (dialog) / "Check again" |
| Language | RF-07 | PT | EN segment in the topbar, applied immediately |
| Launcher | RF-09 | App opens directly in the Hub |

## States matrix (ux-ui-states)
| Component | States | Notes |
|---|---|---|
| Slider | default, focus (ring + thumb), disabled (night mode off / scheduling off) | Numeric value always visible |
| Toggle | on (green pill + "On"), off (gray pill + "Off"), focus, disabled | State by color + text + handle position |
| Stepper +/− | default, hover (focus), pressed (onclick), selected, disabled (scheduling off) — see frame `Spec / Steppers` | Target 64×64px; `−` red, `+` blue (WCAG AA) |
| Save | default (primary accent), focus | Primary action of the Scheduling zone |
| Language segment | selected (background + accent border), not selected, focus | |
| Permission banner | visible (danger border), hidden | Hidden after granting |
| Permission dialog | open (scrim 70%), closed | Focus on the first button when opening |
| Scheduling chip | active (green), inactive (gray) | Text always present |
| Toast | visible (2.5s), hidden | RF-10: save, invalid window, night mode on/off, scheduling on/off, permission granted/denied, language changed (D-20b, in the target language) |

**Focus visibility adjustment (D-13, user feedback 2026-12-17):** the original focus indicators (2dp ring on the track/pill) were subtle at TV distance, and the focused primary button used an accent ring on an accent background (invisible). Round 1: focus bbox (`surface-focus` background #263248 + `accent` ring 3dp) on the slider and the toggle; rings 2→3dp on the rest; focused primary = `accent-contrast` navy ring #10182B (≥3:1 on the accent background — WCAG 2.2 AA 1.4.11/2.4.11). **Round 2 (same date, after user feedback):** the classic TV cue was reinforced — focused item **scales ~1.05** (~120 ms animation), rings 3→**4dp**, and the focus bbox kept on slider/toggle; steppers/secondary/segment with 4dp accent ring; focused primary keeps the navy 4dp ring. Color tokens unchanged. **Round 4 (same date, after "broken layout" feedback):** the scale was **removed from the slider** — because it spans the full width of the strip, the 1.05× pushed the label/value/ring edges off screen; the slider cue is now only the `Tv.focus` background + 4dp ring. The scale remains on the compact controls (toggle, steppers, buttons, segment), where the overflow is 1–3dp. **Round 5 (same date, after "softer transparency + more padding" feedback):** the focus panel became a **translucent fill** (`Tv.focus` at 45% alpha) with **120 ms fade in/out** on the background and the ring (dry appearance eliminated); **inner padding increased to 12×5dp** on slider and toggle (the ring does not collapse onto the glyphs). Vertical budget compensated: inner gaps reduced to 4dp (slider hint, between Scheduling rows, footer) to keep the footer visible at 540dp. **Round 6 (same date, after "yellow ring still solid + improved padding" feedback):** accent ring at **70% alpha** (yellow is no longer solid; fade kept); inner padding **16×6dp**; inner gaps restored to 8dp (hint, between Scheduling rows, footer); strip card padding compensated to **14dp** — the footer remains visible at 540dp (measured on the emulator). **Round 7 (same date, after "breath in/out + transparency + start/end spacing" feedback and D-pad navigation bug):** the selected indicator gained a **light breath in/out** (panel/ring oscillation 1.0↔0.55, 900 ms cycles, only while focused — the `FocusFx.breathEnabled` knob turns it off in JVM tests); the focus panel reduced to **35% alpha** and the ring to **60% alpha** (transparency effectively perceived); **extra 10dp space between the Start/End groups** and strip horizontal gaps at 12dp (StepRow inner 8dp) so it does not collapse at 960dp. **D-pad navigation (reported bug):** the permission banner and the topbar entered the row graph (rows −1/−2 with their own anchors); before, DOWN from "Check again"/"Open settings" jumped straight to the Night comfort strip because `focusedRow` desynchronized from the focused container; now ↑/↓ traverse −2→−1→0→3 without skipping strips, and the initial focus retry stops stealing focus as soon as row 0 is focused. **Round 8 (same date, after "scheduling spacing + slider does not escape to the neighbor" feedback):** StepRow inner spacing reduced to 4dp and the time box now **wraps its content** (previously fixed 80dp created empty space between the hour +/− buttons); the slider **releases ←/→ at the extremes** (0 and 100) so the geometric search moves focus to the row's neighbor — before, the slider consumed all the arrows and focus could not leave "Night intensity" for "Window brightness" (user feedback). The window sliders remain enabled/disabled by the Enable toggle (click). **Round 9 — gestalt UX/UI audit (2026-12-17, gates A/A2/B/B2/C + Gestalt):** user-approved fixes — indicator breath with the ring oscillating **0.48↔0.72** (valley ≥3:1, Gate A2); vertical padding moved inside the scrollable content (scroll viewport = full screen; the footer stopped being clipped on a fresh launch); dialog with `usePlatformDefaultWidth = false` (full-screen scrim, figure-ground); **Save always enabled** (steppers stay active — common fate of the group); `border` token strengthened to **#64748E** (3.73:1 vs surface / 3.35:1 vs raised) and new **`minusOrange` #FFA057** token for the decrement (its own hue, not colliding with `danger`) — **reverted at the user's request (round 10, 2026-12-17):** the `−` button returns to the previous red `#F87171` (`minusRed` token); the resemblance to `danger` is consciously accepted; footer gap 16dp (proximity). **Round 10 (user decision: "window sliders focusable even when off"):** `TvSlider` becomes **focusable even when disabled** — ←/→ navigation between the row's sliders works with Scheduling/Night mode off; adjustment remains gated by `enabled` (the handler returns false when disabled, letting the geometric search move focus). Applies to the window sliders and the night filter slider (similarity/common fate). **Round 11 (user bug: "I can only move to Window brightness if Night intensity is at 100%"):** the ↑/↓ graph now treats the two window sliders as **virtual sub-rows** (3 and 4, with their own anchors): ↓/↑ alternates between them deterministically, eliminating the ritual of taking the value to the extreme; ←/→ keeps adjusting (with the release at the extremes kept as an alternative path). **UX notice:** the Night comfort and Scheduling strip headers display a message (`warn_slider_night`/`warn_slider_sched`) when the corresponding toggle is off, explaining that the sliders' adjustment depends on it — with no vertical height cost. Side fix: the RF-10 Toast posted on the main looper (in JVM tests the compose-test collector resumed on a thread without a looper → NPE in ShadowToast). **Round 12 (user decision: "increase/decrease only when the slider is clicked, with scheduling enabled"):** the window sliders gain an **adjustment mode gated by OK/click**: focused without a click, ←/→ moves focus between the row's controls (geometric search — definitively resolves "alternation only at 100%"); OK toggles the mode; with the mode active, ←/→ adjusts the value. Visual signal of the mode: panel with accent tint (12%), stable 0.85 accent ring, and the value in accent; the footer caption mentions "OK on the window slider: adjust" (pt/en). The brightness and night filter sliders keep direct ←/→ adjustment (no horizontal collision in that row). **Round 15 (user decision: "the night comfort slider should also be onclick"):** the night filter slider moves to the **same click (OK) gate** as the window sliders; the footer caption generalized to "OK on the slider: adjust" (pt/en). Verified on a real device (emulator 960×540dp): RIGHT from the toggle reaches the filter, a second RIGHT does not adjust, OK activates the mode and RIGHT increases (captures n0/n1/n2). **Round 16 (user bug: "each D-pad press changes 10% instead of 5%"):** the slider's ←/→ handler reacted to `KeyDown` **and** to the `KeyUp` of each physical press; when recomposition fell between the two events, the `KeyUp` recalculated the target from the already-updated value and the press counted as +10% (timing-dependent — on a fast emulator it came out +5, on a real TV it came out +10). Fix: **only `KeyEventType.KeyDown` adjusts**; held-key repeat keeps doing 5%-by-5% scrubbing. **Debounce/delay is not needed** — the cause is the double reaction to the Down/Up pair, not an event burst; the type filter makes the step deterministic per press. S2 open items registered: the disabled thumb ring still accent (F4) and the missing loading state (F8). **Round 3 (2026-12-17 — D-19, user bug: "↑ on the window brightness slider lands on Enable, I expected Save"):** ↑ from the window sliders (row 3) no longer gives the "step" ↑→neighbor slider and becomes **symmetric** (user decision): each slider goes up to the corresponding control on the scheduling row — ↑ from "Night intensity" → **Enable**, ↑ from "Window brightness" → **Save**. Deterministic routing by anchor (`requestFocus` on `anchors[4]` / new `salvarAnchor`), **not** geometric — the geometric search landed on the End `+` button (closest to the center of the right slider) and is unstable under Robolectric. ↓ between the two sliders and ←/→ (adjustment by OK click) remain (Round 11/12). Side fix (D-18): the RF-10 Toast is not redelivered after a language switch (event not retained — `replay=0` on the hub flow), eliminating the "ghost toast" on Activity recreation. **Round 4 (2026-12-17 — D-20, user bugs from the round 3 retest):** **(a)** ↓ from the scheduling row becomes **positional/symmetric** (user decision, mirroring the ↑ of D-19): ↓ from Enable/Start/End → **Night intensity** (left slider); ↓ from **Save** → **Window brightness** (right slider) — before, ↓ from the whole row always landed on the left slider ("step" that trapped focus on the wrong destination). Deterministic routing by anchor (`anchors[5]`/`anchors[6]`) with tracking of the row's right control (`topRightFocused`, observer on a wrapper of its own for Save — D-13r9). **(b)** the language switch gains a **confirmation toast** (`toast_locale_changed`, pt "Idioma alterado" / en "Language changed"), displayed **in the target language**: the `HubEvent.LocaleChanged(tag)` event is emitted before `setApplicationLocales` (Activity recreation would cancel the old collector — with `replay=0` the event would be lost) and the toast uses an application context with the new locale's `Configuration`, surviving the recreation (system window). The "Toast" row of the matrix now includes the language confirmation. **Round 14 (2026-12-28 — D-27..D-30, user reports):** topbar icon spacing compensated for the `IconButton` box margin (D-27); the icon's focus cue is suppressed while the About dialog is open (D-28); the dialog close button uses the project's explicit-action metric — fixed 160 dp, centered in the card (D-29, releases 1.2.2/1.2.3); **unified focus semantics between button classes (D-30, user decision):** a focused primary uses the same treatment as the secondary (`Tv.focus` panel + 4 dp accent ring + scale, text `textPrimary`); the accent fill returns when unfocused (class semantics preserved in the default state) — a single ring color cannot satisfy ≥3:1 on both amber and dark (WCAG 2.2 AA 1.4.11), hence the shared dark panel on focus; verified on the real device (focused Save ≡ focused close). **Round 15 (2026-12-28 — D-31, user feedback on D-30):** the unification was reverted — the pre-unification focused-primary effect (accent background + navy ring) was judged better; the About dialog's single action moves to the **primary class** (same effect as Save: accent fill, navy ring on focus, scale), keeping the 160 dp centered metric (D-29).

**D-14 revision — horizontal strips (user request 2026-12-17):** the hub went from 3 vertical columns to 3 stacked horizontal strips (title above the controls), because Compose's geometric focus search made navigation between columns unpredictable (e.g., ↓ from the Brightness slider jumped to the Scheduling stepper). Navigation model: ↑/↓ = nearest adjacent strip/row; ←/→ = within the row (the slider adjusts the value; exiting the slider = ↑/↓). The Scheduling strip uses 2 rows at 960dp width (6 controls do not fit in one row). The hub gains vertical scrolling as a safety net for the banner+540dp case. Geometry verified by test (`HubStripGeometryTest`: stacked strips, full width, row 2 sliders below the steppers) and by screenshots on the emulator.
| Empty/error | scheduling off → fields disabled + "Inactive" chip; permission denied → banner + effects blocked | Recovery via the dialog |

## Tokens (semantics derived from the icon — "night/light" theme)
Palette reworked from the icon's colors (night sky + amber light + warm white + star gray), as requested by the user (2026-12-16):

| Token | Value | Role |
|---|---|---|
| `surface` | #10182B | background (the icon's night sky) |
| `surface-raised` | #1B2233 | zones/cards/dialog (darkened half of the icon screen) |
| `surface-focus` | #263248 | background under focus / selected segment |
| `border-subtle` | #2E3A52 | borders (the icon's TV stand) |
| `text-primary` | #F7F1E3 | primary text and values (warm white derived from the #FFDE8A light) |
| `text-secondary` | #9AA7BD | hints and secondary text (bluish gray) |
| `text-disabled` | #7D8896 | disabled and footer hint (≥4.5:1 on `surface`) |
| `accent-primary` / ring | #FFC24B | interaction, focus, selection, slider (the icon's amber moon/sun light) |
| `accent-contrast` | #10182B | text on accent |
| `status-on` | #FFC24B | active/on — "light on" (the same light as the icon) |
| `status-off` | #5B6472 | inactive/off (the icon's star gray) |
| `danger` | #F87171 | blocking permission banner and **−** button (red) |
| `plus-blue` | #4DA3FF | **+** button (blue) — contrast on `surface-raised` ≈6.1:1 (≥3:1 WCAG AA non-textual) |
| `track` | #232E45 | slider/pill off tracks |

**+/− button semantics (revision 2026-12-16):** `−` in red (`danger`), `+` in blue (`plus-blue`), both WCAG AA: colored border/glyph on `surface-raised` ≥3:1 (− ≈5.8:1, + ≈6.1:1); in the solid states (pressed/selected) the glyph uses `accent-contrast` (#10182B) on the full color (≥6:1). States defined in the `Spec / Steppers` frame:
| State | Appearance |
|---|---|
| default | `surface-raised` background, 2px border in the button's color, glyph in the color |
| hover (→ **focus** on TV) | background with color tint (25%), border in the color, glyph in the color, 2px accent ring |
| onclick (→ **pressed**) | solid background in the color, `accent-contrast` glyph |
| selected (→ engaged) | solid background in the color + accent ring |

TV mapping: there is no pointer — `hover` materializes as D-pad focus, `onclick` as transient pressed, `selected` as engaged focus.

**Extended to all buttons (Nielsen consistency #4, user request 2026-12-16):** the same 4-state system applies to the **primary** (Save / Grant permission), **secondary** (Open settings / Check again / Cancel / Configure) and **segment** (PT | EN) classes, documented in the `Spec / Steppers` frame:
| Class | default | hover (focus) | onclick (pressed) | selected |
|---|---|---|---|---|
| primary | solid accent + `accent-contrast` glyph | accent + accent ring | darkened accent (#E0A836) | accent + ring |
| secondary | `surface-raised` + subtle border + light text | `surface-focus` + accent border + ring | solid accent + dark glyph | solid accent + ring |
| segment | transparent + subtle border + secondary text | `surface-focus` + accent border + ring | solid accent + dark glyph | `surface-focus` + accent border (current selection) |

**Semantics (day/night narrative):** *light* = interaction/active (amber lights up what is on: slider, toggle, chip, primary button); *night* = surface (navy); *warm white* = data/legibility; *star gray* = secondary/inactive. Accent never communicates data state. Verified contrasts: `accent` on `surface` ≈ 10:1; `text-primary` on `surface` ≈ 15:1; `text-secondary` ≈ 7:1; all ≥4.5:1.

## Typography
- **Fonts (user decision, reinforced on 2026-12-16):** titles in **Google Sans Flex** (successor to Google Sans, Bold — title 56, heading 36, steppers 48); descriptions/labels/values in **Roboto** (Regular/Medium/Bold — labels 28, body 28, values 28, small 24). Roboto is the Android TV system font, reinforcing platform coherence.
- **Verified in this session:** the "Google Sans" family does not exist in the Figma MCP sandbox (confirmed error: family does not exist); "Google Sans Flex" loads with all styles (Thin→Black). `gs-*` text styles already declared with the final fonts, line-height (115–145%) and letter-spacing (title −0.5px, heading −0.2px).
- Comparable numbers with tabular-nums in the HTML prototype.

## Deep improvement round (completed)
Root-cause fixes for the user's complaints (icon, spacing, centering, typography):
1. **App icon (revision 6):** smooth diagonal cut **bottom-left→top-right** (edge of a giant circle R=300, no aliasing/rotation/gradient); **sun with 4 symmetric rays and uniform 2px gap** (bug fixed: the right/bottom rays touched the circle while top/left had a gap); **crescent moon bottom-right**; **5 stars** in the night sky positioned outside the dividing line and the moon. No TV frame. Dedicated screenshot: `prototype/screenshots/figma-icon.png`.
2. **Palette derived from the icon:** day/night semantics reworked (see token table) — amber light = on/interaction; navy = surface; warm white = text; star gray = secondary/inactive.
3. **Spacing (root cause found):** the gap between zones (32px) was **less than 2×** the inner gap — violating acceptance criterion 2. Fixed: 544px zones with **48px gap = 3× the 16px inner gap**; uniform inner rhythm of 16 (audited via Plugin API: gaps 16–17px, line rounding).
4. **Centering (root cause found):** texts positioned with a fixed y did not center (height varies by font/language). Introduced `vc()`/`ctr2()` helpers that center by the text's **measured height** — chip, PT/EN segments, banner buttons, steppers, toggles and footer now centered by measurement. **Reinforcement (2026-12-16):** the "Active" chip had its dot+text group at a fixed x (16/48) → asymmetric margins (16 vs 52); fixed to horizontal centering of the group by measurement (symmetric 42/42 margins).
5. **Typography:** Google Sans Flex (titles) + Roboto (descriptions) — see section above.
6. **Full layout scan (automated audit via Plugin API):** inner rhythm (gaps 16 measured, not assumed), zone padding 32, values aligned to the right, icon centered in the heading, topbar optical axis, center of the banner buttons (relative coords), footer gap 32 + safe area, absence of emoji glyphs. Two rounds of formula fixes in the scan itself (absolute vs relative coords; 28px icons filtered out of the control set) → final result: **0 inconsistencies**.
7. **Native icons (Material style, drawn with vector primitives):** sun (Screen), moon (Night comfort), clock (Scheduling), alert circle (banner), plus/minus (steppers), padlock (dialog). Rationale: the Android TV platform uses Material iconography; native icons improve recognition (heuristic 6) without depending on text. Slider hint rewritten without emoji glyphs ("Use the arrows to adjust").
8. **Scan failure identified and fixed (2026-12-16):** the user pointed out that the scan "failed" — a numeric audit revealed that the **stepper rows and the Save button** of the Scheduling zone were at `x=0` (without the zone's 32 padding), while toggles/sliders used `x=32` → labels glued to the card's left edge and the `+` button misaligned from the common right edge (`On`/`70%`). Cause of the scan failure: it checked vertical rhythm and values *inside* the groups, but not the **horizontal padding of rows relative to the zone**. Extended scan (all rows: `x=32` and `x+width=512`) → **0 inconsistencies**; nodes moved and screenshot re-inspected.
- **Post-round verification:** full layout scan with **0 inconsistencies** + gate B/B2 via Plugin API with **0 violations** + rhythm audit; screenshots `figma-hub.png` / `figma-dialog.png` / `figma-icon.png` re-inspected (native icons legible, banner with alert, steppers with plus/minus, zones aligned, footer in the safe area).

## Verification gates (result)
Executed in the current session via Figma MCP (Plugin API) and screenshots.

| Gate | Result | Details |
|---|---|---|
| A (text contrast) | **Pass** | Icon-derived palette revalidated: `text-primary` on `surface` ≈15:1; `text-secondary` ≈7:1; `text-disabled` (#7D8896) ≈4.9:1; `accent-contrast` on `accent-primary` ≈10:1. All ≥4.5:1. |
| A2 (non-textual) | **Pass** | Ring/focus (amber accent) ≥3:1 against adjacent backgrounds; accent fill vs track ≥3:1; pill/status border ≥3:1. |
| B (geometry) | **Pass** | Verification via Plugin API: no child exceeds parent/screen; no text overflows. Fix cycles: slider/thumb, steppers 48px, toggle state, banner wrap, dialog wrap (final violCount = 0). |
| B2 (overlap) | **Pass** | No text intersection >25%; registered exception: dialog scrim over the hub (intentional figure-ground) and preview layer in the HTML prototype. |
| C (visual) | **Pass** | Screenshots `prototype/screenshots/figma-hub.png` and `figma-dialog.png` inspected: banner with correct wrap, toggles without collision, steppers centered, zones aligned. |

**Stop criterion met:** gates A/A2/B/B2/C passing, acceptance criteria met, no severity 3/4. Fix cycles: 3 (limit).

## Heuristic audit (manual)
The `ux-heuristics` skill is denied by the config permission (`ux-*` deny); the audit was done manually against Nielsen's 10 heuristics:
1. Visibility of status: chip, toggles, values and banner communicate state ✓
2. User language: everyday terms ("Screen brightness (dimming)") ✓
3. Control and freedom: Back, Cancel in the dialog, reversible toggles ✓
4. Consistency: single slider/toggle/stepper patterns; D-pad convention ✓
5. Error prevention: steppers clamped (RN-03); banner avoids silent failure ✓
6. Recognition: values and states always visible ✓
7. Flexibility: N/A (single TV user)
8. Minimalism: no redundant dividers/decoration ✓
9. Recognize/recover from errors: banner + dialog guide; toast confirms ✓
10. Help: navigation hint in the footer ✓
No severity > 2.

## Implementation notes
- Figma: frames without an explicit fill come out white in the Plugin API → use `fills=[]` on transparent containers; centering labels by measuring text width; `setCurrentPageAsync` mandatory; paints do not accept variable aliases (hex faithful to the tokens, `color/*` variables in the "TVSC Tokens" collection as reference).
- The mirrored HTML prototype will be rebuilt in a later stage (decision of 2026-12-16: rebuild in Figma first).