package com.example.joyit.feature.recyclebin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.data.files.MediaFileManager
import com.example.joyit.domain.model.TrashedItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecycleBinUiState(
    val isLoading: Boolean = true,
    val supported: Boolean = true,
    val items: List<TrashedItem> = emptyList(),
    val selected: Set<String> = emptySet(),
)

@HiltViewModel
class RecycleBinViewModel @Inject constructor(
    private val files: MediaFileManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecycleBinUiState(supported = files.trashSupported))
    val uiState: StateFlow<RecycleBinUiState> = _uiState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val items = files.listTrashed()
            val keys = items.map { it.key }.toSet()
            _uiState.update {
                it.copy(isLoading = false, items = items, selected = it.selected.intersect(keys))
            }
        }
    }

    fun toggle(key: String) {
        _uiState.update {
            it.copy(selected = if (key in it.selected) it.selected - key else it.selected + key)
        }
    }

    fun selectAll() {
        _uiState.update { it.copy(selected = it.items.map { item -> item.key }.toSet()) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selected = emptySet()) }
    }
}