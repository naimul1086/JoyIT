package com.example.joyit.core.designsystem.neumorph

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun NeumorphSurface(
    modifier: Modifier = Modifier,
    shape: Shape = JoyTheme.shapes.card,
    fill: Color = JoyTheme.colors.neuSurface,
    elevation: Dp = JoyDimensions.ElevationSoft,
    floating: Boolean = elevation >= 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val resolvedSurface = when {
        fill == colors.glassPrimary ||
                fill == colors.glassElevated ||
                fill == colors.glassFloating ||
                fill == colors.controlGlass ||
                fill == colors.iconGlassFill ||
                fill == colors.backgroundSecondary ||
                fill == colors.backgroundTertiary ||
                fill == colors.neuInset ||
                fill.alpha >= 0.65f -> colors.neuSurface
        else -> fill
    }
    Box(
        modifier = modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = resolvedSurface,
                offset = if (elevation >= 10.dp) 5.5.dp else 4.dp,
                blur = if (elevation >= 10.dp) 12.dp else 8.dp,
                floating = floating,
            )
            .clip(shape),
        content = content,
    )
}