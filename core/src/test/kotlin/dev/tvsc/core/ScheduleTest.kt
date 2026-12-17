package dev.tvsc.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScheduleTest {

    @Test
    fun `janela no mesmo dia (22h-23h)`() {
        assertTrue(Schedule.isInWindow(22 * 60, 23 * 60, 22 * 60 + 30))
        assertFalse(Schedule.isInWindow(22 * 60, 23 * 60, 23 * 60 + 30))
        assertFalse(Schedule.isInWindow(22 * 60, 23 * 60, 21 * 60 + 30))
    }

    @Test
    fun `janela cruza meia-noite (RN-01)`() {
        // 22:00 -> 07:00
        assertTrue(Schedule.isInWindow(22 * 60, 7 * 60, 23 * 60))
        assertTrue(Schedule.isInWindow(22 * 60, 7 * 60, 3 * 60))
        assertTrue(Schedule.isInWindow(22 * 60, 7 * 60, 6 * 60 + 30))
        assertFalse(Schedule.isInWindow(22 * 60, 7 * 60, 12 * 60))
    }

    @Test
    fun `janela degenerada (start == end) e inativa`() {
        assertFalse(Schedule.isInWindow(22 * 60, 22 * 60, 22 * 60))
    }

    @Test
    fun `transicao futura quando fora da janela`() {
        // fora (12:00), start 22:00 -> faltam 10h
        assertEquals(10 * 60, Schedule.minutesUntilNextTransition(22 * 60, 7 * 60, 12 * 60))
    }

    @Test
    fun `transicao futura quando dentro da janela (fim)`() {
        // dentro (23:00) de 22:00-07:00 -> faltam 8h até 07:00
        assertEquals(8 * 60, Schedule.minutesUntilNextTransition(22 * 60, 7 * 60, 23 * 60))
    }

    @Test
    fun `transicao atravessa meia-noite corretamente`() {
        // dentro (23:30) -> até 07:00 = 7h30
        assertEquals(7 * 60 + 30, Schedule.minutesUntilNextTransition(22 * 60, 7 * 60, 23 * 60 + 30))
        // fora (06:30) dentro? 06:30 < 07:00 e start 22:00 -> dentro -> até 07:00 = 30
        assertEquals(30, Schedule.minutesUntilNextTransition(22 * 60, 7 * 60, 6 * 60 + 30))
    }
}