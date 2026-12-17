package dev.tvsc.core

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsTest {

    @Test
    fun `clampPercent limita 0-100 (RN-03)`() {
        assertEquals(0, clampPercent(-50))
        assertEquals(100, clampPercent(250))
        assertEquals(42, clampPercent(42))
    }

    @Test
    fun `settings clamped normaliza todos os percentuais`() {
        val s = Settings(brightness = 150, nightIntensity = -5, windowNightIntensity = 999, windowBrightness = -1)
        val c = s.clamped()
        assertEquals(100, c.brightness)
        assertEquals(0, c.nightIntensity)
        assertEquals(100, c.windowNightIntensity)
        assertEquals(0, c.windowBrightness)
    }

    @Test
    fun `locale normalizado para pt-BR ou en`() {
        assertEquals("en", Settings(locale = "en-US").clamped().locale)
        assertEquals("pt-BR", Settings(locale = "fr").clamped().locale)
    }

    @Test
    fun `stepTime avanca 30 minutos (RF-03)`() {
        assertEquals(22 * 60 + 30, stepTime(22 * 60, 30))
        assertEquals(22 * 60 - 30, stepTime(22 * 60, -30))
    }

    @Test
    fun `stepTime nunca ultrapassa 0h nem 24h (RF-03)`() {
        assertEquals(0, stepTime(0, -30))       // − em 00:00 permanece
        assertEquals(0, stepTime(23 * 60 + 30, 30)) // + em 23:30 limita a 24h (≡ 0:00)
        assertEquals(1439, clampMinutes(2000))
    }
}