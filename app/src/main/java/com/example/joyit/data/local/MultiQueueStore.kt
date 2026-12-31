package com.example.joyit.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

val QueuePresetNames: List<String> = listOf("Workout", "Sleep", "Chill", "Commute")

data class SavedQueue(
    val id: String,
    val name: String,
    val audioIds: List<Long>,
    val updatedAtMs: Long,
    val presetTag: String? = null,
)

/**
 * Offline SharedPreferences + JSON reactive store for Multi-Queue snapshots & presets.
 */
object MultiQueueStore {
    private const val PREFS_NAME = "joyit_multi_queues"
    private const val KEY_QUEUES = "saved_queues_v1"

    @Volatile
    private var loaded = false

    private val _queues = MutableStateFlow<List<SavedQueue>>(emptyList())
    val queues: StateFlow<List<SavedQueue>> = _queues.asStateFlow()

    fun ensureLoaded(context: Context): List<SavedQueue> {
        if (loaded) return _queues.value
        synchronized(this) {
            if (!loaded) {
                val raw = context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_QUEUES, null)
                _queues.value = parse(raw)
                loaded = true
            }
        }
        return _queues.value
    }

    fun saveQueue(
        context: Context,
        name: String,
        audioIds: List<Long>,
        presetTag: String? = null,
    ) {
        val cleanName = name.trim()
        val distinctIds = audioIds.distinct()
        if (cleanName.isEmpty() || distinctIds.isEmpty()) return

        val existing = ensureLoaded(context)
        val norm = cleanName.lowercase(Locale.ROOT)
        val prevMatch = existing.firstOrNull { it.name.trim().lowercase(Locale.ROOT) == norm }
        val entry = SavedQueue(
            id = prevMatch?.id ?: UUID.randomUUID().toString(),
            name = cleanName,
            audioIds = distinctIds,
            updatedAtMs = System.currentTimeMillis(),
            presetTag = presetTag ?: prevMatch?.presetTag,
        )
        val next = listOf(entry) + existing.filterNot { it.id == entry.id }
        persist(context, next)
    }

    fun deleteQueue(context: Context, id: String) {
        val existing = ensureLoaded(context)
        val next = existing.filterNot { it.id == id }
        if (next.size != existing.size) {
            persist(context, next)
        }
    }

    private fun persist(context: Context, list: List<SavedQueue>) {
        _queues.value = list
        val arr = JSONArray()
        list.forEach { q ->
            val obj = JSONObject()
            obj.put("id", q.id)
            obj.put("name", q.name)
            obj.put("updatedAtMs", q.updatedAtMs)
            if (!q.presetTag.isNullOrBlank()) obj.put("presetTag", q.presetTag)
            val idsArr = JSONArray()
            q.audioIds.forEach { idsArr.put(it) }
            obj.put("audioIds", idsArr)
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUEUES, arr.toString())
            .apply()
    }

    private fun parse(raw: String?): List<SavedQueue> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val idsJson = obj.optJSONArray("audioIds") ?: continue
                    val ids = buildList(idsJson.length()) {
                        for (j in 0 until idsJson.length()) {
                            add(idsJson.getLong(j))
                        }
                    }
                    if (ids.isEmpty()) continue
                    add(
                        SavedQueue(
                            id = id,
                            name = name,
                            audioIds = ids,
                            updatedAtMs = obj.optLong("updatedAtMs", 0L),
                            presetTag = obj.optString("presetTag").takeIf { it.isNotBlank() },
                        ),
                    )
                }
            }.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }
}