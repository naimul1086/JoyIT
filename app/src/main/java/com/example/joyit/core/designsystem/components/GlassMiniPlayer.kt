package com.example.joyit.core.designsystem.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class MiniSwipeAxis {
    HORIZONTAL,
    VERTICAL,
}

@Composable
fun GlassMiniPlayer(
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

    LaunchedEffect(title) {
        offsetX.snapTo(0f)
        offsetY.snapTo(0f)
    }

    val gestureModifier = Modifier
        .pointerInput(dismissThresholdPx, openThresholdPx, maxLiftPx) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                val startPos = down.position
                var axis: MiniSwipeAxis? = null

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break

                    if (!change.pressed) {
                        when (axis) {
                            MiniSwipeAxis.HORIZONTAL -> {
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
                            MiniSwipeAxis.VERTICAL -> {
                                change.consume()
                                val shouldOpen = offsetY.value <= -openThresholdPx
                                scope.launch {
                                    offsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 460f))
                                }
                                if (shouldOpen) {
                                    currentOnClick()
                                }
                            }
                            null -> Unit
                        }
                        break
                    }

                    val dx = change.position.x - startPos.x
                    val dy = change.position.y - startPos.y

                    if (axis == null) {
                        if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                            if (!currentIsPlaying && dx > 0f) {
                                axis = MiniSwipeAxis.HORIZONTAL
                            }
                        } else if (dy < -touchSlop && abs(dy) > abs(dx)) {
                            axis = MiniSwipeAxis.VERTICAL
                        }
                    }

                    when (axis) {
                        MiniSwipeAxis.HORIZONTAL -> {
                            change.consume()
                            val clamped = if (!currentIsPlaying) dx.coerceAtLeast(0f) else 0f
                            scope.launch { offsetX.snapTo(clamped) }
                        }
                        MiniSwipeAxis.VERTICAL -> {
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

    if (colors.isNeumorph) {
        val capsuleShape = RoundedCornerShape(26.dp)
        val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd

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
                    floating = true, // Floats over scrolling thumbnails: crisp elevation without white halo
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
                                .size(42.dp)
                                .clip(CircleShape),
                        ) {
                            artwork()
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.6.dp.toPx()
                            drawArc(
                                color = colors.neuInset,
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
                    MiniNeuButton(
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
                        tint = Color.White,
                        modifier = Modifier.size(23.dp),
                    )
                }
                MiniNeuButton(
                    icon = Icons.Rounded.SkipNext,
                    description = "Next",
                    onClick = onNext,
                    enabled = canSkipNext,
                    size = 38.dp,
                    iconSize = 20.dp,
                )
            }
        }
        return
    }

    val shape = RoundedCornerShape(18.dp)
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    val blurPx = with(density) { 18.dp.toPx() }
    val blurEffect = remember(blurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
        } else null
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

        GlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
            fill = frostedFill,
            elevation = JoyDimensions.ElevationFloating,
            floating = true,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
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
                        Box(modifier = Modifier.size(44.dp)) { artwork() }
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
                        MiniIconButton(
                            icon = Icons.Rounded.SkipPrevious,
                            description = "Previous",
                            onClick = onPrevious,
                            enabled = canSkipPrevious,
                            size = 34.dp,
                            iconSize = 18.dp,
                        )
                    }
                    MiniIconButton(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        description = if (isPlaying) "Pause" else "Play",
                        onClick = onPlayPause,
                    )
                    MiniIconButton(
                        icon = Icons.Rounded.SkipNext,
                        description = "Next",
                        onClick = onNext,
                        enabled = canSkipNext,
                    )
                }
                GlassProgressIndicator(
                    progress = progress,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                    height = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun MiniNeuButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp,
) {
    val colors = JoyTheme.colors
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
            tint = if (enabled) colors.iconPrimary else colors.iconDisabled,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun MiniIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
) {
    val colors = JoyTheme.colors
    GlassIconBadge(
        modifier = Modifier
            .size(size)
            .glassClickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        elevation = 2.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) colors.iconPrimary else colors.iconDisabled,
            modifier = Modifier.size(iconSize),
        )
    }
}