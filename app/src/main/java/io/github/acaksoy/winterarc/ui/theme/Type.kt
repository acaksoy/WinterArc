package io.github.acaksoy.winterarc.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.acaksoy.winterarc.R

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

private fun heading(size: Int, line: Int) = TextStyle(
    fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = line.sp,
)

private fun body(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Inter, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
)

val WaTypography = Typography(
    displayLarge = heading(48, 52),   // workout timer
    headlineLarge = heading(34, 40),  // screen titles ("Workout plans")
    headlineMedium = heading(28, 34),
    headlineSmall = heading(22, 28),
    titleLarge = heading(20, 26),     // card titles ("Push Day")
    titleMedium = body(16, 22, FontWeight.SemiBold),
    titleSmall = body(14, 20, FontWeight.SemiBold),
    bodyLarge = body(16, 22),
    bodyMedium = body(14, 20),
    bodySmall = body(12, 16),
    labelLarge = body(15, 20, FontWeight.SemiBold), // buttons
    labelMedium = body(13, 18, FontWeight.Medium),
    labelSmall = body(11, 14, FontWeight.SemiBold),
)
