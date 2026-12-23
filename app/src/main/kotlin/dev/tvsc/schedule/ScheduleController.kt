package dev.tvsc.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dev.tvsc.core.Settings
import dev.tvsc.core.Schedule
import java.util.Calendar

/**
 * Arma alarmes exatos de entrada/saída da janela (RF-04/RF-05, RNF-06).
 * Em API 31+ sem SCHEDULE_EXACT_ALARM concedido, degrada para inexacto (ADR-002).
 */
object ScheduleController {

    const val REQ_ENTRY = 101
    const val REQ_EXIT = 102

    fun nowMinutes(): Int =
        Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

    fun reschedule(context: Context, settings: Settings) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context, REQ_ENTRY))
        am.cancel(pending(context, REQ_EXIT))
        if (!settings.scheduleEnabled) return

        val now = nowMinutes()
        val toEntry = Schedule.minutesUntilNextTransition(settings.startMinutes, settings.endMinutes, now)
        val inWindow = Schedule.isInWindow(settings.startMinutes, settings.endMinutes, now)
        val windowLen = (((settings.endMinutes - settings.startMinutes) + 1440) % 1440)
        // D-10 (revisão Etapa 4): dentro da janela a próxima transição é a saída (`toEntry`);
        // a outra é a próxima entrada — minutos até ela a partir de agora. Antes armava
        // `windowLen - toEntry` (tempo decorrido na janela), gerando alarmes em horas
        // não-transição dentro da janela (wasted wakeups).
        val toExit = if (inWindow) {
            val toNextEntry = (settings.startMinutes - now + 1440) % 1440
            if (toNextEntry == 0) 1440 else toNextEntry
        } else toEntry + windowLen

        set(am, context, REQ_ENTRY, toEntry)
        set(am, context, REQ_EXIT, toExit)
    }

    /**
     * D-23: disponibilidade do alarme exato (API 31+ exige a permissão "Alarms &
     * reminders"; abaixo de S é sempre true). Fonte única para [set] e para a UI
     * (aviso do modo degradado, ADR-002).
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /**
     * D-21 (bug do usuário: agendamento só funcionava com o app aberto): `RTC` não
     * acorda o dispositivo — se a TV suspende a tela/SoC antes da transição, o alarme
     * só dispara quando ela acorda (RNF-06 exige trigger em background, ≤1 min).
     * A variante *wakeup* é a recomendada pela doc oficial para alarmes críticos de
     * tempo. Também vale para o caminho inexacto (degradação ADR-002).
     */
    private fun set(am: AlarmManager, context: Context, req: Int, minutes: Int) {
        // D-25 (bug do usuário na TV: nada aconteceu no minuto agendado — janela
        // 20:00–07:00 armada às 19:54:06 fazia o alarme disparar às 20:00:06): a fórmula
        // antiga (`now + minutes*60000`) herdava os segundos/millis do momento de armar —
        // o alarme disparava em HH:MM:SS (SS = segundos do salvar, 0–59), consumindo
        // quase toda a tolerância do RNF-06 (≤1 min). Subtrair `now % 60000` alinha o
        // trigger à transição (HH:MM:00.000).
        val now = System.currentTimeMillis()
        val trigger = now + minutes * 60_000L - now % 60_000L
        if (canScheduleExactAlarms(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending(context, req))
        } else {
            am.setWindow(AlarmManager.RTC_WAKEUP, trigger, 60_000L, pending(context, req))
        }
    }

    fun pending(context: Context, req: Int): PendingIntent = PendingIntent.getBroadcast(
        context, req, Intent(context, AlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}