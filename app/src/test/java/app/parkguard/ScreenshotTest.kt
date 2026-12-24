package app.parkguard

import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.parkguard.ui.AlertActions
import app.parkguard.ui.AlertScreen
import app.parkguard.ui.AlertState
import app.parkguard.ui.Capture
import app.parkguard.ui.HistoryItem
import app.parkguard.ui.LearnActions
import app.parkguard.ui.LearnScreen
import app.parkguard.ui.MainActions
import app.parkguard.ui.MainScreen
import app.parkguard.ui.MainState
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.PgPalette
import app.parkguard.ui.DarkPalette
import app.parkguard.ui.MapPalette
import app.parkguard.ui.GeoPoint
import app.parkguard.ui.LocalTiles
import app.parkguard.ui.LocalMapImage
import app.parkguard.ui.NetTileSource
import app.parkguard.ui.StatusStyle
import app.parkguard.ui.TileSource
import android.graphics.BitmapFactory
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.parkguard.ui.SettingsActions
import app.parkguard.ui.SettingsScreen
import app.parkguard.ui.SettingsState
import app.parkguard.ui.SetupScreen
import androidx.compose.material.icons.rounded.PictureInPicture
import app.parkguard.ui.SetupStep
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens at the size of a Redmi 13C (360 x 800 dp), so they can be
 * compared with the design mockups. Run: ./gradlew testDebugUnitTest
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "iw-rIL-w360dp-h800dp-night-xhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private fun shot(name: String, tall: Boolean = false, palette: PgPalette = DarkPalette, content: @Composable () -> Unit) {
        if (tall) RuntimeEnvironment.setQualifiers("+h1500dp")
        compose.setContent { ParkGuardTheme(palette) { content() } }
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    private val history = listOf(
        HistoryItem("היום", "17:26 עד 20:00", "הסתיימה לבד בשעה שפנגו קבעה"),
        HistoryItem("אתמול", "18:20 עד 19:05", "נעצרה בפנגו אחרי התראה"),
        HistoryItem("יום ראשון", "10:02 עד 11:40", "נעצרה בפנגו"),
    )

    private val active = MainState(
        active = true, elapsed = "0:16", startTime = "17:26", endTime = "20:00", fraction = 0.11f,
        btValue = "לא מחובר", btOn = true, driveValue = "לא זוהתה", driveOn = true, distValue = "40 מ'", distOn = true,
        carName = "MyCar", history = history
    )

    private val idleState = MainState(
        active = false, carName = "MyCar", history = history, greeting = "ערב טוב",
        weekCount = 5, weekAlerts = 2, weekTime = "6:40",
        weekBars = listOf(0.35f, 0.8f, 0.2f, 1f, 0.55f, 0f, 0f), todayIndex = 2
    )

    private fun settingsState(mode: String) = SettingsState(true, true, true, "MyCar", 300, 2, 5, "1.4", true, themeMode = mode)

    // A sample spot (a public boulevard in Tel Aviv), and the phone a few tens of meters away.
    private val spot = GeoPoint(32.06365, 34.77410)
    private val near = GeoPoint(32.06392, 34.77375)

    /** Real map pictures, fetched once per test straight from the map service (no key needed). */
    private class TestTiles : TileSource {
        companion object { val got = HashMap<String, ImageBitmap?>() }
        override fun cached(z: Int, x: Int, y: Int): ImageBitmap? = got.getOrPut("$z-$x-$y") {
            NetTileSource.download(z, x, y)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap()
        }
        override suspend fun load(z: Int, x: Int, y: Int): ImageBitmap? = cached(z, x, y)
    }

    private fun mapShot(name: String, palette: PgPalette, tall: Boolean = false, content: @Composable () -> Unit) {
        if (tall) RuntimeEnvironment.setQualifiers("+h1100dp")
        compose.setContent {
            ParkGuardTheme(palette) { CompositionLocalProvider(LocalTiles provides TestTiles()) { content() } }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    private val mapActive get() = active.copy(pin = spot, here = near)
    private val mapIdle get() = idleState.copy(pin = spot, here = near, a11yOn = true, btReady = true, locReady = false)

    @Test fun lightSettings() = shot("94_light_settings", palette = MapPalette) { SettingsScreen(settingsState("light"), SettingsActions()) }
    @Test fun darkActive() = mapShot("95_dark_active", DarkPalette) { MainScreen(mapActive, MainActions()) }
    @Test fun darkIdleRing() = mapShot("98_dark_idle_ring", DarkPalette, tall = true) { MainScreen(mapIdle, MainActions(), StatusStyle.Ring) }
    @Test fun darkSettingsTheme() = shot("99_dark_settings") { SettingsScreen(settingsState("dark"), SettingsActions()) }
    // Map style previews: the map picture comes from MapLibre in headless Chrome (tools/mapshots),
    // everything over it is the app's own drawing.
    private fun styleShot(style: String, palette: PgPalette, idle: Boolean) {
        val f = java.io.File("build/mapshots/${style}_${if (idle) "idle" else "active"}.png")
        if (!f.exists()) return
        val img = BitmapFactory.decodeFile(f.path).asImageBitmap()
        compose.setContent {
            ParkGuardTheme(palette) {
                CompositionLocalProvider(LocalMapImage provides img) { MainScreen(if (idle) mapIdle else mapActive, MainActions()) }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/s_${style}_${if (idle) "idle" else "active"}.png")
    }

    @Test fun styleBrightA() = styleShot("bright", MapPalette, false)
    @Test fun styleBrightI() = styleShot("bright", MapPalette, true)

    // A very long car name (as a raw Bluetooth name can be) must not break the layout.
    private val longName = "Car Multimedia Audio System 2024 Pro"
    @Test fun longNameDark() = mapShot("70_long_name_dark", DarkPalette, tall = true) {
        MainScreen(mapIdle.copy(carName = longName, locReady = true), MainActions())
    }
    @Test fun longNameLight() {
        val f = java.io.File("build/mapshots/bright_idle.png")
        if (!f.exists()) return
        val img = BitmapFactory.decodeFile(f.path).asImageBitmap()
        RuntimeEnvironment.setQualifiers("+h1100dp")
        compose.setContent {
            ParkGuardTheme(MapPalette) {
                CompositionLocalProvider(LocalMapImage provides img) {
                    MainScreen(mapIdle.copy(carName = longName, locReady = true), MainActions())
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/71_long_name_light.png")
    }
    @Test fun tidiedName() = mapShot("72_tidied_name_dark", DarkPalette, tall = true) {
        MainScreen(mapIdle.copy(carName = CarName.tidy("Car Multimedia0000000000"), locReady = true), MainActions())
    }

    // 1.7: the "parking ends soon" alert, and typing an end time when Pango showed none.
    @Test fun endNotification() = shot("80_end_notification") {
        val (title, text) = Alerts.endSoonTexts(15, "20:00", manual = false, test = false)
        Column(Modifier.fillMaxSize().background(Color(0xFF1B2228)).padding(12.dp)) {
            for (dark in listOf(true, false)) {
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(24.dp))
                    .background(if (dark) Color(0xFF2B3238) else Color(0xFFF2F4F6)).padding(16.dp)) {
                    AndroidView(factory = { ctx ->
                        val v = LayoutInflater.from(ctx).inflate(R.layout.notif_end, FrameLayout(ctx), false)
                        v.findViewById<TextView>(R.id.title).apply { this.text = title; setTextColor(if (dark) 0xFFE8EEF0.toInt() else 0xFF14243B.toInt()) }
                        v.findViewById<TextView>(R.id.text).apply { this.text = text; setTextColor(if (dark) 0xFF94A0A6.toInt() else 0xFF5A6676.toInt()) }
                        v.findViewById<TextView>(R.id.btn_ok).setTextColor(if (dark) 0xFFE8EEF0.toInt() else 0xFF14243B.toInt())
                        v
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
    @Test fun noEndDark() = mapShot("81_no_end_dark", DarkPalette) { MainScreen(mapActive.copy(endTime = null, fraction = 0f), MainActions()) }
    @Test fun manualEndDark() = mapShot("82_manual_end_dark", DarkPalette) { MainScreen(mapActive.copy(endTime = "19:30", endManual = true), MainActions()) }
    @Test fun noEndLight() {
        val f = java.io.File("build/mapshots/bright_active.png")
        if (!f.exists()) return
        val img = BitmapFactory.decodeFile(f.path).asImageBitmap()
        compose.setContent {
            ParkGuardTheme(MapPalette) {
                CompositionLocalProvider(LocalMapImage provides img) { MainScreen(mapActive.copy(endTime = null, fraction = 0f), MainActions()) }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/83_no_end_light.png")
    }
    @Test fun settingsEndLight() = shot("84_settings_end_light", tall = true, palette = MapPalette) { SettingsScreen(settingsState("light"), SettingsActions()) }

    // 1.7: the map moves with a finger, and "back to the car" brings it home.
    @Test fun dragMapThenBack() {
        compose.setContent {
            ParkGuardTheme(DarkPalette) { CompositionLocalProvider(LocalTiles provides TestTiles()) { MainScreen(mapActive, MainActions()) } }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("חזרה לרכב").assertCountEquals(0)
        compose.onRoot().performTouchInput { swipe(Offset(500f, 500f), Offset(250f, 650f), 300) }
        compose.waitForIdle()
        compose.onNodeWithText("חזרה לרכב").assertExists()
        compose.onRoot().captureRoboImage("build/screenshots/85_map_moved_dark.png")
        compose.onNodeWithText("חזרה לרכב").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("חזרה לרכב").assertCountEquals(0)
    }

    // 2.0: a parking that Pango will start in the morning.
    private val scheduled get() = mapActive.copy(
        active = false, scheduled = true, startTime = "08:00", startDay = "מחר", endTime = "10:00", sinceTime = "20:38",
        waitText = "בעוד 11:22 שעות", fraction = 0.08f, distValue = "40 מ'"
    )
    private fun brightShot(name: String, s: MainState) {
        val f = java.io.File("build/mapshots/bright_active.png")
        if (!f.exists()) return
        val img = BitmapFactory.decodeFile(f.path).asImageBitmap()
        compose.setContent {
            ParkGuardTheme(MapPalette) { CompositionLocalProvider(LocalMapImage provides img) { MainScreen(s, MainActions()) } }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }
    @Test fun scheduledDark() = mapShot("60_scheduled_dark", DarkPalette) { MainScreen(scheduled, MainActions()) }
    @Test fun scheduledLight() = brightShot("60_scheduled_light", scheduled)
    @Test fun scheduledAlertingDark() = mapShot("61_scheduled_alerting_dark", DarkPalette) {
        MainScreen(scheduled.copy(alerting = true, alertReason = "הטלפון התחבר עכשיו לרכב."), MainActions())
    }
    @Test fun scheduledLock() = shot("62_scheduled_lock") {
        AlertScreen(AlertState("22:10", "08:00", "10:00", "הטלפון התחבר עכשיו לרכב.", 2, scheduled = true, fixedPhase = 0.35f), AlertActions())
    }

    @Test fun noLocation() = shot("89_no_location", palette = MapPalette) { MainScreen(active, MainActions()) }
    @Test fun mainAlerting() = mapShot("01c_main_alerting", DarkPalette) {
        MainScreen(mapActive.copy(alerting = true, alertReason = "הטלפון התחבר עכשיו לרכב."), MainActions())
    }

    @Test fun lockAlert() = shot("04_lock_screen") {
        AlertScreen(AlertState("17:42", "17:26", "20:00", "הטלפון התחבר עכשיו לרכב.", 2, fixedPhase = 0.35f), AlertActions())
    }
    @Test fun lockAlertTest() = shot("04b_lock_screen_test") {
        AlertScreen(AlertState("17:42", "17:26", null, "הטלפון התחבר עכשיו לרכב.", 2, test = true, fixedPhase = 0.35f), AlertActions())
    }

    @Test fun setup() = shot("05_setup", tall = true) {
        SetupScreen(
            listOf(
                SetupStep(Icons.Rounded.NotificationsActive, "התראות", "כדי שההתראה תקפוץ עם צליל ורטט", true),
                SetupStep(Icons.Rounded.Visibility, "קריאת המסך של פנגו", "רק פנגו, שום אפליקציה אחרת", false,
                    hint = "כתוב \"הגדרה מוגבלת\"? בפרטי האפליקציה לחץ על שלוש הנקודות.", hintAction = "פתח פרטי אפליקציה" to {}),
                SetupStep(Icons.Rounded.Bluetooth, "בחירת הרכב", "נבחר: MyCar", true),
                SetupStep(Icons.Rounded.LocationOn, "מיקום וזיהוי נסיעה", "מרחק מהחניה וזיהוי נסיעה", true),
                SetupStep(Icons.Rounded.BatteryChargingFull, "סוללה ללא הגבלות", "כדי לעבוד ברקע", true),
                SetupStep(Icons.Rounded.RestartAlt, "הפעלה אוטומטית", "הגדרה של שיאומי", false, confirm = {}),
                SetupStep(Icons.Rounded.ScreenLockPortrait, "התראה על מסך הנעילה", "מסך מלא כמו שעון מעורר", true),
                SetupStep(Icons.Rounded.PictureInPicture, "חלון צף מעל אפליקציות", "כדי שההתראה תקפוץ בחלון של האפליקציה. במסך שייפתח מפעילים את האפליקציה.", false),
            ), onTest = {}, onDone = {}
        )
    }

    @Test fun settings() = shot("06_settings", tall = true) {
        SettingsScreen(SettingsState(true, true, true, "MyCar", 300, 2, 5, "1.3", true), SettingsActions())
    }

    @Test fun learn() = shot("07_learn", tall = true) {
        LearnScreen(
            learn = true, a11yOn = true,
            captures = listOf(
                Capture("17:26:35", "active", listOf("סגור", "החניה\nהופעלה", "היא תסתיים אוטומטית ב-20:00", "00:02", "סיום")),
                Capture("17:26:30", "stopped", listOf("שרותי פנגו", "באיזו עיר חנית?", "בחרו אזור חניה", "חניתי", "הפעלת, חניה")),
            ),
            activeWords = "החניה הופעלה\nהחניה תסתיים", stopWords = "באיזו עיר חנית\nחניתי", a = LearnActions()
        )
    }

    /** The notification layouts, on a dark notification card like the phone's dark mode. */
    @Test fun notification() = shot("03_notification") {
        Column(Modifier.fillMaxSize().background(Color(0xFF1B2228)).padding(12.dp)) {
            for (layout in listOf(R.layout.notif_alert_big, R.layout.notif_alert_headsup, R.layout.notif_alert_small)) {
                Box(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF2B3238)).padding(16.dp)) {
                    AndroidView(factory = { ctx ->
                        val v = LayoutInflater.from(ctx).inflate(layout, FrameLayout(ctx), false)
                        v.findViewById<TextView>(R.id.title).text = "נראה שיצאת מהחניה"
                        v.findViewById<TextView>(R.id.text).text = "פנגו פעילה מ-17:26. הטלפון התחבר עכשיו לרכב."
                        v
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
