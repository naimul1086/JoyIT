package com.example.joyit.feature.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.feature.player.VideoPlayerUiState
import kotlinx.coroutines.delay
import kotlin.math.abs

/** Surface fill for floating menus/panels over the video player and NowPlaying screen. */
@Composable
fun playerGlassFill(): Color {
    val colors = JoyTheme.colors
    return when {
        colors.isNeumorph -> colors.neuSurface
        colors.isLight -> lerp(Color.White, colors.background, 0.16f).copy(alpha = 0.96f)
        else -> lerp(colors.backgroundSecondary, Color(0xFF0E0C16), 0.16f).copy(alpha = 0.90f)
    }
}

val PlaybackSpeeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

// Survives AnimatedVisibility fade-out/in so remaining (-time) stays sticky when controls auto-hide and reopen.
private var persistedShowRemaining by mutableStateOf(false)

fun formatSpeed(speed: Float): String {
    val whole = speed.toInt()
    return if (speed == whole.toFloat()) "${whole}x" else "${speed}x"
}

/**
 * Video HUD icon button:
 * - [glassy] = true draws a sleek dark-tinted crystal liquid-glass circle over video.
 * - [glassy] = false keeps the button completely transparent (for center play/-10s/+10s controls).
 */
@Composable
fun PlayerIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
    alpha: Float = 1f,
    glassy: Boolean = true,
    active: Boolean = false,
) {
    val ink = JoyTheme.colors.onVideo
    val accentEnd = JoyAccent.end
    val accentGlow = JoyAccent.glow

    val glassModifier = if (glassy) {
        val fill = if (active) {
            lerp(Color(0xFF171324), accentEnd, 0.38f).copy(alpha = 0.60f)
        } else {
            lerp(Color(0xFF100E18), accentGlow, 0.14f).copy(alpha = 0.42f)
        }
        val sheenBrush = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = if (active) 0.24f else 0.16f),
            0.45f to Color.Transparent,
        )
        val borderBrush = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (active) 0.72f else 0.50f),
                Color.White.copy(alpha = 0.12f),
                (if (active) accentEnd else accentGlow).copy(alpha = if (active) 0.52f else 0.34f),
            ),
        )
        Modifier
            .clip(CircleShape)
            .background(fill)
            .background(sheenBrush)
            .border(0.9.dp, borderBrush, CircleShape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(glassModifier)
            .glassClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) ink.copy(alpha = alpha) else ink.copy(alpha = 0.35f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerControls(
    title: String,
    state: VideoPlayerUiState,
    player: Player?,
    rotationMode: RotationMode,
    onBack: () -> Unit,
    onRotationClick: () -> Unit,
    onSubtitleClick: () -> Unit,
    onAudioClick: () -> Unit,
    onMenuClick: () -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onScaleClick: () -> Unit,
    onLockClick: () -> Unit,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    onPlayAsAudioClick: () -> Unit = {},
    onQueueClick: () -> Unit = {},
    onPipClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val shade = colors.videoCanvas
    val showPause = state.playWhenReady && !state.isEnded
    val subtitlesActive = state.subtitleTracks.any { it.selected }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(shade.copy(alpha = 0.14f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(120.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(shade.copy(alpha = 0.52f), Color.Transparent),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(190.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, shade.copy(alpha = 0.62f)),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            // Top bar: crystal circular buttons around the scrolling title
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlayerIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    iconSize = 21.dp,
                )
                Text(
                    text = title,
                    style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.onVideo,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .basicMarquee(iterations = Int.MAX_VALUE),
                )
                PlayerIconButton(
                    icon = Icons.Rounded.Subtitles,
                    contentDescription = "Subtitles",
                    onClick = {
                        onInteraction()
                        onSubtitleClick()
                    },
                    size = 38.dp,
                    iconSize = 20.dp,
                    alpha = if (subtitlesActive) 1f else 0.78f,
                    active = subtitlesActive,
                )
                if (isLandscape) {
                    PlayerIconButton(
                        icon = Icons.Rounded.Audiotrack,
                        contentDescription = "Audio tracks",
                        onClick = {
                            onInteraction()
                            onAudioClick()
                        },
                        size = 38.dp,
                        iconSize = 20.dp,
                    )
                }
                PlayerIconButton(
                    icon = Icons.Rounded.Headphones,
                    contentDescription = "Play as audio",
                    onClick = {
                        onInteraction()
                        onPlayAsAudioClick()
                    },
                    size = 38.dp,
                    iconSize = 20.dp,
                )
                PlayerIconButton(
                    icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                    contentDescription = "Queue",
                    onClick = {
                        onInteraction()
                        onQueueClick()
                    },
                    size = 38.dp,
                    iconSize = 22.dp,
                )
                PlayerIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    onClick = {
                        onInteraction()
                        onMenuClick()
                    },
                    size = 38.dp,
                    iconSize = 21.dp,
                )
            }

            // Center transport controls: intentionally transparent over the video
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                PlayerIconButton(
                    icon = Icons.Rounded.Replay10,
                    contentDescription = "Back 10 seconds",
                    onClick = {
                        onInteraction()
                        onSeekBack()
                    },
                    size = 56.dp,
                    iconSize = 38.dp,
                    glassy = false,
                )
                PlayerIconButton(
                    icon = if (showPause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (showPause) "Pause" else "Play",
                    onClick = {
                        onInteraction()
                        onPlayPause()
                    },
                    size = 84.dp,
                    iconSize = 60.dp,
                    glassy = false,
                )
                PlayerIconButton(
                    icon = Icons.Rounded.Forward10,
                    contentDescription = "Forward 10 seconds",
                    onClick = {
                        onInteraction()
                        onSeekForward()
                    },
                    size = 56.dp,
                    iconSize = 38.dp,
                    glassy = false,
                )
            }

            // Left edge: glassy touch lock
            PlayerIconButton(
                icon = Icons.Rounded.Lock,
                contentDescription = "Lock screen",
                onClick = onLockClick,
                modifier = Modifier.align(Alignment.CenterStart),
                size = 40.dp,
                iconSize = 20.dp,
            )

            // Right edge: glassy rotation toggle
            PlayerIconButton(
                icon = rotationMode.icon,
                contentDescription = "Screen rotation: ${rotationMode.label}",
                onClick = {
                    onInteraction()
                    onRotationClick()
                },
                modifier = Modifier.align(Alignment.CenterEnd),
                size = 40.dp,
                iconSize = 20.dp,
            )

            // Bottom seek row + glassy action buttons
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SeekRow(
                    player = player,
                    isPlaying = state.isPlaying,
                    fallbackDurationMs = state.durationMs,
                    onSeekTo = onSeekTo,
                    onInteraction = onInteraction,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerIconButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous video",
                            onClick = {
                                onInteraction()
                                onPrevious()
                            },
                            enabled = state.hasPrevious,
                            size = 40.dp,
                            iconSize = 24.dp,
                        )
                        PlayerIconButton(
                            icon = if (showPause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (showPause) "Pause" else "Play",
                            onClick = {
                                onInteraction()
                                onPlayPause()
                            },
                            size = 46.dp,
                            iconSize = 30.dp,
                            active = true,
                        )
                        PlayerIconButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "Next video",
                            onClick = {
                                onInteraction()
                                onNext()
                            },
                            enabled = state.hasNext,
                            size = 40.dp,
                            iconSize = 24.dp,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SpeedButton(
                            speed = state.speed,
                            onClick = {
                                onInteraction()
                                onSpeedClick()
                            },
                        )
                        if (isLandscape) {
                            val repeatOn = state.repeatMode != Player.REPEAT_MODE_OFF
                            PlayerIconButton(
                                icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = when (state.repeatMode) {
                                    Player.REPEAT_MODE_ONE -> "Repeat one"
                                    Player.REPEAT_MODE_ALL -> "Repeat all"
                                    else -> "Repeat off"
                                },
                                onClick = {
                                    onInteraction()
                                    onRepeatClick()
                                },
                                size = 38.dp,
                                iconSize = 20.dp,
                                alpha = if (repeatOn) 1f else 0.72f,
                                active = repeatOn,
                            )
                        }
                        PlayerIconButton(
                            icon = Icons.Rounded.AspectRatio,
                            contentDescription = "Change screen fit",
                            onClick = {
                                onInteraction()
                                onScaleClick()
                            },
                            size = 38.dp,
                            iconSize = 20.dp,
                        )
                        if (isLandscape && onPipClick != null) {
                            PlayerIconButton(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = "Picture-in-picture",
                                onClick = {
                                    onInteraction()
                                    onPipClick()
                                },
                                size = 38.dp,
                                iconSize = 20.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedButton(speed: Float, onClick: () -> Unit) {
    val fill = lerp(Color(0xFF100E18), JoyAccent.glow, 0.14f).copy(alpha = 0.42f)
    val sheenBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.16f),
        0.45f to Color.Transparent,
    )
    val borderBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.50f),
            Color.White.copy(alpha = 0.12f),
            JoyAccent.glow.copy(alpha = 0.34f),
        ),
    )
    Box(
        modifier = Modifier
            .height(38.dp)
            .widthIn(min = 46.dp)
            .clip(CircleShape)
            .background(fill)
            .background(sheenBrush)
            .border(0.9.dp, borderBrush, CircleShape)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = formatSpeed(speed),
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = JoyTheme.colors.onVideo,
        )
    }
}

