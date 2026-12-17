package dev.tvsc.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PolicyTest {

    private val settings = Settings(
        brightness = 40,
        nightEnabled = true,
        nightIntensity = 60,
        scheduleEnabled = true,
        windowNightIntensity = 70,
        windowBrightness = 30,
    )

    @Test
    fun `ajuste manual fora da janela aplica imediato (RN-02)`() {
        val s = AppState(manual = Effects(0, false, 0), applied = Effects(0, false, 0))
        val r = Policy.onManualSet(s, Effects(50, true, 20))
        assertEquals(Effects(50, true, 20), r.applied)
        assertEquals(Effects(50, true, 20), r.manual)
        assertFalse(r.windowActive)
    }

    @Test
    fun `janela ativa aplica valores agendados (RF-04)`() {
        val s = AppState(manual = Effects(40, true, 60), applied = Effects(40, true, 60))
        val r = Policy.onWindowActivate(s, settings)
        assertTrue(r.windowActive)
        assertEquals(Effects(30, true, 70), r.applied)
        assertEquals(Effects(40, true, 60), r.manual)
    }

    @Test
    fun `ajuste manual durante janela prevalece ate proxima ativacao (RN-04)`() {
        var s = AppState(manual = Effects(40, true, 60), applied = Effects(30, true, 70), windowActive = true)
        s = Policy.onManualSet(s, Effects(80, true, 90))
        // durante a janela: aplicado permanece agendado
        assertEquals(Effects(30, true, 70), s.applied)
        assertEquals(Effects(80, true, 90), s.manual)
        // na próxima ativação, os valores manuais não substituem os agendados;
        // ao desativar, reverte ao manual (RN-04/RF-05)
        s = Policy.onWindowDeactivate(s)
        assertFalse(s.windowActive)
        assertEquals(Effects(80, true, 90), s.applied)
    }

    @Test
    fun `desativar janela reverte ao estado manual (RF-05)`() {
        val s = AppState(manual = Effects(10, false, 0), applied = Effects(30, true, 70), windowActive = true)
        val r = Policy.onWindowDeactivate(s)
        assertEquals(Effects(10, false, 0), r.applied)
    }
}