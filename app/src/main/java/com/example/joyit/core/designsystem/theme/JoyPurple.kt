package com.example.joyit.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * ===================================================================================
 * 27 Curated Theme Presets for Liquid Glass, Solid Neumorph & Nothing UI.
 * Can be picked independently for Light/Dark Surface AND Button/Accent Color.
 * ===================================================================================
 */
enum class JoyColorPreset(
    val title: String,
    val subtitle: String,
    val previewLight: Color,
    val previewDark: Color,
    val lightSurfaceLabel: String,
    val darkSurfaceLabel: String,
    val accentLabel: String,
) {
    HOODIE_ORANGE(
        title = "Orange Hoodie",
        subtitle = "Pure hoodie orange & crisp white",
        previewLight = Color(0xFFFF6A00),
        previewDark = Color(0xFFFF8826),
        lightSurfaceLabel = "Orange White",
        darkSurfaceLabel = "Orange Dark",
        accentLabel = "Hoodie Orange",
    ),
    NOTHING_RED(
        title = "Nothing Red",
        subtitle = "Minimalist monochrome & crimson",
        previewLight = Color(0xFFD71921),
        previewDark = Color(0xFFD71921),
        lightSurfaceLabel = "Pure Paper",
        darkSurfaceLabel = "OLED Black",
        accentLabel = "Nothing Red",
    ),
    VERMILION_STUDIO(
        title = "Vermilion",
        subtitle = "Obsidian & warm paper with vermilion red",
        previewLight = Color(0xFFD92614),
        previewDark = Color(0xFFE63218),
        lightSurfaceLabel = "Vermilion",
        darkSurfaceLabel = "Vermilion",
        accentLabel = "Vermilion Red",
    ),
    CORAL_STUDIO(
        title = "Coral Studio",
        subtitle = "Matte studio surface & signature coral",
        previewLight = Color(0xFFF35627),
        previewDark = Color(0xFFF35627),
        lightSurfaceLabel = "Main Studio Grey",
        darkSurfaceLabel = "Main Matte Charcoal",
        accentLabel = "Main Coral",
    ),
    ELECTRIC_BLUE(
        title = "Electric Blue",
        subtitle = "Cool studio matte & vibrant indigo blue",
        previewLight = Color(0xFF5265F5),
        previewDark = Color(0xFF6B7CFF),
        lightSurfaceLabel = "Cloud Studio",
        darkSurfaceLabel = "Carbon Slate",
        accentLabel = "Electric Blue",
    ),
    SOFT_LAVENDER(
        title = "Lavender",
        subtitle = "Airy pastel violet",
        previewLight = Color(0xFFB59CFF),
        previewDark = Color(0xFF9E84FF),
        lightSurfaceLabel = "Soft Lavender",
        darkSurfaceLabel = "Twilight Plum",
        accentLabel = "Lavender",
    ),
    ROYAL_VIOLET(
        title = "Purple",
        subtitle = "Rich velvet amethyst",
        previewLight = Color(0xFF8B5CF6),
        previewDark = Color(0xFFA855F7),
        lightSurfaceLabel = "Amethyst Mist",
        darkSurfaceLabel = "Velvet Dark",
        accentLabel = "Royal Violet",
    ),
    PERIWINKLE_MIST(
        title = "Periwinkle",
        subtitle = "Cool twilight blue-violet",
        previewLight = Color(0xFF8FA8FF),
        previewDark = Color(0xFF849BFF),
        lightSurfaceLabel = "Periwinkle",
        darkSurfaceLabel = "Dusk Navy",
        accentLabel = "Periwinkle",
    ),
    OCEAN_BLUE(
        title = "Ocean Blue",
        subtitle = "Crisp cobalt & azure",
        previewLight = Color(0xFF3B82F6),
        previewDark = Color(0xFF60A5FA),
        lightSurfaceLabel = "Sky Mist",
        darkSurfaceLabel = "Deep Ocean",
        accentLabel = "Ocean Blue",
    ),
    GLACIER_SKY(
        title = "Sky Cyan",
        subtitle = "Bright ice cyan",
        previewLight = Color(0xFF0EA5E9),
        previewDark = Color(0xFF38BDF8),
        lightSurfaceLabel = "Ice Silver",
        darkSurfaceLabel = "Arctic Charcoal",
        accentLabel = "Cyan",
    ),
    AURORA_MINT(
        title = "Mint",
        subtitle = "Fresh seafoam sage",
        previewLight = Color(0xFF10B981),
        previewDark = Color(0xFF34D399),
        lightSurfaceLabel = "Soft Mint",
        darkSurfaceLabel = "Deep Moss",
        accentLabel = "Aurora Mint",
    ),
    SUNSET_ORANGE(
        title = "Tangerine",
        subtitle = "Warm tangerine amber",
        previewLight = Color(0xFFF97316),
        previewDark = Color(0xFFFB923C),
        lightSurfaceLabel = "Warm Apricot",
        darkSurfaceLabel = "Roasted Umber",
        accentLabel = "Tangerine",
    ),
    PEACH_VELVET(
        title = "Peach",
        subtitle = "Soft sunset coral",
        previewLight = Color(0xFFF69E80),
        previewDark = Color(0xFFEA967A),
        lightSurfaceLabel = "Blush Clay",
        darkSurfaceLabel = "Warm Cocoa",
        accentLabel = "Peach",
    ),
    ORCHID_ROSE(
        title = "Rose",
        subtitle = "Gentle blush lilac",
        previewLight = Color(0xFFEC7EC4),
        previewDark = Color(0xFFE48AC4),
        lightSurfaceLabel = "Rose Pearl",
        darkSurfaceLabel = "Dusky Orchid",
        accentLabel = "Orchid Rose",
    ),
    CRIMSON_RUBY(
        title = "Ruby Red",
        subtitle = "Vibrant cherry glow",
        previewLight = Color(0xFFEF4466),
        previewDark = Color(0xFFF87185),
        lightSurfaceLabel = "Soft Quartz",
        darkSurfaceLabel = "Crimson Dark",
        accentLabel = "Ruby Red",
    ),
    AMBER_GOLD(
        title = "Gold",
        subtitle = "Warm honey champagne",
        previewLight = Color(0xFFEAB308),
        previewDark = Color(0xFFFACC15),
        lightSurfaceLabel = "Champagne",
        darkSurfaceLabel = "Bronze Matte",
        accentLabel = "Amber Gold",
    ),
    PURE_MONOCHROME(
        title = "Pure B&W",
        subtitle = "Pure monochrome & OLED",
        previewLight = Color(0xFF2D2D35),
        previewDark = Color(0xFF8A8A96),
        lightSurfaceLabel = "Paper White",
        darkSurfaceLabel = "OLED Pitch",
        accentLabel = "Graphite",
    ),
    WARM_CREAM(
        title = "Warm Cream",
        subtitle = "Soft sand & warm clay",
        previewLight = Color(0xFFD97757),
        previewDark = Color(0xFFE89072),
        lightSurfaceLabel = "Warm",
        darkSurfaceLabel = "Espresso",
        accentLabel = "Terracotta",
    ),
    CLOUD_ICE(
        title = "Cloud",
        subtitle = "Porcelain ice grey",
        previewLight = Color(0xFF4F7DF3),
        previewDark = Color(0xFF7098FF),
        lightSurfaceLabel = "Cloud",
        darkSurfaceLabel = "Steel Grey",
        accentLabel = "Cobalt",
    ),
    SAGE_MIST(
        title = "Soft Sage",
        subtitle = "Muted eucalyptus tone",
        previewLight = Color(0xFF2D9C7A),
        previewDark = Color(0xFF4CC6A4),
        lightSurfaceLabel = "Soft",
        darkSurfaceLabel = "Pine Slate",
        accentLabel = "Sage",
    ),
    OBSIDIAN_SLATE(
        title = "Obsidian",
        subtitle = "Matte obsidian stone",
        previewLight = Color(0xFF475569),
        previewDark = Color(0xFF94A3B8),
        lightSurfaceLabel = "Pewter",
        darkSurfaceLabel = "Obsidian",
        accentLabel = "Slate Steel",
    ),
    MIDNIGHT_INDIGO(
        title = "Midnight",
        subtitle = "Deep nocturnal navy",
        previewLight = Color(0xFF4F46E5),
        previewDark = Color(0xFF818CF8),
        lightSurfaceLabel = "Frost Indigo",
        darkSurfaceLabel = "Midnight",
        accentLabel = "Indigo",
    ),
    DEEP_FOREST(
        title = "Deep Pine",
        subtitle = "Calm evergreen & jade",
        previewLight = Color(0xFF059669),
        previewDark = Color(0xFF34D399),
        lightSurfaceLabel = "Celadon",
        darkSurfaceLabel = "Deep",
        accentLabel = "Emerald",
    ),
    PLUM_VELVET(
        title = "Magenta",
        subtitle = "Vivid orchid magenta",
        previewLight = Color(0xFFC026D3),
        previewDark = Color(0xFFE879F9),
        lightSurfaceLabel = "Lilac Dust",
        darkSurfaceLabel = "Dark Plum",
        accentLabel = "Magenta",
    ),
    TERRACOTTA_CLAY(
        title = "Copper",
        subtitle = "Burnt sienna & copper",
        previewLight = Color(0xFFDC542C),
        previewDark = Color(0xFFFF784F),
        lightSurfaceLabel = "Sandstone",
        darkSurfaceLabel = "Basalt",
        accentLabel = "Copper",
    ),
    TEAL_LAGOON(
        title = "Teal",
        subtitle = "Clean marine teal",
        previewLight = Color(0xFF0D9488),
        previewDark = Color(0xFF2DD4BF),
        lightSurfaceLabel = "Sea Salt",
        darkSurfaceLabel = "Abyssal Teal",
        accentLabel = "Teal",
    ),
    NORDIC_STONE(
        title = "Nordic",
        subtitle = "Neutral Nordic cool ash",
        previewLight = Color(0xFF6366F1),
        previewDark = Color(0xFFA5B4FC),
        lightSurfaceLabel = "Nordic Ash",
        darkSurfaceLabel = "Carbon Ash",
        accentLabel = "Iris",
    ),
}

