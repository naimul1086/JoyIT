package com.example.joyit.data.local.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.joyit.domain.model.MediaType

@Entity(
    tableName = "playlist_items",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // Unique: the same media cannot be added to one playlist twice. Also serves as the playlistId index.
    indices = [Index(value = ["playlistId", "mediaType", "mediaId"], unique = true)],
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val mediaType: MediaType,
    val mediaId: Long,
    val position: Int,
    val addedAt: Long,
)