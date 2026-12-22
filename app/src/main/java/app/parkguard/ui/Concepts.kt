package app.parkguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The main screen for the three light ideas. Each one has its own layout language,
 * not only its own colors. The dark "night" look stays in MainScreen.kt.
 */
@Composable
fun ConceptMain(s: MainState, a: MainActions) {
    when (Pg.look) {
        Look.Ticket -> TicketMain(s, a)
        Look.Bold -> BoldMain(s, a)
        Look.Map -> MapMain(s, a)
        Look.Classic -> {}
    }
}

@Composable
private fun ScrollPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Pg.Bg).statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(PagePadding).padding(bottom = 24.dp),
        content = content
    )
}

@Composable
private fun AlertBanner(s: MainState) {
    if (!s.alerting) return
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

private val Days = listOf("א", "ב", "ג", "ד", "ה", "ו", "ש")

// ================================================================== 1. the parking ticket

/** A paper ticket: no inner padding, so a band can run edge to edge. */
@Composable
private fun Ticket(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().shadow(3.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .clip(shape).background(Pg.Surface),
        content = content
    )
}

/** The navy band at the top of a ticket. */
@Composable
private fun TicketBand(title: String) {
    val p = Pg
    Row(
        Modifier.fillMaxWidth().background(p.Accent).padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = p.OnAccent, modifier = Modifier.weight(1f))
        Text("PARK GUARD", fontFamily = SpaceMono, fontWeight = FontWeight.Bold, fontSize = 11.sp,
            letterSpacing = 2.sp, color = p.OnAccent.copy(alpha = 0.75f))
    }
}

/** The tear line: a dashed rule with a half-round bite out of each edge. */
@Composable
private fun Perforation() {
    val p = Pg
    Canvas(Modifier.fillMaxWidth().height(30.dp)) {
        val y = size.height / 2
        val r = 11.dp.toPx()
        drawCircle(p.Bg, r, Offset(0f, y))
        drawCircle(p.Bg, r, Offset(size.width, y))
        drawLine(
            p.Line, Offset(r + 6.dp.toPx(), y), Offset(size.width - r - 6.dp.toPx(), y), 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))
        )
    }
}

/** A rubber stamp, slightly crooked. */
@Composable
private fun Stamp(text: String, modifier: Modifier = Modifier) {
    val c = Pg.Highlight
    Box(modifier.size(92.dp).rotate(-13f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(92.dp)) {
            drawCircle(c.copy(alpha = 0.9f), size.minDimension / 2 - 2.dp.toPx(), style = Stroke(2.5.dp.toPx()))
            drawCircle(c.copy(alpha = 0.7f), size.minDimension / 2 - 7.dp.toPx(), style = Stroke(1.dp.toPx()))
        }
        Text(text, fontFamily = FrankRuhl, fontWeight = FontWeight.Black, fontSize = 15.sp, lineHeight = 17.sp,
            color = c.copy(alpha = 0.92f), textAlign = TextAlign.Center)
    }
}

