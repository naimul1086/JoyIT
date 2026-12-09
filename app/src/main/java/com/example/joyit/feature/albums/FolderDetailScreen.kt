package com.example.joyit.feature.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassToolbar
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.files.ProvideSelectAll
import com.example.joyit.feature.home.components.HomeSkeleton
import com.example.joyit.feature.home.components.LibraryHeader
import com.example.joyit.feature.home.components.MonthHeader
import com.example.joyit.feature.home.fullSpan
import com.example.joyit.feature.home.videoCells
import com.example.joyit.service.playback.VideoQueueViewModel

@Composable
fun FolderDetailScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenVideo: (Long) -> Unit,
    viewModel: FolderDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // "Select all" in the selection bar picks the videos of this folder.
    ProvideSelectAll { state.sections.flatMap { it.videos }.map { it.toTarget() } }
    val colors = JoyTheme.colors
    val h = JoyDimensions.ScreenHorizontal
    val queueHolder = hiltViewModel<VideoQueueViewModel>().queue
    val folderIds = remember(state.sections) { state.sections.flatMap { s -> s.videos.map { v -> v.id } } }

    Column(modifier = Modifier.fillMaxSize()) {
        GlassToolbar(
            title = state.folderName.ifBlank { "Folder" },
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

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                top = 8.dp,
                bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when {
                state.isLoading -> {
                    fullSpan("skeleton") { HomeSkeleton() }
                }

                state.videoCount == 0 -> {
                    fullSpan("empty") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                            Text("This folder is empty", style = JoyTheme.typography.titleLarge, color = colors.textPrimary)
                            Text(
                                "The videos in it were moved or deleted.",
                                style = JoyTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                            )
                            GlassButton(text = "Back to albums", onClick = onBack)
                        }
                    }
                }

                else -> {
                    fullSpan("controls") {
                        LibraryHeader(
                            count = state.videoCount,
                            title = "${state.videoCount} videos · ${formatDuration(state.totalDurationMs)}",
                            sort = state.sort,
                            ascending = state.ascending,
                            isGrid = state.isGrid,
                            onSortSelected = viewModel::onSortSelected,
                            onToggleLayout = viewModel::onToggleLayout,
                        )
                    }
                    state.sections.forEach { section ->
                        val title = section.title
                        if (title != null) {
                            fullSpan("header_${section.key}") {
                                MonthHeader(title = title, count = section.videos.size)
                            }
                        }
                        videoCells(
                            videos = section.videos,
                            keyPrefix = "v",
                            grid = state.isGrid,
                            onClick = {
                                queueHolder.set(folderIds)
                                onOpenVideo(it.id)
                            },
                        )
                    }
                }
            }
        }
    }
}