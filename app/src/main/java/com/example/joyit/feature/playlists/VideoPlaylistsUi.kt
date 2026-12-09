package com.example.joyit.feature.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.feature.home.components.VideoRow
import com.example.joyit.feature.home.fullSpan

/** One opened video playlist: back, Play / Shuffle, then its videos. */
fun LazyGridScope.videoPlaylistDetailTab(
    detail: VideoPlaylistDetail,
    horizontal: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlay: (VideoItem) -> Unit,
) {
    fullSpan("vpld_header") {
        Column(
            modifier = Modifier.padding(horizontal = horizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.playlist.name,
                        style = JoyTheme.typography.titleLarge,
                        color = JoyTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (detail.videos.size == 1) "1 video" else "${detail.videos.size} videos",
                        style = JoyTheme.typography.bodySmall,
                        color = JoyTheme.colors.textSecondary,
                    )
                }
            }
            if (detail.videos.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(text = "Play", icon = Icons.Rounded.PlayArrow, onClick = onPlayAll)
                    GlassButton(text = "Shuffle", icon = Icons.Rounded.Shuffle, onClick = onShuffle)
                }
            }
        }
    }
    if (detail.videos.isEmpty()) {
        fullSpan("vpld_none") {
            Text(
                text = "This playlist is empty. Use the three-dot menu on a video and choose Add to playlist.",
                style = JoyTheme.typography.bodyMedium,
                color = JoyTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = horizontal),
            )
        }
    }
    itemsIndexed(
        items = detail.videos,
        key = { _, video -> "plv${video.id}" },
        span = { _, _ -> GridItemSpan(maxLineSpan) },
    ) { _, video ->
        VideoRow(
            video = video,
            onClick = { onPlay(video) },
            modifier = Modifier.padding(horizontal = horizontal),
        )
    }
}