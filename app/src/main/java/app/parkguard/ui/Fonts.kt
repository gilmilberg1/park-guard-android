package app.parkguard.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.parkguard.R

// Kept in their own file so they are ready before any palette that names them.

val Heebo = FontFamily(
    Font(R.font.heebo_light, FontWeight.Light),
    Font(R.font.heebo_regular, FontWeight.Normal),
    Font(R.font.heebo_medium, FontWeight.Medium),
    Font(R.font.heebo_semibold, FontWeight.SemiBold),
    Font(R.font.heebo_bold, FontWeight.Bold),
    Font(R.font.heebo_extrabold, FontWeight.ExtraBold),
)

val Rubik = FontFamily(
    Font(R.font.rubik_regular, FontWeight.Normal),
    Font(R.font.rubik_medium, FontWeight.Medium),
    Font(R.font.rubik_bold, FontWeight.Bold),
    Font(R.font.rubik_black, FontWeight.Black),
)

val FrankRuhl = FontFamily(
    Font(R.font.frank_regular, FontWeight.Normal),
    Font(R.font.frank_bold, FontWeight.Bold),
    Font(R.font.frank_black, FontWeight.Black),
)

val SpaceMono = FontFamily(Font(R.font.spacemono_bold, FontWeight.Bold))