@Composable
private fun SeekRow(
    player: Player?,
    isPlaying: Boolean,
    fallbackDurationMs: Long,
    onSeekTo: (Long) -> Unit,
    onInteraction: () -> Unit,
) {
    val colors = JoyTheme.colors
    val snapshot by rememberProgressSnapshot(player, isPlaying)
    val duration = if (snapshot.durationMs > 0) snapshot.durationMs else fallbackDurationMs

    var scrub by remember { mutableStateOf<Float?>(null) }
    var commitTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(commitTick) {
        if (commitTick > 0) {
            delay(450)
            scrub = null
        }
    }

    val scrubValue = scrub
    val shownFraction = scrubValue ?: snapshot.progress
    val shownPosition =
        if (scrubValue != null) (scrubValue * duration).toLong() else snapshot.positionMs
    val remaining = (duration - shownPosition).coerceAtLeast(0L)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = formatDuration(shownPosition),
            style = JoyTheme.typography.labelMedium,
            color = colors.onVideo,
        )
        GlassSeekBar(
            progress = shownFraction,
            buffered = snapshot.bufferedFraction,
            onSeekPreview = { fraction ->
                scrub = fraction
                onInteraction()
            },
            onSeekCommit = { fraction ->
                scrub = fraction
                commitTick++
                onInteraction()
                onSeekTo((fraction * duration).toLong())
            },
            enabled = duration > 0,
            activeStartColor = colors.accentStart,
            activeColor = colors.accentEnd,
            trackColor = Color.White.copy(alpha = 0.22f),
            bufferColor = Color.White.copy(alpha = 0.36f),
            trackHeight = 5.dp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (persistedShowRemaining) "-${formatDuration(remaining)}" else formatDuration(duration),
            style = JoyTheme.typography.labelMedium,
            color = colors.onVideoMuted,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) {
                    onInteraction()
                    persistedShowRemaining = !persistedShowRemaining
                }
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )
    }
}

