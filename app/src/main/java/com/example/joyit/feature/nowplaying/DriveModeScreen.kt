package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.VinylDisc
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.image.AudioArtwork
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.data.local.TrackMetadataStore

/**
 * Simplified, high-contrast, oversized-touch-target overlay tailored for safe driving control.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DriveModeOverlay(
    state: NowPlayingUiState,
    isFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val heroTint = if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White

    val bgBrush = when {
        isNothing -> Brush.verticalGradient(listOf(colors.nothingCanvas, colors.nothingCanvas))
        isNeumorph -> Brush.verticalGradient(listOf(colors.neuSurface, colors.backgroundSecondary))
        else -> Brush.verticalGradient(
            listOf(
                colors.background,
                lerp(colors.backgroundSecondary, accent, if (isLight) 0.08f else 0.14f),
            ),
        )
    }

    val metadataRevision by TrackMetadataStore.revision.collectAsStateWithLifecycle()
    val request = remember(state.uri, state.isVideo, metadataRevision) {
        ImageRequest.Builder(context)
            .data(if (state.isVideo) state.uri else AudioArtwork(state.uri, null, revision = metadataRevision))
            .apply { if (state.isVideo) videoFrameMillis(1_000) }
            .size(768)
            .build()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .pointerInput(Unit) { detectTapGestures(onTap = { }) }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 22.dp, vertical = 14.dp),
    ) {
        val compactHeight = maxHeight < 640.dp
        val artworkSize = (maxWidth * 0.56f).coerceIn(168.dp, if (compactHeight) 196.dp else 244.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Drive Mode badge + high-contrast Exit pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isNothing -> colors.nothingSurface
                                    isNeumorph -> lerp(colors.neuSurface, accent, if (isLight) 0.14f else 0.22f)
                                    else -> accent.copy(alpha = 0.18f)
                                },
                            )
                            .then(
                                if (isNothing) Modifier.border(1.dp, accent, CircleShape) else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (isNothing) "DRIVE // MODE" else "Drive Mode",
                            style = if (isNothing) {
                                JoyTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                )
                            } else {
                                JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            },
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Large controls for quick glance",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                DriveExitButton(
                    accent = accent,
                    onClick = onExit,
                )
            }

            // Oversized Artwork + Title & Artist
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 14.dp else 20.dp),
            ) {
                val artShape = RoundedCornerShape(28.dp)
                val artModifier = Modifier
                    .size(artworkSize)
                    .then(
                        when {
                            isNeumorph -> Modifier.neumorphicShadow(
                                shape = artShape,
                                surfaceColor = colors.neuSurface,
                                elevation = 10.dp,
                                offset = 5.dp,
                                cornerRadius = 28.dp,
                                floating = true,
                            )
                            isNothing -> Modifier
                            else -> Modifier.accentGlowShadow(
                                glowColor = colors.accentGlow.copy(alpha = if (isLight) 0.24f else 0.38f),
                                offsetY = 8.dp,
                                blur = 20.dp,
                                cornerRadius = 28.dp,
                            )
                        },
                    )
                    .clip(artShape)
                    .background(if (isNothing) colors.nothingSurface else colors.neuSurface)
                    .border(
                        width = if (isNothing) 1.2.dp else 0.9.dp,
                        color = if (isNothing) colors.nothingBorder else Color.White.copy(alpha = if (isLight) 0.60f else 0.14f),
                        shape = artShape,
                    )

                Box(
                    modifier = artModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    SubcomposeAsyncImage(
                        model = request,
                        contentDescription = state.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = { SkeletonBox(Modifier.fillMaxSize(), RectangleShape) },
                        error = { VinylDisc(isPlaying = state.isPlaying, modifier = Modifier.fillMaxSize()) },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = state.title.ifBlank { "No track playing" },
                        style = JoyTheme.typography.headlineMedium.copy(
                            fontSize = if (compactHeight) 22.sp else 26.sp,
                            lineHeight = if (compactHeight) 27.sp else 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Text(
                        text = state.subtitle.ifBlank { "Unknown artist" },
                        style = JoyTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Giant Transport Buttons (Prev / Play-Pause / Next)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DriveTransportCircleButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    size = 76.dp,
                    iconSize = 36.dp,
                    enabled = true,
                    accent = accent,
                    onClick = onPrevious,
                )

                val playSize = if (compactHeight) 88.dp else 98.dp
                Box(
                    modifier = Modifier
                        .size(playSize)
                        .then(
                            if (isNothing) {
                                Modifier
                            } else {
                                Modifier.accentGlowShadow(
                                    glowColor = JoyAccent.glow.copy(alpha = if (isNeumorph) 0.34f else 0.48f),
                                    offsetY = 6.dp,
                                    blur = 18.dp,
                                    cornerRadius = playSize / 2,
                                )
                            },
                        )
                        .clip(CircleShape)
                        .then(
                            if (isNothing) Modifier.background(accent) else Modifier.background(JoyAccent.brush),
                        )
                        .border(
                            width = 1.dp,
                            color = if (isNothing) accent else Color.White.copy(alpha = 0.32f),
                            shape = CircleShape,
                        )
                        .glassClickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.wantsPlayback) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (state.wantsPlayback) "Pause" else "Play",
                        tint = heroTint,
                        modifier = Modifier.size(48.dp),
                    )
                }

                DriveTransportCircleButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    size = 76.dp,
                    iconSize = 36.dp,
                    enabled = state.canSkipNext,
                    accent = accent,
                    onClick = onNext,
                )
            }

            // Bottom spaced Shuffle / Repeat / Favorite chips
            val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
            val repeatLabel = when (state.repeatMode) {
                Player.REPEAT_MODE_ONE -> "Repeat 1"
                Player.REPEAT_MODE_ALL -> "Repeat All"
                else -> "Repeat Off"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DriveModeToggleChip(
                    icon = Icons.Rounded.Shuffle,
                    label = if (state.shuffle) "Shuffle On" else "Shuffle",
                    selected = state.shuffle,
                    accent = accent,
                    onClick = onToggleShuffle,
                    modifier = Modifier.weight(1f),
                )
                DriveModeToggleChip(
                    icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    label = repeatLabel,
                    selected = repeatActive,
                    accent = accent,
                    onClick = onCycleRepeat,
                    modifier = Modifier.weight(1f),
                )
                DriveModeToggleChip(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (isFavorite) "Saved" else "Favorite",
                    selected = isFavorite,
                    accent = accent,
                    onClick = onToggleFavorite,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DriveExitButton(
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val shape = RoundedCornerShape(14.dp)

    val mod = when {
        isNothing -> Modifier
            .clip(shape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, shape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                elevation = 5.dp,
                offset = 2.8.dp,
                blur = 6.dp,
                cornerRadius = 14.dp,
                floating = true,
            )
            .clip(shape)
            .background(colors.neuSurface)
        else -> Modifier
            .clip(shape)
            .background(colors.iconGlassFill)
            .border(0.9.dp, colors.glassBorder.copy(alpha = if (isLight) 0.55f else 0.22f), shape)
    }

    Row(
        modifier = Modifier
            .height(42.dp)
            .then(mod)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Exit Drive Mode",
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "Exit",
            style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DriveTransportCircleButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing

    val mod = when {
        isNothing -> Modifier
            .clip(CircleShape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, CircleShape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = CircleShape,
                surfaceColor = colors.neuSurface,
                elevation = 8.dp,
                offset = 4.dp,
                blur = 10.dp,
                cornerRadius = size / 2,
                floating = true,
            )
            .clip(CircleShape)
            .background(colors.neuSurface)
        else -> Modifier
            .clip(CircleShape)
            .background(colors.iconGlassFill)
            .border(1.dp, colors.glassBorder.copy(alpha = if (isLight) 0.55f else 0.24f), CircleShape)
    }

    Box(
        modifier = Modifier
            .size(size)
            .then(mod)
            .glassClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) accent else accent.copy(alpha = 0.30f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun DriveModeToggleChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val shape = RoundedCornerShape(16.dp)

    val mod = when {
        isNeumorph && selected -> Modifier
            .neumorphicInset(
                shape = shape,
                insetColor = colors.neuInset,
                offset = 1.8.dp,
                blur = 4.dp,
                cornerRadius = 16.dp,
            )
            .clip(shape)
            .border(1.dp, accent.copy(alpha = 0.58f), shape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                elevation = 6.dp,
                offset = 3.dp,
                blur = 7.dp,
                cornerRadius = 16.dp,
                floating = true,
            )
            .clip(shape)
            .background(colors.neuSurface)
        isNothing -> Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.16f) else colors.nothingSurface)
            .border(1.dp, if (selected) accent else colors.nothingBorder, shape)
        else -> Modifier
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = if (isLight) 0.18f else 0.24f) else colors.glassPrimary,
            )
            .border(
                width = 0.9.dp,
                color = if (selected) accent.copy(alpha = 0.65f) else colors.glassBorder.copy(alpha = 0.36f),
                shape = shape,
            )
    }

    val contentTint = if (selected) accent else colors.textSecondary
    Row(
        modifier = modifier
            .height(48.dp)
            .then(mod)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentTint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) accent else colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}