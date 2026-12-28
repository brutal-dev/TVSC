package dev.tvsc.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tvsc.ui.theme.Tv
import androidx.compose.foundation.Canvas

/**
 * Componentes reutilizáveis com os estados da Etapa 2:
 * default / hover (foco TV) / onclick (pressed) / selected.
 * Mapeamento TV: foco D-pad = hover; pressionado = pressed.
 *
 * D-13: a indicação de seleção combina três sinais visíveis à distância de TV:
 * escala do item (1.05), bbox de fundo (`Tv.focus`) e anel accent 4dp.
 *
 * IMPORTANTE (D-13r3): `onFocusChanged` deve vir ANTES de `focusable()` na
 * cadeia de modifiers e ser o único observador de foco do nó — com um
 * observador depois de `focusable()` (ou dois observadores no mesmo nó) o
 * callback pode receber `isFocused=false` mesmo com o nó focado (visto em
 * Robolectric e em TV real com dois observadores), matando o visual de foco.
 */

/** Escala do item focado (animação curta e snappy). */
@Composable
private fun focusScale(focused: Boolean): Float {
    val target = if (focused) 1.05f else 1f
    val scale by animateFloatAsState(target, animationSpec = tween(120), label = "focusScale")
    return scale
}

/**
 * Knob de efeitos de foco (D-13r7): o breath in/out é uma animação contínua
 * enquanto o controle está focado — correto em TV, porém impede o "idle" do
 * Espresso em testes JVM. Testes desligam via [breathEnabled] = false; o
 * app em dispositivo mantém o padrão (true).
 */
object FocusFx {
    @JvmStatic
    var breathEnabled: Boolean = true
}

/**
 * Pulso de "breath" in/out leve enquanto o controle está selecionado
 * (D-13r7/r9, feedback do usuário): oscila 1.2 ↔ 0.8 em ciclos de 900 ms.
 * O vale 0.8 mantém o anel accent composto >= 3:1 sobre o fundo adjacente
 * (Gate A2): alpha do anel 0.6×pulse = 0.48↔0.72. A animação só corre com
 * foco (LaunchedEffect condicional) — sem custo de CPU em repouso (RNF-07).
 */
@Composable
private fun breathPulse(focused: Boolean): Float {
    if (!FocusFx.breathEnabled) return 1f
    val anim = remember { Animatable(1f) }
    LaunchedEffect(focused) {
        if (focused) {
            while (true) {
                anim.animateTo(0.8f, tween(900))
                anim.animateTo(1.2f, tween(900))
            }
        } else {
            anim.snapTo(1f)
        }
    }
    return anim.value
}

/**
 * Painel de foco (D-13r5/r7, feedback do usuário): preenchimento
 * **translúcido** (`Tv.focus` a 35%) + anel accent 4dp a 60% de alpha, ambos
 * com fade de entrada/saída e **breath in/out** enquanto focado.
 */
@Composable
private fun focusPanelModifier(focused: Boolean, shape: Shape, adjusting: Boolean = false): Modifier {
    val a by animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(120),
        label = "focusPanel",
    )
    val pulse = breathPulse(focused)
    // D-14r12: no modo de ajuste (click OK no slider) o painel ganha tinta
    // accent e anel mais forte e estável — sinal visual do modo sem custo de
    // altura vertical (a linha 3 fica no limite de 540dp).
    return if (adjusting && focused) {
        Modifier
            .background(Tv.accent.copy(alpha = 0.12f * a), shape)
            .border(4.dp, Tv.accent.copy(alpha = 0.85f * a), shape)
    } else {
        Modifier
            .background(Tv.focus.copy(alpha = 0.35f * a * pulse), shape)
            .border(4.dp, Tv.accent.copy(alpha = 0.6f * a * pulse), shape)
    }
}

