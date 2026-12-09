package com.example.joyit.data.local.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.joyit.data.local.database.entity.PlaybackPositionEntity
import com.example.joyit.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaybackPositionDao {

    @Upsert
    suspend fun upsert(entity: PlaybackPositionEntity)

    @Query("SELECT * FROM playback_positions WHERE mediaType = :type AND mediaId = :id")
    suspend fun get(type: MediaType, id: Long): PlaybackPositionEntity?

    /**
     * Started but not finished. "Started" = at least 5 seconds in, or at least 10% for videos
     * shorter than 50 seconds (so a 7 second clip still counts). "Finished" = 95% or more.
     */
    @Query(
        "SELECT * FROM playback_positions " +
                "WHERE mediaType = :type AND positionMs > 0 " +
                "AND positionMs >= (CASE WHEN durationMs > 0 AND durationMs < 50000 " +
                "THEN durationMs * 0.1 ELSE 5000 END) " +
                "AND (durationMs <= 0 OR positionMs < durationMs * 0.95) " +
                "ORDER BY updatedAt DESC LIMIT :limit",
    )
    fun observeContinue(type: MediaType, limit: Int): Flow<List<PlaybackPositionEntity>>

    @Query("DELETE FROM playback_positions WHERE mediaType = :type AND mediaId = :id")
    suspend fun delete(type: MediaType, id: Long)
}