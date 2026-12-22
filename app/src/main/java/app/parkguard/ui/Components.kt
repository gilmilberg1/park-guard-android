package app.parkguard.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import app.parkguard.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A solid ink shadow behind the shape, offset down and to the left, for the bold look. */
fun Modifier.hardShadow(p: PgPalette, shape: Shape): Modifier =
    if (p.hardShadow <= 0.dp) this else drawBehind {
        val o = p.hardShadow.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        translate(-o, o) { drawOutline(outline, p.Ink) }
    }

/** The ink outline of the bold look, or nothing. */
fun Modifier.inkOutline(p: PgPalette, shape: Shape): Modifier =
    if (p.outline <= 0.dp) this else border(p.outline, p.Ink, shape)

/** The app mark: gil's icon (navy square, the P ribbon with a shield, the car driving off). */
@Composable
fun Logo(size: Dp = 32.dp) {
    Image(
        painterResource(R.drawable.brand_mark), contentDescription = null,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.22f))
    )
}

/** Page header: logo and title on the right, settings on the left. */
@Composable
fun TopBar(title: String, onSettings: (() -> Unit)? = null, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Logo(34.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Pg.Ink, modifier = Modifier.weight(1f))
        if (onSettings != null) {
            val p = Pg
            if (p.outline > 0.dp) {
                val shape = RoundedCornerShape(14.dp)
                Box(
                    Modifier.size(44.dp).hardShadow(p, shape).clip(shape).background(p.Surface)
                        .inkOutline(p, shape).then(if (p.outline > 0.dp) Modifier else Modifier.border(1.dp, p.Line, shape))
                        .clickable { onSettings() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.Settings, contentDescription = "הגדרות", tint = p.Ink, modifier = Modifier.size(22.dp)) }
            } else {
                FilledTonalIconButton(
                    onClick = onSettings,
                    modifier = Modifier.size(44.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = Pg.Surface2, contentColor = Pg.Ink)
                ) { Icon(Icons.Outlined.Settings, contentDescription = "הגדרות", modifier = Modifier.size(22.dp)) }
            }
        }
        if (onBack != null) {
            Text("סגור", style = MaterialTheme.typography.titleSmall, color = Pg.Accent,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onBack() }.padding(8.dp))
        }
    }
}

@Composable
fun Chip(text: String, bg: Color = Pg.HighlightDim, fg: Color = Pg.Highlight, dot: Boolean = true) {
    val p = Pg
    Row(
        Modifier.clip(CircleShape).background(bg).inkOutline(p, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(fg))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

@Composable
fun PrimaryButton(text: String, icon: ImageVector? = null, color: Color = Pg.Accent, height: Dp = 58.dp, onClick: () -> Unit) {
    val p = Pg
    val shape = RoundedCornerShape(p.buttonRadius ?: (height / 2))
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(height).hardShadow(p, shape),
        shape = shape,
        border = if (p.outline > 0.dp) BorderStroke(p.outline, p.Ink) else null,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Pg.OnAccent),
        contentPadding = PaddingValues(horizontal = 20.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 17.sp))
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier.fillMaxWidth(), height: Dp = 54.dp, filled: Boolean = false, onClick: () -> Unit) {
    val p = Pg
    val shape = RoundedCornerShape(p.buttonRadius ?: (height / 2))
    if (filled) {
        Button(
            onClick = onClick, modifier = modifier.height(height).hardShadow(p, shape), shape = shape,
            border = if (p.outline > 0.dp) BorderStroke(p.outline, p.Ink) else null,
            colors = ButtonDefaults.buttonColors(containerColor = Pg.Surface2, contentColor = Pg.Ink)
        ) { Text(text, style = MaterialTheme.typography.titleSmall) }
    } else {
        OutlinedButton(
            onClick = onClick, modifier = modifier.height(height).hardShadow(p, shape), shape = shape,
            border = BorderStroke(if (p.outline > 0.dp) p.outline else 1.5.dp, if (p.outline > 0.dp) p.Ink else Pg.Line),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Pg.Ink, containerColor = if (p.outline > 0.dp) p.Surface else Color.Transparent)
        ) { Text(text, style = MaterialTheme.typography.titleSmall) }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = Pg.Sub,
        modifier = Modifier.padding(top = 26.dp, bottom = 10.dp))
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    bg: Color = Pg.Surface,
    border: Color? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = Pg
    val shape = RoundedCornerShape(p.radius)
    var m = modifier.fillMaxWidth().hardShadow(p, shape)
    if (p.cardShadow > 0.dp && bg == p.Surface) m = m.shadow(p.cardShadow, shape, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
    m = m.clip(shape).background(bg)
    when {
        border != null -> m = m.border(maxOf(1.5.dp, p.outline), border, shape)
        p.outline > 0.dp -> m = m.inkOutline(p, shape)
        p.cardBorder && bg == p.Surface -> m = m.border(1.dp, p.Line, shape)
    }
    Column(m.padding(padding), content = content)
}

/** A circle with an icon inside, used at the start of list rows. */
@Composable
fun IconBadge(icon: ImageVector, tint: Color = Pg.Accent, bg: Color = Pg.Surface2, size: Dp = 42.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun ListRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    iconTint: Color = Pg.Accent,
    titleColor: Color = Pg.Ink,
    oneLine: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    var m = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
    if (onClick != null) m = m.clickable { onClick() }
    Row(m.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            IconBadge(icon, iconTint)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = titleColor,
                maxLines = if (oneLine) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Pg.Sub)
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

@Composable
fun PgSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Pg.OnAccent, checkedTrackColor = Pg.Accent,
            uncheckedThumbColor = Pg.Sub, uncheckedTrackColor = Pg.Surface2, uncheckedBorderColor = Pg.Line
        )
    )
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Pg.Line))
}

/** Icon in a ring: a mint ring when the signal is live, a quiet track when it isn't. */
@Composable
fun StatusRing(icon: ImageVector, label: String, value: String, on: Boolean, modifier: Modifier = Modifier) {
    val ring = if (on) Pg.Highlight else Pg.Surface2
    val tint = if (on) Pg.Highlight else Pg.Sub
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(72.dp)) {
                drawCircle(ring, radius = size.minDimension / 2 - 2.dp.toPx(), style = Stroke(3.dp.toPx()))
            }
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Pg.Sub, textAlign = TextAlign.Center)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Pg.Ink, textAlign = TextAlign.Center)
    }
}

/** A thin bar from parking start to Pango's end time, filling from the right (start). */
@Composable
fun Timeline(fraction: Float) {
    val track = Pg.Surface2
    val fill = Pg.Highlight
    Canvas(Modifier.fillMaxWidth().height(8.dp)) {
        val r = CornerRadius(size.height / 2, size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            val w = maxOf(size.width * f, size.height)
            // Right to left: the filled part starts at the right edge.
            drawRoundRect(fill, topLeft = Offset(size.width - w, 0f), size = Size(w, size.height), cornerRadius = r)
        }
    }
}

@Composable
fun Footnote(text: String, color: Color = Pg.Muted) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = color, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

val PagePadding = PaddingValues(horizontal = 20.dp)
val ButtonsGap = Arrangement.spacedBy(10.dp)
