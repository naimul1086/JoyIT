package com.example.joyit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import com.example.joyit.core.designsystem.glass.LiquidGlassMiniPlayer
import com.example.joyit.core.designsystem.neumorph.NeumorphMiniPlayer
import com.example.joyit.core.designsystem.nothing.NothingMiniPlayer
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

@Composable
fun GlassMiniPlayer(
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    canSkipNext: Boolean,
    progress: Float,
    onClick: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onPrevious: (() -> Unit)? = null,
    canSkipPrevious: Boolean = true,
    backdropLayer: GraphicsLayer? = null,
    backdropOriginInRoot: Offset = Offset.Zero,
    artwork: @Composable () -> Unit,
) {
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassMiniPlayer(
            title = title,
            subtitle = subtitle,
            isPlaying = isPlaying,
            canSkipNext = canSkipNext,
            progress = progress,
            onClick = onClick,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onClose = onClose,
            modifier = modifier,
            onPrevious = onPrevious,
            canSkipPrevious = canSkipPrevious,
            backdropLayer = backdropLayer,
            backdropOriginInRoot = backdropOriginInRoot,
            artwork = artwork,
        )
        JoyUiStyle.NEUMORPH -> NeumorphMiniPlayer(
            title = title,
            subtitle = subtitle,
            isPlaying = isPlaying,
            canSkipNext = canSkipNext,
            progress = progress,
            onClick = onClick,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onClose = onClose,
            modifier = modifier,
            onPrevious = onPrevious,
            canSkipPrevious = canSkipPrevious,
            artwork = artwork,
        )
        JoyUiStyle.NOTHING -> NothingMiniPlayer(
            title = title,
            subtitle = subtitle,
            isPlaying = isPlaying,
            canSkipNext = canSkipNext,
            progress = progress,
            onClick = onClick,
            onPlayPause = onPlayPause,
            onNext = onNext,
            onClose = onClose,
            modifier = modifier,
            onPrevious = onPrevious,
            canSkipPrevious = canSkipPrevious,
            artwork = artwork,
        )
    }
}