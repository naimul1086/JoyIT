package com.example.joyit.service.playback

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.data.local.ListeningTimeStore
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.UserDataRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class NowPlaying(
    val mediaId: String,
    val title: String,
    val subtitle: String,
    /** MediaStore address, rebuilt from the media id (or direct URI for external items). */
    val uri: String,
    val isVideo: Boolean,
    val isPlaying: Boolean,
    /** What the play/pause icon should show. */
    val wantsPlayback: Boolean,
    val canSkipNext: Boolean,
    val canSkipPrevious: Boolean,
)

/**
 * Watches the shared player: publishes what is playing, records songs in the play history,
 * keeps a video's position saved while it plays in audio mode, and advances to the next
 * surviving track (or stops/clears if none remains) when active media is deleted.
 */
@Singleton
class PlaybackObserver @Inject constructor(
    @ApplicationContext private val context: Context,
    private val connection: PlaybackConnection,
    private val userData: UserDataRepository,
    private val repository: MediaRepository,
    private val accessTracker: MediaAccessTracker,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private var started = false
    private var attached: Player? = null
    private var lastRecordedAudio: String? = null
    private var activeListeningRef: MediaRef? = null
    private var lastTickElapsedMs: Long = 0L
    private var tickCount: Int = 0
    private var knownAudioIds: Set<Long>? = null
    private var knownVideoIds: Set<Long>? = null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                )
            ) {
                flushListeningTime(player)
            }
            publish(player)
            recordAudio(player)
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !player.isPlaying) saveVideoPosition(player)
        }
    }

    /** Safe to call many times. */
    fun start() {
        if (started) return
        started = true
        connection.connect()
        scope.launch {
            connection.controller.collect { controller ->
                attached?.removeListener(listener)
                attached = controller
                if (controller == null) {
                    flushListeningTime(null)
                    _nowPlaying.value = null
                } else {
                    controller.addListener(listener)
                    pruneDeletedFromPlayer(controller)
                    publish(controller)
                    recordAudio(controller)
                    flushListeningTime(controller)
                }
            }
        }
        scope.launch {
            repository.observeAudio().collect { songs ->
                if (!accessTracker.state.value.canReadAudio) {
                    knownAudioIds = null
                    return@collect
                }
                knownAudioIds = songs.mapTo(HashSet(songs.size)) { it.id }
                attached?.let { pruneDeletedFromPlayer(it) }
            }
        }
        scope.launch {
            repository.observeVideos().collect { videos ->
                if (!accessTracker.state.value.canReadVideo) {
                    knownVideoIds = null
                    return@collect
                }
                knownVideoIds = videos.mapTo(HashSet(videos.size)) { it.id }
                attached?.let { pruneDeletedFromPlayer(it) }
            }
        }
        scope.launch {
            while (true) {
                delay(5_000)
                tickCount++
                attached?.let { p ->
                    flushListeningTime(p)
                    if (tickCount % 2 == 0 && p.isPlaying) saveVideoPosition(p)
                }
            }
        }
    }

    /**
     * Called immediately when files or albums are deleted inside JoyIT.
     * If the currently playing item was deleted, moves to the next surviving item in the queue
     * (keeping playback going if it was playing), or stops and clears the queue if none is left.
     */
    fun onTargetsDeleted(targets: List<MediaTarget>) {
        if (targets.isEmpty()) return
        val deletedIds = targets.mapTo(HashSet(targets.size)) { target ->
            if (target.type == MediaType.VIDEO) MediaIds.video(target.id) else MediaIds.audio(target.id)
        }
        val player = attached ?: connection.controller.value ?: return
        removeDeletedItems(player) { item -> item.mediaId in deletedIds }
    }

    private fun pruneDeletedFromPlayer(player: Player) {
        removeDeletedItems(player) { item -> isMissingFromLibrary(item.mediaId) }
    }

    private fun removeDeletedItems(
        player: Player,
        isDeleted: (MediaItem) -> Boolean,
    ) {
        val count = player.mediaItemCount
        if (count == 0) return

        val deletedIndices = BooleanArray(count) { index ->
            isDeleted(player.getMediaItemAt(index))
        }
        if (deletedIndices.none { it }) return

        val currentIndex = player.currentMediaItemIndex
        val currentDeleted = currentIndex in 0 until count && deletedIndices[currentIndex]

        if (currentDeleted) {
            val nextIndex = findNextSurvivingIndex(player, currentIndex, deletedIndices)
            if (nextIndex == null) {
                flushListeningTime(null)
                player.stop()
                player.clearMediaItems()
                lastRecordedAudio = null
                _nowPlaying.value = null
                return
            }

            val shouldPlay = player.playWhenReady || player.isPlaying
            player.seekTo(nextIndex, 0L)
            for (index in count - 1 downTo 0) {
                if (index != nextIndex && deletedIndices[index]) {
                    player.removeMediaItem(index)
                }
            }
            if (player.playbackState == Player.STATE_IDLE || player.playerError != null) {
                player.prepare()
            }
            if (shouldPlay) {
                player.play()
            }
            publish(player)
            recordAudio(player)
            return
        }

        for (index in count - 1 downTo 0) {
            if (index != currentIndex && deletedIndices[index]) {
                player.removeMediaItem(index)
            }
        }
        publish(player)
    }

    private fun findNextSurvivingIndex(
        player: Player,
        currentIndex: Int,
        deletedIndices: BooleanArray,
    ): Int? {
        val count = deletedIndices.size
        if (count == 0 || currentIndex !in 0 until count) return null

        val timeline = player.currentTimeline
        if (timeline.isEmpty || timeline.windowCount != count) {
            for (index in (currentIndex + 1) until count) {
                if (!deletedIndices[index]) return index
            }
            if (player.repeatMode == Player.REPEAT_MODE_ALL) {
                for (index in 0 until currentIndex) {
                    if (!deletedIndices[index]) return index
                }
            }
            return null
        }

        val searchRepeatMode = if (player.repeatMode == Player.REPEAT_MODE_ONE) {
            Player.REPEAT_MODE_OFF
        } else {
            player.repeatMode
        }

        var candidate = timeline.getNextWindowIndex(
            currentIndex,
            searchRepeatMode,
            player.shuffleModeEnabled,
        )
        var steps = 0
        while (candidate != C.INDEX_UNSET && steps < count) {
            if (candidate in 0 until count && !deletedIndices[candidate]) {
                return candidate
            }
            candidate = timeline.getNextWindowIndex(
                candidate,
                searchRepeatMode,
                player.shuffleModeEnabled,
            )
            steps++
        }
        return null
    }

    private fun isMissingFromLibrary(mediaId: String): Boolean {
        MediaIds.audioIdOrNull(mediaId)?.let { id ->
            val ids = knownAudioIds ?: return false
            return id !in ids
        }
        MediaIds.videoIdOrNull(mediaId)?.let { id ->
            val ids = knownVideoIds ?: return false
            return id !in ids
        }
        return false
    }

    private fun publish(player: Player) {
        val item = player.currentMediaItem
        if (item == null || player.mediaItemCount == 0) {
            _nowPlaying.value = null
            return
        }
        val meta = item.mediaMetadata
        val resolvedUri = MediaIds.contentUriOrNull(item.mediaId)?.toString()
            ?: item.localConfiguration?.uri?.toString()
            ?: meta.artworkUri?.toString()
            ?: ""
        _nowPlaying.value = NowPlaying(
            mediaId = item.mediaId,
            title = meta.title?.toString().orEmpty(),
            subtitle = (meta.artist ?: meta.albumTitle)?.toString().orEmpty(),
            uri = resolvedUri,
            isVideo = MediaIds.isVideo(item.mediaId),
            isPlaying = player.isPlaying,
            wantsPlayback = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
            canSkipNext = player.canSkipNext(),
            canSkipPrevious = player.canSkipPrevious(),
        )
    }

    private fun recordAudio(player: Player) {
        val mediaId = player.currentMediaItem?.mediaId
        val id = MediaIds.audioIdOrNull(mediaId)
        if (id == null) {
            if (player.mediaItemCount == 0) lastRecordedAudio = null
            return
        }
        if (mediaId == lastRecordedAudio) return
        lastRecordedAudio = mediaId
        scope.launch { userData.recordPlayed(MediaRef(MediaType.AUDIO, id)) }
    }

    /** Positions under 3 seconds are skipped, so a just-started video never overwrites its saved spot. */
    private fun saveVideoPosition(player: Player) {
        val id = MediaIds.videoIdOrNull(player.currentMediaItem?.mediaId) ?: return
        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= 0) return
        val position = player.currentPosition
        if (position < 3_000L) return
        scope.launch { userData.savePosition(MediaRef(MediaType.VIDEO, id), position, duration) }
    }

    /**
     * Flushes exact wall-clock playback duration for the previously active media item,
     * ignoring seek jumps and paused time.
     */
    private fun flushListeningTime(player: Player?) {
        val now = SystemClock.elapsedRealtime()
        val prevRef = activeListeningRef
        val prevTick = lastTickElapsedMs
        if (prevRef != null && prevTick > 0L) {
            val elapsed = now - prevTick
            if (elapsed >= 500L) {
                ListeningTimeStore.addMs(context, prevRef.type, prevRef.id, elapsed)
            }
        }
        val nextRef = if (player != null && player.isPlaying) {
            val mediaId = player.currentMediaItem?.mediaId
            val audioId = MediaIds.audioIdOrNull(mediaId)
            val videoId = MediaIds.videoIdOrNull(mediaId)
            when {
                audioId != null -> MediaRef(MediaType.AUDIO, audioId)
                videoId != null -> MediaRef(MediaType.VIDEO, videoId)
                else -> null
            }
        } else {
            null
        }
        activeListeningRef = nextRef
        lastTickElapsedMs = if (nextRef != null) now else 0L
    }
}