@Immutable
data class JoyPresetSpec(
    val accentStart: Color,
    val accentEnd: Color,
    val accentGlow: Color,
    val backdropStops: List<Pair<Float, Color>>,
    val playerStops: List<Pair<Float, Color>>,
    val playerTintStrength: Float,
    val background: Color,
    val backgroundSecondary: Color,
    val backgroundTertiary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val textDisabled: Color,
    val iconPrimary: Color,
    val iconSecondary: Color,
    val iconDisabled: Color,
    val glassPrimary: Color,
    val glassElevated: Color,
    val glassFloating: Color,
    val glassOverlay: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val controlGlass: Color,
    val iconGlassFill: Color,
    val iconGlassBorder: Color,
    val barFill: Color,
    val barIdle: Color,
    val barText: Color,
    val restingPillFill: Color,
    val shadow: Color,
    val scrim: Color,
    val neuCanvas: Color,
    val neuSurface: Color,
    val neuInset: Color,
    val neuShadowLight: Color,
    val neuShadowDark: Color,
)

/**
 * Exact design tokens for the Vermilion Studio theme (Dark Mode default & Light Mode).
 * Exposes secondary tokens (hero wordmark, deep accent, role tint, navbar capsule gradient,
 * footer tint, and strong border) alongside the standard [JoyPresetSpec] mapping.
 */
object JoyVermilionTokens {
    object Dark {
        val background = Color(0xFF050505)
        val heroGradientStart = Color(0xFF070709)
        val heroGradientEnd = Color(0xFF0B0709)
        val elevatedCard = Color(0xFF0D0D0D)
        val surface = Color(0xFF121212)
        val surfaceHover = Color(0xFF181818)
        val textPrimary = Color(0xFFF7F7F5)
        val textSecondary = Color(0xFFA8A8A3)
        val textMuted = Color(0xFF767672)
        val accent = Color(0xFFE63218)
        val heroWordmark = Color(0xFFE62B17)
        val accentHover = Color(0xFFFF4526)
        val accentDeep = Color(0xFF9C1B0C)
        val accentRoleTint = Color(0xFFFF6245)
        val border = Color.White.copy(alpha = 0.09f)
        val borderStrong = Color.White.copy(alpha = 0.18f)
        val glassTint = Color(0xFF121216).copy(alpha = 0.46f)
        val navbarStart = Color(0xFF0A0A0E).copy(alpha = 0.48f)
        val navbarEnd = Color(0xFF0A0A0E).copy(alpha = 0.78f)
        val footer = Color(0xFF060608).copy(alpha = 0.58f)
    }

    object Light {
        val background = Color(0xFFF4F3EF)
        val heroGradientStart = Color(0xFFF6F5F1)
        val heroGradientEnd = Color(0xFFF1EFEA)
        val elevatedCard = Color(0xFFFFFFFF)
        val surface = Color(0xFFECEAE3)
        val surfaceHover = Color(0xFFE4E1D8)
        val textPrimary = Color(0xFF0E0E12)
        val textSecondary = Color(0xFF43434A)
        val textMuted = Color(0xFF696972)
        val accent = Color(0xFFD92614)
        val heroWordmark = Color(0xFFE22A16)
        val accentHover = Color(0xFFB91C0D)
        val accentDeep = Color(0xFF8F170B)
        val accentRoleTint = Color(0xFF9E1B0E)
        val border = Color(0xFF0E0E12).copy(alpha = 0.12f)
        val borderStrong = Color(0xFF0E0E12).copy(alpha = 0.24f)
        val glassTint = Color.White.copy(alpha = 0.54f)
        val navbarStart = Color(0xFFF8F7F3).copy(alpha = 0.62f)
        val navbarEnd = Color(0xFFFAF9F6).copy(alpha = 0.88f)
        val footer = Color(0xFFEBEAE4).copy(alpha = 0.64f)
    }
}

object JoyPresetRegistry {

    fun spec(preset: JoyColorPreset, isLight: Boolean): JoyPresetSpec =
        if (isLight) lightSpec(preset) else darkSpec(preset)

