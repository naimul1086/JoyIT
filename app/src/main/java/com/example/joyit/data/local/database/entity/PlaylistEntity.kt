package com.example.joyit.data.local.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.joyit.domain.model.MediaType

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    /** A playlist holds either songs or videos, never both. */
    @ColumnInfo(defaultValue = "AUDIO") val type: MediaType = MediaType.AUDIO,
)