package app.parkguard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.parkguard.ui.FloatActions
import app.parkguard.ui.FloatModel
import app.parkguard.ui.FloatingCard
import app.parkguard.ui.Heebo
import app.parkguard.ui.ParkGuardTheme
import app.parkguard.ui.floatTimer
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The app's own floating alert (1.8), as it sits at the top of the phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "iw-rIL-w360dp-h800dp-night-xhdpi")
class FloatingCardTest {
    @get:Rule
    val compose = createComposeRule()

    init { java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Jerusalem")) }
    private val now = 1_798_040_520_000L // Dec 23, 17:42 in Israel
    private val start = now - 16 * 60_000L
    private val leave = FloatModel(end = false, test = false, reason = "הטלפון התחבר עכשיו לרכב.", startTime = start, endTime = start + 94 * 60_000L)
    private val end = FloatModel(end = true, test = false, reason = "", startTime = now - 79 * 60_000L, endTime = now + 15 * 60_000L)

    private fun phone(dark: Boolean, name: String, time: String = "17:42", content: @Composable () -> Unit) {
        compose.setContent {
            ParkGuardTheme {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(
                    if (dark) listOf(Color(0xFF232B3E), Color(0xFF0B0F18), Color(0xFF1A1426))
                    else listOf(Color(0xFFDCE9F5), Color(0xFFF6F1EA), Color(0xFFE4EEF4))))) {
                    Column(Modifier.fillMaxSize().padding(top = 420.dp, start = 28.dp, end = 28.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
                        repeat(3) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                repeat(4) { Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(if (dark) Color(0x22FFFFFF) else Color(0x22000000))) }
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp)) {
                        Text(time, style = TextStyle(fontFamily = Heebo, fontSize = 13.sp, color = if (dark) Color.White else Color(0xFF111111)),
                            modifier = Modifier.padding(horizontal = 8.dp))
                        Spacer(Modifier.height(10.dp))
                        content()
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/90_float_${name}_${if (dark) "dark" else "light"}.png")
    }

    @Test fun leaveLight() = phone(false, "leave") { FloatingCard(leave, false, FloatActions(), live = false, now = now) }
    @Test fun leaveDark() = phone(true, "leave") { FloatingCard(leave, true, FloatActions(), live = false, now = now) }
    @Test fun endLight() = phone(false, "end") { FloatingCard(end, false, FloatActions(), live = false, now = now) }
    @Test fun endDark() = phone(true, "end") { FloatingCard(end, true, FloatActions(), live = false, now = now) }

    // Left at 22:10, before the parking that starts at 08:00 the next morning.
    private val night = now + 268 * 60_000L
    private val before = leave.copy(scheduled = true, startTime = night + 590 * 60_000L, endTime = night + 710 * 60_000L)
    @Test fun scheduledLight() = phone(false, "scheduled", "22:10") { FloatingCard(before, false, FloatActions(), live = false, now = night) }
    @Test fun scheduledDark() = phone(true, "scheduled", "22:10") { FloatingCard(before, true, FloatActions(), live = false, now = night) }
    // The same parking at 08:00, begun without the car.
    @Test fun beganWithoutYou() = phone(true, "began", "08:00") {
        FloatingCard(before.copy(scheduled = false, reason = "החניה התחילה, ונראה שכבר נסעת."), true, FloatActions(), live = false, now = before.startTime + 5_000L)
    }

    @Test fun reminderNoEnd() = phone(true, "reminder") {
        FloatingCard(leave.copy(endTime = 0L, reason = "התרחקת יותר מ-300 מטר מהחניה.", reminder = "תזכורת 2 מתוך 5"), true, FloatActions(), live = false, now = now)
    }
    @Test fun testMode() = phone(false, "test") { FloatingCard(leave.copy(test = true), false, FloatActions(), live = false, now = now) }

    /** The way in: frames of the card gliding down from the top. */
    @Test fun slideInFrames() {
        compose.mainClock.autoAdvance = false
        phoneFrames(false)
    }

    @Test fun slideInFramesDark() {
        compose.mainClock.autoAdvance = false
        phoneFrames(true)
    }

    private fun phoneFrames(dark: Boolean) {
        compose.setContent {
            ParkGuardTheme {
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(
                    if (dark) listOf(Color(0xFF232B3E), Color(0xFF0B0F18), Color(0xFF1A1426))
                    else listOf(Color(0xFFDCE9F5), Color(0xFFF6F1EA), Color(0xFFE4EEF4))))) {
                    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 32.dp)) {
                        FloatingCard(leave, dark, FloatActions(), live = false, now = now, animateIn = true)
                    }
                    // The status bar, drawn on top, as on the phone.
                    Box(Modifier.fillMaxWidth().height(24.dp).background(if (dark) Color(0xFF0B0F18) else Color(0xFFDCE9F5))) {
                        Text("17:42", style = TextStyle(fontFamily = Heebo, fontSize = 13.sp, color = if (dark) Color.White else Color(0xFF111111)),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 3.dp))
                    }
                }
            }
        }
        var t = 0L
        for (step in listOf(0L, 60L, 120L, 180L, 240L, 300L, 380L, 480L, 600L, 800L)) {
            compose.mainClock.advanceTimeBy(step - t)
            t = step
            compose.onRoot().captureRoboImage("build/screenshots/92_slide_${if (dark) "dark" else "light"}_${"%03d".format(step)}.png")
        }
    }

    @Test fun timers() {
        assertEquals("0:16", floatTimer(leave, now))
        assertEquals("08:00", floatTimer(before, night))
        assertEquals("15:00", floatTimer(end, now))
        assertEquals("1:05", floatTimer(end, end.endTime - 65 * 60_000L))
    }

    /** Sliding the knob all the way opens Pango; a short slide does not. */
    @Test fun slideOpensPango() {
        var opened = 0
        compose.setContent {
            ParkGuardTheme { Box(Modifier.padding(10.dp)) { FloatingCard(leave, true, FloatActions(openPango = { opened++ }), live = false, now = now) } }
        }
        compose.onNodeWithTag("slideKnob").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 60f, durationMillis = 300) }
        compose.waitForIdle()
        assertEquals(0, opened)
        compose.onNodeWithTag("slideKnob").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 2000f, durationMillis = 400) }
        compose.waitForIdle()
        assertTrue(opened == 1)
        compose.onRoot().captureRoboImage("build/screenshots/91_float_after_slide.png")
    }
}