    private fun lightSpec(preset: JoyColorPreset): JoyPresetSpec {
        if (preset == JoyColorPreset.VERMILION_STUDIO) {
            return JoyPresetSpec(
                accentStart = JoyVermilionTokens.Light.accent,
                accentEnd = JoyVermilionTokens.Light.accentHover,
                accentGlow = JoyVermilionTokens.Light.heroWordmark,
                backdropStops = listOf(
                    0.00f to JoyVermilionTokens.Light.heroGradientStart,
                    0.48f to JoyVermilionTokens.Light.heroGradientEnd,
                    1.00f to JoyVermilionTokens.Light.background,
                ),
                playerStops = listOf(
                    0.00f to JoyVermilionTokens.Light.heroGradientStart,
                    0.50f to JoyVermilionTokens.Light.heroGradientEnd,
                    1.00f to JoyVermilionTokens.Light.footer.copy(alpha = 1f),
                ),
                playerTintStrength = 0.28f,
                background = JoyVermilionTokens.Light.background,
                backgroundSecondary = JoyVermilionTokens.Light.surface,
                backgroundTertiary = JoyVermilionTokens.Light.surfaceHover,
                textPrimary = JoyVermilionTokens.Light.textPrimary,
                textSecondary = JoyVermilionTokens.Light.textSecondary,
                textTertiary = JoyVermilionTokens.Light.textMuted,
                textDisabled = Color(0xFF9E9EA6),
                iconPrimary = JoyVermilionTokens.Light.textPrimary,
                iconSecondary = JoyVermilionTokens.Light.textSecondary,
                iconDisabled = Color(0xFF9E9EA6),
                glassPrimary = JoyVermilionTokens.Light.glassTint,
                glassElevated = JoyVermilionTokens.Light.elevatedCard.copy(alpha = 0.86f),
                glassFloating = JoyVermilionTokens.Light.navbarEnd,
                glassOverlay = JoyVermilionTokens.Light.footer,
                glassBorder = JoyVermilionTokens.Light.border,
                glassHighlight = JoyVermilionTokens.Light.borderStrong,
                controlGlass = JoyVermilionTokens.Light.navbarStart,
                iconGlassFill = JoyVermilionTokens.Light.accentRoleTint.copy(alpha = 0.12f),
                iconGlassBorder = JoyVermilionTokens.Light.borderStrong,
                barFill = JoyVermilionTokens.Light.navbarStart,
                barIdle = JoyVermilionTokens.Light.textSecondary,
                barText = JoyVermilionTokens.Light.textPrimary,
                restingPillFill = JoyVermilionTokens.Light.accentDeep.copy(alpha = 0.14f),
                shadow = Color(0xFF0E0E12).copy(alpha = 0.12f),
                scrim = Color(0xFF0E0E12).copy(alpha = 0.36f),
                neuCanvas = JoyVermilionTokens.Light.background,
                neuSurface = JoyVermilionTokens.Light.elevatedCard,
                neuInset = JoyVermilionTokens.Light.surface,
                neuShadowLight = Color(0xFFFFFFFF),
                neuShadowDark = Color(0xFFD5D2C8),
            )
        }

        if (preset == JoyColorPreset.PURE_MONOCHROME) {
            val aStart = Color(0xFF27272F)
            val aEnd = Color(0xFF454552)
            return JoyPresetSpec(
                accentStart = aStart,
                accentEnd = aEnd,
                accentGlow = Color(0xFF565664),
                backdropStops = listOf(
                    0.00f to Color(0xFFF2F2F5),
                    0.35f to Color(0xFFF8F8FA),
                    1.00f to Color(0xFFFFFFFF),
                ),
                playerStops = listOf(
                    0.00f to Color(0xFFECECF0),
                    0.48f to Color(0xFFF5F5F8),
                    1.00f to Color(0xFFFFFFFF),
                ),
                playerTintStrength = 0.28f,
                background = Color(0xFFFFFFFF),
                backgroundSecondary = Color(0xFFF5F5F7),
                backgroundTertiary = Color(0xFFEBEBEF),
                textPrimary = Color(0xFF111114),
                textSecondary = Color(0xFF5C5C66),
                textTertiary = Color(0xFF8E8E99),
                textDisabled = Color(0xFFB8B8C2),
                iconPrimary = Color(0xFF141418),
                iconSecondary = Color(0xFF5C5C66),
                iconDisabled = Color(0xFFB8B8C2),
                glassPrimary = Color.White.copy(alpha = 0.54f),
                glassElevated = Color.White.copy(alpha = 0.70f),
                glassFloating = Color.White.copy(alpha = 0.80f),
                glassOverlay = Color.White.copy(alpha = 0.34f),
                glassBorder = Color(0xFFD6D6DE).copy(alpha = 0.85f),
                glassHighlight = Color.White.copy(alpha = 0.72f),
                controlGlass = Color.White.copy(alpha = 0.68f),
                iconGlassFill = Color(0xFFE8E8EE).copy(alpha = 0.76f),
                iconGlassBorder = Color.White.copy(alpha = 0.92f),
                barFill = Color.White.copy(alpha = 0.62f),
                barIdle = Color(0xFF4A4A54),
                barText = Color(0xFF111114),
                restingPillFill = Color(0xFF1E1E24).copy(alpha = 0.12f),
                shadow = Color.Black.copy(alpha = 0.12f),
                scrim = Color.Black.copy(alpha = 0.32f),
                neuCanvas = Color(0xFFEDEDEF),
                neuSurface = Color(0xFFF2F2F4),
                neuInset = Color(0xFFE3E3E7),
                neuShadowLight = Color(0xFFFFFFFF),
                neuShadowDark = Color(0xFFC8C8D0),
            )
        }

        val (aStart, aEnd, aGlow, topBg, midBg, botBg, p0, p1, p2) = when (preset) {
            JoyColorPreset.NOTHING_RED -> Tuple9(
                Color(0xFFD71921), Color(0xFFFF3B44), Color(0xFFD71921),
                Color(0xFFF3F3F6), Color(0xFFF7F7FA), Color(0xFFFAFAFC),
                Color(0xFFEFEFF3), Color(0xFFF5F5F8), Color(0xFFFAFAFC),
            )
            JoyColorPreset.CORAL_STUDIO -> Tuple9(
                Color(0xFFF35627), Color(0xFFFF6D42), Color(0xFFF35627),
                Color(0xFFEAECEF), Color(0xFFE7EAEF), Color(0xFFE6E9EF),
                Color(0xFFEDE8EA), Color(0xFFE8E9EE), Color(0xFFE6E9EF),
            )
            JoyColorPreset.ELECTRIC_BLUE -> Tuple9(
                Color(0xFF5265F5), Color(0xFF7082FF), Color(0xFF5265F5),
                Color(0xFFE4E9F6), Color(0xFFECEFF8), Color(0xFFF3F6FC),
                Color(0xFFE3E9FA), Color(0xFFEAEFF9), Color(0xFFF0F4FC),
            )
            JoyColorPreset.SOFT_LAVENDER -> Tuple9(
                Color(0xFF9B7CF7), Color(0xFFB79CFF), Color(0xFFA78BFA),
                Color(0xFFEEE6FD), Color(0xFFF4EEFE), Color(0xFFFAF7FF),
                Color(0xFFEFE4FC), Color(0xFFE4DDFB), Color(0xFFD8DDFC),
            )
            JoyColorPreset.ROYAL_VIOLET -> Tuple9(
                Color(0xFF7C3AED), Color(0xFFA855F7), Color(0xFF9333EA),
                Color(0xFFE8DBFD), Color(0xFFF1E8FE), Color(0xFFF9F5FF),
                Color(0xFFE8D7FD), Color(0xFFDFCEFA), Color(0xFFD4C8F9),
            )
            JoyColorPreset.PERIWINKLE_MIST -> Tuple9(
                Color(0xFF758FF7), Color(0xFF98AEFF), Color(0xFF839CFA),
                Color(0xFFE6ECFD), Color(0xFFF0F4FE), Color(0xFFF8FAFF),
                Color(0xFFE3EAFC), Color(0xFFDDE6FB), Color(0xFFD6E4FA),
            )
            JoyColorPreset.OCEAN_BLUE -> Tuple9(
                Color(0xFF2563EB), Color(0xFF60A5FA), Color(0xFF3B82F6),
                Color(0xFFDBEAFE), Color(0xFFEBF3FE), Color(0xFFF5F9FF),
                Color(0xFFD6E8FE), Color(0xFFDCECFD), Color(0xFFE0F2FE),
            )
            JoyColorPreset.GLACIER_SKY -> Tuple9(
                Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF0EA5E9),
                Color(0xFFE0F2FE), Color(0xFFEDF8FF), Color(0xFFF6FBFF),
                Color(0xFFD9F0FD), Color(0xFFDCECF9), Color(0xFFE0E7FB),
            )
            JoyColorPreset.AURORA_MINT -> Tuple9(
                Color(0xFF10B981), Color(0xFF5EEAD4), Color(0xFF34D399),
                Color(0xFFDDF7EF), Color(0xFFECFBF6), Color(0xFFF6FCFA),
                Color(0xFFD8F4EA), Color(0xFFD9F0F2), Color(0xFFDEEBF8),
            )
            JoyColorPreset.SUNSET_ORANGE -> Tuple9(
                Color(0xFFEA580C), Color(0xFFFB923C), Color(0xFFF97316),
                Color(0xFFFFEAD8), Color(0xFFFFF3E8), Color(0xFFFFFAF5),
                Color(0xFFFFE4CE), Color(0xFFFCE2E6), Color(0xFFF2E2F8),
            )
            JoyColorPreset.HOODIE_ORANGE -> Tuple9(
                Color(0xFFFF6200), Color(0xFFFF8826), Color(0xFFFF7A18),
                Color(0xFFFFF4EB), Color(0xFFFFFBF7), Color(0xFFFFFFFF),
                Color(0xFFFFE9DA), Color(0xFFFFF5EE), Color(0xFFFFFFFF),
            )
            JoyColorPreset.PEACH_VELVET -> Tuple9(
                Color(0xFFE4876B), Color(0xFFF6A78E), Color(0xFFEC967B),
                Color(0xFFFCEBE4), Color(0xFFFEF3EE), Color(0xFFFFF9F6),
                Color(0xFFFBE6DE), Color(0xFFF8E0EB), Color(0xFFEDE2F8),
            )
            JoyColorPreset.ORCHID_ROSE -> Tuple9(
                Color(0xFFDE78B9), Color(0xFFF29BD0), Color(0xFFE688C4),
                Color(0xFFFBE7F3), Color(0xFFFDF0F8), Color(0xFFFFF8FC),
                Color(0xFFFAE2F0), Color(0xFFF2DDF6), Color(0xFFE5DEFA),
            )
            JoyColorPreset.CRIMSON_RUBY -> Tuple9(
                Color(0xFFE11D48), Color(0xFFFB7185), Color(0xFFF43F5E),
                Color(0xFFFFE4EA), Color(0xFFFFEFF3), Color(0xFFFFF8FA),
                Color(0xFFFFDFE6), Color(0xFFFBE0EE), Color(0xFFF0DDF7),
            )
            JoyColorPreset.AMBER_GOLD -> Tuple9(
                Color(0xFFD97706), Color(0xFFFBBF24), Color(0xFFF59E0B),
                Color(0xFFFEF0D1), Color(0xFFFFF7E5), Color(0xFFFFFCF5),
                Color(0xFFFEECC6), Color(0xFFFAE8D8), Color(0xFFF2E6EC),
            )
            JoyColorPreset.WARM_CREAM -> Tuple9(
                Color(0xFFD97757), Color(0xFFEC9475), Color(0xFFD97757),
                Color(0xFFEEE8DF), Color(0xFFF4EFE7), Color(0xFFFAF7F2),
                Color(0xFFEDE5DA), Color(0xFFF2ECE4), Color(0xFFF7F3ED),
            )
            JoyColorPreset.CLOUD_ICE -> Tuple9(
                Color(0xFF4F7DF3), Color(0xFF7B9EFF), Color(0xFF4F7DF3),
                Color(0xFFDDE6F4), Color(0xFFE8EEF8), Color(0xFFF3F6FB),
                Color(0xFFDCE5F4), Color(0xFFE6EDF7), Color(0xFFEEF3FA),
            )
            JoyColorPreset.SAGE_MIST -> Tuple9(
                Color(0xFF2D9C7A), Color(0xFF52C29E), Color(0xFF2D9C7A),
                Color(0xFFDDEBE4), Color(0xFFE7F2EC), Color(0xFFF3F8F5),
                Color(0xFFDCEBE3), Color(0xFFE4F0E9), Color(0xFFEEF5F1),
            )
            JoyColorPreset.OBSIDIAN_SLATE -> Tuple9(
                Color(0xFF475569), Color(0xFF64748B), Color(0xFF475569),
                Color(0xFFE2E6EC), Color(0xFFECEFF3), Color(0xFFF5F7FA),
                Color(0xFFE0E5EB), Color(0xFFE9EDF2), Color(0xFFF2F5F8),
            )
            JoyColorPreset.MIDNIGHT_INDIGO -> Tuple9(
                Color(0xFF4F46E5), Color(0xFF818CF8), Color(0xFF6366F1),
                Color(0xFFE2E5FB), Color(0xFFECEEFD), Color(0xFFF6F7FF),
                Color(0xFFE0E4FB), Color(0xFFE9ECFC), Color(0xFFF2F4FE),
            )
            JoyColorPreset.DEEP_FOREST -> Tuple9(
                Color(0xFF059669), Color(0xFF34D399), Color(0xFF10B981),
                Color(0xFFD9EFE6), Color(0xFFE7F6EF), Color(0xFFF4FBF7),
                Color(0xFFD8EFE5), Color(0xFFE3F4EC), Color(0xFFEDF8F3),
            )
            JoyColorPreset.PLUM_VELVET -> Tuple9(
                Color(0xFFC026D3), Color(0xFFE879F9), Color(0xFFD946EF),
                Color(0xFFF5E3FA), Color(0xFFFAEEFD), Color(0xFFFDF8FF),
                Color(0xFFF3DFFA), Color(0xFFF7E8FB), Color(0xFFFAF2FD),
            )
            JoyColorPreset.TERRACOTTA_CLAY -> Tuple9(
                Color(0xFFDC542C), Color(0xFFF57D56), Color(0xFFDC542C),
                Color(0xFFF4E4DD), Color(0xFFF9EFEA), Color(0xFFFCF7F4),
                Color(0xFFF3E1DA), Color(0xFFF7EAE5), Color(0xFFFAF2EE),
            )
            JoyColorPreset.TEAL_LAGOON -> Tuple9(
                Color(0xFF0D9488), Color(0xFF2DD4BF), Color(0xFF14B8A6),
                Color(0xFFD9F1EE), Color(0xFFE8F7F5), Color(0xFFF4FCFB),
                Color(0xFFD8F0ED), Color(0xFFE3F4F2), Color(0xFFEEF9F7),
            )
            JoyColorPreset.NORDIC_STONE -> Tuple9(
                Color(0xFF6366F1), Color(0xFF8B5CF6), Color(0xFF6366F1),
                Color(0xFFE5E7EE), Color(0xFFECEEF3), Color(0xFFF4F5F8),
                Color(0xFFE3E5EC), Color(0xFFEAECF1), Color(0xFFF1F3F6),
            )
            JoyColorPreset.VERMILION_STUDIO -> error("Handled above")
            JoyColorPreset.PURE_MONOCHROME -> error("Handled above")
        }

