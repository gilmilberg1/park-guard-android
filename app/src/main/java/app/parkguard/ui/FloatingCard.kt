package app.parkguard.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** What the floating alert shows. LEAVE: you seem to have left. END: the parking ends soon. */
data class FloatModel(
    val end: Boolean,
    val test: Boolean,
    val reason: String,
    val startTime: Long,
    val endTime: Long,
    val reminder: String? = null,
    /** LEAVE, before a scheduled parking began: [startTime] is still ahead, and the thing to do is cancel it. */
    val scheduled: Boolean = false,
)

class FloatActions(
    val openPango: () -> Unit = {},
    val stopped: () -> Unit = {},
    val stillParked: () -> Unit = {},
    val ok: () -> Unit = {},
    val dismiss: () -> Unit = {},
)

private val FMint = Color(0xFF5EEAD4)
private val FNavy = Color(0xFF1B3A5C)
private val FRed = Color(0xFFFF5C5C)
private val FAmber = Color(0xFFF2A541)
private val FIce = Color(0xFF6EACC5)

private fun hm(t: Long) = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(t))

/** The start hour of a scheduled parking; 0:16 for time parked; 14:59 for the countdown before the end. */
fun floatTimer(m: FloatModel, now: Long): String = if (m.scheduled) hm(m.startTime) else if (m.end) {
    val s = ((m.endTime - now).coerceAtLeast(0) / 1000L)
    if (s >= 3600) "%d:%02d".format(s / 3600, (s % 3600) / 60) else "%d:%02d".format(s / 60, s % 60)
} else {
    val min = ((now - m.startTime).coerceAtLeast(0) / 60_000L)
    "%d:%02d".format(min / 60, min % 60)
}

/**
 * The app's own floating alert: a pill with a soft glow, a big timer, one short line on the
 * paid time, and a bar you slide to open Pango. White in light mode, black in dark mode.
 * [live] turns on the ticking timer and the pulse; screenshots turn it off and pass [now].
 */
