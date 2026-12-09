package com.example.joyit.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// SF-style alternative: system sans-serif for now. A custom font can be swapped in here later.
val JoyFontFamily: FontFamily = FontFamily.SansSerif

@Immutable
data class JoyTypography(
    val displayLarge: TextStyle,
    val displayMedium: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val titleLarge: TextStyle,
    val titleMedium: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodySmall: TextStyle,
    val labelMedium: TextStyle,
)

val DefaultJoyTypography = JoyTypography(
    displayLarge = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 32.sp, lineHeight = 38.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 28.sp, lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 24.sp, lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 20.sp, lineHeight = 26.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleLarge = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 18.sp, lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 16.sp, lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 16.sp, lineHeight = 24.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 14.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 12.sp, lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontFamily = JoyFontFamily, fontSize = 12.sp, lineHeight = 16.sp,
        fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp,
    ),
)

/** Maps our scale onto Material3 so any Material component still uses JoyIT typography. */
fun JoyTypography.toMaterial(): Typography = Typography(
    displayLarge = displayLarge,
    displayMedium = displayMedium,
    headlineLarge = headlineLarge,
    headlineMedium = headlineMedium,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelMedium = labelMedium,
)