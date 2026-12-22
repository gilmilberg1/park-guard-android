package app.parkguard.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.parkguard.R

/** The "night" design (direction B): dark surfaces, mint accent, amber for "needs you", red for the alert. */
object Pg {
    val Bg = Color(0xFF0C1012)
    val Surface = Color(0xFF151B1E)
    val Surface2 = Color(0xFF1F272B)
    val Line = Color(0xFF2A3338)
    val Ink = Color(0xFFE8EEF0)
    val Sub = Color(0xFF94A0A6)
    val Muted = Color(0xFF6B777D)
    val Mint = Color(0xFF5EEAD4)
    val MintDim = Color(0xFF123C37)
    val Amber = Color(0xFFFFB84D)
    val AmberDim = Color(0xFF33260F)
    val Red = Color(0xFFFF5C5C)
    val RedDim = Color(0xFF3D1418)
    val OnAccent = Color(0xFF0C1012)
}

val Heebo = FontFamily(
    Font(R.font.heebo_light, FontWeight.Light),
    Font(R.font.heebo_regular, FontWeight.Normal),
    Font(R.font.heebo_medium, FontWeight.Medium),
    Font(R.font.heebo_semibold, FontWeight.SemiBold),
    Font(R.font.heebo_bold, FontWeight.Bold),
    Font(R.font.heebo_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, weight: FontWeight, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = Heebo, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp
)

private val PgTypography = Typography(
    displayLarge = style(104, FontWeight.Light, 104, -2.0),
    displayMedium = style(56, FontWeight.Light, 60, -1.0),
    headlineLarge = style(30, FontWeight.Bold, 36),
    headlineMedium = style(26, FontWeight.Bold, 32),
    headlineSmall = style(22, FontWeight.Bold, 28),
    titleLarge = style(20, FontWeight.SemiBold, 26),
    titleMedium = style(17, FontWeight.SemiBold, 24),
    titleSmall = style(15, FontWeight.SemiBold, 20),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(16, FontWeight.Bold, 20),
    labelMedium = style(13, FontWeight.Medium, 16),
    labelSmall = style(11, FontWeight.Medium, 14),
)

private val PgColors = darkColorScheme(
    primary = Pg.Mint,
    onPrimary = Pg.OnAccent,
    primaryContainer = Pg.MintDim,
    onPrimaryContainer = Pg.Mint,
    secondary = Pg.Mint,
    onSecondary = Pg.OnAccent,
    tertiary = Pg.Amber,
    error = Pg.Red,
    onError = Pg.OnAccent,
    errorContainer = Pg.RedDim,
    background = Pg.Bg,
    onBackground = Pg.Ink,
    surface = Pg.Bg,
    onSurface = Pg.Ink,
    surfaceVariant = Pg.Surface2,
    onSurfaceVariant = Pg.Sub,
    surfaceContainerLowest = Pg.Bg,
    surfaceContainerLow = Pg.Surface,
    surfaceContainer = Pg.Surface,
    surfaceContainerHigh = Pg.Surface2,
    surfaceContainerHighest = Pg.Surface2,
    outline = Pg.Line,
    outlineVariant = Pg.Line,
)

private val PgShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

/** Always right to left, because the whole app is in Hebrew. */
@Composable
fun ParkGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PgColors, typography = PgTypography, shapes = PgShapes) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
