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
import javax.inject.Inject

data class ContinueEntry(
    val video: VideoItem,
    val progress: Float,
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
    val continueWatching: List<ContinueEntry> = emptyList(),
    val videoCount: Int = 0,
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

    private val library = combine(
        accessTracker.state,
        videos,
        repository.observeAudio(),
    ) { access, videoList, audio -> Triple(access, videoList, audio.size) }

    val uiState: StateFlow<HomeUiState> = combine(
        library,
        userData.observeContinue(MediaType.VIDEO, 10),
        preferences.libraryPrefs,
    ) { (access, videoList, audioCount), resume, p ->
        val byId = videoList.associateBy { it.id }
        HomeUiState(
            isLoading = false,
            access = access,
            audioCount = audioCount,
            continueWatching = resume.mapNotNull { pos ->
                byId[pos.ref.id]?.let { video ->
                    val progress = if (pos.durationMs > 0) {
                        (pos.positionMs.toFloat() / pos.durationMs).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    ContinueEntry(video, progress)
                }
            },
            videoCount = videoList.size,
            sections = buildVideoSections(videoList, p.sort, p.ascending),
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
}