package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun VinylDisc(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val accentStart = JoyAccent.start
    val accentEnd = JoyAccent.end
    val accentGlow = JoyAccent.glow
    val centerHoleTint = if (accentEnd.luminance() > 0.65f) Color(0xFF1A1A1A) else Color.White

    // Theme-reactive frosted vinyl palette instead of flat black
    val backdropTop = lerp(colors.backgroundSecondary, accentStart, if (isLight) 0.24f else 0.32f)
    val backdropBottom = lerp(colors.backgroundTertiary, accentEnd, if (isLight) 0.16f else 0.20f)
    val discOuter = if (isLight) {
        lerp(Color(0xFFEEEAF8), accentStart, 0.24f)
    } else {
        lerp(Color(0xFF201D2E), accentStart, 0.24f)
    }
    val discInner = if (isLight) {
        lerp(Color(0xFFE0D9F2), accentEnd, 0.30f)
    } else {
        lerp(Color(0xFF151320), accentEnd, 0.20f)
    }

    var angle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                angle = (angle + (now - last) / 1_000_000_000f * 32f) % 360f
                last = now
            }
        }
    }

    Canvas(modifier = modifier) {
        // 1. Soft theme-tinted album tile backdrop
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(backdropTop, backdropBottom),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )

        // Ambient glow behind the disc
        val radius = minOf(size.width, size.height) * 0.38f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentGlow.copy(alpha = if (isLight) 0.30f else 0.40f),
                    Color.Transparent,
                ),
                center = center,
                radius = radius * 1.45f,
            ),
            radius = radius * 1.45f,
            center = center,
        )

        // Subtle soft shadow under disc
        drawCircle(
            color = colors.shadow.copy(alpha = if (isLight) 0.14f else 0.35f),
            radius = radius * 1.03f,
            center = center.copy(y = center.y + 4.dp.toPx()),
        )

        rotate(degrees = angle, pivot = center) {
            // 2. Frosted iridescent vinyl body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(discInner, discOuter),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // Delicate concentric iridescent grooves
            for (ring in 1..6) {
                val grooveColor = if (ring % 2 == 0) {
                    accentEnd.copy(alpha = if (isLight) 0.18f else 0.20f)
                } else {
                    Color.White.copy(alpha = if (isLight) 0.38f else 0.10f)
                }
                drawCircle(
                    color = grooveColor,
                    radius = radius * (0.42f + ring * 0.088f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Spinning specular glass sheen
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isLight) 0.50f else 0.22f),
                        accentEnd.copy(alpha = 0.14f),
                        Color.Transparent,
                        Color.White.copy(alpha = if (isLight) 0.36f else 0.16f),
                        Color.Transparent,
                    ),
                    center = center,
                ),
                radius = radius,
                center = center,
            )

            // 3. Theme-accent gradient center label
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(accentStart, accentEnd),
                    start = Offset(center.x - radius * 0.33f, center.y - radius * 0.33f),
                    end = Offset(center.x + radius * 0.33f, center.y + radius * 0.33f),
                ),
                radius = radius * 0.33f,
                center = center,
            )

            // Inner glass label ring & spindle dot
            drawCircle(
                color = centerHoleTint.copy(alpha = 0.35f),
                radius = radius * 0.23f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
            drawCircle(
                color = centerHoleTint.copy(alpha = 0.92f),
                radius = radius * 0.10f,
                center = center,
            )
            drawCircle(
                color = discInner,
                radius = radius * 0.045f,
                center = center,
            )
        }

        // Crisp glass rim around disc
        drawCircle(
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = if (isLight) 0.72f else 0.30f),
                    accentEnd.copy(alpha = 0.30f),
                ),
            ),
            radius = radius,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}