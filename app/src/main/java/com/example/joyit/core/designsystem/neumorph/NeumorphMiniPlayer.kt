package com.example.joyit.core.designsystem.neumorph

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.joyit.core.designsystem.glass.accentGlowShadow
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class NeuMiniSwipeAxis { HORIZONTAL, VERTICAL }

@Composable
fun NeumorphMiniPlayer(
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
                var axis: NeuMiniSwipeAxis? = null
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break
                    if (!change.pressed) {
                        when (axis) {
                            NeuMiniSwipeAxis.HORIZONTAL -> {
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

                            NeuMiniSwipeAxis.VERTICAL -> {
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
                            if (!currentIsPlaying && dx > 0f) axis = NeuMiniSwipeAxis.HORIZONTAL
                        } else if (dy < -touchSlop && abs(dy) > abs(dx)) {
                            axis = NeuMiniSwipeAxis.VERTICAL
                        }
                    }
                    when (axis) {
                        NeuMiniSwipeAxis.HORIZONTAL -> {
                            change.consume()
                            val clamped = if (!currentIsPlaying) dx.coerceAtLeast(0f) else 0f
                            scope.launch { offsetX.snapTo(clamped) }
                        }

                        NeuMiniSwipeAxis.VERTICAL -> {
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

    val capsuleShape = RoundedCornerShape(26.dp)
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (activeAccent.luminance() > 0.65f) Color(0xFF14161D) else Color.White

    Box(
        modifier = modifier
            .then(gestureModifier)
            .fillMaxWidth()
            .height(68.dp)
            .neumorphicShadow(
                shape = capsuleShape,
                surfaceColor = colors.neuSurface,
                offset = 5.5.dp,
                blur = 12.dp,
                cornerRadius = 26.dp,
                floating = true,
            )
            .clip(capsuleShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .glassClickable(onClick = onClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer { rotationZ = artAngle }
                            .clip(CircleShape),
                    ) {
                        artwork()
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.6.dp.toPx()
                        drawArc(
                            color = colors.dividerPrimary,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx),
                        )
                        val sweep = (progress.coerceIn(0f, 1f)) * 360f
                        if (sweep > 0.5f) {
                            drawArc(
                                color = activeAccent,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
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
                MiniNeuControlButton(
                    icon = Icons.Rounded.SkipPrevious,
                    description = "Previous",
                    onClick = onPrevious,
                    enabled = canSkipPrevious,
                    size = 38.dp,
                    iconSize = 20.dp,
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .accentGlowShadow(
                        glowColor = colors.accentGlow,
                        offsetY = 3.dp,
                        blur = 10.dp,
                        isCircle = true,
                    )
                    .clip(CircleShape)
                    .background(JoyAccent.brush)
                    .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .glassClickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = onAccent,
                    modifier = Modifier.size(23.dp),
                )
            }
            MiniNeuControlButton(
                icon = Icons.Rounded.SkipNext,
                description = "Next",
                onClick = onNext,
                enabled = canSkipNext,
                size = 38.dp,
                iconSize = 20.dp,
            )
        }
    }
}

@Composable
private fun MiniNeuControlButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Box(
        modifier = Modifier
            .size(size)
            .neumorphicShadow(
                shape = CircleShape,
                surfaceColor = colors.neuSurface,
                offset = 3.2.dp,
                blur = 6.dp,
                isCircle = true,
            )
            .clip(CircleShape)
            .glassClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) accent else colors.iconDisabled,
            modifier = Modifier.size(iconSize),
        )
    }
}