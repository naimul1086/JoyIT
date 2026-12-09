package com.example.joyit.feature.albums

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.navigation.JoyRoutes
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FolderDetailUiState(
    val isLoading: Boolean = true,
    val folderName: String = "",
    val videoCount: Int = 0,
    val totalDurationMs: Long = 0,
    val sections: List<VideoSection> = emptyList(),
    val sort: VideoSort = VideoSort.DATE_ADDED,
    val ascending: Boolean = false,
    val isGrid: Boolean = true,
)

@HiltViewModel
class FolderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: MediaRepository,
    private val userData: UserDataRepository,
    private val preferences: PreferencesRepository,
) : ViewModel() {

    private val bucketId: Long = requireNotNull(savedStateHandle.get<Long>(JoyRoutes.FOLDER_ARG)) {
        "Folder id missing from navigation arguments"
    }

    val uiState: StateFlow<FolderDetailUiState> = combine(
        repository.observeVideos(),
        preferences.libraryPrefs,
    ) { videos, p ->
        val inFolder = videos.filter { it.bucketId == bucketId }
        FolderDetailUiState(
            isLoading = false,
            folderName = inFolder.firstOrNull()?.bucketName.orEmpty(),
            videoCount = inFolder.size,
            totalDurationMs = inFolder.sumOf { it.durationMs },
            sections = buildVideoSections(inFolder, p.sort, p.ascending),
            sort = p.sort,
            ascending = p.ascending,
            isGrid = p.grid,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = FolderDetailUiState(),
        )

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

}