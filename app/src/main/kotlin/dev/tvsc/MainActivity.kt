package dev.tvsc

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.tvsc.settings.SettingsRepository
import dev.tvsc.ui.hub.HubScreen
import dev.tvsc.ui.hub.HubViewModel
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * RF-09: launcher TV abre direto no hub (LEANBACK_LAUNCHER no manifest).
 * D-11: extends AppCompatActivity — o backport de locale do AppCompat
 * (API < 33) só é aplicado a delegates ativos; ComponentActivity não as tem.
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // RF-08: aplica o idioma salvo antes de compor; AppCompat recria se mudar.
        lifecycleScope.launch {
            val locale = SettingsRepository(this@MainActivity).load().locale
            val current = AppCompatDelegate.getApplicationLocales()
            val differs = current.isEmpty() ||
                current[0]?.language != Locale.forLanguageTag(locale).language
            if (differs) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(locale))
            }
            if (!isFinishing && !isDestroyed) {
                setContent {
                    val vm: HubViewModel = viewModel()
                    HubScreen(vm)
                }
            }
        }
    }
}