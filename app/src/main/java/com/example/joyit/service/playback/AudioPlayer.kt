package com.example.joyit.service.playback

import com.example.joyit.domain.model.AudioItem
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioPlayer @Inject constructor(
    private val connection: PlaybackConnection,
    private val navigator: PlayerNavigator,
) {
    /**
     * Plays [queue] from [startIndex] in the shared queue and opens the full-screen player.
     * If that song is already the current one it simply keeps playing.
     * [shuffle] true or false also sets the shuffle mode.
     */
    suspend fun play(queue: List<AudioItem>, startIndex: Int, shuffle: Boolean? = null) {
        if (queue.isEmpty()) return
        connection.connect()
        val controller = connection.controller.filterNotNull().first()
        val index = startIndex.coerceIn(0, queue.lastIndex)
        val target = MediaIds.audio(queue[index].id)

        if (shuffle == null && controller.currentMediaItem?.mediaId == target) {
            controller.play()
        } else {
            controller.setMediaItems(queue.map { it.toMediaItem() }, index, 0L)
            if (shuffle != null) controller.shuffleModeEnabled = shuffle
            controller.prepare()
            controller.play()
        }
        navigator.requestOpenPlayer()
    }
}