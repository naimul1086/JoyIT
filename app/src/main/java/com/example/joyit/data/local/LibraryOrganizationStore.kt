package com.example.joyit.data.local

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class FolderColorTagOption(
    val id: Int,
    val label: String,
    val color: Color,
)

val FolderTagPalette = listOf(
    FolderColorTagOption(0, "Coral", Color(0xFFFF6B6B)),
    FolderColorTagOption(1, "Amber", Color(0xFFFFB020)),
    FolderColorTagOption(2, "Emerald", Color(0xFF10B981)),
    FolderColorTagOption(3, "Sky", Color(0xFF38BDF8)),
    FolderColorTagOption(4, "Violet", Color(0xFFA78BFA)),
    FolderColorTagOption(5, "Rose", Color(0xFFF472B6)),
)

val SuggestedJunkFolderNames = listOf(
    "WhatsApp Audio",
    "WhatsApp Voice Notes",
    "Call Recordings",
    "Recordings",
    "Notifications",
    "Ringtones",
    "Alarms",
    "Telegram Audio",
    "Voice Recorder",
)

data class LibraryOrganizationState(
    val pinnedFolderIds: Set<Long> = emptySet(),
    val excludedFolders: Set<String> = emptySet(),
    val folderColorTags: Map<Long, Int> = emptyMap(),
    val hideShortAudio: Boolean = false,
    val vinylWallMode: Boolean = false,
) {
    private val normalizedExcluded: Set<String> by lazy {
        excludedFolders.asSequence()
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toHashSet()
    }

    fun isExcludedName(folderName: String): Boolean {
        val norm = folderName.trim().lowercase(Locale.ROOT)
        return norm.isNotEmpty() && norm in normalizedExcluded
    }

    fun tagColorFor(bucketId: Long): Color? {
        val idx = folderColorTags[bucketId] ?: return null
        return FolderTagPalette.firstOrNull { it.id == idx }?.color
    }
}

/**
 * Offline SharedPreferences + JSON reactive store for library organization:
 * pinned folders, folder accent color tags, hidden/junk folder blacklist,
 * short-audio (<30s) filter, and Vinyl Wall display toggle.
 */
object LibraryOrganizationStore {
    private const val PREFS_NAME = "joyit_library_organization"
    private const val KEY_PINNED_IDS = "pinned_folder_ids"
    private const val KEY_EXCLUDED_NAMES = "excluded_folder_names"
    private const val KEY_FOLDER_TAGS = "folder_color_tags"
    private const val KEY_HIDE_SHORT_AUDIO = "hide_short_audio"
    private const val KEY_VINYL_WALL = "vinyl_wall_mode"

    @Volatile
    private var loaded = false

    private val _state = MutableStateFlow(LibraryOrganizationState())
    val state: StateFlow<LibraryOrganizationState> = _state.asStateFlow()

    fun ensureLoaded(context: Context): LibraryOrganizationState {
        if (loaded) return _state.value
        synchronized(this) {
            if (!loaded) {
                val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val pinned = parseLongSet(p.getString(KEY_PINNED_IDS, null))
                val excluded = parseStringSet(p.getString(KEY_EXCLUDED_NAMES, null))
                val tags = parseTagMap(p.getString(KEY_FOLDER_TAGS, null))
                _state.value = LibraryOrganizationState(
                    pinnedFolderIds = pinned,
                    excludedFolders = excluded,
                    folderColorTags = tags,
                    hideShortAudio = p.getBoolean(KEY_HIDE_SHORT_AUDIO, false),
                    vinylWallMode = p.getBoolean(KEY_VINYL_WALL, false),
                )
                loaded = true
            }
        }
        return _state.value
    }

    private fun update(
        context: Context,
        transform: (LibraryOrganizationState) -> LibraryOrganizationState,
    ) {
        val current = ensureLoaded(context)
        val next = transform(current)
        _state.value = next

        val pinnedArr = JSONArray().apply { next.pinnedFolderIds.forEach { put(it) } }
        val excludedArr = JSONArray().apply { next.excludedFolders.forEach { put(it) } }
        val tagsObj = JSONObject().apply {
            next.folderColorTags.forEach { (k, v) -> put(k.toString(), v) }
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PINNED_IDS, pinnedArr.toString())
            .putString(KEY_EXCLUDED_NAMES, excludedArr.toString())
            .putString(KEY_FOLDER_TAGS, tagsObj.toString())
            .putBoolean(KEY_HIDE_SHORT_AUDIO, next.hideShortAudio)
            .putBoolean(KEY_VINYL_WALL, next.vinylWallMode)
            .apply()
    }

    fun togglePin(context: Context, bucketId: Long) {
        if (bucketId == -1L) return
        update(context) { cur ->
            val next = if (bucketId in cur.pinnedFolderIds) {
                cur.pinnedFolderIds - bucketId
            } else {
                cur.pinnedFolderIds + bucketId
            }
            cur.copy(pinnedFolderIds = next)
        }
    }

    fun toggleExcludeFolder(context: Context, folderName: String) {
        val trimmed = folderName.trim()
        if (trimmed.isEmpty()) return
        val needle = trimmed.lowercase(Locale.ROOT)
        update(context) { cur ->
            val existing = cur.excludedFolders.firstOrNull { it.trim().lowercase(Locale.ROOT) == needle }
            val next = if (existing != null) {
                cur.excludedFolders - existing
            } else {
                cur.excludedFolders + trimmed
            }
            cur.copy(excludedFolders = next)
        }
    }

    fun clearExcludedFolders(context: Context) {
        update(context) { it.copy(excludedFolders = emptySet()) }
    }

    fun setFolderColorTag(context: Context, bucketId: Long, tagId: Int?) {
        if (bucketId == -1L) return
        update(context) { cur ->
            val next = cur.folderColorTags.toMutableMap()
            if (tagId == null || FolderTagPalette.none { it.id == tagId }) {
                next.remove(bucketId)
            } else {
                next[bucketId] = tagId
            }
            cur.copy(folderColorTags = next)
        }
    }

    fun setHideShortAudio(context: Context, hide: Boolean) {
        update(context) { it.copy(hideShortAudio = hide) }
    }

    fun setVinylWallMode(context: Context, enabled: Boolean) {
        update(context) { it.copy(vinylWallMode = enabled) }
    }

    private fun parseLongSet(raw: String?): Set<Long> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) add(arr.getLong(i))
            }
        }.getOrDefault(emptySet())
    }

    private fun parseStringSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet(arr.length()) {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun parseTagMap(raw: String?): Map<Long, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val id = key.toLongOrNull()
                    if (id != null) put(id, obj.optInt(key))
                }
            }
        }.getOrDefault(emptyMap())
    }
}