package com.alamiin345.cafepos.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.alamiin345.cafepos.R

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(
        fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFeatureSettings = "tnum",
    )

val Typography = Typography(
    displayLarge = style(52, 58, FontWeight.Bold),
    displayMedium = style(48, 54, FontWeight.Bold),
    headlineSmall = style(24, 30, FontWeight.Bold),
    titleLarge = style(20, 26, FontWeight.Bold),
    titleMedium = style(16, 22, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 22),
    bodyMedium = style(15, 22),
    bodySmall = style(14, 20),
    labelLarge = style(16, 22, FontWeight.SemiBold),
    labelMedium = style(15, 20, FontWeight.SemiBold),
    labelSmall = style(13, 18, FontWeight.SemiBold),
)
