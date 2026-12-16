package com.example.joyit.core.designsystem.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode { LIGHT, DARK, SYSTEM }

val LocalJoyColors = staticCompositionLocalOf { LightJoyColors }
val LocalJoyTypography = staticCompositionLocalOf { DefaultJoyTypography }
val LocalJoyShapes = staticCompositionLocalOf { JoyShapes() }
val LocalJoyUiStyle = staticCompositionLocalOf { JoyUiStyle.NEUMORPH }

object JoyTheme {
    val colors: JoyColors
        @Composable @ReadOnlyComposable get() = LocalJoyColors.current
    val typography: JoyTypography
        @Composable @ReadOnlyComposable get() = LocalJoyTypography.current
    val shapes: JoyShapes
        @Composable @ReadOnlyComposable get() = LocalJoyShapes.current
    val uiStyle: JoyUiStyle
        @Composable @ReadOnlyComposable get() = LocalJoyUiStyle.current
}

@Composable
fun JoyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    uiStyle: JoyUiStyle = JoyUiStyle.NEUMORPH,
    lightPreset: JoyColorPreset = JoyColorPreset.CORAL_STUDIO,
    darkPreset: JoyColorPreset = JoyColorPreset.CORAL_STUDIO,
    lightAccentPreset: JoyColorPreset? = null,
    darkAccentPreset: JoyColorPreset? = null,
    fontPreset: JoyFontPreset = JoyFontPreset.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val activePreset = if (darkTheme) darkPreset else lightPreset
    val activeAccent = if (darkTheme) darkAccentPreset else lightAccentPreset
    val colors = (if (darkTheme) DarkJoyColors else LightJoyColors)
        .withTheme(preset = activePreset, uiStyle = uiStyle, accentPreset = activeAccent)
    val typography = remember(fontPreset, uiStyle) {
        joyTypography(fontPreset, isNothing = uiStyle == JoyUiStyle.NOTHING)
    }

    val materialColors = if (darkTheme) {
        darkColorScheme(
            primary = colors.accentEnd,
            onPrimary = colors.background,
            secondary = colors.iconSecondary,
            onSecondary = colors.background,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.background,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.backgroundSecondary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.dividerPrimary,
            outlineVariant = colors.dividerSecondary,
            scrim = colors.scrim,
        )
    } else {
        lightColorScheme(
            primary = colors.accentStart,
            onPrimary = colors.background,
            secondary = colors.iconSecondary,
            onSecondary = colors.background,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.background,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.backgroundSecondary,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.dividerPrimary,
            outlineVariant = colors.dividerSecondary,
            scrim = colors.scrim,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalJoyColors provides colors,
        LocalJoyTypography provides typography,
        LocalJoyShapes provides JoyShapes(),
        LocalJoyUiStyle provides uiStyle,
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = typography.toMaterial(),
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}