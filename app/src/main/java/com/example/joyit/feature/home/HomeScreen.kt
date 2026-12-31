package com.example.joyit.feature.home

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.components.JoyButtonSize
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.permission.MediaPermissions
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.files.LocalMediaActions
import com.example.joyit.feature.files.ProvideSelectAll
import com.example.joyit.feature.home.components.ContinueHeader
import com.example.joyit.feature.home.components.HomeFilterStrip
import com.example.joyit.feature.home.components.HomeOverviewStrip
import com.example.joyit.feature.home.components.HomeSkeleton
import com.example.joyit.feature.home.components.LibraryHeader
import com.example.joyit.feature.home.components.MonthHeader
import com.example.joyit.feature.home.components.SectionTitle
import com.example.joyit.feature.home.components.VideoCarouselCard
import com.example.joyit.feature.home.components.VideoGridCard
import com.example.joyit.feature.home.components.VideoRow
import com.example.joyit.service.playback.VideoQueueViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    searchQuery: String,
    onOpenVideo: (Long) -> Unit,
    onOpenAlbums: (() -> Unit)? = null,
    onOpenAudio: (() -> Unit)? = null,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val search by viewModel.searchState.collectAsStateWithLifecycle()
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val context = LocalContext.current
    val h = JoyDimensions.ScreenHorizontal
    val actions = LocalMediaActions.current
    val scope = rememberCoroutineScope()

    val queueHolder = hiltViewModel<VideoQueueViewModel>().queue
    val openFrom: (List<Long>, Long) -> Unit = { ids, id ->
        queueHolder.set(ids)
        onOpenVideo(id)
    }
    val shownIds = remember(state.sections) {
        state.sections.flatMap { s -> s.videos.map { v -> v.id } }
    }

    val searching = searchQuery.isNotBlank()

    // "Select all" in the selection bar picks the videos that are currently visible on screen.
    ProvideSelectAll {
        val shown = if (searching) search.results else state.sections.flatMap { it.videos }
        shown.map { it.toTarget() }
    }

    // The text itself lives in JoyApp; the ViewModel only receives it for filtering.
    LaunchedEffect(searchQuery) { viewModel.onQueryChange(searchQuery) }

    val gridState = rememberLazyGridState()
    // Entering or leaving search always starts from the top.
    LaunchedEffect(searching) { gridState.scrollToItem(0) }

    // Items above the "All Videos" header: optional partial-access notice, overview strip, optional Continue Watching.
    val showPartial = state.access.videoPartial && !state.access.videoGranted
    val hasMedia = state.videoCount > 0 || state.audioCount > 0
    val headerIndex = (if (showPartial) 1 else 0) +
            (if (hasMedia) 1 else 0) +
            (if (state.continueWatching.isNotEmpty()) 1 else 0)

    // If the user changes sort, layout, or filter while scrolled down, bring the controls back to the top.
    LaunchedEffect(state.sort, state.ascending, state.isGrid, state.activeFilter) {
        if (gridState.firstVisibleItemIndex > headerIndex) {
            gridState.scrollToItem(headerIndex)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onPermissionResult() }

    val badgeCircleModifier = when {
        isNothing -> Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, CircleShape)

        isNeumorph -> Modifier
            .size(42.dp)
            .neumorphicShadow(
                shape = CircleShape,
                surfaceColor = colors.neuSurface,
                elevation = 5.dp,
                offset = 3.dp,
                isCircle = true,
            )
            .clip(CircleShape)
            .background(colors.neuSurface)

        else -> Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(colors.iconGlassFill)
            .border(0.75.dp, colors.iconGlassBorder, CircleShape)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding()),
        contentPadding = PaddingValues(
            top = 10.dp,
            bottom = contentPadding.calculateBottomPadding() + JoyDimensions.SpaceStandard,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            state.isLoading -> {
                fullSpan("skeleton") { HomeSkeleton() }
            }

            !state.access.canReadAnything -> {
                fullSpan("permission") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = badgeCircleModifier,
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VideoLibrary,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Text(
                                    text = "Allow media access",
                                    style = JoyTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                )
                            }
                            Text(
                                text = "JoyIT needs permission to find the videos and music on your device.",
                                style = JoyTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassButton(
                                    text = "Allow access",
                                    onClick = { permissionLauncher.launch(MediaPermissions.required()) },
                                )
                                GlassButton(
                                    text = "Settings",
                                    onClick = {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null),
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            searching -> {
                // Show results only once they belong to the current text (avoids a flash of "no results").
                if (search.query == searchQuery.trim()) {
                    val resultCount = search.results.size
                    fullSpan("search_title") {
                        SectionTitle(if (resultCount == 1) "1 result" else "$resultCount results")
                    }
                    if (search.results.isEmpty()) {
                        fullSpan("search_empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                                Text(
                                    text = "No videos match \"${searchQuery.trim()}\".",
                                    style = JoyTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    } else {
                        videoCells(
                            videos = search.results,
                            keyPrefix = "s",
                            grid = state.isGrid,
                            onClick = { openFrom(search.results.map { v -> v.id }, it.id) },
                        )
                    }
                }
            }

            !hasMedia -> {
                fullSpan("empty") {
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "No media found",
                                style = JoyTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Videos and music stored on this device will appear here.",
                                style = JoyTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                            if (showPartial) {
                                GlassButton(
                                    text = "Allow full access",
                                    onClick = { permissionLauncher.launch(MediaPermissions.required()) },
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                if (showPartial) {
                    fullSpan("partial") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Only selected videos are visible.",
                                    style = JoyTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                GlassButton(
                                    text = "Allow all",
                                    onClick = { permissionLauncher.launch(MediaPermissions.required()) },
                                )
                            }
                        }
                    }
                }

                fullSpan("overview") {
                    HomeOverviewStrip(
                        videoCount = state.videoCount,
                        folderCount = state.folderCount,
                        audioCount = state.audioCount,
                        onVideosClick = {
                            if (state.activeFilter != HomeFilter.All) {
                                viewModel.onFilterSelected(HomeFilter.All)
                            }
                            scope.launch { gridState.animateScrollToItem(headerIndex) }
                        },
                        onFoldersClick = onOpenAlbums,
                        onAudioClick = onOpenAudio,
                        totalDurationMs = state.totalDurationMs,
                    )
                }

                if (state.continueWatching.isNotEmpty()) {
                    val continueIds = state.continueWatching.map { it.video.id }

                    fullSpan("continue") {
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ContinueHeader(
                                count = state.continueWatching.size,
                                onClear = {
                                    actions.confirm(
                                        title = "Clear Continue Watching?",
                                        message = "This only clears the list. Your videos are not deleted.",
                                        confirmText = "Clear",
                                    ) { viewModel.clearContinue() }
                                },
                            )
                            CarouselRow(firstKey = state.continueWatching.first().video.id) {
                                items(state.continueWatching, key = { it.video.id }) { entry ->
                                    VideoCarouselCard(
                                        video = entry.video,
                                        progress = entry.progress,
                                        positionMs = entry.positionMs,
                                        onClick = { openFrom(continueIds, entry.video.id) },
                                        onRemove = { viewModel.removeFromContinue(entry.video.id) },
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }

                if (state.videoCount > 0) {
                    val libraryTitle = when (val filter = state.activeFilter) {
                        HomeFilter.All -> "All Videos (${state.videoCount})"
                        HomeFilter.Recent -> "Recent (${state.filteredVideoCount})"
                        HomeFilter.HighDef -> "HD+ (${state.filteredVideoCount})"
                        HomeFilter.Favorites -> "Favorites (${state.filteredVideoCount})"
                        HomeFilter.Unplayed -> "Unplayed (${state.filteredVideoCount})"
                        is HomeFilter.Folder -> "${filter.name} (${state.filteredVideoCount})"
                    }
                    val folderChips = if (state.quickFolders.size > 1) {
                        state.quickFolders
                    } else {
                        emptyList()
                    }
                    val showFilters = state.videoCount >= 4 &&
                            (state.hasRecent || state.hasHighDef || state.hasFavorites || state.hasUnplayed || folderChips.isNotEmpty())

                    fullSpan("library_header") {
                        LibraryHeader(
                            count = state.filteredVideoCount,
                            title = libraryTitle,
                            sort = state.sort,
                            ascending = state.ascending,
                            isGrid = state.isGrid,
                            onSortSelected = viewModel::onSortSelected,
                            onToggleLayout = viewModel::onToggleLayout,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    if (showFilters) {
                        fullSpan("filters") {
                            HomeFilterStrip(
                                activeFilter = state.activeFilter,
                                hasRecent = state.hasRecent,
                                hasHighDef = state.hasHighDef,
                                quickFolders = folderChips,
                                onSelect = viewModel::onFilterSelected,
                                hasFavorites = state.hasFavorites,
                                hasUnplayed = state.hasUnplayed,
                            )
                        }
                    }

                    if (state.sections.isEmpty() && state.activeFilter != HomeFilter.All) {
                        fullSpan("filter_empty") {
                            GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "No videos match this filter.",
                                        style = JoyTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    GlassButton(
                                        text = "Show all",
                                        onClick = { viewModel.onFilterSelected(HomeFilter.All) },
                                        size = JoyButtonSize.COMPACT,
                                    )
                                }
                            }
                        }
                    } else {
                        state.sections.forEach { section ->
                            val title = section.title
                            if (title != null) {
                                fullSpan("header_${section.key}") {
                                    MonthHeader(title = title, count = section.videos.size)
                                }
                            }
                            videoCells(
                                videos = section.videos,
                                keyPrefix = "a",
                                grid = state.isGrid,
                                onClick = { openFrom(shownIds, it.id) },
                            )
                        }
                    }
                } else {
                    fullSpan("audio_only") {
                        GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = h)) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = badgeCircleModifier,
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LibraryMusic,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    }
                                    Text(
                                        text = "No videos found",
                                        style = JoyTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                    )
                                }
                                Text(
                                    text = "You have ${state.audioCount} audio " +
                                            "${if (state.audioCount == 1) "track" else "tracks"} ready to play.",
                                    style = JoyTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                                if (onOpenAudio != null) {
                                    GlassButton(
                                        text = "Open Audio",
                                        onClick = onOpenAudio,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** An item that spans both grid columns (headers, carousels, cards). */
fun LazyGridScope.fullSpan(
    key: Any,
    content: @Composable LazyGridItemScope.() -> Unit,
) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }, content = content)
}

/**
 * Videos as two-column cards (grid) or full-width rows (list).
 * Every header before them spans the full width, so each group starts on a fresh row and
 * `index % 2` is the correct column.
 */
fun LazyGridScope.videoCells(
    videos: List<VideoItem>,
    keyPrefix: String,
    grid: Boolean,
    onClick: (VideoItem) -> Unit,
) {
    val h = JoyDimensions.ScreenHorizontal
    itemsIndexed(
        items = videos,
        key = { _, video -> "$keyPrefix${video.id}" },
        span = { _, _ -> if (grid) GridItemSpan(1) else GridItemSpan(maxLineSpan) },
    ) { index, video ->
        if (grid) {
            val left = index % 2 == 0
            VideoGridCard(
                video = video,
                onClick = { onClick(video) },
                modifier = Modifier.padding(
                    start = if (left) h else 5.dp,
                    end = if (left) 5.dp else h,
                ),
            )
        } else {
            VideoRow(
                video = video,
                onClick = { onClick(video) },
                modifier = Modifier.padding(horizontal = h),
            )
        }
    }
}

/**
 * Horizontal row that glides back to the start whenever its first item changes
 * (for example when a video moves to the front of Continue Watching).
 */
@Composable
private fun CarouselRow(
    firstKey: Any?,
    content: LazyListScope.() -> Unit,
) {
    val rowState = rememberLazyListState()
    LaunchedEffect(firstKey) { rowState.animateScrollToItem(0) }
    LazyRow(
        state = rowState,
        contentPadding = PaddingValues(horizontal = JoyDimensions.ScreenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}