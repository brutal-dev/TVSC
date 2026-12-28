package dev.tvsc.ui.hub

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.tvsc.BuildConfig
import dev.tvsc.R
import dev.tvsc.core.STEP_MINUTES
import dev.tvsc.ui.components.ClockIcon
import dev.tvsc.ui.components.IconButton
import dev.tvsc.ui.components.InfoIcon
import dev.tvsc.ui.components.LangSegment
import dev.tvsc.ui.components.LockIcon
import dev.tvsc.ui.components.MoonIcon
import dev.tvsc.ui.components.PrimaryButton
import dev.tvsc.ui.components.SecondaryButton
import dev.tvsc.ui.components.StatusChip
import dev.tvsc.ui.components.StepButton
import dev.tvsc.ui.components.StepKind
import dev.tvsc.ui.components.SunIcon
import dev.tvsc.ui.components.TVToggle
import dev.tvsc.ui.components.TvSlider
import dev.tvsc.ui.theme.Tv

private fun fmtTime(min: Int): String = "%02d:%02d".format(min / 60, min % 60)

@Composable
fun HubScreen(vm: HubViewModel, modifier: Modifier = Modifier) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    var showPermDialog by remember { mutableStateOf(false) }
    // Dialog Sobre (créditos de desenvolvimento + versão do APK), aberto
    // pelo ícone de informações na topbar.
    var showAboutDialog by remember { mutableStateOf(false) }
    // RF-08/D-07/D-14: foco inicial no primeiro controle — sem ele as setas do
    // D-pad não têm ponto de partida e nada responde na TV. Retry: em dispositivo
    // real o primeiro pedido pode rodar antes do nó estar anexado (v2rayNG#6285).
    // Navegação determinística (D-14): ↑/↓ movem entre LINHAS de controle
    // (âncora por linha); a busca geométrica do Compose saltava faixas quando
    // uma linha intermediária tinha controles desabilitados.
    // Linhas rastreadas: -2 topbar, -1 banner de permissão, 0..3 faixas/linhas
    // de controle; a linha 3 tem dois sliders lado a lado tratados como
    // sub-linhas virtuais 3/4 (D-14r11). Âncora por linha para ↑/↓
    // determinístico (D-14); o banner e a topbar entram no grafo para o D-pad
    // não "pular" faixas a partir deles.
    val anchors = remember { Array(7) { FocusRequester() } }
    // D-19: anchor do botão Salvar — ↑ a partir de "Brilho na janela" (slider
    // direito da linha 3) aterrissa aqui (simétrico: slider direito → último
    // controle da linha de agendamento). Salvar não é âncora de linha, então
    // tem FocusRequester próprio.
    val salvarAnchor = remember { FocusRequester() }
    var focusedRow by remember { mutableStateOf(0) }
    // D-14r11: qual slider da linha 3 está focado (0 = Intensidade noturna,
    // 1 = Brilho na janela); usado pelo grafo ↑/↓ entre os dois.
    var schedSub by remember { mutableStateOf(0) }
    // D-20 (bug do usuário: ↓ de Salvar caía em Intensidade noturna): a linha de
    // agendamento (linha 2) tem controles à esquerda (Ativar/Início/Término) e
    // à direita (Salvar); ↓ desce para o slider CORRESPONDENTE da linha 3.
    // flag marca qual dos dois está focado (observador no wrapper do Salvar).
    var topRightFocused by remember { mutableStateOf(false) }
    // D-14r: o retry de foco inicial NÃO pode roubar o foco depois que a linha 0
    // já foi focada (senão a navegação do usuário nos primeiros ~1s era revertida).
    var row0Focused by remember { mutableStateOf(false) }
    /* Rastreamento de linha NO container da linha (hasFocus = nó ou descendente
       focado): um único observador por nó. Duas chamadas de onFocusChanged no
       MESMO nó (a do rowModifier antigo + a interna do componente) faziam apenas
       a primeira disparar — o estado visual de foco do componente morreria. */
    fun rowFocusModifier(row: Int): Modifier =
        Modifier.onFocusChanged {
            if (it.hasFocus) {
                focusedRow = row
                if (row == 0) row0Focused = true
            }
        }
    fun anchorModifier(row: Int): Modifier = Modifier.focusRequester(anchors[row + 2])
    LaunchedEffect(Unit) {
        repeat(20) {
            if (row0Focused) return@LaunchedEffect
            try {
                anchors[2].requestFocus()
            } catch (_: Throwable) {
                // nó ainda não anexado; tenta de novo
            }
            kotlinx.coroutines.delay(50)
        }
    }
    // RF-10: retorno tátil + sonoro na ativação (dispositivos sem vibração ignoram o háptico).
    val view = LocalView.current
    val audio = remember { view.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val feedback: () -> Unit = {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        audio.playSoundEffect(AudioManager.FX_KEY_CLICK)
    }
    // RF-10: notificações flutuantes para os eventos do VM.
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            // D-20: o toast do locale usa o idioma DE DESTINO — a troca recria a
            // Activity, então resolve a string com um contexto de aplicação
            // configurado para o novo idioma (sobrevive à recriação; janela de
            // sistema, não da Activity).
            val toastContext: Context? = if (event is HubEvent.LocaleChanged) {
                val conf = android.content.res.Configuration(context.resources.configuration)
                conf.setLocale(java.util.Locale.forLanguageTag(event.tag))
                context.applicationContext.createConfigurationContext(conf)
            } else null
            val msgRes = when (event) {
                HubEvent.NightOn -> R.string.toast_night_on
                HubEvent.NightOff -> R.string.toast_night_off
                HubEvent.ScheduleOn -> R.string.toast_sched_on
                HubEvent.ScheduleOff -> R.string.toast_sched_off
                HubEvent.Saved -> R.string.toast_saved
                HubEvent.InvalidWindow -> R.string.toast_invalid_window
                is HubEvent.LocaleChanged -> R.string.toast_locale_changed
                is HubEvent.Permission ->
                    if (event.granted) R.string.toast_perm_granted else R.string.toast_perm_denied
            }
            // D-14r11: Toast exige o looper principal; em teste JVM o collector
            // pode ser retomado pelo interceptor de apply do compose-test numa
            // thread sem looper (NPE em ShadowToast). Postar no main looper
            // mantém produção e teste seguros — em produção o post roda no
            // próximo laço do main (latência de ms, irrelevante para o Toast).
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                Toast.makeText(toastContext ?: context, msgRes, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Tv.surface)
            // D-13r9 (auditoria F1): padding vertical MIGRA para dentro do
            // conteúdo rolável — o viewport de verticalScroll passa a ser a tela
            // cheia (1080px em 540dp), senão o rodapé era clipado em 1016px no
            // lançamento fresco. Horizontal fica no Box.
            .padding(horizontal = Tv.pad)
            .then(modifier)
            .onPreviewKeyEvent { e ->
                // D-14: ↑/↓ movem entre linhas de controle de forma determinística
                // (âncora por linha); ←/→ permanece na busca geométrica (dentro da
                // linha; slider ajusta o valor). Repetição de tecla segurada ignorada.
                if (e.nativeKeyEvent.repeatCount == 0 && e.type == KeyEventType.KeyDown &&
                    (e.key == Key.DirectionUp || e.key == Key.DirectionDown)
                ) {
                    val dir = if (e.key == Key.DirectionDown) 1 else -1
                    // D-19 (decisão do usuário): ↑ a partir da linha dos sliders da
                    // janela (linha 3) sai da linha de forma SIMÉTRICA — cada slider
                    // sobe para o controle correspondente da linha de agendamento:
                    // "Intensidade noturna" (esq) -> Ativar; "Brilho na janela"
                    // (dir) -> Salvar. Evita o "degrau" ↑→Intensidade noturna que
                    // prendia o foco na mesma linha. ←/→ continua trocando entre os
                    // dois sliders (clickToAdjust); ↓ mantém as sub-linhas (D-14r11).
                    if (focusedRow == 3 && dir == -1) {
                        val upTarget = if (schedSub == 1) salvarAnchor else anchors[4]
                        try {
                            upTarget.requestFocus()
                        } catch (_: Throwable) {
                            // âncora não anexada/não focável: foco permanece
                        }
                        return@onPreviewKeyEvent true
                    }
                    // D-20 (decisão do usuário): ↓ a partir da linha de
                    // agendamento (linha 2) desce de forma POSICIONAL — cada
                    // controle cai no slider logo abaixo: Ativar/Início/Término
                    // (esquerda) -> Intensidade noturna; Salvar (direita) ->
                    // Brilho na janela. Espelha o ↑ simétrico do D-19.
                    if (focusedRow == 2 && dir == 1) {
                        val downTarget = if (topRightFocused) anchors[6] else anchors[5]
                        try {
                            downTarget.requestFocus()
                        } catch (_: Throwable) {
                            // âncora não anexada/não focável: foco permanece
                        }
                        return@onPreviewKeyEvent true
                    }
                    // D-14r11: linha 3 tem dois sliders lado a lado — o grafo os
                    // trata como sub-linhas virtuais (3 e 4): ↓ sai de
                    // "Intensidade noturna" para "Brilho na janela" sem o ritual
                    // de levar o valor a 100% (←/→ segue ajustando o slider).
                    val vRow = if (focusedRow == 3) 3 + schedSub else focusedRow
                    val target = vRow + dir
                    val handled = when {
                        target < -2 || target > 4 -> false
                        // banner oculto (permissão concedida): a busca geométrica
                        // alcança a topbar a partir da linha 0.
                        target == -1 && state.overlayGranted -> false
                        else -> {
                            try {
                                anchors[target + 2].requestFocus()
                            } catch (_: Throwable) {
                                // âncora não anexada/não focável: foco permanece
                            }
                            true
                        }
                    }
                    if (handled) return@onPreviewKeyEvent true
                }
                false
            },
    ) {
        /* Rolagem vertical como rede de segurança: em 960×540dp com o banner
           de permissão o conteúdo excede a altura; o foco rola até o item. */
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(Tv.pad))
            /* Topbar */
            Row(Modifier.then(rowFocusModifier(-2)), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.app_name),
                    color = Tv.textPrimary, fontSize = Tv.titleSp, fontWeight = FontWeight.Bold,
                    fontFamily = Tv.titleFont,
                )
                Spacer(Modifier.weight(1f))
                /* D-14r14 (decisão do usuário): o chip Ativo/Inativo reflete
                   EFEITO APLICADO, não só o toggle do agendamento — Ativo quando:
                   brilho >= 5%, OU modo noturno ligado com intensidade >= 5%,
                   OU agendamento ligado com algum slider da janela >= 5%. O
                   limiar de 5% evita marcar efeitos residuais/zero. */
                val s = state.settings
                val chipActive = s.brightness >= 5 ||
                    (s.nightEnabled && s.nightIntensity >= 5) ||
                    (s.scheduleEnabled &&
                        (s.windowNightIntensity >= 5 || s.windowBrightness >= 5))
                StatusChip(
                    text = stringResource(if (chipActive) R.string.chip_active else R.string.chip_inactive),
                    active = chipActive,
                )
                Spacer(Modifier.width(16.dp))
                LangSegment(
                    selected = if (state.settings.locale.startsWith("en")) "en" else "pt",
                    onSelect = { feedback(); vm.setLocale(if (it == "en") "en" else "pt-BR") },
                    firstOptionModifier = anchorModifier(-2),
                )
                // D-27: o caixa do IconButton é Tv.stepSize (32dp) e o glifo do
                // ícone tem 14dp — a margem interna (9dp de cada lado) somava ao
                // spacer e o gap visual do ícone saía maior que o dos demais
                // elementos da topbar (16dp). O spacer compensa a margem para o
                // ritmo visual ficar uniforme.
                Spacer(Modifier.width(16.dp - (Tv.stepSize - 14.dp) / 2))
                IconButton(
                    contentDescription = stringResource(R.string.about),
                    onClick = { feedback(); showAboutDialog = true },
                    modifier = Modifier.testTag("btn-sobre"),
                    showFocusCue = !showAboutDialog,
                ) { InfoIcon() }
            }

            /* Banner condicional de permissão */
            if (!state.overlayGranted) {
                Spacer(Modifier.height(Tv.gapZone))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(rowFocusModifier(-1))
                        .clip(RoundedCornerShape(Tv.radiusCard))
                        .background(Tv.raised)
                        .border(2.dp, Tv.danger, RoundedCornerShape(Tv.radiusCard))
                        .padding(Tv.pad),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SunPlaceholder()
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.banner_title),
                            color = Tv.textPrimary, fontSize = Tv.headingSp, fontWeight = FontWeight.Bold,
                        )
                        Text(
                            stringResource(R.string.banner_body),
                            color = Tv.textPrimary, fontSize = Tv.smallSp,
                        )
                    }
                    SecondaryButton(
                        text = stringResource(R.string.open_settings),
                        modifier = Modifier.width(160.dp).testTag("btn-abrir-config").then(anchorModifier(-1)),
                    ) { feedback(); showPermDialog = true }
                    Spacer(Modifier.width(12.dp))
                    SecondaryButton(
                        text = stringResource(R.string.recheck),
                        modifier = Modifier.width(160.dp),
                    ) { feedback(); vm.recheck() }
                }
            }

            Spacer(Modifier.height(Tv.gapZone))

            /* Três faixas horizontais — D-pad: ↑/↓ entre faixas e linhas (âncoras
               determinísticas, D-14), ←/→ dentro da linha. Sliders ajustam com
               ←/→; saem com ↑/↓. A faixa do Agendamento usa 2 linhas: em 960dp de
               largura os 6 controles não cabem em uma linha só (D-14).
               Ritmo vertical compacto (16dp entre faixas) para o conteúdo + rodapé
               caber na viewport de 540dp das TVs de referência. */
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Strip(stringResource(R.string.zone_screen), "faixa-tela", { SunIcon() }) {
                    Row(
                        Modifier.fillMaxWidth().then(rowFocusModifier(0)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TvSlider(
                            label = stringResource(R.string.bright_label),
                            value = state.settings.brightness,
                            hint = stringResource(R.string.bright_hint),
                            onChange = vm::setBrightness,
                            modifier = Modifier.weight(1f).then(anchorModifier(0)).testTag("slider-brilho"),
                        )
                    }
                }
                Strip(
                    stringResource(R.string.zone_night), "faixa-noite", { MoonIcon() },
                    warning = if (state.settings.nightEnabled) null
                    else stringResource(R.string.warn_slider_night),
                ) {
                    Row(
                        Modifier.fillMaxWidth().then(rowFocusModifier(1)),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TVToggle(
                            label = stringResource(R.string.night_label),
                            stateText = stringResource(if (state.settings.nightEnabled) R.string.on else R.string.off),
                            on = state.settings.nightEnabled,
                            onToggle = { feedback(); vm.toggleNight() },
                            modifier = anchorModifier(1).testTag("toggle-noturno"),
                        )
                        TvSlider(
                            label = stringResource(R.string.filter_label),
                            value = state.settings.nightIntensity,
                            enabled = state.settings.nightEnabled,
                            // D-14r15 (decisão do usuário): mesmo gate por click
                            // (OK) dos sliders da janela de agendamento.
                            clickToAdjust = true,
                            onChange = vm::setNightIntensity,
                            modifier = Modifier.weight(1f).testTag("filter-slider"),
                        )
                    }
                }
                Strip(
                    stringResource(R.string.zone_sched), "faixa-agendamento", { ClockIcon() },
                    // D-23 (ADR-002): modo degradado visível — sem permissão de
                    // alarme exato o agendamento pode atrasar (inexacto).
                    warning = when {
                        state.settings.scheduleEnabled && !state.exactAlarmsGranted ->
                            stringResource(R.string.warn_degraded_sched)
                        !state.settings.scheduleEnabled -> stringResource(R.string.warn_slider_sched)
                        else -> null
                    },
                ) {
                    Row(
                        Modifier.fillMaxWidth().then(rowFocusModifier(2)),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TVToggle(
                            label = stringResource(R.string.sched_on),
                            stateText = stringResource(if (state.settings.scheduleEnabled) R.string.on else R.string.off),
                            on = state.settings.scheduleEnabled,
                            onToggle = { feedback(); vm.toggleSchedule() },
                            modifier = anchorModifier(2).testTag("toggle-agendamento"),
                        )
                        StepRow(stringResource(R.string.start), state.settings.startMinutes) { d -> feedback(); vm.stepStart(d) }
                        // D-13r7: espaço extra entre os grupos Início / Término —
                        // muito próximos geravam confusão (feedback do usuário).
                        Spacer(Modifier.width(10.dp))
                        StepRow(stringResource(R.string.end), state.settings.endMinutes) { d -> feedback(); vm.stepEnd(d) }
                        Spacer(Modifier.weight(1f))
                        // D-20: wrapper com onFocusChanged (nó próprio — o
                        // PrimaryButton já tem observador interno no MESMO nó e
                        // duas chamadas no mesmo nó fazem só a primeira disparar,
                        // D-13r9) marca o controle direito da linha de
                        // agendamento para o ↓ posicional (D-20).
                        Box(Modifier.onFocusChanged { topRightFocused = it.hasFocus }) {
                            PrimaryButton(
                                text = stringResource(R.string.save),
                                // D-19: anchor para ↑ simétrico a partir de
                                // "Brilho na janela"; testTag para verificação.
                                modifier = Modifier.width(150.dp).focusRequester(salvarAnchor).testTag("btn-salvar"),
                            ) { feedback(); vm.save() }
                        }
                    }
                    Spacer(Modifier.height(Tv.gapInner))
                    Row(
                        Modifier.fillMaxWidth().then(rowFocusModifier(3)),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // D-14r11: Box com onFocusChanged (nó próprio, um único
                        // observador por nó) marca qual sub-linha virtual está
                        // focada; o slider mantém seu onFocusChanged interno.
                        Box(Modifier.weight(1f).onFocusChanged { if (it.hasFocus) schedSub = 0 }) {
                            TvSlider(
                                label = stringResource(R.string.win_night),
                                value = state.settings.windowNightIntensity,
                                enabled = state.settings.scheduleEnabled,
                                clickToAdjust = true,
                                onChange = vm::setWindowNight,
                                modifier = Modifier.fillMaxWidth().then(anchorModifier(3)).testTag("slider-intensidade-janela"),
                            )
                        }
                        Box(Modifier.weight(1f).onFocusChanged { if (it.hasFocus) schedSub = 1 }) {
                            TvSlider(
                                label = stringResource(R.string.win_bright),
                                value = state.settings.windowBrightness,
                                enabled = state.settings.scheduleEnabled,
                                clickToAdjust = true,
                                onChange = vm::setWindowBrightness,
                                modifier = Modifier.fillMaxWidth().then(anchorModifier(4)).testTag("slider-brilho-janela"),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.footer), color = Tv.textDisabled, fontSize = Tv.smallSp)
            }
            // Auditoria F1: padding inferior dentro do conteúdo rolável.
            Spacer(Modifier.height(Tv.pad))
        }
    }

    /* Dialog de permissão (design da Etapa 2) */
    if (showPermDialog) {
        PermissionDialog(
            onGrant = {
                showPermDialog = false
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + context.packageName),
                    ),
                )
            },
            onCancel = { showPermDialog = false },
        )
    }

    /* Dialog Sobre (créditos + versão do APK) */
    if (showAboutDialog) {
        AboutDialog(onClose = { showAboutDialog = false })
    }
}