/** A ruler of ticks from start to Pango's end time, filled from the right. */
@Composable
private fun TickRuler(fraction: Float) {
    val p = Pg
    Canvas(Modifier.fillMaxWidth().height(26.dp)) {
        val n = 36
        val step = size.width / (n - 1)
        val filled = (fraction.coerceIn(0f, 1f) * (n - 1)).toInt()
        for (i in 0 until n) {
            val x = size.width - i * step
            val long = i % 6 == 0
            val h = if (long) size.height else size.height * 0.55f
            drawLine(
                if (i <= filled) p.Accent else p.Line,
                Offset(x, size.height - h), Offset(x, size.height),
                strokeWidth = (if (long) 2.5.dp else 2.dp).toPx(), cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun MonoValue(label: String, value: String, modifier: Modifier = Modifier, align: Alignment.Horizontal = Alignment.Start) {
    Column(modifier, horizontalAlignment = align) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Pg.Sub)
        Text(value, fontFamily = SpaceMono, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Pg.Ink)
    }
}

/** A small card for one signal, like the stub torn off a ticket. */
@Composable
private fun TicketStub(icon: ImageVector, label: String, value: String, on: Boolean, modifier: Modifier) {
    val p = Pg
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.clip(shape).background(p.Surface).border(1.dp, p.Line, shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(if (on) p.Accent else p.Surface2),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = if (on) p.OnAccent else p.Sub, modifier = Modifier.size(20.dp)) }
        Gap(8.dp)
        Text(label, style = MaterialTheme.typography.labelMedium, color = p.Sub)
        Text(value, style = MaterialTheme.typography.titleSmall, color = p.Ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TicketMain(s: MainState, a: MainActions) = ScrollPage {
    TopBar("Park Guard", onSettings = a.settings)
    if (s.active) TicketActive(s, a) else TicketIdle(s, a)
    CarSection(s, a)
    History(s)
    SetupBanner(s, a)
}

@Composable
private fun ColumnScope.TicketActive(s: MainState, a: MainActions) {
    val p = Pg
    AlertBanner(s)
    Gap(14.dp)
    Ticket {
        TicketBand("כרטיס חניה")
        Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
            Column {
                Text("זמן חניה", style = MaterialTheme.typography.bodySmall, color = p.Sub)
                Text(s.elapsed, fontFamily = SpaceMono, fontWeight = FontWeight.Bold, fontSize = 64.sp, lineHeight = 70.sp, color = p.Timer)
            }
            Stamp(if (s.fromPango) "זוהה\nלבד\nמפנגו" else "סימון\nידני", Modifier.align(Alignment.CenterEnd).offset(x = (-4).dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 10.dp)) {
            MonoValue("התחלה", s.startTime, Modifier.weight(1f))
            MonoValue("פנגו תסיים לבד", s.endTime ?: "--:--", Modifier.weight(1f))
        }
        Perforation()
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
            Text("הזמן עד שפנגו מסיימת", style = MaterialTheme.typography.bodySmall, color = p.Sub)
            Gap(8.dp)
            TickRuler(s.fraction)
        }
    }
    SectionTitle("בודק אם יצאת מהחניה")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TicketStub(Icons.Rounded.Bluetooth, "רכב", s.btValue, s.btOn, Modifier.weight(1f))
        TicketStub(Icons.Rounded.Speed, "נסיעה", s.driveValue, s.driveOn, Modifier.weight(1f))
        TicketStub(Icons.Rounded.Straighten, "מרחק", s.distValue, s.distOn, Modifier.weight(1f))
    }
    Gap(20.dp)
    PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, height = 58.dp, onClick = a.openPango)
    Gap(10.dp)
    SecondaryButton("עצרתי את החניה", onClick = a.stopped)
}

