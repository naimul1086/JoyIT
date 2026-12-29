package com.example.joyit.core.designsystem.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class GlassMiniSwipeAxis { HORIZONTAL, VERTICAL }

@Composable
fun LiquidGlassMiniPlayer(
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    canSkipNext: Boolean,
    progress: Float,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onPrevious: (() -> Unit)? = null,
    canSkipPrevious: Boolean = true,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    artwork: @Composable () -> Unit,
) {
    val colors = JoyTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentIsPlaying by rememberUpdatedState(isPlaying)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnClose by rememberUpdatedState(onClose)

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val openThresholdPx = with(density) { 36.dp.toPx() }
    val maxLiftPx = with(density) { 68.dp.toPx() }

    var artAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                artAngle = (artAngle + (now - last) / 1_000_000_000f * 24f) % 360f
                last = now
            }
        }
    }

    LaunchedEffect(title) {
        offsetX.snapTo(0f)
        offsetY.snapTo(0f)
    }

    val gestureModifier = Modifier
        .pointerInput(dismissThresholdPx, openThresholdPx, maxLiftPx) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val startPos = down.position
                var axis: GlassMiniSwipeAxis? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break
                    if (!change.pressed) {
                        when (axis) {
                            GlassMiniSwipeAxis.HORIZONTAL -> {
                                change.consume()
                                if (!currentIsPlaying && offsetX.value >= dismissThresholdPx) {
                                    scope.launch {
                                        offsetX.animateTo(
                                            targetValue = size.width.toFloat().coerceAtLeast(dismissThresholdPx * 2f),
                                            animationSpec = spring(stiffness = 480f),
                                        )
                                        currentOnClose()
                                    }
                                } else {
                                    scope.launch {
                                        offsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 460f))
                                    }
                                }
                            }

                            GlassMiniSwipeAxis.VERTICAL -> {
                                change.consume()
                                val shouldOpen = offsetY.value <= -openThresholdPx
                                scope.launch {
                                    offsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 460f))
                                }
                                if (shouldOpen) currentOnClick()
                            }

                            null -> Unit
                        }
                        break
                    }
                    val dx = change.position.x - startPos.x
                    val dy = change.position.y - startPos.y
                    if (axis == null) {
                        if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                            if (!currentIsPlaying && dx > 0f) axis = GlassMiniSwipeAxis.HORIZONTAL
                        } else if (dy < -touchSlop && abs(dy) > abs(dx)) {
                            axis = GlassMiniSwipeAxis.VERTICAL
                        }
                    }
                    when (axis) {
                        GlassMiniSwipeAxis.HORIZONTAL -> {
                            change.consume()
                            val clamped = if (!currentIsPlaying) dx.coerceAtLeast(0f) else 0f
                            scope.launch { offsetX.snapTo(clamped) }
                        }

                        GlassMiniSwipeAxis.VERTICAL -> {
                            change.consume()
                            val clamped = dy.coerceIn(-maxLiftPx, 0f)
                            scope.launch { offsetY.snapTo(clamped) }
                        }

                        null -> Unit
                    }
                }
            }
        }
        .graphicsLayer {
            translationX = offsetX.value
            translationY = offsetY.value
            val fadeFraction = (offsetX.value / (dismissThresholdPx * 1.6f)).coerceIn(0f, 0.75f)
            alpha = 1f - fadeFraction
        }

    val shape = RoundedCornerShape(18.dp)
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { 18.dp.toPx() }
    val blurEffect = remember(blurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
        } else {
            null
        }
    }
    val frostedFill = if (colors.isLight) {
        Color.White.copy(alpha = 0.72f)
    } else {
        colors.backgroundSecondary.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .then(gestureModifier)
            .fillMaxWidth()
            .height(JoyDimensions.MiniPlayerHeight)
            .onGloballyPositioned { originInRoot = it.positionInRoot() }
            .clip(shape),
    ) {
        if (backdropLayer != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = blurEffect }
                    .drawBehind {
                        val dx = -(originInRoot.x - backdropOriginInRoot.x)
                        val dy = -(originInRoot.y - backdropOriginInRoot.y)
                        translate(left = dx, top = dy) { drawLayer(backdropLayer) }
                    },
            )
        }
        LiquidGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            fill = frostedFill,
            elevation = JoyDimensions.ElevationFloating,
            floating = true,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .glassClickable(onClick = onClick),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer { rotationZ = artAngle }
                                .clip(CircleShape)
                                .border(0.8.dp, Color.White.copy(alpha = 0.52f), CircleShape),
                        ) {
                            artwork()
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.8.dp.toPx()
                            val inset = strokePx / 2f + 1.dp.toPx()
                            val arcSize = androidx.compose.ui.geometry.Size(
                                size.width - inset * 2f,
                                size.height - inset * 2f,
                            )
                            drawArc(
                                color = Color.White.copy(alpha = if (colors.isLight) 0.42f else 0.18f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx),
                            )
                            val sweep = progress.coerceIn(0f, 1f) * 360f
                            if (sweep > 0.5f) {
                                drawArc(
                                    brush = Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                                val r = arcSize.width * 0.5f
                                val headRad = ((-90f + sweep) * PI / 180.0).toFloat()
                                val hx = size.width * 0.5f + r * cos(headRad)
                                val hy = size.height * 0.5f + r * sin(headRad)
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f),
                                    radius = 1.6.dp.toPx(),
                                    center = Offset(hx, hy),
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = JoyTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onPrevious != null) {
                    GlassMiniIconButton(
                        icon = Icons.Rounded.SkipPrevious,
                        description = "Previous",
                        onClick = onPrevious,
                        enabled = canSkipPrevious,
                        size = 34.dp,
                        iconSize = 18.dp,
                    )
                }
                GlassMiniIconButton(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    description = if (isPlaying) "Pause" else "Play",
                    onClick = onPlayPause,
                )
                GlassMiniIconButton(
                    icon = Icons.Rounded.SkipNext,
                    description = "Next",
                    onClick = onNext,
                    enabled = canSkipNext,
                )
            }
        }
    }
}

@Composable
private fun GlassMiniIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    LiquidGlassIconBadge(
        modifier = Modifier
            .size(size)
            .glassClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        elevation = 2.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) accent else colors.iconDisabled,
            modifier = Modifier.size(iconSize),
        )
    }
}