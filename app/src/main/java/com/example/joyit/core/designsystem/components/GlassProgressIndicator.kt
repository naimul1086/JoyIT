package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Capsule progress bar: carved groove in Solid Neumorph, frosted capillary glass in Liquid Glass. */
@Composable
fun GlassProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    buffered: Float = 0f,
    height: Dp = 4.dp,
    activeColor: Color = JoyTheme.colors.accentEnd,
    trackColor: Color = JoyTheme.colors.progressTrack,
    bufferColor: Color = JoyTheme.colors.bufferTrack,
    activeStartColor: Color? = JoyTheme.colors.accentStart,
    glass: Boolean = true,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val useNeuTrack = colors.isNeumorph && trackColor == colors.progressTrack
    val useGlass = glass && !useNeuTrack
    val clipPathObj = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val h = size.height
        val corner = CornerRadius(h / 2f, h / 2f)
        val played = progress.coerceIn(0f, 1f)
        val bufferedFraction = buffered.coerceIn(0f, 1f)
        val startColor = activeStartColor ?: activeColor

        clipPathObj.reset()
        clipPathObj.addRoundRect(RoundRect(0f, 0f, size.width, h, corner))

        clipPath(clipPathObj) {
            when {
                useNeuTrack -> {
                    drawRect(color = colors.neuInset)
                    drawLine(
                        color = colors.neuShadowDark.copy(alpha = if (isLight) 0.24f else 0.55f),
                        start = Offset.Zero,
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                useGlass -> {
                    val trackTop = lerp(trackColor, Color.White, if (isLight) 0.44f else 0.20f)
                        .copy(alpha = (trackColor.alpha + if (isLight) 0.14f else 0.06f).coerceIn(0.14f, 0.68f))
                    val trackBottom = trackColor.copy(alpha = (trackColor.alpha * 0.80f).coerceIn(0.10f, 0.50f))
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to trackTop,
                            1f to trackBottom,
                            startY = 0f,
                            endY = h,
                        ),
                    )
                }
                else -> drawRect(color = trackColor)
            }

            if (bufferedFraction > 0f) {
                val bufW = (size.width * bufferedFraction).coerceAtLeast(h.coerceAtMost(size.width))
                drawRoundRect(
                    color = bufferColor,
                    topLeft = Offset.Zero,
                    size = Size(bufW, h),
                    cornerRadius = corner,
                )
            }

            if (played > 0.002f) {
                val fillW = (size.width * played).coerceAtLeast(h.coerceAtMost(size.width))
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(startColor, activeColor),
                        startX = 0f,
                        endX = size.width.coerceAtLeast(1f),
                    ),
                    topLeft = Offset.Zero,
                    size = Size(fillW, h),
                    cornerRadius = corner,
                )

                if (useGlass) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (isLight) 0.52f else 0.40f),
                            0.55f to Color.Transparent,
                            startY = 0f,
                            endY = h,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(fillW, h),
                        cornerRadius = corner,
                    )

                    if (played in 0.03f..0.985f) {
                        val tipRadius = (h * 0.42f).coerceAtLeast(1.5f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.62f),
                            radius = tipRadius,
                            center = Offset((fillW - h * 0.42f).coerceAtLeast(tipRadius), h / 2f),
                        )
                    }
                }
            }

            if (useGlass) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (isLight) 0.45f else 0.24f),
                        0.45f to Color.Transparent,
                        startY = 0f,
                        endY = h,
                    ),
                )
            }
        }

        if (useGlass) {
            val strokePx = 0.65.dp.toPx()
            val inset = strokePx / 2f
            val rimCorner = CornerRadius(((h - strokePx) / 2f).coerceAtLeast(0f))
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = if (isLight) 0.88f else 0.42f),
                    1.0f to colors.glassBorder.copy(alpha = if (isLight) 0.30f else 0.14f),
                    startY = 0f,
                    endY = h,
                ),
                topLeft = Offset(inset, inset),
                size = Size((size.width - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f)),
                cornerRadius = rimCorner,
                style = Stroke(width = strokePx),
            )
        }
    }
}