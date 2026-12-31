package com.example.joyit.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.permission.MediaAccessState
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.core.util.formatResolutionBadge
import com.example.joyit.core.util.smartSearchFilter
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.model.VideoSection
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.domain.model.buildVideoSections
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.PreferencesRepository
import com.example.joyit.domain.repository.UserDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

private const val RECENT_WINDOW_SEC = 7L * 24L * 60L * 60L
private const val MAX_QUICK_FOLDERS = 5

data class ContinueEntry(
    val video: VideoItem,
    val progress: Float,
    val positionMs: Long = 0L,
)

data class QuickFolder(
    val bucketId: Long,
    val name: String,
    val count: Int,
)

sealed interface HomeFilter {
    data object All : HomeFilter
    data object Recent : HomeFilter
    data object HighDef : HomeFilter
    data object Favorites : HomeFilter
    data object Unplayed : HomeFilter
    data class Folder(val bucketId: Long, val name: String) : HomeFilter
}

private data class VideoSignals(
    val favoriteIds: Set<Long>,
    val playedIds: Set<Long>,
)

/** Home sections only. The search text is NOT part of this state, so typing never rebuilds these lists. */
data class HomeUiState(
    val isLoading: Boolean = true,
    val access: MediaAccessState = MediaAccessState(
        videoGranted = false,
        audioGranted = false,
        videoPartial = false,
    ),
    val audioCount: Int = 0,
    val folderCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val continueWatching: List<ContinueEntry> = emptyList(),
    val videoCount: Int = 0,
    val filteredVideoCount: Int = 0,
    val activeFilter: HomeFilter = HomeFilter.All,
    val hasRecent: Boolean = false,
    val hasHighDef: Boolean = false,
    val hasFavorites: Boolean = false,
    val hasUnplayed: Boolean = false,
    val quickFolders: List<QuickFolder> = emptyList(),
    val sections: List<VideoSection> = emptyList(),
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val isGrid: Boolean = true,
)