/** A punch card: one column of holes per day, punched by how long you parked. */
@Composable
private fun PunchChart(bars: List<Float>, today: Int) {
    val p = Pg
    Column {
        Canvas(Modifier.fillMaxWidth().height(104.dp)) {
            val rows = 6
            val slot = size.width / 7
            val r = minOf(slot * 0.2f, size.height / rows * 0.36f)
            val rowH = size.height / rows
            for (i in 0 until 7) {
                val cx = size.width - slot * i - slot / 2
                val punched = Math.round(bars.getOrElse(i) { 0f } * rows)
                val col = if (i == today) p.Highlight else p.Accent
                for (k in 0 until rows) {
                    val cy = size.height - rowH * k - rowH / 2
                    if (k < punched) drawCircle(col, r, Offset(cx, cy))
                    else drawCircle(p.Line, r, Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Days.forEachIndexed { i, d ->
                Text(d, fontFamily = SpaceMono, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    color = if (i == today) p.Highlight else p.Sub, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** "Label ........ value", like a line on a receipt. */
@Composable
private fun ReceiptLine(label: String, value: String, ok: Boolean) {
    val p = Pg
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Bottom) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = p.Ink)
        Canvas(Modifier.weight(1f).height(14.dp).padding(horizontal = 8.dp)) {
            drawLine(p.Line, Offset(0f, size.height - 2.dp.toPx()), Offset(size.width, size.height - 2.dp.toPx()), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())), cap = StrokeCap.Round)
        }
        Text(value, fontFamily = SpaceMono, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (ok) p.Accent else p.Amber)
    }
}

@Composable
private fun ColumnScope.TicketIdle(s: MainState, a: MainActions) {
    val p = Pg
    Gap(10.dp)
    Text(s.greeting.ifEmpty { "שלום" }, fontFamily = FrankRuhl, fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 46.sp, color = p.Ink)
    Text("אין חניה פעילה. כשתפעיל חניה בפנגו, אזהה אותה לבד.", style = MaterialTheme.typography.bodyLarge, color = p.Sub)
    Gap(18.dp)
    Ticket {
        TicketBand("השבוע שלך")
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("שעות חניה", style = MaterialTheme.typography.bodySmall, color = p.Sub)
                Text(s.weekTime, fontFamily = SpaceMono, fontWeight = FontWeight.Bold, fontSize = 46.sp, lineHeight = 52.sp, color = p.Ink)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${s.weekCount} חניות", fontFamily = FrankRuhl, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = p.Ink)
                Text("${s.weekAlerts} תזכורות", style = MaterialTheme.typography.bodyMedium, color = p.Sub)
            }
        }
        Perforation()
        Box(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) { PunchChart(s.weekBars, s.todayIndex) }
    }
    Gap(14.dp)
    Ticket {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            ReceiptLine("קריאת המסך של פנגו", if (s.a11yOn) "פעילה" else "כבויה", s.a11yOn)
            ReceiptLine("בלוטות' של הרכב", if (s.btReady) "מוכן" else "לא נבחר", s.btReady)
            ReceiptLine("מיקום ונסיעה", if (s.locReady) "מוכן" else "חסר", s.locReady)
        }
    }
    Gap(18.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}

// ================================================================== 2. bold blocks

private val BoldAmber = Color(0xFFFFC24B)
private val BoldIce = Color(0xFFA9D6F0)
private val BoldPeach = Color(0xFFFFD9A0)
private val BoldMint = Color(0xFFBFEBD6)

@Composable
private fun Block(bg: Color, modifier: Modifier = Modifier, padding: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val p = Pg
    val shape = RoundedCornerShape(p.radius)
    Column(
        modifier.fillMaxWidth().hardShadow(p, shape).clip(shape).background(bg).inkOutline(p, shape).padding(padding),
        content = content
    )
}

/** A solid ink label. */
@Composable
private fun InkTag(text: String) {
    val p = Pg
    Text(text, fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.Surface,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(p.Ink).padding(horizontal = 10.dp, vertical = 4.dp))
}

/** A thick outlined bar; the filled part has diagonal stripes. */
@Composable
private fun StripeBar(fraction: Float) {
    val p = Pg
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        val r = CornerRadius(8.dp.toPx(), 8.dp.toPx())
        val o = 2.5.dp.toPx()
        drawRoundRect(p.Surface, cornerRadius = r)
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            val w = maxOf(size.width * f, 16.dp.toPx())
            val left = size.width - w
            drawRoundRect(p.Ink, topLeft = Offset(left, 0f), size = Size(w, size.height), cornerRadius = r)
            clipRect(left, 0f, size.width, size.height) {
                val gap = 9.dp.toPx()
                var x = left - size.height
                while (x < size.width) {
                    drawLine(BoldAmber, Offset(x, size.height), Offset(x + size.height, 0f), 3.dp.toPx())
                    x += gap
                }
            }
        }
        drawRoundRect(p.Ink, cornerRadius = r, style = Stroke(o))
    }
}

