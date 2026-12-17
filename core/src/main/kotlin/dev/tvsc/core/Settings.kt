package dev.tvsc.core

/**
 * Estado de configurações persistido (RF-06). Linha única, sem dados pessoais.
 * Todos os percentuais são clampados (RN-03). Horários em minutos desde 00:00 (0..1439).
 */
data class Settings(
    val brightness: Int = 0,
    val nightEnabled: Boolean = false,
    val nightIntensity: Int = 0,
    val scheduleEnabled: Boolean = false,
    val startMinutes: Int = 22 * 60,
    val endMinutes: Int = 7 * 60,
    val windowNightIntensity: Int = 70,
    val windowBrightness: Int = 30,
    val locale: String = "pt-BR",
) {
    /** Aplica RN-03 (clamp 0–100) e limites de horário (RF-03: 0..1439, passo 30). */
    fun clamped(): Settings = copy(
        brightness = clampPercent(brightness),
        nightIntensity = clampPercent(nightIntensity),
        windowNightIntensity = clampPercent(windowNightIntensity),
        windowBrightness = clampPercent(windowBrightness),
        startMinutes = clampMinutes(startMinutes),
        endMinutes = clampMinutes(endMinutes),
        locale = if (locale.startsWith("en")) "en" else "pt-BR",
    )
}

fun clampPercent(value: Int): Int = value.coerceIn(0, 100)

/** RF-03: + limitado a 24h (1440 ≡ 0:00); − sem ultrapassar 00:00. Passo de 30 min. */
fun clampMinutes(value: Int): Int = value.coerceIn(0, 1439)

/** Incremento +/− de 30 minutos com clamp (RF-03): + limitado a 24h (≡ 0:00); − limitado a 00:00. */
fun stepTime(current: Int, deltaMinutes: Int = 30): Int {
    val next = current + deltaMinutes
    return when {
        next >= 1440 -> next % 1440
        next < 0 -> 0
        else -> next
    }
}