package dev.tvsc

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.core.Effects
import dev.tvsc.core.Schedule
import dev.tvsc.core.Settings
import dev.tvsc.schedule.ScheduleController
import dev.tvsc.schedule.resolveAppliedEffects
import dev.tvsc.schedule.runAlarmWork
import dev.tvsc.schedule.runBootWork
import dev.tvsc.schedule.runPermissionWork
import dev.tvsc.settings.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import kotlin.math.abs
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * D-17 (revisão pré-release 1.0.0): regressão do caminho de agendamento em
 * background. Antes, `AlarmReceiver`/`BootReceiver` liam as configurações *default*
 * (nunca chamavam `load()`), o que cancelava a cadeia de alarmes e descartava o
 * agendamento do usuário; o receiver também bypassava o singleton do overlay.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AlarmReceiverTest {

    private fun alarmShadow(): ShadowAlarmManager {
        val am = ApplicationProvider.getApplicationContext<Application>()
            .getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return shadowOf(am)
    }

    /**
     * D-17/D-18: o delegate do DataStore é cacheado estaticamente entre classes de
     * teste no Robolectric, E mantém o estado das preferências em memória — apagar
     * apenas o arquivo não basta (o estado em memória vaza). Limpamos as preferências
     * via `edit` (reseta o estado em memória) e removemos o arquivo, para que as
     * classes seguintes (ex.: HubViewModelTest) comecem com um DataStore limpo.
     */
    @After
    fun resetDataStore() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        runBlocking { SettingsRepository(ctx).clear() }
        ctx.filesDir.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".preferences_pb") }
            .toList()
            .forEach { it.delete() }
    }

    /**
     * RN-04 / derivação de efeitos: dentro da janela (agendamento ligado) prevalecem
     * os valores agendados; fora da janela ou com agendamento desligado, os manuais.
     * Função pura — determinística, sem relógio real.
     */
    @Test
    fun `resolveAppliedEffects usa valores da janela dentro dela e manuais fora (RN-04, D-17)`() {
        val settings = Settings(
            scheduleEnabled = true,
            startMinutes = 9 * 60, // 09:00
            endMinutes = 11 * 60, // 11:00
            brightness = 20, nightEnabled = true, nightIntensity = 40,
            windowBrightness = 80, windowNightIntensity = 90,
        )
        // 10:00 dentro de [09:00, 11:00): prevalece o agendamento.
        assertEquals(
            Effects(brightness = 80, nightOn = true, nightIntensity = 90),
            resolveAppliedEffects(settings, nowMinutes = 10 * 60),
        )
        // 05:00 fora da janela: valores manuais.
        assertEquals(
            Effects(brightness = 20, nightOn = true, nightIntensity = 40),
            resolveAppliedEffects(settings, nowMinutes = 5 * 60),
        )
        // Agendamento desligado: sempre manuais (mesmo "dentro" do horário).
        assertEquals(
            Effects(brightness = 20, nightOn = true, nightIntensity = 40),
            resolveAppliedEffects(settings.copy(scheduleEnabled = false), nowMinutes = 10 * 60),
        )
    }

    /**
     * A1: o receiver deve carregar as configurações **persistidas** e rearmar com a
     * janela do usuário. Com defaults (`scheduleEnabled=false`) os alarmes seriam
     * cancelados; com as persistidas, ficam armados na próxima transição real.
     */
    @Test
    fun `alarm receiver reagenda com a janela do usuario, nao com defaults (D-17 A1)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val now = ScheduleController.nowMinutes()
        // Janela [now+120, now+240): não contém o momento atual → próxima transição = entrada (+120).
        val start = (now + 120) % 1440
        val end = (now + 240) % 1440
        assertTrue(!Schedule.isInWindow(start, end, now), "janela deveria excluir o momento atual")
        val repo = SettingsRepository(ctx)
        val base = System.currentTimeMillis()
        runBlocking {
            repo.save(
                Settings(
                    scheduleEnabled = true, startMinutes = start, endMinutes = end,
                    brightness = 40, windowBrightness = 60,
                ),
            )
            runAlarmWork(ctx)
        }
        val next = shadow.nextScheduledAlarm
        assertNotNull(
            next,
            "o receiver não deve cancelar os alarmes: precisa usar as settings persistidas (D-17 A1)",
        )
        val expected = base + 120 * 60_000L
        assertTrue(
            abs(next.triggerAtTime - expected) < 65_000,
            "alarme deve cair na entrada da janela do usuário: ${next.triggerAtTime} vs $expected",
        )
    }

    /**
     * A2: após reboot, o boot receiver deve restaurar o agendamento persistido
     * (RNF-06). Com defaults ele cancelaria; com as persistidas, rearma.
     */
    @Test
    fun `boot receiver restaura o agendamento persistido (D-17 A2, RNF-06)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val now = ScheduleController.nowMinutes()
        val start = (now + 120) % 1440
        val end = (now + 240) % 1440
        val repo = SettingsRepository(ctx)
        runBlocking {
            repo.save(Settings(scheduleEnabled = true, startMinutes = start, endMinutes = end))
            runBootWork(ctx)
        }
        assertNotNull(
            shadow.nextScheduledAlarm,
            "boot deve rearmar o agendamento persistido, não cancelá-lo (D-17 A2)",
        )
    }

    /**
     * D-22 (ADR-002 — "reagenda quando a permissão é concedida"): ao mudar o estado
     * da permissão de alarme exato, a cadeia deve ser rearmada com as settings
     * persistidas (mesma lógica do boot).
     */
    @Test
    fun `permission receiver reagenda com a janela do usuario (D-22, ADR-002)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val now = ScheduleController.nowMinutes()
        val start = (now + 120) % 1440
        val end = (now + 240) % 1440
        val repo = SettingsRepository(ctx)
        runBlocking {
            repo.save(Settings(scheduleEnabled = true, startMinutes = start, endMinutes = end))
            runPermissionWork(ctx)
        }
        assertNotNull(
            shadow.nextScheduledAlarm,
            "mudanca de permissao deve rearmar o agendamento persistido (D-22)",
        )
    }

    /**
     * D-22: o manifest deve registrar o receiver do broadcast
     * ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED (senão o rearme nunca
     * dispara no dispositivo).
     */
    @Test
    fun `manifest registra o receiver do estado da permissao de alarme (D-22)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val intent = Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        val receivers = ctx.packageManager.queryBroadcastReceivers(intent, 0)
        assertTrue(
            receivers.any { it.activityInfo.name == "dev.tvsc.schedule.ExactAlarmPermissionReceiver" },
            "manifest deve registrar o receiver do broadcast de permissão (D-22)",
        )
    }

    /**
     * Contraparte: com o agendamento **desligado** nas settings persistidas, o
     * receiver não deve armar alarme (cancela). Garante que o fix não arma em vão.
     */
    @Test
    fun `receiver nao arma alarme com agendamento desligado (RN-02, D-17)`() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val shadow = alarmShadow()
        val repo = SettingsRepository(ctx)
        runBlocking {
            repo.save(Settings(scheduleEnabled = false))
            runAlarmWork(ctx)
        }
        kotlin.test.assertNull(
            shadow.nextScheduledAlarm,
            "agendamento desligado não deve armar alarme",
        )
    }
}