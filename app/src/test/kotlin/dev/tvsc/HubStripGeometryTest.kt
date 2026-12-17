package dev.tvsc

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.ui.hub.HubScreen
import dev.tvsc.ui.hub.HubViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.test.assertTrue

/**
 * Geometria das faixas horizontais (D-14).
 *
 * Viewport de 1080dp de altura: caso de TV 4K real (densidade 320 → 1920×1080dp)
 * e equivalente sem overflow — o conteúdo (com banner) cabe inteiro, então os
 * limites de layout são confiáveis. Em 540dp com banner o conteúdo excede a
 * viewport e o Robolectric colapsa os nós fora da janela (artefato do sandbox,
 * não do layout real); a navegação/scroll é verificada no emulador.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rBR-w960dp-h1080dp-xhdpi")
class HubStripGeometryTest {

    @org.junit.Before
    fun disableBreath() {
        dev.tvsc.ui.components.FocusFx.breathEnabled = false
    }

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun await(timeoutMs: Long = 5000, predicate: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return true
            Thread.sleep(25)
        }
        return predicate()
    }

    @Test
    fun `tres faixas empilhadas em largura total (geometria D-14)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent { HubScreen(vm) }
        assertTrue(await { !vm.state.value.loading })
        val bounds = listOf("Tela", "Conforto noturno", "Agendamento").map {
            compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot
        }
        // empilhadas verticalmente: topo crescente (antes: colunas com topo igual)
        assertTrue(
            bounds[0].top < bounds[1].top && bounds[1].top < bounds[2].top,
            "faixas nao empilhadas: ${bounds.map { it.top }}",
        )
        // largura total: cartões das faixas com esquerda/direita alinhados
        val cards = listOf("faixa-tela", "faixa-noite", "faixa-agendamento").map {
            compose.onNodeWithTag(it).fetchSemanticsNode().boundsInRoot
        }
        assertTrue(
            abs(cards[0].left - cards[1].left) < 2f && abs(cards[1].left - cards[2].left) < 2f &&
                abs(cards[0].right - cards[1].right) < 2f && abs(cards[1].right - cards[2].right) < 2f,
            "faixas fora da largura total: $cards",
        )
        // linha 2 do Agendamento: sliders abaixo dos steppers (2 linhas em 960dp)
        val startTop = compose.onNodeWithText("Início").fetchSemanticsNode().boundsInRoot.top
        val nightSliderTop = compose.onNodeWithText("Intensidade noturna").fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            nightSliderTop > startTop,
            "sliders do agendamento deveriam ficar na linha 2 (abaixo de Início): $startTop -> $nightSliderTop",
        )
    }
}