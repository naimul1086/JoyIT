package com.example.joyit.feature.playlists

import androidx.lifecycle.ViewModel
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.repository.UserDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Used by the three-dot menu to list playlists and add files to them or remove them. */
@HiltViewModel
class PlaylistPickerViewModel @Inject constructor(
    private val userData: UserDataRepository,
) : ViewModel() {

    fun playlists(type: MediaType): Flow<List<Playlist>> = userData.observePlaylists(type)

    suspend fun create(name: String, type: MediaType) {
        userData.createPlaylist(name, type)
    }

    suspend fun add(playlistId: Long, targets: List<MediaTarget>) {
        userData.addAllToPlaylist(playlistId, targets.map { MediaRef(it.type, it.id) })
    }

    suspend fun remove(playlistId: Long, target: MediaTarget) {
        userData.removeFromPlaylist(playlistId, MediaRef(target.type, target.id))
    }
}