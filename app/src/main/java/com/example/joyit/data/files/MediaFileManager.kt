package com.example.joyit.data.files

import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.core.net.toUri
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.formatSize
import com.example.joyit.domain.model.DetailRow
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.domain.model.TrashedItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Collections
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

private const val CUSTOM_FOLDERS_PREFS = "joyit_custom_folders"
private const val KEY_VIDEO_FOLDERS = "video_folders"
private const val KEY_AUDIO_FOLDERS = "audio_folders"

/** What happened when a file operation was tried. */
sealed interface OpResult {
    data object Done : OpResult

    /**
     * The user must approve first. When [rerun] is true the same operation is tried again after approval;
     * otherwise the system already carried it out (trash, restore and delete requests on Android 11+).
     */
    data class NeedsConsent(val sender: IntentSender, val rerun: Boolean) : OpResult

    data class Failed(val message: String) : OpResult
}

@Singleton
class MediaFileManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val resolver: ContentResolver get() = context.contentResolver
    private val folderPrefs = context.getSharedPreferences(CUSTOM_FOLDERS_PREFS, Context.MODE_PRIVATE)

    private val customVideoFolders = MutableStateFlow(readCustomFolders(MediaType.VIDEO))
    private val customAudioFolders = MutableStateFlow(readCustomFolders(MediaType.AUDIO))
    private val renameConsentAsked = Collections.synchronizedSet(HashSet<String>())

    /** The recycle bin needs the Android 11 MediaStore trash. */
    val trashSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun observeCustomFolders(type: MediaType): Flow<List<MediaFolderOption>> =
        if (type == MediaType.VIDEO) customVideoFolders.asStateFlow() else customAudioFolders.asStateFlow()

    fun notifyLibraryChanged() {
        runCatching { resolver.notifyChange(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, null) }
        runCatching { resolver.notifyChange(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, null) }
    }

    // ---- Share ----

    fun shareIntent(targets: List<MediaTarget>): Intent {
        val uris = targets.map { it.uri.toUri() }
        val send = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
        send.type = shareMime(targets)
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = ClipData.newRawUri(null, uris.first())
        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        send.clipData = clip
        return Intent.createChooser(send, "Share").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun shareMime(targets: List<MediaTarget>): String {
        if (targets.size == 1) return targets.first().mimeType.ifBlank { "*/*" }
        val kinds = targets.map { it.mimeType.substringBefore('/') }.distinct()
        return if (kinds.size == 1 && kinds.first().isNotBlank()) "${kinds.first()}/*" else "*/*"
    }

    // ---- Details ----

    @Suppress("DEPRECATION")
    suspend fun details(target: MediaTarget): List<DetailRow> = withContext(Dispatchers.IO) {
        val uri = target.uri.toUri()
        val isVideo = target.type == MediaType.VIDEO
        val projection = buildList {
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATA)
            add(MediaStore.MediaColumns.DATE_ADDED)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (isVideo) {
                add(MediaStore.Video.Media.DURATION)
                add(MediaStore.Video.Media.WIDTH)
                add(MediaStore.Video.Media.HEIGHT)
            } else {
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
            }
        }.toTypedArray()

        val rows = ArrayList<DetailRow>()
        resolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use

            fun text(column: String): String? {
                val index = c.getColumnIndex(column)
                return if (index >= 0 && !c.isNull(index)) c.getString(index) else null
            }

            fun number(column: String): Long? {
                val index = c.getColumnIndex(column)
                return if (index >= 0 && !c.isNull(index)) c.getLong(index) else null
            }

            val name = text(MediaStore.MediaColumns.DISPLAY_NAME).orEmpty()
            rows += DetailRow("Name", name)
            name.substringAfterLast('.', "").takeIf { it.isNotBlank() }?.let {
                rows += DetailRow("Format", it.uppercase(Locale.ROOT))
            }
            text(MediaStore.MediaColumns.MIME_TYPE)?.let { rows += DetailRow("MIME type", it) }
            number(MediaStore.MediaColumns.SIZE)?.let { rows += DetailRow("Size", formatSize(it)) }
            text(MediaStore.MediaColumns.DATA)?.let { path ->
                rows += DetailRow("Location", File(path).parent ?: path)
                rows += DetailRow("Path", path)
            }
            number(MediaStore.MediaColumns.DATE_ADDED)?.let { rows += DetailRow("Date added", formatDate(it)) }
            number(MediaStore.MediaColumns.DATE_MODIFIED)?.let { rows += DetailRow("Modified", formatDate(it)) }

            val durationColumn = if (isVideo) MediaStore.Video.Media.DURATION else MediaStore.Audio.Media.DURATION
            number(durationColumn)?.takeIf { it > 0 }?.let { rows += DetailRow("Duration", formatDuration(it)) }

            if (isVideo) {
                val width = number(MediaStore.Video.Media.WIDTH)
                val height = number(MediaStore.Video.Media.HEIGHT)
                if (width != null && height != null && width > 0 && height > 0) {
                    rows += DetailRow("Resolution", "$width × $height")
                }
            } else {
                text(MediaStore.Audio.Media.ARTIST)?.takeIf { it != MediaStore.UNKNOWN_STRING }
                    ?.let { rows += DetailRow("Artist", it) }
                text(MediaStore.Audio.Media.ALBUM)?.takeIf { it != MediaStore.UNKNOWN_STRING }
                    ?.let { rows += DetailRow("Album", it) }
            }
        }
        bitrateKbps(uri)?.let { rows += DetailRow("Bitrate", "$it kbps") }
        rows
    }

    private fun bitrateKbps(uri: Uri): Int? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()?.div(1000)
        } catch (e: RuntimeException) {
            null
        } finally {
            retriever.release()
        }
    }

    private fun formatDate(epochSeconds: Long): String =
        Instant.ofEpochSecond(epochSeconds)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH))

    // ---- Rename ----

    private data class RenameMeta(
        val displayName: String,
        val relativePath: String,
        val filePath: String,
    )

    private fun queryName(uri: Uri): String? =
        resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    @Suppress("DEPRECATION")
    private fun queryRenameMeta(uri: Uri): RenameMeta? {
        val hasQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.DATA)
            if (hasQ) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()

        return resolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val name = if (nameIdx >= 0) c.getString(nameIdx).orEmpty() else ""
            if (name.isBlank()) return@use null
            val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
            val data = if (dataIdx >= 0) c.getString(dataIdx).orEmpty() else ""
            val relIdx = if (hasQ) c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1
            val rawRel = if (relIdx >= 0) c.getString(relIdx).orEmpty() else ""
            RenameMeta(
                displayName = name,
                relativePath = normalizeRelativePath(rawRel, data),
                filePath = data,
            )
        }
    }

    /** The file name without its extension, for the rename box. */
    suspend fun baseName(target: MediaTarget): String = withContext(Dispatchers.IO) {
        renameConsentAsked.clear()
        queryName(target.uri.toUri())?.substringBeforeLast('.') ?: target.title
    }

    suspend fun rename(
        target: MediaTarget,
        newBaseName: String,
    ): OpResult = withContext(Dispatchers.IO) {
        val uri = target.uri.toUri()
        val meta = queryRenameMeta(uri) ?: run {
            renameConsentAsked.clear()
            return@withContext OpResult.Failed("The file was not found.")
        }
        val current = meta.displayName

        val base = newBaseName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (base.isBlank()) {
            renameConsentAsked.clear()
            return@withContext OpResult.Failed("The name can't be empty.")
        }

        val extension = current.substringAfterLast('.', "")
        val newName = if (extension.isEmpty()) base else "$base.$extension"
        if (newName == current) {
            renameConsentAsked.clear()
            return@withContext OpResult.Done
        }

        val isInDownload = meta.relativePath.startsWith("Download", ignoreCase = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && isInDownload) {
            return@withContext renameViaAlternateUri(uri, meta, newName)
        }

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
            put(MediaStore.MediaColumns.TITLE, base)
        }

        try {
            val updated = resolver.update(uri, values, null, null)
            renameConsentAsked.clear()
            if (updated > 0) {
                notifyLibraryChanged()
                OpResult.Done
            } else {
                OpResult.Failed("Rename failed.")
            }
        } catch (e: SecurityException) {
            if (renameConsentAsked.isEmpty()) {
                consentFor(e, listOf(uri))?.let {
                    renameConsentAsked.add(uri.toString())
                    return@withContext OpResult.NeedsConsent(it, rerun = true)
                }
            }
            renameConsentAsked.clear()
            OpResult.Failed("JoyIT is not allowed to change this file.")
        } catch (_: IllegalArgumentException) {
            renameViaAlternateUri(uri, meta, newName)
        } catch (_: IllegalStateException) {
            renameConsentAsked.clear()
            OpResult.Failed("Rename failed. Please try again.")
        }
    }

    private fun renameViaAlternateUri(
        originalUri: Uri,
        meta: RenameMeta,
        newName: String,
    ): OpResult {
        val rowId = runCatching { ContentUris.parseId(originalUri) }.getOrNull()
        val displayOnly = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
        }

        val candidates = buildList {
            if (rowId != null && rowId > 0L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    meta.relativePath.startsWith("Download", ignoreCase = true)
                ) {
                    add(ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, rowId))
                }
                add(ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), rowId))
            }
            add(originalUri)
        }

        for (candidate in candidates) {
            try {
                val updated = resolver.update(candidate, displayOnly, null, null)
                if (updated > 0) {
                    renameConsentAsked.clear()
                    notifyLibraryChanged()
                    return OpResult.Done
                }
            } catch (e: SecurityException) {
                if (renameConsentAsked.isEmpty()) {
                    consentFor(e, listOf(candidate))?.let {
                        renameConsentAsked.add(candidate.toString())
                        return OpResult.NeedsConsent(it, rerun = true)
                    }
                }
            } catch (_: IllegalArgumentException) {
                // Try the next URI or fallback.
            } catch (_: IllegalStateException) {
                // Try the next URI or fallback.
            }
        }

        // Some OEM MediaStore providers rename the file first and then throw during validation; verify before failing.
        if (queryName(originalUri) == newName) {
            renameConsentAsked.clear()
            notifyLibraryChanged()
            return OpResult.Done
        }

        val oldFile = meta.filePath.takeIf { it.isNotBlank() }?.let(::File)
        val parentDir = oldFile?.parentFile
        if (oldFile != null && parentDir != null) {
            val destFile = File(parentDir, newName)
            if (destFile.exists() && !oldFile.exists()) {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(oldFile.absolutePath, destFile.absolutePath),
                    null,
                    null,
                )
                renameConsentAsked.clear()
                notifyLibraryChanged()
                return OpResult.Done
            }
            if (oldFile.exists() && !destFile.exists() &&
                runCatching { oldFile.renameTo(destFile) }.getOrDefault(false)
            ) {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(oldFile.absolutePath, destFile.absolutePath),
                    null,
                    null,
                )
                renameConsentAsked.clear()
                notifyLibraryChanged()
                return OpResult.Done
            }
        }

        renameConsentAsked.clear()
        val isDownload = meta.relativePath.startsWith("Download", ignoreCase = true)
        return OpResult.Failed(
            if (isDownload) {
                "Android doesn't allow renaming files directly inside Download. Move it to Music or Movies first."
            } else {
                "This file can't be renamed in its current folder."
            },
        )
    }

    // ---- Folders, Albums, Copy & Move ----

    private fun readCustomFolders(type: MediaType): List<MediaFolderOption> {
        val customKey = customPrefKey(type)
        val rawSet = folderPrefs.getStringSet(customKey, emptySet()).orEmpty()
        return rawSet.mapNotNull { raw ->
            val rel = formatRelativePath(raw)
            if (rel.isBlank()) return@mapNotNull null
            val trimmed = rel.trimEnd('/')
            val name = trimmed.substringAfterLast('/', trimmed).ifBlank { trimmed }
            MediaFolderOption(
                name = name,
                relativePath = rel,
                itemCount = 0,
                isCustom = true,
            )
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    private fun emitCustomFolders(type: MediaType) {
        val updated = readCustomFolders(type)
        if (type == MediaType.VIDEO) {
            customVideoFolders.value = updated
        } else {
            customAudioFolders.value = updated
        }
    }

    private fun saveCustomSet(type: MediaType, set: Set<String>) {
        folderPrefs.edit().putStringSet(customPrefKey(type), HashSet(set)).apply()
        emitCustomFolders(type)
    }

    @Suppress("DEPRECATION")
    suspend fun listFolders(type: MediaType): List<MediaFolderOption> = withContext(Dispatchers.IO) {
        val collection = if (type == MediaType.VIDEO) {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val hasQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.MediaColumns.DATA)
            if (hasQ) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()

        val counts = LinkedHashMap<String, Int>()
        val originalPathByKey = LinkedHashMap<String, String>()

        resolver.query(collection, projection, null, null, null)?.use { c ->
            val dataCol = c.getColumnIndex(MediaStore.MediaColumns.DATA)
            val relCol = if (hasQ) c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1
            while (c.moveToNext()) {
                val filePath = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                val rawRel = if (relCol >= 0) c.getString(relCol).orEmpty() else ""
                val rel = normalizeRelativePath(rawRel, filePath)
                if (rel.isNotBlank() && isValidDestination(type, rel)) {
                    val key = rel.trimEnd('/').lowercase(Locale.ROOT)
                    counts[key] = (counts[key] ?: 0) + 1
                    originalPathByKey.putIfAbsent(key, rel)
                }
            }
        }

        // Always offer the standard root + JoyIT folder so there's at least one clean place to pick.
        val defaults = if (type == MediaType.VIDEO) {
            listOf("Movies/", "Movies/JoyIT/")
        } else {
            listOf("Music/", "Music/JoyIT/Audios/")
        }
        defaults.forEach { rel ->
            val key = rel.trimEnd('/').lowercase(Locale.ROOT)
            originalPathByKey.putIfAbsent(key, rel)
        }

        val customKey = customPrefKey(type)
        val customPaths = folderPrefs.getStringSet(customKey, emptySet()).orEmpty()
        val customKeys = HashSet<String>()
        customPaths.forEach { raw ->
            val rel = formatRelativePath(raw)
            if (rel.isNotBlank()) {
                val key = rel.trimEnd('/').lowercase(Locale.ROOT)
                customKeys += key
                originalPathByKey.putIfAbsent(key, rel)
            }
        }

        originalPathByKey.entries.map { (key, rel) ->
            val trimmed = rel.trimEnd('/')
            val name = trimmed.substringAfterLast('/', trimmed).ifBlank { trimmed }
            MediaFolderOption(
                name = name,
                relativePath = rel,
                itemCount = counts[key] ?: 0,
                isCustom = key in customKeys,
            )
        }.sortedWith(compareBy<MediaFolderOption>({ !it.isCustom }, { it.name.lowercase(Locale.ROOT) }))
    }

    suspend fun createCustomFolder(type: MediaType, rawName: String): Result<MediaFolderOption> =
        withContext(Dispatchers.IO) {
            val clean = sanitizeFolderName(rawName)
            if (clean.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Album name can't be empty."))
            }
            val root = rootDirectoryFor(type)
            val relativePath = "$root/$clean/"
            val existing = folderPrefs.getStringSet(customPrefKey(type), emptySet()).orEmpty()
            if (existing.any { it.equals(relativePath, ignoreCase = true) }) {
                return@withContext Result.failure(IllegalArgumentException("An album named \"$clean\" already exists."))
            }

            val updated = existing.toMutableSet()
            updated += relativePath
            saveCustomSet(type, updated)

            // Best-effort create on disk so file managers see it too.
            runCatching {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(root), clean)
                if (!dir.exists()) dir.mkdirs()
            }

            Result.success(
                MediaFolderOption(
                    name = clean,
                    relativePath = relativePath,
                    itemCount = 0,
                    isCustom = true,
                ),
            )
        }

    @Suppress("DEPRECATION")
    suspend fun renameCustomFolder(
        type: MediaType,
        oldRelativePath: String,
        rawNewName: String,
    ): Result<MediaFolderOption> = withContext(Dispatchers.IO) {
        val clean = sanitizeFolderName(rawNewName)
        if (clean.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Album name can't be empty."))
        }
        val formattedOld = formatRelativePath(oldRelativePath)
        val trimmed = formattedOld.trimEnd('/')
        val parent = trimmed.substringBeforeLast('/', "")
        val root = rootDirectoryFor(type)
        val newRelativePath = if (parent.isNotBlank()) "$parent/$clean/" else "$root/$clean/"

        val existing = folderPrefs.getStringSet(customPrefKey(type), emptySet()).orEmpty()
        if (!newRelativePath.equals(formattedOld, ignoreCase = true) &&
            existing.any { it.equals(newRelativePath, ignoreCase = true) }
        ) {
            return@withContext Result.failure(IllegalArgumentException("An album named \"$clean\" already exists."))
        }

        val updated = existing.filterNot { it.equals(formattedOld, ignoreCase = true) }.toMutableSet()
        updated += newRelativePath
        saveCustomSet(type, updated)

        runCatching {
            val oldDir = File(Environment.getExternalStorageDirectory(), formattedOld.trimEnd('/'))
            val newDir = File(Environment.getExternalStorageDirectory(), newRelativePath.trimEnd('/'))
            if (oldDir.exists() && oldDir.isDirectory && oldDir.listFiles().isNullOrEmpty() && !newDir.exists()) {
                oldDir.renameTo(newDir)
            } else if (!newDir.exists()) {
                newDir.mkdirs()
            }
        }

        Result.success(
            MediaFolderOption(
                name = clean,
                relativePath = newRelativePath,
                itemCount = 0,
                isCustom = true,
            ),
        )
    }

    @Suppress("DEPRECATION")
    suspend fun deleteCustomFolder(type: MediaType, relativePath: String): Boolean = withContext(Dispatchers.IO) {
        val formatted = formatRelativePath(relativePath)
        val existing = folderPrefs.getStringSet(customPrefKey(type), emptySet()).orEmpty()
        val updated = existing.filterNot { it.equals(formatted, ignoreCase = true) }.toSet()
        saveCustomSet(type, updated)

        runCatching {
            val dir = File(Environment.getExternalStorageDirectory(), formatted.trimEnd('/'))
            if (dir.exists() && dir.isDirectory && dir.listFiles().isNullOrEmpty()) {
                dir.delete()
            }
        }
        true
    }

    @Suppress("DEPRECATION")
    suspend fun cleanupCustomFolderByName(type: MediaType, name: String): Boolean = withContext(Dispatchers.IO) {
        val existing = folderPrefs.getStringSet(customPrefKey(type), emptySet()).orEmpty()
        val removed = ArrayList<String>()
        val kept = existing.filterTo(HashSet()) { raw ->
            val folderName = formatRelativePath(raw).trimEnd('/').substringAfterLast('/')
            val match = folderName.equals(name, ignoreCase = true)
            if (match) removed += raw
            !match
        }
        if (removed.isNotEmpty()) {
            saveCustomSet(type, kept)
            removed.forEach { raw ->
                runCatching {
                    val dir = File(Environment.getExternalStorageDirectory(), formatRelativePath(raw).trimEnd('/'))
                    if (dir.exists() && dir.isDirectory && dir.listFiles().isNullOrEmpty()) {
                        dir.delete()
                    }
                }
            }
            true
        } else {
            false
        }
    }

    @Suppress("DEPRECATION")
    suspend fun renameVideoFolder(
        targets: List<MediaTarget>,
        oldFolderName: String,
        rawNewName: String,
    ): OpResult = withContext(Dispatchers.IO) {
        val clean = sanitizeFolderName(rawNewName)
        if (clean.isBlank()) return@withContext OpResult.Failed("Album name can't be empty.")
        if (clean == oldFolderName) return@withContext OpResult.Done
        if (targets.isEmpty()) return@withContext OpResult.Failed("No videos found in this album.")

        val firstRel = queryRelativePath(targets.first().uri.toUri())
        val trimmed = firstRel.trimEnd('/')
        val parent = trimmed.substringBeforeLast('/', "")
        val candidate = if (parent.isNotBlank()) "$parent/$clean/" else "${Environment.DIRECTORY_MOVIES}/$clean/"
        val destRel = if (isValidDestination(MediaType.VIDEO, candidate)) {
            candidate
        } else {
            "${Environment.DIRECTORY_MOVIES}/$clean/"
        }

        if (destRel.equals(firstRel, ignoreCase = true)) {
            return@withContext OpResult.Failed("Please choose a different folder name.")
        }

        val result = moveToFolder(targets, destRel)
        if (result is OpResult.Done) {
            if (firstRel.isNotBlank()) {
                val existing = folderPrefs.getStringSet(KEY_VIDEO_FOLDERS, emptySet()).orEmpty()
                if (existing.any { it.equals(firstRel, ignoreCase = true) }) {
                    val updated = existing.filterNot { it.equals(firstRel, ignoreCase = true) }.toMutableSet()
                    updated += destRel
                    saveCustomSet(MediaType.VIDEO, updated)
                }
                runCatching {
                    val oldDir = File(Environment.getExternalStorageDirectory(), firstRel.trimEnd('/'))
                    if (oldDir.exists() && oldDir.isDirectory && oldDir.listFiles().isNullOrEmpty()) {
                        oldDir.delete()
                    }
                }
            }
            notifyLibraryChanged()
        }
        result
    }

    suspend fun renameAudioAlbum(
        targets: List<MediaTarget>,
        oldAlbumName: String,
        rawNewName: String,
    ): OpResult = withContext(Dispatchers.IO) {
        val clean = rawNewName.trim()
        if (clean.isBlank()) return@withContext OpResult.Failed("Album name can't be empty.")
        if (clean == oldAlbumName) return@withContext OpResult.Done
        if (targets.isEmpty()) return@withContext OpResult.Failed("No songs found in this album.")

        val consentUris = ArrayList<Uri>()
        var updatedCount = 0

        for (target in targets) {
            val uri = target.uri.toUri()
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.ALBUM, clean)
            }
            try {
                val updated = resolver.update(uri, values, null, null)
                if (updated > 0) updatedCount++
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    consentUris += uri
                } else {
                    consentFor(e, listOf(uri))?.let {
                        return@withContext OpResult.NeedsConsent(it, rerun = true)
                    }
                    return@withContext OpResult.Failed("JoyIT is not allowed to rename this album.")
                }
            } catch (_: IllegalArgumentException) {
                // Skip items MediaStore refuses to tag-edit.
            } catch (_: IllegalStateException) {
                // Skip transient item errors.
            }
        }

        if (consentUris.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext OpResult.NeedsConsent(
                MediaStore.createWriteRequest(resolver, consentUris).intentSender,
                rerun = true,
            )
        }

        if (updatedCount == 0) {
            return@withContext OpResult.Failed("Could not rename this album.")
        }

        // If the old album name matched a custom folder, keep its entry in sync too.
        val matchingCustom = readCustomFolders(MediaType.AUDIO)
            .firstOrNull { it.name.equals(oldAlbumName, ignoreCase = true) }
        if (matchingCustom != null) {
            renameCustomFolder(MediaType.AUDIO, matchingCustom.relativePath, clean)
        }

        notifyLibraryChanged()
        OpResult.Done
    }

    suspend fun copyToFolder(targets: List<MediaTarget>, destRelativePath: String): OpResult =
        withContext(Dispatchers.IO) {
            val destRel = formatRelativePath(destRelativePath)
            if (destRel.isBlank()) return@withContext OpResult.Failed("Invalid destination folder.")

            for (target in targets) {
                val copied = copySingle(target, destRel)
                if (copied !is OpResult.Done) return@withContext copied
            }
            notifyLibraryChanged()
            OpResult.Done
        }

    suspend fun moveToFolder(targets: List<MediaTarget>, destRelativePath: String): OpResult =
        withContext(Dispatchers.IO) {
            val destRel = formatRelativePath(destRelativePath)
            if (destRel.isBlank()) return@withContext OpResult.Failed("Invalid destination folder.")

            val pendingTargets = targets.filter { target ->
                val currentRel = queryRelativePath(target.uri.toUri())
                !currentRel.equals(destRel, ignoreCase = true)
            }
            if (pendingTargets.isEmpty()) {
                return@withContext OpResult.Failed("Already in this folder.")
            }

            val consentUris = ArrayList<Uri>()
            val customAlbumName = customAudioAlbumName(destRel)

            // Android 11+ fast in-place move when destination is allowed inside the same MediaStore collection.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val remainingForFallback = ArrayList<MediaTarget>()
                for (target in pendingTargets) {
                    val uri = target.uri.toUri()
                    if (isSameCollectionRelAllowed(target.type, destRel)) {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.RELATIVE_PATH, destRel)
                            if (target.type == MediaType.AUDIO && customAlbumName != null) {
                                put(MediaStore.Audio.Media.ALBUM, customAlbumName)
                            }
                        }
                        try {
                            val updated = resolver.update(uri, values, null, null)
                            if (updated <= 0) remainingForFallback += target
                        } catch (e: SecurityException) {
                            consentUris += uri
                        } catch (e: IllegalArgumentException) {
                            // Some devices forbid updating ALBUM along with RELATIVE_PATH; retry RELATIVE_PATH only.
                            if (target.type == MediaType.AUDIO && customAlbumName != null) {
                                val fallbackValues = ContentValues().apply {
                                    put(MediaStore.MediaColumns.RELATIVE_PATH, destRel)
                                }
                                try {
                                    val updated = resolver.update(uri, fallbackValues, null, null)
                                    if (updated <= 0) remainingForFallback += target
                                } catch (_: Exception) {
                                    remainingForFallback += target
                                }
                            } else {
                                remainingForFallback += target
                            }
                        } catch (e: IllegalStateException) {
                            remainingForFallback += target
                        }
                    } else {
                        remainingForFallback += target
                    }
                }

                if (consentUris.isNotEmpty()) {
                    return@withContext OpResult.NeedsConsent(
                        MediaStore.createWriteRequest(resolver, consentUris).intentSender,
                        rerun = true,
                    )
                }

                if (remainingForFallback.isEmpty()) {
                    notifyLibraryChanged()
                    return@withContext OpResult.Done
                }

                // Cross-collection move (e.g. Download <-> Music/Movies): request write consent up-front if needed,
                // so we never create a copy and then fail to delete the original.
                val probeConsent = ArrayList<Uri>()
                for (target in remainingForFallback) {
                    val uri = target.uri.toUri()
                    val name = queryName(uri) ?: continue
                    try {
                        resolver.update(
                            uri,
                            ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, name) },
                            null,
                            null,
                        )
                    } catch (e: SecurityException) {
                        probeConsent += uri
                    } catch (_: Exception) {
                        // Ignore non-permission probe errors; handle below.
                    }
                }
                if (probeConsent.isNotEmpty()) {
                    return@withContext OpResult.NeedsConsent(
                        MediaStore.createWriteRequest(resolver, probeConsent).intentSender,
                        rerun = true,
                    )
                }

                for (target in remainingForFallback) {
                    val copied = copySingle(target, destRel)
                    if (copied !is OpResult.Done) return@withContext copied
                    try {
                        resolver.delete(target.uri.toUri(), null, null)
                    } catch (e: SecurityException) {
                        consentFor(e, listOf(target.uri.toUri()))?.let {
                            return@withContext OpResult.NeedsConsent(it, rerun = false)
                        }
                        return@withContext OpResult.Failed("Copied, but could not remove original file.")
                    }
                }
                notifyLibraryChanged()
                return@withContext OpResult.Done
            }

            // Android 10 (Q) or pre-Q
            for (target in pendingTargets) {
                val uri = target.uri.toUri()
                val copied = copySingle(target, destRel)
                if (copied !is OpResult.Done) return@withContext copied
                try {
                    resolver.delete(uri, null, null)
                } catch (e: SecurityException) {
                    consentFor(e, listOf(uri))?.let {
                        return@withContext OpResult.NeedsConsent(it, rerun = false)
                    }
                    return@withContext OpResult.Failed("Copied, but could not remove original file.")
                }
            }
            notifyLibraryChanged()
            OpResult.Done
        }

    @Suppress("DEPRECATION")
    private fun copySingle(target: MediaTarget, destRel: String): OpResult {
        val sourceUri = target.uri.toUri()
        val info = querySourceMeta(sourceUri, target.type)
            ?: return OpResult.Failed("The file \"${target.title}\" was not found.")

        val uniqueName = buildNonCollidingName(info.displayName, info.relativePath.equals(destRel, ignoreCase = true))

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return copyLegacy(sourceUri, uniqueName, info.mimeType, destRel)
        }

        val collection = when {
            destRel.startsWith("Download", ignoreCase = true) ->
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            target.type == MediaType.VIDEO ->
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            else ->
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val customAlbum = if (target.type == MediaType.AUDIO) customAudioAlbumName(destRel) else null

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, uniqueName)
            put(MediaStore.MediaColumns.MIME_TYPE, info.mimeType.ifBlank { target.mimeType.ifBlank { "*/*" } })
            put(MediaStore.MediaColumns.RELATIVE_PATH, destRel)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
            if (target.type == MediaType.AUDIO && !destRel.startsWith("Download", ignoreCase = true)) {
                info.artist?.let { put(MediaStore.Audio.Media.ARTIST, it) }
                (customAlbum ?: info.album)?.let { put(MediaStore.Audio.Media.ALBUM, it) }
            }
        }

        val destUri = try {
            resolver.insert(collection, values)
        } catch (e: Exception) {
            return OpResult.Failed(e.message ?: "Could not create file in $destRel.")
        } ?: return OpResult.Failed("Could not create file in $destRel.")

        return try {
            val input = resolver.openInputStream(sourceUri) ?: throw IOException("Can't read source file")
            val output = resolver.openOutputStream(destUri) ?: throw IOException("Can't open destination file")
            input.use { src -> output.use { dst -> src.copyTo(dst) } }

            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(destUri, values, null, null)
            OpResult.Done
        } catch (e: Exception) {
            runCatching { resolver.delete(destUri, null, null) }
            OpResult.Failed(e.message ?: "Copy failed.")
        }
    }

    @Suppress("DEPRECATION")
    private fun copyLegacy(sourceUri: Uri, displayName: String, mimeType: String, destRel: String): OpResult {
        return try {
            val destDir = File(Environment.getExternalStorageDirectory(), destRel.trimEnd('/'))
            if (!destDir.exists() && !destDir.mkdirs()) {
                return OpResult.Failed("Could not create folder ${destDir.name}.")
            }
            var destFile = File(destDir, displayName)
            if (destFile.exists()) {
                val base = displayName.substringBeforeLast('.', displayName)
                val ext = displayName.substringAfterLast('.', "")
                var idx = 1
                while (destFile.exists()) {
                    val candidate = if (ext.isEmpty()) "$base ($idx)" else "$base ($idx).$ext"
                    destFile = File(destDir, candidate)
                    idx++
                }
            }
            val input = resolver.openInputStream(sourceUri) ?: throw IOException("Can't read source file")
            input.use { src ->
                FileOutputStream(destFile).use { dst -> src.copyTo(dst) }
            }
            MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), arrayOf(mimeType), null)
            OpResult.Done
        } catch (e: Exception) {
            OpResult.Failed(e.message ?: "Copy failed.")
        }
    }

    private data class SourceMeta(
        val displayName: String,
        val mimeType: String,
        val relativePath: String,
        val artist: String?,
        val album: String?,
    )

    @Suppress("DEPRECATION")
    private fun querySourceMeta(uri: Uri, type: MediaType): SourceMeta? {
        val hasQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATA)
            if (hasQ) add(MediaStore.MediaColumns.RELATIVE_PATH)
            if (type == MediaType.AUDIO) {
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
            }
        }.toTypedArray()

        return resolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeIdx = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
            val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
            val relIdx = if (hasQ) c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1
            val name = if (nameIdx >= 0) c.getString(nameIdx).orEmpty() else ""
            val mime = if (mimeIdx >= 0) c.getString(mimeIdx).orEmpty() else ""
            val data = if (dataIdx >= 0) c.getString(dataIdx).orEmpty() else ""
            val rawRel = if (relIdx >= 0) c.getString(relIdx).orEmpty() else ""
            val artist = if (type == MediaType.AUDIO) {
                val artistIdx = c.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                if (artistIdx >= 0) {
                    c.getString(artistIdx)?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
                } else null
            } else null
            val album = if (type == MediaType.AUDIO) {
                val albumIdx = c.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                if (albumIdx >= 0) {
                    c.getString(albumIdx)?.takeIf { it.isNotBlank() && it != MediaStore.UNKNOWN_STRING }
                } else null
            } else null
            SourceMeta(
                displayName = name.ifBlank { "media" },
                mimeType = mime,
                relativePath = normalizeRelativePath(rawRel, data),
                artist = artist,
                album = album,
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun queryRelativePath(uri: Uri): String {
        val hasQ = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.MediaColumns.DATA)
            if (hasQ) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()
        return resolver.query(uri, projection, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use ""
            val dataIdx = c.getColumnIndex(MediaStore.MediaColumns.DATA)
            val relIdx = if (hasQ) c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1
            val data = if (dataIdx >= 0) c.getString(dataIdx).orEmpty() else ""
            val rawRel = if (relIdx >= 0) c.getString(relIdx).orEmpty() else ""
            normalizeRelativePath(rawRel, data)
        }.orEmpty()
    }

    private fun customAudioAlbumName(destRel: String): String? {
        val customPaths = folderPrefs.getStringSet(KEY_AUDIO_FOLDERS, emptySet()).orEmpty()
        val matched = customPaths.firstOrNull { formatRelativePath(it).equals(destRel, ignoreCase = true) }
            ?: return null
        return formatRelativePath(matched).trimEnd('/').substringAfterLast('/').takeIf { it.isNotBlank() }
    }

    private fun sanitizeFolderName(rawName: String): String =
        rawName.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim('.')

    private fun rootDirectoryFor(type: MediaType): String =
        if (type == MediaType.VIDEO) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC

    private fun buildNonCollidingName(displayName: String, sameFolder: Boolean): String {
        if (!sameFolder) return displayName
        val base = displayName.substringBeforeLast('.', displayName)
        val ext = displayName.substringAfterLast('.', "")
        return if (ext.isEmpty()) "$base (Copy)" else "$base (Copy).$ext"
    }

    private fun isValidDestination(type: MediaType, relativePath: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        val lower = relativePath.trimStart('/').lowercase(Locale.ROOT)
        if (lower.startsWith("download")) return true
        return isSameCollectionRelAllowed(type, relativePath)
    }

    private fun isSameCollectionRelAllowed(type: MediaType, relativePath: String): Boolean {
        val root = relativePath.trim('/').substringBefore('/').lowercase(Locale.ROOT)
        return if (type == MediaType.VIDEO) {
            root == "movies" || root == "dcim"
        } else {
            root in setOf("music", "podcasts", "audiobooks", "alarms", "notifications", "ringtones", "recordings")
        }
    }

    private fun normalizeRelativePath(rawRel: String, filePath: String): String {
        val clean = rawRel.trim().replace('\\', '/')
        if (clean.isNotBlank()) return formatRelativePath(clean)
        val parent = File(filePath).parent ?: return ""
        val marker = "/storage/emulated/0/"
        val idx = parent.indexOf(marker, ignoreCase = true)
        if (idx >= 0) {
            val sub = parent.substring(idx + marker.length).trim('/')
            return if (sub.isBlank()) "" else "$sub/"
        }
        return ""
    }

    private fun formatRelativePath(path: String): String {
        val clean = path.trim().replace('\\', '/').trim('/')
        return if (clean.isBlank()) "" else "$clean/"
    }

    private fun customPrefKey(type: MediaType): String =
        if (type == MediaType.VIDEO) KEY_VIDEO_FOLDERS else KEY_AUDIO_FOLDERS

    // ---- Delete, restore ----

    /** Android 11+: moves to the system trash (kept 30 days). Older Android: deletes for good. */
    suspend fun moveToTrash(targets: List<MediaTarget>): OpResult = withContext(Dispatchers.IO) {
        val uris = targets.map { it.uri.toUri() }.distinct()
        if (uris.isEmpty()) {
            return@withContext OpResult.Failed("No files found to move to Recycle bin.")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                OpResult.NeedsConsent(
                    MediaStore.createTrashRequest(resolver, uris, true).intentSender,
                    rerun = false,
                )
            } catch (e: Exception) {
                OpResult.Failed(e.message ?: "Could not move selected items to Recycle bin.")
            }
        } else {
            deleteDirect(uris)
        }
    }

    suspend fun restore(targets: List<MediaTarget>): OpResult = withContext(Dispatchers.IO) {
        val uris = targets.map { it.uri.toUri() }.distinct()
        if (uris.isEmpty()) {
            return@withContext OpResult.Failed("No files selected to restore.")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                OpResult.NeedsConsent(
                    MediaStore.createTrashRequest(resolver, uris, false).intentSender,
                    rerun = false,
                )
            } catch (e: Exception) {
                OpResult.Failed(e.message ?: "Could not restore selected items.")
            }
        } else {
            OpResult.Failed("This Android version has no recycle bin.")
        }
    }

    suspend fun deleteForever(targets: List<MediaTarget>): OpResult = withContext(Dispatchers.IO) {
        val uris = targets.map { it.uri.toUri() }.distinct()
        if (uris.isEmpty()) {
            return@withContext OpResult.Failed("No files selected to delete.")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                OpResult.NeedsConsent(
                    MediaStore.createDeleteRequest(resolver, uris).intentSender,
                    rerun = false,
                )
            } catch (e: Exception) {
                OpResult.Failed(e.message ?: "Could not delete selected items.")
            }
        } else {
            deleteDirect(uris)
        }
    }

    private fun deleteDirect(uris: List<Uri>): OpResult =
        try {
            uris.forEach { resolver.delete(it, null, null) }
            notifyLibraryChanged()
            OpResult.Done
        } catch (e: SecurityException) {
            consentFor(e, uris)?.let { OpResult.NeedsConsent(it, rerun = true) }
                ?: OpResult.Failed("JoyIT is not allowed to delete this file.")
        }

    private fun consentFor(error: SecurityException, uris: List<Uri>): IntentSender? = runCatching {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
                MediaStore.createWriteRequest(resolver, uris).intentSender

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && error is RecoverableSecurityException ->
                error.userAction.actionIntent.intentSender

            else -> null
        }
    }.getOrNull()

    // ---- Recycle bin ----

    suspend fun listTrashed(): List<TrashedItem> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@withContext emptyList()
        val videos = queryTrashedCollection(
            collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL),
            itemUriBase = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            type = MediaType.VIDEO,
        )
        val audios = queryTrashedCollection(
            collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL),
            itemUriBase = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            type = MediaType.AUDIO,
        )
        (videos + audios).sortedBy { it.daysLeft }
    }

    private fun queryTrashedCollection(
        collection: Uri,
        itemUriBase: Uri,
        type: MediaType,
    ): List<TrashedItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        val deduped = LinkedHashMap<Long, TrashedItem>()

        // Pass 1: standard MATCH_ONLY query
        val matchOnlyArgs = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
        }
        runQueryTrashed(collection, itemUriBase, type, matchOnlyArgs, deduped)

        // Pass 2: fallback MATCH_INCLUDE + IS_TRASHED = 1 for OEM MediaStore variants
        val matchIncludeArgs = Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "${MediaStore.MediaColumns.IS_TRASHED} = 1",
            )
        }
        runQueryTrashed(collection, itemUriBase, type, matchIncludeArgs, deduped)

        return deduped.values.toList()
    }

    private fun runQueryTrashed(
        collection: Uri,
        itemUriBase: Uri,
        type: MediaType,
        args: Bundle,
        out: MutableMap<Long, TrashedItem>,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.RELATIVE_PATH,
            MediaStore.MediaColumns.DATE_EXPIRES,
        )
        val nowSeconds = System.currentTimeMillis() / 1000
        runCatching {
            resolver.query(collection, projection, args, null)?.use { c ->
                val idCol = c.getColumnIndex(MediaStore.MediaColumns._ID)
                if (idCol < 0) return@use
                val nameCol = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeCol = c.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val mimeCol = c.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                val pathCol = c.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                val expiresCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_EXPIRES)

                while (c.moveToNext()) {
                    val id = c.getLong(idCol)
                    if (out.containsKey(id)) continue
                    val expires = if (expiresCol >= 0 && !c.isNull(expiresCol)) c.getLong(expiresCol) else 0L
                    val daysLeft = if (expires > 0L) {
                        ceil((expires - nowSeconds) / 86_400.0).toInt().coerceIn(0, 30)
                    } else {
                        30
                    }
                    val name = if (nameCol >= 0 && !c.isNull(nameCol)) c.getString(nameCol).orEmpty() else ""
                    val folder = if (pathCol >= 0 && !c.isNull(pathCol)) {
                        c.getString(pathCol).orEmpty().trimEnd('/')
                    } else ""
                    val sizeBytes = if (sizeCol >= 0 && !c.isNull(sizeCol)) c.getLong(sizeCol) else 0L
                    val mimeType = if (mimeCol >= 0 && !c.isNull(mimeCol)) c.getString(mimeCol).orEmpty() else ""

                    out[id] = TrashedItem(
                        type = type,
                        id = id,
                        uri = ContentUris.withAppendedId(itemUriBase, id).toString(),
                        name = name.ifBlank { "Untitled" },
                        folder = folder,
                        sizeBytes = sizeBytes,
                        daysLeft = daysLeft,
                        mimeType = mimeType,
                    )
                }
            }
        }
    }
}