        val neuBase = when (preset) {
            JoyColorPreset.NOTHING_RED -> Color(0xFFECECEF)
            JoyColorPreset.CORAL_STUDIO -> Color(0xFFE6E9EF)
            JoyColorPreset.ELECTRIC_BLUE -> Color(0xFFE6EAF3)
            JoyColorPreset.WARM_CREAM -> Color(0xFFEAE5DC)
            JoyColorPreset.HOODIE_ORANGE -> Color(0xFFF3F3F5)
            JoyColorPreset.CLOUD_ICE -> Color(0xFFE1E8F2)
            JoyColorPreset.SAGE_MIST -> Color(0xFFE1EAE5)
            JoyColorPreset.VERMILION_STUDIO -> JoyVermilionTokens.Light.background
            JoyColorPreset.PURE_MONOCHROME -> Color(0xFFECECEF)
            else -> lerp(Color(0xFFE6E9EF), topBg, 0.34f)
        }
        val neuCard = lerp(neuBase, Color.White, 0.14f)
        val neuCarved = lerp(neuBase, Color.Black, 0.045f)
        val neuLightShadow = lerp(Color.White, neuBase, 0.06f)
        val neuDarkShadow = lerp(neuBase, Color(0xFF7B859A), 0.34f)

        val darkInk = preset in setOf(
            JoyColorPreset.NOTHING_RED,
            JoyColorPreset.CORAL_STUDIO,
            JoyColorPreset.ELECTRIC_BLUE,
            JoyColorPreset.WARM_CREAM,
            JoyColorPreset.HOODIE_ORANGE,
            JoyColorPreset.CLOUD_ICE,
            JoyColorPreset.SAGE_MIST,
            JoyColorPreset.OBSIDIAN_SLATE,
            JoyColorPreset.NORDIC_STONE,
        )

