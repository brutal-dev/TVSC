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
 * D-22 (alinha o código ao ADR-002 — "reagenda quando a permissão é concedida"):
 * o sistema envia `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` quando o
 * usuário CONCEDE "Alarms & reminders" — segundo a javadoc oficial: entregue a
 * receivers de manifest, enviado como foreground broadcast (`FLAG_RECEIVER_FOREGROUND`,
 * entregue mesmo com o app em segundo plano) e NÃO enviado na revogação. Ao receber,
 * rearma a cadeia com as settings persistidas — [ScheduleController.reschedule]
 * reavalia `canScheduleExactAlarms` por alarme (exato ↔ inexacto; a doc exige
 * revalidar a permissão ao receber o broadcast, pois ela pode ter mudado de novo).
 * Na revogação (só possível em API 31–32; em 33+ o `USE_EXACT_ALARM` do D-21 não é
 * revogável) o sistema APAGA os alarmes exatos sem avisar — a cadeia é restaurada
 * pelo boot/mudança de settings/abertura do app (D-24). Broadcast forjável tem
 * efeito benigno (reschedule idempotente) — mesma classe de risco do S-01 (boot).
 */
class ExactAlarmPermissionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main).launch {
            try {
                runPermissionWork(context)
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
 *
 * D-24: o rearme vem ANTES do apply — se `apply` falhar (ex.: glitch de
 * WindowManager em ROM OEM), a cadeia de alarmes sobrevive para a próxima
 * transição; antes, uma falha no apply matava a cadeia (só restaurada em
 * mudança de settings/boot/abertura do app).
 */
internal suspend fun runAlarmWork(context: Context) {
    val repo = SettingsRepository(context)
    val settings = repo.load()
    val now = ScheduleController.nowMinutes()
    ScheduleController.reschedule(context, settings)
    EffectsController.instance(context).apply(resolveAppliedEffects(settings, now))
}

/** Trabalho do boot: restaura o agendamento persistido (RNF-06). */
internal suspend fun runBootWork(context: Context) {
    val repo = SettingsRepository(context)
    ScheduleController.reschedule(context, repo.load())
}

/**
 * Trabalho da mudança de permissão de alarme exato (D-22/ADR-002): mesmo do boot —
 * rearma com as settings persistidas; o `reschedule` reavalia exato ↔ inexacto.
 */
internal suspend fun runPermissionWork(context: Context) {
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