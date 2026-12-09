package com.example.joyit.feature.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.permission.MediaAccessState
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.domain.model.VideoFolder
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.domain.model.sortedFolders
import com.example.joyit.domain.model.toFolders
import com.example.joyit.domain.repository.MediaRepository
import com.example.joyit.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlbumsUiState(
    val isLoading: Boolean = true,
    val access: MediaAccessState = MediaAccessState(
        videoGranted = false,
        audioGranted = false,
        videoPartial = false,
    ),
    val folders: List<VideoFolder> = emptyList(),
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val isGrid: Boolean = true,
)

@HiltViewModel
class AlbumsViewModel @Inject constructor(
    repository: MediaRepository,
    private val preferences: PreferencesRepository,
    private val accessTracker: MediaAccessTracker,
) : ViewModel() {

    val uiState: StateFlow<AlbumsUiState> = combine(
        accessTracker.state,
        repository.observeVideos(),
        preferences.albumPrefs,
    ) { access, videos, p ->
        AlbumsUiState(
            isLoading = false,
            access = access,
            folders = videos.toFolders().sortedFolders(p.sort, p.ascending),
            sort = p.sort,
            ascending = p.ascending,
            isGrid = p.grid,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AlbumsUiState(),
        )

    /** Picking a new option uses its natural direction; picking the current one flips the direction. */
    fun onSortSelected(sort: VideoSort) {
        viewModelScope.launch {
            preferences.updateAlbumPrefs { current ->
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
            preferences.updateAlbumPrefs { it.copy(grid = !it.grid) }
        }
    }

    fun onPermissionResult() = accessTracker.refresh()
}