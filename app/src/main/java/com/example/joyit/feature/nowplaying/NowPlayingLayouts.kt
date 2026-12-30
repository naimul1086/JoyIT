package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.image.AudioArtwork
import com.example.joyit.core.util.formatDuration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.runtime.collectAsState
import com.example.joyit.data.local.TrackMetadataStore
@Composable
fun CoverFlowStageLayout(
    state: NowPlayingUiState,
    accent: Color,
    secondaryInk: Color,
    isFavorite: Boolean,
    shownFraction: Float,
    bufferedFraction: Float,
    shownPosition: Long,
    remaining: Long,
    duration: Long,
    showRemainingTime: Boolean,
    lyricsOpen: Boolean,
    hasLyrics: Boolean,
    eqActive: Boolean,
    modeActive: Boolean,
    sleepActive: Boolean,
    sleepLabel: String,
    voiceBoostBadge: String?,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onQueueClick: () -> Unit,
    onLyricsToggle: () -> Unit,
    onVoiceBoostClick: () -> Unit,
    onEqClick: () -> Unit,
    onModeClick: () -> Unit,
    onSleepClick: () -> Unit,
    onMoreClick: () -> Unit,
    onWatchVideo: () -> Unit,
    lyricsContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph
    val entries = remember(state.queue, state.mediaId, state.title, state.subtitle, state.uri, state.isVideo) {
        state.queue.ifEmpty {
            listOf(
                QueueEntry(
                    mediaId = state.mediaId,
                    title = state.title,
                    subtitle = state.subtitle,
                    uri = state.uri,
                    isVideo = state.isVideo,
                ),
            )
        }
    }
    val count = entries.size.coerceAtLeast(1)
    val safeIndex = state.currentIndex.coerceIn(0, count - 1)
    val pagerState = rememberPagerState(initialPage = safeIndex, pageCount = { count })
    val coroutineScope = rememberCoroutineScope()
    val latestCurrentIndex by rememberUpdatedState(state.currentIndex)
    val latestOnSelectTrack by rememberUpdatedState(onSelectTrack)
    var programmaticTarget by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(safeIndex, count) {
        if (pagerState.isScrollInProgress) {
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
        }
        if (pagerState.currentPage != safeIndex) {
            programmaticTarget = safeIndex
            try {
                pagerState.animateScrollToPage(safeIndex)
            } finally {
                if (programmaticTarget == safeIndex) {
                    programmaticTarget = null
                }
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .collect { (settled, inProgress) ->
                if (!inProgress &&
                    programmaticTarget == null &&
                    settled != latestCurrentIndex &&
                    settled in entries.indices
                ) {
                    latestOnSelectTrack(settled)
                }
            }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        if (lyricsOpen) {
            lyricsContent(
                Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                HorizontalPager(
                    state = pagerState,
                    key = { index -> "${entries[index].mediaId}_$index" },
                    pageSize = PageSize.Fill,
                    contentPadding = PaddingValues(horizontal = 54.dp),
                    pageSpacing = (-52).dp,
                    beyondViewportPageCount = 2,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val clamped = pageOffset.coerceIn(-2.5f, 2.5f)
                    val absOffset = abs(clamped)
                    val entry = entries[page]
                    val isCenter = page == pagerState.currentPage && page == latestCurrentIndex

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(10f - absOffset * 2f)
                            .graphicsLayer {
                                val scale = lerp(1f, 0.78f, (absOffset / 1.4f).coerceIn(0f, 1f))
                                scaleX = scale
                                scaleY = scale
                                rotationY = (clamped * 38f).coerceIn(-46f, 46f)
                                cameraDistance = 8.5f * density
                                translationY = (absOffset * absOffset * 10.dp.toPx()).coerceAtMost(26.dp.toPx())
                                translationX = clamped * 20.dp.toPx()
                                alpha = lerp(1f, 0.56f, (absOffset / 1.6f).coerceIn(0f, 1f))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CoverFlowCard(
                            entry = entry,
                            isCurrent = page == safeIndex,
                            isPlaying = state.isPlaying,
                            accent = accent,
                            isNeumorph = isNeumorph,
                            isNothing = isNothing,
                            onClick = {
                                if (isCenter) {
                                    onPlayPause()
                                } else {
                                    latestOnSelectTrack(page)
                                    coroutineScope.launch {
                                        programmaticTarget = page
                                        try {
                                            pagerState.animateScrollToPage(page)
                                        } finally {
                                            if (programmaticTarget == page) {
                                                programmaticTarget = null
                                            }
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CoverFlowMiniChipIcon(
                        icon = Icons.Rounded.RecordVoiceOver,
                        contentDescription = "Voice & Boost",
                        active = voiceBoostBadge != null,
                        accent = accent,
                        onClick = onVoiceBoostClick,
                    )
                    CoverFlowMiniChipIcon(
                        icon = Icons.Rounded.AutoAwesome,
                        contentDescription = "Audio mode",
                        active = modeActive,
                        accent = accent,
                        onClick = onModeClick,
                    )
                    CoverFlowMiniChipIcon(
                        icon = Icons.Rounded.GraphicEq,
                        contentDescription = "Equalizer",
                        active = eqActive,
                        accent = accent,
                        onClick = onEqClick,
                    )
                    CoverFlowMiniChipIcon(
                        icon = Icons.Rounded.Timer,
                        contentDescription = sleepLabel,
                        active = sleepActive,
                        accent = accent,
                        onClick = onSleepClick,
                    )
                    if (state.isVideo) {
                        CoverFlowMiniChipIcon(
                            icon = Icons.Rounded.Videocam,
                            contentDescription = "Watch video",
                            active = true,
                            accent = accent,
                            onClick = onWatchVideo,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = formatDuration(shownPosition),
                        style = JoyTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = secondaryInk,
                    )
                    Text(
                        text = "/",
                        style = JoyTheme.typography.labelMedium,
                        color = secondaryInk.copy(alpha = 0.6f),
                    )
                    Text(
                        text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                        style = JoyTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium,
                        ),
                        color = secondaryInk,
                        modifier = Modifier
                            .clip(JoyTheme.shapes.small)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onToggleRemainingTime,
                            )
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                    CoverFlowMiniChipIcon(
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                        active = isFavorite,
                        accent = accent,
                        onClick = onToggleFavorite,
                    )
                }
            }

            GlassSeekBar(
                progress = shownFraction,
                buffered = bufferedFraction,
                onSeekPreview = onSeekPreview,
                onSeekCommit = onSeekCommit,
                enabled = duration > 0L,
                activeColor = accent,
                trackColor = if (colors.isLight) colors.textPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
                bufferColor = if (colors.isLight) colors.textPrimary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.36f),
                modifier = Modifier.fillMaxWidth(),
                isPlaybackProgress = true,
                isPlaying = state.isPlaying,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        CoverFlowBottomDock(
            state = state,
            accent = accent,
            lyricsOpen = lyricsOpen,
            hasLyrics = hasLyrics,
            isNeumorph = isNeumorph,
            isNothing = isNothing,
            onPrevious = onPrevious,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onToggleLyrics = onLyricsToggle,
            onOpenQueue = onQueueClick,
            onMoreClick = onMoreClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun CoverFlowCard(
    entry: QueueEntry,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    isNeumorph: Boolean,
    isNothing: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val cardShape = RoundedCornerShape(if (isNothing) 16.dp else 22.dp)
    val borderColor = when {
        isNothing && isCurrent -> accent.copy(alpha = 0.85f)
        isNothing -> colors.nothingBorder
        isCurrent -> Color.White.copy(alpha = if (colors.isLight) 0.85f else 0.34f)
        else -> Color.White.copy(alpha = if (colors.isLight) 0.45f else 0.16f)
    }

    val shadowMod = when {
        isNothing -> Modifier
        isNeumorph -> Modifier.neumorphicShadow(
            shape = cardShape,
            surfaceColor = colors.neuSurface,
            offset = 7.dp,
            blur = 16.dp,
            cornerRadius = 22.dp,
            floating = true,
        )
        else -> Modifier.shadow(
            elevation = if (isCurrent) 18.dp else 8.dp,
            shape = cardShape,
            ambientColor = Color.Black.copy(alpha = 0.32f),
            spotColor = Color.Black.copy(alpha = 0.32f),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.86f)
            .then(shadowMod)
            .clip(cardShape)
            .background(if (isNothing) colors.nothingSurface else colors.backgroundSecondary)
            .border(if (isNothing) 1.dp else 0.9.dp, borderColor, cardShape)
            .glassClickable(onClick = onClick),
    ) {
        StageArtworkImage(
            uri = entry.uri,
            isVideo = entry.isVideo,
            accent = accent,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to Color.Black.copy(alpha = 0.52f),
                        1.0f to Color.Black.copy(alpha = 0.86f),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.title.ifBlank { "Untitled" },
                        style = JoyTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = entry.subtitle.ifBlank { "Unknown artist" },
                        style = JoyTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isCurrent) {
                    EqualizerBars(
                        playing = isPlaying,
                        color = accent,
                        barsSize = 16.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverFlowBottomDock(
    state: NowPlayingUiState,
    accent: Color,
    lyricsOpen: Boolean,
    hasLyrics: Boolean,
    isNeumorph: Boolean,
    isNothing: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val dockShape = CircleShape
    val surfaceColor = when {
        isNothing -> colors.nothingSurface
        isNeumorph -> colors.neuSurface
        colors.isLight -> Color.White.copy(alpha = 0.72f)
        else -> colors.backgroundSecondary.copy(alpha = 0.74f)
    }
    val borderColor = when {
        isNothing -> colors.nothingBorder
        isNeumorph -> Color.White.copy(alpha = if (colors.isLight) 0.72f else 0.12f)
        else -> colors.glassBorder
    }
    val containerModifier = when {
        isNothing -> modifier
            .height(64.dp)
            .clip(dockShape)
            .background(surfaceColor)
            .border(1.dp, borderColor, dockShape)
        isNeumorph -> modifier
            .height(64.dp)
            .neumorphicShadow(
                shape = dockShape,
                surfaceColor = surfaceColor,
                offset = 5.dp,
                blur = 12.dp,
                isCircle = false,
                floating = true,
            )
            .clip(dockShape)
            .background(surfaceColor)
            .border(0.7.dp, borderColor, dockShape)
        else -> modifier
            .height(64.dp)
            .shadow(12.dp, dockShape, ambientColor = Color.Black.copy(alpha = 0.24f))
            .clip(dockShape)
            .background(surfaceColor)
            .border(0.85.dp, borderColor, dockShape)
    }

    Row(
        modifier = containerModifier.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MiniDockButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "Previous",
            tint = accent,
            onClick = onPrevious,
        )
        MiniDockButton(
            icon = if (state.wantsPlayback) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (state.wantsPlayback) "Pause" else "Play",
            tint = accent,
            highlighted = true,
            isNothing = isNothing,
            onClick = onPlayPause,
        )
        MiniDockButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = "Next",
            tint = accent,
            enabled = state.canSkipNext || state.repeatMode == Player.REPEAT_MODE_ALL,
            onClick = onNext,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (colors.isLight) 0.06f else 0.12f),
                )
                .border(
                    width = if (isNothing) 1.dp else 0.5.dp,
                    color = if (isNothing) colors.nothingBorder else colors.dividerSecondary,
                    shape = RoundedCornerShape(14.dp),
                )
                .glassClickable(onClick = onOpenQueue)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StageArtworkImage(
                uri = state.uri,
                isVideo = state.isVideo,
                accent = accent,
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp)),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "Untitled" },
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.subtitle.ifBlank { "Unknown" },
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        MiniDockButton(
            icon = Icons.Rounded.Lyrics,
            contentDescription = "Lyrics",
            tint = if (lyricsOpen || hasLyrics) accent else accent.copy(alpha = 0.78f),
            highlighted = lyricsOpen,
            isNothing = isNothing,
            onClick = onToggleLyrics,
        )
        MiniDockButton(
            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
            contentDescription = "Queue",
            tint = accent,
            onClick = onOpenQueue,
        )
        MiniDockButton(
            icon = Icons.Rounded.MoreHoriz,
            contentDescription = "More options",
            tint = accent,
            onClick = onMoreClick,
        )
    }
}

@Composable
private fun CoverFlowMiniChipIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(
                if (active) accent.copy(alpha = if (colors.isLight) 0.16f else 0.24f) else Color.Transparent,
            )
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) accent else accent.copy(alpha = 0.68f),
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun MiniDockButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    isNothing: Boolean = false,
) {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                when {
                    highlighted -> tint.copy(alpha = if (colors.isLight) 0.16f else 0.24f)
                    else -> Color.Transparent
                },
            )
            .then(
                if (highlighted && isNothing) {
                    Modifier.border(1.dp, tint.copy(alpha = 0.75f), CircleShape)
                } else {
                    Modifier
                },
            )
            .glassClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else colors.iconDisabled,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
fun PosterQueueStageLayout(
    state: NowPlayingUiState,
    accent: Color,
    secondaryInk: Color,
    heroIconTint: Color,
    isFavorite: Boolean,
    shownFraction: Float,
    bufferedFraction: Float,
    shownPosition: Long,
    remaining: Long,
    duration: Long,
    showRemainingTime: Boolean,
    lyricsOpen: Boolean,
    hasLyrics: Boolean,
    eqActive: Boolean,
    modeActive: Boolean,
    sleepActive: Boolean,
    sleepLabel: String,
    voiceBoostBadge: String?,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onTrackMenuClick: () -> Unit,
    onLyricsToggle: () -> Unit,
    onVoiceBoostClick: () -> Unit,
    onEqClick: () -> Unit,
    onModeClick: () -> Unit,
    onSleepClick: () -> Unit,
    onWatchVideo: () -> Unit,
    lyricsContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph
    val entries = state.queue
    val listState = rememberLazyListState()

    LaunchedEffect(state.currentIndex, entries.size) {
        if (state.currentIndex in entries.indices) {
            listState.animateScrollToItem((state.currentIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PosterTopPlayerCard(
            state = state,
            shownPosition = shownPosition,
            remaining = remaining,
            duration = duration,
            showRemainingTime = showRemainingTime,
            shownFraction = shownFraction,
            bufferedFraction = bufferedFraction,
            accent = accent,
            secondaryInk = secondaryInk,
            heroIconTint = heroIconTint,
            isNeumorph = isNeumorph,
            isNothing = isNothing,
            onToggleRemainingTime = onToggleRemainingTime,
            onSeekPreview = onSeekPreview,
            onSeekCommit = onSeekCommit,
            onToggleShuffle = onToggleShuffle,
            onPrevious = onPrevious,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onCycleRepeat = onCycleRepeat,
        )

        if (lyricsOpen) {
            lyricsContent(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                ) {
                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = "Queue is empty",
                                style = JoyTheme.typography.bodyMedium,
                                color = secondaryInk,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(
                                items = entries,
                                key = { index, item -> "${item.mediaId}_$index" },
                            ) { index, item ->
                                PosterQueueRow(
                                    entry = item,
                                    isCurrent = index == state.currentIndex,
                                    isPlaying = state.isPlaying,
                                    accent = accent,
                                    isNothing = isNothing,
                                    onClick = { onSelectTrack(index) },
                                    onMenuClick = onTrackMenuClick,
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    val posterShape = RoundedCornerShape(if (isNothing) 14.dp else 18.dp)
                    val posterShadow = when {
                        isNothing -> Modifier
                        isNeumorph -> Modifier.neumorphicShadow(
                            shape = posterShape,
                            surfaceColor = colors.neuSurface,
                            offset = 6.dp,
                            blur = 14.dp,
                            cornerRadius = 18.dp,
                            floating = true,
                        )
                        else -> Modifier.shadow(14.dp, posterShape)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 264.dp)
                            .aspectRatio(0.82f)
                            .then(posterShadow)
                            .clip(posterShape)
                            .background(if (isNothing) colors.nothingSurface else colors.backgroundSecondary)
                            .border(
                                width = if (isNothing) 1.dp else 0.8.dp,
                                color = if (isNothing) colors.nothingBorder else accent.copy(alpha = 0.30f),
                                shape = posterShape,
                            )
                            .glassClickable(onClick = onPlayPause),
                    ) {
                        StageArtworkImage(
                            uri = state.uri,
                            isVideo = state.isVideo,
                            accent = accent,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title.ifBlank { "Untitled" }.uppercase(),
                    style = JoyTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.subtitle.ifBlank { "Now Playing" },
                    style = JoyTheme.typography.labelMedium,
                    color = secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "PURE AUDIO",
                style = JoyTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                ),
                color = accent,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterToolIcon(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) "Remove favorite" else "Favorite",
                tint = accent,
                active = isFavorite,
                onClick = onToggleFavorite,
            )
            PosterToolIcon(
                icon = Icons.Rounded.Lyrics,
                contentDescription = "Lyrics",
                tint = accent,
                active = lyricsOpen || hasLyrics,
                onClick = onLyricsToggle,
            )
            PosterToolIcon(
                icon = Icons.Rounded.RecordVoiceOver,
                contentDescription = "Voice & Boost",
                tint = accent,
                active = voiceBoostBadge != null,
                onClick = onVoiceBoostClick,
            )
            PosterToolIcon(
                icon = Icons.Rounded.AutoAwesome,
                contentDescription = "Audio mode",
                tint = accent,
                active = modeActive,
                onClick = onModeClick,
            )
            PosterToolIcon(
                icon = Icons.Rounded.GraphicEq,
                contentDescription = "Equalizer",
                tint = accent,
                active = eqActive,
                onClick = onEqClick,
            )
            PosterToolIcon(
                icon = Icons.Rounded.Timer,
                contentDescription = sleepLabel,
                tint = accent,
                active = sleepActive,
                onClick = onSleepClick,
            )
            if (state.isVideo) {
                PosterToolIcon(
                    icon = Icons.Rounded.Videocam,
                    contentDescription = "Watch video",
                    tint = accent,
                    active = true,
                    onClick = onWatchVideo,
                )
            }
        }
    }
}

@Composable
private fun PosterTopPlayerCard(
    state: NowPlayingUiState,
    shownPosition: Long,
    remaining: Long,
    duration: Long,
    showRemainingTime: Boolean,
    shownFraction: Float,
    bufferedFraction: Float,
    accent: Color,
    secondaryInk: Color,
    heroIconTint: Color,
    isNeumorph: Boolean,
    isNothing: Boolean,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val colors = JoyTheme.colors
    val cardShape = RoundedCornerShape(if (isNothing) 14.dp else 18.dp)
    val surfaceFill = when {
        isNothing -> colors.nothingSurface
        isNeumorph -> colors.neuSurface
        colors.isLight -> Color.White.copy(alpha = 0.54f)
        else -> colors.backgroundSecondary.copy(alpha = 0.56f)
    }
    val borderColor = when {
        isNothing -> colors.nothingBorder
        else -> colors.textPrimary.copy(alpha = if (colors.isLight) 0.18f else 0.22f)
    }
    val cardShadow = when {
        isNothing -> Modifier
        isNeumorph -> Modifier.neumorphicShadow(
            shape = cardShape,
            surfaceColor = colors.neuSurface,
            offset = 4.dp,
            blur = 10.dp,
            cornerRadius = 18.dp,
        )
        else -> Modifier
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(cardShadow)
            .clip(cardShape)
            .background(surfaceFill)
            .border(1.dp, borderColor, cardShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "NOW PLAYING",
            style = JoyTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
            ),
            color = accent,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = state.title.ifBlank { "Untitled" }.uppercase(),
                style = JoyTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = state.subtitle.ifBlank { "Unknown artist" }.uppercase(),
            style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = secondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        GlassSeekBar(
            progress = shownFraction,
            buffered = bufferedFraction,
            onSeekPreview = onSeekPreview,
            onSeekCommit = onSeekCommit,
            enabled = duration > 0L,
            activeColor = accent,
            trackColor = if (colors.isLight) colors.textPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
            bufferColor = if (colors.isLight) colors.textPrimary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.36f),
            modifier = Modifier.fillMaxWidth(),
            isPlaybackProgress = true,
            isPlaying = state.isPlaying,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatDuration(shownPosition),
                style = JoyTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = secondaryInk,
            )
            Text(
                text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                style = JoyTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = secondaryInk,
                modifier = Modifier
                    .clip(JoyTheme.shapes.small)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleRemainingTime,
                    )
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PosterToolIcon(
                icon = Icons.Rounded.Shuffle,
                contentDescription = "Shuffle",
                tint = accent,
                active = state.shuffle,
                onClick = onToggleShuffle,
            )
            PosterToolIcon(
                icon = Icons.Rounded.SkipPrevious,
                contentDescription = "Previous",
                tint = accent,
                onClick = onPrevious,
            )
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .then(
                        if (!isNothing) {
                            Modifier.accentGlowShadow(
                                glowColor = colors.accentGlow.copy(alpha = 0.28f),
                                offsetY = 3.dp,
                                blur = 10.dp,
                                isCircle = true,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (colors.isLight) 0.14f else 0.20f))
                    .border(1.8.dp, accent, CircleShape)
                    .glassClickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (state.wantsPlayback) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.wantsPlayback) "Pause" else "Play",
                    tint = if (isNothing) heroIconTint else accent,
                    modifier = Modifier.size(28.dp),
                )
            }
            PosterToolIcon(
                icon = Icons.Rounded.SkipNext,
                contentDescription = "Next",
                tint = accent,
                enabled = state.canSkipNext || state.repeatMode == Player.REPEAT_MODE_ALL,
                onClick = onNext,
            )
            PosterToolIcon(
                icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                },
                contentDescription = "Repeat",
                tint = accent,
                active = state.repeatMode != Player.REPEAT_MODE_OFF,
                onClick = onCycleRepeat,
            )
        }
    }
}

@Composable
private fun PosterQueueRow(
    entry: QueueEntry,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    isNothing: Boolean,
    onClick: () -> Unit,
    onMenuClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val rowShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                when {
                    isCurrent -> accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f)
                    else -> Color.Transparent
                },
            )
            .then(
                if (isCurrent && isNothing) {
                    Modifier.border(1.dp, accent.copy(alpha = 0.65f), rowShape)
                } else {
                    Modifier
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StageArtworkImage(
            uri = entry.uri,
            isVideo = entry.isVideo,
            accent = accent,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(7.dp)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title.ifBlank { "Untitled" }.uppercase(),
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (isCurrent) accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = entry.subtitle.ifBlank { "Unknown" }.uppercase(),
                style = JoyTheme.typography.labelMedium.copy(fontSize = 9.5.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isCurrent) {
            EqualizerBars(playing = isPlaying, color = accent, barsSize = 14.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .glassClickable(onClick = onMenuClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Track options",
                    tint = accent.copy(alpha = 0.82f),
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun PosterToolIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                if (active) tint.copy(alpha = if (colors.isLight) 0.14f else 0.22f) else Color.Transparent,
            )
            .glassClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> colors.iconDisabled
                active -> tint
                else -> tint.copy(alpha = 0.85f)
            },
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun StageArtworkImage(
    uri: String,
    isVideo: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = JoyTheme.colors
    val metadataRevision by TrackMetadataStore.revision.collectAsState()
    val request = remember(uri, isVideo, metadataRevision) {
        ImageRequest.Builder(context)
            .data(if (isVideo) uri else AudioArtwork(uri, null, revision = metadataRevision))
            .apply { if (isVideo) videoFrameMillis(1_000) }
            .size(512)
            .build()
    }
    SubcomposeAsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(colors.backgroundTertiary),
        loading = { SkeletonBox(Modifier.fillMaxSize()) },
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                lerp(colors.backgroundTertiary, accent, 0.16f),
                                colors.backgroundSecondary,
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isVideo) Icons.Rounded.Movie else Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.72f),
                    modifier = Modifier.size(34.dp),
                )
            }
        },
    )
}