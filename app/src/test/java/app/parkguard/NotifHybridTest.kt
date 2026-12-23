package app.parkguard

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.parkguard.ui.Heebo
import app.parkguard.ui.ParkGuardTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The hybrid floating alert (island + big timer), light and dark. Pictures only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "iw-rIL-w360dp-h800dp-night-xhdpi")
class NotifHybridTest {
    @get:Rule
    val compose = createComposeRule()

    private val Navy = Color(0xFF1B3A5C)
    private val Amber = Color(0xFFF2A541)
    private val Mint = Color(0xFF5EEAD4)
    private val Red = Color(0xFFFF5C5C)

    private fun t(size: Int, w: FontWeight = FontWeight.Normal, c: Color) =
        TextStyle(fontFamily = Heebo, fontSize = size.sp, fontWeight = w, color = c)

    private fun phone(dark: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            ParkGuardTheme {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.linearGradient(
                            if (dark) listOf(Color(0xFF232B3E), Color(0xFF0B0F18), Color(0xFF1A1426))
                            else listOf(Color(0xFFDCE9F5), Color(0xFFF6F1EA), Color(0xFFE4EEF4))
                        )
                    )
                ) {
                    Column(Modifier.fillMaxSize().padding(top = 420.dp, start = 28.dp, end = 28.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
                        repeat(3) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                repeat(4) { Box(Modifier.size(54.dp).clip(RoundedCornerShape(16.dp)).background(if (dark) Color(0x22FFFFFF) else Color(0x22000000))) }
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text("17:42", style = t(13, FontWeight.Medium, if (dark) Color.White else Color(0xFF111111)), modifier = Modifier.padding(horizontal = 8.dp))
                        Spacer(Modifier.height(10.dp))
                        content()
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/screenshots/notif3_hybrid_${if (dark) "dark" else "light"}.png")
    }

    @Composable
    private fun Hybrid(dark: Boolean) {
        val shape = RoundedCornerShape(36.dp)
        val bg = if (dark) Color(0xFF050608) else Color(0xFFFFFFFF)
        val ink = if (dark) Color.White else Color(0xFF14243B)
        val sub = if (dark) Color(0xFF8FA0AA) else Color(0xFF5E6B7A)
        val timer = if (dark) Mint else Navy
        val track = if (dark) Color(0xFF16191D) else Color(0xFFEEF3F8)
        val knob = if (dark) listOf(Mint, Color(0xFF2BC4AE)) else listOf(Color(0xFF2F6E9E), Navy)
        val knobInk = if (dark) Color(0xFF051413) else Color.White
        Column(
            Modifier.fillMaxWidth().shadow(if (dark) 24.dp else 18.dp, shape, spotColor = if (dark) Color.Black else Color(0xFF1B3A5C))
                .clip(shape).background(bg)
                .border(1.dp, if (dark) Color(0x22FFFFFF) else Color(0x1A1B3A5C), shape)
                .drawBehind {
                    drawCircle(Brush.radialGradient(listOf(Red.copy(alpha = if (dark) 0.28f else 0.14f), Color.Transparent),
                        center = Offset(size.width - 46.dp.toPx(), 44.dp.toPx()), radius = 120.dp.toPx()))
                    drawCircle(Brush.radialGradient(listOf((if (dark) Mint else Color(0xFF6EACC5)).copy(alpha = if (dark) 0.16f else 0.22f), Color.Transparent),
                        center = Offset(70.dp.toPx(), 50.dp.toPx()), radius = 130.dp.toPx()))
                }
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(54.dp)) {
                        drawCircle(Red.copy(alpha = 0.16f), size.minDimension / 2)
                        drawCircle(Red.copy(alpha = 0.32f), size.minDimension / 2 - 7.dp.toPx())
                        drawCircle(Red, size.minDimension / 2 - 13.dp.toPx())
                    }
                    Icon(Icons.Rounded.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("פנגו עדיין דולקת", style = t(18, FontWeight.Bold, ink), maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bluetooth, null, tint = sub, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("נסעת · התחברת לרכב", style = t(12, c = sub), maxLines = 1)
                    }
                }
                Text("0:16", style = t(46, FontWeight.Light, timer))
            }
            Spacer(Modifier.height(8.dp))
            // Option 3's paid-time bar, in one short line.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("משלם מ-17:26", style = t(12, FontWeight.Medium, sub))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(track)) {
                    Box(Modifier.fillMaxWidth(0.18f).height(5.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFF7B955), Color(0xFFEE8A3C)))))
                }
                Spacer(Modifier.width(10.dp))
                Text("עד 19:00", style = t(12, FontWeight.Medium, sub))
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp)).background(track)) {
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Transparent, (if (dark) Mint else Navy).copy(alpha = 0.08f)))))
                Box(Modifier.align(Alignment.CenterStart).padding(5.dp).size(48.dp).clip(CircleShape)
                    .background(Brush.linearGradient(knob)), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = knobInk, modifier = Modifier.size(24.dp))
                }
                Text("החלק לפתיחת פנגו", style = t(15, FontWeight.Medium, if (dark) Color(0xFFDDE6EA) else Navy), modifier = Modifier.align(Alignment.Center))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("כבר עצרתי", style = t(14, FontWeight.Medium, sub))
                Text("·", style = t(14, c = sub))
                Text("אני עדיין חונה", style = t(14, FontWeight.Medium, sub))
            }
        }
    }

    @Test fun hybridLight() = phone(false) { Hybrid(false) }
    @Test fun hybridDark() = phone(true) { Hybrid(true) }
}
