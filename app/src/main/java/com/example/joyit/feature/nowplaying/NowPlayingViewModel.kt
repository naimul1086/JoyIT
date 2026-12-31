package com.example.joyit.feature.nowplaying

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import com.example.joyit.data.local.MultiQueueStore
import com.example.joyit.data.local.PlaybackBookmark
import com.example.joyit.data.local.PlaybackBookmarksStore
import com.example.joyit.data.local.SavedQueue
import com.example.joyit.data.local.TrackMetadataStore
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.domain.model.toTarget
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.PreferencesRepository
import com.example.joyit.domain.repository.UserDataRepository
import com.example.joyit.service.convert.AudioConverter
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.playback.AudioVibeManager
import com.example.joyit.service.playback.AudioVibePreset
import com.example.joyit.service.playback.AudioVibeState
import com.example.joyit.service.playback.MediaIds
import com.example.joyit.service.playback.PlaybackConnection
import com.example.joyit.service.playback.SleepTimerManager
import com.example.joyit.service.playback.SleepTimerState
import com.example.joyit.service.playback.canSkipNext
import com.example.joyit.service.playback.toMediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AbLoopState(
    val startMs: Long? = null,
    val endMs: Long? = null,
) {
    val isActive: Boolean
        get() = startMs != null && endMs != null && endMs > startMs
}

data class QueueEntry(
    val title: String,
    val subtitle: String,
    val mediaId: String = "",
    val uri: String = "",
    val isVideo: Boolean = false,
)

