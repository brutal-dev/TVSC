package dev.tvsc.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class EffectsAlphaTest {

    @Test
    fun `dimAlpha proporcional a 0-100 (RF-01)`() {
        assertEquals(0.4f, Effects(50, false, 0).dimAlpha, 1e-4f)
        assertEquals(0.8f, Effects(100, false, 0).dimAlpha, 1e-4f)
        assertEquals(0.0f, Effects(0, false, 0).dimAlpha, 1e-4f)
    }

    @Test
    fun `dimAlpha clampa fora de 0-100 (RN-03)`() {
        assertEquals(0.0f, Effects(-50, false, 0).dimAlpha, 1e-4f)
        assertEquals(0.8f, Effects(250, false, 0).dimAlpha, 1e-4f)
    }

    @Test
    fun `nightAlpha so com modo ligado e proporcional (RF-02)`() {
        assertEquals(0.0f, Effects(0, false, 70).nightAlpha, 1e-4f)
        assertEquals(0.27f, Effects(0, true, 60).nightAlpha, 1e-4f)
        assertEquals(0.45f, Effects(0, true, 100).nightAlpha, 1e-4f)
        assertEquals(0.0f, Effects(0, true, 0).nightAlpha, 1e-4f)
    }
}