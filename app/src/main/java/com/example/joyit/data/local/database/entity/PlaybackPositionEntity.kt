package com.example.joyit.data.local.database.entity

import androidx.room.Entity
import androidx.room.Index
import com.example.joyit.domain.model.MediaType

@Entity(
    tableName = "playback_positions",
    primaryKeys = ["mediaType", "mediaId"],
    indices = [Index("updatedAt")],
)
data class PlaybackPositionEntity(
    val mediaType: MediaType,
    val mediaId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long,
)