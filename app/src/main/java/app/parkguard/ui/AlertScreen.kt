package app.parkguard.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class AlertState(
    val clock: String,
    val since: String,
    val endTime: String?,
    val reason: String,
    val repeatMinutes: Int,
    val test: Boolean = false,
    /** The parking hasn't started yet: the thing to do is cancel it. [since] is then its start time. */
    val scheduled: Boolean = false,
    /** Screenshots can't animate; they pass a fixed phase. */
    val fixedPhase: Float? = null,
)

class AlertActions(val openPango: () -> Unit = {}, val stopped: () -> Unit = {}, val stillParked: () -> Unit = {})

/** Full-screen alert over the lock screen, like an alarm clock. */
@Composable
fun AlertScreen(s: AlertState, a: AlertActions) {
    // The alarm screen is always dark, whatever the app's look: it shows on a sleeping phone.
    androidx.compose.runtime.CompositionLocalProvider(LocalPg provides DarkPalette) { AlertContent(s, a) }
}

@Composable
private fun AlertContent(s: AlertState, a: AlertActions) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF08080A)).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 24.dp).padding(top = 20.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(s.clock, style = MaterialTheme.typography.titleLarge, color = Pg.Sub)
        if (s.test) {
            Chip("בדיקה בלבד", Pg.AmberDim, Pg.Amber, dot = false)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Pulse(s.fixedPhase, if (s.scheduled) Pg.Amber else Pg.Red)
            Box(Modifier.size(124.dp).clip(CircleShape).background(if (s.scheduled) Pg.Amber else Pg.Red), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = Pg.OnAccent, modifier = Modifier.size(64.dp))
            }
        }
        Text("יצאת מהחניה?", style = MaterialTheme.typography.headlineLarge.copy(fontSize = MaterialTheme.typography.headlineLarge.fontSize * 1.2f),
            color = Pg.Ink, textAlign = TextAlign.Center)
        Text(if (s.scheduled) "אפשר לבטל בפנגו לפני שמתחילים לשלם" else "החניה בפנגו עדיין פעילה", style = MaterialTheme.typography.titleMedium, color = Pg.Sub,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        Text(
            if (s.scheduled) "החניה מתוזמנת ל-${s.since}" + (s.endTime?.let { " עד $it" } ?: "")
            else "מ-${s.since}" + (s.endTime?.let { " · פנגו תסיים לבד ב-$it" } ?: ""),
            style = MaterialTheme.typography.bodyLarge, color = Pg.Sub, textAlign = TextAlign.Center
        )
        if (s.reason.isNotEmpty()) {
            Text(s.reason, style = MaterialTheme.typography.bodyLarge, color = Pg.Sub, textAlign = TextAlign.Center)
        }
        Gap(36.dp)
        PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, color = if (s.scheduled) Pg.Amber else Pg.Red, height = 64.dp, onClick = a.openPango)
        Gap(12.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton(if (s.scheduled) "ביטלתי" else "עצרתי", Modifier.weight(1f), filled = true, onClick = a.stopped)
            SecondaryButton("עדיין חונה", Modifier.weight(1f), filled = true, onClick = a.stillParked)
        }
        Footnote(if (s.test) "זו רק בדיקה. שום דבר לא משתנה בחניה." else "אם לא תבחר, אזכיר שוב בעוד ${s.repeatMinutes} דקות")
    }
}

@Composable
private fun Pulse(fixed: Float?, red: Color) {
    val phase = if (fixed != null) fixed else {
        val t = rememberInfiniteTransition(label = "pulse")
        val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p")
        p
    }
    Canvas(Modifier.size(300.dp)) {
        val maxR = size.minDimension / 2
        val minR = 62.dp.toPx()
        for (i in 0 until 3) {
            val p = (phase + i / 3f) % 1f
            drawCircle(red.copy(alpha = (1f - p) * 0.7f), radius = minR + (maxR - minR) * p, style = Stroke(3.dp.toPx()))
        }
    }
}