        return JoyPresetSpec(
            accentStart = aStart,
            accentEnd = aEnd,
            accentGlow = aGlow,
            backdropStops = listOf(0.00f to topBg, 0.35f to midBg, 1.00f to botBg),
            playerStops = listOf(0.00f to p0, 0.48f to p1, 1.00f to p2),
            playerTintStrength = 0.34f,
            background = botBg,
            backgroundSecondary = midBg,
            backgroundTertiary = topBg,
            textPrimary = if (darkInk) Color(0xFF1A1D24) else Color(0xFF211C33),
            textSecondary = if (darkInk) Color(0xFF5F6575) else Color(0xFF665F7D),
            textTertiary = if (darkInk) Color(0xFF8C92A2) else Color(0xFF968FAD),
            textDisabled = if (darkInk) Color(0xFFB3B8C4) else Color(0xFFB9B3CC),
            iconPrimary = if (darkInk) Color(0xFF1E222B) else Color(0xFF282140),
            iconSecondary = if (darkInk) Color(0xFF626878) else Color(0xFF70688A),
            iconDisabled = if (darkInk) Color(0xFFB3B8C4) else Color(0xFFB9B3CC),
            glassPrimary = Color.White.copy(alpha = 0.46f),
            glassElevated = Color.White.copy(alpha = 0.62f),
            glassFloating = Color.White.copy(alpha = 0.74f),
            glassOverlay = Color.White.copy(alpha = 0.26f),
            glassBorder = Color.White.copy(alpha = 0.86f),
            glassHighlight = Color.White.copy(alpha = 0.56f),
            controlGlass = Color.White.copy(alpha = 0.58f),
            iconGlassFill = lerp(Color.White, aEnd, 0.22f).copy(alpha = 0.68f),
            iconGlassBorder = Color.White.copy(alpha = 0.90f),
            barFill = Color.White.copy(alpha = 0.52f),
            barIdle = if (darkInk) Color(0xFF454B58) else Color(0xFF5A5270),
            barText = if (darkInk) Color(0xFF1A1D24) else Color(0xFF211C33),
            restingPillFill = aEnd.copy(alpha = 0.24f),
            shadow = Color(0xFF281E4C).copy(alpha = 0.14f),
            scrim = Color(0xFF1E1833).copy(alpha = 0.34f),
            neuCanvas = neuBase,
            neuSurface = neuCard,
            neuInset = neuCarved,
            neuShadowLight = neuLightShadow,
            neuShadowDark = neuDarkShadow,
        )
    }
    private fun darkSpec(preset: JoyColorPreset): JoyPresetSpec {
        if (preset == JoyColorPreset.VERMILION_STUDIO) {
            return JoyPresetSpec(
                accentStart = JoyVermilionTokens.Dark.accent,
                accentEnd = JoyVermilionTokens.Dark.accentHover,
                accentGlow = JoyVermilionTokens.Dark.heroWordmark,
                backdropStops = listOf(
                    0.00f to JoyVermilionTokens.Dark.heroGradientStart,
                    0.42f to JoyVermilionTokens.Dark.heroGradientEnd,
                    1.00f to JoyVermilionTokens.Dark.background,
                ),
                playerStops = listOf(
                    0.00f to JoyVermilionTokens.Dark.heroGradientEnd,
                    0.50f to JoyVermilionTokens.Dark.heroGradientStart,
                    1.00f to JoyVermilionTokens.Dark.background,
                ),
                playerTintStrength = 0.42f,
                background = JoyVermilionTokens.Dark.background,
                backgroundSecondary = JoyVermilionTokens.Dark.surface,
                backgroundTertiary = JoyVermilionTokens.Dark.surfaceHover,
                textPrimary = JoyVermilionTokens.Dark.textPrimary,
                textSecondary = JoyVermilionTokens.Dark.textSecondary,
                textTertiary = JoyVermilionTokens.Dark.textMuted,
                textDisabled = Color(0xFF4F4F4C),
                iconPrimary = JoyVermilionTokens.Dark.textPrimary,
                iconSecondary = JoyVermilionTokens.Dark.textSecondary,
                iconDisabled = Color(0xFF4F4F4C),
                glassPrimary = JoyVermilionTokens.Dark.glassTint,
                glassElevated = JoyVermilionTokens.Dark.elevatedCard.copy(alpha = 0.88f),
                glassFloating = JoyVermilionTokens.Dark.navbarEnd,
                glassOverlay = JoyVermilionTokens.Dark.footer,
                glassBorder = JoyVermilionTokens.Dark.border,
                glassHighlight = JoyVermilionTokens.Dark.borderStrong,
                controlGlass = JoyVermilionTokens.Dark.navbarStart,
                iconGlassFill = JoyVermilionTokens.Dark.accentRoleTint.copy(alpha = 0.16f),
                iconGlassBorder = JoyVermilionTokens.Dark.borderStrong,
                barFill = JoyVermilionTokens.Dark.navbarStart,
                barIdle = JoyVermilionTokens.Dark.textSecondary,
                barText = JoyVermilionTokens.Dark.textPrimary,
                restingPillFill = JoyVermilionTokens.Dark.accentDeep.copy(alpha = 0.28f),
                shadow = Color.Black.copy(alpha = 0.65f),
                scrim = Color(0xFF060608).copy(alpha = 0.64f),
                neuCanvas = JoyVermilionTokens.Dark.background,
                neuSurface = JoyVermilionTokens.Dark.elevatedCard,
                neuInset = JoyVermilionTokens.Dark.surface,
                neuShadowLight = JoyVermilionTokens.Dark.surfaceHover,
                neuShadowDark = Color(0xFF000000),
            )
        }

        if (preset == JoyColorPreset.PURE_MONOCHROME) {
            val aStart = Color(0xFF5A5A68)
            val aEnd = Color(0xFF8B8B9B)
            return JoyPresetSpec(
                accentStart = aStart,
                accentEnd = aEnd,
                accentGlow = Color(0xFFA0A0B0),
                backdropStops = listOf(
                    0.00f to Color(0xFF141418),
                    0.34f to Color(0xFF070709),
                    1.00f to Color(0xFF000000),
                ),
                playerStops = listOf(
                    0.00f to Color(0xFF1C1C22),
                    0.50f to Color(0xFF0C0C10),
                    1.00f to Color(0xFF000000),
                ),
                playerTintStrength = 0.42f,
                background = Color(0xFF000000),
                backgroundSecondary = Color(0xFF0D0D10),
                backgroundTertiary = Color(0xFF1A1A20),
                textPrimary = Color(0xFFFFFFFF),
                textSecondary = Color(0xFFB4B4BE),
                textTertiary = Color(0xFF82828C),
                textDisabled = Color(0xFF585862),
                iconPrimary = Color(0xFFFFFFFF),
                iconSecondary = Color(0xFFC0C0CA),
                iconDisabled = Color(0xFF5A5A64),
                glassPrimary = Color.White.copy(alpha = 0.08f),
                glassElevated = Color.White.copy(alpha = 0.13f),
                glassFloating = Color(0xFF121216).copy(alpha = 0.80f),
                glassOverlay = Color.White.copy(alpha = 0.05f),
                glassBorder = Color.White.copy(alpha = 0.24f),
                glassHighlight = Color.White.copy(alpha = 0.10f),
                controlGlass = Color.White.copy(alpha = 0.12f),
                iconGlassFill = Color(0xFF202028).copy(alpha = 0.72f),
                iconGlassBorder = Color.White.copy(alpha = 0.28f),
                barFill = Color.White.copy(alpha = 0.10f),
                barIdle = Color.White.copy(alpha = 0.74f),
                barText = Color.White,
                restingPillFill = Color.White.copy(alpha = 0.16f),
                shadow = Color.Black.copy(alpha = 0.65f),
                scrim = Color.Black.copy(alpha = 0.62f),
                neuCanvas = Color(0xFF18181B),
                neuSurface = Color(0xFF1F1F24),
                neuInset = Color(0xFF131316),
                neuShadowLight = Color(0xFF2B2B31),
                neuShadowDark = Color(0xFF09090B),
            )
        }

        val (aStart, aEnd, aGlow, topBg, midBg, botBg, p0, p1, p2) = when (preset) {
            JoyColorPreset.NOTHING_RED -> Tuple9(
                Color(0xFFD71921), Color(0xFFFF3B44), Color(0xFFD71921),
                Color(0xFF101013), Color(0xFF08080A), Color(0xFF000000),
                Color(0xFF141418), Color(0xFF0B0B0E), Color(0xFF000000),
            )
            JoyColorPreset.CORAL_STUDIO -> Tuple9(
                Color(0xFFF35627), Color(0xFFFF7043), Color(0xFFF35627),
                Color(0xFF28292C), Color(0xFF232427), Color(0xFF1F2022),
                Color(0xFF2B2829), Color(0xFF232426), Color(0xFF1D1E20),
            )
            JoyColorPreset.ELECTRIC_BLUE -> Tuple9(
                Color(0xFF5265F5), Color(0xFF7586FF), Color(0xFF5265F5),
                Color(0xFF222634), Color(0xFF1C1F2B), Color(0xFF171922),
                Color(0xFF252A3C), Color(0xFF1D202D), Color(0xFF161822),
            )
            JoyColorPreset.SOFT_LAVENDER -> Tuple9(
                Color(0xFF9A7BF5), Color(0xFFBD9FFF), Color(0xFFA98DF8),
                Color(0xFF2F264A), Color(0xFF1E192E), Color(0xFF13111C),
                Color(0xFF423266), Color(0xFF2A2346), Color(0xFF1A192A),
            )
            JoyColorPreset.ROYAL_VIOLET -> Tuple9(
                Color(0xFF8B5CF6), Color(0xFFC084FC), Color(0xFFA855F7),
                Color(0xFF39215E), Color(0xFF211538), Color(0xFF130E1E),
                Color(0xFF4D297D), Color(0xFF301C52), Color(0xFF1A132B),
            )
            JoyColorPreset.PERIWINKLE_MIST -> Tuple9(
                Color(0xFF738DF5), Color(0xFF9AB0FF), Color(0xFF869EF8),
                Color(0xFF242B4B), Color(0xFF181C30), Color(0xFF11131E),
                Color(0xFF313B69), Color(0xFF222848), Color(0xFF161A2B),
            )
            JoyColorPreset.OCEAN_BLUE -> Tuple9(
                Color(0xFF3B82F6), Color(0xFF60A5FA), Color(0xFF3B82F6),
                Color(0xFF162D54), Color(0xFF101D36), Color(0xFF0B1220),
                Color(0xFF1D3E73), Color(0xFF14294A), Color(0xFF0E1729),
            )
            JoyColorPreset.GLACIER_SKY -> Tuple9(
                Color(0xFF0EA5E9), Color(0xFF7DD3FC), Color(0xFF38BDF8),
                Color(0xFF173248), Color(0xFF11212F), Color(0xFF0C151E),
                Color(0xFF1E4463), Color(0xFF162E44), Color(0xFF101B27),
            )
            JoyColorPreset.AURORA_MINT -> Tuple9(
                Color(0xFF10B981), Color(0xFF6EE7B7), Color(0xFF34D399),
                Color(0xFF163A32), Color(0xFF102521), Color(0xFF0B1715),
                Color(0xFF1D4D42), Color(0xFF14332E), Color(0xFF0F1F1E),
            )
            JoyColorPreset.SUNSET_ORANGE -> Tuple9(
                Color(0xFFEA580C), Color(0xFFFB923C), Color(0xFFF97316),
                Color(0xFF472315), Color(0xFF291612), Color(0xFF17100E),
                Color(0xFF612E19), Color(0xFF3E1F1A), Color(0xFF211316),
            )
            JoyColorPreset.HOODIE_ORANGE -> Tuple9(
                Color(0xFFFF6A00), Color(0xFFFF9238), Color(0xFFFF7A18),
                Color(0xFF2E170A), Color(0xFF17110E), Color(0xFF0E0C0B),
                Color(0xFF47210A), Color(0xFF21130D), Color(0xFF100E0D),
            )
            JoyColorPreset.PEACH_VELVET -> Tuple9(
                Color(0xFFE08568), Color(0xFFF5A990), Color(0xFFEB967A),
                Color(0xFF422924), Color(0xFF261A1A), Color(0xFF161213),
                Color(0xFF57342D), Color(0xFF392324), Color(0xFF1F161B),
            )
            JoyColorPreset.ORCHID_ROSE -> Tuple9(
                Color(0xFFDC78B8), Color(0xFFF39FD3), Color(0xFFE68BC6),
                Color(0xFF42253C), Color(0xFF271828), Color(0xFF161118),
                Color(0xFF582E4F), Color(0xFF382039), Color(0xFF1D1524),
            )
            JoyColorPreset.CRIMSON_RUBY -> Tuple9(
                Color(0xFFE11D48), Color(0xFFFB7185), Color(0xFFF43F5E),
                Color(0xFF461928), Color(0xFF29121B), Color(0xFF170D12),
                Color(0xFF612035), Color(0xFF3D1727), Color(0xFF20101A),
            )
            JoyColorPreset.AMBER_GOLD -> Tuple9(
                Color(0xFFD97706), Color(0xFFFCD34D), Color(0xFFF59E0B),
                Color(0xFF3F2E14), Color(0xFF241C11), Color(0xFF15120D),
                Color(0xFF563E19), Color(0xFF372817), Color(0xFF1E1713),
            )
            JoyColorPreset.WARM_CREAM -> Tuple9(
                Color(0xFFD97757), Color(0xFFF09A7B), Color(0xFFE38364),
                Color(0xFF332924), Color(0xFF241D1A), Color(0xFF1A1513),
                Color(0xFF40332C), Color(0xFF2A211D), Color(0xFF1D1715),
            )
            JoyColorPreset.CLOUD_ICE -> Tuple9(
                Color(0xFF5A82F5), Color(0xFF89A8FF), Color(0xFF6C92FF),
                Color(0xFF242B3A), Color(0xFF1C212D), Color(0xFF151922),
                Color(0xFF2D3649), Color(0xFF202634), Color(0xFF161B24),
            )
            JoyColorPreset.SAGE_MIST -> Tuple9(
                Color(0xFF2D9C7A), Color(0xFF5AD1AC), Color(0xFF3EB590),
                Color(0xFF1E2D28), Color(0xFF17221E), Color(0xFF111916),
                Color(0xFF263832), Color(0xFF1B2723), Color(0xFF131B18),
            )
            JoyColorPreset.OBSIDIAN_SLATE -> Tuple9(
                Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF64748B),
                Color(0xFF23262E), Color(0xFF1A1C22), Color(0xFF13151A),
                Color(0xFF2A2E38), Color(0xFF1E2128), Color(0xFF15171C),
            )
            JoyColorPreset.MIDNIGHT_INDIGO -> Tuple9(
                Color(0xFF6366F1), Color(0xFF818CF8), Color(0xFF6366F1),
                Color(0xFF20253A), Color(0xFF171B2C), Color(0xFF101320),
                Color(0xFF29304B), Color(0xFF1C2135), Color(0xFF121625),
            )
            JoyColorPreset.DEEP_FOREST -> Tuple9(
                Color(0xFF10B981), Color(0xFF34D399), Color(0xFF10B981),
                Color(0xFF1B2B23), Color(0xFF14211B), Color(0xFF0E1713),
                Color(0xFF22382D), Color(0xFF182820), Color(0xFF101B16),
            )
            JoyColorPreset.PLUM_VELVET -> Tuple9(
                Color(0xFFD946EF), Color(0xFFF0ABFC), Color(0xFFE879F9),
                Color(0xFF341B3C), Color(0xFF221327), Color(0xFF150C18),
                Color(0xFF42214D), Color(0xFF2A1631), Color(0xFF1A0E1F),
            )
            JoyColorPreset.TERRACOTTA_CLAY -> Tuple9(
                Color(0xFFEA580C), Color(0xFFFB923C), Color(0xFFF97316),
                Color(0xFF34221D), Color(0xFF241815), Color(0xFF18100E),
                Color(0xFF422A23), Color(0xFF2B1C18), Color(0xFF1C1311),
            )
            JoyColorPreset.TEAL_LAGOON -> Tuple9(
                Color(0xFF14B8A6), Color(0xFF5EEAD4), Color(0xFF2DD4BF),
                Color(0xFF182E2D), Color(0xFF122221), Color(0xFF0C1717),
                Color(0xFF1F3C3A), Color(0xFF162A29), Color(0xFF0E1C1B),
            )
            JoyColorPreset.NORDIC_STONE -> Tuple9(
                Color(0xFF818CF8), Color(0xFFA5B4FC), Color(0xFF818CF8),
                Color(0xFF272830), Color(0xFF1E1F25), Color(0xFF16171C),
                Color(0xFF2E303A), Color(0xFF21222A), Color(0xFF17181E),
            )
            JoyColorPreset.VERMILION_STUDIO -> error("Handled above")
            JoyColorPreset.PURE_MONOCHROME -> error("Handled above")
        }

        val neuBase = when (preset) {
            JoyColorPreset.CORAL_STUDIO -> Color(0xFF212224)
            JoyColorPreset.ELECTRIC_BLUE -> Color(0xFF20222A)
            JoyColorPreset.OBSIDIAN_SLATE -> Color(0xFF1A1C22)
            JoyColorPreset.MIDNIGHT_INDIGO -> Color(0xFF1A1E2D)
            JoyColorPreset.DEEP_FOREST -> Color(0xFF19241E)
            JoyColorPreset.WARM_CREAM -> Color(0xFF25201D)
            JoyColorPreset.HOODIE_ORANGE -> Color(0xFF191716)
            else -> lerp(Color(0xFF212224), midBg, 0.36f)
        }
        val neuCard = lerp(neuBase, Color.White, 0.042f)
        val neuCarved = lerp(neuBase, Color.Black, 0.22f)
        val neuLightShadow = lerp(neuBase, Color.White, 0.085f)
        val neuDarkShadow = lerp(neuBase, Color.Black, 0.56f)

        val neutralInk = preset in setOf(
            JoyColorPreset.NOTHING_RED,
            JoyColorPreset.CORAL_STUDIO,
            JoyColorPreset.ELECTRIC_BLUE,
            JoyColorPreset.OBSIDIAN_SLATE,
            JoyColorPreset.HOODIE_ORANGE,
            JoyColorPreset.NORDIC_STONE,
        )

        return JoyPresetSpec(
            accentStart = aStart,
            accentEnd = aEnd,
            accentGlow = aGlow,
            backdropStops = listOf(0.00f to topBg, 0.34f to midBg, 1.00f to botBg),
            playerStops = listOf(0.00f to p0, 0.50f to p1, 1.00f to p2),
            playerTintStrength = 0.52f,
            background = botBg,
            backgroundSecondary = midBg,
            backgroundTertiary = topBg,
            textPrimary = if (neutralInk) Color(0xFFF3F4F6) else Color(0xFFF8F5FF),
            textSecondary = if (neutralInk) Color(0xFFA0A4AE) else Color(0xFFB5AEC8),
            textTertiary = if (neutralInk) Color(0xFF737782) else Color(0xFF847D99),
            textDisabled = if (neutralInk) Color(0xFF525661) else Color(0xFF5D5773),
            iconPrimary = if (neutralInk) Color(0xFFF3F4F6) else Color(0xFFF5F1FF),
            iconSecondary = if (neutralInk) Color(0xFFAAAEB8) else Color(0xFFBEB7D2),
            iconDisabled = if (neutralInk) Color(0xFF525661) else Color(0xFF615B78),
            glassPrimary = Color.White.copy(alpha = 0.08f),
            glassElevated = Color.White.copy(alpha = 0.13f),
            glassFloating = Color(0xFF1C1829).copy(alpha = 0.72f),
            glassOverlay = Color.White.copy(alpha = 0.05f),
            glassBorder = Color.White.copy(alpha = 0.24f),
            glassHighlight = Color.White.copy(alpha = 0.09f),
            controlGlass = Color.White.copy(alpha = 0.12f),
            iconGlassFill = lerp(midBg, aEnd, 0.24f).copy(alpha = 0.62f),
            iconGlassBorder = aEnd.copy(alpha = 0.36f),
            barFill = Color.White.copy(alpha = 0.10f),
            barIdle = Color.White.copy(alpha = 0.72f),
            barText = Color.White,
            restingPillFill = aEnd.copy(alpha = 0.22f),
            shadow = Color(0xFF070510).copy(alpha = 0.52f),
            scrim = Color(0xFF090712).copy(alpha = 0.56f),
            neuCanvas = neuBase,
            neuSurface = neuCard,
            neuInset = neuCarved,
            neuShadowLight = neuLightShadow,
            neuShadowDark = neuDarkShadow,
        )
    }

    private data class Tuple9<A, B, C, D, E, F, G, H, I>(
        val a: A, val b: B, val c: C, val d: D, val e: E, val f: F, val g: G, val h: H, val i: I,
    )
}

