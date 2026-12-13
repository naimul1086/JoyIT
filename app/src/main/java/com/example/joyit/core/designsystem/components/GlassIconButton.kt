package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.LiquidGlassIconBadge
import com.example.joyit.core.designsystem.glass.LiquidGlassIconButton
import com.example.joyit.core.designsystem.neumorph.NeumorphIconBadge
import com.example.joyit.core.designsystem.neumorph.NeumorphIconButton
import com.example.joyit.core.designsystem.nothing.NothingIconBadge
import com.example.joyit.core.designsystem.nothing.NothingIconButton
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

/**
 * Reusable badge supporting Liquid Glass, Solid Neumorph, and Nothing UI styles.
 */
@Composable
fun GlassIconBadge(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    fill: Color = JoyTheme.colors.iconGlassFill,
    elevation: Dp = 4.dp,
    floating: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassIconBadge(modifier, shape, fill, elevation, floating, content)
        JoyUiStyle.NEUMORPH -> NeumorphIconBadge(modifier, shape, fill, elevation, floating, content)
        JoyUiStyle.NOTHING -> NothingIconBadge(modifier, shape, fill, floating, content)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = JoyDimensions.MinTouchTarget,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    fill: Color = JoyTheme.colors.iconGlassFill,
    tint: Color = if (JoyTheme.colors.isLight) JoyTheme.colors.accentStart else JoyTheme.colors.accentEnd,
    floating: Boolean = true,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassIconButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            modifier = modifier,
            size = size,
            iconSize = iconSize,
            enabled = enabled,
            fill = fill,
            tint = tint,
            floating = floating,
        )

        JoyUiStyle.NEUMORPH -> NeumorphIconButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            modifier = modifier,
            size = size,
            iconSize = iconSize,
            enabled = enabled,
            fill = fill,
            tint = tint,
            floating = floating,
        )

        JoyUiStyle.NOTHING -> NothingIconButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            modifier = modifier,
            size = size,
            iconSize = iconSize,
            enabled = enabled,
            fill = fill,
            tint = tint,
            floating = floating,
        )
    }
}