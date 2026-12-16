package com.example.joyit.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.joyit.R

private val JoyGoogleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private fun downloadableFontFamily(
    googleFontName: String,
    weights: List<FontWeight>,
): FontFamily {
    val gFont = GoogleFont(name = googleFontName, bestEffort = true)
    return FontFamily(
        weights.map { weight ->
            Font(
                googleFont = gFont,
                fontProvider = JoyGoogleFontProvider,
                weight = weight,
            )
        },
    )
}

enum class JoyFontPreset(
    val title: String,
    val subtitle: String,
    val googleFontName: String?,
) {
    SYSTEM("System Default", "Native clean Android UI typeface", null),
    DOTO("Doto (Nothing Dot)", "Authentic Nothing-style dot-matrix", "Doto"),
    DOT_GOTHIC("DotGothic16", "Crisp retro pixel dot-matrix", "DotGothic16"),
    CODYSTAR("Codystar", "Light airy dotted display typeface", "Codystar"),
    INTER("Inter", "Crisp, modern high-legibility UI sans", "Inter"),
    ROBOTO("Roboto", "Classic Android Material grotesque", "Roboto"),
    POPPINS("Poppins", "Friendly geometric rounded letterforms", "Poppins"),
    MONTSERRAT("Montserrat", "Bold editorial urban geometric", "Montserrat"),
    NUNITO("Nunito", "Warm, balanced rounded humanist", "Nunito"),
    LATO("Lato", "Warm, clean & balanced modern sans", "Lato"),
    OUTFIT("Outfit", "Sleek contemporary geometric display", "Outfit"),
    MANROPE("Manrope", "Sharp modern neo-grotesque clarity", "Manrope"),
    SPACE_GROTESK("Space Grotesk", "Technical editorial geometric sans", "Space Grotesk"),
    DM_SANS("DM Sans", "Low-contrast minimal Swiss geometric", "DM Sans"),
    SPACE_MONO("Space Mono", "Retro technical monospace typeface", "Space Mono");

    val fontFamily: FontFamily
        get() = fontFamilyMap.getValue(this)
}

private fun supportedWeightsFor(preset: JoyFontPreset): List<FontWeight> = when (preset) {
    JoyFontPreset.DOT_GOTHIC -> listOf(FontWeight.Normal)
    JoyFontPreset.CODYSTAR -> listOf(FontWeight.Light, FontWeight.Normal)
    JoyFontPreset.SPACE_MONO -> listOf(FontWeight.Normal, FontWeight.Bold)
    else -> listOf(
        FontWeight.Light,
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
    )
}

private val fontFamilyMap: Map<JoyFontPreset, FontFamily> by lazy {
    JoyFontPreset.entries.associateWith { preset ->
        when (val name = preset.googleFontName) {
            null -> FontFamily.SansSerif
            else -> downloadableFontFamily(name, supportedWeightsFor(preset))
        }
    }
}

val JoyFontFamily: FontFamily = FontFamily.SansSerif

val NothingDotFontFamily: FontFamily
    get() = JoyFontPreset.DOTO.fontFamily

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

fun joyTypography(
    preset: JoyFontPreset = JoyFontPreset.SYSTEM,
    isNothing: Boolean = false,
): JoyTypography {
    val isDotPreset = preset == JoyFontPreset.DOTO ||
            preset == JoyFontPreset.DOT_GOTHIC ||
            preset == JoyFontPreset.CODYSTAR
    val isDoto = (isNothing && !isDotPreset) || preset == JoyFontPreset.DOTO
    val family = if (isNothing && !isDotPreset) {
        JoyFontPreset.DOTO.fontFamily
    } else {
        preset.fontFamily
    }

    val titleWeight = if (isDoto) FontWeight.SemiBold else FontWeight.Medium
    val bodyWeight = if (isDoto) FontWeight.Medium else FontWeight.Normal
    val smallBodyWeight = if (isDoto) FontWeight.SemiBold else FontWeight.Normal

    return JoyTypography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (isDoto) 0.sp else (-0.4).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = family,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (isDoto) 0.sp else (-0.3).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (isDoto) 0.sp else (-0.2).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = titleWeight,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = titleWeight,
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            fontWeight = bodyWeight,
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = bodyWeight,
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontSize = if (isDoto) 11.5.sp else 12.sp,
            lineHeight = 16.sp,
            fontWeight = smallBodyWeight,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
        ),
    )
}

val DefaultJoyTypography: JoyTypography by lazy {
    joyTypography(JoyFontPreset.SYSTEM)
}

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