@Composable
private fun SunPlaceholder() {
    // ícone de alerta no banner
    dev.tvsc.ui.components.AlertIcon()
}

/**
 * Faixa horizontal de um menu (D-14): título acima, controles em linhas
 * fornecidas pelo chamador (ColumnScope). Navegação: ↑/↓ entre faixas/linhas,
 * ←/→ dentro da linha; sliders ajustam com ←/→ e saem com ↑/↓.
 * [warning] (D-14r11): aviso opcional no cabeçalho — usado quando os sliders
 * da faixa dependem de um toggle desligado, para explicar o bloqueio de ajuste
 * sem custo de altura vertical (a linha 3 fica no limite de 540dp).
 */
@Composable
private fun Strip(
    title: String,
    tag: String,
    icon: @Composable () -> Unit,
    warning: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clip(RoundedCornerShape(Tv.radiusCard))
            .background(Tv.raised)
            .border(2.dp, Tv.border, RoundedCornerShape(Tv.radiusCard))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(8.dp))
            Text(
                title, color = Tv.textPrimary, fontSize = Tv.headingSp, fontWeight = FontWeight.Bold,
                fontFamily = Tv.titleFont,
            )
            if (warning != null) {
                Spacer(Modifier.width(12.dp))
                Text(
                    warning, color = Tv.textSecondary, fontSize = Tv.smallSp,
                    maxLines = 1, softWrap = false,
                )
            }
        }
        Spacer(Modifier.height(Tv.gapInner / 2))
        content()
    }
}

