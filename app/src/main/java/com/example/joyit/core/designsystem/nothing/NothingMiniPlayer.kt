package com.example.joyit.core.designsystem.nothing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class NothingMiniSwipeAxis { HORIZONTAL, VERTICAL }

@Composable
fun NothingMiniPlayer(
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
                var axis: NothingMiniSwipeAxis? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break
                    if (!change.pressed) {
                        when (axis) {
                            NothingMiniSwipeAxis.HORIZONTAL -> {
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

                            NothingMiniSwipeAxis.VERTICAL -> {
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
                            if (!currentIsPlaying && dx > 0f) axis = NothingMiniSwipeAxis.HORIZONTAL
                        } else if (dy < -touchSlop && abs(dy) > abs(dx)) {
                            axis = NothingMiniSwipeAxis.VERTICAL
                        }
                    }
                    when (axis) {
                        NothingMiniSwipeAxis.HORIZONTAL -> {
                            change.consume()
                            val clamped = if (!currentIsPlaying) dx.coerceAtLeast(0f) else 0f
                            scope.launch { offsetX.snapTo(clamped) }
                        }

                        NothingMiniSwipeAxis.VERTICAL -> {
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

    val shape = RoundedCornerShape(22.dp)
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (activeAccent.luminance() > 0.65f) Color(0xFF111114) else Color.White

    Box(
        modifier = modifier
            .then(gestureModifier)
            .fillMaxWidth()
            .height(68.dp)
            .clip(shape)
            .background(colors.nothingSurface)
            .nothingDotMatrix(dotColor = colors.nothingDot, step = 10.dp, dotRadius = 0.65.dp, alpha = 0.18f)
            .border(1.dp, colors.nothingBorder, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            .border(1.dp, colors.nothingBorder, CircleShape),
                    ) {
                        artwork()
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val r = (minOf(size.width, size.height) * 0.5f) - 2.dp.toPx()
                        val dotCount = 30
                        val played = progress.coerceIn(0f, 1f)
                        for (i in 0 until dotCount) {
                            val frac = i.toFloat() / dotCount
                            val angle = frac * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                            val activeDot = played > 0f && frac <= played
                            drawCircle(
                                color = if (activeDot) activeAccent else colors.nothingDot.copy(alpha = 0.45f),
                                radius = if (activeDot) 1.65.dp.toPx() else 1.15.dp.toPx(),
                                center = Offset(cx + r * cos(angle), cy + r * sin(angle)),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
                MiniNothingControlButton(
                    icon = Icons.Rounded.SkipPrevious,
                    description = "Previous",
                    onClick = onPrevious,
                    enabled = canSkipPrevious,
                    size = 34.dp,
                    iconSize = 18.dp,
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(activeAccent)
                    .glassClickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = onAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
            MiniNothingControlButton(
                icon = Icons.Rounded.SkipNext,
                description = "Next",
                onClick = onNext,
                enabled = canSkipNext,
                size = 34.dp,
                iconSize = 18.dp,
            )
        }
    }
}

@Composable
private fun MiniNothingControlButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    NothingIconBadge(
        modifier = Modifier
            .size(size)
            .glassClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        fill = colors.nothingSurfaceElevated,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) accent else colors.iconDisabled,
            modifier = Modifier.size(iconSize),
        )
    }
}