package dev.tvsc.core

/** Efeitos visuais efetivos (o que a tela realmente exibe). */
data class Effects(val brightness: Int, val nightOn: Boolean, val nightIntensity: Int)

/**
 * Estado combinado: valores manuais (o que o usuário definiu), valores aplicados
 * (o que a tela exibe) e se a janela agendada está ativa.
 *
 * RN-04: enquanto a janela estiver ativa, os valores agendados prevalecem;
 * ajustes manuais durante a janela valem até a próxima ativação.
 */
data class AppState(
    val manual: Effects,
    val applied: Effects,
    val windowActive: Boolean = false,
)

object Policy {

    /** RF-04: ao entrar na janela, aplica os valores agendados. */
    fun onWindowActivate(state: AppState, settings: Settings): AppState = state.copy(
        applied = Effects(
            brightness = clampPercent(settings.windowBrightness),
            nightOn = true,
            nightIntensity = clampPercent(settings.windowNightIntensity),
        ),
        windowActive = true,
    )

    /** RF-05: ao sair da janela, reverte ao estado manual (RN-04). */
    fun onWindowDeactivate(state: AppState): AppState = state.copy(
        applied = state.manual,
        windowActive = false,
    )

    /** Ajuste manual: imediato fora da janela; durante a janela, vale na próxima ativação. */
    fun onManualSet(state: AppState, effects: Effects): AppState = state.copy(
        manual = effects,
        applied = if (state.windowActive) state.applied else effects,
    )
}