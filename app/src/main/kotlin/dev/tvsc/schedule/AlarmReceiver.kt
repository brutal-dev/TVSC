package dev.tvsc.schedule

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.tvsc.effects.EffectsController
import dev.tvsc.settings.SettingsRepository
import dev.tvsc.core.Policy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Dispara em cada transição de janela: aplica política (RF-04/RF-05) e rearma o próximo par. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = SettingsRepository(context)
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            val settings = repo.settings.value
            var state = repo.effectsState.value
            val now = ScheduleController.nowMinutes()
            val inWindow = dev.tvsc.core.Schedule.isInWindow(settings.startMinutes, settings.endMinutes, now)
            state = if (inWindow) Policy.onWindowActivate(state, settings) else Policy.onWindowDeactivate(state)
            repo.saveEffects(state)
            EffectsController(context).apply(state.applied)
            ScheduleController.reschedule(context, settings)
        }
    }
}

/** Reagenda após reboot (RNF-06). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = SettingsRepository(context)
        CoroutineScope(Dispatchers.IO).launch {
            ScheduleController.reschedule(context, repo.settings.value)
        }
    }
}