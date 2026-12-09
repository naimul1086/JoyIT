package com.example.joyit.service.playback

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CancellationException
import java.util.concurrent.ExecutionException
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "JoyPlayback"

/** The app's single connection to [PlaybackService]. Call [connect] from the main thread. */
@Singleton
class PlaybackConnection @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _controller = MutableStateFlow<MediaController?>(null)

    /** null until connected (and again after the service disconnects). */
    val controller: StateFlow<MediaController?> = _controller.asStateFlow()

    private var pending: ListenableFuture<MediaController>? = null

    fun connect() {
        if (_controller.value != null || pending != null) return

        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    Log.w(TAG, "Disconnected from the playback service")
                    _controller.value = null
                    pending = null
                }
            })
            .buildAsync()
        pending = future

        future.addListener(
            {
                try {
                    _controller.value = future.get()
                } catch (e: ExecutionException) {
                    Log.e(TAG, "Could not connect to the playback service", e)
                    pending = null
                } catch (e: CancellationException) {
                    Log.w(TAG, "Connection to the playback service was cancelled", e)
                    pending = null
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }
}