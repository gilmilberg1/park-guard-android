package app.parkguard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

/*
 * The light look: the map of where you parked is the screen, and everything else
 * sits on a sheet that comes up from the bottom. The dark look stays in MainScreen.kt.
 */

private val MapLandLight = Color(0xFFF2EFE9)
private val MapLandDark = Color(0xFF1B2226)
private val MapPin = Color(0xFFE59A2F)

/** How big the alert circle is drawn, whatever its size in meters. */
private const val RING_DP = 125f

private fun log2(v: Double) = ln(v) / ln(2.0)

/**
 * Light: the map a little calmer than stock. Dark: the same map turned to night
 * (colors inverted, then turned back round so water stays blue, then dimmed).
 */
private fun mapTint(dark: Boolean): ColorFilter {
    if (!dark) return ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.75f) })
    val invert = ColorMatrix(floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    ))
    val hue180 = ColorMatrix(floatArrayOf(
        -0.574f, 1.43f, 0.144f, 0f, 0f,
        0.426f, 0.43f, 0.144f, 0f, 0f,
        0.426f, 1.43f, -0.856f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
    val dim = ColorMatrix().apply { setToScale(0.78f, 0.84f, 0.9f, 1f) }
    hue180.timesAssign(invert)
    val sat = ColorMatrix().apply { setToSaturation(0.55f) }
    sat.timesAssign(hue180)
    dim.timesAssign(sat)
    return ColorFilter.colorMatrix(dim)
}

private fun DrawScope.drawPin(pin: Offset, label: String, measurer: TextMeasurer, ink: Color, bubble: Color) {
    val r = 17.dp.toPx()
    val head = pin - Offset(0f, 30.dp.toPx())
    val tip = Path().apply {
        moveTo(head.x - r * 0.72f, head.y + r * 0.62f); lineTo(pin.x, pin.y); lineTo(head.x + r * 0.72f, head.y + r * 0.62f); close()
    }
    drawCircle(Color(0x33000000), 5.dp.toPx(), pin + Offset(0f, 2.dp.toPx()))
    drawPath(tip, MapPin)
    drawCircle(MapPin, r, head)
    drawCircle(bubble, r * 0.66f, head)
    val pText = measurer.measure("P", TextStyle(fontFamily = Heebo, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MapPin))
    drawText(pText, topLeft = head - Offset(pText.size.width / 2f, pText.size.height / 2f))
    val t = measurer.measure(label, TextStyle(fontFamily = Heebo, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = ink))
    val bw = t.size.width + 24.dp.toPx()
    val bh = t.size.height + 12.dp.toPx()
    val bt = Offset(head.x - bw / 2, head.y - r - bh - 8.dp.toPx())
    drawRoundRect(Color(0x22000000), bt + Offset(0f, 2.dp.toPx()), Size(bw, bh), CornerRadius(bh / 2, bh / 2))
    drawRoundRect(bubble, bt, Size(bw, bh), CornerRadius(bh / 2, bh / 2))
    drawText(t, topLeft = bt + Offset(12.dp.toPx(), 6.dp.toPx()))
}

private fun DrawScope.drawYou(at: Offset, color: Color, rim: Color) {
    drawCircle(color.copy(alpha = 0.2f), 14.dp.toPx(), at)
    drawCircle(rim, 8.dp.toPx(), at)
    drawCircle(color, 6.dp.toPx(), at)
}

/** Where the map looks: a point in web-map units (0..1 across the world) and a zoom. */
data class MapCamera(val nx: Double, val ny: Double, val zoom: Double)

private fun nx(lng: Double) = (lng + 180.0) / 360.0
private fun ny(lat: Double): Double {
    val r = Math.toRadians(lat)
    return (1.0 - ln(kotlin.math.tan(r) + 1.0 / cos(r)) / PI) / 2.0
}
private fun lngOf(x: Double) = x * 360.0 - 180.0
private fun latOf(y: Double) = Math.toDegrees(kotlin.math.atan(kotlin.math.sinh(PI * (1 - 2 * y))))

/** The camera that shows [center] with the alert circle about RING_DP across its radius. */
private fun homeCamera(center: GeoPoint, radiusM: Int): MapCamera {
    val metersPerDp = radiusM.coerceAtLeast(50) / RING_DP.toDouble()
    val zf = log2(TileMath.EARTH * cos(Math.toRadians(center.lat)) / (256.0 * metersPerDp)).coerceIn(MIN_ZOOM, MAX_ZOOM)
    return MapCamera(nx(center.lng), ny(center.lat), zf)
}

private const val MIN_ZOOM = 11.0
private const val MAX_ZOOM = 18.8

/**
 * A real street map around the parking spot (or around you when there is no parking).
 * You can drag and pinch it; "back to the car" brings it home. Only the few map pieces
 * the screen needs are loaded, and only while the screen is open.
 */
@Composable
private fun MapView(modifier: Modifier, s: MainState, onMoved: (Boolean) -> Unit, home: Int) {
    val p = Pg
    val center = if (s.parked) s.pin ?: s.here else s.here ?: s.pin
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val context = LocalContext.current
    val source = LocalTiles.current ?: remember { NetTileSource(context.cacheDir) }
    val land = if (p.isDark) MapLandDark else MapLandLight
    var size by remember { mutableStateOf(IntSize.Zero) }
    val tiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    val tint = remember(p.isDark) { mapTint(p.isDark) }
    val still = LocalMapImage.current
    var failed by remember { mutableIntStateOf(0) }
    // Light look: the drawn map (MapLibre). null while it loads, false if it can't, and then the 1.4 tiles.
    var vector by remember { mutableStateOf<Boolean?>(null) }
    val useVector = still == null && !p.isDark && vector != false
    // Where the user moved the map to; null = follow the parking spot (or you).
    var moved by remember { mutableStateOf<MapCamera?>(null) }
    LaunchedEffect(home) { moved = null; onMoved(false) }

    Box(modifier.onSizeChanged { size = it }) {
        if (center == null || size == IntSize.Zero) {
            Canvas(Modifier.fillMaxSize()) { drawRect(land) }
        } else {
            val cam = moved ?: homeCamera(center, s.radiusM)
            val z = floor(cam.zoom).toInt()
            val world = with(density) { (256.0 * 2.0.pow(cam.zoom)).dp.toPx() }.toDouble()
            val tilePx = world / 2.0.pow(z)
            val w = size.width.toDouble()
            val h = size.height.toDouble()
            val ax = w / 2
            val ay = h * (if (s.parked) 0.52 else 0.45)
            val ox = cam.nx * world - ax
            val oy = cam.ny * world - ay
            val x0 = floor(ox / tilePx).toInt()
            val x1 = floor((ox + w) / tilePx).toInt()
            val y0 = floor(oy / tilePx).toInt()
            val y1 = floor((oy + h) / tilePx).toInt()
            fun screen(g: GeoPoint) = Offset((nx(g.lng) * world - ox).toFloat(), (ny(g.lat) * world - oy).toFloat())
            val ringPx = s.pin?.let { (s.radiusM / (TileMath.EARTH * cos(Math.toRadians(it.lat)) / world)).toFloat() } ?: 0f

            if (useVector) {
                Canvas(Modifier.fillMaxSize()) { drawRect(land) }
                VectorMap(
                    Modifier.fillMaxSize(), GeoPoint(latOf(cam.ny), lngOf(cam.nx)), cam.zoom - 1, ay / h, size.height,
                    follow = moved == null, home = home,
                    onReady = { vector = it },
                    onUserMove = { lat, lng, zoom ->
                        moved = MapCamera(nx(lng), ny(lat), zoom + 1)
                        onMoved(true)
                    },
                )
            } else {
                LaunchedEffect(z, x0, x1, y0, y1) {
                    failed = 0
                    val n = 2.0.pow(z).toInt()
                    for (rx in x0..x1) for (ty in y0..y1) {
                        if (ty < 0 || ty >= n) continue
                        val tx = Math.floorMod(rx, n)
                        val k = "$z-$tx-$ty"
                        if (tiles.containsKey(k)) continue
                        val hit = source.cached(z, tx, ty)
                        if (hit != null) {
                            tiles[k] = hit
                            continue
                        }
                        launch { source.load(z, tx, ty)?.let { tiles[k] = it } ?: run { failed++ } }
                    }
                }
                val maxTile = 2.0.pow(z).toInt()
                Canvas(
                    Modifier.fillMaxSize().pointerInput(still) {
                        if (still != null) return@pointerInput
                        // Drag to move, pinch to zoom (around the fingers).
                        detectTransformGestures { centroid, pan, zoomBy, _ ->
                            val c0 = moved ?: cam
                            val w0 = with(density) { (256.0 * 2.0.pow(c0.zoom)).dp.toPx() }.toDouble()
                            val z1 = (c0.zoom + log2(zoomBy.toDouble())).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val w1 = with(density) { (256.0 * 2.0.pow(z1)).dp.toPx() }.toDouble()
                            val qx = c0.nx + (centroid.x - ax) / w0
                            val qy = c0.ny + (centroid.y - ay) / w0
                            moved = MapCamera(
                                (qx - (centroid.x - ax) / w1 - pan.x / w1).coerceIn(0.0, 1.0),
                                (qy - (centroid.y - ay) / w1 - pan.y / w1).coerceIn(0.0, 1.0),
                                z1
                            )
                            onMoved(true)
                        }
                    }
                ) {
                    drawRect(land)
                    val side = kotlin.math.ceil(tilePx).toInt() + 1
                    if (still != null) drawImage(still, dstSize = IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.Medium)
                    else for (tx in x0..x1) for (ty in y0..y1) {
                        if (ty < 0 || ty >= maxTile) continue
                        val img = tiles["$z-${Math.floorMod(tx, maxTile)}-$ty"] ?: continue
                        drawImage(
                            img, dstOffset = IntOffset((tx * tilePx - ox).toInt(), (ty * tilePx - oy).toInt()),
                            dstSize = IntSize(side, side), filterQuality = FilterQuality.Medium, colorFilter = tint
                        )
                    }
                }
            }
            // The app's own marks, over either map.
            Canvas(Modifier.fillMaxSize()) {
                if (s.parked && s.pin != null) {
                    val pin = screen(s.pin)
                    drawCircle(p.Highlight.copy(alpha = 0.10f), ringPx, pin)
                    drawCircle(
                        p.Highlight.copy(alpha = 0.75f), ringPx, pin,
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                    )
                    s.here?.let { drawYou(screen(it), p.Highlight, p.Surface) }
                    drawPin(pin, "חנית כאן · ${s.sinceTime.ifEmpty { s.startTime }}", measurer, p.Ink, p.Surface)
                } else {
                    drawRect(if (p.isDark) Color.Black.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.18f))
                    s.here?.let { drawYou(screen(it), p.Highlight, p.Surface) }
                }
            }
        }
        val note = when {
            center == null && s.parked -> "אין מיקום לחניה הזאת"
            center == null -> "המיקום שלך יופיע כאן"
            !useVector && still == null && tiles.isEmpty() && failed > 0 -> "המפה לא נטענה. אין חיבור לאינטרנט?"
            else -> null
        }
        if (note != null) {
            FloatBox(Modifier.align(Alignment.Center).offset(y = if (s.parked) (-20).dp else 8.dp), RoundedCornerShape(18.dp)) {
                Text(note, style = MaterialTheme.typography.titleSmall, color = p.Sub,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun AlertBanner(s: MainState) {
    if (!s.alerting) return
    // Before a scheduled start nothing is paid yet, so amber; red is for money running.
    val tone = if (s.scheduled) Pg.Amber else Pg.Red
    Gap(6.dp)
    Panel(bg = if (s.scheduled) Pg.AmberDim else Pg.RedDim, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = tone, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (s.scheduled) "נסעת לפני שהחניה התחילה" else "נראה שיצאת מהחניה", style = MaterialTheme.typography.titleMedium, color = tone)
                if (s.alertReason.isNotEmpty()) Text(s.alertReason, style = MaterialTheme.typography.bodyMedium, color = Pg.Ink)
            }
        }
    }
}

@Composable
private fun FloatBox(modifier: Modifier = Modifier, shape: RoundedCornerShape = RoundedCornerShape(50), content: @Composable () -> Unit) {
    Box(
        modifier.shadow(6.dp, shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000)).clip(shape).background(Pg.Surface),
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
fun MapMain(s: MainState, a: MainActions, status: StatusStyle) {
    val p = Pg
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val mapH = if (s.parked) 420.dp else 300.dp
    var moved by remember { mutableStateOf(false) }
    var home by remember { mutableIntStateOf(0) }
    // The map stays put and takes the fingers; the sheet under it scrolls on its own.
    Box(Modifier.fillMaxSize().background(p.Surface)) {
        Box(Modifier.fillMaxWidth().height(mapH)) {
            MapView(Modifier.fillMaxSize(), s, onMoved = { moved = it }, home = home)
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
            if (moved) {
                FloatBox(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 74.dp).clickable { home++ }) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (s.parked && s.pin != null) Icons.Rounded.DirectionsCar else Icons.Rounded.MyLocation, null,
                            tint = p.Accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (s.parked && s.pin != null) "חזרה לרכב" else "חזרה אליי", style = MaterialTheme.typography.titleSmall, color = p.Ink)
                    }
                }
            }
            if (s.parked) {
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 46.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MapSignal(Icons.Rounded.Bluetooth, s.btValue, s.btOn)
                    MapSignal(Icons.Rounded.Speed, s.driveValue, s.driveOn)
                    MapSignal(Icons.Rounded.Straighten, s.distValue, s.distOn)
                }
            }
            Text(if (p.isDark) NetTileSource.ATTRIBUTION else VectorStyle.ATTRIBUTION, style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr), color = p.Sub,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 32.dp)
                    .clip(RoundedCornerShape(6.dp)).background(p.Surface.copy(alpha = 0.75f)).padding(horizontal = 5.dp, vertical = 1.dp))
        }
        Column(
            Modifier.fillMaxSize().padding(top = mapH - 28.dp)
                .shadow(14.dp, sheet, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                .clip(sheet).background(p.Surface).verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(PagePadding).padding(bottom = 24.dp)
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(40.dp, 4.dp).clip(CircleShape).background(p.Line))
            }
            if (s.scheduled) MapScheduled(s, a) else if (s.active) MapActive(s, a) else MapIdle(s, a, status)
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
        // Pango's end time; if Pango showed none, a tap lets you type one, so the "ends soon" alert can work.
        val canSet = s.endTime == null || s.endManual
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(bottom = 14.dp).clip(RoundedCornerShape(14.dp))
                .then(if (canSet) Modifier.clickable { a.setEnd() } else Modifier).padding(4.dp)
        ) {
            Text(s.endTime?.let { "עד $it" } ?: "קבע שעת סיום", style = MaterialTheme.typography.titleLarge,
                color = if (s.endTime == null) p.Accent else p.Ink)
            Text(
                when {
                    s.endTime == null -> "כדי שאתריע לפני הסוף"
                    s.endManual -> "קבעת · לחץ לשינוי"
                    else -> "פנגו תסיים לבד"
                },
                style = MaterialTheme.typography.bodySmall, color = p.Sub
            )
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

/** Pango will start the parking later. No running clock, because nothing is paid yet. */
@Composable
private fun ColumnScope.MapScheduled(s: MainState, a: MainActions) {
    val p = Pg
    AlertBanner(s)
    Gap(14.dp)
    Row(verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Chip("חניה מתוזמנת", p.AmberDim, p.Amber)
            Gap(6.dp)
            Text("תתחיל ${s.startDay} ב-", style = MaterialTheme.typography.titleMedium, color = p.Sub)
            Text(s.startTime, fontFamily = Heebo, fontWeight = FontWeight.Light, fontSize = 72.sp, lineHeight = 74.sp, color = p.Ink)
        }
        if (s.endTime != null) Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(bottom = 14.dp).padding(4.dp)) {
            Text("עד ${s.endTime}", style = MaterialTheme.typography.titleLarge, color = p.Ink)
            Text("פנגו תסיים לבד", style = MaterialTheme.typography.bodySmall, color = p.Sub)
        }
    }
    Gap(6.dp)
    // The wait until it starts, in amber; a running parking fills in the highlight color.
    Timeline(s.fraction, p.Amber)
    Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Text("עוד לא משלמים", style = MaterialTheme.typography.bodySmall, color = p.Sub, modifier = Modifier.weight(1f))
        Text(s.waitText, style = MaterialTheme.typography.bodySmall, color = p.Sub)
    }
    if (!s.alerting) {
        Gap(12.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = p.Amber, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("אם תיסע לפני ${s.startTime}, אזכיר לך לבטל", style = MaterialTheme.typography.bodyMedium, color = p.Ink)
        }
    }
    Gap(16.dp)
    PrimaryButton("פתח את פנגו", Icons.AutoMirrored.Rounded.OpenInNew, height = 58.dp, onClick = a.openPango)
    Gap(10.dp)
    SecondaryButton("ביטלתי את התזמון", onClick = a.stopped)
}

@Composable
private fun ColumnScope.MapIdle(s: MainState, a: MainActions, status: StatusStyle) {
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
        WeekChart(s.weekBars, s.todayIndex, base = if (p.isDark) p.Line else Color(0xFFD9E1EA))
    }
    Gap(16.dp)
    ReadyStatus(s, status)
    Gap(18.dp)
    SecondaryButton("התחלתי חניה (סימון ידני)", onClick = a.startManual)
}

