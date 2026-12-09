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

/** Pauses playback after a set time, or when the current item ends, with a 5-second warning before stopping. */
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
    private var endListener: Player.Listener? = null
    private var listenedPlayer: Player? = null
    private var videoPlayer: Player? = null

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

                if (remaining <= SleepTimerReminder.REMINDER_WINDOW_MS) {
                    val clamped = remaining.coerceAtLeast(1L)
                    val secs = ceil(clamped / 1000.0).toInt().coerceIn(1, 5)
                    _reminder.value = SleepTimerReminder(
                        remainingMs = clamped,
                        remainingSeconds = secs,
                        isEndOfItem = false,
                    )
                    delay(minOf(80L, remaining))
                } else {
                    _reminder.value = null
                    val untilReminder = remaining - SleepTimerReminder.REMINDER_WINDOW_MS
                    delay(minOf(1_000L, untilReminder))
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
                delay(120L)
            }
        }
    }

    private fun posValid(position: Long): Boolean = position >= 0L

    fun cancel() {
        job?.cancel()
        job = null
        endMonitorJob?.cancel()
        endMonitorJob = null
        endListener?.let { listenedPlayer?.removeListener(it) }
        endListener = null
        listenedPlayer = null
        _reminder.value = null
        _state.value = SleepTimerState.Off
    }

    private fun finish() {
        val vPlayer = videoPlayer
        val cPlayer = connection.controller.value
        cancel()
        vPlayer?.pause()
        cPlayer?.pause()
    }
}