data class NowPlayingUiState(
    val connected: Boolean = false,
    val hasMedia: Boolean = false,
    val mediaId: String = "",
    val title: String = "",
    val subtitle: String = "",
    /** MediaStore or external URI, used to find the artwork. */
    val uri: String = "",
    val isVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val wantsPlayback: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val canSkipNext: Boolean = false,
    val durationMs: Long = 0,
    val currentIndex: Int = 0,
    val queue: List<QueueEntry> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NowPlayingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val connection: PlaybackConnection,
    private val userData: UserDataRepository,
    private val repository: MediaRepository,
    private val preferences: PreferencesRepository,
    private val sleepTimerManager: SleepTimerManager,
    private val vibeManager: AudioVibeManager,
    private val converter: AudioConverter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NowPlayingUiState())
    val uiState: StateFlow<NowPlayingUiState> = _uiState.asStateFlow()

    val player: StateFlow<Player?> = connection.controller
    val sleepTimer: StateFlow<SleepTimerState> = sleepTimerManager.state
    val vibeState: StateFlow<AudioVibeState> = vibeManager.state
    val artworkStyle: StateFlow<NowPlayingArtworkStyle> = preferences.nowPlayingStyle
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NowPlayingArtworkStyle.CLASSIC)

    val savedQueues: StateFlow<List<SavedQueue>> = MultiQueueStore.queues

    private val _abLoop = MutableStateFlow(AbLoopState())
    val abLoop: StateFlow<AbLoopState> = _abLoop.asStateFlow()

    val bookmarks: StateFlow<List<PlaybackBookmark>> = combine(
        _uiState.map { it.mediaId },
        PlaybackBookmarksStore.byMedia,
    ) { mediaId, byMedia ->
        if (mediaId.isBlank()) emptyList() else byMedia[mediaId].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val currentRef = MutableStateFlow<MediaRef?>(null)
    private val renamedTitles = HashMap<String, String>()

    val isFavorite: StateFlow<Boolean> = currentRef
        .flatMapLatest { ref -> if (ref == null) flowOf(false) else userData.observeIsFavorite(ref) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private var attached: Player? = null
    private var abTrackId: String = ""
    private var abLoopJob: Job? = null
    private var queueDirty = true
    private var cachedQueue: List<QueueEntry> = emptyList()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                queueDirty = true
            }
            publish(player)
        }
    }

    init {
        MultiQueueStore.ensureLoaded(context)
        PlaybackBookmarksStore.ensureLoaded(context)
        connection.connect()
        viewModelScope.launch {
            connection.controller.collect { controller ->
                attached?.removeListener(listener)
                attached = controller
                if (controller == null) {
                    _uiState.value = NowPlayingUiState(connected = false)
                } else {
                    controller.addListener(listener)
                    queueDirty = true
                    publish(controller)
                    applyVibeToPlayer(controller, vibeManager.state.value)
                }
            }
        }
        viewModelScope.launch {
            currentRef.collect { ref ->
                val mediaId = _uiState.value.mediaId
                if (ref == null || mediaId.isBlank()) return@collect
                val latestTitle = runCatching {
                    when (ref.type) {
                        MediaType.AUDIO -> repository.observeAudio().first().firstOrNull { it.id == ref.id }?.title
                        MediaType.VIDEO -> repository.observeVideos().first().firstOrNull { it.id == ref.id }?.title
                    }
                }.getOrNull()?.trim()
                if (!latestTitle.isNullOrBlank() && latestTitle != _uiState.value.title) {
                    syncTitle(mediaId, latestTitle)
                }
            }
        }
        viewModelScope.launch {
            TrackMetadataStore.revision.collect {
                val activeId = _uiState.value.mediaId
                if (activeId.isNotBlank()) {
                    renamedTitles.remove(activeId)
                }
                queueDirty = true
                attached?.let { publish(it) }
            }
        }
    }

    fun setArtworkStyle(style: NowPlayingArtworkStyle) {
        viewModelScope.launch { preferences.setNowPlayingStyle(style) }
    }

    fun syncTitle(mediaId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (mediaId.isBlank() || clean.isBlank()) return
        renamedTitles[mediaId] = clean
        queueDirty = true
        val attachedPlayer = attached
        if (attachedPlayer != null) {
            publish(attachedPlayer)
        } else {
            val current = _uiState.value
            if (current.mediaId == mediaId) {
                _uiState.value = current.copy(title = clean)
            }
        }
    }

    private fun publish(player: Player) {
        if (queueDirty) {
            cachedQueue = (0 until player.mediaItemCount).map { index ->
                val queueItem = player.getMediaItemAt(index)
                val qMediaId = queueItem.mediaId
                val meta = queueItem.mediaMetadata
                val qAudioId = MediaIds.audioIdOrNull(qMediaId)
                val qOverride = qAudioId?.let { TrackMetadataStore.getOverride(context, it) }
                val resolvedTitle = qOverride?.title?.takeIf { it.isNotBlank() }
                    ?: renamedTitles[qMediaId]?.takeIf { it.isNotBlank() }
                    ?: meta.title?.toString().orEmpty()
                val defaultQSub = (meta.artist ?: meta.albumTitle)?.toString().orEmpty()
                val resolvedQSub = listOfNotNull(
                    qOverride?.artist?.takeIf { it.isNotBlank() },
                    qOverride?.album?.takeIf { it.isNotBlank() },
                ).joinToString(" • ").ifBlank { defaultQSub }
                val qUri = MediaIds.contentUriOrNull(qMediaId)?.toString()
                    ?: queueItem.localConfiguration?.uri?.toString().orEmpty()
                val qVideo = MediaIds.videoIdOrNull(qMediaId) != null || MediaIds.isExternalVideo(qMediaId)
                QueueEntry(
                    title = resolvedTitle,
                    subtitle = resolvedQSub,
                    mediaId = qMediaId,
                    uri = qUri,
                    isVideo = qVideo,
                )
            }
            queueDirty = false
        }
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        val mediaId = item?.mediaId.orEmpty()
        if (mediaId != abTrackId) {
            abTrackId = mediaId
            if (_abLoop.value.startMs != null || _abLoop.value.endMs != null) {
                _abLoop.value = AbLoopState()
                abLoopJob?.cancel()
            }
        }
        val audioId = MediaIds.audioIdOrNull(mediaId)
        val videoId = MediaIds.videoIdOrNull(mediaId)
        currentRef.value = when {
            audioId != null -> MediaRef(MediaType.AUDIO, audioId)
            videoId != null -> MediaRef(MediaType.VIDEO, videoId)
            else -> null
        }

        val artworkUri = MediaIds.contentUriOrNull(mediaId)?.toString()
            ?: item?.localConfiguration?.uri?.toString().orEmpty()
        val override = audioId?.let { TrackMetadataStore.getOverride(context, it) }
        val resolvedTitle = override?.title?.takeIf { it.isNotBlank() }
            ?: renamedTitles[mediaId]?.takeIf { it.isNotBlank() }
            ?: meta?.title?.toString().orEmpty()
        val defaultSub = (meta?.artist ?: meta?.albumTitle)?.toString().orEmpty()
        val resolvedSub = listOfNotNull(
            override?.artist?.takeIf { it.isNotBlank() },
            override?.album?.takeIf { it.isNotBlank() },
        ).joinToString(" • ").ifBlank { defaultSub }
        val duration = player.duration

        _uiState.value = NowPlayingUiState(
            connected = true,
            hasMedia = item != null && player.mediaItemCount > 0,
            mediaId = mediaId,
            title = resolvedTitle,
            subtitle = resolvedSub,
            uri = artworkUri,
            isVideo = videoId != null || MediaIds.isExternalVideo(mediaId),
            isPlaying = player.isPlaying,
            wantsPlayback = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            canSkipNext = player.canSkipNext(),
            durationMs = if (duration == C.TIME_UNSET) 0L else duration.coerceAtLeast(0L),
            currentIndex = player.currentMediaItemIndex,
            queue = cachedQueue,
        )
    }

    // ---- Transport Actions ----

    fun togglePlayPause() {
        val p = player.value ?: return
        when {
            p.playbackState == Player.STATE_ENDED -> {
                p.seekTo(p.currentMediaItemIndex, 0L)
                p.play()
            }
            p.playWhenReady -> p.pause()
            else -> p.play()
        }
    }

    fun next() {
        player.value?.seekToNextMediaItem()
    }

    /** A few seconds in, this restarts the song; right at the start it goes to the previous one. */
    fun previous() {
        player.value?.seekToPrevious()
    }

    fun seekTo(positionMs: Long) {
        player.value?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun toggleShuffle() {
        val p = player.value ?: return
        p.shuffleModeEnabled = !p.shuffleModeEnabled
    }

    /** Off -> repeat all -> repeat one -> off. */
    fun cycleRepeat() {
        val p = player.value ?: return
        p.repeatMode = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun jumpTo(index: Int) {
        val p = player.value ?: return
        p.seekTo(index, C.TIME_UNSET)
        p.play()
    }

    fun saveCurrentQueue(name: String, presetTag: String? = null) {
        val audioIds = _uiState.value.queue.mapNotNull { MediaIds.audioIdOrNull(it.mediaId) }
        if (audioIds.isEmpty()) return
        MultiQueueStore.saveQueue(context, name, audioIds, presetTag)
    }

    fun loadSavedQueue(saved: SavedQueue) {
        val p = player.value ?: return
        viewModelScope.launch {
            val allAudio = repository.observeAudio().first()
            val byId = allAudio.associateBy { it.id }
            val items = saved.audioIds.mapNotNull { byId[it]?.toMediaItem() }
            if (items.isEmpty()) return@launch
            p.setMediaItems(items, 0, 0L)
            p.prepare()
            p.play()
        }
    }

    fun deleteSavedQueue(id: String) {
        MultiQueueStore.deleteQueue(context, id)
    }

    // ---- A-B Repeat Loop & Timestamp Bookmarks ----

    fun setAbPointA() {
        val pos = player.value?.currentPosition?.coerceAtLeast(0L) ?: return
        val cur = _abLoop.value
        val validEnd = cur.endMs?.takeIf { it > pos + 300L }
        _abLoop.value = AbLoopState(startMs = pos, endMs = validEnd)
        updateAbLoopWatcher()
    }

    fun setAbPointB() {
        val pos = player.value?.currentPosition?.coerceAtLeast(0L) ?: return
        val cur = _abLoop.value
        val start = cur.startMs ?: 0L
        if (pos <= start + 300L) {
            _abLoop.value = AbLoopState(startMs = pos, endMs = null)
        } else {
            _abLoop.value = AbLoopState(startMs = start, endMs = pos)
        }
        updateAbLoopWatcher()
    }

    fun clearAbLoop() {
        _abLoop.value = AbLoopState()
        abLoopJob?.cancel()
        abLoopJob = null
    }

    private fun updateAbLoopWatcher() {
        abLoopJob?.cancel()
        val loop = _abLoop.value
        if (!loop.isActive) return
        val start = loop.startMs ?: return
        val end = loop.endMs ?: return
        abLoopJob = viewModelScope.launch {
            while (_abLoop.value.isActive) {
                val p = player.value
                if (p != null && p.isPlaying) {
                    val pos = p.currentPosition
                    if (pos >= end) {
                        p.seekTo(start)
                    }
                }
                delay(140L)
            }
        }
    }

    fun addBookmark(label: String = "") {
        val mediaId = _uiState.value.mediaId
        val pos = player.value?.currentPosition?.coerceAtLeast(0L) ?: return
        if (mediaId.isBlank()) return
        PlaybackBookmarksStore.addBookmark(context, mediaId, pos, label)
    }

    fun removeBookmark(bookmarkId: String) {
        val mediaId = _uiState.value.mediaId
        if (mediaId.isBlank()) return
        PlaybackBookmarksStore.removeBookmark(context, mediaId, bookmarkId)
    }

    fun jumpToPosition(positionMs: Long) {
        val p = player.value ?: return
        p.seekTo(positionMs.coerceAtLeast(0L))
        if (!p.isPlaying) p.play()
    }

    fun toggleFavorite() {
        val ref = currentRef.value ?: return
        viewModelScope.launch { userData.setFavorite(ref, !isFavorite.value) }
    }

    fun startSleepMinutes(minutes: Int) = sleepTimerManager.startMinutes(minutes)
    fun startSleepAtEnd() = sleepTimerManager.startEndOfItem()
    fun cancelSleep() = sleepTimerManager.cancel()

    // ---- Vibe / Audio Mode Controls ----

    fun selectVibePreset(preset: AudioVibePreset) {
        vibeManager.selectPreset(preset)
        applyVibeToPlayer(player.value, vibeManager.state.value)
    }

    fun setVibeSpeed(speed: Float) {
        vibeManager.setSpeed(speed)
        applyVibeToPlayer(player.value, vibeManager.state.value)
    }

    fun setVibePitchLock(locked: Boolean) {
        vibeManager.setPitchLock(locked)
        applyVibeToPlayer(player.value, vibeManager.state.value)
    }

    fun setVibeReverb(reverb: Float) {
        vibeManager.setReverb(reverb)
        applyVibeToPlayer(player.value, vibeManager.state.value)
    }

    fun setVibeWarmth(warmth: Float) {
        vibeManager.setWarmth(warmth)
        applyVibeToPlayer(player.value, vibeManager.state.value)
    }

    fun resetVibe() {
        vibeManager.reset()
        applyVibeToPlayer(player.value, vibeManager.state.value)
    }

    fun exportCurrentWithVibe(options: AudioExportOptions = AudioExportOptions()) {
        val current = _uiState.value
        val mediaId = current.mediaId
        val currentUri = current.uri
        if (mediaId.isBlank() && currentUri.isBlank()) return
        viewModelScope.launch {
            val audioId = MediaIds.audioIdOrNull(mediaId)
            val videoId = MediaIds.videoIdOrNull(mediaId)
            val target = when {
                audioId != null -> repository.observeAudio().first().firstOrNull { it.id == audioId }?.toTarget()
                    ?: MediaTarget(
                        type = MediaType.AUDIO,
                        id = audioId,
                        uri = currentUri,
                        title = current.title.ifBlank { "audio" },
                        mimeType = "audio/*",
                    )
                videoId != null -> repository.observeVideos().first().firstOrNull { it.id == videoId }?.toTarget()
                    ?: MediaTarget(
                        type = MediaType.VIDEO,
                        id = videoId,
                        uri = currentUri,
                        title = current.title.ifBlank { "video" },
                        mimeType = "video/*",
                    )
                currentUri.isNotBlank() -> MediaTarget(
                    type = if (current.isVideo) MediaType.VIDEO else MediaType.AUDIO,
                    id = -1L,
                    uri = currentUri,
                    title = current.title.ifBlank { "audio" },
                    mimeType = if (current.isVideo) "video/*" else "audio/*",
                )
                else -> null
            } ?: return@launch
            converter.convertWithVibe(target, vibeManager.state.value, options)
        }
    }

    private fun applyVibeToPlayer(player: Player?, state: AudioVibeState) {
        player ?: return
        val item = player.currentMediaItem ?: return
        val videoPictureOn = MediaIds.isVideo(item.mediaId) &&
                !player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_VIDEO)
        if (videoPictureOn) return
        player.playbackParameters = PlaybackParameters(state.effectiveSpeed, state.effectivePitch)
    }

    override fun onCleared() {
        abLoopJob?.cancel()
        attached?.removeListener(listener)
        super.onCleared()
    }
}