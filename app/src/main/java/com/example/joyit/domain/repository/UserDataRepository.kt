package com.example.joyit.domain.repository

import com.example.joyit.domain.model.HistoryEntry
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.PlaybackPosition
import com.example.joyit.domain.model.Playlist
import kotlinx.coroutines.flow.Flow

interface UserDataRepository {

    // History
    suspend fun recordPlayed(ref: MediaRef)
    fun observeRecent(type: MediaType, limit: Int): Flow<List<MediaRef>>
    fun observeAllHistory(): Flow<List<HistoryEntry>>
    suspend fun clearHistory()

    // Playback position
    suspend fun savePosition(ref: MediaRef, positionMs: Long, durationMs: Long)
    suspend fun getPosition(ref: MediaRef): PlaybackPosition?
    fun observeContinue(type: MediaType, limit: Int): Flow<List<PlaybackPosition>>
    suspend fun clearPosition(ref: MediaRef)

    // Favorites
    fun observeFavorites(type: MediaType): Flow<List<MediaRef>>
    fun observeIsFavorite(ref: MediaRef): Flow<Boolean>
    suspend fun setFavorite(ref: MediaRef, favorite: Boolean)

    // Playlists
    fun observePlaylists(type: MediaType): Flow<List<Playlist>>
    fun observePlaylist(id: Long): Flow<Playlist?>
    fun observePlaylistItems(playlistId: Long): Flow<List<MediaRef>>
    suspend fun createPlaylist(name: String, type: MediaType): Long
    suspend fun renamePlaylist(id: Long, name: String)
    suspend fun deletePlaylist(id: Long)
    suspend fun addToPlaylist(playlistId: Long, ref: MediaRef)
    suspend fun addAllToPlaylist(playlistId: Long, refs: List<MediaRef>)
    suspend fun removeFromPlaylist(playlistId: Long, ref: MediaRef)
    suspend fun reorderPlaylist(playlistId: Long, ordered: List<MediaRef>)
}