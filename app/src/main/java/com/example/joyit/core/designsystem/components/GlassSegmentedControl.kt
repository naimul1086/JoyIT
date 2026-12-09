package com.example.joyit.core.designsystem.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * True capsule segmented control adapting between:
 * - Solid Neumorph: clean dual Gaussian-shadow capsule + smooth single inner-shadow pocket (no double border)
 * - Liquid Glass: frosted blurred track + sliding refractive accent pill
 */
@Composable
fun GlassSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
) {
    if (options.isEmpty()) return
    val colors = JoyTheme.colors
    val pillShape = CircleShape
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val density = LocalDensity.current
    val safeSelected = selectedIndex.coerceIn(0, options.lastIndex)

    var controlOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var controlSize by remember { mutableStateOf(IntSize.Zero) }

    val blurPx = with(density) { 12.dp.toPx() }
    val blurEffect = remember(controlSize, blurPx, isNeumorph) {
        if (!isNeumorph && controlSize.width > 0 && controlSize.height > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
        } else {
            null
        }
    }

    // Soft calibrated Gaussian inset strokes (no pinching or double shadow shelf)
    val insetStrokeW = with(density) { 5.5.dp.toPx() }
    val insetBlurDark = with(density) { 6.dp.toPx() }
    val insetBlurLight = with(density) { 5.dp.toPx() }
    val darkInsetColor = colors.neuShadowDark.copy(alpha = if (isLight) 0.44f else 0.74f).toArgb()
    val lightInsetColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.80f else 0.20f).toArgb()
    val darkInsetPaint = remember(darkInsetColor, insetStrokeW, insetBlurDark) {
        Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = insetStrokeW
            color = darkInsetColor
            maskFilter = BlurMaskFilter(insetBlurDark, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val lightInsetPaint = remember(lightInsetColor, insetStrokeW, insetBlurLight) {
        Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = insetStrokeW
            color = lightInsetColor
            maskFilter = BlurMaskFilter(insetBlurLight, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val outerLightShadowColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.48f else 0.40f).toArgb()
    val outerDarkShadowColor = colors.neuShadowDark.copy(alpha = if (isLight) 0.56f else 0.80f).toArgb()
    val outerOffsetPx = with(density) { 4.dp.toPx() }
    val outerBlurPx = with(density) { 9.dp.toPx() }

    val trackFill = when {
        isNeumorph -> colors.neuSurface
        backdropLayer != null -> {
            if (isLight) Color.White.copy(alpha = 0.50f) else Color(0xFF1A1626).copy(alpha = 0.56f)
        }
        else -> {
            if (isLight) Color.White.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.09f)
        }
    }
    val glassBorderColor = if (isLight) colors.glassBorder else Color.White.copy(alpha = 0.24f)

    val outerNeuShadowMod = if (isNeumorph) {
        Modifier.drawBehind {
            val r = size.height * 0.5f
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = outerDarkShadowColor
                    maskFilter = BlurMaskFilter(outerBlurPx, BlurMaskFilter.Blur.NORMAL)
                }
                val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = outerLightShadowColor
                    maskFilter = BlurMaskFilter(outerBlurPx * 0.72f, BlurMaskFilter.Blur.NORMAL)
                }
                native.drawRoundRect(
                    outerOffsetPx,
                    outerOffsetPx,
                    size.width + outerOffsetPx,
                    size.height + outerOffsetPx,
                    r,
                    r,
                    darkPaint,
                )
                native.drawRoundRect(
                    -outerOffsetPx * 0.7f,
                    -outerOffsetPx * 0.7f,
                    size.width - outerOffsetPx * 0.7f,
                    size.height - outerOffsetPx * 0.7f,
                    r,
                    r,
                    lightPaint,
                )
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .onGloballyPositioned { coords ->
                controlOriginInRoot = coords.positionInRoot()
                controlSize = coords.size
            }
            .then(outerNeuShadowMod)
            .clip(pillShape),
    ) {
        if (!isNeumorph && backdropLayer != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = blurEffect
                        shape = pillShape
                        clip = true
                    }
                    .drawBehind {
                        val dx = -(controlOriginInRoot.x - backdropOriginInRoot.x)
                        val dy = -(controlOriginInRoot.y - backdropOriginInRoot.y)
                        translate(left = dx, top = dy) {
                            drawLayer(backdropLayer)
                        }
                    },
            )
        }

        val trackModifier = Modifier
            .fillMaxSize()
            .background(trackFill)
            .then(
                if (!isNeumorph) {
                    Modifier.border(0.75.dp, glassBorderColor, pillShape)
                } else {
                    Modifier
                },
            )
            .padding(3.5.dp)

        BoxWithConstraints(modifier = trackModifier) {
            val itemWidth = maxWidth / options.size
            val indicatorX by animateDpAsState(
                targetValue = itemWidth * safeSelected,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow),
                label = "segmentIndicator",
            )

            val pillLeftPx = with(density) { indicatorX.toPx() }
            val pillWidthPx = with(density) { itemWidth.toPx() }
            val activeAccent = if (isLight) JoyAccent.start else JoyAccent.end

            if (isNeumorph) {
                Canvas(
                    modifier = Modifier
                        .offset(x = indicatorX)
                        .width(itemWidth)
                        .fillMaxHeight(),
                ) {
                    val radius = size.height * 0.5f
                    val corner = CornerRadius(radius, radius)
                    val pocketPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(Offset.Zero, size),
                                cornerRadius = corner,
                            ),
                        )
                    }

                    drawRoundRect(
                        color = colors.neuInset,
                        cornerRadius = corner,
                    )

                    val halfW = insetStrokeW * 0.5f
                    val cornerR = radius + halfW
                    val ox = 1.4.dp.toPx()
                    val oy = 1.4.dp.toPx()
                    val clearDark = insetBlurDark + 4.dp.toPx()
                    val oxL = 1.2.dp.toPx()
                    val oyL = 1.2.dp.toPx()
                    val clearLight = insetBlurLight + 4.dp.toPx()

                    clipPath(pocketPath) {
                        drawIntoCanvas { canvas ->
                            val native = canvas.nativeCanvas
                            native.drawRoundRect(
                                -halfW + ox,
                                -halfW + oy,
                                size.width + halfW + clearDark,
                                size.height + halfW + clearDark,
                                cornerR,
                                cornerR,
                                darkInsetPaint,
                            )
                            native.drawRoundRect(
                                -halfW - clearLight,
                                -halfW - clearLight,
                                size.width + halfW - oxL,
                                size.height + halfW - oyL,
                                cornerR,
                                cornerR,
                                lightInsetPaint,
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 6.dp,
                            shape = pillShape,
                            clip = false,
                            ambientColor = JoyAccent.glow.copy(alpha = 0.45f),
                            spotColor = JoyAccent.glow.copy(alpha = 0.50f),
                        )
                        .clip(pillShape)
                        .background(JoyAccent.brush),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val radius = size.height * 0.5f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.White.copy(alpha = 0.28f),
                                0.45f to Color.White.copy(alpha = 0.05f),
                                1.0f to Color.Transparent,
                            ),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                        val strokePx = 1.dp.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = if (isLight) 0.52f else 0.34f),
                            topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                            size = Size(size.width - strokePx, size.height - strokePx),
                            cornerRadius = CornerRadius(radius - strokePx * 0.5f, radius - strokePx * 0.5f),
                            style = Stroke(width = strokePx),
                        )
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                SegmentLabelsRow(
                    options = options,
                    selectedIndex = safeSelected,
                    textColor = colors.textSecondary,
                    onSelect = onSelect,
                    includeSemantics = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val pillPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(pillLeftPx, 0f, pillLeftPx + pillWidthPx, size.height),
                                        cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    ),
                                )
                            }
                            clipPath(pillPath, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )

                SegmentLabelsRow(
                    options = options,
                    selectedIndex = safeSelected,
                    textColor = if (isNeumorph) activeAccent else Color.White,
                    onSelect = onSelect,
                    includeSemantics = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val pillPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(pillLeftPx, 0f, pillLeftPx + pillWidthPx, size.height),
                                        cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f),
                                    ),
                                )
                            }
                            clipPath(pillPath, clipOp = ClipOp.Intersect) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun SegmentLabelsRow(
    options: List<String>,
    selectedIndex: Int,
    textColor: Color,
    onSelect: (Int) -> Unit,
    includeSemantics: Boolean,
    modifier: Modifier = Modifier,
) {
    val labelStyle = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
    Row(modifier = modifier) {
        options.forEachIndexed { index, label ->
            val isSelected = index == selectedIndex
            val itemModifier = if (includeSemantics) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics { this.selected = isSelected }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(index) },
                    )
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            }
            Box(
                modifier = itemModifier,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }
        }
    }
}