@Composable
private fun SignalBlock(icon: ImageVector, label: String, value: String, on: Boolean, color: Color, modifier: Modifier) {
    val p = Pg
    Block(if (on) color else p.Surface, modifier.fillMaxHeight(), padding = 12.dp) {
        Icon(icon, null, tint = p.Ink, modifier = Modifier.size(28.dp))
        Gap(8.dp)
        Text(label, fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 15.sp, color = p.Ink)
        Text(value, fontFamily = Rubik, fontWeight = FontWeight.Medium, fontSize = 12.sp, color = p.Ink.copy(alpha = 0.75f))
    }
}

@Composable
private fun BoldMain(s: MainState, a: MainActions) = ScrollPage {
    TopBar("Park Guard", onSettings = a.settings)
    if (s.active) BoldActive(s, a) else BoldIdle(s, a)
    CarSection(s, a)
    History(s)
    SetupBanner(s, a)
}

@Composable
private fun ColumnScope.BoldActive(s: MainState, a: MainActions) {
    val p = Pg
    if (s.alerting) {
        Gap(8.dp)
        Block(p.Red) {
            Text("נראה שיצאת מהחניה!", fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color.White)
            if (s.alertReason.isNotEmpty()) Text(s.alertReason, fontFamily = Rubik, fontSize = 14.sp, color = Color.White)
        }
    }
    Gap(14.dp)
    Block(BoldAmber, padding = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InkTag("חונה עכשיו")
            Spacer(Modifier.weight(1f))
            Text(if (s.fromPango) "זוהה לבד מפנגו" else "סימנת ידנית", fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.Ink)
        }
        Text(s.elapsed, fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 96.sp, lineHeight = 100.sp, color = p.Ink)
        Text("מ-${s.startTime}" + (s.endTime?.let { " · פנגו תסיים ב-$it" } ?: ""), fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.Ink)
        Gap(14.dp)
        StripeBar(s.fraction)
    }
    Gap(18.dp)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SignalBlock(Icons.Rounded.Bluetooth, "רכב", s.btValue, s.btOn, BoldIce, Modifier.weight(1f))
        SignalBlock(Icons.Rounded.Speed, "נסיעה", s.driveValue, s.driveOn, BoldPeach, Modifier.weight(1f))
        SignalBlock(Icons.Rounded.Straighten, "מרחק", s.distValue, s.distOn, BoldMint, Modifier.weight(1f))
    }
    Gap(22.dp)
    PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, height = 62.dp, onClick = a.openPango)
    Gap(14.dp)
    SecondaryButton("עצרתי את החניה", onClick = a.stopped)
}

