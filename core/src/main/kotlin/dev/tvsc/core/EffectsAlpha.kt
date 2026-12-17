package dev.tvsc.core

/**
 * Alphas da janela de overlay (RF-01/RF-02): escurecimento até 0.8; filtro quente até 0.45.
 * Puro e testável sem janela real (Etapa 6 QA).
 */
val Effects.dimAlpha: Float
    get() = clampPercent(brightness) / 100f * 0.8f

val Effects.nightAlpha: Float
    get() = if (nightOn) clampPercent(nightIntensity) / 100f * 0.45f else 0f