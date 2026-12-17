package dev.tvsc

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import dev.tvsc.ui.hub.HubScreen
import dev.tvsc.ui.hub.HubViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.test.assertTrue

/** Renderização do hub em inglês (RF-08): strings + screenshot. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-w960dp-h540dp-xhdpi")
class HubScreenEnTest {

    @org.junit.Before
    fun disableBreath() {
        dev.tvsc.ui.components.FocusFx.breathEnabled = false
    }

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `hub em en com strings inglesas`() {
        val vm = HubViewModel(ApplicationProvider.getApplicationContext<Application>())
        lateinit var view: android.view.View
        compose.setContent {
            view = androidx.compose.ui.platform.LocalView.current
            HubScreen(vm)
        }
        compose.onNodeWithText("Screen").assertIsDisplayed()
        compose.onNodeWithText("Night comfort").assertIsDisplayed()
        compose.onNodeWithText("Schedule").assertIsDisplayed()
        compose.onNodeWithText("Overlay permission required").assertIsDisplayed()
        compose.onNodeWithText("Open settings").assertIsDisplayed()
        val deadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < deadline && vm.state.value.loading) {
            Thread.sleep(25)
        }
        assertTrue(!vm.state.value.loading)
        repeat(4) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Thread.sleep(30)
        }
        val dir = File("build/reports/screenshots")
        dir.mkdirs()
        val bmp = android.graphics.Bitmap.createBitmap(
            view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888,
        )
        view.draw(android.graphics.Canvas(bmp))
        File(dir, "hub-en.png").outputStream().use { os ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os)
        }
    }
}