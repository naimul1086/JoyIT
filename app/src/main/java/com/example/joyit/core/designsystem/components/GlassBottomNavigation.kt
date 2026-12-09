package com.example.joyit.core.designsystem.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

val GlassNavHeight = 56.dp
val GlassNavShape = CircleShape

data class GlassNavItem(
    val label: String,
    val icon: ImageVector,
)

private const val JOY_GLASS_REFRACTION_AGSL = """
uniform shader composable;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uRefractionStrength;

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float2 p = fragCoord - halfSize;
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 q = abs(p) - (halfSize - float2(r));
    float sdf = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;

    float rimWidth = min(uSize.y * 0.42, 32.0);
    float edgeFactor = 1.0 - clamp(-sdf / max(rimWidth, 1.0), 0.0, 1.0);

    float2 n = float2(0.0);
    if (q.x > 0.0 && q.y > 0.0) {
        float lenQ = length(q);
        if (lenQ > 0.0001) {
            n = (q / lenQ) * float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
        }
    } else if (q.x > q.y) {
        n = float2(p.x >= 0.0 ? 1.0 : -1.0, 0.0);
    } else {
        n = float2(0.0, p.y >= 0.0 ? 1.0 : -1.0);
    }

    float curve = edgeFactor * edgeFactor;
    float2 disp = n * curve * uRefractionStrength;
    float chroma = curve * 1.5;

    float2 maxCoord = max(uSize - float2(1.0), float2(1.0));
    float2 baseCoord = clamp(fragCoord - disp, float2(1.0), maxCoord);
    float2 redCoord = clamp(fragCoord - disp + n * chroma, float2(1.0), maxCoord);
    float2 blueCoord = clamp(fragCoord - disp - n * chroma, float2(1.0), maxCoord);

    half rCh = composable.eval(redCoord).r;
    half gCh = composable.eval(baseCoord).g;
    half bCh = composable.eval(blueCoord).b;
    half aCh = composable.eval(baseCoord).a;

    return half4(rCh, gCh, bCh, aCh);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildJoyRefractionBlurEffect(
    width: Float,
    height: Float,
    blurPx: Float,
    refractionPx: Float,
): androidx.compose.ui.graphics.RenderEffect {
    val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    val shader = RuntimeShader(JOY_GLASS_REFRACTION_AGSL).apply {
        setFloatUniform("uSize", width, height)
        setFloatUniform("uCornerRadius", height * 0.5f)
        setFloatUniform("uRefractionStrength", refractionPx)
    }
    val shaderEffect = RenderEffect.createRuntimeShaderEffect(shader, "composable")
    return RenderEffect.createChainEffect(shaderEffect, blurEffect).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.S)
private fun buildJoyBlurEffect(blurPx: Float): androidx.compose.ui.graphics.RenderEffect {
    return RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
}

@Composable
fun GlassBottomNavigation(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
) {
    if (items.isEmpty()) return

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val accentStart = colors.accentStart
    val accentEnd = colors.accentEnd
    val accentGlow = colors.accentGlow

    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val currentSelectedIndex by rememberUpdatedState(safeSelectedIndex)
    val currentOnItemClick by rememberUpdatedState(onItemClick)

    var barOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var barSize by remember { mutableStateOf(IntSize.Zero) }

    var isPointerDown by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var pointerX by remember { mutableFloatStateOf(0f) }
    var lastHapticIndex by remember { mutableIntStateOf(safeSelectedIndex) }

    val indicatorAnimatable = remember { Animatable(safeSelectedIndex.toFloat()) }

    LaunchedEffect(safeSelectedIndex, isDragging) {
        if (!isDragging) {
            indicatorAnimatable.animateTo(
                targetValue = safeSelectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 460f,
                ),
            )
        }
    }

    val animatedFraction = indicatorAnimatable.value
    val isInFlight = abs(animatedFraction - safeSelectedIndex.toFloat()) > 0.035f
    val shouldLiftLens = !isNeumorph && (isPointerDown || isDragging || isInFlight)

    val lensLift by animateFloatAsState(
        targetValue = if (shouldLiftLens) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = 420f,
        ),
        label = "joy_lens_lift",
    )

    val blurPx = with(density) { 14.dp.toPx() }
    val refractionPx = with(density) { 10.dp.toPx() }
    val innerPadPx = with(density) { (if (isNeumorph) 4.dp else 3.5.dp).toPx() }

    val outerRenderEffect = remember(barSize, blurPx, refractionPx, isNeumorph) {
        when {
            isNeumorph || barSize.width <= 0 || barSize.height <= 0 -> null
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                buildJoyRefractionBlurEffect(
                    width = barSize.width.toFloat(),
                    height = barSize.height.toFloat(),
                    blurPx = blurPx,
                    refractionPx = refractionPx,
                )
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                buildJoyBlurEffect(blurPx)
            }
            else -> null
        }
    }

    val barTintTop = if (isLight) Color.White.copy(alpha = 0.64f) else colors.backgroundSecondary.copy(alpha = 0.60f)
    val barTintBottom = if (isLight) colors.backgroundTertiary.copy(alpha = 0.74f) else colors.background.copy(alpha = 0.72f)
    val restingPillFill = colors.restingPillFill
    val idleTint = if (isNeumorph) colors.textSecondary else colors.barIdle
    val activeAccent = if (isLight) accentStart else accentEnd

    // Clean Gaussian outer shadow paints for the raised Neumorph bar (zero double-ring border)
    val outerShadowOffset = with(density) { 4.dp.toPx() }
    val outerBlurLight = with(density) { 10.dp.toPx() }
    val outerBlurDark = with(density) { 12.dp.toPx() }
    val outerLightColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.85f else 0.14f).toArgb()
    val outerDarkColor = colors.neuShadowDark.copy(alpha = if (isLight) 0.36f else 0.68f).toArgb()
    val outerLightPaint = remember(outerLightColor, outerBlurLight) {
        Paint().apply {
            isAntiAlias = true
            color = outerLightColor
            maskFilter = BlurMaskFilter(outerBlurLight, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val outerDarkPaint = remember(outerDarkColor, outerBlurDark) {
        Paint().apply {
            isAntiAlias = true
            color = outerDarkColor
            maskFilter = BlurMaskFilter(outerBlurDark, BlurMaskFilter.Blur.NORMAL)
        }
    }

    // Thin rim stroke + wide Gaussian blur for smooth carved Neumorph pocket (no pinched corners)
    val insetStrokeW = with(density) { 6.dp.toPx() }
    val insetBlurDark = with(density) { 6.5.dp.toPx() }
    val insetBlurLight = with(density) { 5.5.dp.toPx() }
    val darkInsetColor = colors.neuShadowDark.copy(alpha = if (isLight) 0.36f else 0.70f).toArgb()
    val lightInsetColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.80f else 0.16f).toArgb()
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassNavHeight)
            .onGloballyPositioned { coords ->
                barOriginInRoot = coords.positionInRoot()
                barSize = coords.size
            }
            .pointerInput(items.size, innerPadPx) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    isPointerDown = true
                    pointerX = down.position.x
                    val downX = down.position.x
                    var dragged = false
                    lastHapticIndex = currentSelectedIndex

                    val barW = size.width.toFloat()
                    val innerW = (barW - innerPadPx * 2f).coerceAtLeast(1f)
                    val slotW = innerW / items.size

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (!change.pressed) {
                            if (dragged) {
                                val snapped = indicatorAnimatable.value
                                    .roundToInt()
                                    .coerceIn(0, items.lastIndex)
                                isDragging = false
                                isPointerDown = false
                                currentOnItemClick(snapped)
                                coroutineScope.launch {
                                    indicatorAnimatable.animateTo(
                                        targetValue = snapped.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = 0.72f,
                                            stiffness = 460f,
                                        ),
                                    )
                                }
                            } else {
                                val tappedIdx = ((downX - innerPadPx) / slotW)
                                    .toInt()
                                    .coerceIn(0, items.lastIndex)
                                isPointerDown = false
                                isDragging = false
                                if (tappedIdx != currentSelectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                currentOnItemClick(tappedIdx)
                            }
                            change.consume()
                            break
                        }

                        val currentX = change.position.x
                        pointerX = currentX
                        if (!dragged && abs(currentX - downX) > touchSlop) {
                            dragged = true
                            isDragging = true
                        }

                        if (dragged) {
                            change.consume()
                            val targetFrac = ((currentX - innerPadPx - slotW * 0.5f) / slotW)
                                .coerceIn(0f, items.lastIndex.toFloat())
                            val hoveredIdx = targetFrac.roundToInt().coerceIn(0, items.lastIndex)
                            if (hoveredIdx != lastHapticIndex) {
                                lastHapticIndex = hoveredIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            coroutineScope.launch {
                                indicatorAnimatable.snapTo(targetFrac)
                            }
                        }
                    }
                }
            },
    ) {
        // 1. Capsule Container
        if (isNeumorph) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        val r = size.height * 0.5f
                        drawIntoCanvas { canvas ->
                            val native = canvas.nativeCanvas
                            native.drawRoundRect(
                                -outerShadowOffset,
                                -outerShadowOffset,
                                size.width - outerShadowOffset,
                                size.height - outerShadowOffset,
                                r,
                                r,
                                outerLightPaint,
                            )
                            native.drawRoundRect(
                                outerShadowOffset,
                                outerShadowOffset,
                                size.width + outerShadowOffset,
                                size.height + outerShadowOffset,
                                r,
                                r,
                                outerDarkPaint,
                            )
                        }
                    }
                    .clip(GlassNavShape)
                    .background(colors.neuSurface),
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        shadowElevation = 14.dp.toPx()
                        shape = GlassNavShape
                        clip = true
                        ambientShadowColor = colors.shadow
                        spotShadowColor = colors.shadow
                    },
            ) {
                if (backdropLayer != null) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                renderEffect = outerRenderEffect
                                shape = GlassNavShape
                                clip = true
                            }
                            .drawBehind {
                                val dx = -(barOriginInRoot.x - backdropOriginInRoot.x)
                                val dy = -(barOriginInRoot.y - backdropOriginInRoot.y)
                                translate(left = dx, top = dy) {
                                    drawLayer(backdropLayer)
                                }
                            },
                    )
                }

                Canvas(modifier = Modifier.matchParentSize()) {
                    val corner = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(barTintTop, barTintBottom)),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (isLight) 0.45f else 0.11f),
                            0.38f to Color.White.copy(alpha = if (isLight) 0.08f else 0.02f),
                            1.0f to Color.Transparent,
                        ),
                        cornerRadius = corner,
                    )

                    val strokePx = 1.1.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = if (isLight) 0.92f else 0.44f),
                                0.30f to Color.White.copy(alpha = if (isLight) 0.42f else 0.12f),
                                0.75f to Color.White.copy(alpha = if (isLight) 0.60f else 0.22f),
                                1.00f to Color.White.copy(alpha = if (isLight) 0.80f else 0.36f),
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height),
                        ),
                        topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(
                            (size.height - strokePx) * 0.5f,
                            (size.height - strokePx) * 0.5f,
                        ),
                        style = Stroke(width = strokePx),
                    )
                }
            }
        }

        val barW = barSize.width.toFloat()
        val barH = barSize.height.toFloat()
        val innerW = (barW - innerPadPx * 2f).coerceAtLeast(1f)
        val slotW = innerW / items.size
        val restingH = (barH - innerPadPx * 2f).coerceAtLeast(1f)
        val velocityStretch = (abs(indicatorAnimatable.velocity) * 0.012f).coerceIn(0f, 0.10f)

        val scaleX = if (isNeumorph) 1f else lerp(1f, 1.08f + velocityStretch, lensLift)
        val scaleY = if (isNeumorph) 1f else lerp(1f, 1.14f - velocityStretch * 0.20f, lensLift)

        val lensW = slotW * scaleX
        val lensH = restingH * scaleY
        val slotCenterX = innerPadPx + (animatedFraction + 0.5f) * slotW
        val slotCenterY = barH * 0.5f
        val lensLeft = slotCenterX - lensW * 0.5f
        val lensTop = slotCenterY - lensH * 0.5f
        val lensRadius = lensH * 0.5f

        // 2. Active Tab Indicator
        Canvas(modifier = Modifier.matchParentSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas

            val lensCorner = CornerRadius(lensRadius, lensRadius)
            val lensTopLeft = Offset(lensLeft, lensTop)
            val lensSize = Size(lensW, lensH)

            if (isNeumorph) {
                val pocketPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(lensTopLeft, lensSize),
                            cornerRadius = lensCorner,
                        ),
                    )
                }

                // Soft concave well fill
                drawRoundRect(
                    color = colors.neuInset,
                    topLeft = lensTopLeft,
                    size = lensSize,
                    cornerRadius = lensCorner,
                )

                val halfW = insetStrokeW * 0.5f
                val cornerR = lensRadius + halfW
                val ox = 1.6.dp.toPx()
                val oy = 1.6.dp.toPx()
                val clearDark = insetBlurDark + 6.dp.toPx()
                val oxL = 1.4.dp.toPx()
                val oyL = 1.4.dp.toPx()
                val clearLight = insetBlurLight + 6.dp.toPx()

                clipPath(pocketPath) {
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        // Smooth feathered top-left dark inner shadow
                        native.drawRoundRect(
                            lensLeft - halfW + ox,
                            lensTop - halfW + oy,
                            lensLeft + lensW + halfW + clearDark,
                            lensTop + lensH + halfW + clearDark,
                            cornerR,
                            cornerR,
                            darkInsetPaint,
                        )
                        // Smooth feathered bottom-right catch light
                        native.drawRoundRect(
                            lensLeft - halfW - clearLight,
                            lensTop - halfW - clearLight,
                            lensLeft + lensW + halfW - oxL,
                            lensTop + lensH + halfW - oyL,
                            cornerR,
                            cornerR,
                            lightInsetPaint,
                        )
                    }
                }
            } else {
                val restingAlpha = (1f - lensLift * 0.92f).coerceIn(0f, 1f)
                if (restingAlpha > 0.01f) {
                    drawRoundRect(
                        color = restingPillFill.copy(alpha = restingPillFill.alpha * restingAlpha),
                        topLeft = lensTopLeft,
                        size = lensSize,
                        cornerRadius = lensCorner,
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accentGlow.copy(alpha = (if (isLight) 0.24f else 0.34f) * restingAlpha),
                                Color.White.copy(alpha = (if (isLight) 0.72f else 0.14f) * restingAlpha),
                            ),
                        ),
                        topLeft = lensTopLeft,
                        size = lensSize,
                        cornerRadius = lensCorner,
                        style = Stroke(width = 0.9.dp.toPx()),
                    )
                }

                if (lensLift > 0.01f) {
                    val lensPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(lensTopLeft, lensSize),
                                cornerRadius = lensCorner,
                            ),
                        )
                    }

                    drawRoundRect(
                        color = Color.Black.copy(alpha = (if (isLight) 0.12f else 0.26f) * lensLift),
                        topLeft = Offset(lensLeft - 1.dp.toPx(), lensTop + 2.dp.toPx()),
                        size = Size(lensW + 2.dp.toPx(), lensH + 2.dp.toPx()),
                        cornerRadius = lensCorner,
                    )

                    if (backdropLayer != null) {
                        clipPath(lensPath) {
                            scale(
                                scale = 1f + 0.07f * lensLift,
                                pivot = Offset(slotCenterX, slotCenterY),
                            ) {
                                val dx = -(barOriginInRoot.x - backdropOriginInRoot.x)
                                val dy = -(barOriginInRoot.y - backdropOriginInRoot.y)
                                translate(left = dx, top = dy) {
                                    drawLayer(backdropLayer)
                                }
                            }
                            drawRect(
                                color = if (isLight) {
                                    Color.White.copy(alpha = 0.36f * lensLift)
                                } else {
                                    colors.backgroundSecondary.copy(alpha = 0.36f * lensLift)
                                },
                            )
                        }
                    }

                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.00f to Color.White.copy(alpha = (if (isLight) 0.44f else 0.24f) * lensLift),
                            0.40f to accentGlow.copy(alpha = 0.08f * lensLift),
                            1.00f to Color.White.copy(alpha = (if (isLight) 0.26f else 0.16f) * lensLift),
                            startY = lensTop,
                            endY = lensTop + lensH,
                        ),
                        topLeft = lensTopLeft,
                        size = lensSize,
                        cornerRadius = lensCorner,
                    )

                    if (isDragging) {
                        val glowCenter = Offset(
                            x = pointerX.coerceIn(lensLeft + 8f, lensLeft + lensW - 8f),
                            y = slotCenterY,
                        )
                        clipPath(lensPath) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f * lensLift),
                                        Color.Transparent,
                                    ),
                                    center = glowCenter,
                                    radius = lensH * 0.65f,
                                ),
                                radius = lensH * 0.65f,
                                center = glowCenter,
                            )
                        }
                    }

                    val rimStroke = 1.35.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colorStops = arrayOf(
                                0.00f to Color.White.copy(alpha = (if (isLight) 0.96f else 0.86f) * lensLift),
                                0.35f to Color.White.copy(alpha = (if (isLight) 0.40f else 0.24f) * lensLift),
                                0.70f to accentGlow.copy(alpha = 0.26f * lensLift),
                                1.00f to Color.White.copy(alpha = (if (isLight) 0.82f else 0.68f) * lensLift),
                            ),
                            start = lensTopLeft,
                            end = Offset(lensLeft + lensW, lensTop + lensH),
                        ),
                        topLeft = Offset(lensLeft + rimStroke * 0.5f, lensTop + rimStroke * 0.5f),
                        size = Size(lensW - rimStroke, lensH - rimStroke),
                        cornerRadius = CornerRadius(
                            (lensH - rimStroke) * 0.5f,
                            (lensH - rimStroke) * 0.5f,
                        ),
                        style = Stroke(width = rimStroke),
                    )
                }
            }
        }

        // 3. Dual-layer tab items using ClipOp.Difference + Intersect so text/icons NEVER double
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = if (isNeumorph) 4.dp else 3.5.dp),
        ) {
            val clipLeftLocal = lensLeft - innerPadPx
            val clipTopLocal = lensTop
            val hasLayout = barSize.width > 0 && barSize.height > 0

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        if (hasLayout) {
                            val lensPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(
                                            offset = Offset(clipLeftLocal, clipTopLocal),
                                            size = Size(lensW, lensH),
                                        ),
                                        cornerRadius = CornerRadius(lensRadius, lensRadius),
                                    ),
                                )
                            }
                            clipPath(lensPath, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            drawContent()
                        }
                    },
            ) {
                NavItemsRow(
                    items = items,
                    selectedIndex = safeSelectedIndex,
                    contentColor = idleTint,
                    onItemClick = onItemClick,
                    includeSemantics = true,
                )
            }

            if (hasLayout) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithContent {
                            val lensPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(
                                            offset = Offset(clipLeftLocal, clipTopLocal),
                                            size = Size(lensW, lensH),
                                        ),
                                        cornerRadius = CornerRadius(lensRadius, lensRadius),
                                    ),
                                )
                            }
                            clipPath(lensPath, clipOp = ClipOp.Intersect) {
                                this@drawWithContent.drawContent()
                            }
                        },
                ) {
                    NavItemsRow(
                        items = items,
                        selectedIndex = safeSelectedIndex,
                        contentColor = activeAccent,
                        onItemClick = onItemClick,
                        includeSemantics = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItemsRow(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    contentColor: Color,
    onItemClick: (Int) -> Unit,
    includeSemantics: Boolean,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val itemModifier = if (includeSemantics) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics {
                        this.selected = isSelected
                        role = Role.Tab
                        onClick {
                            onItemClick(index)
                            true
                        }
                    }
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            }

            Box(
                modifier = itemModifier,
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = item.label,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}