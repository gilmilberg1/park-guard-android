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

/** How the main screen looks when no parking is running. Proposals for gil to choose from. */
enum class IdleStyle { Simple, Dashboard, CarHero, Week }

/** Everything the main screen shows, read from the app's state. */
data class MainState(
    val active: Boolean,
    val alerting: Boolean = false,
    val alertReason: String = "",
    val elapsed: String = "0:00",
    val startTime: String = "",
    val endTime: String? = null,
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
)

class MainActions(
    val openPango: () -> Unit = {},
    val stopped: () -> Unit = {},
    val startManual: () -> Unit = {},
    val settings: () -> Unit = {},
    val pickCar: () -> Unit = {},
    val setup: () -> Unit = {},
    val testAlert: () -> Unit = {},
    val learn: () -> Unit = {},
)

@Composable
fun MainScreen(s: MainState, a: MainActions, idle: IdleStyle = IdleStyle.Week) {
    if (Pg.look != Look.Classic) {
        ConceptMain(s, a)
        return
    }
    Column(
        Modifier.fillMaxSize().background(Pg.Bg).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(PagePadding).padding(bottom = 24.dp)
    ) {
        TopBar("Park Guard", onSettings = a.settings)
        if (s.active) Active(s, a) else when (idle) {
            IdleStyle.Simple -> IdleSimple(a)
            IdleStyle.Dashboard -> IdleDashboard(s, a)
            IdleStyle.CarHero -> IdleCarHero(s, a)
            IdleStyle.Week -> IdleWeek(s, a)
        }
        if (s.active || idle != IdleStyle.CarHero) CarSection(s, a)
        History(s)
        SetupBanner(s, a)
    }
}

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
            subtitle = when {
                s.carName == null -> "בינתיים אזהה מכשיר רכב לבד"
                s.carConnected -> "מחובר עכשיו בבלוטות'"
                else -> "בלוטות' של הרכב"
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

/** A soft glow behind the big numbers, in the dark look. */
@Composable
private fun Glow(content: @Composable () -> Unit) {
    val p = Pg
    val m = if (p.glow) Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).drawBehind {
        drawRect(
            Brush.radialGradient(
                listOf(p.Highlight.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.72f, size.height * 0.5f), radius = size.width * 0.75f
            )
        )
    } else Modifier.fillMaxWidth()
    Box(m) { content() }
}

@Composable
private fun Active(s: MainState, a: MainActions) {
    if (s.alerting) {
        Gap(6.dp)
        Panel(bg = Pg.RedDim, padding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, null, tint = Pg.Red, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("נראה שיצאת מהחניה", style = MaterialTheme.typography.titleMedium, color = Pg.Red)
                    if (s.alertReason.isNotEmpty()) Text(s.alertReason, style = MaterialTheme.typography.bodyMedium, color = Pg.Ink)
                }
            }
        }
    }
    Gap(18.dp)
    Glow {
        Column {
            Chip("חניה פעילה")
            Text(s.elapsed, style = MaterialTheme.typography.displayLarge, color = Pg.Timer, modifier = Modifier.padding(top = 8.dp))
            Text(
                "התחילה ב-${s.startTime} · " + if (s.fromPango) "זוהתה לבד מפנגו" else "סימנת ידנית",
                style = MaterialTheme.typography.bodyLarge, color = Pg.Ink
            )
        }
    }
    Gap(22.dp)
    Timeline(s.fraction)
    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(s.startTime, style = MaterialTheme.typography.bodySmall, color = Pg.Sub, modifier = Modifier.weight(1f))
        Text(s.endTime?.let { "פנגו תסיים לבד ב-$it" } ?: "שעת הסיום לא ידועה", style = MaterialTheme.typography.bodySmall, color = Pg.Sub)
    }
    Gap(28.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        StatusRing(Icons.Rounded.Bluetooth, "רכב", s.btValue, s.btOn, Modifier.weight(1f))
        StatusRing(Icons.Rounded.Speed, "נסיעה", s.driveValue, s.driveOn, Modifier.weight(1f))
        StatusRing(Icons.Rounded.Straighten, "מרחק", s.distValue, s.distOn, Modifier.weight(1f))
    }
    Gap(24.dp)
    Panel(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = Pg.Amber, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text("אזכיר לך ברגע שתתחבר לרכב או תתחיל לנסוע", style = MaterialTheme.typography.bodyMedium, color = Pg.Ink)
        }
    }
    Gap(20.dp)
    PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, height = 60.dp, onClick = a.openPango)
    Gap(10.dp)
    SecondaryButton("עצרתי את החניה", onClick = a.stopped)
}

// ------------------------------------------------------------------ idle: today's simple version

@Composable
private fun IdleSimple(a: MainActions) {
    val track = Pg.Surface2
    Gap(26.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(168.dp)) {
                drawCircle(track, radius = size.minDimension / 2 - 3.dp.toPx(), style = Stroke(5.dp.toPx()))
            }
            Icon(Icons.Rounded.LocalParking, null, tint = Pg.Sub, modifier = Modifier.size(84.dp))
        }
    }
    Gap(20.dp)
    Text("אין חניה פעילה", style = MaterialTheme.typography.headlineMedium, color = Pg.Ink,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Text("כשתפעיל חניה בפנגו, אזהה את זה לבד", style = MaterialTheme.typography.bodyLarge, color = Pg.Sub,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
    Gap(26.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}

// ------------------------------------------------------------------ idle A: dashboard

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
private fun StatTile(value: String, label: String, modifier: Modifier) {
    Panel(modifier, padding = 14.dp) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Pg.Ink)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Pg.Sub)
    }
}

