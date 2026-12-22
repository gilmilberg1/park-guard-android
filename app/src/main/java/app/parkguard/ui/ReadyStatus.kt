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
import androidx.compose.ui.unit.dp

/** Three ways to show "screen reading, car, location" on the idle screen, for gil to pick from. */
enum class StatusStyle { Bubbles, Dashboard, Ring }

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
        StatusStyle.Bubbles -> Bubbles(list)
        StatusStyle.Dashboard -> Dashboard(list)
        StatusStyle.Ring -> Ring(list)
    }
}

// ------------------------------------------------------------------ A: bubbles

@Composable
private fun Bubbles(list: List<ReadyItem>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        list.forEach { Bubble(it, Modifier.weight(1f)) }
    }
}

@Composable
private fun Bubble(it: ReadyItem, modifier: Modifier) {
    val p = Pg
    val c = if (it.ok) it.hue else p.Muted
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(84.dp)) {
                val ctr = Offset(size.width / 2, size.height / 2)
                val r = 32.dp.toPx()
                // A soft halo, the bubble itself, and a shine near the top.
                drawCircle(c.copy(alpha = 0.14f), size.minDimension / 2, ctr)
                drawCircle(
                    Brush.radialGradient(listOf(c.copy(alpha = 0.55f), c), center = ctr - Offset(r * 0.35f, r * 0.45f), radius = r * 1.5f),
                    r, ctr
                )
                drawOval(
                    Color.White.copy(alpha = 0.30f),
                    topLeft = ctr - Offset(r * 0.55f, r * 0.82f), size = Size(r * 0.8f, r * 0.42f)
                )
            }
            Icon(it.icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
            Box(
                Modifier.align(Alignment.BottomEnd).offset(x = (-6).dp, y = (-6).dp).size(24.dp).clip(CircleShape)
                    .background(p.Surface).padding(3.dp).clip(CircleShape).background(if (it.ok) c else p.Amber),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (it.ok) Icons.Rounded.Check else Icons.Rounded.PriorityHigh, null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(it.label, style = MaterialTheme.typography.titleSmall, color = p.Ink, textAlign = TextAlign.Center)
        Text(it.value, style = MaterialTheme.typography.bodySmall, color = if (it.ok) p.Sub else p.Amber, textAlign = TextAlign.Center)
    }
}

// ------------------------------------------------------------------ B: a car dashboard strip

@Composable
private fun Dashboard(list: List<ReadyItem>) {
    val p = Pg
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(22.dp)).background(p.Surface2)
    ) {
        list.forEachIndexed { i, it ->
            val c = if (it.ok) it.hue else p.Amber
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp, vertical = 14.dp)) {
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(c))
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { Icon(it.icon, null, tint = c, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.height(10.dp))
                Text(it.label, style = MaterialTheme.typography.labelMedium, color = p.Sub)
                Text(it.value, style = MaterialTheme.typography.titleSmall, color = if (it.ok) p.Ink else p.Amber)
            }
            if (i < list.size - 1) Box(Modifier.width(1.dp).fillMaxHeight().padding(vertical = 14.dp).background(p.Line))
        }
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
                    Text(it.label, style = MaterialTheme.typography.titleSmall, color = p.Ink, modifier = Modifier.weight(1f))
                    Text(it.value, style = MaterialTheme.typography.bodyMedium, color = if (it.ok) p.Sub else p.Amber)
                }
            }
        }
    }
}
