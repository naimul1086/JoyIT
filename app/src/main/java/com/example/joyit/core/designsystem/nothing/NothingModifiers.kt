package com.example.joyit.core.designsystem.nothing

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Crisp minimalist Nothing OS flat surface with 1.dp technical hairline border.
 */
fun Modifier.nothingCardSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    surfaceColor: Color? = null,
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
): Modifier = composed {
    val colors = JoyTheme.colors
    val resolvedFill = surfaceColor ?: colors.nothingSurface
    val resolvedBorder = borderColor ?: colors.nothingBorder
    this
        .clip(shape)
        .background(resolvedFill)
        .border(borderWidth, resolvedBorder, shape)
}

/**
 * Subtle geometric dot-matrix grid overlay evoking Nothing OS hardware & glyph matrix aesthetics.
 */
fun Modifier.nothingDotMatrix(
    dotColor: Color? = null,
    step: Dp = 10.dp,
    dotRadius: Dp = 0.85.dp,
    alpha: Float = 0.28f,
): Modifier = composed {
    val baseColor = (dotColor ?: JoyTheme.colors.nothingDot).copy(alpha = alpha)
    this.drawBehind {
        val stepPx = step.toPx().coerceAtLeast(4f)
        val rPx = dotRadius.toPx().coerceAtLeast(0.8f)
        var y = stepPx * 0.5f
        while (y < size.height) {
            var x = stepPx * 0.5f
            while (x < size.width) {
                drawCircle(
                    color = baseColor,
                    radius = rPx,
                    center = Offset(x, y),
                )
                x += stepPx
            }
            y += stepPx
        }
    }
}