package app.parkguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class HistoryItem(val day: String, val range: String, val how: String)

/** Everything the main screen shows, read from the app's state. */
data class MainState(
    val active: Boolean,
    /** Pango will start the parking by itself at [startTime]; nothing is paid yet. */
    val scheduled: Boolean = false,
    /** "מחר", "היום" or "ביום ראשון": the day a scheduled parking starts. */
    val startDay: String = "",
    /** When the car was left here. */
    val sinceTime: String = "",
    /** "בעוד 11:22 שעות", until a scheduled parking starts. */
    val waitText: String = "",
    val alerting: Boolean = false,
    val alertReason: String = "",
    val elapsed: String = "0:00",
    val startTime: String = "",
    val endTime: String? = null,
    /** The end time was typed by the user, not read from Pango. */
    val endManual: Boolean = false,
    val fraction: Float = 0f,
    val fromPango: Boolean = true,
    val btValue: String = "",
    val btOn: Boolean = false,
    val driveValue: String = "",
    val driveOn: Boolean = false,
    val distValue: String = "",
    val distOn: Boolean = false,
    val carName: String? = null,
    val carConnected: Boolean = false,
    val history: List<HistoryItem> = emptyList(),
    val missingSetup: Int = 0,
    // For the richer idle screen
    val greeting: String = "",
    val a11yOn: Boolean = true,
    val btReady: Boolean = true,
    val locReady: Boolean = true,
    val weekCount: Int = 0,
    val weekAlerts: Int = 0,
    val weekTime: String = "0:00",
    /** Parking hours per day, Sunday first, scaled 0..1. */
    val weekBars: List<Float> = List(7) { 0f },
    val todayIndex: Int = 0,
    /** Where the parking started, if known. */
    val pin: GeoPoint? = null,
    /** Where the phone is now, if known. */
    val here: GeoPoint? = null,
    /** The distance alert, in meters. */
    val radiusM: Int = 300,
) {
    /** The car is parked and watched, whether or not Pango is charging yet. */
    val parked get() = active || scheduled
}

/** "בעוד 11:22 שעות", "בעוד 35 דקות", "בעוד דקה". */
fun waitText(ms: Long): String {
    val min = ((ms + 59_999L) / 60_000L).coerceAtLeast(1L)
    return when {
        min == 1L -> "בעוד דקה"
        min < 60L -> "בעוד $min דקות"
        else -> "בעוד %d:%02d שעות".format(min / 60, min % 60)
    }
}

class MainActions(
    val openPango: () -> Unit = {},
    val stopped: () -> Unit = {},
    val startManual: () -> Unit = {},
    val settings: () -> Unit = {},
    val pickCar: () -> Unit = {},
    val setup: () -> Unit = {},
    val testAlert: () -> Unit = {},
    val learn: () -> Unit = {},
    /** Lets the user type the end time when Pango didn't show one. */
    val setEnd: () -> Unit = {},
)

/** The main screen: the map of where you parked, with everything else on a sheet over it. */
@Composable
fun MainScreen(s: MainState, a: MainActions, status: StatusStyle = StatusStyle.Ring) = MapMain(s, a, status)

@Composable
internal fun SetupBanner(s: MainState, a: MainActions) {
    if (s.missingSetup <= 0) return
    Gap(14.dp)
    Panel(bg = Pg.AmberDim, padding = 14.dp) {
        ListRow(title = "חסרות ${s.missingSetup} הגדרות", subtitle = "בלעדיהן הזיהוי או ההתראה לא יעבדו", titleColor = Pg.Amber, onClick = a.setup) {
            TextButton(onClick = a.setup) { Text("להשלמה", style = MaterialTheme.typography.titleSmall, color = Pg.Amber) }
        }
    }
}

@Composable
internal fun CarSection(s: MainState, a: MainActions) {
    SectionTitle("הרכב שלי")
    Panel(padding = 14.dp) {
        ListRow(
            icon = Icons.Rounded.DirectionsCar,
            iconTint = Pg.Accent,
            title = s.carName ?: "לא נבחר רכב",
            oneLine = true,
            subtitle = when {
                s.carName == null -> "בינתיים אזהה מכשיר רכב לבד"
                s.carConnected -> "מחובר עכשיו בבלוטות'"
                else -> "לחץ כדי לשנות שם או רכב"
            },
            onClick = a.pickCar
        ) {
            TextButton(onClick = a.pickCar) {
                Text(if (s.carName != null) "שנה" else "בחר", style = MaterialTheme.typography.titleSmall, color = Pg.Accent)
            }
        }
    }
}

@Composable
internal fun History(s: MainState) {
    if (s.history.isEmpty()) return
    SectionTitle("חניות אחרונות")
    Panel(padding = 16.dp) {
        s.history.forEachIndexed { i, h ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Pg.Highlight))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(h.day, style = MaterialTheme.typography.titleSmall, color = Pg.Ink)
                    Text(h.how, style = MaterialTheme.typography.bodySmall, color = Pg.Sub)
                }
                Text(h.range, style = MaterialTheme.typography.bodyMedium, color = Pg.Sub)
            }
            if (i < s.history.size - 1) Divider()
        }
    }
}

@Composable
internal fun ReadyChip(icon: ImageVector, label: String, ok: Boolean) {
    val fg = if (ok) Pg.Highlight else Pg.Amber
    Row(
        Modifier.clip(RoundedCornerShape(14.dp)).background(if (ok) Pg.HighlightDim else Pg.AmberDim).padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}


@Composable
internal fun WeekChart(bars: List<Float>, today: Int, base: Color = Pg.Surface2) {
    val p = Pg
    val days = listOf("א", "ב", "ג", "ד", "ה", "ו", "ש")
    Column {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val n = 7
            val slot = size.width / n
            val bw = slot * 0.42f
            for (i in 0 until n) {
                // Right to left: Sunday is at the right edge.
                val cx = size.width - slot * i - slot / 2
                val h = maxOf(size.height * bars.getOrElse(i) { 0f }, 6.dp.toPx())
                drawRoundRect(
                    if (i == today) p.Highlight else base,
                    topLeft = Offset(cx - bw / 2, size.height - h), size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 2, bw / 2)
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            days.forEachIndexed { i, d ->
                Text(d, style = MaterialTheme.typography.labelMedium, color = if (i == today) p.Highlight else p.Sub,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

