package com.example.joyit.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.joyit.core.designsystem.components.AudioArtworkImage
import com.example.joyit.core.designsystem.components.GlassMiniPlayer
import com.example.joyit.core.designsystem.components.MediaThumbnail
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.player.components.rememberProgressSnapshot
import com.example.joyit.service.playback.NowPlaying
import com.example.joyit.service.playback.PlaybackConnection
import com.example.joyit.service.playback.PlaybackObserver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class MiniPlayerViewModel @Inject constructor(
    observer: PlaybackObserver,
    connection: PlaybackConnection,
) : ViewModel() {

    val nowPlaying: StateFlow<NowPlaying?> = observer.nowPlaying
    val player: StateFlow<Player?> = connection.controller

    init {
        observer.start()
    }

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

    fun previous() {
        player.value?.seekToPreviousMediaItem()
    }

    fun next() {
        player.value?.seekToNextMediaItem()
    }

    fun stop() {
        player.value?.let {
            it.stop()
            it.clearMediaItems()
        }
    }
}

@Composable
fun MiniPlayerHost(
    onOpen: (NowPlaying) -> Unit,
    modifier: Modifier = Modifier,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    viewModel: MiniPlayerViewModel = hiltViewModel(),
) {
    val nowPlaying by viewModel.nowPlaying.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val isNeu = JoyTheme.colors.isNeumorph

    val current = nowPlaying
    var last by remember { mutableStateOf<NowPlaying?>(null) }
    LaunchedEffect(current) {
        if (current != null) last = current
    }
    val shown = current ?: last

    AnimatedVisibility(
        visible = current != null,
        modifier = modifier,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        if (shown != null) {
            val snapshot by rememberProgressSnapshot(player, shown.isPlaying)
            GlassMiniPlayer(
                title = shown.title,
                subtitle = shown.subtitle,
                isPlaying = shown.wantsPlayback,
                canSkipPrevious = true,
                canSkipNext = shown.canSkipNext,
                progress = snapshot.progress,
                onClick = { onOpen(shown) },
                onPlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onClose = viewModel::stop,
                backdropLayer = backdropLayer,
                backdropOriginInRoot = backdropOriginInRoot,
                modifier = Modifier.padding(bottom = if (isNeu) 2.dp else 10.dp),
                artwork = {
                    if (shown.isVideo) {
                        MediaThumbnail(model = shown.uri, modifier = Modifier.padding(0.dp))
                    } else {
                        AudioArtworkImage(audioUri = shown.uri)
                    }
                },
            )
        }
    }
}