@Composable
private fun BoldBars(bars: List<Float>, today: Int) {
    val p = Pg
    val colors = listOf(BoldIce, BoldPeach, BoldMint, BoldAmber)
    Column {
        Canvas(Modifier.fillMaxWidth().height(112.dp)) {
            val slot = size.width / 7
            val bw = slot * 0.62f
            val o = 2.5.dp.toPx()
            val r = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            for (i in 0 until 7) {
                val cx = size.width - slot * i - slot / 2
                val h = maxOf((size.height - o) * bars.getOrElse(i) { 0f }, 12.dp.toPx())
                val tl = Offset(cx - bw / 2, size.height - h - o / 2)
                val sz = Size(bw, h)
                drawRoundRect(if (i == today) p.Ink else colors[i % colors.size], tl, sz, r)
                drawRoundRect(p.Ink, tl, sz, r, style = Stroke(o))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Days.forEachIndexed { i, d ->
                Text(d, fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 13.sp, color = p.Ink,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ColumnScope.BoldIdle(s: MainState, a: MainActions) {
    val p = Pg
    Gap(10.dp)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(s.greeting.ifEmpty { "שלום" } + "!", fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 46.sp,
            color = p.Ink, modifier = Modifier.weight(1f))
        Box(Modifier.rotate(-7f)) {
            Block(BoldMint, padding = 0.dp, modifier = Modifier.width(92.dp)) {
                Text("מוכן", fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 20.sp, color = p.Ink,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            }
        }
    }
    Text("אין חניה פעילה. תפעיל בפנגו, ואני על זה.", fontFamily = Rubik, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = p.Sub)
    Gap(18.dp)
    Block(p.Surface, padding = 18.dp) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("השבוע חנית", fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = p.Sub)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(s.weekTime, fontFamily = Rubik, fontWeight = FontWeight.Black, fontSize = 56.sp, lineHeight = 58.sp, color = p.Ink)
                    Spacer(Modifier.width(6.dp))
                    Text("שעות", fontFamily = Rubik, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.Ink, modifier = Modifier.padding(bottom = 10.dp))
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InkTag("${s.weekCount} חניות")
                InkTag("${s.weekAlerts} תזכורות")
            }
        }
        Gap(16.dp)
        BoldBars(s.weekBars, s.todayIndex)
    }
    Gap(18.dp)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SignalBlock(Icons.Rounded.Visibility, "קריאת מסך", if (s.a11yOn) "פעילה" else "כבויה", s.a11yOn, BoldIce, Modifier.weight(1f))
        SignalBlock(Icons.Rounded.Bluetooth, "רכב", if (s.btReady) "מוכן" else "לא נבחר", s.btReady, BoldPeach, Modifier.weight(1f))
        SignalBlock(Icons.Rounded.LocationOn, "מיקום", if (s.locReady) "מוכן" else "חסר", s.locReady, BoldMint, Modifier.weight(1f))
    }
    Gap(22.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}

// ================================================================== 3. the map

private val MapLand = Color(0xFFF0ECE3)
private val MapBlock = Color(0xFFE5E0D5)
private val MapPark = Color(0xFFD5EACB)
private val MapWater = Color(0xFFCCE3F1)
private val MapRoadEdge = Color(0xFFDDD6C8)
private val MapPin = Color(0xFFE59A2F)

private fun bez(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1 - t
    return p0 * (u * u * u) + p1 * (3 * u * u * t) + p2 * (3 * u * t * t) + p3 * (t * t * t)
}

private class Road(val a: Offset, val b: Offset, val c: Offset, val d: Offset) {
    fun at(t: Float) = bez(a, b, c, d, t)
    fun path() = Path().apply { moveTo(a.x, a.y); cubicTo(b.x, b.y, c.x, c.y, d.x, d.y) }
}

/**
 * A made-up neighbourhood. Every road meets another one at a T, never crossing it,
 * so no crossroads appear anywhere in the drawing.
 */
private fun DrawScope.drawMap(): Road {
    val w = size.width
    val h = size.height
    fun o(x: Float, y: Float) = Offset(w * x, h * y)
    drawRect(MapLand)
    // Buildings first; roads are drawn over them.
    val blocks = listOf(
        floatArrayOf(.04f, .40f, .14f, .10f), floatArrayOf(.50f, .08f, .16f, .12f), floatArrayOf(.70f, .30f, .12f, .10f),
        floatArrayOf(.46f, .30f, .12f, .12f), floatArrayOf(.80f, .70f, .14f, .08f), floatArrayOf(.36f, .76f, .16f, .10f),
        floatArrayOf(.08f, .66f, .12f, .08f), floatArrayOf(.84f, .44f, .12f, .06f),
    )
    blocks.forEach { b ->
        drawRoundRect(MapBlock, o(b[0], b[1]), Size(w * b[2], h * b[3]), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
    }
    // A pond in one corner and two parks, away from the roads.
    drawOval(MapWater, o(-.04f, -.04f), Size(w * .30f, h * .30f))
    drawOval(MapPark, o(.78f, .80f), Size(w * .30f, h * .26f))
    drawOval(MapPark, o(.04f, .84f), Size(w * .22f, h * .20f))
    val main = Road(o(-.02f, .60f), o(.30f, .48f), o(.62f, .74f), o(1.02f, .56f))
    val north = Road(o(.40f, -.02f), o(.42f, .20f), o(.30f, .34f), main.at(.25f))
    val south = Road(o(.68f, 1.02f), o(.70f, .90f), o(.74f, .80f), main.at(.72f))
    val east = Road(o(1.02f, .16f), o(.80f, .18f), o(.60f, .14f), north.at(.42f))
    val roads = listOf(main, north, south, east)
    val edge = Stroke(17.dp.toPx(), cap = StrokeCap.Round)
    val fill = Stroke(13.dp.toPx(), cap = StrokeCap.Round)
    roads.forEach { drawPath(it.path(), MapRoadEdge, style = edge) }
    roads.forEach { drawPath(it.path(), Color.White, style = fill) }
    return main
}

@Composable
private fun MapView(modifier: Modifier, s: MainState) {
    val p = Pg
    val measurer = rememberTextMeasurer()
    val label = "חנית כאן · ${s.startTime}"
    val labelStyle = TextStyle(fontFamily = Heebo, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.Ink)
    Canvas(modifier) {
        val main = drawMap()
        if (s.active) {
            val pin = main.at(.5f)
            // How far you can go before the distance alert.
            val ring = 84.dp.toPx()
            drawCircle(p.Highlight.copy(alpha = 0.10f), ring, pin)
            drawCircle(p.Highlight.copy(alpha = 0.7f), ring, pin, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))))
            // You, a little way off.
            val you = pin + Offset(-34.dp.toPx(), 22.dp.toPx())
            drawCircle(p.Highlight.copy(alpha = 0.2f), 14.dp.toPx(), you)
            drawCircle(Color.White, 8.dp.toPx(), you)
            drawCircle(p.Highlight, 6.dp.toPx(), you)
            // The pin.
            val r = 17.dp.toPx()
            val head = pin - Offset(0f, 30.dp.toPx())
            val tip = Path().apply {
                moveTo(head.x - r * 0.72f, head.y + r * 0.62f); lineTo(pin.x, pin.y); lineTo(head.x + r * 0.72f, head.y + r * 0.62f); close()
            }
            drawCircle(Color(0x33000000), 5.dp.toPx(), pin + Offset(0f, 2.dp.toPx()))
            drawPath(tip, MapPin)
            drawCircle(MapPin, r, head)
            drawCircle(Color.White, r * 0.66f, head)
            val pText = measurer.measure("P", TextStyle(fontFamily = Heebo, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MapPin))
            drawText(pText, topLeft = head - Offset(pText.size.width / 2f, pText.size.height / 2f))
            // The label above the pin.
            val t = measurer.measure(label, labelStyle)
            val bw = t.size.width + 24.dp.toPx()
            val bh = t.size.height + 12.dp.toPx()
            val bt = Offset(head.x - bw / 2, head.y - r - bh - 8.dp.toPx())
            drawRoundRect(Color(0x22000000), bt + Offset(0f, 2.dp.toPx()), Size(bw, bh), CornerRadius(bh / 2, bh / 2))
            drawRoundRect(Color.White, bt, Size(bw, bh), CornerRadius(bh / 2, bh / 2))
            drawText(t, topLeft = bt + Offset(12.dp.toPx(), 6.dp.toPx()))
        } else {
            drawRect(Color.White.copy(alpha = 0.28f))
        }
    }
}

@Composable
private fun FloatBox(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(50), content: @Composable () -> Unit) {
    Box(
        modifier.shadow(6.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000)).clip(shape).background(Color.White),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun MapSignal(icon: ImageVector, text: String, on: Boolean) {
    val p = Pg
    FloatBox {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (on) p.Highlight else p.Muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = p.Ink)
        }
    }
}

