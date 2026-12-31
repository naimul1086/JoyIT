package com.example.joyit.feature.playlists

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items as lazyRowItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.JoyButtonSize
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.feature.home.components.VideoRow
import com.example.joyit.feature.home.fullSpan

fun LazyGridScope.smartVideoPlaylistsShelf(
    smartPlaylists: List<SmartVideoPlaylist>,
    horizontal: Dp,
    onOpenSmart: (SmartVideoPlaylistKind) -> Unit,
) {
    if (smartPlaylists.isEmpty()) return
    fullSpan("smart_video_playlists_shelf") {
        SmartVideoPlaylistsRow(
            smartPlaylists = smartPlaylists,
            horizontal = horizontal,
            onOpenSmart = onOpenSmart,
        )
    }
}

@Composable
private fun SmartVideoPlaylistsRow(
    smartPlaylists: List<SmartVideoPlaylist>,
    horizontal: Dp,
    onOpenSmart: (SmartVideoPlaylistKind) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "SMART COLLECTIONS",
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
            ),
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = horizontal),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = horizontal, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            lazyRowItems(smartPlaylists, key = { it.kind.name }) { item ->
                val cardShape = RoundedCornerShape(16.dp)
                val icon = when (item.kind) {
                    SmartVideoPlaylistKind.MOST_WATCHED -> Icons.Rounded.AutoGraph
                    SmartVideoPlaylistKind.RECENTLY_ADDED -> Icons.Rounded.AutoAwesome
                    SmartVideoPlaylistKind.HD_4K -> Icons.Rounded.HighQuality
                    SmartVideoPlaylistKind.UNWATCHED -> Icons.Rounded.Movie
                }
                val cardMod = when {
                    isNothing -> Modifier
                        .clip(cardShape)
                        .background(colors.nothingSurface)
                        .border(1.dp, colors.nothingBorder, cardShape)
                    isNeumorph -> Modifier
                        .neumorphicShadow(
                            shape = cardShape,
                            surfaceColor = colors.neuSurface,
                            offset = 3.5.dp,
                            blur = 8.dp,
                            cornerRadius = 16.dp,
                        )
                        .clip(cardShape)
                    else -> Modifier
                        .clip(cardShape)
                        .background(colors.glassPrimary)
                        .border(0.75.dp, colors.glassBorder, cardShape)
                }

                Column(
                    modifier = Modifier
                        .width(154.dp)
                        .then(cardMod)
                        .glassClickable { onOpenSmart(item.kind) }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = "${item.videos.size}",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = accent,
                        )
                    }
                    Text(
                        text = item.kind.title,
                        style = JoyTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.kind.subtitle,
                        style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** One opened Smart Video Playlist: back, Play / Shuffle, then its videos. */
fun LazyGridScope.smartVideoPlaylistDetailTab(
    smart: SmartVideoPlaylist,
    horizontal: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlay: (VideoItem) -> Unit,
) {
    fullSpan("svpld_header") {
        Column(
            modifier = Modifier.padding(horizontal = horizontal),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 38.dp,
                    iconSize = 19.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = smart.kind.title,
                        style = JoyTheme.typography.titleLarge,
                        color = JoyTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (smart.videos.size == 1) "1 video" else "${smart.videos.size} videos",
                        style = JoyTheme.typography.bodySmall,
                        color = JoyTheme.colors.textSecondary,
                    )
                }
            }
            if (smart.videos.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        text = "Play",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onPlayAll,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Shuffle",
                        icon = Icons.Rounded.Shuffle,
                        onClick = onShuffle,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    if (smart.videos.isEmpty()) {
        fullSpan("svpld_none") {
            Text(
                text = "No matching videos for this smart collection yet.",
                style = JoyTheme.typography.bodyMedium,
                color = JoyTheme.colors.textSecondary,
                modifier = Modifier.padding(horizontal = horizontal),
            )
        }
    }
    itemsIndexed(
        items = smart.videos,
        key = { _, video -> "svplv${video.id}" },
        span = { _, _ -> GridItemSpan(maxLineSpan) },
    ) { _, video ->
        VideoRow(
            video = video,
            onClick = { onPlay(video) },
            modifier = Modifier.padding(horizontal = horizontal),
        )
    }
}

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
                    size = 38.dp,
                    iconSize = 19.dp,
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
                    GlassButton(
                        text = "Play",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onPlayAll,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Shuffle",
                        icon = Icons.Rounded.Shuffle,
                        onClick = onShuffle,
                        size = JoyButtonSize.STANDARD,
                        modifier = Modifier.weight(1f),
                    )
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