@Composable
fun TvSlider(
    label: String,
    value: Int,
    enabled: Boolean = true,
    hint: String? = null,
    clickToAdjust: Boolean = false,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    /* D-14r12 (decisão do usuário): com clickToAdjust, a possibilidade de
       aumentar/diminuir só se ativa depois de um click (OK) no slider; sem o
       ajuste ativo, ←/→ deixam a busca geométrica mover o foco entre os
       controles da linha (resolve o "só sai em 100%"). O estado reseta ao
       perder o foco. */
    var adjusting by remember { mutableStateOf(false) }
    LaunchedEffect(focused) { if (!focused) adjusting = false }
    val focusShape = RoundedCornerShape(Tv.radiusControl)
    Column(
        modifier
            // D-13r4: SEM escala de foco no slider — ele ocupa a largura toda da
            // faixa e a escala 1.05× empurrava as pontas (label/valor/anel) para
            // fora da tela. O cue do slider = painel translúcido + anel 4dp.
            .then(focusPanelModifier(focused, focusShape, adjusting))
            // D-13r6: padding interno maior — o anel 4dp não encosta/colapsa nos
            // glifos do label/valor/track.
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .onFocusChanged { focused = it.isFocused }
            // Rodada 10 (decisão do usuário): o slider é FOCÁVEL mesmo
            // desabilitado — a navegação ←/→ entre os sliders da linha funciona
            // com o Agendamento/Modo noturno desligados; o AJUSTE continua
            // gated por `enabled` (handler abaixo retorna false quando
            // desabilitado, deixando a busca geométrica mover o foco).
            .focusable()
            .onPreviewKeyEvent { e ->
                if (!enabled) return@onPreviewKeyEvent false
                /* D-13r8: nas extremidades da faixa (0 e 100) o slider LIBERA
                   ←/→ (return false) para a busca geométrica mover o foco ao
                   vizinho da linha — antes o slider consumia todas as setas e o
                   usuário não conseguia sair de "Intensidade noturna" para
                   "Brilho na janela" (feedback do usuário).
                   D-14r12: com clickToAdjust, o modo padrão é navegação (←/→
                   não consome); o ajuste só após click OK (Center) no slider. */
                when (e.key) {
                    Key.DirectionCenter, Key.Enter ->
                        if (clickToAdjust && e.type == KeyEventType.KeyDown) {
                            adjusting = !adjusting
                            true
                        } else {
                            false
                        }
                    Key.DirectionLeft, Key.DirectionRight ->
                        // D-14r16 (bug do usuário: "passo pulando de 5% para 10%"):
                        // um toque físico gera Down+Up; sem filtro de tipo o Up
                        // recalculava o alvo após a recomposição e o toque valia
                        // +10%. Somente KeyDown ajusta; repeat (tecla segurada)
                        // continua fazendo scrub de 5% em 5%.
                        if (e.type != KeyEventType.KeyDown) {
                            false
                        } else if (clickToAdjust && !adjusting) {
                            false
                        } else if (e.key == Key.DirectionLeft) {
                            if (value > 0) { onChange((value - 5).coerceIn(0, 100)); true } else false
                        } else {
                            if (value < 100) { onChange((value + 5).coerceIn(0, 100)); true } else false
                        }
                    else -> false
                }
            },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                label, color = if (enabled) Tv.textPrimary else Tv.textDisabled,
                fontSize = Tv.bodySp, fontWeight = FontWeight.Medium,
            )
            Text(
                "$value%", color = if (adjusting) Tv.accent
                else if (enabled) Tv.textPrimary else Tv.textDisabled,
                fontSize = Tv.bodySp, fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(Tv.gapInner))
        val frac = value.coerceIn(0, 100) / 100f
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(Tv.thumb),
        ) {
            val midY = size.height / 2
            val trackH = 8.dp.toPx()
            val top = midY - trackH / 2
            val radius = CornerRadius(trackH / 2)
            // trilha
            drawRoundRect(Tv.track, Offset(0f, top), Size(size.width, trackH), radius)
            // preenchimento (luz = aceso)
            drawRoundRect(if (enabled) Tv.accent else Tv.statusOff, Offset(0f, top), Size(size.width * frac, trackH), radius)
            // thumb: núcleo branco 16dp + ring accent 2dp (medido no protótipo)
            val x = size.width * frac
            drawCircle(if (enabled) Tv.textPrimary else Tv.statusOff, radius = 8.dp.toPx(), center = Offset(x, midY))
            drawCircle(
                Tv.accent, radius = 9.dp.toPx(), center = Offset(x, midY),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
            )
        }
        if (hint != null) {
            Spacer(Modifier.height(Tv.gapInner))
            Text(hint, color = Tv.textSecondary, fontSize = Tv.smallSp)
        }
    }
}

