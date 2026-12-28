package dev.tvsc

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.ui.hub.AboutDialogCard
import dev.tvsc.ui.hub.HubScreen
import dev.tvsc.ui.hub.HubViewModel
import dev.tvsc.ui.hub.PermissionDialogCard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager
import java.io.File
import kotlin.test.assertTrue

/**
 * Screenshots de verificação do hub (GraphicsMode NATIVE rasteriza pixels reais).
 * Saída: app/build/reports/screenshots/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h540dp-xhdpi")
class HubScreenTest {

    @org.junit.Before
    fun disableBreath() {
        // D-13r7: o breath in/out é loop contínuo e trava o idle do Espresso;
        // o efeito fica ligado só no dispositivo (FocusFx padrão = true).
        dev.tvsc.ui.components.FocusFx.breathEnabled = false
    }

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(view: android.view.View, name: String) {
        val dir = File("build/reports/screenshots")
        dir.mkdirs()
        val w = view.width
        val h = view.height
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        File(dir, name).outputStream().use { os ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os)
        }
    }

    private fun await(timeoutMs: Long = 5000, predicate: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return true
            Thread.sleep(25)
        }
        return predicate()
    }

    /** Roda frames pendentes no looper principal até a condição ser verdadeira. */
    private fun pumpUntil(timeoutMs: Long = 3000, check: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(25)
            val ok = try { check(); true } catch (e: Throwable) { false }
            if (ok) return
        }
    }

    private fun nodeExists(text: String): Boolean =
        try { compose.onNodeWithText(text).fetchSemanticsNode(); true } catch (e: Throwable) { false }

    @Test
    fun `hub em pt com banner de permissao`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        lateinit var view: android.view.View
        compose.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            HubScreen(vm)
        }
        compose.onNodeWithText("Tela").assertIsDisplayed()
        compose.onNodeWithText("Conforto noturno").assertIsDisplayed()
        compose.onNodeWithText("Agendamento").assertIsDisplayed()
        compose.onNodeWithText("Permissão de sobreposição necessária").assertIsDisplayed()
        compose.onNodeWithText("PT").assertIsDisplayed()
        compose.onNodeWithText("EN").assertIsDisplayed()
        assertTrue(await { !vm.state.value.loading })
        // normaliza o estado (DataStore persiste entre métodos do mesmo sandbox)
        if (vm.state.value.settings.scheduleEnabled) {
            vm.toggleSchedule()
            assertTrue(await { !vm.state.value.settings.scheduleEnabled })
        }
        pumpUntil { nodeExists("Inativo") }
        capture(view, "hub-pt.png")
    }

    @Test
    fun `agendamento ativo habilita steppers e salvar`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        lateinit var view: android.view.View
        compose.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            HubScreen(vm)
        }
        assertTrue(await { !vm.state.value.loading })
        compose.onNodeWithText("Início").assertIsDisplayed()
        compose.onNodeWithText("Término").assertIsDisplayed()
        compose.onNodeWithText("Salvar").assertIsDisplayed()
        vm.toggleSchedule()
        assertTrue(await { vm.state.value.settings.scheduleEnabled })
        pumpUntil { nodeExists("Ativo") }
        capture(view, "hub-agendamento-ativo.png")
    }

    @Test
    fun `dialog de permissao renderizado`() {
        lateinit var view: android.view.View
        compose.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            PermissionDialogCard(onGrant = {}, onCancel = {})
        }
        compose.onNodeWithText("Permissão de sobreposição").assertIsDisplayed()
        compose.onNodeWithText("Conceder permissão").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        capture(view, "dialog-permissao.png")
    }

    @Test
    fun `foco inicial e dpad ajustam o slider (RF-08, D-07)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        lateinit var view: android.view.View
        compose.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            HubScreen(vm)
        }
        assertTrue(await { !vm.state.value.loading })
        vm.setBrightness(40)
        assertTrue(await { vm.state.value.settings.brightness == 40 })
        // D-07: sem foco inicial as setas do D-pad não têm ponto de partida
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho").assertIsFocused()
        compose.onNodeWithTag("slider-brilho").performKeyPress(
            androidx.compose.ui.input.key.KeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT),
            ),
        )
        assertTrue(await { vm.state.value.settings.brightness == 45 })
        // D-13 regressão: anel accent do bbox de foco pintado após foco estabelecido
        // (bug: dois onFocusChanged no mesmo nó faziam apenas o primeiro disparar,
        //  matando o estado visual de foco do componente).
        compose.waitForIdle()
        val bounds = compose.onNodeWithTag("slider-brilho").fetchSemanticsNode().boundsInRoot
        val bmp = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        var ring = 0
        val top = bounds.top.toInt()
        val left = bounds.left.toInt()
        val right = bounds.right.toInt()
        for (y in (top - 4)..(top + 10)) {
            for (x in (left + 16)..(right - 16)) {
                val c = bmp.getPixel(x, y)
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                // D-13r7: anel a 60% alpha × breath (oscila 0.33↔0.6) — cor
                // composta variável; critério "amarelado" tolerante ao pulso.
                if (r > 100 && g > 80 && b < 120 && (r - b) > 40) ring++
            }
        }
        val width = right - left - 32
        assertTrue(ring > width * 6, "anel de foco ausente na borda superior do slider focado (ring=$ring de ~${width * 8}px esperados)")
    }

    @Test
    fun `up alcanca o banner e down volta para a tela, sem pular faixas (bug D-14 do usuario)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        // ponto de partida: foco inicial na faixa Tela (slider de brilho)
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho").assertIsFocused()
        // UP: o banner de permissão entra no grafo de linhas (row -1)
        compose.onNodeWithTag("slider-brilho").performKeyPress(
            androidx.compose.ui.input.key.KeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_UP),
            ),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("btn-abrir-config").assertIsFocused()
        // Regressão do bug reportado: DOWN a partir do banner pulava direto
        // para Conforto noturno (linha não rastreada -> focusedRow desincronizado).
        // Agora deve voltar para a faixa Tela (row 0).
        compose.onNodeWithTag("btn-abrir-config").performKeyPress(
            androidx.compose.ui.input.key.KeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_DOWN),
            ),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho").assertIsFocused()
    }

    @Test
    fun `down entre os sliders da janela sem levar valor a 100 (D-14r11)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        if (!vm.state.value.settings.scheduleEnabled) {
            vm.toggleSchedule()
            assertTrue(await { vm.state.value.settings.scheduleEnabled })
        }
        compose.waitForIdle()
        val down = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_DOWN),
        )
        val up = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_UP),
        )
        // da linha 0 desce até a sub-linha 3 (Intensidade noturna)
        repeat(3) { compose.onNodeWithTag("slider-brilho").performKeyPress(down) }
        compose.waitForIdle()
        compose.onNodeWithTag("slider-intensidade-janela").assertIsFocused()
        // Regressão do ritual: ↓ move ao slider vizinho SEM ajustar valor e
        // sem exigir que a Intensidade noturna esteja em 100%.
        compose.onNodeWithTag("slider-intensidade-janela").performKeyPress(down)
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho-janela").assertIsFocused()
        // D-19: ↑ a partir de "Brilho na janela" sai da linha dos sliders de
        // forma simétrica -> Salvar (controle correspondente da linha de cima).
        compose.onNodeWithTag("slider-brilho-janela").performKeyPress(up)
        compose.waitForIdle()
        compose.onNodeWithTag("btn-salvar").assertIsFocused()
    }

    @Test
    fun `down da linha de agendamento cai no slider correspondente (D-20)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        if (!vm.state.value.settings.scheduleEnabled) {
            vm.toggleSchedule()
            assertTrue(await { vm.state.value.settings.scheduleEnabled })
        }
        compose.waitForIdle()
        val down = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_DOWN),
        )
        val up = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_UP),
        )
        val right = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT),
        )
        // linha 0 -> linha 1 (toggle noturno) -> linha 2 (Ativar)
        repeat(2) { compose.onNodeWithTag("slider-brilho").performKeyPress(down) }
        compose.waitForIdle()
        compose.onNodeWithTag("toggle-agendamento").assertIsFocused()
        // Regressão do bug do usuário: ↓ de Ativar (controle esquerdo) cai em
        // "Intensidade noturna" (slider esquerdo da linha 3) — antes de D-20 o
        // ↓ da linha inteira caía sempre no slider esquerdo.
        compose.onNodeWithTag("toggle-agendamento").performKeyPress(down)
        compose.waitForIdle()
        compose.onNodeWithTag("slider-intensidade-janela").assertIsFocused()
        // ↑ de volta ao Ativar (D-19 simétrico)
        compose.onNodeWithTag("slider-intensidade-janela").performKeyPress(up)
        compose.waitForIdle()
        compose.onNodeWithTag("toggle-agendamento").assertIsFocused()
        // navegação geométrica → até Salvar (controle direito da linha)
        var onSalvar = false
        repeat(12) {
            try {
                compose.onNodeWithTag("btn-salvar").assertIsFocused()
                onSalvar = true
            } catch (_: Throwable) {
            }
            if (onSalvar) return@repeat
            compose.onNodeWithTag("toggle-agendamento").performKeyPress(right)
            compose.waitForIdle()
        }
        assertTrue(onSalvar, "foco não alcançou Salvar via →")
        // Regressão do bug do usuário: ↓ de Salvar cai em "Brilho na janela"
        // (slider direito) — antes caía em "Intensidade noturna".
        compose.onNodeWithTag("btn-salvar").performKeyPress(down)
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho-janela").assertIsFocused()
    }

    @Test
    fun `ok no slider da janela alterna modo de ajuste e setas navegam sem click (D-14r12)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        if (!vm.state.value.settings.scheduleEnabled) {
            vm.toggleSchedule()
            assertTrue(await { vm.state.value.settings.scheduleEnabled }, "sched ligado")
        }
        compose.waitForIdle()
        fun key(code: Int) = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code),
        )
        val down = key(android.view.KeyEvent.KEYCODE_DPAD_DOWN)
        repeat(3) { compose.onNodeWithTag("slider-brilho").performKeyPress(down) }
        compose.waitForIdle()
        compose.onNodeWithTag("slider-intensidade-janela").assertIsFocused()
        // Modo navegação (sem click): → move ao slider vizinho SEM ajustar.
        compose.onNodeWithTag("slider-intensidade-janela").performKeyPress(
            key(android.view.KeyEvent.KEYCODE_DPAD_RIGHT),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho-janela").assertIsFocused()
        assertTrue(
            vm.state.value.settings.windowNightIntensity == 70,
            "night=${vm.state.value.settings.windowNightIntensity}",
        )
        // Click OK ativa o ajuste: ← diminui o valor.
        compose.onNodeWithTag("slider-brilho-janela").performKeyPress(
            key(android.view.KeyEvent.KEYCODE_DPAD_CENTER),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho-janela").performKeyPress(
            key(android.view.KeyEvent.KEYCODE_DPAD_LEFT),
        )
        assertTrue(
            await { vm.state.value.settings.windowBrightness == 25 },
            "bright=${vm.state.value.settings.windowBrightness}",
        )
        // Segundo OK desativa o ajuste: ← move o foco ao slider anterior.
        compose.onNodeWithTag("slider-brilho-janela").performKeyPress(
            key(android.view.KeyEvent.KEYCODE_DPAD_CENTER),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("slider-brilho-janela").performKeyPress(
            key(android.view.KeyEvent.KEYCODE_DPAD_LEFT),
        )
        compose.waitForIdle()
        compose.onNodeWithTag("slider-intensidade-janela").assertIsFocused()
    }

    @Test
    fun `chip reflete efeito aplicado com limiar de 5 (D-14r14)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        val s0 = vm.state.value.settings
        // normaliza: tudo desligado/0
        if (s0.nightEnabled) { vm.toggleNight(); assertTrue(await { !vm.state.value.settings.nightEnabled }) }
        if (s0.scheduleEnabled) { vm.toggleSchedule(); assertTrue(await { !vm.state.value.settings.scheduleEnabled }) }
        if (s0.brightness != 0) { vm.setBrightness(0); assertTrue(await { vm.state.value.settings.brightness == 0 }) }
        if (s0.windowNightIntensity != 0 || s0.windowBrightness != 0) {
            // sequencial com await entre mutações: duas chamadas paralelas de
            // mutate leem o mesmo snapshot e uma sobrescreve a outra.
            vm.setWindowNight(0)
            assertTrue(await { vm.state.value.settings.windowNightIntensity == 0 })
            vm.setWindowBrightness(0)
            assertTrue(await { vm.state.value.settings.windowBrightness == 0 })
        }
        pumpUntil { nodeExists("Inativo") }
        // brilho 4%: abaixo do limiar → continua Inativo
        vm.setBrightness(4); assertTrue(await { vm.state.value.settings.brightness == 4 })
        pumpUntil { nodeExists("Inativo") }
        // brilho 5%: no limiar → Ativo
        vm.setBrightness(5); assertTrue(await { vm.state.value.settings.brightness == 5 })
        pumpUntil { nodeExists("Ativo") }
        // noturno ligado com intensidade >= 5 (brilho 0) → Ativo
        vm.setBrightness(0); assertTrue(await { vm.state.value.settings.brightness == 0 })
        vm.toggleNight(); assertTrue(await { vm.state.value.settings.nightEnabled })
        vm.setNightIntensity(5); assertTrue(await { vm.state.value.settings.nightIntensity == 5 })
        pumpUntil { nodeExists("Ativo") }
        vm.toggleNight(); assertTrue(await { !vm.state.value.settings.nightEnabled })
        pumpUntil { nodeExists("Inativo") }
        // agendamento ligado com slider da janela >= 5 → Ativo; zerado → Inativo
        vm.toggleSchedule(); assertTrue(await { vm.state.value.settings.scheduleEnabled })
        vm.setWindowNight(5); assertTrue(await { vm.state.value.settings.windowNightIntensity == 5 })
        pumpUntil { nodeExists("Ativo") }
        vm.setWindowNight(0); assertTrue(await { vm.state.value.settings.windowNightIntensity == 0 })
        pumpUntil { nodeExists("Inativo") }
    }

    @Test
    fun `debug dump de posicoes`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        compose.waitForIdle()
        val sb = StringBuilder()
        fun dump(node: androidx.compose.ui.semantics.SemanticsNode, depth: Int) {
            if (node.config.contains(androidx.compose.ui.semantics.SemanticsProperties.Text)) {
                val text = node.config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("")
                sb.appendLine("DBG[$depth] '$text' -> ${node.boundsInRoot}")
            }
            node.children.forEach { dump(it, depth + 1) }
        }
        compose.onRoot().fetchSemanticsNode().let { dump(it, 0) }
        File("build/reports/screen-dump.txt").writeText(sb.toString())
    }

    /**
     * D-23 (ADR-002 — "communicated in the UI"): com o agendamento ligado e sem a
     * permissão de alarme exato, a faixa de agendamento avisa que o modo degradado
     * pode atrasar. Normaliza o estado no fim (DataStore/shadow são compartilhados
     * entre os testes da classe).
     */
    @Test
    fun `aviso de alarme inexato aparece com agendamento ligado sem permissao exata (D-23)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        if (!vm.state.value.settings.scheduleEnabled) {
            vm.toggleSchedule()
            assertTrue(await { vm.state.value.settings.scheduleEnabled })
        }
        val degraded = "Sem permissão de alarme exato: o agendamento pode atrasar"
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        vm.recheck()
        assertTrue(await { !vm.state.value.exactAlarmsGranted })
        compose.setContent { HubScreen(vm) }
        compose.waitForIdle()
        assertTrue(nodeExists(degraded), "aviso do modo degradado deveria aparecer (D-23)")

        // Restaura para não vazar para os outros testes da classe.
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        vm.recheck()
        assertTrue(await { vm.state.value.exactAlarmsGranted })
        assertTrue(await { !nodeExists(degraded) }, "aviso deve sumir com a permissão concedida")
        if (vm.state.value.settings.scheduleEnabled) {
            vm.toggleSchedule()
            assertTrue(await { !vm.state.value.settings.scheduleEnabled })
        }
    }

    @Test
    fun `sobre dialog mostra creditos de desenvolvimento e versao do apk`() {
        lateinit var view: android.view.View
        compose.setContent {
            view = LocalView.current
            AboutDialogCard(onClose = {})
        }
        compose.onNodeWithText("Sobre o TV Screen Control").assertIsDisplayed()
        compose.onNodeWithText("Desenvolvido por @brutal-dev.").assertIsDisplayed()
        compose.onNodeWithText("Versão ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        compose.onNodeWithText("Fechar").assertIsDisplayed()
        capture(view, "dialog-sobre.png")
    }

    @Test
    fun `icone sobre na topbar abre o dialog de creditos`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        // Foco determinístico até o ícone (a tecla só alcança onPreviewKeyEvent
        // na cadeia de foco): row 0 → UP (banner, row -1) → UP (topbar, âncora
        // PT) → RIGHT (EN) → RIGHT (btn-sobre).
        fun keyDown(code: Int) = androidx.compose.ui.input.key.KeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code),
        )
        compose.onNodeWithTag("slider-brilho").performKeyPress(keyDown(android.view.KeyEvent.KEYCODE_DPAD_UP))
        compose.waitForIdle()
        compose.onNodeWithTag("btn-abrir-config").assertIsFocused()
        compose.onNodeWithTag("btn-abrir-config").performKeyPress(keyDown(android.view.KeyEvent.KEYCODE_DPAD_UP))
        compose.waitForIdle()
        // D-26: o nó focado da topbar é o Box da opção (lang-pt/lang-en), não o
        // Text interno — onNodeWithText("PT") pegava o filho e falhava no foco.
        compose.onNodeWithTag("lang-pt").assertIsFocused()
        compose.onNodeWithTag("lang-pt").performKeyPress(keyDown(android.view.KeyEvent.KEYCODE_DPAD_RIGHT))
        compose.waitForIdle()
        compose.onNodeWithTag("lang-en").assertIsFocused()
        compose.onNodeWithTag("lang-en").performKeyPress(keyDown(android.view.KeyEvent.KEYCODE_DPAD_RIGHT))
        compose.waitForIdle()
        compose.onNodeWithTag("btn-sobre").assertIsFocused()
        // Convenção de botão da casa: ação em KeyUp (Down marca o pressed).
        compose.onNodeWithTag("btn-sobre").performKeyPress(keyDown(android.view.KeyEvent.KEYCODE_DPAD_CENTER))
        compose.onNodeWithTag("btn-sobre").performKeyPress(
            androidx.compose.ui.input.key.KeyEvent(
                android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_CENTER),
            ),
        )
        compose.waitForIdle()
        compose.onNodeWithText("Desenvolvido por @brutal-dev.").assertIsDisplayed()
        compose.onNodeWithText("Versão ${BuildConfig.VERSION_NAME}").assertIsDisplayed()
    }
}
