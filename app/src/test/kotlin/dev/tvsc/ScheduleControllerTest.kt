package dev.tvsc

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.core.Schedule
import dev.tvsc.core.Settings
import dev.tvsc.schedule.ScheduleController
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScheduleControllerTest {

    private fun alarmShadow(): ShadowAlarmManager {
        val am = ApplicationProvider.getApplicationContext<Application>()
            .getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return shadowOf(am)
    }

    /**
     * O alarme mais próximo precisa cair na próxima transição real (entrada ou saída),
     * a tolerância do RNF-06 é ≤1 min. A janela é posicionada em relação ao relógio real
     * para o teste ser determinístico em qualquer hora do dia (sem congelar o relógio).
     * Folga de 65 s cobre a virada de minuto entre a leitura do teste e a do controller.
     */
    private fun assertNextAlarmAtNextTransition(settings: Settings, expectedMinutes: Int) {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val base = System.currentTimeMillis()
        ScheduleController.reschedule(ctx, settings)
        val next = shadow.nextScheduledAlarm
        assertNotNull(next, "deve existir alarme agendado")
        val expected = base + expectedMinutes * 60_000L
        assertTrue(
            abs(next.triggerAtTime - expected) < 65_000,
            "alarme mais próximo fora da transição prevista: ${next.triggerAtTime} vs $expected",
        )
    }

    @Test
    fun `fora da janela o alarme mais proximo e a entrada (RF-04, RNF-06)`() {
        val now = ScheduleController.nowMinutes()
        // Janela [now+120, now+240): não contém o momento atual; próxima transição = entrada (+120 min).
        val start = (now + 120) % 1440
        val end = (now + 240) % 1440
        assertTrue(!Schedule.isInWindow(start, end, now), "janela deveria excluir o momento atual")
        assertNextAlarmAtNextTransition(
            Settings(scheduleEnabled = true, startMinutes = start, endMinutes = end),
            expectedMinutes = 120,
        )
    }

    @Test
    fun `dentro da janela o alarme mais proximo e a saida (RF-05, RNF-06, RN-01)`() {
        val now = ScheduleController.nowMinutes()
        // Janela [now-30, now+90): contém o momento atual (30 min após a entrada);
        // próxima transição real = saída às end (+90 min). O alarme não pode cair
        // em hora intermediária dentro da janela (ex.: now+30).
        val start = (now - 30 + 1440) % 1440
        val end = (now + 90) % 1440
        assertTrue(Schedule.isInWindow(start, end, now), "janela deveria conter o momento atual")
        assertNextAlarmAtNextTransition(
            Settings(scheduleEnabled = true, startMinutes = start, endMinutes = end),
            expectedMinutes = 90,
        )
    }

    @Test
    fun `desativar agendamento cancela os alarmes (RN-02)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        ScheduleController.reschedule(ctx, Settings(scheduleEnabled = true, startMinutes = 22 * 60, endMinutes = 7 * 60))
        assertNotNull(shadow.nextScheduledAlarm)
        ScheduleController.reschedule(ctx, Settings(scheduleEnabled = false))
        assertNull(shadow.nextScheduledAlarm, "alarmes devem ser cancelados")
    }

    /**
     * D-21 (bug do usuário: o agendamento só funcionava com o app aberto após o
     * horário): o alarme precisa usar RTC_WAKEUP — RTC simples não acorda o
     * dispositivo, então se a TV suspende a tela/SoC antes da transição o alarme só
     * dispara quando ela acorda (RNF-06 exige trigger em background, ≤1 min). Vale
     * para o caminho exato (allowWhileIdle, ignora Doze) e para o degradado
     * (setWindow, ADR-002): os dois precisam acordar o dispositivo.
     */
    @Test
    fun `alarme usa RTC_WAKEUP nos caminhos exato e degradado (RNF-06, D-21)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val now = ScheduleController.nowMinutes()
        // Janela [now+120, now+240): próxima transição = entrada (+120 min).
        val start = (now + 120) % 1440
        val end = (now + 240) % 1440
        val settings = Settings(scheduleEnabled = true, startMinutes = start, endMinutes = end)

        // Caminho exato: RTC_WAKEUP + allowWhileIdle (ignora Doze).
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ScheduleController.reschedule(ctx, settings)
        var alarms = shadow.scheduledAlarms
        assertTrue(alarms.isNotEmpty(), "caminho exato deve armar alarmes")
        for (a in alarms) {
            assertEquals(
                AlarmManager.RTC_WAKEUP, a.type,
                "caminho exato deve usar RTC_WAKEUP (acordar o dispositivo suspenso)",
            )
            assertTrue(a.isAllowWhileIdle, "caminho exato deve usar allowWhileIdle (ignorar Doze)")
        }

        // Caminho degradado (sem permissão de alarme exato, ADR-002): também wakeup.
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        ScheduleController.reschedule(ctx, settings)
        alarms = shadow.scheduledAlarms
        assertTrue(alarms.isNotEmpty(), "caminho degradado deve armar alarmes")
        for (a in alarms) {
            assertEquals(
                AlarmManager.RTC_WAKEUP, a.type,
                "caminho degradado também deve usar RTC_WAKEUP",
            )
        }
    }

    /**
     * D-25 (bug do usuário na TV: no minuto agendado nada aconteceu — janela 20:00–07:00
     * armada às 19:54:06 fazia o alarme disparar às 20:00:06, e o usuário, esperando em
     * 20:00:00, abriu o app antes do disparo): `set()` calculava
     * `trigger = now + minutes*60000`, **herdando os segundos/millis do momento de armar**
     * — o alarme dispara em HH:MM:SS (SS = segundos do salvar, 0–59), consumindo quase
     * toda a tolerância do RNF-06 (≤1 min) e quebrando a expectativa "no minuto
     * agendado". O trigger precisa cair alinhado à transição (HH:MM:00.000 →
     * `triggerAtTime % 60000 == 0`). A tolerância de 65 s dos demais testes mascarava
     * o desvio (≤59 s) — por isso o defeito sobreviveu ao gate.
     */
    @Test
    fun `alarme alinha ao minuto da transicao sem herdar segundos do armar (RNF-06, D-25)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val now = ScheduleController.nowMinutes()
        // Janela [now+120, now+240): próxima transição = entrada (+120 min).
        val start = (now + 120) % 1440
        val end = (now + 240) % 1440
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        ScheduleController.reschedule(ctx, Settings(scheduleEnabled = true, startMinutes = start, endMinutes = end))
        val alarms = shadow.scheduledAlarms
        assertTrue(alarms.isNotEmpty(), "deve existir alarme agendado")
        for (a in alarms) {
            assertEquals(
                0L, a.triggerAtTime % 60_000L,
                "trigger deve cair alinhado ao minuto (HH:MM:00.000); herdar os segundos " +
                    "do armar atrasa o efeito em até 59s (RNF-06, D-25)",
            )
        }
    }
}