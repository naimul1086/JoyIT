package com.example.joyit.feature.nowplaying

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.VinylDisc
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.joyPlayerBackdropBrush
import com.example.joyit.core.image.AudioArtwork
import com.example.joyit.data.local.TrackMetadataStore
import com.example.joyit.core.util.formatDuration
import com.example.joyit.data.local.PlayerControlsStore
import com.example.joyit.data.lyrics.LyricsDocument
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.feature.equalizer.AudioEngineSheet
import com.example.joyit.feature.equalizer.EqualizerViewModel
import com.example.joyit.feature.equalizer.HiResAudioViewModel
import com.example.joyit.feature.files.LocalMediaActions
import com.example.joyit.feature.files.MediaActionsViewModel
import com.example.joyit.feature.player.VoiceBoostPanel
import com.example.joyit.feature.player.VoiceBoostViewModel
import com.example.joyit.feature.player.VolumeController
import com.example.joyit.feature.player.components.PlayerPanelType
import com.example.joyit.feature.player.components.SleepTimerPanel
import com.example.joyit.feature.player.components.rememberProgressSnapshot
import com.example.joyit.service.playback.MediaIds
import com.example.joyit.service.playback.SleepTimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    onBack: () -> Unit,
    onWatchVideo: (Long) -> Unit,
    viewModel: NowPlayingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val sleepState by viewModel.sleepTimer.collectAsStateWithLifecycle()
    val vibeState by viewModel.vibeState.collectAsStateWithLifecycle()
    val artworkStyle by viewModel.artworkStyle.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val eqViewModel: EqualizerViewModel = hiltViewModel()
    val eqState by eqViewModel.state.collectAsStateWithLifecycle()
    val spectrum by eqViewModel.spectrum.collectAsStateWithLifecycle()
    val hiResViewModel: HiResAudioViewModel = hiltViewModel()
    val hiResState by hiResViewModel.state.collectAsStateWithLifecycle()
    val audioPath by hiResViewModel.audioPath.collectAsStateWithLifecycle()
    var favoritePulseTick by remember { mutableIntStateOf(0) }
    val anyEqActive = eqState.enabled || (!hiResState.bitPerfectMode && hiResState.hasActiveDsp)
    val voiceBoostViewModel: VoiceBoostViewModel = hiltViewModel()
    val voiceBoostState by voiceBoostViewModel.state.collectAsStateWithLifecycle()
    val lyricsViewModel: LyricsViewModel = hiltViewModel()
    val lyricsDoc by lyricsViewModel.document.collectAsStateWithLifecycle()
    val hasCustomLyrics by lyricsViewModel.hasCustom.collectAsStateWithLifecycle()
    val lyricsOffsetMs by lyricsViewModel.offsetMs.collectAsStateWithLifecycle()
    val deviceLyricsFiles by lyricsViewModel.deviceLyricsFiles.collectAsStateWithLifecycle()
    val scanningDeviceLyrics by lyricsViewModel.scanningDeviceLyrics.collectAsStateWithLifecycle()
    val actionsViewModel: MediaActionsViewModel = hiltViewModel()
    val mediaActions = LocalMediaActions.current
    val scope = rememberCoroutineScope()
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val heroIconTint = if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val context = LocalContext.current
    val density = LocalDensity.current
    remember(context) { PlayerControlsStore.ensureLoaded(context) }
    val controlsPrefs by PlayerControlsStore.prefs.collectAsStateWithLifecycle()
    val volumeController = remember(context) { VolumeController(context) }

    LaunchedEffect(state.mediaId, state.uri, state.title) {
        lyricsViewModel.bindTrack(state.mediaId, state.uri, state.title)
    }

    var deviceLyricsOpen by remember { mutableStateOf(false) }
    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            lyricsViewModel.importFromUri(context, uri) {
                deviceLyricsOpen = false
            }
        }
    }

    val artworkTint by rememberArtworkTint(state.uri, state.isVideo)
    val defaultTint = colors.playerStops.firstOrNull()?.second ?: colors.background
    var lastTint by remember(isLight, defaultTint) { mutableStateOf(defaultTint) }
    LaunchedEffect(artworkTint) { artworkTint?.let { lastTint = it } }
    val tintColor by animateColorAsState(lastTint, tween(700), label = "artworkTint")
    val tintAmount by animateFloatAsState(
        targetValue = if (artworkTint != null) 1f else 0f,
        animationSpec = tween(700),
        label = "artworkTintAmount",
    )
    val backdrop = joyPlayerBackdropBrush(tintColor, tintAmount)

    var panel by remember { mutableStateOf(PlayerPanelType.None) }
    var eqOpen by remember { mutableStateOf(false) }
    var modeOpen by remember { mutableStateOf(false) }
    var voiceBoostOpen by remember { mutableStateOf(false) }
    var lyricsOpen by rememberSaveable { mutableStateOf(false) }
    var lyricsLiveMode by rememberSaveable { mutableStateOf(true) }
    var editLyricsOpen by remember { mutableStateOf(false) }
    var moreMenuOpen by remember { mutableStateOf(false) }
    var driveModeOpen by rememberSaveable { mutableStateOf(false) }
    var showRemainingTime by remember { mutableStateOf(true) }
    var artStageIndex by rememberSaveable { mutableIntStateOf(0) }
    val artStage = ClassicArtStage.entries[artStageIndex.coerceIn(0, ClassicArtStage.entries.lastIndex)]

    if (artStage == ClassicArtStage.VINYL_WAVEFORM && !lyricsOpen && artworkStyle == NowPlayingArtworkStyle.CLASSIC) {
        DisposableEffect(eqViewModel) {
            eqViewModel.startSpectrum()
            onDispose { eqViewModel.stopSpectrum() }
        }
    }

    var volume by remember { mutableFloatStateOf(volumeController.current()) }
    var lastNonZeroVolume by remember { mutableFloatStateOf(volume.takeIf { it > 0.05f } ?: 0.65f) }
    var draggingVolume by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(700)
            if (!draggingVolume) volume = volumeController.current()
        }
    }

    val snapshot by rememberProgressSnapshot(player, state.isPlaying)
    var scrub by remember { mutableStateOf<Float?>(null) }
    var commitTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(commitTick) {
        if (commitTick > 0) {
            delay(450)
            scrub = null
        }
    }
    LaunchedEffect(state.connected, state.hasMedia) {
        if (state.connected && !state.hasMedia) onBack()
    }

    var lastChangeTick by remember { mutableIntStateOf(mediaActions.changeTick) }
    LaunchedEffect(mediaActions.changeTick) {
        if (mediaActions.changeTick != lastChangeTick) {
            lastChangeTick = mediaActions.changeTick
            val mediaId = state.mediaId
            if (mediaId.isBlank()) return@LaunchedEffect
            val current = player
            val target = actionsViewModel.targetFor(mediaId)
            if (current != null && target == null) {
                if (current.currentMediaItem?.mediaId == mediaId) {
                    current.removeMediaItem(current.currentMediaItemIndex)
                }
            } else if (target != null) {
                viewModel.syncTitle(mediaId, target.title)
            }
        }
    }

    BackHandler(
        enabled = driveModeOpen ||
                panel != PlayerPanelType.None ||
                eqOpen ||
                modeOpen ||
                voiceBoostOpen ||
                deviceLyricsOpen ||
                editLyricsOpen ||
                moreMenuOpen ||
                lyricsOpen,
    ) {
        when {
            driveModeOpen -> driveModeOpen = false
            deviceLyricsOpen -> deviceLyricsOpen = false
            editLyricsOpen -> editLyricsOpen = false
            voiceBoostOpen -> voiceBoostOpen = false
            moreMenuOpen -> moreMenuOpen = false
            modeOpen -> modeOpen = false
            eqOpen -> eqOpen = false
            panel != PlayerPanelType.None -> panel = PlayerPanelType.None
            lyricsOpen -> lyricsOpen = false
        }
    }

    val duration = if (snapshot.durationMs > 0) snapshot.durationMs else state.durationMs
    val scrubValue = scrub
    val shownFraction = scrubValue ?: snapshot.progress
    val shownPosition = if (scrubValue != null) (scrubValue * duration).toLong() else snapshot.positionMs
    val remaining = (duration - shownPosition).coerceAtLeast(0L)
    val sleepLabel = when (val s = sleepState) {
        SleepTimerState.Off -> "Sleep"
        SleepTimerState.EndOfItem -> "End"
        is SleepTimerState.Counting -> formatDuration(s.remainingMs)
    }
    val secondaryInk = colors.textPrimary.copy(alpha = if (isLight) 0.68f else 0.74f)
    val inactiveAccent = accent.copy(alpha = if (isLight) 0.48f else 0.56f)

    // Interactive swipe-down collapse back to MiniPlayer
    val dragY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 108.dp.toPx() }
    val dragProgress = (dragY.value / (dismissThresholdPx * 2.2f)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = dragY.value
                val scale = 1f - (dragProgress * 0.06f)
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.92f)
            }
            .clip(RoundedCornerShape(topStart = (dragProgress * 28f).dp, topEnd = (dragProgress * 28f).dp))
            .background(backdrop)
            .drawBehind {
                if (tintAmount > 0.01f) {
                    val topWashAlpha = when {
                        isNothing -> if (isLight) 0.07f else 0.10f
                        isNeumorph -> if (isLight) 0.11f else 0.14f
                        isLight -> 0.13f
                        else -> 0.18f
                    } * tintAmount
                    val midWashAlpha = when {
                        isNothing -> if (isLight) 0.055f else 0.08f
                        isNeumorph -> if (isLight) 0.085f else 0.11f
                        isLight -> 0.10f
                        else -> 0.135f
                    } * tintAmount
                    val bottomWashAlpha = when {
                        isNothing -> if (isLight) 0.045f else 0.065f
                        isNeumorph -> if (isLight) 0.07f else 0.095f
                        isLight -> 0.085f
                        else -> 0.115f
                    } * tintAmount
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to tintColor.copy(alpha = topWashAlpha),
                            0.48f to tintColor.copy(alpha = midWashAlpha),
                            1.00f to tintColor.copy(alpha = bottomWashAlpha),
                        ),
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tintColor.copy(alpha = midWashAlpha * 1.15f),
                                tintColor.copy(alpha = bottomWashAlpha * 0.45f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.36f),
                            radius = maxOf(size.width, size.height) * 0.85f,
                        ),
                    )
                }
            }
            .joyNothingDotMatrix(
                enabled = isNothing,
                dotColor = colors.textPrimary,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars),
        ) {
            // Top swipe handle & unified header (Turntable stage renders its own full-bleed header)
            if (artworkStyle != NowPlayingArtworkStyle.TURNTABLE) Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(dismissThresholdPx) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragY.value >= dismissThresholdPx) {
                                    onBack()
                                } else {
                                    scope.launch {
                                        dragY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 460f))
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    dragY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 460f))
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                val next = (dragY.value + dragAmount).coerceAtLeast(0f)
                                if (next > 0f || dragAmount > 0f) {
                                    change.consume()
                                    scope.launch { dragY.snapTo(next) }
                                }
                            },
                        )
                    }
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 2.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.textPrimary.copy(alpha = if (isLight) 0.20f else 0.26f)),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NowPlayingStageIconButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close player",
                        onClick = onBack,
                        size = 42.dp,
                        iconSize = 24.dp,
                        tint = accent,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (state.isVideo) "Audio mode" else "Now playing",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = secondaryInk,
                            textAlign = TextAlign.Center,
                        )
                        if (vibeState.isActive) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier
                                    .clip(JoyTheme.shapes.pill)
                                    .background(accent.copy(alpha = if (isLight) 0.14f else 0.22f))
                                    .border(0.7.dp, accent.copy(alpha = 0.45f), JoyTheme.shapes.pill)
                                    .glassClickable { modeOpen = true }
                                    .padding(horizontal = 9.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = vibeState.preset.title,
                                    style = JoyTheme.typography.labelMedium.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = accent,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NowPlayingStageIconButton(
                            icon = Icons.Rounded.DirectionsCar,
                            contentDescription = "Drive mode",
                            onClick = { driveModeOpen = true },
                            size = 40.dp,
                            iconSize = 20.dp,
                            active = driveModeOpen,
                            tint = accent,
                        )
                        NowPlayingStageIconButton(
                            icon = Icons.Rounded.ViewCarousel,
                            contentDescription = "Switch layout",
                            onClick = {
                                val all = NowPlayingArtworkStyle.entries
                                val next = all[(artworkStyle.ordinal + 1) % all.size]
                                viewModel.setArtworkStyle(next)
                            },
                            size = 40.dp,
                            iconSize = 20.dp,
                            active = artworkStyle != NowPlayingArtworkStyle.CLASSIC,
                            tint = accent,
                        )
                        NowPlayingStageIconButton(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            onClick = { moreMenuOpen = true },
                            size = 40.dp,
                            iconSize = 22.dp,
                            tint = accent,
                        )
                    }
                }
            }

            // Shared lyrics card builder used by all 3 layouts
            val lyricsCard: @Composable (Modifier) -> Unit = { cardModifier ->
                NowPlayingLyricsCard(
                    document = lyricsDoc,
                    hasCustom = hasCustomLyrics,
                    offsetMs = lyricsOffsetMs,
                    positionMs = shownPosition,
                    durationMs = duration,
                    accent = accent,
                    onSeekTo = viewModel::seekTo,
                    onImportFile = {
                        deviceLyricsOpen = true
                        lyricsViewModel.scanDeviceLyrics()
                    },
                    onOpenPasteEditor = { editLyricsOpen = true },
                    onClearCustom = lyricsViewModel::clearCustom,
                    onSaveStampedLrc = lyricsViewModel::saveStampedLrc,
                    onAutoDistributeTiming = lyricsViewModel::autoDistributeTiming,
                    onNudgeOffset = lyricsViewModel::nudgeOffset,
                    onResetOffset = lyricsViewModel::resetOffset,
                    modifier = cardModifier,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                AnimatedContent(
                    targetState = artworkStyle,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "nowPlayingLayoutStyle",
                    modifier = Modifier.fillMaxSize(),
                ) { style ->
                    when (style) {
                        NowPlayingArtworkStyle.COVER_FLOW -> CoverFlowStageLayout(
                            state = state,
                            accent = accent,
                            secondaryInk = secondaryInk,
                            isFavorite = isFavorite,
                            shownFraction = shownFraction,
                            bufferedFraction = snapshot.bufferedFraction,
                            shownPosition = shownPosition,
                            remaining = remaining,
                            duration = duration,
                            showRemainingTime = showRemainingTime,
                            lyricsOpen = false,
                            hasLyrics = !lyricsDoc.isEmpty,
                            eqActive = anyEqActive,
                            modeActive = vibeState.isActive,
                            sleepActive = sleepState != SleepTimerState.Off,
                            sleepLabel = sleepLabel,
                            voiceBoostBadge = voiceBoostState.badgeLabel,
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            onSeekPreview = { scrub = it },
                            onSeekCommit = { fraction ->
                                scrub = fraction
                                commitTick++
                                viewModel.seekTo((fraction * duration).toLong())
                            },
                            onPlayPause = viewModel::togglePlayPause,
                            onPrevious = viewModel::previous,
                            onNext = viewModel::next,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSelectTrack = viewModel::jumpTo,
                            onQueueClick = { panel = PlayerPanelType.Menu },
                            onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            onVoiceBoostClick = { voiceBoostOpen = true },
                            onEqClick = { eqOpen = true },
                            onModeClick = { modeOpen = true },
                            onSleepClick = { panel = PlayerPanelType.SleepTimer },
                            onMoreClick = { moreMenuOpen = true },
                            onWatchVideo = {
                                MediaIds.videoIdOrNull(state.mediaId)?.let(onWatchVideo)
                            },
                            lyricsContent = lyricsCard,
                        )

                        NowPlayingArtworkStyle.CHARACTER -> CharacterStageLayout(
                            state = state,
                            accent = accent,
                            secondaryInk = secondaryInk,
                            heroIconTint = heroIconTint,
                            isFavorite = isFavorite,
                            favoritePulseTick = favoritePulseTick,
                            spectrum = spectrum,
                            readMeter = hiResViewModel::readMeter,
                            shownFraction = shownFraction,
                            bufferedFraction = snapshot.bufferedFraction,
                            shownPosition = shownPosition,
                            remaining = remaining,
                            duration = duration,
                            showRemainingTime = showRemainingTime,
                            lyricsOpen = false,
                            hasLyrics = !lyricsDoc.isEmpty,
                            eqActive = anyEqActive,
                            modeActive = vibeState.isActive,
                            sleepActive = sleepState != SleepTimerState.Off,
                            voiceBoostBadge = voiceBoostState.badgeLabel,
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            onSeekPreview = { scrub = it },
                            onSeekCommit = { fraction ->
                                scrub = fraction
                                commitTick++
                                viewModel.seekTo((fraction * duration).toLong())
                            },
                            onToggleShuffle = viewModel::toggleShuffle,
                            onPrevious = viewModel::previous,
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onCycleRepeat = viewModel::cycleRepeat,
                            onToggleFavorite = {
                                if (!isFavorite) favoritePulseTick++
                                viewModel.toggleFavorite()
                            },
                            onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            onVoiceBoostClick = { voiceBoostOpen = true },
                            onEqClick = { eqOpen = true },
                            onModeClick = { modeOpen = true },
                            onSleepClick = { panel = PlayerPanelType.SleepTimer },
                            onQueueClick = { panel = PlayerPanelType.Menu },
                            lyricsContent = lyricsCard,
                        )
                        NowPlayingArtworkStyle.RETRO_DECK -> RetroDeckStageLayout(
                            state = state,
                            accent = accent,
                            isFavorite = isFavorite,
                            spectrum = spectrum,
                            readMeter = hiResViewModel::readMeter,
                            shownFraction = shownFraction,
                            bufferedFraction = snapshot.bufferedFraction,
                            shownPosition = shownPosition,
                            remaining = remaining,
                            duration = duration,
                            showRemainingTime = showRemainingTime,
                            lyricsOpen = lyricsOpen,
                            hasLyrics = !lyricsDoc.isEmpty,
                            eqActive = anyEqActive,
                            modeActive = vibeState.isActive,
                            sleepActive = sleepState != SleepTimerState.Off,
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            onSeekPreview = { scrub = it },
                            onSeekCommit = { fraction ->
                                scrub = fraction
                                commitTick++
                                viewModel.seekTo((fraction * duration).toLong())
                            },
                            onPrevious = viewModel::previous,
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            onEqClick = { eqOpen = true },
                            onModeClick = { modeOpen = true },
                            onSleepClick = { panel = PlayerPanelType.SleepTimer },
                            onQueueClick = { panel = PlayerPanelType.Menu },
                        )

                        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> ArchiveCassetteStageLayout(
                            state = state,
                            audioPath = audioPath,
                            accent = accent,
                            isFavorite = isFavorite,
                            shownFraction = shownFraction,
                            bufferedFraction = snapshot.bufferedFraction,
                            shownPosition = shownPosition,
                            remaining = remaining,
                            duration = duration,
                            showRemainingTime = showRemainingTime,
                            lyricsOpen = lyricsOpen,
                            hasLyrics = !lyricsDoc.isEmpty,
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            onSeekPreview = { scrub = it },
                            onSeekCommit = { fraction ->
                                scrub = fraction
                                commitTick++
                                viewModel.seekTo((fraction * duration).toLong())
                            },
                            onPrevious = viewModel::previous,
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            onEqClick = { eqOpen = true },
                            onQueueClick = { panel = PlayerPanelType.Menu },
                        )

                        NowPlayingArtworkStyle.CLEAR_CHROME -> ClearChromeStageLayout(
                            state = state,
                            accent = accent,
                            isFavorite = isFavorite,
                            shownFraction = shownFraction,
                            bufferedFraction = snapshot.bufferedFraction,
                            shownPosition = shownPosition,
                            remaining = remaining,
                            duration = duration,
                            showRemainingTime = showRemainingTime,
                            lyricsOpen = lyricsOpen,
                            hasLyrics = !lyricsDoc.isEmpty,
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            onSeekPreview = { scrub = it },
                            onSeekCommit = { fraction ->
                                scrub = fraction
                                commitTick++
                                viewModel.seekTo((fraction * duration).toLong())
                            },
                            onPrevious = viewModel::previous,
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            onEqClick = { eqOpen = true },
                            onQueueClick = { panel = PlayerPanelType.Menu },
                        )

                        NowPlayingArtworkStyle.TURNTABLE -> TurntableStageLayout(
                            state = state,
                            audioPath = audioPath,
                            lyricsDoc = lyricsDoc,
                            lyricsOffsetMs = lyricsOffsetMs,
                            accent = accent,
                            isFavorite = isFavorite,
                            controlsPrefs = controlsPrefs,
                            volume = volume,
                            shownFraction = shownFraction,
                            bufferedFraction = snapshot.bufferedFraction,
                            shownPosition = shownPosition,
                            remaining = remaining,
                            duration = duration,
                            showRemainingTime = showRemainingTime,
                            lyricsOpen = lyricsOpen,
                            eqActive = anyEqActive,
                            sleepActive = sleepState != SleepTimerState.Off,
                            onBack = onBack,
                            onSwitchLayout = {
                                val all = NowPlayingArtworkStyle.entries
                                val next = all[(artworkStyle.ordinal + 1) % all.size]
                                viewModel.setArtworkStyle(next)
                            },
                            onMoreClick = { moreMenuOpen = true },
                            onToggleRemainingTime = { showRemainingTime = !showRemainingTime },
                            onSeekPreview = { scrub = it },
                            onSeekCommit = { fraction ->
                                scrub = fraction
                                commitTick++
                                viewModel.seekTo((fraction * duration).toLong())
                            },
                            onVolumePreview = { fraction ->
                                draggingVolume = true
                                volume = fraction
                                if (fraction > 0.05f) lastNonZeroVolume = fraction
                                volumeController.set(fraction)
                            },
                            onVolumeCommit = { fraction ->
                                volume = fraction
                                if (fraction > 0.05f) lastNonZeroVolume = fraction
                                volumeController.set(fraction)
                                draggingVolume = false
                            },
                            onToggleMute = {
                                if (volume > 0.01f) {
                                    lastNonZeroVolume = volume
                                    volume = 0f
                                    volumeController.set(0f)
                                } else {
                                    val restored = lastNonZeroVolume.coerceIn(0.15f, 1f)
                                    volume = restored
                                    volumeController.set(restored)
                                }
                            },
                            onToggleShuffle = viewModel::toggleShuffle,
                            onCycleRepeat = viewModel::cycleRepeat,
                            onToggleFavorite = {
                                if (!isFavorite) favoritePulseTick++
                                viewModel.toggleFavorite()
                            },
                            onPrevious = viewModel::previous,
                            onPlayPause = viewModel::togglePlayPause,
                            onNext = viewModel::next,
                            onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            onEqClick = { eqOpen = true },
                            onSleepClick = { panel = PlayerPanelType.SleepTimer },
                            onQueueClick = { panel = PlayerPanelType.Menu },
                        )

                        NowPlayingArtworkStyle.CLASSIC -> Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                val artSize = minOf(maxWidth - 16.dp, maxHeight - 8.dp, 356.dp)
                                AnimatedContent(
                                    targetState = false,
                                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(200)) },
                                    label = "stageContent",
                                ) { showingLyrics ->
                                    if (showingLyrics) {
                                        lyricsCard(
                                            Modifier
                                                .widthIn(max = 460.dp)
                                                .fillMaxWidth()
                                                .height(artSize),
                                        )
                                    } else {
                                        NowPlayingArtwork(
                                            uri = state.uri,
                                            isVideo = state.isVideo,
                                            isPlaying = state.isPlaying,
                                            progress = shownFraction,
                                            artStage = artStage,
                                            spectrum = spectrum,
                                            glowTint = if (artworkTint != null) tintColor else JoyAccent.glow,
                                            accent = accent,
                                            onCycleStage = { artStageIndex = (artStageIndex + 1) % ClassicArtStage.entries.size },
                                            modifier = Modifier.size(artSize),
                                        )
                                    }
                                }
                            }
                            NowPlayingQuickToolsRow(
                                voiceBoostBadge = voiceBoostState.badgeLabel,
                                lyricsOpen = lyricsOpen,
                                hasLyrics = !lyricsDoc.isEmpty,
                                accent = accent,
                                onVoiceBoostClick = { voiceBoostOpen = true },
                                onLyricsToggle = { lyricsOpen = !lyricsOpen },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 460.dp)
                                    .fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.title,
                                            style = JoyTheme.typography.headlineLarge,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                                        )
                                        Text(
                                            text = state.subtitle,
                                            style = JoyTheme.typography.bodyLarge,
                                            color = secondaryInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    EqualizerBars(
                                        playing = state.isPlaying,
                                        color = if (state.isPlaying) accent else secondaryInk,
                                    )
                                    if (controlsPrefs.showFavorite) NowPlayingStageIconButton(
                                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                        onClick = {
                                            if (!isFavorite) favoritePulseTick++
                                            viewModel.toggleFavorite()
                                        },
                                        size = 44.dp,
                                        iconSize = 22.dp,
                                        active = isFavorite,
                                        tint = if (isFavorite) accent else inactiveAccent,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                GlassSeekBar(
                                    progress = shownFraction,
                                    buffered = snapshot.bufferedFraction,
                                    onSeekPreview = { scrub = it },
                                    onSeekCommit = { fraction ->
                                        scrub = fraction
                                        commitTick++
                                        viewModel.seekTo((fraction * duration).toLong())
                                    },
                                    enabled = duration > 0,
                                    activeColor = accent,
                                    trackColor = if (isLight) colors.textPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
                                    bufferColor = if (isLight) colors.textPrimary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.36f),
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
                                        style = JoyTheme.typography.labelMedium,
                                        color = secondaryInk,
                                    )
                                    Text(
                                        text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                                        style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = secondaryInk,
                                        modifier = Modifier
                                            .clip(JoyTheme.shapes.small)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                role = Role.Button,
                                                onClick = { showRemainingTime = !showRemainingTime },
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (controlsPrefs.showShuffle) NowPlayingStageIconButton(
                                        icon = Icons.Rounded.Shuffle,
                                        contentDescription = "Shuffle",
                                        onClick = { viewModel.toggleShuffle() },
                                        size = 44.dp,
                                        iconSize = 21.dp,
                                        active = state.shuffle,
                                        tint = if (state.shuffle) accent else inactiveAccent,
                                    )
                                    NowPlayingStageIconButton(
                                        icon = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        onClick = { viewModel.previous() },
                                        size = 54.dp,
                                        iconSize = 30.dp,
                                        tint = accent,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .then(
                                                if (!isNothing) {
                                                    Modifier.shadow(
                                                        elevation = 14.dp,
                                                        shape = CircleShape,
                                                        clip = false,
                                                        ambientColor = JoyAccent.glow,
                                                        spotColor = JoyAccent.glow,
                                                    )
                                                } else Modifier,
                                            )
                                            .clip(CircleShape)
                                            .then(
                                                if (isNothing) Modifier.background(accent)
                                                else Modifier.background(JoyAccent.brush)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isNothing) accent else Color.White.copy(alpha = if (isNeumorph) 0.28f else 0.35f),
                                                shape = CircleShape,
                                            )
                                            .glassClickable(onClick = { viewModel.togglePlayPause() }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (state.wantsPlayback) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (state.wantsPlayback) "Pause" else "Play",
                                            tint = heroIconTint,
                                            modifier = Modifier.size(38.dp),
                                        )
                                    }
                                    NowPlayingStageIconButton(
                                        icon = Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        onClick = { viewModel.next() },
                                        enabled = state.canSkipNext,
                                        size = 54.dp,
                                        iconSize = 30.dp,
                                        tint = accent,
                                    )
                                    if (controlsPrefs.showRepeat) {
                                        val repeatOn = state.repeatMode != Player.REPEAT_MODE_OFF
                                        NowPlayingStageIconButton(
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
                                            onClick = { viewModel.cycleRepeat() },
                                            size = 44.dp,
                                            iconSize = 21.dp,
                                            active = repeatOn,
                                            tint = if (repeatOn) accent else inactiveAccent,
                                        )
                                    }
                                }
                                if (controlsPrefs.showVolumeSlider) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (volume <= 0.01f) {
                                                Icons.AutoMirrored.Rounded.VolumeOff
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeDown
                                            },
                                            contentDescription = null,
                                            tint = if (volume <= 0.01f) inactiveAccent else accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        GlassSeekBar(
                                            progress = volume,
                                            buffered = 0f,
                                            onSeekPreview = { fraction ->
                                                draggingVolume = true
                                                volume = fraction
                                                volumeController.set(fraction)
                                            },
                                            onSeekCommit = { fraction ->
                                                volume = fraction
                                                volumeController.set(fraction)
                                                draggingVolume = false
                                            },
                                            activeColor = accent,
                                            trackColor = if (isLight) {
                                                lerp(colors.textPrimary, accent, 0.18f).copy(alpha = 0.14f)
                                            } else {
                                                Color.White.copy(alpha = 0.20f)
                                            },
                                            bufferColor = accent.copy(alpha = 0.30f),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                NowPlayingGlassDock(
                                    isVideo = state.isVideo,
                                    modeActive = vibeState.isActive,
                                    eqActive = anyEqActive,
                                    sleepActive = sleepState != SleepTimerState.Off,
                                    sleepLabel = sleepLabel,
                                    onQueueClick = { panel = PlayerPanelType.Menu },
                                    onModeClick = { modeOpen = true },
                                    onEqClick = { eqOpen = true },
                                    onSleepClick = { panel = PlayerPanelType.SleepTimer },
                                    onVideoClick = {
                                        MediaIds.videoIdOrNull(state.mediaId)?.let(onWatchVideo)
                                    },
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                }

                // Floating Live Line-by-Line Kinetic Lyrics (when lyrics exist & live mode is on)
                // You can switch 1-tap between Live (floating line-by-line) and Full (scrollable sheet).
                val showLiveLyrics = lyricsOpen && lyricsLiveMode && !lyricsDoc.isEmpty
                val showFullLyrics = lyricsOpen && (!lyricsLiveMode || lyricsDoc.isEmpty)
                LiveLineLyricsOverlay(
                    visible = showLiveLyrics,
                    document = lyricsDoc,
                    offsetMs = lyricsOffsetMs,
                    positionMs = shownPosition,
                    durationMs = duration,
                    style = artworkStyle,
                    accent = accent,
                    onExpandToFull = { lyricsLiveMode = false },
                    onDismiss = { lyricsOpen = false },
                )

                // Existing Full Scrollable Lyrics Overlay Sheet (now with 1-tap switch back to Live!)
                NowPlayingLyricsOverlay(
                    visible = showFullLyrics,
                    title = state.title,
                    style = artworkStyle,
                    accent = accent,
                    canSwitchToLive = !lyricsDoc.isEmpty,
                    onSwitchToLive = { lyricsLiveMode = true },
                    onDismiss = { lyricsOpen = false },
                    lyricsContent = lyricsCard,
                )
            }

            // Clear warning whenever Hi-Res Bit-Perfect mode is silently bypassing Vibe & Voice Boost
            if (hiResState.bitPerfectMode) {
                BitPerfectBypassBanner(
                    style = artworkStyle,
                    isLight = isLight,
                    onDisable = { hiResViewModel.setBitPerfectMode(false) },
                )
            }

            // Unified quick audio controls (Voice Boost, Vibe/Lo-Fi, EQ, Sleep, Queue) for all 3 cassette screens
            // so every single Now Playing layout has 1-tap access to Voice Boost & Vibe modes.
            if (
                artworkStyle == NowPlayingArtworkStyle.RETRO_DECK ||
                artworkStyle == NowPlayingArtworkStyle.ARCHIVE_CASSETTE ||
                artworkStyle == NowPlayingArtworkStyle.CLEAR_CHROME
            ) {
                QuickAudioMixStrip(
                    style = artworkStyle,
                    accent = accent,
                    voiceBoostBadge = voiceBoostState.badgeLabel,
                    vibeActive = vibeState.isActive,
                    vibeLabel = if (vibeState.isActive) vibeState.preset.title else "Vibe",
                    eqActive = anyEqActive,
                    sleepActive = sleepState != SleepTimerState.Off,
                    sleepLabel = sleepLabel,
                    onVoiceBoostClick = { voiceBoostOpen = true },
                    onVibeClick = { modeOpen = true },
                    onEqClick = { eqOpen = true },
                    onSleepClick = { panel = PlayerPanelType.SleepTimer },
                    onQueueClick = { panel = PlayerPanelType.Menu },
                )
            }

            // Shared live Volume Strip for every layout that doesn't already include one (CLASSIC has its own)
            if (controlsPrefs.showVolumeSlider && artworkStyle != NowPlayingArtworkStyle.CLASSIC && artworkStyle != NowPlayingArtworkStyle.TURNTABLE) {
                CompactNowPlayingVolumeStrip(
                    style = artworkStyle,
                    volume = volume,
                    accent = accent,
                    isLight = isLight,
                    onToggleMute = {
                        if (volume > 0.01f) {
                            lastNonZeroVolume = volume
                            volume = 0f
                            volumeController.set(0f)
                        } else {
                            val restored = lastNonZeroVolume.coerceIn(0.15f, 1f)
                            volume = restored
                            volumeController.set(restored)
                        }
                    },
                    onVolumePreview = { fraction ->
                        draggingVolume = true
                        volume = fraction
                        if (fraction > 0.05f) lastNonZeroVolume = fraction
                        volumeController.set(fraction)
                    },
                    onVolumeCommit = { fraction ->
                        volume = fraction
                        if (fraction > 0.05f) lastNonZeroVolume = fraction
                        volumeController.set(fraction)
                        draggingVolume = false
                    },
                )
            }
        }

        if (moreMenuOpen) {
            NowPlayingOverflowMenu(
                activeModeName = vibeState.preset.title,
                modeActive = vibeState.isActive,
                eqEnabled = anyEqActive,
                sleepLabel = sleepLabel,
                sleepActive = sleepState != SleepTimerState.Off,
                isVideo = state.isVideo,
                onModeClick = {
                    moreMenuOpen = false
                    modeOpen = true
                },
                onEqClick = {
                    moreMenuOpen = false
                    eqOpen = true
                },
                onSleepClick = {
                    moreMenuOpen = false
                    panel = PlayerPanelType.SleepTimer
                },
                onFileOptionsClick = {
                    moreMenuOpen = false
                    scope.launch {
                        actionsViewModel.targetFor(state.mediaId)?.let { mediaActions.openMenu(it) }
                    }
                },
                onDismiss = { moreMenuOpen = false },
            )
        }

        when (panel) {
            PlayerPanelType.Menu -> QueuePanel(
                queue = state.queue,
                currentIndex = state.currentIndex,
                isPlaying = state.isPlaying,
                onSelect = { index ->
                    viewModel.jumpTo(index)
                    panel = PlayerPanelType.None
                },
                onDismiss = { panel = PlayerPanelType.None },
                vm = viewModel,
            )

            PlayerPanelType.SleepTimer -> SleepTimerPanel(
                state = sleepState,
                onStartMinutes = { minutes ->
                    viewModel.startSleepMinutes(minutes)
                    panel = PlayerPanelType.None
                },
                onEndOfVideo = {
                    viewModel.startSleepAtEnd()
                    panel = PlayerPanelType.None
                },
                onOff = {
                    viewModel.cancelSleep()
                    panel = PlayerPanelType.None
                },
                onDismiss = { panel = PlayerPanelType.None },
                itemName = if (state.isVideo) "video" else "song",
            )

            else -> Unit
        }

        if (modeOpen) {
            AudioModePanel(
                state = vibeState,
                trackTitle = state.title,
                onSelectPreset = viewModel::selectVibePreset,
                onSpeedChange = viewModel::setVibeSpeed,
                onPitchLockChange = viewModel::setVibePitchLock,
                onReverbChange = viewModel::setVibeReverb,
                onWarmthChange = viewModel::setVibeWarmth,
                onSaveInMode = { options ->
                    modeOpen = false
                    viewModel.exportCurrentWithVibe(options)
                },
                onReset = viewModel::resetVibe,
                onDismiss = { modeOpen = false },
            )
        }

        if (voiceBoostOpen) {
            VoiceBoostPanel(
                state = voiceBoostState,
                onSelectPreset = voiceBoostViewModel::selectPreset,
                onVoiceClarityChange = voiceBoostViewModel::setVoiceClarity,
                onNightModeChange = voiceBoostViewModel::setNightMode,
                onSoundClarityChange = voiceBoostViewModel::setSoundClarity,
                onStereoWidthChange = voiceBoostViewModel::setStereoWidth,
                onBassBoostChange = voiceBoostViewModel::setBassBoost,
                onBoostChange = voiceBoostViewModel::setSoundBoostPercent,
                onReset = voiceBoostViewModel::reset,
                onDismiss = { voiceBoostOpen = false },
            )
        }

        if (eqOpen) {
            AudioEngineSheet(
                eqState = eqState,
                onEqEnabledChange = eqViewModel::setEnabled,
                onEqBandChange = eqViewModel::setBand,
                onEqPreset = eqViewModel::selectPreset,
                onEqBass = eqViewModel::setBass,
                onEqVirtualizer = eqViewModel::setVirtualizer,
                onEqReset = eqViewModel::reset,
                onDismiss = { eqOpen = false },
            )
        }

        DeviceLyricsPickerDialog(
            visible = deviceLyricsOpen,
            files = deviceLyricsFiles,
            scanning = scanningDeviceLyrics,
            accent = accent,
            onSelectFile = { file ->
                lyricsViewModel.importDeviceLyrics(file) {
                    deviceLyricsOpen = false
                }
            },
            onBrowseSystemPicker = {
                lrcPicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*"))
            },
            onRescan = lyricsViewModel::scanDeviceLyrics,
            onDismiss = { deviceLyricsOpen = false },
        )

        EditLyricsDialog(
            visible = editLyricsOpen,
            initialText = lyricsDoc.rawText,
            onSave = { raw ->
                editLyricsOpen = false
                lyricsViewModel.saveEditedText(raw)
            },
            onDismiss = { editLyricsOpen = false },
        )

        AnimatedVisibility(
            visible = driveModeOpen,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 10 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 10 },
        ) {
            DriveModeOverlay(
                state = state,
                isFavorite = isFavorite,
                onTogglePlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeat,
                onToggleFavorite = viewModel::toggleFavorite,
                onExit = { driveModeOpen = false },
            )
        }
    }
}

