package com.example.joyit.feature.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import com.example.joyit.core.designsystem.components.GlassBufferingIndicator
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.findActivity
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.queryDisplayName
import com.example.joyit.feature.convert.AudioConvertViewModel
import com.example.joyit.feature.equalizer.AudioEngineSheet
import com.example.joyit.feature.equalizer.EqualizerViewModel
import com.example.joyit.feature.files.LocalMediaActions
import com.example.joyit.feature.player.components.AudioPanel
import com.example.joyit.feature.player.components.ImmersiveMode
import com.example.joyit.feature.player.components.InfoPanel
import com.example.joyit.feature.player.components.KeepScreenOn
import com.example.joyit.feature.player.components.LevelKind
import com.example.joyit.feature.player.components.LockedOverlay
import com.example.joyit.feature.player.components.PlayerControls
import com.example.joyit.feature.player.components.PlayerIndicator
import com.example.joyit.feature.player.components.PlayerIndicatorOverlay
import com.example.joyit.feature.player.components.PlayerPanelType
import com.example.joyit.feature.player.components.PlayerSurface
import com.example.joyit.feature.player.components.RotationMode
import com.example.joyit.feature.player.components.SleepTimerPanel
import com.example.joyit.feature.player.components.SpeedPicker
import com.example.joyit.feature.player.components.StartOverNotice
import com.example.joyit.feature.player.components.SubtitlePanel
import com.example.joyit.feature.player.components.VideoOptionsMenu
import com.example.joyit.feature.player.components.VideoQueuePanel
import com.example.joyit.feature.player.components.VideoScaleMode
import com.example.joyit.feature.player.components.formatSpeed
import com.example.joyit.feature.player.components.playerGestures
import com.example.joyit.feature.player.components.playerGlassFill
import com.example.joyit.feature.player.components.rememberIndicatorState
import com.example.joyit.service.convert.ConvertState
import com.example.joyit.service.playback.SleepTimerState
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    onBack: () -> Unit,
    onOpenAudio: () -> Unit,
    viewModel: VideoPlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val subtitlePrefs by viewModel.subtitlePrefs.collectAsStateWithLifecycle()
    val sleepState by viewModel.sleepTimer.collectAsStateWithLifecycle()
    val eqViewModel: EqualizerViewModel = hiltViewModel()
    val eqState by eqViewModel.state.collectAsStateWithLifecycle()
    val voiceBoostViewModel: VoiceBoostViewModel = hiltViewModel()
    val voiceBoostState by voiceBoostViewModel.state.collectAsStateWithLifecycle()
    val convertViewModel: AudioConvertViewModel = hiltViewModel()
    val mediaActions = LocalMediaActions.current
    val colors = JoyTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val brightnessController = remember(activity) { BrightnessController(activity) }
    val volumeController = remember(context) { VolumeController(context) }
    val indicator = rememberIndicatorState()

    var locked by rememberSaveable { mutableStateOf(false) }
    var scaleIndex by rememberSaveable { mutableStateOf(0) }
    var rotationIndex by rememberSaveable { mutableStateOf(0) }
    var panel by remember { mutableStateOf(PlayerPanelType.None) }
    var queueOpen by remember { mutableStateOf(false) }
    var eqOpen by remember { mutableStateOf(false) }
    var voiceBoostOpen by remember { mutableStateOf(false) }
    var subtitleTab by remember { mutableIntStateOf(0) }
    var infoRows by remember { mutableStateOf<List<InfoRow>>(emptyList()) }
    var controlsVisible by remember { mutableStateOf(true) }
    var unlockVisible by remember { mutableStateOf(false) }
    var inPip by remember { mutableStateOf(false) }
    var interaction by remember { mutableIntStateOf(0) }
    var showBuffering by remember { mutableStateOf(false) }
    val convertState by convertViewModel.state.collectAsStateWithLifecycle()
    var alreadyConverted by remember { mutableStateOf(false) }
    LaunchedEffect(panel) {
        if (panel == PlayerPanelType.Menu) {
            alreadyConverted = viewModel.currentTarget()?.let { convertViewModel.isConverted(it) } ?: false
        }
    }

    LaunchedEffect(state.isLoading, state.isBuffering) {
        if (state.isLoading || state.isBuffering) {
            delay(700L)
            showBuffering = true
        } else {
            showBuffering = false
        }
    }

    var brightness by remember { mutableFloatStateOf(0.5f) }
    var volume by remember { mutableFloatStateOf(0.5f) }
    var seekStartMs by remember { mutableLongStateOf(0L) }
    var seekTargetMs by remember { mutableLongStateOf(0L) }

    val scaleModes = VideoScaleMode.entries
    val scaleMode = scaleModes[scaleIndex.coerceIn(0, scaleModes.lastIndex)]
    val rotationModes = RotationMode.entries
    val rotationMode = rotationModes[rotationIndex.coerceIn(0, rotationModes.lastIndex)]

    val pipSupported = remember(activity) {
        activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true
    }

    val subtitleLift by animateFloatAsState(
        targetValue = if (controlsVisible && !locked) 0.14f else 0f,
        label = "subtitleLift",
    )

    ImmersiveMode()
    KeepScreenOn(enabled = state.isPlaying || state.isBuffering)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.onAppStopped()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onExit()
            brightnessController.reset()
        }
    }

    LaunchedEffect(rotationIndex) {
        activity?.requestedOrientation = rotationMode.orientation
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(activity) {
        val host = activity as? ComponentActivity
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            inPip = info.isInPictureInPictureMode
        }
        host?.addOnPictureInPictureModeChangedListener(listener)
        onDispose { host?.removeOnPictureInPictureModeChangedListener(listener) }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            viewModel.importExternalSubtitle(uri, context.queryDisplayName(uri)) { _, message ->
                indicator.show(PlayerIndicator.Message(message), holdMs = 2_500L)
            }
            panel = PlayerPanelType.None
        }
    }

    val leave: () -> Unit = {
        viewModel.onExit()
        onBack()
    }

    var lastChangeTick by remember { mutableIntStateOf(mediaActions.changeTick) }
    LaunchedEffect(mediaActions.changeTick) {
        if (mediaActions.changeTick != lastChangeTick) {
            lastChangeTick = mediaActions.changeTick
            if (!viewModel.syncWithLibrary()) leave()
        }
    }

    BackHandler {
        when {
            locked -> unlockVisible = true
            voiceBoostOpen -> voiceBoostOpen = false
            eqOpen -> eqOpen = false
            queueOpen -> queueOpen = false
            panel != PlayerPanelType.None -> panel = PlayerPanelType.None
            else -> leave()
        }
    }

    val playAsAudio: () -> Unit = {
        panel = PlayerPanelType.None
        queueOpen = false
        eqOpen = false
        voiceBoostOpen = false
        viewModel.switchToAudioMode()
        onOpenAudio()
    }

    LaunchedEffect(controlsVisible, state.isPlaying, interaction, panel, queueOpen, eqOpen, voiceBoostOpen) {
        if (controlsVisible && state.isPlaying && panel == PlayerPanelType.None && !queueOpen && !eqOpen && !voiceBoostOpen) {
            delay(3_000)
            controlsVisible = false
        }
    }
    LaunchedEffect(state.isEnded) { if (state.isEnded) controlsVisible = true }
    LaunchedEffect(unlockVisible) {
        if (unlockVisible) {
            delay(3_000)
            unlockVisible = false
        }
    }
    LaunchedEffect(state.audioUnsupported) {
        if (state.audioUnsupported) {
            indicator.show(PlayerIndicator.Message("This device can't play this video's audio format"), holdMs = 4_500L)
        }
    }

    val gesturesEnabled = !locked &&
            panel == PlayerPanelType.None &&
            !queueOpen &&
            !eqOpen &&
            !voiceBoostOpen &&
            state.error == null &&
            !inPip

    val sleepLabel = when (val s = sleepState) {
        SleepTimerState.Off -> "Off"
        SleepTimerState.EndOfItem -> "End of video"
        is SleepTimerState.Counting -> formatDuration(s.remainingMs)
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.videoCanvas)) {
        PlayerSurface(
            player = player,
            resizeMode = scaleMode.resizeMode,
            subtitlePrefs = subtitlePrefs,
            subtitleLift = subtitleLift,
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .playerGestures(
                    gesturesEnabled = gesturesEnabled,
                    onTap = { if (locked) unlockVisible = !unlockVisible else controlsVisible = !controlsVisible },
                    onDoubleTap = { xFraction ->
                        when {
                            xFraction < 0.35f -> {
                                viewModel.seekBack()
                                indicator.show(PlayerIndicator.Message("-10s"))
                            }
                            xFraction > 0.65f -> {
                                viewModel.seekForward()
                                indicator.show(PlayerIndicator.Message("+10s"))
                            }
                            else -> {
                                indicator.show(PlayerIndicator.Message(if (state.playWhenReady) "Paused" else "Playing"))
                                viewModel.togglePlayPause()
                            }
                        }
                    },
                    onLongPressStart = {
                        controlsVisible = false
                        viewModel.startBoost()
                        indicator.show(PlayerIndicator.Speed(formatSpeed(2f)), sticky = true)
                    },
                    onLongPressEnd = {
                        viewModel.endBoost()
                        indicator.release()
                    },
                    onVerticalDragStart = { isLeft ->
                        controlsVisible = false
                        if (isLeft) brightness = brightnessController.current()
                        else volume = volumeController.current()
                    },
                    onVerticalDrag = { isLeft, upwardFraction ->
                        val change = upwardFraction * 1.3f
                        if (isLeft) {
                            brightness = (brightness + change).coerceIn(0f, 1f)
                            brightnessController.set(brightness)
                            indicator.show(PlayerIndicator.Level(LevelKind.BRIGHTNESS, brightness), sticky = true)
                        } else {
                            volume = (volume + change).coerceIn(0f, 1f)
                            volumeController.set(volume)
                            indicator.show(PlayerIndicator.Level(LevelKind.VOLUME, volume), sticky = true)
                        }
                    },
                    onVerticalDragEnd = { indicator.hide() },
                    onHorizontalDragStart = {
                        controlsVisible = false
                        seekStartMs = player?.currentPosition ?: 0L
                        seekTargetMs = seekStartMs
                    },
                    onHorizontalDrag = { fraction ->
                        val duration = player?.duration?.takeIf { it != C.TIME_UNSET } ?: 0L
                        if (duration > 0) {
                            val span = minOf(duration, 180_000L)
                            seekTargetMs = (seekStartMs + (fraction * span).toLong()).coerceIn(0L, duration)
                            indicator.show(
                                PlayerIndicator.Seek(seekTargetMs, seekTargetMs - seekStartMs, duration),
                                sticky = true,
                            )
                        }
                    },
                    onHorizontalDragEnd = { committed ->
                        if (committed && seekTargetMs != seekStartMs) {
                            viewModel.seekTo(seekTargetMs)
                            indicator.release()
                        } else {
                            indicator.hide()
                        }
                    },
                ),
        )

        if (!inPip) {
            AnimatedVisibility(
                visible = showBuffering,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
            ) {
                GlassBufferingIndicator()
            }

            AnimatedVisibility(
                visible = controlsVisible && !locked && state.error == null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                PlayerControls(
                    title = state.title,
                    state = state,
                    player = player,
                    rotationMode = rotationMode,
                    onBack = leave,
                    onRotationClick = {
                        rotationIndex = (rotationIndex + 1) % rotationModes.size
                        indicator.show(PlayerIndicator.Message(rotationModes[rotationIndex].label))
                    },
                    onSubtitleClick = { subtitleTab = 0; panel = PlayerPanelType.Subtitles },
                    onAudioClick = { panel = PlayerPanelType.Audio },
                    onMenuClick = { panel = PlayerPanelType.Menu },
                    onPlayPause = viewModel::togglePlayPause,
                    onPrevious = viewModel::previous,
                    onNext = viewModel::next,
                    onSeekBack = viewModel::seekBack,
                    onSeekForward = viewModel::seekForward,
                    onSeekTo = viewModel::seekTo,
                    onSpeedClick = { panel = PlayerPanelType.Speed },
                    onRepeatClick = {
                        val mode = viewModel.cycleRepeat()
                        indicator.show(
                            PlayerIndicator.Message(
                                when (mode) {
                                    Player.REPEAT_MODE_ONE -> "Repeat one"
                                    Player.REPEAT_MODE_ALL -> "Repeat all"
                                    else -> "Repeat off"
                                },
                            ),
                        )
                    },
                    onScaleClick = {
                        scaleIndex = (scaleIndex + 1) % scaleModes.size
                        indicator.show(PlayerIndicator.Message(scaleModes[scaleIndex].label))
                    },
                    onLockClick = {
                        locked = true
                        controlsVisible = false
                        unlockVisible = true
                        indicator.show(PlayerIndicator.Message("Screen locked"))
                    },
                    onInteraction = { interaction++ },
                    onPlayAsAudioClick = playAsAudio,
                    onQueueClick = { controlsVisible = false; queueOpen = true },
                    onPipClick = if (pipSupported) {
                        { controlsVisible = false; enterPictureInPicture(activity, player) }
                    } else null,
                )
            }

            LockedOverlay(
                visible = locked && unlockVisible,
                onUnlock = { locked = false; unlockVisible = false; controlsVisible = true; interaction++ },
            )

            PlayerIndicatorOverlay(
                state = indicator,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 64.dp),
            )

            StartOverNotice(
                positionMs = state.startOverFrom,
                onStartOver = viewModel::startOver,
                onDismiss = viewModel::dismissStartOver,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 16.dp, bottom = 118.dp),
            )

            when (panel) {
                PlayerPanelType.Menu -> VideoOptionsMenu(
                    speed = state.speed,
                    scaleLabel = scaleMode.label,
                    sleepLabel = sleepLabel,
                    voiceBoostLabel = voiceBoostState.badgeLabel,
                    onSpeed = { panel = PlayerPanelType.Speed },
                    onScale = {
                        scaleIndex = (scaleIndex + 1) % scaleModes.size
                        indicator.show(PlayerIndicator.Message(scaleModes[scaleIndex].label))
                        panel = PlayerPanelType.None
                    },
                    onSleepTimer = { panel = PlayerPanelType.SleepTimer },
                    onVoiceBoost = { panel = PlayerPanelType.None; controlsVisible = false; voiceBoostOpen = true },
                    onEqualizer = { panel = PlayerPanelType.None; controlsVisible = false; eqOpen = true },
                    onAudioTracks = { panel = PlayerPanelType.Audio },
                    onPlayAsAudio = playAsAudio,
                    onConvertToAudio = {
                        panel = PlayerPanelType.None
                        viewModel.currentTarget()?.let { mediaActions.askConvertToAudio(it) }
                    },
                    showConvertToAudio = !alreadyConverted && convertState !is ConvertState.Running,
                    onSubtitleStyle = { subtitleTab = 1; panel = PlayerPanelType.Subtitles },
                    onInfo = { infoRows = viewModel.buildMediaInfo(); panel = PlayerPanelType.Info },
                    onPictureInPicture = if (pipSupported) {
                        { panel = PlayerPanelType.None; controlsVisible = false; enterPictureInPicture(activity, player) }
                    } else null,
                    onDelete = {
                        panel = PlayerPanelType.None
                        viewModel.currentTarget()?.let { mediaActions.askDelete(listOf(it)) }
                    },
                    onDismiss = { panel = PlayerPanelType.None },
                    onCopyOrMove = {
                        panel = PlayerPanelType.None
                        viewModel.currentTarget()?.let { mediaActions.askCopyOrMove(listOf(it)) }
                    },
                )

                PlayerPanelType.Speed -> SpeedPicker(
                    current = state.speed,
                    onSelect = { speed ->
                        viewModel.setSpeed(speed)
                        panel = PlayerPanelType.None
                        indicator.show(PlayerIndicator.Speed(formatSpeed(speed)))
                    },
                    onDismiss = { panel = PlayerPanelType.None },
                )

                PlayerPanelType.Subtitles -> SubtitlePanel(
                    tracks = state.subtitleTracks,
                    prefs = subtitlePrefs,
                    initialTab = subtitleTab,
                    deviceSubtitles = state.deviceSubtitles,
                    scanningSubtitles = state.scanningSubtitles,
                    onScanDeviceSubtitles = viewModel::scanDeviceSubtitles,
                    onSelectDeviceSubtitle = { file ->
                        viewModel.selectDeviceSubtitle(file) { _, msg ->
                            indicator.show(PlayerIndicator.Message(msg), holdMs = 2_500L)
                        }
                        panel = PlayerPanelType.None
                    },
                    onBrowseSystemPicker = {
                        subtitlePicker.launch(
                            arrayOf(
                                "application/x-subrip",
                                "text/vtt",
                                "text/x-ssa",
                                "application/ttml+xml",
                                "text/plain",
                                "application/octet-stream",
                            ),
                        )
                    },
                    onSelectTrack = { option ->
                        if (option == null) viewModel.disableSubtitles() else viewModel.selectSubtitle(option)
                        panel = PlayerPanelType.None
                    },
                    onStyleChange = viewModel::updateSubtitleStyle,
                    onDismiss = { panel = PlayerPanelType.None },
                )

                PlayerPanelType.Audio -> AudioPanel(
                    tracks = state.audioTracks,
                    onSelect = { option -> viewModel.selectAudio(option); panel = PlayerPanelType.None },
                    onDismiss = { panel = PlayerPanelType.None },
                )

                PlayerPanelType.Info -> InfoPanel(rows = infoRows, onDismiss = { panel = PlayerPanelType.None })

                PlayerPanelType.SleepTimer -> SleepTimerPanel(
                    state = sleepState,
                    onStartMinutes = { minutes ->
                        viewModel.startSleepMinutes(minutes)
                        panel = PlayerPanelType.None
                        indicator.show(PlayerIndicator.Message("Sleep timer: $minutes min"))
                    },
                    onEndOfVideo = {
                        viewModel.startSleepAtEnd()
                        panel = PlayerPanelType.None
                        indicator.show(PlayerIndicator.Message("Sleep timer: end of video"))
                    },
                    onOff = {
                        viewModel.cancelSleep()
                        panel = PlayerPanelType.None
                        indicator.show(PlayerIndicator.Message("Sleep timer off"))
                    },
                    onDismiss = { panel = PlayerPanelType.None },
                )

                PlayerPanelType.None -> Unit
            }

            AnimatedVisibility(visible = queueOpen, enter = fadeIn(), exit = fadeOut()) {
                VideoQueuePanel(
                    queue = state.queue,
                    currentIndex = state.currentIndex,
                    isPlaying = state.isPlaying,
                    orderMode = state.orderMode,
                    onSelect = { index -> viewModel.jumpTo(index); queueOpen = false },
                    onRemove = viewModel::removeFromQueue,
                    onCycleOrder = viewModel::cycleOrder,
                    onDismiss = { queueOpen = false },
                )
            }

            AnimatedVisibility(visible = voiceBoostOpen, enter = fadeIn(), exit = fadeOut()) {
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

            AnimatedVisibility(visible = eqOpen, enter = fadeIn(), exit = fadeOut()) {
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

            state.error?.let { message ->
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    GlassCard(fill = playerGlassFill()) {
                        Text("Can't play this video", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                        Text(message, style = JoyTheme.typography.bodyMedium, color = colors.textSecondary, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassButton(text = "Back", onClick = leave)
                            if (state.canRetry) GlassButton(text = "Try again", onClick = viewModel::retry)
                        }
                    }
                }
            }
        }
    }
}

private fun enterPictureInPicture(activity: Activity?, player: Player?) {
    val host = activity ?: return
    val size = player?.videoSize
    val width = size?.width ?: 0
    val height = size?.height ?: 0
    val ratio = when {
        width <= 0 || height <= 0 -> Rational(16, 9)
        width.toFloat() / height > 2.39f -> Rational(239, 100)
        width.toFloat() / height < 1f / 2.39f -> Rational(100, 239)
        else -> Rational(width, height)
    }
    host.enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(ratio).build())
}