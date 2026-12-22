package app.parkguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

data class HistoryItem(val day: String, val range: String, val how: String)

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
    val history: List<HistoryItem> = emptyList(),
    val missingSetup: Int = 0,
)

class MainActions(
    val openPango: () -> Unit = {},
    val stopped: () -> Unit = {},
    val startManual: () -> Unit = {},
    val settings: () -> Unit = {},
    val pickCar: () -> Unit = {},
    val setup: () -> Unit = {},
)

@Composable
fun MainScreen(s: MainState, a: MainActions) {
    Column(
        Modifier.fillMaxSize().background(Pg.Bg).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(PagePadding).padding(bottom = 24.dp)
    ) {
        TopBar("Park Guard", onSettings = a.settings)
        if (s.active) Active(s, a) else Idle(s, a)
        SectionTitle("הרכב שלי")
        Panel(padding = 14.dp) {
            ListRow(
                icon = Icons.Rounded.DirectionsCar,
                title = s.carName ?: "לא נבחר רכב",
                subtitle = if (s.carName != null) "בלוטות' של הרכב" else "בינתיים אזהה מכשיר רכב לבד",
                onClick = a.pickCar
            ) {
                TextButton(onClick = a.pickCar) {
                    Text(if (s.carName != null) "שנה" else "בחר", style = MaterialTheme.typography.titleSmall, color = Pg.Mint)
                }
            }
        }
        if (s.history.isNotEmpty()) {
            SectionTitle("חניות אחרונות")
            Panel(padding = 16.dp) {
                s.history.forEachIndexed { i, h ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(h.day, style = MaterialTheme.typography.titleSmall, color = Pg.Ink)
                            Text(h.how, style = MaterialTheme.typography.bodySmall, color = Pg.Sub)
                        }
                        Text(h.range, style = MaterialTheme.typography.bodyMedium, color = Pg.Mint)
                    }
                    if (i < s.history.size - 1) Divider()
                }
            }
        }
        if (s.missingSetup > 0) {
            Gap(14.dp)
            Panel(bg = Pg.AmberDim, padding = 14.dp) {
                ListRow(title = "חסרות ${s.missingSetup} הגדרות", subtitle = "בלעדיהן הזיהוי או ההתראה לא יעבדו", titleColor = Pg.Amber, onClick = a.setup) {
                    TextButton(onClick = a.setup) { Text("להשלמה", style = MaterialTheme.typography.titleSmall, color = Pg.Amber) }
                }
            }
        }
    }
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
    Chip("חניה פעילה")
    Text(s.elapsed, style = MaterialTheme.typography.displayLarge, color = Pg.Mint, modifier = Modifier.padding(top = 8.dp))
    Text(
        "התחילה ב-${s.startTime} · " + if (s.fromPango) "זוהתה לבד מפנגו" else "סימנת ידנית",
        style = MaterialTheme.typography.bodyLarge, color = Pg.Ink
    )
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

@Composable
private fun Idle(s: MainState, a: MainActions) {
    Gap(26.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(168.dp)) {
                drawCircle(Pg.Surface2, radius = size.minDimension / 2 - 3.dp.toPx(), style = Stroke(5.dp.toPx()))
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
    Footnote("לגיבוי, אם הזיהוי פספס. יש גם כפתור \"חניה בפנגו\" בווילון ההתראות.")
}