@Composable
private fun NowPlayingStageIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    enabled: Boolean = true,
    active: Boolean = false,
    tint: Color = JoyTheme.colors.accentStart,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    if (isNothing) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(if (active) tint.copy(alpha = 0.14f) else colors.nothingSurface)
                .border(
                    width = 1.dp,
                    color = if (active) tint else colors.nothingBorder,
                    shape = CircleShape,
                )
                .glassClickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else tint.copy(alpha = 0.30f),
                modifier = Modifier.size(iconSize),
            )
        }
        return
    }
    if (!colors.isNeumorph) {
        val fill = if (active) {
            JoyAccent.glow.copy(alpha = if (colors.isLight) 0.18f else 0.26f)
        } else {
            colors.iconGlassFill
        }
        GlassIconButton(
            icon = icon,
            contentDescription = contentDescription,
            onClick = onClick,
            modifier = modifier,
            size = size,
            iconSize = iconSize,
            enabled = enabled,
            fill = fill,
            tint = tint,
        )
        return
    }
    val surfaceMod = if (active) {
        Modifier
            .neumorphicInset(
                shape = CircleShape,
                insetColor = colors.neuInset,
                offset = 2.dp,
                blur = 4.5.dp,
                cornerRadius = size / 2,
            )
            .clip(CircleShape)
            .border(
                width = 1.dp,
                color = tint.copy(alpha = 0.55f),
                shape = CircleShape,
            )
    } else {
        Modifier
            .stageNeuRaised(
                isLight = colors.isLight,
                offset = 4.dp,
                blur = 10.dp,
                cornerRadius = size / 2,
                isCircle = true,
            )
            .clip(CircleShape)
            .background(colors.neuSurface)
            .border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = if (colors.isLight) 0.72f else 0.10f),
                shape = CircleShape,
            )
    }
    Box(
        modifier = modifier
            .size(size)
            .then(surfaceMod)
            .glassClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.30f),
            modifier = Modifier.size(iconSize),
        )
    }
}
@Composable
private fun NowPlayingQuickToolsRow(
    voiceBoostBadge: String?,
    lyricsOpen: Boolean,
    hasLyrics: Boolean,
    accent: Color,
    onVoiceBoostClick: () -> Unit,
    onLyricsToggle: () -> Unit,
) {
    val voiceActive = voiceBoostBadge != null
    val lyricsActive = lyricsOpen || hasLyrics
    Row(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val voiceLabel = if (voiceActive) "Voice · $voiceBoostBadge" else "Voice & Boost"
        NowPlayingToolPill(
            icon = Icons.Rounded.RecordVoiceOver,
            label = voiceLabel,
            active = voiceActive,
            highlighted = voiceActive,
            accent = accent,
            onClick = onVoiceBoostClick,
            modifier = Modifier.weight(1f),
        )
        val lyricsLabel = when {
            lyricsOpen -> "Show Cover"
            hasLyrics -> "Lyrics · Ready"
            else -> "Lyrics"
        }
        NowPlayingToolPill(
            icon = Icons.Rounded.Lyrics,
            label = lyricsLabel,
            active = lyricsOpen,
            highlighted = lyricsActive,
            accent = accent,
            onClick = onLyricsToggle,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun NowPlayingToolPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    highlighted: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val pillShape = JoyTheme.shapes.pill

    val iconTint = if (highlighted) accent else accent.copy(alpha = if (isLight) 0.82f else 0.88f)
    val textTint = when {
        highlighted -> accent
        else -> colors.textPrimary
    }
    val fillColor = when {
        isNothing -> if (active || highlighted) accent.copy(alpha = 0.14f) else colors.nothingSurface
        isNeumorph && active -> lerp(colors.neuSurface, accent, if (isLight) 0.10f else 0.16f)
        isNeumorph -> colors.neuSurface
        active -> accent.copy(alpha = if (isLight) 0.20f else 0.26f)
        else -> colors.glassPrimary
    }
    val borderBrush = when {
        isNothing -> Brush.linearGradient(
            listOf(
                if (active || highlighted) accent else colors.nothingBorder,
                if (active || highlighted) accent else colors.nothingBorder,
            ),
        )
        highlighted || (isNeumorph && active) -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.58f), accent.copy(alpha = 0.28f)),
        )
        isNeumorph -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isLight) 0.72f else 0.10f),
                colors.neuShadowDark.copy(alpha = if (isLight) 0.16f else 0.42f),
            ),
        )
        else -> Brush.linearGradient(
            listOf(colors.glassBorder.copy(alpha = 0.55f), colors.glassBorder.copy(alpha = 0.30f)),
        )
    }

    Row(
        modifier = modifier
            .height(42.dp)
            .then(
                when {
                    isNeumorph && active -> Modifier
                        .neumorphicInset(
                            shape = pillShape,
                            insetColor = colors.neuInset,
                            offset = 2.dp,
                            blur = 4.5.dp,
                            cornerRadius = 21.dp,
                        )
                        .clip(pillShape)
                        .border(0.95.dp, borderBrush, pillShape)
                    isNeumorph -> Modifier
                        .stageNeuRaised(
                            isLight = isLight,
                            offset = 4.dp,
                            blur = 10.dp,
                            cornerRadius = 21.dp,
                            isCircle = false,
                        )
                        .clip(pillShape)
                        .background(fillColor)
                        .border(0.85.dp, borderBrush, pillShape)
                    else -> Modifier
                        .clip(pillShape)
                        .background(fillColor)
                        .border(if (isNothing) 1.dp else 0.85.dp, borderBrush, pillShape)
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = textTint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NowPlayingGlassDock(
    isVideo: Boolean,
    modeActive: Boolean,
    eqActive: Boolean,
    sleepActive: Boolean,
    sleepLabel: String,
    onQueueClick: () -> Unit,
    onModeClick: () -> Unit,
    onEqClick: () -> Unit,
    onSleepClick: () -> Unit,
    onVideoClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val dockShape = JoyTheme.shapes.pill
    val compact = isVideo

    val glassBase = if (isLight) lerp(Color.White, accent, 0.14f) else lerp(Color(0xFF141122), accent, 0.22f)
    val glassFill = when {
        isNothing -> Brush.verticalGradient(listOf(colors.nothingSurface, colors.nothingSurface))
        isNeumorph -> Brush.verticalGradient(listOf(colors.neuSurface, colors.neuSurface))
        else -> Brush.verticalGradient(
            0.00f to glassBase.copy(alpha = if (isLight) 0.34f else 0.26f),
            1.00f to glassBase.copy(alpha = if (isLight) 0.18f else 0.14f),
        )
    }
    val specularSheen = when {
        isNothing -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
        isNeumorph -> Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = if (isLight) 0.16f else 0.03f),
            1.00f to Color.Transparent,
        )
        else -> Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = if (isLight) 0.36f else 0.12f),
            0.45f to Color.Transparent,
            1.00f to accent.copy(alpha = if (isLight) 0.06f else 0.08f),
        )
    }
    val rimBorder = when {
        isNothing -> Brush.linearGradient(listOf(colors.nothingBorder, colors.nothingBorder))
        isNeumorph -> Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (isLight) 0.72f else 0.10f),
                colors.neuShadowDark.copy(alpha = if (isLight) 0.16f else 0.42f),
            ),
        )
        else -> Brush.linearGradient(
            listOf(
                lerp(Color.White, accent, 0.28f).copy(alpha = if (isLight) 0.78f else 0.38f),
                accent.copy(alpha = if (isLight) 0.30f else 0.24f),
                lerp(Color.White, accent, 0.20f).copy(alpha = if (isLight) 0.62f else 0.30f),
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .then(
                if (isNeumorph) {
                    Modifier.stageNeuRaised(
                        isLight = isLight,
                        offset = 5.dp,
                        blur = 12.dp,
                        cornerRadius = 32.dp,
                        isCircle = false,
                    )
                } else {
                    Modifier
                },
            )
            .clip(dockShape)
            .background(glassFill)
            .background(specularSheen)
            .border(if (isNothing) 1.dp else 0.85.dp, rimBorder, dockShape)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DockActionItem(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", false, compact, onQueueClick, Modifier.weight(1f))
            DockDivider()
            DockActionItem(Icons.Rounded.AutoAwesome, "Mode", modeActive, compact, onModeClick, Modifier.weight(1f))
            DockDivider()
            DockActionItem(Icons.Rounded.GraphicEq, "EQ", eqActive, compact, onEqClick, Modifier.weight(1f))
            DockDivider()
            DockActionItem(Icons.Rounded.Timer, sleepLabel, sleepActive, compact, onSleepClick, Modifier.weight(1f))
            if (isVideo) {
                DockDivider()
                DockActionItem(Icons.Rounded.Videocam, "Video", true, true, onVideoClick, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val itemShape = JoyTheme.shapes.pill
    val activeFill = Brush.linearGradient(
        listOf(
            colors.accentStart.copy(alpha = if (isLight) 0.16f else 0.24f),
            colors.accentEnd.copy(alpha = if (isLight) 0.12f else 0.20f),
        ),
    )
    val iconTint = if (active) accent else accent.copy(alpha = if (isLight) 0.78f else 0.84f)
    val textTint = when {
        active -> accent
        isNeumorph || isNothing -> colors.textSecondary
        else -> lerp(colors.textPrimary, accent, if (isLight) 0.24f else 0.22f)
    }

    Column(
        modifier = modifier
            .height(52.dp)
            .clip(itemShape)
            .then(
                when {
                    active && isNothing -> Modifier
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent, itemShape)
                    active && isNeumorph -> Modifier
                        .neumorphicInset(
                            shape = itemShape,
                            insetColor = colors.neuInset,
                            offset = 1.6.dp,
                            blur = 3.5.dp,
                            cornerRadius = 26.dp,
                        )
                        .border(0.85.dp, accent.copy(alpha = 0.48f), itemShape)
                    active -> Modifier
                        .background(activeFill)
                        .border(0.8.dp, accent.copy(alpha = 0.44f), itemShape)
                    else -> Modifier
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(if (compact) 18.dp else 19.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                lineHeight = 12.sp,
                letterSpacing = (-0.1).sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = textTint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DockDivider() {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    Box(
        modifier = Modifier
            .width(0.8.dp)
            .height(24.dp)
            .background(
                if (colors.isNothing) {
                    Brush.verticalGradient(listOf(colors.nothingBorder, colors.nothingBorder))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            lerp(colors.textPrimary, accent, 0.28f).copy(alpha = if (colors.isLight) 0.14f else 0.22f),
                            Color.Transparent,
                        ),
                    )
                },
            ),
    )
}

private enum class ClassicArtStage {
    SQUARE,
    VINYL,
    VINYL_WAVEFORM,
}

@Composable
private fun NowPlayingArtwork(
    uri: String,
    isVideo: Boolean,
    isPlaying: Boolean,
    artStage: ClassicArtStage,
    spectrum: List<Float>,
    progress: Float,
    glowTint: Color,
    accent: Color,
    onCycleStage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val isVinyl = artStage != ClassicArtStage.SQUARE
    val isWave = artStage == ClassicArtStage.VINYL_WAVEFORM

    val metadataRevision by TrackMetadataStore.revision.collectAsStateWithLifecycle()
    val request = remember(uri, isVideo, metadataRevision) {
        ImageRequest.Builder(context)
            .data(if (isVideo) uri else AudioArtwork(uri, null, revision = metadataRevision))
            .apply { if (isVideo) videoFrameMillis(1_000) }
            .size(768)
            .build()
    }

    val discScale by animateFloatAsState(
        targetValue = when (artStage) {
            ClassicArtStage.SQUARE -> 1f
            ClassicArtStage.VINYL -> 0.89f
            ClassicArtStage.VINYL_WAVEFORM -> 0.62f
        },
        animationSpec = tween(380),
        label = "discScale",
    )
    val circleMorph by animateFloatAsState(
        targetValue = if (isVinyl) 1f else 0f,
        animationSpec = tween(380),
        label = "circleMorph",
    )
    val loaderAlpha by animateFloatAsState(
        targetValue = if (isVinyl) 1f else 0f,
        animationSpec = tween(340),
        label = "loaderAlpha",
    )
    val waveAlpha by animateFloatAsState(
        targetValue = if (isWave) 1f else 0f,
        animationSpec = tween(360),
        label = "waveAlpha",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(180),
        label = "artCircularProgress",
    )

    var discAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isVinyl, isPlaying) {
        if (isVinyl && isPlaying) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                discAngle = (discAngle + (now - last) / 1_000_000_000f * 26f) % 360f
                last = now
            }
        }
    }

    val wavePhase by rememberInfiniteTransition(label = "radialWave").animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhase",
    )

    val hasLiveSpectrum = spectrum.any { it > 0.03f }
    val glowPrimary = JoyAccent.start
    val glowSecondary = JoyAccent.end
    val outerMargin = 10.dp
    val ringStroke = 5.dp

    val trackColor = when {
        isNothing -> colors.nothingDot.copy(alpha = if (isLight) 0.55f else 0.72f)
        isNeumorph && isLight -> lerp(colors.neuSurface, Color.Black, 0.11f)
        isNeumorph && !isLight -> lerp(colors.neuSurface, Color.White, 0.13f)
        isLight -> Color.White.copy(alpha = 0.42f)
        else -> Color.White.copy(alpha = 0.20f)
    }

    BoxWithConstraints(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClick = onCycleStage,
        ),
        contentAlignment = Alignment.Center,
    ) {
        val boxMin = minOf(maxWidth, maxHeight)
        val baseSize = (boxMin - outerMargin * 2).coerceAtLeast(100.dp)
        val squareCorner = minOf(24.dp, baseSize * 0.14f)
        val targetCorner by animateDpAsState(
            targetValue = if (isVinyl) baseSize / 2f else squareCorner,
            animationSpec = tween(380),
            label = "artCorner",
        )
        val artShape = RoundedCornerShape(targetCorner)

        // 1. Ambient glow / neumorphic soft shadow behind the morphing artwork frame
        if (!isNothing) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val artHalf = ((minOf(size.width, size.height) / 2f) - outerMargin.toPx()) * discScale
                val cornerPx = targetCorner.toPx() * discScale
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val glowPad = 4.dp.toPx()
                    val glowPaint = Paint().apply {
                        isAntiAlias = true
                        color = glowTint.copy(alpha = if (isLight) 0.22f else 0.40f).toArgb()
                        maskFilter = BlurMaskFilter(20.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    native.drawRoundRect(
                        center.x - artHalf - glowPad,
                        center.y - artHalf - glowPad,
                        center.x + artHalf + glowPad,
                        center.y + artHalf + glowPad,
                        cornerPx + glowPad,
                        cornerPx + glowPad,
                        glowPaint,
                    )

                    if (isNeumorph && !isWave) {
                        val shadowOffset = 6.dp.toPx()
                        val shadowBlur = 16.dp.toPx()
                        val darkDropPaint = Paint().apply {
                            isAntiAlias = true
                            color = Color.Black.copy(alpha = if (isLight) 0.16f else 0.52f).toArgb()
                            maskFilter = BlurMaskFilter(shadowBlur, BlurMaskFilter.Blur.NORMAL)
                        }
                        native.drawRoundRect(
                            center.x - artHalf,
                            center.y - artHalf + shadowOffset,
                            center.x + artHalf,
                            center.y + artHalf + shadowOffset,
                            cornerPx,
                            cornerPx,
                            darkDropPaint,
                        )
                    }
                }
            }
        }

        // 2. Stage 2: Radial waveform radiating cleanly outside the circular loader ring
        if (waveAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val unscaledHalf = (minOf(size.width, size.height) / 2f) - outerMargin.toPx()
                val artRadius = unscaledHalf * discScale
                val ringRadius = artRadius + 5.5.dp.toPx() + ringStroke.toPx() / 2f
                val innerR = ringRadius + 9.5.dp.toPx()
                val maxR = (minOf(size.width, size.height) * 0.495f).coerceAtLeast(innerR + 12.dp.toPx())
                val maxBarLen = (maxR - innerR).coerceAtLeast(8f)

                if (isNothing) {
                    // Nothing OS glyph dot-matrix radial rays
                    val rayCount = 48
                    val maxDotsPerRay = 5
                    val dotSpacing = maxBarLen / maxDotsPerRay.coerceAtLeast(1)
                    val dotR = 1.65.dp.toPx()
                    for (i in 0 until rayCount) {
                        val angleRad = (i.toFloat() / rayCount) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                        val level = sampleRadialLevel(i, rayCount, isPlaying, hasLiveSpectrum, spectrum, wavePhase)
                        val litDots = (level * maxDotsPerRay).toInt().coerceIn(if (isPlaying) 1 else 0, maxDotsPerRay)
                        val cosA = cos(angleRad)
                        val sinA = sin(angleRad)
                        for (d in 0 until maxDotsPerRay) {
                            val r = innerR + d * dotSpacing + dotR
                            val pos = Offset(center.x + r * cosA, center.y + r * sinA)
                            val active = d < litDots
                            drawCircle(
                                color = if (active) {
                                    lerp(glowPrimary, glowSecondary, d.toFloat() / maxDotsPerRay).copy(alpha = waveAlpha)
                                } else {
                                    colors.nothingDot.copy(alpha = 0.28f * waveAlpha)
                                },
                                radius = if (active) dotR * 1.1f else dotR * 0.72f,
                                center = pos,
                            )
                        }
                    }
                } else {
                    val barCount = 64
                    drawCircle(
                        color = accent.copy(alpha = 0.22f * waveAlpha),
                        radius = innerR - 2.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                    for (i in 0 until barCount) {
                        val angleRad = (i.toFloat() / barCount) * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                        val level = sampleRadialLevel(i, barCount, isPlaying, hasLiveSpectrum, spectrum, wavePhase)
                        val barLen = maxBarLen * level
                        val cosA = cos(angleRad)
                        val sinA = sin(angleRad)
                        val start = Offset(center.x + innerR * cosA, center.y + innerR * sinA)
                        val end = Offset(center.x + (innerR + barLen) * cosA, center.y + (innerR + barLen) * sinA)
                        val barColor = lerp(glowPrimary, glowSecondary, level).copy(alpha = (0.45f + 0.55f * level) * waveAlpha)
                        drawLine(
                            color = barColor,
                            start = start,
                            end = end,
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        // 3. Morphing Artwork Frame (Stage 0 Square -> Stage 1/2 Spinning Circular Vinyl)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerMargin)
                .graphicsLayer {
                    scaleX = discScale
                    scaleY = discScale
                    rotationZ = if (circleMorph < 0.01f) 0f else discAngle * circleMorph
                }
                .clip(artShape)
                .background(
                    when {
                        isNothing -> colors.nothingSurface
                        isNeumorph -> colors.neuSurface
                        else -> colors.backgroundTertiary
                    },
                )
                .then(
                    when {
                        isNothing -> Modifier.border(1.dp, colors.nothingBorder, artShape)
                        !isNeumorph -> Modifier.border(
                            width = 1.2.dp,
                            color = Color.White.copy(alpha = if (isLight) 0.58f else 0.28f),
                            shape = artShape,
                        )
                        else -> Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = request,
                contentDescription = when (artStage) {
                    ClassicArtStage.SQUARE -> "Tap to spin as vinyl disc"
                    ClassicArtStage.VINYL -> "Tap to show vinyl and waveform"
                    ClassicArtStage.VINYL_WAVEFORM -> "Tap to return to square cover"
                },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { SkeletonBox(Modifier.fillMaxSize(), RectangleShape) },
                error = { VinylDisc(isPlaying = isPlaying, modifier = Modifier.fillMaxSize()) },
            )
            if (circleMorph > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = minOf(size.width, size.height) * 0.5f
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    val grooveColor = if (isLight) {
                        Color.Black.copy(alpha = 0.14f * circleMorph)
                    } else {
                        Color.White.copy(alpha = 0.12f * circleMorph)
                    }
                    drawCircle(color = grooveColor, radius = r * 0.86f, center = center, style = Stroke(width = 1.dp.toPx()))
                    drawCircle(color = grooveColor, radius = r * 0.70f, center = center, style = Stroke(width = 0.9.dp.toPx()))
                    drawCircle(color = grooveColor, radius = r * 0.52f, center = center, style = Stroke(width = 0.9.dp.toPx()))
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            alpha = circleMorph
                            scaleX = circleMorph
                            scaleY = circleMorph
                        }
                        .clip(CircleShape)
                        .background(colors.background.copy(alpha = 0.90f))
                        .border(1.6.dp, accent.copy(alpha = 0.80f), CircleShape),
                )
            }
        }

        // 4. Mode-specific Circular Progress Loader Ring (visible in both VINYL and VINYL_WAVEFORM)
        if (loaderAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val strokePx = ringStroke.toPx()
                val unscaledHalf = (minOf(size.width, size.height) / 2f) - outerMargin.toPx()
                val artRadius = unscaledHalf * discScale
                val ringRadius = artRadius + 5.5.dp.toPx() + strokePx / 2f
                val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

                if (isNothing) {
                    // Nothing UI: Circular dot-matrix progress loader ring
                    val dotCount = 56
                    for (i in 0 until dotCount) {
                        val frac = i.toFloat() / dotCount
                        val angleRad = frac * (2f * PI.toFloat()) - (PI.toFloat() / 2f)
                        val dotPos = Offset(
                            x = center.x + ringRadius * cos(angleRad),
                            y = center.y + ringRadius * sin(angleRad),
                        )
                        val isActiveDot = animatedProgress > 0f && frac <= animatedProgress
                        val dotColor = if (isActiveDot) {
                            lerp(glowPrimary, glowSecondary, frac).copy(alpha = loaderAlpha)
                        } else {
                            trackColor.copy(alpha = trackColor.alpha * loaderAlpha)
                        }
                        drawCircle(
                            color = dotColor,
                            radius = if (isActiveDot) 2.35.dp.toPx() else 1.5.dp.toPx(),
                            center = dotPos,
                        )
                    }

                    val thumbAngleRad = ((-90f + 360f * animatedProgress) * PI / 180.0).toFloat()
                    val thumbCenter = Offset(
                        x = center.x + ringRadius * cos(thumbAngleRad),
                        y = center.y + ringRadius * sin(thumbAngleRad),
                    )
                    drawCircle(
                        color = colors.nothingSurface.copy(alpha = loaderAlpha),
                        radius = 5.4.dp.toPx(),
                        center = thumbCenter,
                    )
                    drawCircle(
                        color = colors.nothingBorder.copy(alpha = loaderAlpha),
                        radius = 5.4.dp.toPx(),
                        center = thumbCenter,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    drawCircle(
                        color = accent.copy(alpha = loaderAlpha),
                        radius = 2.7.dp.toPx(),
                        center = thumbCenter,
                    )
                } else {
                    val isGlass = !isNeumorph
                    // Track groove (Neumorph matte groove vs Liquid Glass frosted rim track)
                    drawCircle(
                        color = trackColor.copy(alpha = trackColor.alpha * loaderAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = strokePx),
                    )
                    if (isGlass) {
                        drawCircle(
                            color = Color.White.copy(alpha = (if (isLight) 0.65f else 0.36f) * loaderAlpha),
                            radius = ringRadius + strokePx * 0.45f,
                            center = center,
                            style = Stroke(width = 0.85.dp.toPx()),
                        )
                    }

                    val sweep = 360f * animatedProgress
                    if (sweep > 0.5f) {
                        if (isGlass) {
                            drawArc(
                                color = accent.copy(alpha = (if (isLight) 0.22f else 0.34f) * loaderAlpha),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx + 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                        drawArc(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    glowPrimary.copy(alpha = loaderAlpha),
                                    glowSecondary.copy(alpha = loaderAlpha),
                                ),
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                        if (isGlass) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.42f * loaderAlpha),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }

                    val thumbAngleRad = ((-90f + sweep) * PI / 180.0).toFloat()
                    val thumbCenter = Offset(
                        x = center.x + ringRadius * cos(thumbAngleRad),
                        y = center.y + ringRadius * sin(thumbAngleRad),
                    )
                    if (isGlass) {
                        drawCircle(
                            color = accent.copy(alpha = 0.34f * loaderAlpha),
                            radius = 7.6.dp.toPx(),
                            center = thumbCenter,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.94f * loaderAlpha),
                            radius = 5.2.dp.toPx(),
                            center = thumbCenter,
                        )
                        drawCircle(
                            color = accent.copy(alpha = loaderAlpha),
                            radius = 2.6.dp.toPx(),
                            center = thumbCenter,
                        )
                    } else {
                        // Neumorph raised matte circular thumb
                        drawCircle(
                            color = Color.Black.copy(alpha = (if (isLight) 0.16f else 0.42f) * loaderAlpha),
                            radius = 6.2.dp.toPx(),
                            center = Offset(thumbCenter.x, thumbCenter.y + 1.dp.toPx()),
                        )
                        drawCircle(
                            color = colors.neuSurface.copy(alpha = loaderAlpha),
                            radius = 5.6.dp.toPx(),
                            center = thumbCenter,
                        )
                        drawCircle(
                            color = accent.copy(alpha = loaderAlpha),
                            radius = 2.8.dp.toPx(),
                            center = thumbCenter,
                        )
                    }
                }
            }
        }
    }
}

private fun sampleRadialLevel(
    index: Int,
    barCount: Int,
    isPlaying: Boolean,
    hasLiveSpectrum: Boolean,
    spectrum: List<Float>,
    wavePhase: Float,
): Float = if (!isPlaying) {
    0.08f
} else if (hasLiveSpectrum && spectrum.isNotEmpty()) {
    val pos = (index.toFloat() / barCount) * (spectrum.size - 1)
    val idx = pos.toInt().coerceIn(0, spectrum.lastIndex)
    val nextIdx = (idx + 1).coerceAtMost(spectrum.lastIndex)
    val frac = pos - idx
    val raw = spectrum[idx] * (1f - frac) + spectrum[nextIdx] * frac
    val mirroredPulse = 0.10f + 0.06f * sin(wavePhase * 2f + index * 0.35f)
    maxOf(raw, mirroredPulse).coerceIn(0.08f, 1f)
} else {
    val b1 = 0.5f + 0.5f * sin(wavePhase + index * 0.30f)
    val b2 = 0.5f + 0.5f * cos(wavePhase * 2f - index * 0.52f)
    (0.14f + 0.68f * (0.6f * b1 + 0.4f * b2)).coerceIn(0.10f, 1f)
}

private fun Modifier.stageNeuRaised(
    isLight: Boolean,
    offset: Dp,
    blur: Dp,
    cornerRadius: Dp,
    isCircle: Boolean,
): Modifier = this.drawBehind {
    val dy = offset.toPx() * 0.85f
    val blurPx = blur.toPx()
    val radiusPx = if (isCircle) minOf(size.width, size.height) / 2f else cornerRadius.toPx()
    val darkColor = Color.Black.copy(alpha = if (isLight) 0.14f else 0.48f).toArgb()
    drawIntoCanvas { canvas ->
        val native = canvas.nativeCanvas
        val darkPaint = Paint().apply {
            isAntiAlias = true
            color = darkColor
            maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
        }
        if (isCircle) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            native.drawCircle(cx, cy + dy, radiusPx, darkPaint)
        } else {
            native.drawRoundRect(
                0f,
                dy,
                size.width,
                size.height + dy,
                radiusPx,
                radiusPx,
                darkPaint,
            )
        }
    }
}

private fun Modifier.joyNothingDotMatrix(
    enabled: Boolean,
    dotColor: Color,
    step: Dp = 18.dp,
    dotRadius: Dp = 0.9.dp,
    alpha: Float = 0.055f,
): Modifier = if (!enabled) {
    this
} else {
    this.drawBehind {
        val stepPx = step.toPx().coerceAtLeast(1f)
        val radiusPx = dotRadius.toPx()
        val tint = dotColor.copy(alpha = alpha)
        var y = stepPx * 0.5f
        while (y < size.height) {
            var x = stepPx * 0.5f
            while (x < size.width) {
                drawCircle(color = tint, radius = radiusPx, center = Offset(x, y))
                x += stepPx
            }
            y += stepPx
        }
    }
}
@Composable
private fun NowPlayingLyricsOverlay(
    visible: Boolean,
    title: String,
    style: NowPlayingArtworkStyle,
    accent: Color,
    canSwitchToLive: Boolean,
    onSwitchToLive: () -> Unit,
    onDismiss: () -> Unit,
    lyricsContent: @Composable (Modifier) -> Unit,
) {
    val isArchive = style == NowPlayingArtworkStyle.ARCHIVE_CASSETTE
    val overlayAccent = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFE65319)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFE56414)
        else -> accent
    }
    val scrimColor = if (isArchive) Color(0xFFEDE8DF).copy(alpha = 0.78f) else Color.Black.copy(alpha = 0.60f)
    val sheetBg = if (isArchive) Color(0xFFF6F2EA).copy(alpha = 0.94f) else Color(0xFF14161B).copy(alpha = 0.88f)
    val sheetBorder = if (isArchive) Color(0xFF2B2825).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.16f)
    val ink = if (isArchive) Color(0xFF151515) else Color.White

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(180)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(tween(240)) { it / 6 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(sheetBg)
                        .border(1.dp, sheetBorder, RoundedCornerShape(24.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(top = 12.dp, start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LYRICS OVERLAY",
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                ),
                                color = overlayAccent,
                            )
                            Text(
                                text = title.ifBlank { "Now playing" },
                                style = JoyTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (canSwitchToLive) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(overlayAccent.copy(alpha = 0.16f))
                                        .border(0.8.dp, overlayAccent.copy(alpha = 0.45f), CircleShape)
                                        .glassClickable(onClick = onSwitchToLive)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Subtitles,
                                        contentDescription = "Live line lyrics",
                                        tint = overlayAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Live",
                                        style = JoyTheme.typography.labelMedium.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = overlayAccent,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(ink.copy(alpha = 0.10f))
                                    .glassClickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close lyrics",
                                    tint = ink,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    lyricsContent(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactNowPlayingVolumeStrip(
    style: NowPlayingArtworkStyle,
    volume: Float,
    accent: Color,
    isLight: Boolean,
    onToggleMute: () -> Unit,
    onVolumePreview: (Float) -> Unit,
    onVolumeCommit: (Float) -> Unit,
) {
    val colors = JoyTheme.colors
    val stripBg = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFEDE8DF)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFF0E0E0F)
        NowPlayingArtworkStyle.CLEAR_CHROME -> Color(0xFF060709)
        else -> Color.Transparent
    }
    val active = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFE65319)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFE56414)
        else -> accent
    }
    val ink = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFF1F1D1B)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFF1DAB1)
        NowPlayingArtworkStyle.CLEAR_CHROME -> Color.White
        else -> if (isLight) colors.textPrimary else Color.White
    }
    val track = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFF131313).copy(alpha = 0.16f)
        else -> ink.copy(alpha = 0.20f)
    }
    val percent = (volume.coerceIn(0f, 1f) * 100f).toInt()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(stripBg)
            .padding(horizontal = 22.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeDown,
                contentDescription = if (volume <= 0.01f) "Unmute" else "Mute",
                tint = if (volume <= 0.01f) ink.copy(alpha = 0.45f) else ink.copy(alpha = 0.78f),
                modifier = Modifier
                    .size(20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleMute,
                    ),
            )
            GlassSeekBar(
                progress = volume,
                buffered = 0f,
                onSeekPreview = onVolumePreview,
                onSeekCommit = onVolumeCommit,
                activeColor = active,
                trackColor = track,
                bufferColor = active.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                tint = active,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "$percent%",
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = ink.copy(alpha = 0.74f),
                modifier = Modifier.width(30.dp),
            )
        }
    }
}

