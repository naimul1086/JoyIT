package com.example.joyit.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private val RevealEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Draws the hanging top-right spherical pull-cord lightbulb and plays:
 * - circular reveal animation on theme switch
 * - realistic left-right damped pendulum swing on drag release or tap
 */
@Composable
fun ThemePullBulbOverlay(
    visible: Boolean,
    captureLayer: GraphicsLayer,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val accentStart = JoyAccent.start
    val accentEnd = JoyAccent.end
    val accentGlow = JoyAccent.glow

    val latestToggle by rememberUpdatedState(onToggleTheme)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var revealSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealOrigin by remember { mutableStateOf(Offset.Zero) }
    val revealProgress = remember { Animatable(0f) }
    var revealJob by remember { mutableStateOf<Job?>(null) }

    val cordPullPx = remember { Animatable(0f) }
    val swayXPx = remember { Animatable(0f) }
    var swingJob by remember { mutableStateOf<Job?>(null) }
    var bulbCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var isArmed by remember { mutableStateOf(false) }

    val thresholdPx = with(density) { 36.dp.toPx() }
    val maxPullPx = with(density) { 86.dp.toPx() }
    val maxSwayPx = with(density) { 26.dp.toPx() }
    val restCordPx = with(density) { 12.dp.toPx() }
    val bulbSizeDp = 44.dp
    val globeCenterYPx = with(density) { 18.8.dp.toPx() }

    val armedGlow by animateFloatAsState(
        targetValue = if (isArmed) 1f else 0f,
        animationSpec = tween(180),
        label = "BulbArmedGlow",
    )

    fun startPendulumSwing(pullMagnitudePx: Float, biasDirection: Float) {
        swingJob?.cancel()
        val startX = swayXPx.value
        val pullRatio = (pullMagnitudePx / thresholdPx.coerceAtLeast(1f)).coerceIn(0.40f, 1.5f)
        val minKick = with(density) { 11.dp.toPx() } * pullRatio
        val kickPx = if (abs(startX) < with(density) { 4.dp.toPx() }) {
            val dir = if (biasDirection >= 0f) 1f else -1f
            dir * minKick
        } else {
            (if (startX >= 0f) 1f else -1f) * maxOf(abs(startX) * 0.45f, minKick * 0.65f)
        }

        swingJob = scope.launch {
            val durationNs = 1_350_000_000L
            val startNs = withFrameNanos { it }
            while (true) {
                val nowNs = withFrameNanos { it }
                val t = ((nowNs - startNs).toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
                val decay = exp(-3.4f * t)
                val angle = t * (2f * PI.toFloat() * 2.75f)
                val nextX = (startX * cos(angle) + kickPx * sin(angle)) * decay
                swayXPx.snapTo(nextX)
                if (t >= 1f) break
            }
            swayXPx.snapTo(0f)
        }
    }

    fun triggerThemeSwitch() {
        val origin = bulbCenterInRoot
        revealJob?.cancel()
        revealJob = scope.launch {
            val captured = runCatching { captureLayer.toImageBitmap() }.getOrNull()
            if (captured != null) {
                revealOrigin = origin
                revealSnapshot = captured
                revealProgress.snapTo(0f)
                latestToggle()
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 580, easing = RevealEasing),
                )
                revealSnapshot = null
            } else {
                latestToggle()
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val fullWidthPx = constraints.maxWidth.toFloat()
        val fullHeightPx = constraints.maxHeight.toFloat()

        // 1. Full-screen expanding circular reveal over the newly switched theme
        val snapshot = revealSnapshot
        if (snapshot != null) {
            val maxRadius = hypot(
                maxOf(revealOrigin.x, fullWidthPx - revealOrigin.x),
                maxOf(revealOrigin.y, fullHeightPx - revealOrigin.y),
            ) + 32f
            val currentRadius = (maxRadius * revealProgress.value).coerceAtLeast(1f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val circlePath = Path().apply {
                    addOval(
                        Rect(
                            left = revealOrigin.x - currentRadius,
                            top = revealOrigin.y - currentRadius,
                            right = revealOrigin.x + currentRadius,
                            bottom = revealOrigin.y + currentRadius,
                        ),
                    )
                }
                clipPath(path = circlePath, clipOp = ClipOp.Difference) {
                    drawImage(
                        image = snapshot,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    )
                }
                val edgeAlpha = (1f - revealProgress.value) * 0.42f
                if (edgeAlpha > 0.01f) {
                    drawCircle(
                        color = accentGlow.copy(alpha = edgeAlpha),
                        radius = currentRadius,
                        center = revealOrigin,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
        }

        // 2. Top-Right Hanging Pull-Cord Lightbulb
        if (visible) {
            var rawDragY by remember { mutableFloatStateOf(0f) }
            var rawDragX by remember { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 14.dp),
            ) {
                val anchorX = with(density) { (bulbSizeDp / 2).toPx() }
                val pull = cordPullPx.value
                val sway = swayXPx.value
                val currentCordLen = restCordPx + pull

                Canvas(
                    modifier = Modifier.size(width = bulbSizeDp, height = 160.dp),
                ) {
                    val endX = anchorX + sway
                    val endY = currentCordLen

                    val capColor = if (isLight) Color(0xFF2B2E36) else Color(0xFF9EA4B2)
                    drawRoundRect(
                        color = capColor,
                        topLeft = Offset(anchorX - 5.dp.toPx(), 0f),
                        size = Size(10.dp.toPx(), 3.dp.toPx()),
                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                    )

                    val cordColor = if (isLight) {
                        Color(0xFF262932).copy(alpha = 0.85f)
                    } else {
                        Color(0xFFD9DEE8).copy(alpha = 0.80f)
                    }
                    val cordPath = Path().apply {
                        moveTo(anchorX, 2.dp.toPx())
                        quadraticTo(
                            anchorX + sway * 0.42f,
                            endY * 0.52f,
                            endX,
                            endY,
                        )
                    }
                    drawPath(
                        path = cordPath,
                        color = cordColor,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                val tiltDegrees = (sway / maxSwayPx.coerceAtLeast(1f)) * -22f

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = swayXPx.value.roundToInt(),
                                y = (restCordPx + cordPullPx.value - 2f).roundToInt(),
                            )
                        }
                        .size(width = bulbSizeDp, height = 44.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            bulbCenterInRoot = Offset(
                                x = pos.x + coords.size.width / 2f,
                                y = pos.y + globeCenterYPx,
                            )
                        }
                        .semantics {
                            role = Role.Switch
                            contentDescription = if (isLight) {
                                "Pull down to switch to dark theme"
                            } else {
                                "Pull down to switch to light theme"
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        cordPullPx.animateTo(
                                            targetValue = with(density) { 15.dp.toPx() },
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessMedium,
                                            ),
                                        )
                                        cordPullPx.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.42f,
                                                stiffness = 380f,
                                            ),
                                        )
                                    }
                                    startPendulumSwing(with(density) { 22.dp.toPx() }, 1f)
                                },
                            )
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = {
                                    swingJob?.cancel()
                                    isDragging = true
                                    isArmed = false
                                    rawDragY = cordPullPx.value
                                    rawDragX = swayXPx.value
                                },
                                onDragEnd = {
                                    isDragging = false
                                    val pulledAmount = cordPullPx.value
                                    val biasDir = if (abs(rawDragX) > 2f) rawDragX else 1f
                                    val shouldToggle = isArmed || pulledAmount >= thresholdPx
                                    isArmed = false
                                    if (shouldToggle) {
                                        triggerThemeSwitch()
                                    }
                                    scope.launch {
                                        cordPullPx.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.44f,
                                                stiffness = 350f,
                                            ),
                                        )
                                    }
                                    startPendulumSwing(pulledAmount, biasDir)
                                },
                                onDragCancel = {
                                    isDragging = false
                                    isArmed = false
                                    val pulledAmount = cordPullPx.value
                                    val biasDir = if (abs(rawDragX) > 2f) rawDragX else 1f
                                    scope.launch {
                                        cordPullPx.animateTo(0f, spring(dampingRatio = 0.5f))
                                    }
                                    startPendulumSwing(pulledAmount, biasDir)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawDragY = (rawDragY + dragAmount.y).coerceAtLeast(-6f)
                                    rawDragX = (rawDragX + dragAmount.x * 0.60f).coerceIn(-maxSwayPx, maxSwayPx)

                                    val dampedY = if (rawDragY >= 0f) {
                                        maxPullPx * tanh(rawDragY / (maxPullPx * 0.92f))
                                    } else {
                                        rawDragY * 0.35f
                                    }

                                    scope.launch { cordPullPx.snapTo(dampedY) }
                                    scope.launch { swayXPx.snapTo(rawDragX) }

                                    if (!isArmed && dampedY >= thresholdPx) {
                                        isArmed = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else if (isArmed && dampedY < thresholdPx * 0.78f) {
                                        isArmed = false
                                    }
                                },
                            )
                        },
                ) {
                    HangingBulbIcon(
                        isLightTheme = isLight,
                        armedFraction = armedGlow,
                        tiltDegrees = tiltDegrees,
                        accentStart = accentStart,
                        accentEnd = accentEnd,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HangingBulbIcon(
    isLightTheme: Boolean,
    armedFraction: Float,
    tiltDegrees: Float,
    accentStart: Color,
    accentEnd: Color,
    modifier: Modifier = Modifier,
) {
    val litFactor = if (!isLightTheme) {
        1f - armedFraction * 0.35f
    } else {
        armedFraction * 0.90f
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val topY = 0f

        rotate(degrees = tiltDegrees, pivot = Offset(cx, topY)) {
            val globeR = 11.8.dp.toPx()
            val globeCenterY = 18.8.dp.toPx()
            val globeCenter = Offset(cx, globeCenterY)

            // Warm glow halo behind lit spherical globe
            if (litFactor > 0.05f) {
                val haloR = 23.dp.toPx() * (0.85f + 0.25f * litFactor)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFD56B).copy(alpha = 0.55f * litFactor),
                            accentEnd.copy(alpha = 0.24f * litFactor),
                            Color.Transparent,
                        ),
                        center = globeCenter,
                        radius = haloR,
                    ),
                    radius = haloR,
                    center = globeCenter,
                )
            }

            // Compact screw socket cap
            val baseW = 7.6.dp.toPx()
            val baseH = 4.6.dp.toPx()
            val baseLeft = cx - baseW / 2f
            val baseColor = if (isLightTheme) Color(0xFF2B2F3A) else Color(0xFF9EA5B5)
            drawRoundRect(
                color = baseColor,
                topLeft = Offset(baseLeft, 0.4.dp.toPx()),
                size = Size(baseW, baseH),
                cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx()),
            )
            drawLine(
                color = if (isLightTheme) Color.White.copy(alpha = 0.35f) else Color(0xFF1F222A),
                start = Offset(baseLeft + 1.2.dp.toPx(), 2.6.dp.toPx()),
                end = Offset(baseLeft + baseW - 1.2.dp.toPx(), 2.6.dp.toPx()),
                strokeWidth = 0.85.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Round spherical globe bulb silhouette seamlessly connected to compact collar
            val neckTop = baseH + 0.2.dp.toPx()
            val neckHalf = 3.5.dp.toPx()
            val shoulderCos = 0.53f
            val shoulderSin = 0.848f
            val shoulderRightX = cx + globeR * shoulderCos
            val shoulderLeftX = cx - globeR * shoulderCos
            val shoulderY = globeCenterY - globeR * shoulderSin

            val globeRect = Rect(
                left = cx - globeR,
                top = globeCenterY - globeR,
                right = cx + globeR,
                bottom = globeCenterY + globeR,
            )

            val bulbPath = Path().apply {
                moveTo(cx - neckHalf, neckTop)
                lineTo(cx + neckHalf, neckTop)
                quadraticTo(
                    cx + neckHalf + 0.4.dp.toPx(),
                    (neckTop + shoulderY) * 0.55f,
                    shoulderRightX,
                    shoulderY,
                )
                arcTo(
                    rect = globeRect,
                    startAngleDegrees = -58f,
                    sweepAngleDegrees = 296f,
                    forceMoveTo = false,
                )
                quadraticTo(
                    cx - neckHalf - 0.4.dp.toPx(),
                    (neckTop + shoulderY) * 0.55f,
                    cx - neckHalf,
                    neckTop,
                )
                close()
            }

            // Spherical glass fill
            val fillBrush = if (litFactor > 0.25f) {
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF8D6),
                        Color(0xFFFFCA58),
                        Color(0xFFFF9642).copy(alpha = 0.92f),
                    ),
                    center = globeCenter,
                    radius = globeR * 1.15f,
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        if (isLightTheme) Color.White.copy(alpha = 0.94f) else Color(0xFF333640),
                        if (isLightTheme) Color(0xFFDCE1EC).copy(alpha = 0.86f) else Color(0xFF23252C),
                    ),
                    start = Offset(cx - globeR, globeCenterY - globeR),
                    end = Offset(cx + globeR, globeCenterY + globeR),
                )
            }
            drawPath(path = bulbPath, brush = fillBrush)

            // Crisp circular outline
            val outlineColor = when {
                armedFraction > 0.2f -> accentStart
                !isLightTheme -> Color(0xFFFFDE8A).copy(alpha = 0.92f)
                else -> Color(0xFF262A34)
            }
            drawPath(
                path = bulbPath,
                color = outlineColor,
                style = Stroke(width = 1.55.dp.toPx(), join = StrokeJoin.Round),
            )

            // Filament stems & arc inside center of spherical bulb
            val filamentColor = when {
                litFactor > 0.25f -> Color(0xFFFFFBEB)
                isLightTheme -> Color(0xFF474D5C)
                else -> Color(0xFF8C92A3)
            }
            val filTop = neckTop + 2.8.dp.toPx()
            val filMid = globeCenterY + 1.5.dp.toPx()
            val filamentPath = Path().apply {
                moveTo(cx - 2.dp.toPx(), filTop)
                lineTo(cx - 2.8.dp.toPx(), filMid)
                lineTo(cx - 0.8.dp.toPx(), filMid - 1.8.dp.toPx())
                lineTo(cx + 0.8.dp.toPx(), filMid + 1.2.dp.toPx())
                lineTo(cx + 2.8.dp.toPx(), filMid)
                lineTo(cx + 2.dp.toPx(), filTop)
            }
            drawPath(
                path = filamentPath,
                color = filamentColor,
                style = Stroke(
                    width = 1.15.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // Glossy curved specular highlight inside the round globe
            val highlightR = globeR * 0.72f
            drawArc(
                color = Color.White.copy(alpha = if (isLightTheme) 0.74f else 0.45f),
                startAngle = 128f,
                sweepAngle = 46f,
                useCenter = false,
                topLeft = Offset(cx - highlightR, globeCenterY - highlightR),
                size = Size(highlightR * 2f, highlightR * 2f),
                style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}