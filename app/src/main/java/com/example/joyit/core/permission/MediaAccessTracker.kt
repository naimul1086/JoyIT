package com.example.joyit.core.permission

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Single source of truth for current media permission state. Call refresh() on resume and after a request. */
@Singleton
class MediaAccessTracker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _state = MutableStateFlow(MediaPermissions.check(context))
    val state: StateFlow<MediaAccessState> = _state.asStateFlow()

    fun refresh() {
        _state.value = MediaPermissions.check(context)
    }
}