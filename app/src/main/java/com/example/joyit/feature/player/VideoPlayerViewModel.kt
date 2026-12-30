@file:OptIn(UnstableApi::class)

package com.example.joyit.feature.player

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.example.joyit.core.navigation.JoyRoutes
import com.example.joyit.data.local.ListeningTimeStore
import com.example.joyit.data.subtitle.DeviceSubtitleFile
import com.example.joyit.data.subtitle.DeviceSubtitleScanner
import com.example.joyit.data.subtitle.PreparedSubtitle
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.SubtitlePrefs
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.model.buildVideoSections
import com.example.joyit.domain.model.isResumable
import com.example.joyit.domain.model.toTarget
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.PreferencesRepository
import com.example.joyit.domain.repository.UserDataRepository
import com.example.joyit.service.playback.AudioVibeManager
import com.example.joyit.service.playback.EqualizerManager
import com.example.joyit.service.playback.MediaIds
import com.example.joyit.service.playback.PlaybackConnection
import com.example.joyit.service.playback.SleepTimerManager
import com.example.joyit.service.playback.SleepTimerState
import com.example.joyit.service.playback.VideoQueue
import com.example.joyit.service.playback.VoiceBoostManager
import com.example.joyit.service.playback.canSkipNext
import com.example.joyit.service.playback.canSkipPrevious
import com.example.joyit.service.playback.toMediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.abs

private const val TAG = "JoyPlayer"
private const val SAVE_INTERVAL_MS = 5_000L
private const val BOOST_SPEED = 2f
private const val NOTICE_MS = 3_000L
private const val SPEED_PREFS_NAME = "joyit_video_speeds"

data class QueueEntry(
    val index: Int,
    val videoId: Long,
    val uri: String,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val quality: String,
)

enum class QueueOrderMode(val label: String) {
    IN_ORDER("In order"),
    SHUFFLE("Shuffle"),
    REPEAT_ALL("Repeat all"),
    REPEAT_ONE("Repeat one"),
}

data class VideoPlayerUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val isPlaying: Boolean = false,
    val playWhenReady: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val durationMs: Long = 0,
    val speed: Float = 1f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val startOverFrom: Long? = null,
    val audioUnsupported: Boolean = false,
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val deviceSubtitles: List<DeviceSubtitleFile> = emptyList(),
    val scanningSubtitles: Boolean = false,
    val error: String? = null,
    val canRetry: Boolean = false,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = 0,
    val shuffle: Boolean = false,
) {
    val orderMode: QueueOrderMode
        get() = when {
            repeatMode == Player.REPEAT_MODE_ONE -> QueueOrderMode.REPEAT_ONE
            shuffle -> QueueOrderMode.SHUFFLE
            repeatMode == Player.REPEAT_MODE_ALL -> QueueOrderMode.REPEAT_ALL
            else -> QueueOrderMode.IN_ORDER
        }
}

