package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.LiquidGlassSurface
import com.example.joyit.core.designsystem.neumorph.NeumorphSurface
import com.example.joyit.core.designsystem.nothing.NothingSurface
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

/**
 * Design-system dispatcher routing cleanly to:
 * - [LiquidGlassSurface] ([JoyUiStyle.GLASS])
 * - [NeumorphSurface] ([JoyUiStyle.NEUMORPH])
 * - [NothingSurface] ([JoyUiStyle.NOTHING])
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = JoyTheme.shapes.card,
    fill: Color = JoyTheme.colors.glassPrimary,
    elevation: Dp = JoyDimensions.ElevationSoft,
    floating: Boolean = elevation >= 10.dp,
    borderWidth: Dp = 1.dp,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    content: @Composable BoxScope.() -> Unit,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassSurface(
            modifier = modifier,
            shape = shape,
            fill = fill,
            elevation = elevation,
            floating = floating,
            borderWidth = borderWidth,
            backdropLayer = backdropLayer,
            backdropOriginInRoot = backdropOriginInRoot,
            content = content,
        )
        JoyUiStyle.NEUMORPH -> NeumorphSurface(
            modifier = modifier,
            shape = shape,
            fill = fill,
            elevation = elevation,
            floating = floating,
            content = content,
        )
        JoyUiStyle.NOTHING -> NothingSurface(
            modifier = modifier,
            shape = shape,
            fill = fill,
            borderWidth = borderWidth,
            floating = floating,
            content = content,
        )
    }
}