@Composable
private fun IdleDashboard(s: MainState, a: MainActions) {
    Gap(14.dp)
    Glow {
        Panel(padding = 20.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(Pg.HighlightDim), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = Pg.Highlight, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("מוכן לחניה הבאה", style = MaterialTheme.typography.headlineSmall, color = Pg.Ink)
                    Text("אזהה לבד כשתפעיל חניה בפנגו", style = MaterialTheme.typography.bodyMedium, color = Pg.Sub)
                }
            }
            Gap(16.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReadyChip(Icons.Rounded.Visibility, "קריאת מסך", s.a11yOn)
                ReadyChip(Icons.Rounded.Bluetooth, "רכב", s.btReady)
                ReadyChip(Icons.Rounded.LocationOn, "מיקום", s.locReady)
            }
        }
    }
    SectionTitle("השבוע")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("${s.weekCount}", "חניות", Modifier.weight(1f))
        StatTile(s.weekTime, "שעות חניה", Modifier.weight(1f))
        StatTile("${s.weekAlerts}", "תזכורות", Modifier.weight(1f))
    }
    Gap(18.dp)
    PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, onClick = a.openPango)
    Gap(10.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}

// ------------------------------------------------------------------ idle B: the car in the middle

@Composable
private fun ActionTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Panel(modifier.clickable { onClick() }, padding = 16.dp) {
        Icon(icon, null, tint = Pg.Accent, modifier = Modifier.size(26.dp))
        Gap(10.dp)
        Text(label, style = MaterialTheme.typography.titleSmall, color = Pg.Ink)
    }
}

@Composable
private fun IdleCarHero(s: MainState, a: MainActions) {
    val p = Pg
    Gap(14.dp)
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(p.HighlightDim, p.Surface)))
            .clickable { a.pickCar() }.padding(22.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(112.dp).clip(CircleShape).background(p.Bg.copy(alpha = if (p.isDark) 0.55f else 0.9f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.DirectionsCar, null, tint = p.Highlight, modifier = Modifier.size(64.dp))
            }
            Gap(14.dp)
            Text(s.carName ?: "הרכב שלי", style = MaterialTheme.typography.headlineMedium, color = p.Ink)
            Text(if (s.carConnected) "מחובר עכשיו" else "לא מחובר · אין חניה פעילה", style = MaterialTheme.typography.bodyMedium, color = p.Sub)
            Gap(12.dp)
            Chip("מוכן לזהות חניה בפנגו")
        }
    }
    Gap(14.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionTile(Icons.AutoMirrored.Rounded.OpenInNew, "פתח את פנגו", Modifier.weight(1f), a.openPango)
        ActionTile(Icons.Rounded.TouchApp, "התחלתי חניה", Modifier.weight(1f), a.startManual)
    }
    Gap(10.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionTile(Icons.Rounded.Science, "בדיקת התראה", Modifier.weight(1f), a.testAlert)
        ActionTile(Icons.Rounded.Lightbulb, "מצב למידה", Modifier.weight(1f), a.learn)
    }
}

// ------------------------------------------------------------------ idle C: your week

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

@Composable
private fun IdleWeek(s: MainState, a: MainActions) {
    Gap(14.dp)
    Text(s.greeting.ifEmpty { "שלום" }, style = MaterialTheme.typography.headlineLarge, color = Pg.Ink)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        Text("אין חניה פעילה עכשיו", style = MaterialTheme.typography.bodyLarge, color = Pg.Sub)
        Spacer(Modifier.width(10.dp))
        Chip("מוכן")
    }
    Gap(18.dp)
    Panel(padding = 18.dp) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("שעות חניה השבוע", style = MaterialTheme.typography.bodyMedium, color = Pg.Sub)
                Text(s.weekTime, style = MaterialTheme.typography.displayMedium, color = Pg.Timer)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${s.weekCount} חניות", style = MaterialTheme.typography.titleSmall, color = Pg.Ink)
                Text("${s.weekAlerts} תזכורות", style = MaterialTheme.typography.bodySmall, color = Pg.Sub)
            }
        }
        Gap(14.dp)
        WeekChart(s.weekBars, s.todayIndex)
    }
    Gap(18.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        StatusRing(Icons.Rounded.Visibility, "קריאת מסך", if (s.a11yOn) "פעילה" else "כבויה", s.a11yOn, Modifier.weight(1f))
        StatusRing(Icons.Rounded.Bluetooth, "רכב", if (s.btReady) "מוכן" else "לא נבחר", s.btReady, Modifier.weight(1f))
        StatusRing(Icons.Rounded.LocationOn, "מיקום", if (s.locReady) "מוכן" else "חסר", s.locReady, Modifier.weight(1f))
    }
    Gap(20.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}