@Composable
fun FloatingCard(
    m: FloatModel, dark: Boolean, a: FloatActions, live: Boolean = true, now: Long = System.currentTimeMillis(),
    shown: Boolean = true, animateIn: Boolean = live,
) {
    var clock by remember { mutableLongStateOf(now) }
    if (live) LaunchedEffect(Unit) { while (true) { clock = System.currentTimeMillis(); delay(1000) } }

    val shape = RoundedCornerShape(36.dp)
    val bg = if (dark) Color(0xFF050608) else Color.White
    val ink = if (dark) Color.White else Color(0xFF14243B)
    val sub = if (dark) Color(0xFF8FA0AA) else Color(0xFF5E6B7A)
    val amber = m.end || m.scheduled
    val timerColor = when {
        amber -> if (dark) FAmber else Color(0xFFB8640F)
        dark -> FMint
        else -> FNavy
    }
    val track = if (dark) Color(0xFF16191D) else Color(0xFFEEF3F8)
    val badge = if (amber) FAmber else FRed
    val glow = if (amber) FAmber else FRed

    // Swipe the whole card up to put it away (the notification stays in the shade).
    val density = LocalDensity.current
    val away = with(density) { 60.dp.toPx() }
    val offScreen = with(density) { -280.dp.toPx() }
    // It glides down from under the status bar like a regular notification, and back up when it leaves.
    val lift = remember { Animatable(if (animateIn) offScreen else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(shown) {
        if (shown) lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 260f))
        else lift.animateTo(offScreen, tween(240, easing = FastOutLinearInEasing))
    }

    Column(
        Modifier
            .offset { IntOffset(0, lift.value.roundToInt()) }
            .alpha((1f - lift.value / offScreen * 0.6f).coerceIn(0f, 1f))
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { d -> scope.launch { lift.snapTo((lift.value + d).coerceAtMost(0f)) } },
                onDragStopped = {
                    if (lift.value < -away) { lift.animateTo(offScreen, tween(180, easing = FastOutLinearInEasing)); a.dismiss() }
                    else lift.animateTo(0f)
                }
            )
            .fillMaxWidth()
            .shadow(if (dark) 24.dp else 18.dp, shape, spotColor = if (dark) Color.Black else FNavy)
            .clip(shape).background(bg)
            .border(1.dp, if (dark) Color(0x22FFFFFF) else Color(0x1A1B3A5C), shape)
            .drawBehind {
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = if (dark) 0.28f else 0.14f), Color.Transparent),
                    center = Offset(size.width - 46.dp.toPx(), 44.dp.toPx()), radius = 120.dp.toPx()))
                drawCircle(Brush.radialGradient(listOf((if (dark) FMint else FIce).copy(alpha = if (dark) 0.16f else 0.22f), Color.Transparent),
                    center = Offset(70.dp.toPx(), 50.dp.toPx()), radius = 130.dp.toPx()))
            }
            .padding(16.dp)
    ) {
        // A small handle: the card can be swiped up.
        Box(Modifier.align(Alignment.CenterHorizontally).offset(y = (-8).dp).size(width = 34.dp, height = 4.dp)
            .clip(CircleShape).background(if (dark) Color(0x33FFFFFF) else Color(0x221B3A5C)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(if (m.test) Icons.Rounded.Science else if (m.end) Icons.Rounded.HourglassBottom else Icons.Rounded.DirectionsCar, badge, live)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val title = if (m.end) "החניה נגמרת" else if (m.scheduled) "התזמון עדיין פעיל" else "פנגו עדיין דולקת"
                Text(title, style = t(18, FontWeight.Bold, ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!m.end && !m.test) {
                        val icon = if (m.reason.contains("רכב")) Icons.Rounded.Bluetooth else Icons.Rounded.NearMe
                        Icon(icon, null, tint = sub, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                    }
                    Text(subtitle(m), style = t(12, c = sub), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(floatTimer(m, clock), style = t(44, FontWeight.Light, timerColor), maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        PaidLine(m, clock, sub, track)
        Spacer(Modifier.height(12.dp))
        SlideToOpen(if (m.end) "החלק להארכה בפנגו" else if (m.scheduled) "החלק לביטול בפנגו" else "החלק לפתיחת פנגו", dark, track, a.openPango)
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            if (m.end) {
                Link("בסדר, לא צריך", sub, a.ok)
            } else {
                Link(if (m.scheduled) "כבר ביטלתי" else "כבר עצרתי", sub, a.stopped)
                Text("·", style = t(14, c = sub))
                Link("אני עדיין חונה", sub, a.stillParked)
            }
        }
    }
}

private fun subtitle(m: FloatModel): String {
    if (m.test) return "בדיקה · שום דבר לא משתנה בחניה"
    if (m.end) return "אם צריך עוד זמן, אפשר להאריך בפנגו"
    val r = m.reason.trim().removeSuffix(".")
        .replace("הטלפון התחבר עכשיו לרכב", "נסעת · התחברת לרכב")
    return listOfNotNull(r.ifEmpty { null }, m.reminder).joinToString(" · ")
}

@Composable
private fun PaidLine(m: FloatModel, now: Long, sub: Color, track: Color) {
    if (m.scheduled) {
        Row {
            Text("עוד לא משלמים", style = t(12, FontWeight.Medium, sub), maxLines = 1)
            Spacer(Modifier.weight(1f))
            Text("החניה תתחיל ${waitText(m.startTime - now)}", style = t(12, FontWeight.Medium, sub), maxLines = 1)
        }
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("משלם מ-${hm(m.startTime)}", style = t(12, FontWeight.Medium, sub), maxLines = 1)
        if (m.endTime > m.startTime) {
            Spacer(Modifier.width(10.dp))
            val f = ((now - m.startTime).toFloat() / (m.endTime - m.startTime)).coerceIn(0.03f, 1f)
            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(track)) {
                Box(Modifier.fillMaxWidth(f).height(5.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(if (m.end) listOf(FAmber, FRed) else listOf(Color(0xFFF7B955), Color(0xFFEE8A3C)))))
            }
            Spacer(Modifier.width(10.dp))
            Text("עד ${hm(m.endTime)}", style = t(12, FontWeight.Medium, sub), maxLines = 1)
        } else {
            Spacer(Modifier.weight(1f))
            Text("בלי שעת סיום", style = t(12, c = sub), maxLines = 1)
        }
    }
}

@Composable
private fun Badge(icon: ImageVector, color: Color, live: Boolean) {
    val pulse = if (live) {
        val tr = rememberInfiniteTransition(label = "pulse")
        tr.animateFloat(0f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Restart), label = "p").value
    } else 0.5f
    Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(54.dp)) {
            val r = size.minDimension / 2
            drawCircle(color.copy(alpha = 0.22f * (1f - pulse)), r * (0.7f + 0.3f * pulse))
            drawCircle(color.copy(alpha = 0.32f), r - 7.dp.toPx())
            drawCircle(color, r - 13.dp.toPx())
        }
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun Link(label: String, color: Color, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(label, style = t(14, FontWeight.Medium, color))
    }
}

/** A bar with a round knob. Slide the knob to the far end to open Pango. */
@Composable
private fun SlideToOpen(label: String, dark: Boolean, track: Color, onDone: () -> Unit) {
    val knobColors = if (dark) listOf(FMint, Color(0xFF2BC4AE)) else listOf(Color(0xFF2F6E9E), FNavy)
    val knobInk = if (dark) Color(0xFF051413) else Color.White
    val x = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(29.dp)).background(track)) {
        val max = with(LocalDensity.current) { (maxWidth - 58.dp).toPx() }.coerceAtLeast(1f)
        val progress = (x.value / max).coerceIn(0f, 1f)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Transparent, (if (dark) FMint else FNavy).copy(alpha = 0.08f + 0.2f * progress)))))
        Text(label, style = t(15, FontWeight.Medium, if (dark) Color(0xFFDDE6EA) else FNavy),
            modifier = Modifier.align(Alignment.Center).alpha(1f - progress))
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset { IntOffset(x.value.roundToInt(), 0) }
                .padding(5.dp).size(48.dp).clip(CircleShape)
                .background(Brush.linearGradient(knobColors))
                .testTag("slideKnob")
                .draggable(
                    orientation = Orientation.Horizontal,
                    reverseDirection = rtl,
                    state = rememberDraggableState { d -> scope.launch { x.snapTo((x.value + d).coerceIn(0f, max)) } },
                    onDragStopped = {
                        if (x.value > max * 0.75f) {
                            x.animateTo(max, tween(120))
                            onDone()
                            delay(400)
                            x.snapTo(0f)
                        } else x.animateTo(0f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = knobInk, modifier = Modifier.size(24.dp))
        }
    }
}

private fun t(size: Int, w: FontWeight = FontWeight.Normal, c: Color) =
    TextStyle(fontFamily = Heebo, fontSize = size.sp, fontWeight = w, color = c)