@Composable
private fun MapMain(s: MainState, a: MainActions) {
    val p = Pg
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(Modifier.fillMaxSize().background(p.Surface).verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(if (s.active) 420.dp else 300.dp)) {
            MapView(Modifier.fillMaxSize(), s)
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                FloatBox {
                    Row(Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Logo(30.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Park Guard", style = MaterialTheme.typography.titleSmall, color = p.Ink)
                    }
                }
                Spacer(Modifier.weight(1f))
                FloatBox(Modifier.size(44.dp).clickable { a.settings() }, CircleShape) {
                    Icon(Icons.Outlined.Settings, "הגדרות", tint = p.Ink, modifier = Modifier.size(22.dp))
                }
            }
            if (s.active) {
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 46.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapSignal(Icons.Rounded.Bluetooth, s.btValue, s.btOn)
                    MapSignal(Icons.Rounded.Speed, s.driveValue, s.driveOn)
                    MapSignal(Icons.Rounded.Straighten, s.distValue, s.distOn)
                }
            } else {
                FloatBox(Modifier.align(Alignment.Center).offset(y = 8.dp), RoundedCornerShape(18.dp)) {
                    Text("כשתחנה, המקום יסומן כאן", style = MaterialTheme.typography.titleSmall, color = p.Sub,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
                }
            }
        }
        Column(
            Modifier.offset(y = (-28).dp).fillMaxWidth()
                .shadow(14.dp, sheet, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                .clip(sheet).background(p.Surface).navigationBarsPadding().padding(PagePadding).padding(bottom = 24.dp)
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(40.dp, 4.dp).clip(CircleShape).background(p.Line))
            }
            if (s.active) MapActive(s, a) else MapIdle(s, a)
            CarSection(s, a)
            History(s)
            SetupBanner(s, a)
        }
    }
}

