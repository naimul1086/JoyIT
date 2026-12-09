package com.example.joyit.service.playback

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Lets any part of the app ask the main screen to open the full-screen player. */
@Singleton
class PlayerNavigator @Inject constructor() {
    private val _openRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val openRequests: SharedFlow<Unit> = _openRequests.asSharedFlow()

    fun requestOpenPlayer() {
        _openRequests.tryEmit(Unit)
    }
}