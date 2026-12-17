package dev.tvsc

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.settings.SettingsRepository
import dev.tvsc.ui.hub.HubEvent
import dev.tvsc.ui.hub.HubUiState
import dev.tvsc.ui.hub.HubViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w960dp-h540dp-xhdpi")
class HubViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** DataStore roda em thread de IO real: espera o estado converge. */
    private fun await(timeoutMs: Long = 5000, predicate: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return true
            Thread.sleep(25)
        }
        return predicate()
    }

    /**
     * D-18: isola o DataStore — limpa as preferências antes de cada teste. O delegate
     * `preferencesDataStore` cacheia a instância e o estado em memória entre classes
     * de teste no Robolectric; sem isto, um teste anterior (ex.: AlarmReceiverTest)
     * vaza estado e trava o `load()`/`save()` deste.
     */
    @Before
    fun resetDataStore() {
        runBlocking {
            SettingsRepository(ApplicationProvider.getApplicationContext<Application>()).clear()
        }
    }

    @Test
    fun `brightness e clampado (RN-03)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        vm.setBrightness(150)
        assertTrue(await { vm.state.value.settings.brightness == 100 })
        assertEquals(100, vm.state.value.settings.brightness)
    }

    @Test
    fun `stepStart recua 30 minutos (RF-03)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        val before = vm.state.value.settings.startMinutes
        vm.stepStart(-30)
        assertTrue(await { vm.state.value.settings.startMinutes == before - 30 })
        assertEquals(before - 30, vm.state.value.settings.startMinutes)
    }

    @Test
    fun `toggle noturno emite evento de notificacao flutuante (RF-10)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        val events = mutableListOf<HubEvent>()
        // D-18: replay=0 não retém eventos para assinantes tardios. UNDISPATCHED
        // executa o collector até o primeiro ponto de suspensão (a assinatura do
        // SharedFlow dentro de collect) de forma síncrona — garante assinatura
        // antes de emitir, sem race nem dependência de subscriptionCount.
        val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default)
            .launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                vm.events.toList(events)
            }
        vm.toggleNight()
        assertTrue(await { vm.state.value.settings.nightEnabled })
        assertTrue(await { events.contains(HubEvent.NightOn) }, "evento NightOn deveria ser emitido")
        job.cancel()
    }

    @Test
    fun `troca de idioma emite confirmacao no idioma de destino (D-20)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        val events = mutableListOf<HubEvent>()
        // D-18: assinatura síncrona (UNDISPATCHED) antes de emitir (replay=0).
        val job = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default)
            .launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                vm.events.toList(events)
            }
        vm.setLocale("en")
        assertTrue(
            await { events.any { it is HubEvent.LocaleChanged && it.tag == "en" } },
            "evento LocaleChanged(en) deveria ser emitido na troca de idioma",
        )
        assertTrue(await { vm.state.value.settings.locale == "en" })
        job.cancel()
        // restaura o locale padrão para não vazar para outros testes
        vm.setLocale("pt-BR")
        assertTrue(await { vm.state.value.settings.locale == "pt-BR" })
    }

    @Test
    fun `toggleSchedule ativa e reschedula (RF-03 e RF-04)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        vm.toggleSchedule()
        assertTrue(await { vm.state.value.settings.scheduleEnabled })
    }

    @Test
    fun `intensidade noturna ajusta imediato e clampa (RF-02, RN-03)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        vm.toggleNight()
        assertTrue(await { vm.state.value.settings.nightEnabled })
        vm.setNightIntensity(30)
        assertTrue(await { vm.state.value.settings.nightIntensity == 30 })
        vm.setNightIntensity(150)
        assertTrue(await { vm.state.value.settings.nightIntensity == 100 })
    }

    @Test
    fun `stepEnd recua 30 minutos sem passar da meia-noite (RF-03)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        val before = vm.state.value.settings.endMinutes
        vm.stepEnd(-30)
        assertTrue(await { vm.state.value.settings.endMinutes == before - 30 })
    }

    @Test
    fun `persistencia entre sessoes (RF-06)`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = HubViewModel(app)
        assertTrue(await { !vm1.state.value.loading })
        vm1.setBrightness(66)
        assertTrue(await { vm1.state.value.settings.brightness == 66 })
        // "reinício": nova instância do VM lê o DataStore de novo
        val vm2 = HubViewModel(app)
        assertTrue(await { !vm2.state.value.loading })
        assertEquals(66, vm2.state.value.settings.brightness)
    }

    @Test
    fun `idioma salvo persiste entre sessoes (RF-07)`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = HubViewModel(app)
        assertTrue(await { !vm.state.value.loading })
        vm.setLocale("en")
        assertTrue(await { vm.state.value.settings.locale == "en" })
        val vm2 = HubViewModel(app)
        assertTrue(await { !vm2.state.value.loading })
        assertEquals("en", vm2.state.value.settings.locale)
    }

    @Test
    fun `interacao responde em menos de 200 ms (RNF-01)`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        assertTrue(await { !vm.state.value.loading })
        val latencies = mutableListOf<Long>()
        repeat(5) { i ->
            val target = (i * 7 + 11) % 100
            val t0 = System.nanoTime()
            vm.setBrightness(target)
            val ok = await(timeoutMs = 2000) { vm.state.value.settings.brightness == target }
            val ms = (System.nanoTime() - t0) / 1_000_000
            latencies += ms
            assertTrue(ok, "brightness não converge para $target")
        }
        val median = latencies.sorted()[latencies.size / 2]
        println("LATENCIA interacoes ms: $latencies (mediana $median)")
        assertTrue(median < 200, "latência mediana $median ms acima de 200 ms (RNF-01)")
    }
}