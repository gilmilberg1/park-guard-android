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
import app.parkguard.ui.PaperPalette
import app.parkguard.ui.IcePalette
import app.parkguard.ui.MonoPalette
import app.parkguard.ui.IdleStyle
import app.parkguard.ui.SettingsActions
import app.parkguard.ui.SettingsScreen
import app.parkguard.ui.SettingsState
import app.parkguard.ui.SetupScreen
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

    // Idle-screen proposals (dark)
    @Test fun idleSimple() = shot("10_idle_simple") { MainScreen(idleState, MainActions(), IdleStyle.Simple) }
    @Test fun idleDashboard() = shot("11_idle_dashboard") { MainScreen(idleState, MainActions(), IdleStyle.Dashboard) }
    @Test fun idleCar() = shot("12_idle_car") { MainScreen(idleState, MainActions(), IdleStyle.CarHero) }
    @Test fun idleWeek() = shot("13_idle_week") { MainScreen(idleState, MainActions(), IdleStyle.Week) }

    // Light-look proposals
    private val lights = listOf("paper" to PaperPalette, "ice" to IcePalette, "mono" to MonoPalette)
    private fun settingsState(mode: String) = SettingsState(true, true, true, "MyCar", 300, 2, 5, "1.4", true, themeMode = mode)

    @Test fun lightPaperActive() = shot("20_paper_active", palette = PaperPalette) { MainScreen(active, MainActions()) }
    @Test fun lightPaperIdle() = shot("21_paper_idle", palette = PaperPalette) { MainScreen(idleState, MainActions(), IdleStyle.Dashboard) }
    @Test fun lightPaperSettings() = shot("22_paper_settings", palette = PaperPalette) { SettingsScreen(settingsState("light"), SettingsActions()) }
    @Test fun lightIceActive() = shot("30_ice_active", palette = IcePalette) { MainScreen(active, MainActions()) }
    @Test fun lightIceIdle() = shot("31_ice_idle", palette = IcePalette) { MainScreen(idleState, MainActions(), IdleStyle.Dashboard) }
    @Test fun lightIceSettings() = shot("32_ice_settings", palette = IcePalette) { SettingsScreen(settingsState("light"), SettingsActions()) }
    @Test fun lightMonoActive() = shot("40_mono_active", palette = MonoPalette) { MainScreen(active, MainActions()) }
    @Test fun lightMonoIdle() = shot("41_mono_idle", palette = MonoPalette) { MainScreen(idleState, MainActions(), IdleStyle.Dashboard) }
    @Test fun lightMonoSettings() = shot("42_mono_settings", palette = MonoPalette) { SettingsScreen(settingsState("light"), SettingsActions()) }
    @Test fun darkSettingsTheme() = shot("50_dark_settings") { SettingsScreen(settingsState("dark"), SettingsActions()) }

    @Test fun mainActive() = shot("01_main_active") { MainScreen(active, MainActions()) }
    @Test fun mainActiveFull() = shot("01b_main_active_full", tall = true) { MainScreen(active, MainActions()) }
    @Test fun mainAlerting() = shot("01c_main_alerting") {
        MainScreen(active.copy(alerting = true, alertReason = "הטלפון התחבר עכשיו לרכב."), MainActions())
    }
    @Test fun mainIdle() = shot("02_main_idle") { MainScreen(idleState, MainActions(), IdleStyle.Simple) }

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
