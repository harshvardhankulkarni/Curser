package app.curser.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.performClick
import app.curser.core.BtStatus
import app.curser.core.Connection
import app.curser.core.HostDevice
import app.curser.core.HostOs
import app.curser.core.Settings
import app.curser.core.TrackpadController
import app.curser.core.UiState
import app.curser.ui.screens.DevicesScreen
import app.curser.ui.screens.PairingSheet
import app.curser.ui.screens.SettingsSheet
import app.curser.ui.screens.TrackpadScreen
import app.curser.ui.theme.CurserTheme
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the main screens to PNG files in app/build/screenshots. No phone needed.
 * Run: gradlew testDebugUnitTest -Pscreenshots --tests app.curser.ui.ScreenshotTest
 * 400 x 800 dp at xxhdpi gives 1200 x 2400 px, within Google Play's 2:1 screenshot limit.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val mac = HostDevice("00:11:22:33:44:55", "MacBook Pro", HostOs.MAC)
    private val pc = HostDevice("00:11:22:33:44:66", "Office PC", HostOs.WINDOWS)
    private val ipad = HostDevice("00:11:22:33:44:77", "iPad Air", HostOs.IPAD)
    private val devices = UiState(bt = BtStatus.READY, bonded = listOf(mac, pc, ipad), hostOs = HostOs.MAC)

    @Before fun enabled() = assumeTrue(System.getProperty("screenshots").isNullOrEmpty().not())

    private fun shot(name: String, dark: Boolean = false, before: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent { CurserTheme(darkTheme = dark) { Box(Modifier.fillMaxSize()) { content() } } }
        before()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(2000)
        // captureToImage waits for a redraw that never comes under Robolectric, so draw the window directly
        val root = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bmp)) }
        val out = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        out.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun devices() = shot("1-devices") { Devices(devices) }

    @Test fun devicesDark() = shot("1-devices-dark", dark = true) { Devices(devices) }

    @Test fun devicesEmpty() = shot("devices-empty") { Devices(UiState(bt = BtStatus.READY)) }

    @Test fun pairing() = shot("4-pairing") {
        Devices(devices)
        PairingSheet(visible = true, onDismiss = {}, initialOs = HostOs.MAC)
    }

    @Test fun trackpad() = shot("2-trackpad", dark = true) {
        TrackpadScreen(controller(), Settings(), "MacBook Pro", HostOs.MAC, {}, {})
    }

    @Test fun trackpadKeyboard() = shot(
        "3-trackpad-keyboard", dark = true,
        before = { compose.onNodeWithContentDescription("Show keyboard").performClick() },
    ) {
        TrackpadScreen(controller(), Settings(), "MacBook Pro", HostOs.MAC, {}, {})
    }

    @Test fun settings() = shot("5-settings", dark = true) {
        val c = controller()
        TrackpadScreen(c, Settings(), "MacBook Pro", HostOs.MAC, {}, {})
        SettingsSheet(true, {}, devices, Settings(), c)
    }

    @Config(qualifiers = "w800dp-h400dp-xxhdpi")
    @Test fun landscape() = shot(
        "6-landscape", dark = true,
        before = { compose.onNodeWithContentDescription("Show keyboard").performClick() },
    ) {
        TrackpadScreen(controller(), Settings(), "Office PC", HostOs.WINDOWS, {}, {})
    }

    @Test fun launcherIcon() {
        val icon = RuntimeEnvironment.getApplication().getDrawable(app.curser.R.mipmap.ic_launcher)!!
        val bmp = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, 432, 432)
        icon.draw(Canvas(bmp))
        File("build/screenshots/launcher-icon.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun deviceSwiped() = shot(
        "devices-swiped",
        before = { compose.onNodeWithText("Office PC").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 300f) } },
    ) { Devices(devices) }

    @Test fun deviceRemoved() = shot("devices-removed") {
        Devices(devices.copy(bonded = listOf(mac, ipad)), removed = pc)
    }

    @Composable
    private fun Devices(state: UiState, removed: HostDevice? = null) =
        DevicesScreen(state, {}, {}, {}, {}, onRemove = {}, removed = removed, onUndoRemove = {}, onOpenBluetoothSettings = {})

    private fun controller() = TrackpadController(RuntimeEnvironment.getApplication())
}
