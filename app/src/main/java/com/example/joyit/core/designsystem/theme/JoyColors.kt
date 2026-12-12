package com.example.joyit.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class JoyUiStyle(
    val title: String,
    val subtitle: String,
) {
    GLASS("Liquid Glass", "Frosted translucent layers"),
    NEUMORPH("Solid Neumorph", "Tactile elevated matte UI"),
    NOTHING("Nothing UI", "Minimalist monochrome dot-matrix"),
}

@Immutable
data class JoyColors(
    val isLight: Boolean,
    val uiStyle: JoyUiStyle = JoyUiStyle.GLASS,
    val background: Color,
    val backgroundSecondary: Color,
    val backgroundTertiary: Color,
    val glassPrimary: Color,
    val glassElevated: Color,
    val glassFloating: Color,
    val glassOverlay: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textDisabled: Color,
    val iconPrimary: Color,
    val iconSecondary: Color,
    val iconDisabled: Color,
    val dividerPrimary: Color,
    val dividerSecondary: Color,
    val videoCanvas: Color,
    val progressActive: Color,
    val progressTrack: Color,
    val bufferTrack: Color,
    val controlGlass: Color,
    val shadow: Color,
    val scrim: Color,
    val onVideo: Color,
    val onVideoMuted: Color,
    val onVideoTrack: Color,
    val onVideoBuffer: Color,
    val accentStart: Color = Color(0xFF9B7CF7),
    val accentEnd: Color = Color(0xFFB79CFF),
    val accentGlow: Color = Color(0xFFA78BFA),
    val iconGlassFill: Color = Color(0xFFE5DCFE).copy(alpha = 0.68f),
    val iconGlassBorder: Color = Color.White.copy(alpha = 0.90f),
    val barFill: Color = Color.White.copy(alpha = 0.52f),
    val barIdle: Color = Color(0xFF5A5270),
    val barText: Color = Color(0xFF211C33),
    val restingPillFill: Color = Color(0xFFB79CFF).copy(alpha = 0.24f),
    val backdropStops: List<Pair<Float, Color>> = JoyPalette.backdropLight,
    val playerStops: List<Pair<Float, Color>> = JoyPalette.playerLight,
    val playerTintStrength: Float = 0.34f,
    val videoSeekActive: Color = Color(0xFFB79CFF),
    val neuCanvas: Color = Color(0xFFE6E9EF),
    val neuSurface: Color = Color(0xFFE6E9EF),
    val neuInset: Color = Color(0xFFDCE0E8),
    val neuShadowLight: Color = Color.White,
    val neuShadowDark: Color = Color(0xFFC1C7D4),
    val nothingCanvas: Color = Color(0xFFF3F3F5),
    val nothingSurface: Color = Color(0xFFFFFFFF),
    val nothingSurfaceElevated: Color = Color(0xFFEAEAEF),
    val nothingBorder: Color = Color(0xFFD9D9DF),
    val nothingDot: Color = Color(0xFFC6C6CE),
) {
    val isGlass: Boolean
        get() = uiStyle == JoyUiStyle.GLASS

    val isNeumorph: Boolean
        get() = uiStyle == JoyUiStyle.NEUMORPH

    val isNothing: Boolean
        get() = uiStyle == JoyUiStyle.NOTHING

    val neuSurfaceElevated: Color
        get() = neuSurface
}

val LightJoyColors = JoyColors(
    isLight = true,
    background = Color(0xFFFAF7FF),
    backgroundSecondary = Color(0xFFF4EEFE),
    backgroundTertiary = Color(0xFFEEE6FD),
    glassPrimary = Color.White.copy(alpha = 0.46f),
    glassElevated = Color.White.copy(alpha = 0.62f),
    glassFloating = Color.White.copy(alpha = 0.74f),
    glassOverlay = Color.White.copy(alpha = 0.26f),
    glassBorder = Color.White.copy(alpha = 0.86f),
    glassHighlight = Color.White.copy(alpha = 0.56f),
    textPrimary = Color(0xFF211C33),
    textSecondary = Color(0xFF665F7D),
    textTertiary = Color(0xFF968FAD),
    textDisabled = Color(0xFFB9B3CC),
    iconPrimary = Color(0xFF282140),
    iconSecondary = Color(0xFF70688A),
    iconDisabled = Color(0xFFB9B3CC),
    dividerPrimary = Color(0xFFE5E0F2),
    dividerSecondary = Color(0xFFEEEAF8),
    videoCanvas = Color(0xFF000000),
    progressActive = Color(0xFF9B7CF7),
    progressTrack = Color(0xFFDCD6EA),
    bufferTrack = Color(0xFFC8C0DC),
    controlGlass = Color.White.copy(alpha = 0.58f),
    onVideo = Color.White,
    onVideoMuted = Color.White.copy(alpha = 0.74f),
    onVideoTrack = Color.White.copy(alpha = 0.28f),
    onVideoBuffer = Color.White.copy(alpha = 0.50f),
    shadow = Color(0xFF281E4C).copy(alpha = 0.14f),
    scrim = Color(0xFF1E1833).copy(alpha = 0.34f),
).withTheme(JoyColorPreset.ROYAL_VIOLET)

val DarkJoyColors = JoyColors(
    isLight = false,
    background = Color(0xFF13111C),
    backgroundSecondary = Color(0xFF1E192E),
    backgroundTertiary = Color(0xFF2F264A),
    glassPrimary = Color.White.copy(alpha = 0.08f),
    glassElevated = Color.White.copy(alpha = 0.13f),
    glassFloating = Color(0xFF1C1829).copy(alpha = 0.72f),
    glassOverlay = Color.White.copy(alpha = 0.05f),
    glassBorder = Color.White.copy(alpha = 0.24f),
    glassHighlight = Color.White.copy(alpha = 0.09f),
    textPrimary = Color(0xFFF8F5FF),
    textSecondary = Color(0xFFB5AEC8),
    textTertiary = Color(0xFF847D99),
    textDisabled = Color(0xFF5D5773),
    iconPrimary = Color(0xFFF5F1FF),
    iconSecondary = Color(0xFFBEB7D2),
    iconDisabled = Color(0xFF615B78),
    dividerPrimary = Color.White.copy(alpha = 0.11f),
    dividerSecondary = Color.White.copy(alpha = 0.06f),
    videoCanvas = Color(0xFF000000),
    progressActive = Color(0xFFBD9FFF),
    progressTrack = Color.White.copy(alpha = 0.26f),
    bufferTrack = Color.White.copy(alpha = 0.40f),
    controlGlass = Color.White.copy(alpha = 0.12f),
    onVideo = Color.White,
    onVideoMuted = Color.White.copy(alpha = 0.74f),
    onVideoTrack = Color.White.copy(alpha = 0.28f),
    onVideoBuffer = Color.White.copy(alpha = 0.50f),
    shadow = Color(0xFF070510).copy(alpha = 0.52f),
    scrim = Color(0xFF090712).copy(alpha = 0.56f),
).withTheme(JoyColorPreset.ROYAL_VIOLET)