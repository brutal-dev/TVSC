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
}