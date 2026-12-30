package com.example.joyit.service.playback

import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

sealed interface SleepTimerState {
    data object Off : SleepTimerState
    data class Counting(val remainingMs: Long, val totalMs: Long) : SleepTimerState
    data object EndOfItem : SleepTimerState
}

/** Active only during the final 5 seconds before the sleep timer pauses playback. */
data class SleepTimerReminder(
    val remainingMs: Long,
    val remainingSeconds: Int,
    val totalWarningMs: Long = REMINDER_WINDOW_MS,
    val isEndOfItem: Boolean = false,
) {
    val progress: Float
        get() = (remainingMs.toFloat() / totalWarningMs.toFloat()).coerceIn(0f, 1f)

    companion object {
        const val REMINDER_WINDOW_MS = 5_000L
    }
}

private const val MAX_MINUTES = 240
private const val FADE_WINDOW_MS = 10_000L
private const val END_FADE_WINDOW_MS = 5_000L

/** Pauses playback after a set time or item end, with gentle audio fade-out and a 5s reminder. */
@Singleton
class SleepTimerManager @Inject constructor(
    private val connection: PlaybackConnection,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow<SleepTimerState>(SleepTimerState.Off)
    val state: StateFlow<SleepTimerState> = _state.asStateFlow()

    private val _reminder = MutableStateFlow<SleepTimerReminder?>(null)
    val reminder: StateFlow<SleepTimerReminder?> = _reminder.asStateFlow()

    private var job: Job? = null
    private var endMonitorJob: Job? = null
    private var restoreJob: Job? = null
    private var endListener: Player.Listener? = null
    private var listenedPlayer: Player? = null
    private var videoPlayer: Player? = null

    private var savedVideoVolume: Float? = null
    private var savedControllerVolume: Float? = null

    /** Binds the active foreground video player so sleep timer works without MediaSession. */
    fun attachVideoPlayer(player: Player?) {
        videoPlayer = player
    }

    private fun targetPlayer(): Player? = videoPlayer ?: connection.controller.value

    fun startMinutes(minutes: Int) {
        cancel()
        val total = minutes.coerceIn(1, MAX_MINUTES) * 60_000L
        val endAt = SystemClock.elapsedRealtime() + total
        _state.value = SleepTimerState.Counting(total, total)
        job = scope.launch {
            while (true) {
                val remaining = endAt - SystemClock.elapsedRealtime()
                if (remaining <= 0L) break
                _state.value = SleepTimerState.Counting(remaining, total)

                if (remaining <= FADE_WINDOW_MS) {
                    val window = minOf(FADE_WINDOW_MS, total).coerceAtLeast(1_000L)
                    applyFadeVolume((remaining.toFloat() / window.toFloat()).coerceIn(0f, 1f))
                }

                if (remaining <= SleepTimerReminder.REMINDER_WINDOW_MS) {
                    val clamped = remaining.coerceAtLeast(1L)
                    val secs = ceil(clamped / 1000.0).toInt().coerceIn(1, 5)
                    _reminder.value = SleepTimerReminder(
                        remainingMs = clamped,
                        remainingSeconds = secs,
                        isEndOfItem = false,
                    )
                    delay(minOf(65L, remaining))
                } else {
                    _reminder.value = null
                    val nextDelay = if (remaining <= FADE_WINDOW_MS) {
                        minOf(65L, remaining - SleepTimerReminder.REMINDER_WINDOW_MS)
                    } else {
                        minOf(1_000L, remaining - FADE_WINDOW_MS)
                    }
                    delay(nextDelay.coerceAtLeast(16L))
                }
            }
            finish()
        }
    }

    /** Pauses when the current video or song finishes (also when it would repeat). */
    fun startEndOfItem() {
        val player = targetPlayer() ?: return
        cancel()
        val listener = object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                ) {
                    finish()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) finish()
            }
        }
        player.addListener(listener)
        endListener = listener
        listenedPlayer = player
        _state.value = SleepTimerState.EndOfItem

        endMonitorJob = scope.launch {
            while (true) {
                val p = listenedPlayer ?: break
                val duration = p.duration
                val position = p.currentPosition
                if (p.isPlaying && duration != C.TIME_UNSET && duration > 0L && posValid(position)) {
                    val speed = p.playbackParameters.speed.coerceAtLeast(0.1f)
                    val remaining = ((duration - position) / speed).toLong()
                    if (remaining in 1L..END_FADE_WINDOW_MS) {
                        applyFadeVolume((remaining.toFloat() / END_FADE_WINDOW_MS.toFloat()).coerceIn(0f, 1f))
                    } else {
                        restoreVolumes()
                    }
                    if (remaining in 1L..SleepTimerReminder.REMINDER_WINDOW_MS) {
                        val secs = ceil(remaining / 1000.0).toInt().coerceIn(1, 5)
                        _reminder.value = SleepTimerReminder(
                            remainingMs = remaining,
                            remainingSeconds = secs,
                            isEndOfItem = true,
                        )
                    } else {
                        _reminder.value = null
                    }
                } else {
                    _reminder.value = null
                }
                delay(80L)
            }
        }
    }

    private fun posValid(position: Long): Boolean = position >= 0L

    private fun applyFadeVolume(linearFraction: Float) {
        restoreJob?.cancel()
        // Smooth ease-out curve down to whisper-quiet before pause
        val gain = (linearFraction * linearFraction).coerceIn(0.02f, 1f)
        videoPlayer?.let { vp ->
            if (savedVideoVolume == null) savedVideoVolume = vp.volume
            val base = savedVideoVolume ?: 1f
            vp.volume = (base * gain).coerceIn(0f, 1f)
        }
        connection.controller.value?.let { cp ->
            if (savedControllerVolume == null) savedControllerVolume = cp.volume
            val base = savedControllerVolume ?: 1f
            cp.volume = (base * gain).coerceIn(0f, 1f)
        }
    }

    private fun restoreVolumes() {
        savedVideoVolume?.let { vol ->
            videoPlayer?.volume = vol
            savedVideoVolume = null
        }
        savedControllerVolume?.let { vol ->
            connection.controller.value?.volume = vol
            savedControllerVolume = null
        }
    }

    fun cancel() {
        restoreJob?.cancel()
        restoreJob = null
        job?.cancel()
        job = null
        endMonitorJob?.cancel()
        endMonitorJob = null
        endListener?.let { listenedPlayer?.removeListener(it) }
        endListener = null
        listenedPlayer = null
        _reminder.value = null
        _state.value = SleepTimerState.Off
        restoreVolumes()
    }

    private fun finish() {
        val vPlayer = videoPlayer
        val cPlayer = connection.controller.value
        val vRestore = savedVideoVolume
        val cRestore = savedControllerVolume
        savedVideoVolume = null
        savedControllerVolume = null

        job?.cancel()
        job = null
        endMonitorJob?.cancel()
        endMonitorJob = null
        endListener?.let { listenedPlayer?.removeListener(it) }
        endListener = null
        listenedPlayer = null
        _reminder.value = null
        _state.value = SleepTimerState.Off

        vPlayer?.pause()
        cPlayer?.pause()

        if (vRestore != null || cRestore != null) {
            restoreJob?.cancel()
            restoreJob = scope.launch {
                delay(180L)
                vRestore?.let { vPlayer?.volume = it }
                cRestore?.let { cPlayer?.volume = it }
            }
        }
    }
}