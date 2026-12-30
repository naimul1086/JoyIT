package com.example.joyit.data.repository

import com.example.joyit.data.local.database.dao.FavoriteDao
import com.example.joyit.data.local.database.dao.HistoryDao
import com.example.joyit.data.local.database.dao.PlaybackPositionDao
import com.example.joyit.data.local.database.dao.PlaylistDao
import com.example.joyit.data.local.database.dao.PlaylistSummaryRow
import com.example.joyit.data.local.database.entity.FavoriteEntity
import com.example.joyit.data.local.database.entity.PlaybackPositionEntity
import com.example.joyit.data.local.database.entity.PlaylistEntity
import com.example.joyit.domain.model.HistoryEntry
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.PlaybackPosition
import com.example.joyit.domain.model.Playlist
import com.example.joyit.domain.repository.UserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserDataRepositoryImpl @Inject constructor(
    private val historyDao: HistoryDao,
    private val positionDao: PlaybackPositionDao,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
) : UserDataRepository {

    private fun now() = System.currentTimeMillis()

    // History
    override suspend fun recordPlayed(ref: MediaRef) = historyDao.record(ref.type, ref.id, now())

    override fun observeRecent(type: MediaType, limit: Int): Flow<List<MediaRef>> =
        historyDao.observeRecent(type, limit).map { rows -> rows.map { MediaRef(it.mediaType, it.mediaId) } }

    override fun observeAllHistory(): Flow<List<HistoryEntry>> =
        historyDao.observeAll().map { rows ->
            rows.map { row ->
                HistoryEntry(
                    ref = MediaRef(row.mediaType, row.mediaId),
                    lastPlayedAt = row.lastPlayedAt,
                    playCount = row.playCount,
                )
            }
        }

    override suspend fun clearHistory() = historyDao.clearAll()

    // Playback position
    override suspend fun savePosition(ref: MediaRef, positionMs: Long, durationMs: Long) =
        positionDao.upsert(
            PlaybackPositionEntity(
                mediaType = ref.type,
                mediaId = ref.id,
                positionMs = positionMs.coerceAtLeast(0),
                durationMs = durationMs.coerceAtLeast(0),
                updatedAt = now(),
            ),
        )

    override suspend fun getPosition(ref: MediaRef): PlaybackPosition? =
        positionDao.get(ref.type, ref.id)?.toDomain()

    override fun observeContinue(type: MediaType, limit: Int): Flow<List<PlaybackPosition>> =
        positionDao.observeContinue(type, limit).map { rows -> rows.map { it.toDomain() } }

    override suspend fun clearPosition(ref: MediaRef) = positionDao.delete(ref.type, ref.id)

    // Favorites
    override fun observeFavorites(type: MediaType): Flow<List<MediaRef>> =
        favoriteDao.observe(type).map { rows -> rows.map { MediaRef(it.mediaType, it.mediaId) } }

    override fun observeIsFavorite(ref: MediaRef): Flow<Boolean> =
        favoriteDao.observeIsFavorite(ref.type, ref.id)

    override suspend fun setFavorite(ref: MediaRef, favorite: Boolean) {
        if (favorite) {
            favoriteDao.add(FavoriteEntity(ref.type, ref.id, now()))
        } else {
            favoriteDao.remove(ref.type, ref.id)
        }
    }

    // Playlists
    override fun observePlaylists(type: MediaType): Flow<List<Playlist>> =
        playlistDao.observePlaylists(type).map { rows -> rows.map { it.toDomain() } }

    override fun observePlaylist(id: Long): Flow<Playlist?> =
        playlistDao.observePlaylist(id).map { it?.toDomain() }

    override fun observePlaylistItems(playlistId: Long): Flow<List<MediaRef>> =
        playlistDao.observeItems(playlistId).map { rows -> rows.map { MediaRef(it.mediaType, it.mediaId) } }

    override suspend fun createPlaylist(name: String, type: MediaType): Long =
        playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = now(), type = type))

    override suspend fun renamePlaylist(id: Long, name: String) = playlistDao.rename(id, name.trim())

    override suspend fun deletePlaylist(id: Long) = playlistDao.delete(id)

    override suspend fun addToPlaylist(playlistId: Long, ref: MediaRef) =
        addAllToPlaylist(playlistId, listOf(ref))

    override suspend fun addAllToPlaylist(playlistId: Long, refs: List<MediaRef>) {
        // A song never goes into a video playlist, and the other way round.
        val type = playlistDao.typeOf(playlistId) ?: return
        val matching = refs.filter { it.type == type }
        if (matching.isNotEmpty()) playlistDao.addItems(playlistId, matching, now())
    }

    override suspend fun removeFromPlaylist(playlistId: Long, ref: MediaRef) =
        playlistDao.removeItem(playlistId, ref.type, ref.id)

    override suspend fun reorderPlaylist(playlistId: Long, ordered: List<MediaRef>) =
        playlistDao.reorder(playlistId, ordered)

    private fun PlaylistSummaryRow.toDomain() = Playlist(id, name, type, itemCount)

    private fun PlaybackPositionEntity.toDomain() = PlaybackPosition(
        ref = MediaRef(mediaType, mediaId),
        positionMs = positionMs,
        durationMs = durationMs,
        updatedAt = updatedAt,
    )
}