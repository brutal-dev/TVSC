package dev.tvsc

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.core.Effects
import dev.tvsc.effects.EffectsController
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EffectsControllerTest {

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `sem permissao de overlay nada e aplicado (RF-01 fluxo de permissao)`() {
        val c = EffectsController(app(), canDraw = { false })
        c.apply(Effects(50, true, 60))
        assertFalse(c.isActive(), "overlay não deve existir sem permissão")
        assertFalse(c.canDrawOverlays())
    }

    @Test
    fun `com permissao a janela entra no WM e clear remove (RNF-07)`() {
        val c = EffectsController(app(), canDraw = { true })
        c.apply(Effects(50, true, 60))
        assertTrue(c.isActive(), "overlay deve estar no WindowManager")
        c.clear()
        assertFalse(c.isActive(), "overlay removido quando inativo (RNF-07)")
    }

    @Test
    fun `efeitos zerados removem a janela do WM (D-12, RNF-07)`() {
        val c = EffectsController(app(), canDraw = { true })
        c.apply(Effects(50, true, 60))
        assertTrue(c.isActive())
        c.apply(Effects(0, false, 0))
        assertFalse(c.isActive(), "tudo 0/desligado não deve manter janela de overlay")
        c.apply(Effects(0, false, 0))
        assertFalse(c.isActive())
    }

    @Test
    fun `controller de overlay e singleton por contexto (D-14r13)`() {
        val ctx = app()
        assertSame(
            EffectsController.instance(ctx),
            EffectsController.instance(ctx),
            "a janela de overlay pertence ao processo: uma única instância por contexto",
        )
    }

    @Test
    fun `apply responde em menos de 200 ms (RNF-02 proxy)`() {
        val c = EffectsController(app(), canDraw = { true })
        repeat(5) { c.apply(Effects(it * 20, true, 50)) }
        val t0 = System.nanoTime()
        c.apply(Effects(50, true, 60))
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertTrue(ms < 200, "apply levou $ms ms (limite RNF-02 ≤1000 ms, meta 200 ms)")
    }
}