@Composable
private fun StepRow(label: String, minutes: Int, controlModifier: Modifier = Modifier, onStep: (Int) -> Unit) {
    /* Sem weight interno: a linha envolve o conteúdo (label + botões + tempo)
       para caber na linha da faixa sem empurrar os vizinhos (D-14).
       D-13r7: espaçamentos internos 12dp — o anel de foco não colapsa nos
       vizinhos (label/tempo/botões). */
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Tv.textPrimary, fontSize = Tv.bodySp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(4.dp))
        StepButton(StepKind.MINUS, onStep = { onStep(-STEP_MINUTES) }, modifier = controlModifier)
        Spacer(Modifier.width(4.dp))
        // D-13r8: caixa do tempo envolve o conteúdo (antes 80dp fixos deixavam
        // um vazio visível entre os botões +/− da hora — feedback do usuário).
        Box(Modifier.wrapContentWidth(), contentAlignment = Alignment.Center) {
            Text(
                fmtTime(minutes),
                color = Tv.textPrimary, fontSize = Tv.timeSp, fontWeight = FontWeight.Bold,
                fontFamily = Tv.titleFont,
                maxLines = 1, softWrap = false,
            )
        }
        Spacer(Modifier.width(4.dp))
        StepButton(StepKind.PLUS, onStep = { onStep(STEP_MINUTES) }, modifier = controlModifier)
    }
}