object JoyPalette {
    private val dLight = JoyPresetRegistry.spec(JoyColorPreset.CORAL_STUDIO, true)
    private val dDark = JoyPresetRegistry.spec(JoyColorPreset.CORAL_STUDIO, false)

    val accentStart = dLight.accentStart
    val accentEnd = dLight.accentEnd
    val accentGlow = dLight.accentGlow
    val backdropLight = dLight.backdropStops
    val backdropDark = dDark.backdropStops
    val playerLight = dLight.playerStops
    val playerDark = dDark.playerStops
    val videoSeekTrack = Color.White.copy(alpha = 0.28f)
    val videoSeekBuffer = Color.White.copy(alpha = 0.42f)
}

object JoyAccent {
    val start: Color
        @Composable @ReadOnlyComposable get() = JoyTheme.colors.accentStart
    val end: Color
        @Composable @ReadOnlyComposable get() = JoyTheme.colors.accentEnd
    val glow: Color
        @Composable @ReadOnlyComposable get() = JoyTheme.colors.accentGlow
    val brush: Brush
        @Composable @ReadOnlyComposable get() = Brush.linearGradient(listOf(start, end))
}

fun JoyColors.withTheme(
    preset: JoyColorPreset,
    uiStyle: JoyUiStyle = JoyUiStyle.NEUMORPH,
    accentPreset: JoyColorPreset? = null,
): JoyColors {
    val s = JoyPresetRegistry.spec(preset, isLight)
    val a = if (accentPreset != null && accentPreset != preset) {
        JoyPresetRegistry.spec(accentPreset, isLight)
    } else {
        s
    }
    val isVermilion = preset == JoyColorPreset.VERMILION_STUDIO
    val useOwnAccent = accentPreset == null || accentPreset == preset

    if (uiStyle == JoyUiStyle.NOTHING) {
        val pureCanvas = if (isLight) Color(0xFFF3F3F5) else Color(0xFF000000)
        val pureSurface = if (isLight) Color(0xFFFFFFFF) else Color(0xFF0E0E11)
        val pureElevated = if (isLight) Color(0xFFEAEAEF) else Color(0xFF17171B)
        val usePureMono = preset == JoyColorPreset.NOTHING_RED ||
                preset == JoyColorPreset.PURE_MONOCHROME ||
                preset == JoyColorPreset.CORAL_STUDIO
        val canvas = when {
            isVermilion -> s.background
            usePureMono -> pureCanvas
            else -> lerp(pureCanvas, s.background, 0.24f)
        }
        val surface = when {
            isVermilion -> s.neuSurface
            usePureMono -> pureSurface
            else -> lerp(pureSurface, s.backgroundSecondary, 0.18f)
        }
        val elevated = when {
            isVermilion -> if (isLight) s.backgroundSecondary else s.backgroundTertiary
            usePureMono -> pureElevated
            else -> lerp(pureElevated, s.backgroundTertiary, 0.22f)
        }
        val border = when {
            isVermilion -> s.glassBorder
            isLight -> lerp(Color(0xFFD8D8DF), a.accentStart, 0.04f)
            else -> lerp(Color(0xFF28282E), a.accentEnd, 0.05f)
        }
        val dot = if (isVermilion) s.glassHighlight else if (isLight) Color(0xFFC2C2CA) else Color(0xFF33333B)
        val textMain = if (isVermilion) s.textPrimary else if (isLight) Color(0xFF101014) else Color(0xFFFFFFFF)
        val textSub = if (isVermilion) s.textSecondary else if (isLight) Color(0xFF565660) else Color(0xFFA6A6B0)
        val textMuted = if (isVermilion) s.textTertiary else if (isLight) Color(0xFF8C8C96) else Color(0xFF6E6E78)
        val textOff = if (isVermilion) s.textDisabled else if (isLight) Color(0xFFB8B8C0) else Color(0xFF4A4A52)
        return copy(
            uiStyle = JoyUiStyle.NOTHING,
            background = canvas,
            backgroundSecondary = surface,
            backgroundTertiary = elevated,
            glassPrimary = surface,
            glassElevated = elevated,
            glassFloating = surface,
            glassOverlay = elevated,
            glassBorder = border,
            glassHighlight = Color.Transparent,
            textPrimary = textMain,
            textSecondary = textSub,
            textTertiary = textMuted,
            textDisabled = textOff,
            iconPrimary = textMain,
            iconSecondary = textSub,
            iconDisabled = textOff,
            dividerPrimary = border,
            dividerSecondary = border.copy(alpha = 0.55f),
            progressActive = if (isLight) a.accentStart else a.accentEnd,
            progressTrack = dot.copy(alpha = 0.50f),
            bufferTrack = dot,
            controlGlass = surface,
            shadow = Color.Black.copy(alpha = if (isLight) 0.08f else 0.50f),
            scrim = Color.Black.copy(alpha = if (isLight) 0.36f else 0.72f),
            accentStart = a.accentStart,
            accentEnd = a.accentEnd,
            accentGlow = a.accentGlow,
            iconGlassFill = surface,
            iconGlassBorder = border,
            barFill = surface,
            barIdle = textSub,
            barText = textMain,
            restingPillFill = a.accentStart,
            backdropStops = listOf(0.0f to canvas, 1.0f to canvas),
            playerStops = listOf(0.0f to canvas, 0.55f to canvas, 1.0f to canvas),
            playerTintStrength = 0.14f,
            videoSeekActive = a.accentEnd,
            neuCanvas = canvas,
            neuSurface = surface,
            neuInset = elevated,
            neuShadowLight = Color.White.copy(alpha = if (isLight) 0.65f else 0.06f),
            neuShadowDark = border,
            nothingCanvas = canvas,
            nothingSurface = surface,
            nothingSurfaceElevated = elevated,
            nothingBorder = border,
            nothingDot = dot,
        )
    }

    if (uiStyle == JoyUiStyle.NEUMORPH) {
        return copy(
            uiStyle = JoyUiStyle.NEUMORPH,
            background = s.neuCanvas,
            backgroundSecondary = s.neuSurface,
            backgroundTertiary = s.neuInset,
            glassPrimary = s.neuSurface,
            glassElevated = s.neuSurface,
            glassFloating = s.neuSurface,
            glassOverlay = s.neuInset,
            glassBorder = Color.Transparent,
            glassHighlight = Color.Transparent,
            textPrimary = s.textPrimary,
            textSecondary = s.textSecondary,
            textTertiary = s.textTertiary,
            textDisabled = s.textDisabled,
            iconPrimary = s.iconPrimary,
            iconSecondary = s.iconSecondary,
            iconDisabled = s.iconDisabled,
            dividerPrimary = if (isVermilion) s.glassBorder else if (isLight) s.neuShadowDark.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
            dividerSecondary = if (isLight) s.neuShadowDark.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f),
            progressActive = if (isLight) a.accentStart else a.accentEnd,
            progressTrack = s.neuInset,
            bufferTrack = if (isLight) s.neuShadowDark.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f),
            controlGlass = s.neuSurface,
            shadow = s.neuShadowDark.copy(alpha = 0.45f),
            scrim = if (isLight) Color(0xFF1A1D24).copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.62f),
            accentStart = a.accentStart,
            accentEnd = a.accentEnd,
            accentGlow = a.accentGlow,
            iconGlassFill = s.neuSurface,
            iconGlassBorder = Color.Transparent,
            barFill = s.neuCanvas,
            barIdle = s.textSecondary,
            barText = s.textPrimary,
            restingPillFill = s.neuSurface,
            backdropStops = listOf(0.0f to s.neuCanvas, 1.0f to s.neuCanvas),
            playerStops = listOf(0.0f to s.neuCanvas, 0.55f to s.neuCanvas, 1.0f to s.neuCanvas),
            playerTintStrength = 0.16f,
            videoSeekActive = a.accentEnd,
            neuCanvas = s.neuCanvas,
            neuSurface = s.neuSurface,
            neuInset = s.neuInset,
            neuShadowLight = s.neuShadowLight,
            neuShadowDark = s.neuShadowDark,
        )
    }

    return copy(
        uiStyle = JoyUiStyle.GLASS,
        background = s.background,
        backgroundSecondary = s.backgroundSecondary,
        backgroundTertiary = s.backgroundTertiary,
        glassPrimary = s.glassPrimary,
        glassElevated = s.glassElevated,
        glassFloating = s.glassFloating,
        glassOverlay = s.glassOverlay,
        glassBorder = s.glassBorder,
        glassHighlight = s.glassHighlight,
        textPrimary = s.textPrimary,
        textSecondary = s.textSecondary,
        textTertiary = s.textTertiary,
        textDisabled = s.textDisabled,
        iconPrimary = s.iconPrimary,
        iconSecondary = s.iconSecondary,
        iconDisabled = s.iconDisabled,
        dividerPrimary = if (isVermilion) s.glassBorder else if (isLight) s.iconPrimary.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.11f),
        dividerSecondary = if (isVermilion) s.glassBorder.copy(alpha = s.glassBorder.alpha * 0.6f) else if (isLight) s.iconPrimary.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.06f),
        progressActive = if (isLight) a.accentStart else a.accentEnd,
        progressTrack = if (isVermilion) s.glassHighlight else if (isLight) s.iconPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.26f),
        bufferTrack = if (isLight) s.iconPrimary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.40f),
        controlGlass = s.controlGlass,
        shadow = s.shadow,
        scrim = s.scrim,
        accentStart = a.accentStart,
        accentEnd = a.accentEnd,
        accentGlow = a.accentGlow,
        iconGlassFill = if (isVermilion && useOwnAccent) s.iconGlassFill else lerp(s.backgroundSecondary, a.accentEnd, 0.22f).copy(alpha = if (isLight) 0.68f else 0.62f),
        iconGlassBorder = if (isVermilion) s.iconGlassBorder else if (isLight) Color.White.copy(alpha = 0.90f) else a.accentEnd.copy(alpha = 0.36f),
        barFill = s.barFill,
        barIdle = s.barIdle,
        barText = s.barText,
        restingPillFill = if (isVermilion && useOwnAccent) s.restingPillFill else a.accentEnd.copy(alpha = if (isLight) 0.24f else 0.22f),
        backdropStops = s.backdropStops,
        playerStops = s.playerStops,
        playerTintStrength = s.playerTintStrength,
        videoSeekActive = a.accentEnd,
        neuCanvas = s.neuCanvas,
        neuSurface = s.neuSurface,
        neuInset = s.neuInset,
        neuShadowLight = s.neuShadowLight,
        neuShadowDark = s.neuShadowDark,
    )
}

@Composable
fun joyBackdropBrush(): Brush =
    Brush.verticalGradient(*JoyTheme.colors.backdropStops.toTypedArray())

@Composable
fun joyPlayerBackdropBrush(tint: Color? = null, amount: Float = 1f): Brush {
    val colors = JoyTheme.colors
    val stops = colors.playerStops
    if (tint == null || amount <= 0.01f) return Brush.verticalGradient(*stops.toTypedArray())

    val strength = colors.playerTintStrength * amount.coerceIn(0f, 1f)
    val mixed = stops.map { (position, color) ->
        val share = strength * (1f - position / 0.8f).coerceIn(0f, 1f)
        position to lerp(color, tint, share)
    }
    return Brush.verticalGradient(*mixed.toTypedArray())
}