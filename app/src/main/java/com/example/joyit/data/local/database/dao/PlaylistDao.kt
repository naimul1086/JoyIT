package com.example.joyit.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.joyit.data.local.database.entity.PlaylistEntity
import com.example.joyit.data.local.database.entity.PlaylistItemEntity
import com.example.joyit.domain.model.MediaRef
import com.example.joyit.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

data class PlaylistSummaryRow(
    val id: Long,
    val name: String,
    val type: MediaType,
    val createdAt: Long,
    val itemCount: Int,
)

@Dao
abstract class PlaylistDao {

    @Insert
    abstract suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    abstract suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query(
        "SELECT p.id AS id, p.name AS name, p.type AS type, p.createdAt AS createdAt, " +
                "(SELECT COUNT(*) FROM playlist_items i WHERE i.playlistId = p.id) AS itemCount " +
                "FROM playlists p WHERE p.type = :type ORDER BY p.createdAt DESC",
    )
    abstract fun observePlaylists(type: MediaType): Flow<List<PlaylistSummaryRow>>

    @Query(
        "SELECT p.id AS id, p.name AS name, p.type AS type, p.createdAt AS createdAt, " +
                "(SELECT COUNT(*) FROM playlist_items i WHERE i.playlistId = p.id) AS itemCount " +
                "FROM playlists p WHERE p.id = :id",
    )
    abstract fun observePlaylist(id: Long): Flow<PlaylistSummaryRow?>

    @Query("SELECT type FROM playlists WHERE id = :id")
    abstract suspend fun typeOf(id: Long): MediaType?

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY position ASC")
    abstract fun observeItems(playlistId: Long): Flow<List<PlaylistItemEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_items WHERE playlistId = :playlistId")
    abstract suspend fun maxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertItem(item: PlaylistItemEntity): Long

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaType = :type AND mediaId = :mediaId")
    abstract suspend fun removeItem(playlistId: Long, type: MediaType, mediaId: Long)

    @Query(
        "UPDATE playlist_items SET position = :position " +
                "WHERE playlistId = :playlistId AND mediaType = :type AND mediaId = :mediaId",
    )
    abstract suspend fun setPosition(playlistId: Long, type: MediaType, mediaId: Long, position: Int)

    @Transaction
    open suspend fun addItem(playlistId: Long, type: MediaType, mediaId: Long, now: Long) {
        insertItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                mediaType = type,
                mediaId = mediaId,
                position = maxPosition(playlistId) + 1,
                addedAt = now,
            ),
        )
    }

    /** Adds several items at the end, in the given order. Items already in the playlist are skipped. */
    @Transaction
    open suspend fun addItems(playlistId: Long, refs: List<MediaRef>, now: Long) {
        refs.forEach { addItem(playlistId, it.type, it.id, now) }
    }

    /** Saves a new order: [ordered] is the whole playlist, first item first. */
    @Transaction
    open suspend fun reorder(playlistId: Long, ordered: List<MediaRef>) {
        ordered.forEachIndexed { index, ref -> setPosition(playlistId, ref.type, ref.id, index) }
    }
}