/**
 * Floating kinetic line-by-line lyrics ribbon that glides directly over ANY live Now Playing screen
 * (spinning cassettes, sunset waveform, vibing character, CoverFlow, or Classic vinyl) without
 * blocking the artwork behind a heavy modal card.
 *
 * Synced LRC lyrics animate cleanly on exact timestamps; unsynced plain-text lyrics gracefully
 * estimate progress across the song duration so they still animate line-by-line.
 */
@Composable
private fun LiveLineLyricsOverlay(
    visible: Boolean,
    document: LyricsDocument,
    offsetMs: Long,
    positionMs: Long,
    durationMs: Long,
    style: NowPlayingArtworkStyle,
    accent: Color,
    onExpandToFull: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isArchive = style == NowPlayingArtworkStyle.ARCHIVE_CASSETTE
    val liveAccent = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFE65319)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFE56414)
        else -> accent
    }
    val nonBlankLines = remember(document.rawText, document.lines) {
        document.lines.filter { it.text.isNotBlank() }
    }
    val adjustedPos = (positionMs - offsetMs).coerceAtLeast(0L)
    val activeIdx = remember(nonBlankLines, document.isSynced, adjustedPos, durationMs) {
        if (nonBlankLines.isEmpty()) {
            -1
        } else if (document.isSynced) {
            var match = 0
            for (i in nonBlankLines.indices) {
                val ts = nonBlankLines[i].timestampMs ?: continue
                if (ts <= adjustedPos) match = i else break
            }
            match
        } else if (durationMs > 0L) {
            val frac = (adjustedPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.999f)
            (frac * nonBlankLines.size).toInt().coerceIn(0, nonBlankLines.lastIndex)
        } else {
            0
        }
    }

    val bandBg = if (isArchive) {
        Color(0xFFEDE8DF).copy(alpha = 0.86f)
    } else {
        Color(0xFF0A0C10).copy(alpha = 0.68f)
    }
    val bandBorder = if (isArchive) {
        Color(0xFF2B2825).copy(alpha = 0.24f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    val activeInk = if (isArchive) Color(0xFF141414) else Color.White
    val sideInk = activeInk.copy(alpha = if (isArchive) 0.48f else 0.50f)
    val textShadow = if (isArchive) {
        null
    } else {
        Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(0f, 2f), blurRadius = 8f)
    }

    AnimatedVisibility(
        visible = visible && nonBlankLines.isNotEmpty() && activeIdx >= 0,
        enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 5 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 5 },
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = if (style == NowPlayingArtworkStyle.RETRO_DECK) {
                Alignment.TopCenter
            } else {
                Alignment.Center
            },
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(top = if (style == NowPlayingArtworkStyle.RETRO_DECK) 42.dp else 0.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(bandBg)
                    .border(0.9.dp, bandBorder, RoundedCornerShape(22.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onExpandToFull,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Discreet header strip: live dot + Full expand + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(liveAccent),
                        )
                        Text(
                            text = if (document.isSynced) "LIVE LYRICS" else "AUTO LYRICS",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                            ),
                            color = liveAccent,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(activeInk.copy(alpha = 0.10f))
                                .glassClickable(onClick = onExpandToFull)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = "Full lyrics sheet",
                                    tint = activeInk.copy(alpha = 0.84f),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "Full",
                                    style = JoyTheme.typography.labelMedium.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = activeInk.copy(alpha = 0.84f),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(activeInk.copy(alpha = 0.10f))
                                .glassClickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hide live lyrics",
                                tint = activeInk,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                // Kinetic sliding 3-line focus stack (previous -> ACTIVE -> next)
                AnimatedContent(
                    targetState = activeIdx,
                    transitionSpec = {
                        (slideInVertically(tween(340)) { it / 2 } + fadeIn(tween(280))) togetherWith
                                (slideOutVertically(tween(280)) { -it / 2 } + fadeOut(tween(220)))
                    },
                    label = "liveLyricLineStep",
                    modifier = Modifier.fillMaxWidth(),
                ) { idx ->
                    val prevText = nonBlankLines.getOrNull(idx - 1)?.text.orEmpty()
                    val currText = nonBlankLines.getOrNull(idx)?.text.orEmpty()
                    val nextText = nonBlankLines.getOrNull(idx + 1)?.text.orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (prevText.isNotEmpty()) {
                            Text(
                                text = prevText,
                                style = JoyTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = sideInk,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = currText,
                            style = JoyTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = textShadow,
                            ),
                            color = activeInk,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (nextText.isNotEmpty()) {
                            Text(
                                text = nextText,
                                style = JoyTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                color = activeInk.copy(alpha = if (isArchive) 0.56f else 0.62f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BitPerfectBypassBanner(
    style: NowPlayingArtworkStyle,
    isLight: Boolean,
    onDisable: () -> Unit,
) {
    val bg = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFEDE8DF)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFF0E0E0F)
        NowPlayingArtworkStyle.CLEAR_CHROME -> Color(0xFF060709)
        else -> Color.Transparent
    }
    val warnTint = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFB33A0B)
        else -> Color(0xFFFFB020)
    }
    val chipBg = warnTint.copy(alpha = if (style == NowPlayingArtworkStyle.ARCHIVE_CASSETTE || isLight) 0.14f else 0.18f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .padding(horizontal = 18.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(chipBg)
                .border(0.8.dp, warnTint.copy(alpha = 0.50f), RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onDisable,
                )
                .padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = warnTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "Bit-Perfect ON — Vibe & Voice Boost bypassed. Tap to turn off",
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = warnTint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickAudioMixStrip(
    style: NowPlayingArtworkStyle,
    accent: Color,
    voiceBoostBadge: String?,
    vibeActive: Boolean,
    vibeLabel: String,
    eqActive: Boolean,
    sleepActive: Boolean,
    sleepLabel: String,
    onVoiceBoostClick: () -> Unit,
    onVibeClick: () -> Unit,
    onEqClick: () -> Unit,
    onSleepClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    val isArchive = style == NowPlayingArtworkStyle.ARCHIVE_CASSETTE
    val stripBg = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFEDE8DF)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFF0E0E0F)
        NowPlayingArtworkStyle.CLEAR_CHROME -> Color(0xFF060709)
        else -> Color.Transparent
    }
    val barBg = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFF131313).copy(alpha = 0.06f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val barBorder = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFF131313).copy(alpha = 0.14f)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFB5A48A).copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    val activeAccent = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFE65319)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFE56414)
        else -> accent
    }
    val idleInk = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFF2B2825).copy(alpha = 0.78f)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFF1DAB1).copy(alpha = 0.76f)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val activeInk = when (style) {
        NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFCC3F0A)
        NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFFFFCA7A)
        else -> accent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(stripBg)
            .padding(horizontal = 18.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(barBg)
                .border(0.8.dp, barBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickMixChip(
                icon = Icons.Rounded.RecordVoiceOver,
                label = voiceBoostBadge ?: "Voice",
                active = voiceBoostBadge != null,
                activeAccent = activeAccent,
                activeInk = activeInk,
                idleInk = idleInk,
                isArchive = isArchive,
                onClick = onVoiceBoostClick,
                modifier = Modifier.weight(1f),
            )
            QuickMixChip(
                icon = Icons.Rounded.AutoAwesome,
                label = vibeLabel,
                active = vibeActive,
                activeAccent = activeAccent,
                activeInk = activeInk,
                idleInk = idleInk,
                isArchive = isArchive,
                onClick = onVibeClick,
                modifier = Modifier.weight(1f),
            )
            QuickMixChip(
                icon = Icons.Rounded.GraphicEq,
                label = "EQ",
                active = eqActive,
                activeAccent = activeAccent,
                activeInk = activeInk,
                idleInk = idleInk,
                isArchive = isArchive,
                onClick = onEqClick,
                modifier = Modifier.weight(0.86f),
            )
            QuickMixChip(
                icon = Icons.Rounded.Timer,
                label = if (sleepActive) sleepLabel else "Sleep",
                active = sleepActive,
                activeAccent = activeAccent,
                activeInk = activeInk,
                idleInk = idleInk,
                isArchive = isArchive,
                onClick = onSleepClick,
                modifier = Modifier.weight(0.92f),
            )
            QuickMixChip(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Queue",
                active = false,
                activeAccent = activeAccent,
                activeInk = activeInk,
                idleInk = idleInk,
                isArchive = isArchive,
                onClick = onQueueClick,
                modifier = Modifier.weight(0.92f),
            )
        }
    }
}

@Composable
private fun QuickMixChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeAccent: Color,
    activeInk: Color,
    idleInk: Color,
    isArchive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) activeInk else idleInk
    val chipBg = if (active) {
        activeAccent.copy(alpha = if (isArchive) 0.16f else 0.24f)
    } else {
        Color.Transparent
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(chipBg)
            .then(
                if (active) {
                    Modifier.border(0.7.dp, activeAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                } else {
                    Modifier
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 9.5.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}