@Composable
private fun PermissionDialog(onGrant: () -> Unit, onCancel: () -> Unit) {
    Dialog(
        // Auditoria F2: janela de Dialog não-tela-cheia fazia o scrim cobrir
        // só a faixa central; usePlatformDefaultWidth = false expande o window
        // para a tela cheia (figura-fundo do modal).
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onCancel,
    ) {
        Box(Modifier.fillMaxSize().background(Tv.surface.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            PermissionDialogCard(onGrant, onCancel)
        }
    }
}

/** Cartão do dialog de permissão (renderizável isoladamente para screenshots de verificação). */
@Composable
internal fun PermissionDialogCard(onGrant: () -> Unit, onCancel: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(Tv.radiusCard))
            .background(Tv.raised)
            .border(2.dp, Tv.border, RoundedCornerShape(Tv.radiusCard))
            .padding(Tv.pad)
            .width(450.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LockIcon()
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.dialog_title),
                color = Tv.textPrimary, fontSize = Tv.headingSp, fontWeight = FontWeight.Bold,
                fontFamily = Tv.titleFont,
            )
        }
        Spacer(Modifier.height(Tv.gapInner))
        Text(stringResource(R.string.dialog_body), color = Tv.textSecondary, fontSize = Tv.smallSp)
        Spacer(Modifier.height(Tv.gapInner))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(text = stringResource(R.string.grant), onClick = onGrant, modifier = Modifier.weight(1f))
            SecondaryButton(text = stringResource(R.string.cancel), onClick = onCancel, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AboutDialog(onClose: () -> Unit) {
    Dialog(
        // Mesmo padrão do PermissionDialog (Auditoria F2): janela de tela
        // cheia para o scrim cobrir a tela inteira.
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onClose,
    ) {
        Box(Modifier.fillMaxSize().background(Tv.surface.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
            AboutDialogCard(onClose)
        }
    }
}

/** Cartão do dialog Sobre (créditos + versão; renderizável isoladamente para testes). */
@Composable
internal fun AboutDialogCard(onClose: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(Tv.radiusCard))
            .background(Tv.raised)
            .border(2.dp, Tv.border, RoundedCornerShape(Tv.radiusCard))
            .padding(Tv.pad)
            .width(450.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InfoIcon()
            Spacer(Modifier.width(12.dp))
            Text(
                stringResource(R.string.about_title),
                color = Tv.textPrimary, fontSize = Tv.headingSp, fontWeight = FontWeight.Bold,
                fontFamily = Tv.titleFont,
            )
        }
        Spacer(Modifier.height(Tv.gapInner))
        Text(stringResource(R.string.about_credits), color = Tv.textSecondary, fontSize = Tv.smallSp)
        Spacer(Modifier.height(Tv.gapInner))
        Text(
            stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
            color = Tv.textSecondary, fontSize = Tv.smallSp,
        )
        Spacer(Modifier.height(Tv.gapInner))
        // D-29: ação única do dialog — o weight(1f) da linha do
        // PermissionDialog estica o botão até as bordas do padding interno do
        // cartão e o anel de foco (D-13) colapsa nas laterais (feedback do
        // usuário). Aplica o padrão do projeto para botão de ação explícito:
        // largura fixa (160dp, como os botões do banner) centralizada no cartão.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            // D-31: o botão de ação do dialog usa a classe primary (mesmo
            // efeito do Salvar) — decisão do usuário (2026-12-28).
            PrimaryButton(
                text = stringResource(R.string.about_close),
                onClick = onClose,
                modifier = Modifier.width(160.dp),
            )
        }
    }
}