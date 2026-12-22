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

enum class Look { Classic, Ticket, Bold, Map }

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

/** Light idea 1: a paper parking ticket. Serif headings, typewriter numbers, a rubber stamp. */
val TicketPalette = PgPalette(
    name = "כרטיס", isDark = false,
    Bg = Color(0xFFE8E4DC), Surface = Color(0xFFFFFDF8), Surface2 = Color(0xFFF0ECE3), Line = Color(0xFFD6CFC2),
    Ink = Color(0xFF14243B), Sub = Color(0xFF5B6372), Muted = Color(0xFF999890),
    Accent = Color(0xFF1B3A5C), AccentDim = Color(0xFFE0E7EF), OnAccent = Color(0xFFFFFFFF),
    Highlight = Color(0xFFBE7A1E), HighlightDim = Color(0xFFF7EAD2), Timer = Color(0xFF14243B),
    Amber = Color(0xFFA15C07), AmberDim = Color(0xFFF7EAD2), Red = Color(0xFFC92A2A), RedDim = Color(0xFFFBE1E1),
    cardShadow = 2.dp, look = Look.Ticket, radius = 10.dp, buttonRadius = 10.dp,
    headFont = FrankRuhl, numFont = SpaceMono, numWeight = FontWeight.Bold,
)

/** Light idea 2: bold blocks. Thick ink outlines, hard shadows, loud colors, chunky type. */
val BoldPalette = PgPalette(
    name = "בלוקים", isDark = false,
    Bg = Color(0xFFFFF4DC), Surface = Color(0xFFFFFFFF), Surface2 = Color(0xFFFFE7B0), Line = Color(0xFF12233D),
    Ink = Color(0xFF12233D), Sub = Color(0xFF45506A), Muted = Color(0xFF7A8296),
    Accent = Color(0xFF1B3A5C), AccentDim = Color(0xFFD6EAF6), OnAccent = Color(0xFFFFFFFF),
    Highlight = Color(0xFF1B3A5C), HighlightDim = Color(0xFFBFE0F3), Timer = Color(0xFF12233D),
    Amber = Color(0xFFC25E00), AmberDim = Color(0xFFFFE0B8), Red = Color(0xFFD92D2D), RedDim = Color(0xFFFFD6D6),
    look = Look.Bold, radius = 16.dp, outline = 2.5.dp, hardShadow = 5.dp, buttonRadius = 14.dp,
    headFont = Rubik, bodyFont = Rubik, numFont = Rubik, numWeight = FontWeight.Black,
)

/** Light idea 3: the map. Where you parked is the screen; everything else sits on a sheet over it. */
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
    // Serif and chunky heads read better a step heavier.
    val semi = if (h == Heebo) FontWeight.SemiBold else FontWeight.Bold
    val bold = if (h == Rubik) FontWeight.Black else FontWeight.Bold
    return Typography(
        displayLarge = style(n, 104, p.numWeight, 104, -2.0),
        displayMedium = style(n, 56, p.numWeight, 60, -1.0),
        headlineLarge = style(h, 30, bold, 36),
        headlineMedium = style(h, 26, bold, 32),
        headlineSmall = style(h, 22, bold, 28),
        titleLarge = style(h, 20, semi, 26),
        titleMedium = style(h, 17, semi, 24),
        titleSmall = style(b, 15, if (b == Heebo) FontWeight.SemiBold else FontWeight.Medium, 20),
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
fun paletteFor(mode: String, light: PgPalette = PaperPalette): PgPalette = when (mode) {
    "dark" -> DarkPalette
    "light" -> light
    else -> if (isSystemInDarkTheme()) DarkPalette else light
}

/** Always right to left, because the whole app is in Hebrew. */
@Composable
fun ParkGuardTheme(palette: PgPalette = DarkPalette, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme(palette), typography = typography(palette), shapes = PgShapes) {
        CompositionLocalProvider(LocalPg provides palette, LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
