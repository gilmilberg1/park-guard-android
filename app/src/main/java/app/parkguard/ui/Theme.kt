package app.parkguard.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.parkguard.R

/** One look of the app. Dark is the "night" design; the light ones are separate designs, not inverted dark. */
data class PgPalette(
    val name: String,
    val isDark: Boolean,
    val Bg: Color,
    val Surface: Color,
    val Surface2: Color,
    val Line: Color,
    val Ink: Color,
    val Sub: Color,
    val Muted: Color,
    /** Buttons and links. */
    val Accent: Color,
    val AccentDim: Color,
    val OnAccent: Color,
    /** Live things: the timer, rings, the timeline, the "active" chip. */
    val Highlight: Color,
    val HighlightDim: Color,
    val Timer: Color,
    val Amber: Color,
    val AmberDim: Color,
    val Red: Color,
    val RedDim: Color,
    val cardShadow: Dp = 0.dp,
    val cardBorder: Boolean = false,
    val glow: Boolean = false,
    /** Which layout language the main screen uses. */
    val look: Look = Look.Classic,
    /** Card corner radius. */
    val radius: Dp = 22.dp,
    /** A solid ink outline around cards and buttons (0 = none). */
    val outline: Dp = 0.dp,
    /** A solid, unblurred ink shadow offset down and to the left (0 = none). */
    val hardShadow: Dp = 0.dp,
    /** Button corner radius; null = fully round. */
    val buttonRadius: Dp? = null,
    val headFont: FontFamily = Heebo,
    val bodyFont: FontFamily = Heebo,
    val numFont: FontFamily = Heebo,
    val numWeight: FontWeight = FontWeight.Light,
)

enum class Look { Classic, Map }

val DarkPalette = PgPalette(
    name = "לילה", isDark = true,
    Bg = Color(0xFF0C1012), Surface = Color(0xFF151B1E), Surface2 = Color(0xFF1F272B), Line = Color(0xFF2A3338),
    Ink = Color(0xFFE8EEF0), Sub = Color(0xFF94A0A6), Muted = Color(0xFF6B777D),
    Accent = Color(0xFF5EEAD4), AccentDim = Color(0xFF123C37), OnAccent = Color(0xFF0C1012),
    Highlight = Color(0xFF5EEAD4), HighlightDim = Color(0xFF123C37), Timer = Color(0xFF5EEAD4),
    Amber = Color(0xFFFFB84D), AmberDim = Color(0xFF33260F), Red = Color(0xFFFF5C5C), RedDim = Color(0xFF3D1418),
    glow = true, look = Look.Map,
)






/** The light look: the map. Where you parked is the screen; everything else sits on a sheet over it. */
val MapPalette = PgPalette(
    name = "מפה", isDark = false,
    Bg = Color(0xFFF2EFE8), Surface = Color(0xFFFFFFFF), Surface2 = Color(0xFFF0F3F6), Line = Color(0xFFE2E6EB),
    Ink = Color(0xFF14243B), Sub = Color(0xFF5A6676), Muted = Color(0xFF95A0AC),
    Accent = Color(0xFF1B3A5C), AccentDim = Color(0xFFE0E8F1), OnAccent = Color(0xFFFFFFFF),
    Highlight = Color(0xFF2B86BE), HighlightDim = Color(0xFFDCEEF8), Timer = Color(0xFF14243B),
    Amber = Color(0xFFC26A00), AmberDim = Color(0xFFFDEFD9), Red = Color(0xFFDC2626), RedDim = Color(0xFFFDE2E2),
    cardShadow = 4.dp, look = Look.Map, radius = 24.dp,
)

val LocalPg = staticCompositionLocalOf { DarkPalette }

/** The current palette. Read it outside Canvas blocks, which are not composable. */
val Pg: PgPalette
    @Composable @ReadOnlyComposable get() = LocalPg.current





private fun style(f: FontFamily, size: Int, weight: FontWeight, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = f, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp
)

private fun typography(p: PgPalette): Typography {
    val h = p.headFont
    val b = p.bodyFont
    val n = p.numFont
    val semi = FontWeight.SemiBold
    val bold = FontWeight.Bold
    return Typography(
        displayLarge = style(n, 104, p.numWeight, 104, -2.0),
        displayMedium = style(n, 56, p.numWeight, 60, -1.0),
        headlineLarge = style(h, 30, bold, 36),
        headlineMedium = style(h, 26, bold, 32),
        headlineSmall = style(h, 22, bold, 28),
        titleLarge = style(h, 20, semi, 26),
        titleMedium = style(h, 17, semi, 24),
        titleSmall = style(b, 15, FontWeight.SemiBold, 20),
        bodyLarge = style(b, 16, FontWeight.Normal, 24),
        bodyMedium = style(b, 14, FontWeight.Normal, 20),
        bodySmall = style(b, 12, FontWeight.Normal, 16),
        labelLarge = style(b, 16, FontWeight.Bold, 20),
        labelMedium = style(b, 13, FontWeight.Medium, 16),
        labelSmall = style(b, 11, FontWeight.Medium, 14),
    )
}

private fun scheme(p: PgPalette) = if (p.isDark) darkColorScheme(
    primary = p.Accent, onPrimary = p.OnAccent, primaryContainer = p.AccentDim, onPrimaryContainer = p.Accent,
    secondary = p.Accent, onSecondary = p.OnAccent, tertiary = p.Amber, error = p.Red, onError = p.OnAccent,
    errorContainer = p.RedDim, background = p.Bg, onBackground = p.Ink, surface = p.Bg, onSurface = p.Ink,
    surfaceVariant = p.Surface2, onSurfaceVariant = p.Sub, surfaceContainerLowest = p.Bg, surfaceContainerLow = p.Surface,
    surfaceContainer = p.Surface, surfaceContainerHigh = p.Surface2, surfaceContainerHighest = p.Surface2,
    outline = p.Line, outlineVariant = p.Line,
) else lightColorScheme(
    primary = p.Accent, onPrimary = p.OnAccent, primaryContainer = p.AccentDim, onPrimaryContainer = p.Accent,
    secondary = p.Accent, onSecondary = p.OnAccent, tertiary = p.Amber, error = p.Red, onError = p.OnAccent,
    errorContainer = p.RedDim, background = p.Bg, onBackground = p.Ink, surface = p.Bg, onSurface = p.Ink,
    surfaceVariant = p.Surface2, onSurfaceVariant = p.Sub, surfaceContainerLowest = p.Bg, surfaceContainerLow = p.Surface,
    surfaceContainer = p.Surface, surfaceContainerHigh = p.Surface2, surfaceContainerHighest = p.Surface2,
    outline = p.Line, outlineVariant = p.Line,
)

private val PgShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

/** "system", "dark" or "light", as saved in the settings. */
@Composable
fun paletteFor(mode: String, light: PgPalette = MapPalette): PgPalette = when (mode) {
    "dark" -> DarkPalette
    "light" -> light
    else -> if (isSystemInDarkTheme()) DarkPalette else light
}

/** Always right to left, because the whole app is in Hebrew. */
@Composable
fun ParkGuardTheme(palette: PgPalette = DarkPalette, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = palette.Bg.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = palette.Surface.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !palette.isDark
                isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }
    MaterialTheme(colorScheme = scheme(palette), typography = typography(palette), shapes = PgShapes) {
        CompositionLocalProvider(LocalPg provides palette, LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