@Composable
fun TVToggle(
    label: String,
    stateText: String,
    on: Boolean,
    enabled: Boolean = true,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val focusShape = RoundedCornerShape(Tv.radiusControl)
    val scale = focusScale(focused)
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(focusPanelModifier(focused, focusShape))
            // D-13r6: padding interno maior — anel 4dp não colapsa nos glifos
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .onPreviewKeyEvent { e ->
                if ((e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyUp && enabled) { onToggle(); true } else false
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) Tv.textPrimary else Tv.textDisabled,
            fontSize = Tv.bodySp, fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .size(width = 48.dp, height = 24.dp)
                .clip(RoundedCornerShape(Tv.radiusPill))
                .background(if (on) Tv.accent else Tv.track),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = if (on) 27.dp else 3.dp)
                    .size(18.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) Tv.accentContrast else Tv.textSecondary),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            stateText, color = Tv.textPrimary, fontSize = Tv.bodySp, fontWeight = FontWeight.Medium,
        )
    }
}

enum class StepKind { PLUS, MINUS }

/** Botão step (− / +) com cor própria (vermelho/azul) e estados. */
@Composable
fun StepButton(
    kind: StepKind,
    enabled: Boolean = true,
    onStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val color = if (kind == StepKind.PLUS) Tv.plusBlue else Tv.minusRed
    val scale = focusScale(focused)
    val pulse = breathPulse(focused && enabled)
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .size(Tv.stepSize)
            .clip(RoundedCornerShape(Tv.radiusControl))
            .background(
                when {
                    pressed && enabled -> color
                    focused && enabled -> color.copy(alpha = 0.25f)
                    else -> Tv.raised
                },
            )
            .border(
                width = if (focused && enabled) 4.dp else 2.dp,
                color = if (focused && enabled) Tv.accent.copy(alpha = 0.6f * pulse) else color,
                shape = RoundedCornerShape(Tv.radiusControl),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .onPreviewKeyEvent { e ->
                if (!enabled) return@onPreviewKeyEvent false
                when {
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyDown -> { pressed = true; true }
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyUp -> { pressed = false; onStep(); true }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val glyph = if (pressed) Tv.accentContrast else color
        if (kind == StepKind.MINUS) {
            Box(Modifier.size(width = 10.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)).background(glyph))
        } else {
            Box(contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 10.dp, height = 2.dp).clip(RoundedCornerShape(1.dp)).background(glyph))
                Box(Modifier.size(width = 2.dp, height = 10.dp).clip(RoundedCornerShape(1.dp)).background(glyph))
            }
        }
    }
}

/** Botão primário (accent) com estados. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val scale = focusScale(focused)
    val pulse = breathPulse(focused && enabled)
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(Tv.btnH)
            .clip(RoundedCornerShape(Tv.radiusControl))
            .background(
                when {
                    !enabled -> Tv.track
                    pressed -> Tv.pressedDark
                    // D-30 (decisão do usuário): semântica de foco unificada
                    // entre as classes — o focused primary usa o mesmo painel
                    // Tv.focus do secondary (anel accent 4dp + scale). O anel
                    // navy anterior só contrastava sobre accent; um único
                    // anel não satisface ≥3:1 nos dois fundos, então o fundo
                    // escuro do painel passa a ser comum aos dois.
                    focused -> Tv.focus
                    else -> Tv.accent
                },
            )
            .then(
                // D-30: anel accent 4dp — mesmo efeito do SecondaryButton.
                if (focused && enabled) {
                    Modifier.border(4.dp, Tv.accent.copy(alpha = 0.6f * pulse), RoundedCornerShape(Tv.radiusControl))
                } else {
                    Modifier
                },
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .onPreviewKeyEvent { e ->
                if (!enabled) return@onPreviewKeyEvent false
                when {
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyDown -> { pressed = true; true }
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyUp -> { pressed = false; onClick(); true }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = when {
                !enabled -> Tv.textDisabled
                pressed -> Tv.accentContrast
                focused -> Tv.textPrimary
                else -> Tv.accentContrast
            },
            fontSize = Tv.bodySp, fontWeight = FontWeight.Medium,
        )
    }
}

/** Botão secundário (raised + borda) com estados. */
@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val scale = focusScale(focused)
    val pulse = breathPulse(focused && enabled)
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .height(Tv.btnH)
            .clip(RoundedCornerShape(Tv.radiusControl))
            .background(
                when {
                    pressed && enabled -> Tv.accent
                    focused && enabled -> Tv.focus
                    else -> Tv.raised
                },
            )
            .border(
                width = if (focused && enabled) 4.dp else 2.dp,
                color = if (focused && enabled) Tv.accent.copy(alpha = 0.6f * pulse) else Tv.border,
                shape = RoundedCornerShape(Tv.radiusControl),
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .onPreviewKeyEvent { e ->
                if (!enabled) return@onPreviewKeyEvent false
                when {
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyDown -> { pressed = true; true }
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyUp -> { pressed = false; onClick(); true }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (pressed && enabled) Tv.accentContrast else Tv.textPrimary,
            fontSize = Tv.bodySp, fontWeight = FontWeight.Medium,
        )
    }
}

