package com.example.joyit.data.local.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.joyit.data.local.database.entity.FavoriteEntity
import com.example.joyit.domain.model.MediaType
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaType = :type AND mediaId = :id")
    suspend fun remove(type: MediaType, id: Long)

    @Query("SELECT * FROM favorites WHERE mediaType = :type ORDER BY addedAt DESC")
    fun observe(type: MediaType): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE mediaType = :type AND mediaId = :id)")
    fun observeIsFavorite(type: MediaType, id: Long): Flow<Boolean>
}