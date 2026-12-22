package app.parkguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** How "screen reading, car, location" is shown on the idle screen. gil picked the ring. */
enum class StatusStyle { Ring }

private data class ReadyItem(val icon: ImageVector, val label: String, val value: String, val ok: Boolean, val hue: Color)

@Composable
private fun items(s: MainState): List<ReadyItem> {
    val p = Pg
    // Each check gets its own color, so the three read apart at a glance.
    val hues = if (p.isDark) listOf(Color(0xFF5EEAD4), Color(0xFFA78BFA), Color(0xFF60A5FA))
    else listOf(Color(0xFF2B86BE), Color(0xFF6D5BD0), Color(0xFF0E9F88))
    return listOf(
        ReadyItem(Icons.Rounded.Visibility, "קריאת מסך", if (s.a11yOn) "פעילה" else "כבויה", s.a11yOn, hues[0]),
        ReadyItem(Icons.Rounded.Bluetooth, "רכב", if (s.btReady) (s.carName ?: "מוכן") else "לא נבחר", s.btReady, hues[1]),
        ReadyItem(Icons.Rounded.LocationOn, "מיקום", if (s.locReady) "מוכן" else "חסר", s.locReady, hues[2]),
    )
}

@Composable
fun ReadyStatus(s: MainState, style: StatusStyle) {
    val list = items(s)
    when (style) {
        StatusStyle.Ring -> Ring(list)
    }
}

// ------------------------------------------------------------------ C: one ring, three parts

@Composable
private fun Ring(list: List<ReadyItem>) {
    val p = Pg
    val ok = list.count { it.ok }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.Surface2).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            val colors = list.map { if (it.ok) it.hue else p.Amber.copy(alpha = 0.45f) }
            Canvas(Modifier.size(112.dp)) {
                val sw = 11.dp.toPx()
                val inset = sw / 2 + 2.dp.toPx()
                val arc = Size(size.width - inset * 2, size.height - inset * 2)
                val gap = 16f
                colors.forEachIndexed { i, c ->
                    drawArc(
                        c, startAngle = -90f + i * 120f + gap / 2, sweepAngle = 120f - gap, useCenter = false,
                        topLeft = Offset(inset, inset), size = arc, style = Stroke(sw, cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$ok/3", style = MaterialTheme.typography.headlineMedium, color = p.Ink)
                Text(if (ok == 3) "הכל מוכן" else "חסר משהו", style = MaterialTheme.typography.labelMedium, color = if (ok == 3) p.Sub else p.Amber)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            list.forEach {
                val c = if (it.ok) it.hue else p.Amber
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(c.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Icon(it.icon, null, tint = c, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    // The label never wraps; a long value (a car's name) shortens with "..." instead.
                    Text(it.label, style = MaterialTheme.typography.titleSmall, color = p.Ink, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    Text(it.value, style = MaterialTheme.typography.bodyMedium, color = if (it.ok) p.Sub else p.Amber,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
