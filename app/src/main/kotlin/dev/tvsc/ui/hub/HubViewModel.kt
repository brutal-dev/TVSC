package dev.tvsc.ui.hub

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.tvsc.core.Effects
import dev.tvsc.core.Policy
import dev.tvsc.core.Schedule
import dev.tvsc.core.Settings
import dev.tvsc.effects.EffectsController
import dev.tvsc.schedule.ScheduleController
import dev.tvsc.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch

/** Eventos de notificação flutuante (Toast) — RF-10: retorno ao usuário. */
sealed class HubEvent {
    data object NightOn : HubEvent()
    data object NightOff : HubEvent()
    data object ScheduleOn : HubEvent()
    data object ScheduleOff : HubEvent()
    data object Saved : HubEvent()
    data object InvalidWindow : HubEvent()
    data class Permission(val granted: Boolean) : HubEvent()
    /** D-20 (bug do usuário): confirmação ao trocar o idioma. Carrega o tag do
     *  NOVO idioma para o toast ser exibido no idioma de destino. */
    data class LocaleChanged(val tag: String) : HubEvent()
}

data class HubUiState(
    val settings: Settings = Settings(),
    val overlayGranted: Boolean = false,
    /** D-23: alarme exato disponível? false = modo degradado (ADR-002) — UI avisa. */
    val exactAlarmsGranted: Boolean = true,
    val windowActive: Boolean = false,
    val applied: Effects = Effects(0, false, 0),
    val loading: Boolean = true,
)

/** Estado único do hub; orquestra repo + effects + schedule (ADR-006: sem DI, um VM por tela). */
class HubViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app)
    // D-14r14: overlay singleton por processo (ver companion de EffectsController).
    private val effects = EffectsController.instance(app)
    private val mutateMutex = kotlinx.coroutines.sync.Mutex()
    private val _state = MutableStateFlow(HubUiState())
    val state: StateFlow<HubUiState> = _state

    /** RF-10: eventos para notificações flutuantes.
     *  D-18 (bug do usuário): replay=0 — com replay=1 o SharedFlow reentregava o
     *  ÚLTIMO evento a um collector novo. Ao trocar o idioma, setApplicationLocales
     *  recria a Activity mas o ViewModel sobrevive; o HubScreen recomposto assinava
     *  de novo e recebia o evento obsoleto (toast fantasma). Em produção o collector
     *  assina na composição — antes de qualquer ação do usuário — então nenhum evento
     *  se perde. O teste RF-10 aguarda a assinatura (subscriptionCount) antes de emitir. */
    private val _events = MutableSharedFlow<HubEvent>(replay = 0, extraBufferCapacity = 8)
    val events: SharedFlow<HubEvent> = _events.asSharedFlow()

    init { refresh(initial = true) }

    private fun refresh(initial: Boolean = false) {
        viewModelScope.launch {
            if (initial) repo.load()
            val s = repo.settings.value.clamped()
            // D-24: auto-heal — ao abrir o app, rearma a cadeia a partir das settings
            // persistidas (uma cadeia quebrada só se restaurava em mudança de
            // settings/boot; o receiver já rearma a cada transição).
            if (initial) ScheduleController.reschedule(getApplication(), s)
            val now = ScheduleController.nowMinutes()
            val inWindow = s.scheduleEnabled && Schedule.isInWindow(s.startMinutes, s.endMinutes, now)
            val manual = Effects(s.brightness, s.nightEnabled, s.nightIntensity)
            val applied = if (inWindow) Effects(s.windowBrightness, true, s.windowNightIntensity) else manual
            effects.apply(applied)
            _state.update {
                it.copy(
                    settings = s,
                    overlayGranted = android.provider.Settings.canDrawOverlays(getApplication()),
                    exactAlarmsGranted = ScheduleController.canScheduleExactAlarms(getApplication()),
                    windowActive = inWindow,
                    applied = applied,
                    loading = false,
                )
            }
        }
    }

    private fun mutate(fn: (Settings) -> Settings, event: (() -> HubEvent)? = null) {
        viewModelScope.launch {
            // D-14r14: mutações serializadas — repetição de ←/→ (tecla segurada)
            // ou chamadas rápidas em paralelo liam o mesmo snapshot e uma
            // sobrescrevia a outra (passo perdido).
            mutateMutex.withLock {
                repo.save(fn(repo.settings.value))
                ScheduleController.reschedule(getApplication(), repo.settings.value)
                event?.let { _events.emit(it()) }
                refresh()
            }
        }
    }

    fun setBrightness(v: Int) = mutate(fn = { it.copy(brightness = v) })
    fun setNightIntensity(v: Int) = mutate(fn = { it.copy(nightIntensity = v) })
    fun toggleNight() = mutate(
        fn = { it.copy(nightEnabled = !it.nightEnabled) },
        event = { if (repo.settings.value.nightEnabled) HubEvent.NightOn else HubEvent.NightOff },
    )
    fun toggleSchedule() = mutate(
        fn = { it.copy(scheduleEnabled = !it.scheduleEnabled) },
        event = { if (repo.settings.value.scheduleEnabled) HubEvent.ScheduleOn else HubEvent.ScheduleOff },
    )
    fun stepStart(delta: Int) = mutate(fn = { it.copy(startMinutes = dev.tvsc.core.stepTime(it.startMinutes, delta)) })
    fun stepEnd(delta: Int) = mutate(fn = { it.copy(endMinutes = dev.tvsc.core.stepTime(it.endMinutes, delta)) })
    fun setWindowNight(v: Int) = mutate(fn = { it.copy(windowNightIntensity = v) })
    fun setWindowBrightness(v: Int) = mutate(fn = { it.copy(windowBrightness = v) })

    /** RF-03: grava e reschedula; RF-10: notifica salvo (ou janela inválida). */
    fun save() {
        viewModelScope.launch {
            repo.save(repo.settings.value)
            ScheduleController.reschedule(getApplication(), repo.settings.value)
            val s = repo.settings.value
            _events.emit(if (s.startMinutes == s.endMinutes) HubEvent.InvalidWindow else HubEvent.Saved)
            refresh()
        }
    }

    fun setLocale(tag: String) {
        viewModelScope.launch {
            repo.save(repo.settings.value.copy(locale = tag))
            // D-20 (bug do usuário: troca de idioma sem confirmação): emite o
            // evento ANTES de setApplicationLocales — a troca recria a Activity e,
            // com replay=0, um evento emitido depois poderia ser perdido (o
            // collector da Activity antiga seria cancelado antes do novo assinar).
            // O toast usa contexto de aplicação + idioma de destino, sobrevivendo
            // à recriação (janela de sistema, não da Activity).
            _events.emit(HubEvent.LocaleChanged(tag))
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(tag),
            )
            refresh()
        }
    }

    /** RF-10: ao verificar permissão, notifica o resultado (concedida/negada). */
    fun recheck() {
        viewModelScope.launch {
            refresh()
            _events.emit(HubEvent.Permission(android.provider.Settings.canDrawOverlays(getApplication())))
        }
    }
}