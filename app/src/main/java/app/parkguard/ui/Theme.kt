package app.parkguard.ui

import androidx.compose.foundation.isSystemInDarkTheme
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
)

val DarkPalette = PgPalette(
    name = "לילה", isDark = true,
    Bg = Color(0xFF0C1012), Surface = Color(0xFF151B1E), Surface2 = Color(0xFF1F272B), Line = Color(0xFF2A3338),
    Ink = Color(0xFFE8EEF0), Sub = Color(0xFF94A0A6), Muted = Color(0xFF6B777D),
    Accent = Color(0xFF5EEAD4), AccentDim = Color(0xFF123C37), OnAccent = Color(0xFF0C1012),
    Highlight = Color(0xFF5EEAD4), HighlightDim = Color(0xFF123C37), Timer = Color(0xFF5EEAD4),
    Amber = Color(0xFFFFB84D), AmberDim = Color(0xFF33260F), Red = Color(0xFFFF5C5C), RedDim = Color(0xFF3D1418),
    glow = true,
)

/** Light A: warm paper, deep teal, soft shadows. */
val PaperPalette = PgPalette(
    name = "נייר", isDark = false,
    Bg = Color(0xFFF6F3EE), Surface = Color(0xFFFFFFFF), Surface2 = Color(0xFFEFEAE2), Line = Color(0xFFE4DED4),
    Ink = Color(0xFF1E2320), Sub = Color(0xFF6A6F69), Muted = Color(0xFF9A9C95),
    Accent = Color(0xFF0F6E64), AccentDim = Color(0xFFDCEDE8), OnAccent = Color(0xFFFFFFFF),
    Highlight = Color(0xFF0F6E64), HighlightDim = Color(0xFFDCEDE8), Timer = Color(0xFF1E2320),
    Amber = Color(0xFFB0680A), AmberDim = Color(0xFFFAEEDB), Red = Color(0xFFC8372D), RedDim = Color(0xFFFBE4E0),
    cardShadow = 3.dp,
)

/** Light B: cool and airy, clear blue, tonal cards without shadows. */
val IcePalette = PgPalette(
    name = "קרח", isDark = false,
    Bg = Color(0xFFF2F5FA), Surface = Color(0xFFFFFFFF), Surface2 = Color(0xFFE5ECF7), Line = Color(0xFFDCE3EE),
    Ink = Color(0xFF131A2A), Sub = Color(0xFF5A6478), Muted = Color(0xFF8A93A5),
    Accent = Color(0xFF2457D6), AccentDim = Color(0xFFDFE8FC), OnAccent = Color(0xFFFFFFFF),
    Highlight = Color(0xFF2457D6), HighlightDim = Color(0xFFDFE8FC), Timer = Color(0xFF2457D6),
    Amber = Color(0xFFB26A00), AmberDim = Color(0xFFFDF0DA), Red = Color(0xFFD23B3B), RedDim = Color(0xFFFCE5E5),
)

/** Light C: white, black type and buttons, a touch of gold, hairlines instead of cards. */
val MonoPalette = PgPalette(
    name = "שחור-זהב", isDark = false,
    Bg = Color(0xFFFFFFFF), Surface = Color(0xFFFFFFFF), Surface2 = Color(0xFFF4F3EF), Line = Color(0xFFE6E4DE),
    Ink = Color(0xFF111111), Sub = Color(0xFF6B6B6B), Muted = Color(0xFF9E9E9E),
    Accent = Color(0xFF111111), AccentDim = Color(0xFFF4F3EF), OnAccent = Color(0xFFFFFFFF),
    Highlight = Color(0xFFA9814A), HighlightDim = Color(0xFFF5EEE2), Timer = Color(0xFF111111),
    Amber = Color(0xFFA9814A), AmberDim = Color(0xFFF5EEE2), Red = Color(0xFFC0392B), RedDim = Color(0xFFFBE7E4),
    cardBorder = true,
)

val LocalPg = staticCompositionLocalOf { DarkPalette }

/** The current palette. Read it outside Canvas blocks, which are not composable. */
val Pg: PgPalette
    @Composable @ReadOnlyComposable get() = LocalPg.current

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
fun paletteFor(mode: String, light: PgPalette = PaperPalette): PgPalette = when (mode) {
    "dark" -> DarkPalette
    "light" -> light
    else -> if (isSystemInDarkTheme()) DarkPalette else light
}

/** Always right to left, because the whole app is in Hebrew. */
@Composable
fun ParkGuardTheme(palette: PgPalette = DarkPalette, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme(palette), typography = PgTypography, shapes = PgShapes) {
        CompositionLocalProvider(LocalPg provides palette, LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
