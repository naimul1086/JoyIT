package com.example.joyit.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.domain.model.AlbumPrefs
import com.example.joyit.domain.model.LibraryPrefs
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Settings that live in saved preferences. null until they are read. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
) : ViewModel() {

    /** How the video list on Home is arranged. */
    val libraryPrefs: StateFlow<LibraryPrefs?> = preferences.libraryPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** How the folder list on the Albums tab is arranged. */
    val albumPrefs: StateFlow<AlbumPrefs?> = preferences.albumPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** [folders] true changes the folder list, false changes the video list. */
    fun setSort(folders: Boolean, sort: VideoSort) {
        viewModelScope.launch {
            if (folders) {
                preferences.updateAlbumPrefs { it.copy(sort = sort) }
            } else {
                preferences.updateLibraryPrefs { it.copy(sort = sort) }
            }
        }
    }

    fun setAscending(folders: Boolean, ascending: Boolean) {
        viewModelScope.launch {
            if (folders) {
                preferences.updateAlbumPrefs { it.copy(ascending = ascending) }
            } else {
                preferences.updateLibraryPrefs { it.copy(ascending = ascending) }
            }
        }
    }

    fun setGrid(folders: Boolean, grid: Boolean) {
        viewModelScope.launch {
            if (folders) {
                preferences.updateAlbumPrefs { it.copy(grid = grid) }
            } else {
                preferences.updateLibraryPrefs { it.copy(grid = grid) }
            }
        }
    }
}