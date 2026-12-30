package com.example.joyit.data.local

import android.content.Context
import com.example.joyit.domain.model.MediaType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks exact wall-clock listening time (in milliseconds) per audio/video item
 * inside SharedPreferences so JoyIT Wrapped shows real time listened instead of
 * assuming the full song duration on every play. Zero Room migration required.
 */
object ListeningTimeStore {
    private const val PREFS_NAME = "joyit_listening_time"
    private const val MAX_SINGLE_FLUSH_MS = 60_000L

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    private fun key(type: MediaType, id: Long): String = "${type.name}_$id"

    fun addMs(context: Context, type: MediaType, id: Long, deltaMs: Long) {
        if (id <= 0L || deltaMs <= 0L) return
        val safeDelta = deltaMs.coerceAtMost(MAX_SINGLE_FLUSH_MS)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val k = key(type, id)
        val next = prefs.getLong(k, 0L) + safeDelta
        prefs.edit().putLong(k, next).apply()
        _revision.value = _revision.value + 1
    }

    fun getMs(context: Context, type: MediaType, id: Long): Long {
        if (id <= 0L) return 0L
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(key(type, id), 0L)
            .coerceAtLeast(0L)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        _revision.value = _revision.value + 1
    }
}