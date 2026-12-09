package com.example.joyit.service.playback

import androidx.media3.common.Player

/**
 * With Repeat One the stock player reports "next" as "the same item again".
 * These helpers describe what the buttons really do (see JoyPlayer in PlaybackService).
 */
fun Player.canSkipNext(): Boolean =
    if (repeatMode == Player.REPEAT_MODE_ONE) currentMediaItemIndex < mediaItemCount - 1 else hasNextMediaItem()

fun Player.canSkipPrevious(): Boolean =
    if (repeatMode == Player.REPEAT_MODE_ONE) currentMediaItemIndex > 0 else hasPreviousMediaItem()