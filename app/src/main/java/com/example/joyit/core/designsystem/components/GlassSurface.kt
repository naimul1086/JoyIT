package com.example.joyit.core.designsystem.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Primary surface container adapting seamlessly between:
 * - Solid Neumorph (calibrated dual on-canvas shadows, or zero-white-glow drop shadow when [floating])
 * - Crystalline Liquid Glass (refractive multi-stop tint, specular glare, prismatic rim, optional backdrop blur)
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
    val colors = JoyTheme.colors

    if (colors.isNeumorph) {
        val resolvedSurface = when {
            fill == colors.neuInset -> colors.neuInset
            fill == colors.glassPrimary ||
                    fill == colors.glassElevated ||
                    fill == colors.glassFloating ||
                    fill == colors.controlGlass ||
                    fill == colors.iconGlassFill ||
                    fill == colors.backgroundSecondary ||
                    fill == colors.backgroundTertiary ||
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
        return
    }

    val density = LocalDensity.current
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { (if (floating) 20.dp else 14.dp).toPx() }
    val blurEffect = remember(blurPx, backdropLayer != null) {
        if (backdropLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
        } else {
            null
        }
    }

    val bodyBrush = liquidGlassBodyBrush(colors = colors, baseFill = fill, floating = floating)
    val sheenBrush = liquidGlassSheenBrush(colors = colors, floating = floating)
    val rimBrush = liquidGlassRimBrush(colors = colors)

    val ambientShadow = if (floating) {
        Color.Black.copy(alpha = if (colors.isLight) 0.18f else 0.56f)
    } else {
        colors.shadow.copy(alpha = if (colors.isLight) 0.14f else 0.36f)
    }

    Box(
        modifier = modifier
            .then(
                if (backdropLayer != null) {
                    Modifier.onGloballyPositioned { originInRoot = it.positionInRoot() }
                } else {
                    Modifier
                },
            )
            .shadow(
                elevation = if (floating) elevation else (elevation * 0.75f),
                shape = shape,
                clip = false,
                ambientColor = ambientShadow,
                spotColor = ambientShadow,
            )
            .clip(shape),
    ) {
        if (backdropLayer != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = blurEffect
                        this.shape = shape
                        clip = true
                    }
                    .drawBehind {
                        val dx = -(originInRoot.x - backdropOriginInRoot.x)
                        val dy = -(originInRoot.y - backdropOriginInRoot.y)
                        translate(left = dx, top = dy) { drawLayer(backdropLayer) }
                    },
            )
        }

        Box(
            modifier = Modifier
                .background(bodyBrush)
                .background(sheenBrush)
                .border(borderWidth, rimBrush, shape),
            content = content,
        )
    }
}