@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val appContext: Context,
    private val repository: MediaRepository,
    private val userData: UserDataRepository,
    private val preferences: PreferencesRepository,
    private val connection: PlaybackConnection,
    private val sleepTimerManager: SleepTimerManager,
    private val videoQueue: VideoQueue,
    private val subtitleScanner: DeviceSubtitleScanner,
    private val equalizer: EqualizerManager,
    private val voiceBoostManager: VoiceBoostManager,
    private val vibeManager: AudioVibeManager,
) : ViewModel() {

    private val videoId: Long = requireNotNull(savedStateHandle.get<Long>(JoyRoutes.PLAYER_ARG)) {
        "Video id missing from navigation arguments"
    }

    private val speedPrefs = appContext.getSharedPreferences(SPEED_PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(VideoPlayerUiState())
    val uiState: StateFlow<VideoPlayerUiState> = _uiState.asStateFlow()

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    val subtitlePrefs: StateFlow<SubtitlePrefs> = preferences.subtitlePrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, SubtitlePrefs())

    val sleepTimer: StateFlow<SleepTimerState> = sleepTimerManager.state

    private var localPlayer: ExoPlayer? = null
    private var attached: Player? = null
    private var exited = false
    private var lastRecordedId: Long? = null
    private var activeWatchVideoId: Long? = null
    private var lastWatchTickElapsedMs: Long = 0L
    private var speedBeforeBoost: Float? = null
    private var lastTracks: Tracks? = null
    private var libraryVideos: Map<Long, VideoItem> = emptyMap()
    private var externalItem: MediaItem? = null
    private var noticeJob: Job? = null
    private var audioMode = false
    private var resumeGuardId: Long? = null
    private val externalSubtitles = HashMap<Long, List<MediaItem.SubtitleConfiguration>>()
    private var pendingSelectSubtitleLabel: String? = null

    private val analyticsListener = object : AnalyticsListener {
        override fun onAudioSessionIdChanged(
            eventTime: AnalyticsListener.EventTime,
            audioSessionId: Int,
        ) {
            equalizer.attach(audioSessionId)
        }
    }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                )
            ) {
                flushVideoWatchTime(player)
            }
            publish(player, timelineChanged = events.contains(Player.EVENT_TIMELINE_CHANGED))
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) recordCurrent(player)
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !player.isPlaying) {
                savePositionNow(player)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED ||
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
            ) return
            val id = MediaIds.videoIdOrNull(mediaItem?.mediaId) ?: return
            resumeGuardId = id
            clearNotice()
            savedSpeedFor(MediaIds.video(id))?.let { savedSpeed ->
                player.value?.setPlaybackSpeed(savedSpeed)
                _uiState.update { it.copy(speed = savedSpeed) }
            }
            resumeIfSaved(id)
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "Playback error ${error.errorCodeName}", error)
            _uiState.update { it.copy(isLoading = false, error = describe(error), canRetry = true) }
        }
    }

    init {
        connection.connect()
        viewModelScope.launch {
            if (exited) return@launch
            // Pause any active MediaSession audio so foreground video owns sound cleanly
            val serviceController = connection.controller.value
            serviceController?.takeIf { it.playWhenReady || it.isPlaying }?.pause()
            val exo = buildLocalVideoPlayer()
            localPlayer = exo
            attached = exo
            _player.value = exo
            sleepTimerManager.attachVideoPlayer(exo)
            vibeManager.setBypassed(true)
            exo.addListener(listener)
            exo.addAnalyticsListener(analyticsListener)
            equalizer.attach(exo.audioSessionId)
            load(exo, serviceController)
            publish(exo)
            recordCurrent(exo)
            flushVideoWatchTime(exo)
            while (!exited) {
                delay(SAVE_INTERVAL_MS)
                val active = player.value
                if (!audioMode) {
                    flushVideoWatchTime(active)
                }
                if (active != null && active.isPlaying) savePositionNow(active)
            }
        }
    }

    private fun buildLocalVideoPlayer(): ExoPlayer {
        val renderers = object : DefaultRenderersFactory(appContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setEnableFloatOutput(enableFloatOutput)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessors(arrayOf(voiceBoostManager.videoProcessor))
                .build()
        }
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 200, 250)
            .build()

        return ExoPlayer.Builder(appContext, renderers)
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .build()
            .apply {
                setSeekParameters(SeekParameters.CLOSEST_SYNC)
            }
    }

    private fun savedSpeedFor(mediaId: String?): Float? {
        if (mediaId.isNullOrBlank() || !speedPrefs.contains(mediaId)) return null
        val saved = speedPrefs.getFloat(mediaId, 1f)
        return saved.takeIf { it > 0.1f && abs(it - 1f) > 0.01f }
    }

    private fun saveSpeedFor(mediaId: String?, speed: Float) {
        if (mediaId.isNullOrBlank()) return
        speedPrefs.edit().apply {
            if (abs(speed - 1f) <= 0.01f || speed <= 0.1f) {
                remove(mediaId)
            } else {
                putFloat(mediaId, speed)
            }
        }.apply()
    }

    private suspend fun load(exo: ExoPlayer, serviceController: Player?) {
        val external = videoQueue.takeExternal()
        val requested = videoQueue.take()
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, false)
            .build()

        if (videoId == -1L && external != null) {
            val extMediaId = MediaIds.externalVideo(external.uri)
            val externalUri = external.uri.toUri()
            val builder = MediaItem.Builder()
                .setMediaId(extMediaId)
                .setUri(externalUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(external.title)
                        .setArtist("JoyIT Audio")
                        .setArtworkUri(externalUri)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_VIDEO)
                        .setIsPlayable(true)
                        .build(),
                )
            if (external.mimeType.isNotBlank() && external.mimeType != "*/*") {
                builder.setMimeType(external.mimeType)
            }
            val item = builder.build()
            externalItem = item
            val targetSpeed = savedSpeedFor(extMediaId) ?: 1f
            exo.shuffleModeEnabled = false
            exo.setPlaybackSpeed(targetSpeed)
            _uiState.update { it.copy(speed = targetSpeed) }
            exo.setMediaItems(listOf(item), 0, 0L)
            exo.prepare()
            exo.play()
            return
        }

        // If returning to Video Player from an Audio-Mode video, pull state back from MediaSession
        if (requested == null && serviceController != null && serviceController.mediaItemCount > 0) {
            val currentId = serviceController.currentMediaItem?.mediaId
            if (MediaIds.videoIdOrNull(currentId) == videoId ||
                (videoId == -1L && MediaIds.isExternalVideo(currentId))
            ) {
                if (videoId == -1L) externalItem = serviceController.currentMediaItem
                val items = List(serviceController.mediaItemCount) { idx -> serviceController.getMediaItemAt(idx) }
                val index = serviceController.currentMediaItemIndex.coerceIn(0, items.lastIndex)
                val position = serviceController.currentPosition.coerceAtLeast(0L)
                val targetSpeed = savedSpeedFor(currentId) ?: serviceController.playbackParameters.speed
                serviceController.stop()
                serviceController.clearMediaItems()
                exo.repeatMode = serviceController.repeatMode
                exo.shuffleModeEnabled = serviceController.shuffleModeEnabled
                exo.setPlaybackSpeed(targetSpeed)
                _uiState.update { it.copy(speed = targetSpeed) }
                exo.setMediaItems(items, index, position)
                exo.prepare()
                exo.play()
                viewModelScope.launch {
                    val videos = repository.observeVideos().first()
                    if (exited) return@launch
                    libraryVideos = videos.associateBy { it.id }
                    publish(exo, timelineChanged = true)
                }
                return
            }
        }

        val videos = repository.observeVideos().first()
        if (exited) return
        libraryVideos = videos.associateBy { it.id }
        val target = libraryVideos[videoId]
        if (target == null) {
            _uiState.update {
                it.copy(isLoading = false, error = "This video is no longer available.", canRetry = false)
            }
            return
        }

        val queue = if (requested != null && target.id in requested) {
            requested.mapNotNull { libraryVideos[it] }
        } else {
            val prefs = preferences.libraryPrefs.first()
            buildVideoSections(
                videos = videos.filter { it.bucketId == target.bucketId },
                sort = prefs.sort,
                ascending = prefs.ascending,
            ).flatMap { it.videos }
        }
        val startIndex = queue.indexOfFirst { it.id == target.id }.coerceAtLeast(0)
        val saved = userData.getPosition(MediaRef(MediaType.VIDEO, target.id))?.takeIf { it.isResumable() }
        if (exited) return

        val targetSpeed = savedSpeedFor(MediaIds.video(target.id)) ?: 1f
        exo.shuffleModeEnabled = false
        exo.setPlaybackSpeed(targetSpeed)
        _uiState.update { it.copy(speed = targetSpeed) }
        exo.setMediaItems(queue.map { it.toMediaItem() }, startIndex, saved?.positionMs ?: 0L)
        exo.prepare()
        exo.play()
        if (saved != null) showStartOverNotice(saved.positionMs)
    }

    private fun resumeIfSaved(id: Long) {
        viewModelScope.launch {
            try {
                val saved = userData.getPosition(MediaRef(MediaType.VIDEO, id))?.takeIf { it.isResumable() }
                val p = player.value
                if (saved != null && p != null && MediaIds.videoIdOrNull(p.currentMediaItem?.mediaId) == id) {
                    p.seekTo(saved.positionMs)
                    showStartOverNotice(saved.positionMs)
                }
            } finally {
                if (resumeGuardId == id) resumeGuardId = null
            }
        }
    }

    private fun showStartOverNotice(positionMs: Long) {
        noticeJob?.cancel()
        _uiState.update { it.copy(startOverFrom = positionMs) }
        noticeJob = viewModelScope.launch {
            delay(NOTICE_MS)
            _uiState.update { it.copy(startOverFrom = null) }
        }
    }

    private fun clearNotice() {
        noticeJob?.cancel()
        noticeJob = null
        _uiState.update { it.copy(startOverFrom = null) }
    }

    private fun publish(player: Player, timelineChanged: Boolean = false) {
        val duration = player.duration
        val tracks = player.currentTracks
        val tracksChanged = tracks != lastTracks
        if (tracksChanged) lastTracks = tracks
        val pendingLabel = pendingSelectSubtitleLabel
        if (pendingLabel != null) {
            val matching = tracks.groups.withIndex().firstNotNullOfOrNull { (groupIndex, group) ->
                if (group.type != C.TRACK_TYPE_TEXT) return@firstNotNullOfOrNull null
                val trackIndex = (0 until group.length).firstOrNull { i ->
                    group.getTrackFormat(i).label == pendingLabel
                } ?: return@firstNotNullOfOrNull null
                groupIndex to trackIndex
            }
            if (matching != null) {
                pendingSelectSubtitleLabel = null
                val group = tracks.groups[matching.first]
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, matching.second))
                    .build()
            }
        }
        val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val audioUnsupported = player.playbackState == Player.STATE_READY &&
                audioGroups.isNotEmpty() && audioGroups.none { it.isSelected }
        val newQueue = if (timelineChanged || _uiState.value.queue.size != player.mediaItemCount) {
            buildQueue(player)
        } else null

        _uiState.update {
            it.copy(
                isLoading = player.mediaItemCount == 0 && it.error == null,
                title = player.mediaMetadata.title?.toString().orEmpty(),
                isPlaying = player.isPlaying,
                playWhenReady = player.playWhenReady,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                isEnded = player.playbackState == Player.STATE_ENDED,
                hasPrevious = player.canSkipPrevious(),
                hasNext = player.canSkipNext(),
                durationMs = if (duration == C.TIME_UNSET) 0L else duration.coerceAtLeast(0L),
                speed = speedBeforeBoost ?: player.playbackParameters.speed,
                repeatMode = player.repeatMode,
                shuffle = player.shuffleModeEnabled,
                currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
                queue = newQueue ?: it.queue,
                audioUnsupported = audioUnsupported,
                audioTracks = if (tracksChanged) trackOptions(tracks, C.TRACK_TYPE_AUDIO) else it.audioTracks,
                subtitleTracks = if (tracksChanged) trackOptions(tracks, C.TRACK_TYPE_TEXT) else it.subtitleTracks,
            )
        }
    }

    private fun buildQueue(player: Player): List<QueueEntry> =
        List(player.mediaItemCount) { index ->
            val item = player.getMediaItemAt(index)
            val id = MediaIds.videoIdOrNull(item.mediaId)
            val video = id?.let { libraryVideos[it] }
            val shortSide = video?.let { minOf(it.width, it.height) } ?: 0
            QueueEntry(
                index = index,
                videoId = id ?: -1L,
                uri = video?.uri ?: item.localConfiguration?.uri?.toString().orEmpty(),
                title = video?.title ?: item.mediaMetadata.title?.toString().orEmpty(),
                durationMs = video?.durationMs ?: 0L,
                sizeBytes = video?.sizeBytes ?: 0L,
                quality = if (shortSide > 0) "${shortSide}p" else "",
            )
        }

    private fun recordCurrent(player: Player) {
        val id = MediaIds.videoIdOrNull(player.currentMediaItem?.mediaId) ?: return
        if (id == lastRecordedId) return
        lastRecordedId = id
        viewModelScope.launch { userData.recordPlayed(MediaRef(MediaType.VIDEO, id)) }
    }

    /**
     * Records exact wall-clock foreground video watch time into ListeningTimeStore.
     * Only tracks the private local ExoPlayer; once handed off to audioMode, PlaybackObserver takes over.
     */
    private fun flushVideoWatchTime(player: Player?) {
        val now = SystemClock.elapsedRealtime()
        val prevId = activeWatchVideoId
        val prevTick = lastWatchTickElapsedMs
        if (prevId != null && prevTick > 0L) {
            val elapsed = now - prevTick
            if (elapsed >= 500L) {
                ListeningTimeStore.addMs(appContext, MediaType.VIDEO, prevId, elapsed)
            }
        }
        val nextId = if (!audioMode && player != null && player === localPlayer && player.isPlaying) {
            MediaIds.videoIdOrNull(player.currentMediaItem?.mediaId)
        } else {
            null
        }
        activeWatchVideoId = nextId
        lastWatchTickElapsedMs = if (nextId != null) now else 0L
    }

    private fun savePositionNow(player: Player) {
        val id = MediaIds.videoIdOrNull(player.currentMediaItem?.mediaId) ?: return
        if (resumeGuardId == id) return
        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= 0) return
        val position = player.currentPosition.coerceAtLeast(0L)
        viewModelScope.launch(NonCancellable) {
            userData.savePosition(MediaRef(MediaType.VIDEO, id), position, duration)
        }
    }

    fun togglePlayPause() {
        val p = player.value ?: return
        when {
            p.playbackState == Player.STATE_ENDED -> { p.seekTo(p.currentMediaItemIndex, 0L); p.play() }
            p.playWhenReady -> p.pause()
            else -> p.play()
        }
    }

    fun seekTo(positionMs: Long) { player.value?.seekTo(positionMs.coerceAtLeast(0L)) }
    fun seekBack() { player.value?.seekBack() }
    fun seekForward() { player.value?.seekForward() }
    fun next() { player.value?.seekToNextMediaItem() }
    fun previous() { player.value?.seekToPreviousMediaItem() }

    fun setSpeed(speed: Float) {
        speedBeforeBoost = null
        val p = player.value
        if (p != null) {
            p.setPlaybackSpeed(speed)
            saveSpeedFor(p.currentMediaItem?.mediaId, speed)
        }
        _uiState.update { it.copy(speed = speed) }
    }

    fun cycleRepeat(): Int {
        val p = player.value ?: return Player.REPEAT_MODE_OFF
        val next = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
            Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
        p.repeatMode = next
        return next
    }

    fun cycleOrder() {
        val p = player.value ?: return
        when (_uiState.value.orderMode) {
            QueueOrderMode.IN_ORDER -> { p.shuffleModeEnabled = true; p.repeatMode = Player.REPEAT_MODE_ALL }
            QueueOrderMode.SHUFFLE -> { p.shuffleModeEnabled = false; p.repeatMode = Player.REPEAT_MODE_ALL }
            QueueOrderMode.REPEAT_ALL -> { p.shuffleModeEnabled = false; p.repeatMode = Player.REPEAT_MODE_ONE }
            QueueOrderMode.REPEAT_ONE -> { p.shuffleModeEnabled = false; p.repeatMode = Player.REPEAT_MODE_OFF }
        }
    }

    fun jumpTo(index: Int) {
        val p = player.value ?: return
        if (index !in 0 until p.mediaItemCount) return
        if (index != p.currentMediaItemIndex) p.seekTo(index, C.TIME_UNSET)
        p.play()
    }

    fun removeFromQueue(index: Int) {
        val p = player.value ?: return
        if (p.mediaItemCount <= 1 || index !in 0 until p.mediaItemCount) return
        p.removeMediaItem(index)
    }

    fun currentTarget(): MediaTarget? {
        val p = player.value ?: return null
        val id = MediaIds.videoIdOrNull(p.currentMediaItem?.mediaId) ?: return null
        return libraryVideos[id]?.toTarget()
    }

    suspend fun syncWithLibrary(): Boolean {
        val p = player.value ?: return true
        val videos = repository.observeVideos().first()
        libraryVideos = videos.associateBy { it.id }
        for (index in p.mediaItemCount - 1 downTo 0) {
            val id = MediaIds.videoIdOrNull(p.getMediaItemAt(index).mediaId)
            if (id != null && id !in libraryVideos) p.removeMediaItem(index)
        }
        return p.mediaItemCount > 0
    }

    fun startBoost() {
        val p = player.value ?: return
        if (speedBeforeBoost != null) return
        speedBeforeBoost = p.playbackParameters.speed
        p.setPlaybackSpeed(BOOST_SPEED)
    }

    fun endBoost() {
        val before = speedBeforeBoost ?: return
        speedBeforeBoost = null
        player.value?.setPlaybackSpeed(before)
    }

    fun startOver() {
        clearNotice()
        player.value?.let { it.seekTo(0L); it.play() }
    }

    fun dismissStartOver() = clearNotice()

    /**
     * Hands playback off from the private local video ExoPlayer into PlaybackService's
     * MediaSession so Origin Player, Lock Screen, Notification & MiniPlayer appear only in Audio Mode.
     */
    fun switchToAudioMode() {
        if (audioMode) return
        flushVideoWatchTime(null)
        audioMode = true
        val lp = localPlayer ?: return
        val items = List(lp.mediaItemCount) { idx -> lp.getMediaItemAt(idx) }
        if (items.isEmpty()) return
        val index = lp.currentMediaItemIndex.coerceIn(0, items.lastIndex)
        val position = lp.currentPosition.coerceAtLeast(0L)
        val speed = speedBeforeBoost ?: lp.playbackParameters.speed
        val repeat = lp.repeatMode
        val shuffle = lp.shuffleModeEnabled
        val params = lp.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()

        lp.removeListener(listener)
        lp.removeAnalyticsListener(analyticsListener)
        equalizer.release(lp.audioSessionId)
        lp.stop()
        lp.release()
        localPlayer = null
        sleepTimerManager.attachVideoPlayer(null)

        viewModelScope.launch {
            connection.connect()
            val controller = connection.controller.value ?: connection.controller.filterNotNull().first()
            attached = controller
            _player.value = controller
            controller.addListener(listener)
            controller.trackSelectionParameters = params
            controller.repeatMode = repeat
            controller.shuffleModeEnabled = shuffle
            controller.setPlaybackSpeed(speed)
            controller.setMediaItems(items, index, position)
            controller.prepare()
            controller.play()
        }
    }

    fun retry() {
        val p = player.value ?: return
        _uiState.update { it.copy(error = null, canRetry = false) }
        p.prepare()
    }

    fun startSleepMinutes(minutes: Int) = sleepTimerManager.startMinutes(minutes)
    fun startSleepAtEnd() = sleepTimerManager.startEndOfItem()
    fun cancelSleep() = sleepTimerManager.cancel()

    fun selectAudio(option: TrackOption) = selectTrack(C.TRACK_TYPE_AUDIO, option)
    fun selectSubtitle(option: TrackOption) = selectTrack(C.TRACK_TYPE_TEXT, option)

    fun disableSubtitles() {
        val p = player.value ?: return
        pendingSelectSubtitleLabel = null
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
    }

    private fun selectTrack(type: Int, option: TrackOption) {
        val p = player.value ?: return
        if (!option.supported) return
        val group = p.currentTracks.groups.getOrNull(option.groupIndex) ?: return
        if (group.type != type) return
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(type, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()
    }

    fun scanDeviceSubtitles() {
        viewModelScope.launch {
            _uiState.update { it.copy(scanningSubtitles = true) }
            val results = subtitleScanner.findAllSubtitles(_uiState.value.title)
            _uiState.update { it.copy(deviceSubtitles = results, scanningSubtitles = false) }
        }
    }

    fun selectDeviceSubtitle(file: DeviceSubtitleFile, onDone: (Boolean, String) -> Unit) {
        importExternalSubtitle(file.uri, file.displayName, onDone)
    }

    fun importExternalSubtitle(uri: Uri, displayName: String?, onDone: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val prepared = subtitleScanner.prepareSubtitleForPlayback(uri, displayName)
            if (prepared == null) {
                onDone(false, "Unsupported subtitle file")
                return@launch
            }
            if (applyPreparedSubtitle(prepared)) {
                onDone(true, "Subtitle added: ${prepared.label}")
            } else {
                onDone(false, "Could not attach subtitle")
            }
        }
    }

    private fun applyPreparedSubtitle(prepared: PreparedSubtitle): Boolean {
        val p = player.value ?: return false
        val index = p.currentMediaItemIndex
        if (index !in 0 until p.mediaItemCount) return false
        val currentId = MediaIds.videoIdOrNull(p.currentMediaItem?.mediaId)
        val baseItem = if (currentId != null) {
            libraryVideos[currentId]?.toMediaItem() ?: p.currentMediaItem ?: return false
        } else {
            externalItem ?: p.currentMediaItem ?: return false
        }
        val keyId = currentId ?: -1L
        val config = MediaItem.SubtitleConfiguration.Builder(prepared.localUri)
            .setMimeType(prepared.mimeType)
            .setLabel(prepared.label)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val updatedList = externalSubtitles[keyId].orEmpty().filterNot { it.label == prepared.label } + config
        externalSubtitles[keyId] = updatedList
        val rebuilt = baseItem.buildUpon().setSubtitleConfigurations(updatedList).build()
        val position = p.currentPosition.coerceAtLeast(0L)
        val wasPlaying = p.playWhenReady
        val queueItems = List(p.mediaItemCount) { idx -> if (idx == index) rebuilt else p.getMediaItemAt(idx) }
        pendingSelectSubtitleLabel = prepared.label
        lastTracks = null
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        p.setMediaItems(queueItems, index, position)
        p.prepare()
        if (wasPlaying) p.play() else p.pause()
        return true
    }

    fun updateSubtitleStyle(transform: (SubtitlePrefs) -> SubtitlePrefs) {
        viewModelScope.launch { preferences.updateSubtitlePrefs(transform) }
    }

    fun buildMediaInfo(): List<InfoRow> {
        val p = player.value ?: return emptyList()
        val id = MediaIds.videoIdOrNull(p.currentMediaItem?.mediaId)
        return mediaInfoRows(id?.let { libraryVideos[it] }, p.currentTracks)
    }

    fun onAppStopped() {
        if (audioMode) return
        flushVideoWatchTime(null)
        val p = player.value ?: return
        endBoost()
        saveSpeedFor(p.currentMediaItem?.mediaId, p.playbackParameters.speed)
        savePositionNow(p)
        p.pause()
    }

    fun onExit() {
        if (exited) return
        exited = true
        noticeJob?.cancel()
        flushVideoWatchTime(null)
        val p = player.value ?: return
        endBoost()
        saveSpeedFor(p.currentMediaItem?.mediaId, p.playbackParameters.speed)
        savePositionNow(p)
        if (audioMode) return
        sleepTimerManager.attachVideoPlayer(null)
        sleepTimerManager.cancel()
        vibeManager.setBypassed(false)
        localPlayer?.let { lp ->
            lp.removeListener(listener)
            lp.removeAnalyticsListener(analyticsListener)
            equalizer.release(lp.audioSessionId)
            lp.stop()
            lp.release()
        }
        localPlayer = null
        attached = null
        _player.value = null
    }

    override fun onCleared() {
        flushVideoWatchTime(null)
        attached?.removeListener(listener)
        localPlayer?.let { lp ->
            lp.removeAnalyticsListener(analyticsListener)
            equalizer.release(lp.audioSessionId)
            lp.release()
        }
        localPlayer = null
        sleepTimerManager.attachVideoPlayer(null)
        super.onCleared()
    }

    private fun describe(error: PlaybackException): String = when (error.errorCode) {
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED -> "This device can't decode this video's format."
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED -> "This file type isn't supported, or the file is damaged."
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> "The video file was not found. It may have been moved or deleted."
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> "JoyIT no longer has permission to read this file."
        else -> "Playback failed (${error.errorCodeName})."
    }
}