/** Segmento de idioma PT | EN com estados (selected = opção ativa). */
@Composable
fun LangSegment(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    firstOptionModifier: Modifier = Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(Tv.radiusControl))
            .border(2.dp, Tv.border, RoundedCornerShape(Tv.radiusControl))
            .padding(2.dp),
    ) {
        for (opt in listOf("pt", "en")) {
            var focused by remember(opt) { mutableStateOf(false) }
            var pressed by remember(opt) { mutableStateOf(false) }
            val isSel = selected == opt
            val scale = focusScale(focused)
            val pulse = breathPulse(focused)
            Box(
                (if (opt == "pt") firstOptionModifier else Modifier)
                    // D-26: testTag por opção — o nó focado da opção é o Box
                    // (focusable), não o Text interno; o tag dá handle
                    // determinístico para a navegação D-pad nos testes.
                    .testTag("lang-$opt")
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .size(width = 46.dp, height = Tv.btnH)
                    .clip(RoundedCornerShape(Tv.radiusControl))
                    .background(
                        when {
                            pressed -> Tv.accent
                            isSel -> Tv.focus
                            focused -> Tv.focus.copy(alpha = 0.5f)
                            else -> Color.Transparent
                        },
                    )
                    .then(
                        if (focused && !pressed) {
                            Modifier.border(4.dp, Tv.accent.copy(alpha = 0.6f * pulse), RoundedCornerShape(Tv.radiusControl))
                        } else {
                            Modifier
                        },
                    )
                    .onFocusChanged { focused = it.isFocused }
                    .focusable()
                    .onPreviewKeyEvent { e ->
                        when {
                            (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyDown -> { pressed = true; true }
                            (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyUp -> { pressed = false; onSelect(opt); true }
                            else -> false
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    opt.uppercase(),
                    color = if (pressed) Tv.accentContrast else if (isSel) Tv.textPrimary else Tv.textSecondary,
                    fontSize = Tv.bodySp, fontWeight = FontWeight.Medium,
                )
                // bracket accent no lado da seleção (estilo do protótipo Figma)
                if (isSel && !pressed) {
                    Box(
                        Modifier
                            .align(if (opt == "pt") Alignment.CenterEnd else Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(2.dp)
                            .background(Tv.accent),
                    )
                }
            }
        }
    }
}

/** Chip de status do agendamento. */
@Composable
fun StatusChip(text: String, active: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(Tv.radiusPill))
            .border(2.dp, if (active) Tv.accent else Tv.statusOff, RoundedCornerShape(Tv.radiusPill))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (active) Tv.accent else Tv.statusOff),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text, color = if (active) Tv.accent else Tv.textSecondary,
            fontSize = Tv.smallSp, fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Botão somente-ícone (topbar do hub): foco D-pad com o cue de painel da
 * casa (D-13: escala + bbox translúcido + anel accent) e OK (KeyUp) para
 * abrir — mesma convenção de [SecondaryButton]/[StepButton].
 * [contentDescription] dá nome ao ícone para acessibilidade (TalkBack).
 */
@Composable
fun IconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showFocusCue: Boolean = true,
    icon: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    // D-28: o cue é suprimido com um dialog aberto — o foco migra para a
    // janela do dialog, mas o visual de foco do ícone persistia na tela real
    // (observação do usuário na verificação do 1.2.1).
    val cue = focused && showFocusCue
    val scale = focusScale(cue)
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .size(Tv.stepSize)
            .clip(RoundedCornerShape(Tv.radiusControl))
            .then(focusPanelModifier(cue, RoundedCornerShape(Tv.radiusControl)))
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .semantics { this.contentDescription = contentDescription }
            .onPreviewKeyEvent { e ->
                when {
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyDown -> {
                        pressed = true; true
                    }
                    (e.key == Key.DirectionCenter || e.key == Key.Enter) && e.type == KeyEventType.KeyUp -> {
                        pressed = false; onClick(); true
                    }
                    else -> false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer { alpha = if (pressed) 0.5f else 1f }) { icon() }
    }
}