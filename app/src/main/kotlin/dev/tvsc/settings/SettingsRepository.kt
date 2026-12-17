package dev.tvsc.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.tvsc.core.AppState
import dev.tvsc.core.Effects
import dev.tvsc.core.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow

private val Context.dataStore by preferencesDataStore(name = "tvsc_settings")

/** Persistência (RF-06) via Preferences DataStore (ADR-004); linha única. */
class SettingsRepository(private val context: Context) {

    private val kBrightness = intPreferencesKey("brightness")
    private val kNightOn = booleanPreferencesKey("night_enabled")
    private val kNightInt = intPreferencesKey("night_intensity")
    private val kSchedOn = booleanPreferencesKey("schedule_enabled")
    private val kStart = intPreferencesKey("start_minutes")
    private val kEnd = intPreferencesKey("end_minutes")
    private val kWinNight = intPreferencesKey("window_night")
    private val kWinBright = intPreferencesKey("window_brightness")
    private val kLocale = stringPreferencesKey("locale")

    private val _settings = MutableStateFlow(Settings())
    private val _effects = MutableStateFlow(AppState(Effects(0, false, 0), Effects(0, false, 0)))

    val settings: StateFlow<Settings> = _settings
    val effectsState: StateFlow<AppState> = _effects

    suspend fun load(): Settings {
        val p = context.dataStore.data.first()
        val s = Settings(
            brightness = p[kBrightness] ?: 0,
            nightEnabled = p[kNightOn] ?: false,
            nightIntensity = p[kNightInt] ?: 0,
            scheduleEnabled = p[kSchedOn] ?: false,
            startMinutes = p[kStart] ?: 22 * 60,
            endMinutes = p[kEnd] ?: 7 * 60,
            windowNightIntensity = p[kWinNight] ?: 70,
            windowBrightness = p[kWinBright] ?: 30,
            locale = p[kLocale] ?: "pt-BR",
        ).clamped()
        _settings.value = s
        return s
    }

    suspend fun save(s: Settings) {
        val c = s.clamped()
        context.dataStore.edit {
            it[kBrightness] = c.brightness
            it[kNightOn] = c.nightEnabled
            it[kNightInt] = c.nightIntensity
            it[kSchedOn] = c.scheduleEnabled
            it[kStart] = c.startMinutes
            it[kEnd] = c.endMinutes
            it[kWinNight] = c.windowNightIntensity
            it[kWinBright] = c.windowBrightness
            it[kLocale] = c.locale
        }
        _settings.value = c
    }

    suspend fun saveEffects(state: AppState) {
        _effects.value = state
    }

    /**
     * D-18: limpa todas as preferências (volta aos defaults). O delegate
     * `preferencesDataStore` cacheia a instância E o estado em memória entre classes
     * de teste no Robolectric — apagar o arquivo não basta. Usado nos testes para
     * isular classes que compartilham o DataStore cacheado.
     */
    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}