/** Compact floating speed chooser. Tap outside to close. */
@Composable
fun SpeedPicker(
    current: Float,
    onSelect: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val pillShape = JoyTheme.shapes.pill
    val selectedInk = if (colors.accentEnd.luminance() > 0.62f) Color(0xFF141418) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassSurface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 14.dp, end = 14.dp, bottom = 92.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = playerGlassFill(),
            elevation = 14.dp,
            floating = true,
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Playback speed",
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    PlaybackSpeeds.forEach { speed ->
                        val selected = abs(speed - current) < 0.01f
                        val chipMod = when {
                            selected -> Modifier
                                .weight(1f)
                                .height(38.dp)
                                .accentGlowShadow(
                                    glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.42f),
                                    offsetY = 2.dp,
                                    blur = 8.dp,
                                    cornerRadius = 19.dp,
                                )
                                .clip(pillShape)
                                .background(JoyAccent.brush)
                                .then(
                                    if (!isNeumorph) {
                                        Modifier.border(
                                            0.85.dp,
                                            Color.White.copy(alpha = if (colors.isLight) 0.65f else 0.36f),
                                            pillShape,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                            isNeumorph -> {
                                val raisedPill = lerp(
                                    colors.neuSurface,
                                    Color.White,
                                    if (colors.isLight) 0.58f else 0.12f,
                                )
                                Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .neumorphicShadow(
                                        shape = pillShape,
                                        surfaceColor = raisedPill,
                                        offset = 2.5.dp,
                                        blur = 5.5.dp,
                                        cornerRadius = 19.dp,
                                        floating = true,
                                    )
                                    .clip(pillShape)
                                    .border(
                                        0.6.dp,
                                        Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                                        pillShape,
                                    )
                            }
                            else -> Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(pillShape)
                                .background(colors.glassOverlay)
                                .border(0.8.dp, colors.glassBorder, pillShape)
                        }

                        Box(
                            modifier = chipMod.glassClickable(onClick = { onSelect(speed) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = formatSpeed(speed),
                                style = JoyTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (selected) selectedInk else colors.textPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Compact floating pill to unlock screen touch. */
@Composable
fun LockedOverlay(
    visible: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 38.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            GlassSurface(
                modifier = Modifier.glassClickable(onClick = onUnlock),
                shape = JoyTheme.shapes.pill,
                fill = playerGlassFill(),
                elevation = 12.dp,
                floating = true,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = colors.iconPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Locked. Tap to unlock",
                        style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}