@Composable
private fun ColumnScope.MapActive(s: MainState, a: MainActions) {
    val p = Pg
    AlertBanner(s)
    Gap(14.dp)
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Chip("חונה עכשיו")
            Text(s.elapsed, fontFamily = Heebo, fontWeight = FontWeight.Light, fontSize = 72.sp, lineHeight = 78.sp, color = p.Timer)
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 14.dp)) {
            Text(s.endTime?.let { "עד $it" } ?: "ללא שעת סיום", style = MaterialTheme.typography.titleLarge, color = p.Ink)
            Text("פנגו תסיים לבד", style = MaterialTheme.typography.bodySmall, color = p.Sub)
        }
    }
    Gap(6.dp)
    Timeline(s.fraction)
    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text("התחלה ${s.startTime}", style = MaterialTheme.typography.bodySmall, color = p.Sub, modifier = Modifier.weight(1f))
        Text(if (s.fromPango) "זוהתה לבד מפנגו" else "סימנת ידנית", style = MaterialTheme.typography.bodySmall, color = p.Sub)
    }
    Gap(20.dp)
    PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, height = 58.dp, onClick = a.openPango)
    Gap(10.dp)
    SecondaryButton("עצרתי את החניה", onClick = a.stopped)
}

@Composable
private fun ColumnScope.MapIdle(s: MainState, a: MainActions) {
    val p = Pg
    Gap(14.dp)
    Text(s.greeting.ifEmpty { "שלום" }, style = MaterialTheme.typography.headlineLarge, color = p.Ink)
    Text("אין חניה פעילה עכשיו", style = MaterialTheme.typography.bodyLarge, color = p.Sub)
    Gap(16.dp)
    Panel(bg = p.Surface2, padding = 18.dp) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text("שעות חניה השבוע", style = MaterialTheme.typography.bodyMedium, color = p.Sub)
                Text(s.weekTime, fontFamily = Heebo, fontWeight = FontWeight.Light, fontSize = 52.sp, lineHeight = 56.sp, color = p.Timer)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${s.weekCount} חניות", style = MaterialTheme.typography.titleSmall, color = p.Ink)
                Text("${s.weekAlerts} תזכורות", style = MaterialTheme.typography.bodySmall, color = p.Sub)
            }
        }
        Gap(12.dp)
        WeekChart(s.weekBars, s.todayIndex, base = Color(0xFFD9E1EA))
    }
    Gap(14.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ReadyChip(Icons.Rounded.Visibility, "קריאת מסך", s.a11yOn)
        ReadyChip(Icons.Rounded.Bluetooth, "רכב", s.btReady)
        ReadyChip(Icons.Rounded.LocationOn, "מיקום", s.locReady)
    }
    Gap(18.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}
