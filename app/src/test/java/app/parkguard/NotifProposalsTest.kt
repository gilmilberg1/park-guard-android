package app.parkguard

import android.view.LayoutInflater
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.parkguard.ui.Heebo
import app.parkguard.ui.ParkGuardTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Proposals for the floating (heads-up) alert, drawn the way they'd appear at the top of the
 * phone. The card frame and its top line ("Park Guard · now") belong to the phone; only what is
 * under that line is the app's. Option C is the app's own floating window, without the phone's card.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "iw-rIL-w360dp-h800dp-night-xhdpi")
class NotifProposalsTest {
    @get:Rule
    val compose = createComposeRule()

    private val title = "נראה שיצאת מהחניה"
    private val body = "פנגו פעילה מ-17:26. הטלפון התחבר עכשיו לרכב."

    private fun phoneTop(dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            ParkGuardTheme {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            if (dark) listOf(Color(0xFF1F2A44), Color(0xFF0E1320)) else listOf(Color(0xFFBFD7EA), Color(0xFFE9EEF3))
                        )
                    )
                ) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                            Text("17:42", color = if (dark) Color.White else Color(0xFF111111), fontSize = 13.sp, fontFamily = Heebo, fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.height(10.dp))
                        content()
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** The phone's own heads-up card (light or dark), with its top line, around [inner]. */
    @Composable
    private fun SystemCard(dark: Boolean, inner: @Composable () -> Unit) {
        val shape = RoundedCornerShape(26.dp)
        Column(
            Modifier.fillMaxWidth().shadow(10.dp, shape).clip(shape)
                .background(if (dark) Color(0xFF2A2D31) else Color(0xFFFFFFFF)).padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.brand_mark), null, Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)))
                Spacer(Modifier.width(6.dp))
                Text("Park Guard · עכשיו", color = if (dark) Color(0xFFB8BCC2) else Color(0xFF6B6F75), fontSize = 12.sp, fontFamily = Heebo)
            }
            Spacer(Modifier.height(8.dp))
            inner()
        }
    }

    @Composable
    private fun Xml(layout: Int, dark: Boolean, systemText: Boolean) {
        AndroidView(factory = { ctx ->
            val v = LayoutInflater.from(ctx).inflate(layout, FrameLayout(ctx), false)
            val ink = if (dark) 0xFFF1F3F5.toInt() else 0xFF15181C.toInt()
            val sub = if (dark) 0xFFB8BCC2.toInt() else 0xFF5F656C.toInt()
            v.findViewById<TextView>(R.id.title).apply { this.text = title; if (systemText) setTextColor(ink) }
            v.findViewById<TextView>(R.id.text).apply { this.text = body; if (systemText) setTextColor(sub) }
            if (systemText) {
                v.findViewById<TextView?>(R.id.btn_stopped)?.setTextColor(ink)
                v.findViewById<TextView?>(R.id.btn_parked)?.setTextColor(ink)
            }
            v
        }, modifier = Modifier.fillMaxWidth())
    }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("build/screenshots/notif_$name.png")

    @Test fun nowLight() { phoneTop(false) { SystemCard(false) { Xml(R.layout.notif_alert_headsup, false, true) } }; shot("now_light") }
    @Test fun nowDark() { phoneTop(true) { SystemCard(true) { Xml(R.layout.notif_alert_headsup, true, true) } }; shot("now_dark") }
    @Test fun aLight() { phoneTop(false) { SystemCard(false) { Xml(R.layout.nopt_a, false, true) } }; shot("a_light") }
    @Test fun aDark() { phoneTop(true) { SystemCard(true) { Xml(R.layout.nopt_a, true, true) } }; shot("a_dark") }
    @Test fun bLight() { phoneTop(false) { SystemCard(false) { Xml(R.layout.nopt_b, false, false) } }; shot("b_light") }
    @Test fun bDark() { phoneTop(true) { SystemCard(true) { Xml(R.layout.nopt_b, true, false) } }; shot("b_dark") }

    /** C: the app's own floating window (needs "display over other apps"); no phone card around it. */
    @Composable
    private fun Overlay() {
        val shape = RoundedCornerShape(26.dp)
        Column(
            Modifier.fillMaxWidth().shadow(16.dp, shape).clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF1C2427), Color(0xFF12181B)))).padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0x33FF5C5C)), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFFF5C5C)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color(0xFFE8EEF0), fontSize = 17.sp, fontFamily = Heebo, fontWeight = FontWeight.Bold)
                    Text("הטלפון התחבר עכשיו לרכב", color = Color(0xFF94A0A6), fontSize = 13.sp, fontFamily = Heebo)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("0:16", color = Color(0xFF5EEAD4), fontSize = 24.sp, fontFamily = Heebo, fontWeight = FontWeight.Light)
                    Text("מ-17:26", color = Color(0xFF94A0A6), fontSize = 11.sp, fontFamily = Heebo)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1.4f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF5EEAD4)), contentAlignment = Alignment.Center) {
                    Text("פתח את פנגו", color = Color(0xFF0C1012), fontSize = 15.sp, fontFamily = Heebo, fontWeight = FontWeight.Bold)
                }
                for (l in listOf("עצרתי", "עדיין חונה")) {
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF263035)), contentAlignment = Alignment.Center) {
                        Text(l, color = Color(0xFFE8EEF0), fontSize = 14.sp, fontFamily = Heebo, fontWeight = FontWeight.Medium)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp, 4.dp).clip(CircleShape).background(Color(0xFF3A4449)))
            }
        }
    }

    @Test fun cLight() { phoneTop(false) { Overlay() }; shot("c_light") }
    @Test fun cDark() { phoneTop(true) { Overlay() }; shot("c_dark") }
}
