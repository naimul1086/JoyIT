package com.example.joyit.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PlaybackBookmark(
    val id: String,
    val mediaId: String,
    val positionMs: Long,
    val label: String,
    val createdAtMs: Long,
)

/**
 * Offline SharedPreferences + JSON reactive store for per-track playback timestamp bookmarks.
 */
object PlaybackBookmarksStore {
    private const val PREFS_NAME = "joyit_playback_bookmarks"
    private const val KEY_BOOKMARKS = "bookmarks_v1"

    @Volatile
    private var loaded = false

    private val _byMedia = MutableStateFlow<Map<String, List<PlaybackBookmark>>>(emptyMap())
    val byMedia: StateFlow<Map<String, List<PlaybackBookmark>>> = _byMedia.asStateFlow()

    fun ensureLoaded(context: Context): Map<String, List<PlaybackBookmark>> {
        if (loaded) return _byMedia.value
        synchronized(this) {
            if (!loaded) {
                val raw = context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_BOOKMARKS, null)
                _byMedia.value = parse(raw)
                loaded = true
            }
        }
        return _byMedia.value
    }

    fun addBookmark(
        context: Context,
        mediaId: String,
        positionMs: Long,
        label: String = "",
    ) {
        if (mediaId.isBlank()) return
        val currentMap = ensureLoaded(context).toMutableMap()
        val existing = currentMap[mediaId].orEmpty()
        val safePos = positionMs.coerceAtLeast(0L)
        val cleanLabel = label.trim().ifEmpty { "Bookmark ${existing.size + 1}" }
        val entry = PlaybackBookmark(
            id = UUID.randomUUID().toString(),
            mediaId = mediaId,
            positionMs = safePos,
            label = cleanLabel,
            createdAtMs = System.currentTimeMillis(),
        )
        val updated = (existing + entry).sortedBy { it.positionMs }
        currentMap[mediaId] = updated
        persist(context, currentMap)
    }

    fun removeBookmark(
        context: Context,
        mediaId: String,
        bookmarkId: String,
    ) {
        val currentMap = ensureLoaded(context).toMutableMap()
        val existing = currentMap[mediaId].orEmpty()
        val updated = existing.filterNot { it.id == bookmarkId }
        if (updated.size == existing.size) return
        if (updated.isEmpty()) currentMap.remove(mediaId) else currentMap[mediaId] = updated
        persist(context, currentMap)
    }

    fun clearForTrack(context: Context, mediaId: String) {
        val currentMap = ensureLoaded(context).toMutableMap()
        if (currentMap.remove(mediaId) != null) {
            persist(context, currentMap)
        }
    }

    private fun persist(context: Context, map: Map<String, List<PlaybackBookmark>>) {
        val immutable = map.mapValues { (_, list) -> list.toList() }
        _byMedia.value = immutable
        val arr = JSONArray()
        immutable.values.flatten().forEach { b ->
            val obj = JSONObject()
            obj.put("id", b.id)
            obj.put("mediaId", b.mediaId)
            obj.put("positionMs", b.positionMs)
            obj.put("label", b.label)
            obj.put("createdAtMs", b.createdAtMs)
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BOOKMARKS, arr.toString())
            .apply()
    }

    private fun parse(raw: String?): Map<String, List<PlaybackBookmark>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val grouped = HashMap<String, MutableList<PlaybackBookmark>>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val mediaId = obj.optString("mediaId").trim()
                val label = obj.optString("label").trim()
                if (id.isEmpty() || mediaId.isEmpty()) continue
                val entry = PlaybackBookmark(
                    id = id,
                    mediaId = mediaId,
                    positionMs = obj.optLong("positionMs", 0L).coerceAtLeast(0L),
                    label = label.ifEmpty { "Bookmark" },
                    createdAtMs = obj.optLong("createdAtMs", 0L),
                )
                grouped.getOrPut(mediaId) { ArrayList() }.add(entry)
            }
            grouped.mapValues { (_, list) -> list.sortedBy { it.positionMs } }
        }.getOrDefault(emptyMap())
    }
}