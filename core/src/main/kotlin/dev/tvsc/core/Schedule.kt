package dev.tvsc.core

/**
 * Janela agendada (RN-01: pode cruzar a meia-noite).
 * `startMinutes`/`endMinutes` em 0..1439, passo 15.
 */
object Schedule {

    /** true quando `nowMinutes` está dentro da janela [start, end). */
    fun isInWindow(startMinutes: Int, endMinutes: Int, nowMinutes: Int): Boolean {
        val now = clampMinutes(nowMinutes)
        val start = clampMinutes(startMinutes)
        val end = clampMinutes(endMinutes)
        if (start == end) return false // janela degenerada: inativa
        return if (start < end) now in start until end
        else now >= start || now < end // cruza a meia-noite (RN-01)
    }

    /**
     * Minutos até a próxima transição (entrada ou saída da janela), dados os valores atuais.
     * Usado pelo ScheduleController para armar o alarme exato (RF-04/RF-05, RNF-06).
     */
    fun minutesUntilNextTransition(startMinutes: Int, endMinutes: Int, nowMinutes: Int): Int {
        val now = clampMinutes(nowMinutes)
        if (!isInWindow(startMinutes, endMinutes, now)) {
            return (clampMinutes(startMinutes) - now + 1440) % 1440
        }
        return (clampMinutes(endMinutes) - now + 1440) % 1440
    }
}