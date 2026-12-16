package com.example.joyit.feature.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.AudioArtworkImage
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassToolbar
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.audio.components.SongRow
import com.example.joyit.feature.files.ProvideSelectAll
import com.example.joyit.service.playback.MediaIds

@Composable
fun AlbumDetailScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: AlbumDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // "Select all" in the selection bar picks the songs of this album.
    ProvideSelectAll { state.songs.map { it.toTarget() } }
    val colors = JoyTheme.colors
    val h = JoyDimensions.ScreenHorizontal
    val gate = rememberNotificationGate()

    Column(modifier = Modifier.fillMaxSize()) {
        GlassToolbar(
            title = state.name.ifBlank { "Album" },
            leading = {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
            },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = h),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        val first = state.songs.firstOrNull()
                        if (first != null) {
                            val coverFallbacks = remember(state.songs) {
                                state.songs.drop(1).take(40).map { it.uri to it.albumArtUri }
                            }
                            AudioArtworkImage(
                                audioUri = first.uri,
                                albumArtUri = first.albumArtUri,
                                fallbacks = coverFallbacks,
                                sizePx = 512,
                                styledFallback = true,
                                modifier = Modifier.size(120.dp),
                                shape = RoundedCornerShape(12.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = state.name,
                                style = JoyTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = state.artist,
                                style = JoyTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${state.songs.size} songs · ${formatDuration(state.totalDurationMs)}",
                                style = JoyTheme.typography.bodySmall,
                                color = colors.textTertiary,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton(
                            text = "Play",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = { gate { viewModel.playAll(shuffle = false) } },
                            modifier = Modifier.weight(1f),
                        )
                        GlassButton(
                            text = "Shuffle",
                            icon = Icons.Rounded.Shuffle,
                            onClick = { gate { viewModel.playAll(shuffle = true) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            items(state.songs, key = { "a${it.id}" }) { song ->
                SongRow(
                    song = song,
                    isCurrent = state.currentMediaId == MediaIds.audio(song.id),
                    isPlaying = state.isPlaying,
                    onClick = { gate { viewModel.play(song) } },
                )
            }
        }
    }
}