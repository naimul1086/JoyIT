package com.example.joyit.service.playback

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import javax.inject.Singleton

data class ExternalVideoPayload(
    val uri: String,
    val title: String,
    val mimeType: String = "",
)

/** The list (or external URI) a video was opened from. The player reads it once, then forgets it. */
@Singleton
class VideoQueue @Inject constructor() {
    @Volatile
    private var pending: List<Long>? = null

    @Volatile
    private var pendingExternal: ExternalVideoPayload? = null

    fun set(ids: List<Long>) {
        pendingExternal = null
        pending = ids
    }

    fun take(): List<Long>? = pending.also { pending = null }

    fun setExternal(payload: ExternalVideoPayload) {
        pending = null
        pendingExternal = payload
    }

    fun takeExternal(): ExternalVideoPayload? = pendingExternal.also { pendingExternal = null }
}

/** Gives screens access to [VideoQueue]. */
@HiltViewModel
class VideoQueueViewModel @Inject constructor(
    val queue: VideoQueue,
) : ViewModel()