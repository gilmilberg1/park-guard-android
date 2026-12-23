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

/** Bolder proposals for the floating alert, all as the app's own floating window. Pictures only. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "iw-rIL-w360dp-h800dp-night-xhdpi")
class NotifProposals2Test {
    @get:Rule
    val compose = createComposeRule()

    private val Navy = Color(0xFF1B3A5C)
    private val Ice = Color(0xFF6EACC5)
    private val Amber = Color(0xFFF2A541)
    private val Mint = Color(0xFF5EEAD4)
    private val Red = Color(0xFFFF5C5C)

    private fun t(size: Int, w: FontWeight = FontWeight.Normal, c: Color = Color.White) =
        TextStyle(fontFamily = Heebo, fontSize = size.sp, fontWeight = w, color = c)

    private fun phone(dark: Boolean, name: String, content: @Composable () -> Unit) {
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
                    // A faint app grid behind, so it reads as the phone's home screen.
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
        compose.onRoot().captureRoboImage("build/screenshots/notif2_${name}_${if (dark) "dark" else "light"}.png")
    }

    private fun mapImage(): ImageBitmap? {
        val f = java.io.File("build/mapshots/bright_active.png")
        if (!f.exists()) return null
        val b = BitmapFactory.decodeFile(f.path)
        // The pin sits at (360, 437) in that picture; keep a band around it.
        return android.graphics.Bitmap.createBitmap(b, 0, 437 - 190, 720, 380).asImageBitmap()
    }

    private val night = run {
        val invert = ColorMatrix(floatArrayOf(-1f, 0f, 0f, 0f, 255f, 0f, -1f, 0f, 0f, 255f, 0f, 0f, -1f, 0f, 255f, 0f, 0f, 0f, 1f, 0f))
        val hue = ColorMatrix(floatArrayOf(-0.574f, 1.43f, 0.144f, 0f, 0f, 0.426f, 0.43f, 0.144f, 0f, 0f, 0.426f, 1.43f, -0.856f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))
        val dim = ColorMatrix().apply { setToScale(0.8f, 0.85f, 0.95f, 1f) }
        hue.timesAssign(invert)
        dim.timesAssign(hue)
        dim
    }

    // ------------------------------------------------------------------ 1. map card

    @Composable
    private fun MapCard(dark: Boolean) {
        val shape = RoundedCornerShape(30.dp)
        val body = if (dark) Color(0xFF0F1A28) else Color.White
        val ink = if (dark) Color(0xFFEEF3F7) else Color(0xFF14243B)
        val sub = if (dark) Color(0xFF9FB0C2) else Color(0xFF5A6676)
        val img = mapImage()
        Column(
            Modifier.fillMaxWidth().shadow(22.dp, shape).clip(shape).background(body)
                .border(1.5.dp, Brush.linearGradient(listOf(Navy, Ice, Amber)), shape)
        ) {
            Box(Modifier.fillMaxWidth().height(176.dp)) {
                if (img != null) Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    colorFilter = if (dark) ColorFilter.colorMatrix(night) else null)
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2, size.height / 2 + 14.dp.toPx())
                    drawCircle(Ice.copy(alpha = 0.16f), 74.dp.toPx(), c)
                    drawCircle(Ice, 74.dp.toPx(), c, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density))))
                    // You, already outside the circle.
                    val you = c + Offset(-118.dp.toPx(), 26.dp.toPx())
                    drawCircle(Color(0xFF2B86BE).copy(alpha = 0.25f), 15.dp.toPx(), you)
                    drawCircle(Color.White, 8.dp.toPx(), you)
                    drawCircle(Color(0xFF2B86BE), 6.dp.toPx(), you)
                    // A dotted trail from the car to you.
                    drawLine(Color(0xFF2B86BE), c, you, 3.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 7f * density)))
                    // The pin.
                    val head = c - Offset(0f, 26.dp.toPx())
                    drawCircle(Color(0x33000000), 5.dp.toPx(), c + Offset(0f, 2.dp.toPx()))
                    drawCircle(Amber, 16.dp.toPx(), head)
                    drawCircle(Color.White, 10.dp.toPx(), head)
                    drawLine(Amber, head + Offset(0f, 12.dp.toPx()), c, 6.dp.toPx(), cap = StrokeCap.Round)
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to body)))
                Row(Modifier.padding(12.dp).clip(RoundedCornerShape(50)).background(Color(0xCC0F1A28)).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Red))
                    Spacer(Modifier.width(6.dp))
                    Text("230 מ' מהרכב", style = t(13, FontWeight.Bold))
                }
            }
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("יצאת מהחניה?", style = t(24, FontWeight.ExtraBold, ink))
                        Text("פנגו עדיין פעילה · הטלפון התחבר לרכב", style = t(13, c = sub))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("0:16", style = t(30, FontWeight.Light, if (dark) Mint else Navy))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(27.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFF7B955), Color(0xFFEE8A3C)))),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = Color(0xFF1B1206), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("עצור בפנגו", style = t(17, FontWeight.ExtraBold, Color(0xFF1B1206)))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (l in listOf("כבר עצרתי", "אני עדיין חונה")) {
                        Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(21.dp)).background(if (dark) Color(0xFF1C2A3B) else Color(0xFFEFF3F7)),
                            contentAlignment = Alignment.Center) { Text(l, style = t(14, FontWeight.Medium, ink)) }
                    }
                }
            }
        }
    }

    @Test fun mapLight() = phone(false, "map") { MapCard(false) }
    @Test fun mapDark() = phone(true, "map") { MapCard(true) }

    // ------------------------------------------------------------------ 2. the black island, slide to open

    @Composable
    private fun Island() {
        val shape = RoundedCornerShape(38.dp)
        Column(
            Modifier.fillMaxWidth().shadow(24.dp, shape).clip(shape).background(Color(0xFF050608))
                .drawBehind {
                    drawCircle(Brush.radialGradient(listOf(Red.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width - 50.dp.toPx(), 46.dp.toPx()), radius = 120.dp.toPx()))
                    drawCircle(Brush.radialGradient(listOf(Mint.copy(alpha = 0.16f), Color.Transparent), center = Offset(60.dp.toPx(), 40.dp.toPx()), radius = 110.dp.toPx()))
                }
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(56.dp)) {
                        drawCircle(Red.copy(alpha = 0.18f), size.minDimension / 2)
                        drawCircle(Red.copy(alpha = 0.35f), size.minDimension / 2 - 7.dp.toPx())
                        drawCircle(Red, size.minDimension / 2 - 13.dp.toPx())
                    }
                    Icon(Icons.Rounded.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("נסעת, ופנגו עדיין דולקת", style = t(17, FontWeight.Bold))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Bluetooth, null, tint = Color(0xFF8FA0AA), modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("התחברת לרכב לפני רגע", style = t(12, c = Color(0xFF8FA0AA)))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("0:16", style = t(32, FontWeight.Light, Mint))
                    Text("שעות חניה", style = t(10, c = Color(0xFF8FA0AA)))
                }
            }
            Spacer(Modifier.height(14.dp))
            // Slide to open Pango.
            Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp)).background(Color(0xFF16191D))) {
                Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Mint.copy(alpha = 0.10f)))))
                Box(Modifier.align(Alignment.CenterStart).padding(5.dp).size(48.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Mint, Color(0xFF2BC4AE)))), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color(0xFF051413), modifier = Modifier.size(24.dp))
                }
                Text("החלק לפתיחת פנגו", style = t(15, FontWeight.Medium, Color(0xFFDDE6EA)), modifier = Modifier.align(Alignment.Center))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("כבר עצרתי", style = t(14, FontWeight.Medium, Color(0xFFB8C4CA)))
                Text("·", style = t(14, c = Color(0xFF5A646A)))
                Text("אני עדיין חונה", style = t(14, FontWeight.Medium, Color(0xFFB8C4CA)))
            }
        }
    }

    @Test fun islandLight() = phone(false, "island") { Island() }
    @Test fun islandDark() = phone(true, "island") { Island() }

    // ------------------------------------------------------------------ 3. brand glass

    @Composable
    private fun BrandGlass(dark: Boolean) {
        val shape = RoundedCornerShape(32.dp)
        val bg = if (dark) listOf(Color(0xFF13294A), Navy, Color(0xFF2F6E9E)) else listOf(Color(0xFF2B5C8A), Color(0xFF4D8EBD), Color(0xFF8CC3DD))
        Column(
            Modifier.fillMaxWidth().shadow(26.dp, shape).clip(shape).background(Brush.linearGradient(bg))
                .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
                .drawBehind {
                    // Glass shine across the top.
                    drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.45f to Color.Transparent), size = Size(size.width, size.height * 0.5f))
                    drawCircle(Amber.copy(alpha = 0.22f), 90.dp.toPx(), Offset(size.width - 40.dp.toPx(), size.height + 10.dp.toPx()))
                }
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(84.dp)) {
                        for (k in 0..2) drawCircle(Color.White.copy(alpha = 0.10f + 0.06f * k), size.minDimension / 2 - k * 9.dp.toPx(), style = Stroke(1.5.dp.toPx()))
                    }
                    Image(painterResource(R.drawable.brand_mark), null, Modifier.size(52.dp).shadow(12.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("פנגו עדיין פעילה!", style = t(22, FontWeight.ExtraBold))
                    Text("נראה שיצאת מהחניה. הטלפון התחבר לרכב.", style = t(13, c = Color.White.copy(alpha = 0.8f)))
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("0:16", style = t(64, FontWeight.Light), modifier = Modifier.offset(y = 6.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text("משלם מ-17:26", style = t(13, FontWeight.Medium, Color.White.copy(alpha = 0.85f)))
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.width(150.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f))) {
                        Box(Modifier.width(26.dp).height(6.dp).clip(CircleShape).background(Amber))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(54.dp).shadow(10.dp, RoundedCornerShape(27.dp)).clip(RoundedCornerShape(27.dp)).background(Color.White),
                contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(Amber))
                    Spacer(Modifier.width(8.dp))
                    Text("פתח את פנגו ועצור", style = t(17, FontWeight.ExtraBold, Navy))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (l in listOf("כבר עצרתי", "אני עדיין חונה")) {
                    Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center) { Text(l, style = t(14, FontWeight.Medium)) }
                }
            }
        }
    }

    @Test fun brandLight() = phone(false, "brand") { BrandGlass(false) }
    @Test fun brandDark() = phone(true, "brand") { BrandGlass(true) }
}
