package com.jeda.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = 0.sp)

val Typography = Typography(
    headlineMedium = type(26, 32, FontWeight.SemiBold),
    headlineSmall = type(24, 30, FontWeight.SemiBold),
    titleLarge = type(22, 28, FontWeight.SemiBold),
    titleMedium = type(18, 24, FontWeight.SemiBold),
    bodyLarge = type(16, 22), bodyMedium = type(14, 20), bodySmall = type(13, 18),
    labelLarge = type(14, 19, FontWeight.Medium), labelMedium = type(13, 18, FontWeight.Medium),
    labelSmall = type(12, 16, FontWeight.Medium)
)
