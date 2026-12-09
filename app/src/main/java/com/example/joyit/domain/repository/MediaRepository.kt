package com.example.joyit.domain.repository

import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.VideoItem
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    /** Emits again whenever device media changes. Emits an empty list when access is not granted. */
    fun observeVideos(): Flow<List<VideoItem>>
    fun observeAudio(): Flow<List<AudioItem>>
}