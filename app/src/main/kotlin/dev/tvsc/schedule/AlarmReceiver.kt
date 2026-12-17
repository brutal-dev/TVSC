package dev.tvsc.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.tvsc.core.Effects
import dev.tvsc.core.Schedule
import dev.tvsc.core.Settings
import dev.tvsc.effects.EffectsController
import dev.tvsc.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Dispara em cada transição de janela: aplica a política (RF-04/RF-05) e rearma o
 * próximo par de alarmes.
 *
 * D-17 (revisão pré-release 1.0.0): o receiver lê as configurações **persistidas**
 * via `load()` — antes criava um repositório novo e lia os *defaults* (o que
 * cancelava a cadeia de alarmes e aplicava a janela errada). Aplica os efeitos pelo
 * **singleton** do overlay (ADR-007) e rearma com a janela do usuário.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                runAlarmWork(context)
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Reagenda após reboot (RNF-06). D-17: lê as configurações persistidas (não os
 * defaults), senão o agendamento nunca é restaurado após reinício.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                runBootWork(context)
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Trabalho do alarme de transição, extraído para teste determinístico: carrega as
 * configurações persistidas, deriva os efeitos efetivos e aplica via singleton do
 * overlay; rearma com a janela do usuário (nunca com defaults).
 */
internal suspend fun runAlarmWork(context: Context) {
    val repo = SettingsRepository(context)
    val settings = repo.load()
    val now = ScheduleController.nowMinutes()
    EffectsController.instance(context).apply(resolveAppliedEffects(settings, now))
    ScheduleController.reschedule(context, settings)
}

/** Trabalho do boot: restaura o agendamento persistido (RNF-06). */
internal suspend fun runBootWork(context: Context) {
    val repo = SettingsRepository(context)
    ScheduleController.reschedule(context, repo.load())
}

/**
 * Efeitos efetivos a aplicar agora (RN-04): com o agendamento ligado e dentro da
 * janela prevalecem os valores agendados; fora da janela (ou desligado), os
 * manuais. Mesma derivação do `HubViewModel.refresh` — caminho em background.
 */
internal fun resolveAppliedEffects(settings: Settings, nowMinutes: Int): Effects {
    val inWindow = settings.scheduleEnabled &&
        Schedule.isInWindow(settings.startMinutes, settings.endMinutes, nowMinutes)
    return if (inWindow) {
        Effects(settings.windowBrightness, true, settings.windowNightIntensity)
    } else {
        Effects(settings.brightness, settings.nightEnabled, settings.nightIntensity)
    }
}