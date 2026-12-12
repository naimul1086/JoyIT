package com.example.joyit.core.designsystem.nothing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Crisp flat monochrome container for Nothing UI with 1.dp technical outline (zero blur or inner shadows).
 */
@Composable
fun NothingSurface(
    modifier: Modifier = Modifier,
    shape: Shape = JoyTheme.shapes.card,
    fill: Color = JoyTheme.colors.nothingSurface,
    borderWidth: Dp = 1.dp,
    floating: Boolean = false,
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
                fill == colors.neuSurface ||
                fill == colors.neuInset ||
                fill.alpha >= 0.65f -> colors.nothingSurface
        else -> fill
    }
    val borderColor = if (floating) {
        colors.nothingDot
    } else {
        colors.nothingBorder
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(resolvedSurface)
            .border(borderWidth, borderColor, shape),
        content = content,
    )
}