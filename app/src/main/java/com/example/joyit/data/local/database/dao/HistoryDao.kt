package com.example.joyit.data.local.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.joyit.data.local.database.entity.MediaHistoryEntity
import com.example.joyit.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HistoryDao {

    @Query("SELECT * FROM media_history WHERE mediaType = :type AND mediaId = :id")
    abstract suspend fun get(type: MediaType, id: Long): MediaHistoryEntity?

    @Upsert
    abstract suspend fun upsert(entity: MediaHistoryEntity)

    /** One row per media: replays update the timestamp and count instead of adding duplicates. */
    @Transaction
    open suspend fun record(type: MediaType, id: Long, now: Long) {
        val existing = get(type, id)
        upsert(
            MediaHistoryEntity(
                mediaType = type,
                mediaId = id,
                lastPlayedAt = now,
                playCount = (existing?.playCount ?: 0) + 1,
            ),
        )
    }

    @Query("SELECT * FROM media_history WHERE mediaType = :type ORDER BY lastPlayedAt DESC LIMIT :limit")
    abstract fun observeRecent(type: MediaType, limit: Int): Flow<List<MediaHistoryEntity>>

    @Query("SELECT * FROM media_history ORDER BY playCount DESC, lastPlayedAt DESC")
    abstract fun observeAll(): Flow<List<MediaHistoryEntity>>

    @Query("DELETE FROM media_history")
    abstract suspend fun clearAll()
}