/** [query] is the text these [results] were computed for, so the UI can ignore stale results. */
data class SearchState(
    val query: String = "",
    val results: List<VideoItem> = emptyList(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    repository: MediaRepository,
    private val userData: UserDataRepository,
    private val preferences: PreferencesRepository,
    private val accessTracker: MediaAccessTracker,
) : ViewModel() {

    // One shared MediaStore query for both the sections and the search.
    private val videos = repository.observeVideos()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    private val query = MutableStateFlow("")
    private val activeFilter = MutableStateFlow<HomeFilter>(HomeFilter.All)

    private val library = combine(
        accessTracker.state,
        videos,
        repository.observeAudio(),
    ) { access, videoList, audio -> Triple(access, videoList, audio.size) }

    private val videoSignals = combine(
        userData.observeFavorites(MediaType.VIDEO),
        userData.observeAllHistory(),
    ) { favs, history ->
        VideoSignals(
            favoriteIds = favs.asSequence().filter { it.type == MediaType.VIDEO }.mapTo(hashSetOf()) { it.id },
            playedIds = history.asSequence().filter { it.ref.type == MediaType.VIDEO }.mapTo(hashSetOf()) { it.ref.id },
        )
    }

    val uiState: StateFlow<HomeUiState> = combine(
        library,
        userData.observeContinue(MediaType.VIDEO, 10),
        preferences.libraryPrefs,
        activeFilter,
        videoSignals,
    ) { (access, videoList, audioCount), resume, p, requestedFilter, signals ->
        val byId = videoList.associateBy { it.id }
        val nowSec = System.currentTimeMillis() / 1000L

        val buckets = videoList.groupBy { it.bucketId }
        val quickFolders = buckets.mapNotNull { (bucketId, items) ->
            val name = items.firstOrNull()?.bucketName?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            QuickFolder(bucketId = bucketId, name = name, count = items.size)
        }
            .sortedWith(
                compareByDescending<QuickFolder> { it.count }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )
            .take(MAX_QUICK_FOLDERS)

        val hasRecent = videoList.any { isRecentVideo(it, nowSec) }
        val hasHighDef = videoList.any { isHighDefVideo(it) }
        val hasFavorites = videoList.any { it.id in signals.favoriteIds }
        val hasUnplayed = videoList.any { it.id !in signals.playedIds }

        val resolvedFilter = when (requestedFilter) {
            HomeFilter.All -> HomeFilter.All
            HomeFilter.Recent -> if (hasRecent) requestedFilter else HomeFilter.All
            HomeFilter.HighDef -> if (hasHighDef) requestedFilter else HomeFilter.All
            HomeFilter.Favorites -> if (hasFavorites) requestedFilter else HomeFilter.All
            HomeFilter.Unplayed -> if (hasUnplayed) requestedFilter else HomeFilter.All
            is HomeFilter.Folder -> if (buckets.containsKey(requestedFilter.bucketId)) {
                requestedFilter
            } else {
                HomeFilter.All
            }
        }

        val filteredVideos = when (resolvedFilter) {
            HomeFilter.All -> videoList
            HomeFilter.Recent -> videoList.filter { isRecentVideo(it, nowSec) }
            HomeFilter.HighDef -> videoList.filter { isHighDefVideo(it) }
            HomeFilter.Favorites -> videoList.filter { it.id in signals.favoriteIds }
            HomeFilter.Unplayed -> videoList.filter { it.id !in signals.playedIds }
            is HomeFilter.Folder -> buckets[resolvedFilter.bucketId].orEmpty()
        }

        HomeUiState(
            isLoading = false,
            access = access,
            audioCount = audioCount,
            folderCount = buckets.size,
            totalDurationMs = videoList.sumOf { it.durationMs.coerceAtLeast(0L) },
            continueWatching = resume.mapNotNull { pos ->
                byId[pos.ref.id]?.let { video ->
                    val durationMs = if (pos.durationMs > 0L) pos.durationMs else video.durationMs
                    val positionMs = pos.positionMs.coerceAtLeast(0L)
                    val progress = if (durationMs > 0L) {
                        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    ContinueEntry(
                        video = video,
                        progress = progress,
                        positionMs = positionMs,
                    )
                }
            },
            videoCount = videoList.size,
            filteredVideoCount = filteredVideos.size,
            activeFilter = resolvedFilter,
            hasRecent = hasRecent,
            hasHighDef = hasHighDef,
            hasFavorites = hasFavorites,
            hasUnplayed = hasUnplayed,
            quickFolders = quickFolders,
            sections = buildVideoSections(filteredVideos, p.sort, p.ascending),
            sort = p.sort,
            ascending = p.ascending,
            isGrid = p.grid,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(),
        )

    val searchState: StateFlow<SearchState> = combine(
        videos,
        query,
    ) { videoList, q ->
        val needle = q.trim()
        SearchState(
            query = needle,
            results = if (needle.isEmpty()) {
                emptyList()
            } else {
                smartSearchFilter(
                    items = videoList,
                    query = needle,
                    primary = { it.title },
                    secondary = {
                        listOfNotNull(
                            it.displayName,
                            it.bucketName,
                            formatResolutionBadge(it.width, it.height),
                        )
                    },
                )
            },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SearchState(),
        )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterSelected(filter: HomeFilter) {
        activeFilter.value = if (activeFilter.value == filter && filter != HomeFilter.All) {
            HomeFilter.All
        } else {
            filter
        }
    }

    /** Picking a new option uses its natural direction; picking the current one flips the direction. */
    fun onSortSelected(sort: VideoSort) {
        viewModelScope.launch {
            preferences.updateLibraryPrefs { current ->
                if (current.sort == sort) {
                    current.copy(ascending = !current.ascending)
                } else {
                    current.copy(sort = sort, ascending = sort.defaultAscending)
                }
            }
        }
    }

    fun onToggleLayout() {
        viewModelScope.launch {
            preferences.updateLibraryPrefs { it.copy(grid = !it.grid) }
        }
    }

    /** Removes one video from Continue Watching only. The video file stays on the phone. */
    fun removeFromContinue(videoId: Long) {
        viewModelScope.launch { userData.clearPosition(MediaRef(MediaType.VIDEO, videoId)) }
    }

    fun clearContinue() {
        viewModelScope.launch {
            uiState.value.continueWatching.forEach {
                userData.clearPosition(MediaRef(MediaType.VIDEO, it.video.id))
            }
        }
    }

    fun onPermissionResult() = accessTracker.refresh()

    private fun isRecentVideo(video: VideoItem, nowSec: Long): Boolean {
        return video.dateAddedSec > 0L && (nowSec - video.dateAddedSec) in 0L..RECENT_WINDOW_SEC
    }

    private fun isHighDefVideo(video: VideoItem): Boolean {
        if (video.width <= 0 || video.height <= 0) return false
        return maxOf(video.width, video.height) >= 1900 || minOf(video.width, video.height) >= 1060
    }
}