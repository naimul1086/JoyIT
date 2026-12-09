package com.example.joyit.data.lyrics

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

private const val OFFSET_PREFS = "joyit_lyrics_offsets"

enum class LyricsSource(val label: String) {
    NONE(""),
    CUSTOM_SAVED("Saved lyrics"),
    LRC_FILE("Local .lrc file"),
    EMBEDDED_TAG("Embedded in audio"),
}

data class LyricLine(
    val timestampMs: Long?,
    val text: String,
)

data class LyricsDocument(
    val lines: List<LyricLine> = emptyList(),
    val isSynced: Boolean = false,
    val source: LyricsSource = LyricsSource.NONE,
    val rawText: String = "",
) {
    val isEmpty: Boolean get() = lines.isEmpty()

    companion object {
        val Empty = LyricsDocument()
    }
}

data class DeviceLyricsFile(
    val uri: Uri,
    val displayName: String,
    val folderName: String,
    val sizeBytes: Long,
    val extension: String,
    val isBestMatch: Boolean = false,
)

@Singleton
class OfflineLyricsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val supportedLyricsExts = setOf("lrc", "srt", "vtt", "txt", "ass", "ssa")

    private val lyricsDir: File by lazy {
        File(context.filesDir, "lyrics").apply { mkdirs() }
    }
    private val offsetPrefs by lazy {
        context.applicationContext.getSharedPreferences(OFFSET_PREFS, Context.MODE_PRIVATE)
    }

    suspend fun loadForTrack(mediaId: String, uri: String, title: String = ""): LyricsDocument =
        withContext(Dispatchers.IO) {
            val customFile = customFileFor(mediaId, uri)
            if (customFile.exists()) {
                val raw = runCatching { customFile.readText(StandardCharsets.UTF_8) }.getOrNull().orEmpty()
                if (raw.isNotBlank()) {
                    return@withContext LrcParser.parse(raw, LyricsSource.CUSTOM_SAVED)
                }
            }

            if (uri.isNotBlank()) {
                val parsedUri = runCatching { Uri.parse(uri) }.getOrNull()
                if (parsedUri != null) {
                    val filePath = resolveFilePath(parsedUri)
                    if (!filePath.isNullOrBlank()) {
                        val audioFile = File(filePath)
                        val siblingLrc = File(audioFile.parentFile, "${audioFile.nameWithoutExtension}.lrc")
                        if (siblingLrc.exists() && siblingLrc.canRead()) {
                            val raw = runCatching { decodeLyricsBytes(siblingLrc.readBytes()) }.getOrNull().orEmpty()
                            if (raw.isNotBlank()) {
                                return@withContext LrcParser.parse(raw, LyricsSource.LRC_FILE)
                            }
                        }
                        val embedded = readEmbeddedLyrics(audioFile)
                        if (!embedded.isNullOrBlank()) {
                            return@withContext LrcParser.parse(embedded, LyricsSource.EMBEDDED_TAG)
                        }
                    }

                    findLrcInMediaStore(title)?.let { raw ->
                        return@withContext LrcParser.parse(raw, LyricsSource.LRC_FILE)
                    }

                    val mmrLyrics = readLyricsViaRetriever(parsedUri)
                    if (!mmrLyrics.isNullOrBlank()) {
                        return@withContext LrcParser.parse(mmrLyrics, LyricsSource.EMBEDDED_TAG)
                    }
                }
            }

            LyricsDocument.Empty
        }

    suspend fun scanDeviceLyrics(trackTitle: String): List<DeviceLyricsFile> = withContext(Dispatchers.IO) {
        val found = ArrayList<DeviceLyricsFile>()
        val seenKeys = HashSet<String>()
        val tokens = tokenizeTitle(trackTitle)

        runCatching {
            val collection = MediaStore.Files.getContentUri("external")
            val hasRelPath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            val projection = buildList {
                add(MediaStore.Files.FileColumns._ID)
                add(MediaStore.Files.FileColumns.DISPLAY_NAME)
                add(MediaStore.Files.FileColumns.SIZE)
                add(MediaStore.Files.FileColumns.DATE_MODIFIED)
                if (hasRelPath) add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                add(MediaStore.Files.FileColumns.DATA)
            }.toTypedArray()

            val selection = supportedLyricsExts.joinToString(" OR ") {
                "LOWER(${MediaStore.Files.FileColumns.DISPLAY_NAME}) LIKE '%.$it'"
            }

            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                val relCol = if (hasRelPath) cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH) else -1
                val dataCol = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)

                while (cursor.moveToNext() && found.size < 400) {
                    val id = if (idCol >= 0) cursor.getLong(idCol) else continue
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null
                    val resolvedName = name.ifBlank { dataPath?.let { File(it).name }.orEmpty() }
                    val ext = resolvedName.substringAfterLast('.', "").lowercase()
                    if (ext !in supportedLyricsExts) continue

                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                    if (size <= 0L || size > 2 * 1024 * 1024L) continue
                    if (ext == "txt" && !looksLikeLyricsFile(resolvedName, dataPath)) continue
                    if (!seenKeys.add("${resolvedName.lowercase()}|$size")) continue

                    val relFolder = when {
                        relCol >= 0 -> cursor.getString(relCol)?.trimEnd('/')?.substringAfterLast('/')
                        !dataPath.isNullOrBlank() -> File(dataPath).parentFile?.name
                        else -> null
                    }.orEmpty().ifBlank { "Storage" }

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val fileUri = if (!dataPath.isNullOrBlank() && File(dataPath).canRead()) {
                        Uri.fromFile(File(dataPath))
                    } else {
                        contentUri
                    }

                    found += DeviceLyricsFile(
                        uri = fileUri,
                        displayName = resolvedName,
                        folderName = relFolder,
                        sizeBytes = size,
                        extension = ext.uppercase(),
                        isBestMatch = isMatch(resolvedName, tokens),
                    )
                }
            }
        }

        runCatching {
            val root = Environment.getExternalStorageDirectory()
            if (root != null && root.exists()) {
                val rootsToWalk = listOf(
                    File(root, "Lyrics"),
                    File(root, "Music"),
                    File(root, "Download"),
                    File(root, "Downloads"),
                    File(root, "Documents"),
                    File(root, "Subtitles"),
                    File(root, "Telegram"),
                    root,
                )
                val visitedDirs = HashSet<String>()
                rootsToWalk.forEach { dir ->
                    if (dir.exists() && dir.isDirectory) {
                        walkForLyrics(dir, if (dir == root) 2 else 4, visitedDirs, seenKeys, tokens, found)
                    }
                }
            }
        }

        found.sortedWith(
            compareByDescending<DeviceLyricsFile> { it.isBestMatch }
                .thenBy { if (it.extension == "LRC") 0 else 1 }
                .thenBy { it.displayName.lowercase() },
        )
    }

    private fun looksLikeLyricsFile(name: String, path: String?): Boolean {
        val n = name.lowercase()
        val p = path.orEmpty().lowercase()
        if (n.contains("lyric") || n.contains("lrc") || p.contains("lyric") || p.contains("music")) return true
        return false
    }

    private fun walkForLyrics(
        dir: File,
        depthLeft: Int,
        visitedDirs: MutableSet<String>,
        seenKeys: MutableSet<String>,
        tokens: List<String>,
        out: MutableList<DeviceLyricsFile>,
    ) {
        if (depthLeft < 0 || out.size >= 400) return
        val canonical = runCatching { dir.canonicalPath }.getOrNull() ?: return
        if (!visitedDirs.add(canonical)) return
        val nameLower = dir.name.lowercase()
        if (nameLower.startsWith(".") || nameLower == "android") return

        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                walkForLyrics(child, depthLeft - 1, visitedDirs, seenKeys, tokens, out)
            } else if (child.isFile && child.canRead()) {
                val ext = child.extension.lowercase()
                val size = child.length()
                if (ext in supportedLyricsExts && size in 1L..(2 * 1024 * 1024L)) {
                    if (ext == "txt" && !looksLikeLyricsFile(child.name, child.absolutePath)) continue
                    if (seenKeys.add("${child.name.lowercase()}|$size")) {
                        out += DeviceLyricsFile(
                            uri = Uri.fromFile(child),
                            displayName = child.name,
                            folderName = dir.name.ifBlank { "Storage" },
                            sizeBytes = size,
                            extension = ext.uppercase(),
                            isBestMatch = isMatch(child.name, tokens),
                        )
                    }
                }
            }
        }
    }

    suspend fun readLyricsFromUri(fileUri: Uri): String? = withContext(Dispatchers.IO) {
        val bytes = runCatching {
            if (fileUri.scheme == "file") {
                fileUri.path?.let { File(it).readBytes() }
            } else {
                context.contentResolver.openInputStream(fileUri)?.use { it.readBytes() }
            }
        }.getOrNull() ?: return@withContext null

        if (bytes.isEmpty()) return@withContext null
        decodeLyricsBytes(bytes).takeIf { it.isNotBlank() }
    }

    suspend fun saveCustomLyrics(mediaId: String, uri: String, rawText: String): LyricsDocument =
        withContext(Dispatchers.IO) {
            val cleaned = rawText.trim()
            val file = customFileFor(mediaId, uri)
            if (cleaned.isEmpty()) {
                if (file.exists()) file.delete()
                return@withContext LyricsDocument.Empty
            }
            file.writeText(cleaned, StandardCharsets.UTF_8)
            LrcParser.parse(cleaned, LyricsSource.CUSTOM_SAVED)
        }

    suspend fun saveSyncedLrc(
        mediaId: String,
        uri: String,
        lines: List<String>,
        timestampsMs: List<Long>,
    ): LyricsDocument = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        lines.zip(timestampsMs).filter { it.first.isNotBlank() }.forEach { (lineText, timeMs) ->
            val safe = timeMs.coerceAtLeast(0L)
            val min = safe / 60_000L
            val sec = (safe % 60_000L) / 1_000L
            val cs = (safe % 1_000L) / 10L
            sb.append(String.format("[%02d:%02d.%02d]%s\n", min, sec, cs, lineText.trim()))
        }
        val formatted = sb.toString().trim()
        val file = customFileFor(mediaId, uri)
        if (formatted.isEmpty()) {
            if (file.exists()) file.delete()
            return@withContext LyricsDocument.Empty
        }
        file.writeText(formatted, StandardCharsets.UTF_8)
        LrcParser.parse(formatted, LyricsSource.CUSTOM_SAVED)
    }

    suspend fun clearCustomLyrics(mediaId: String, uri: String) =
        withContext(Dispatchers.IO) {
            val file = customFileFor(mediaId, uri)
            if (file.exists()) file.delete()
        }

    suspend fun hasCustomLyrics(mediaId: String, uri: String): Boolean =
        withContext(Dispatchers.IO) { customFileFor(mediaId, uri).exists() }

    fun getOffsetMs(mediaId: String, uri: String): Long =
        offsetPrefs.getLong(trackKey(mediaId, uri), 0L)

    fun setOffsetMs(mediaId: String, uri: String, offsetMs: Long) {
        offsetPrefs.edit().putLong(trackKey(mediaId, uri), offsetMs.coerceIn(-15_000L, 15_000L)).apply()
    }

    private fun decodeLyricsBytes(bytes: ByteArray): String {
        val (charset: Charset, offset: Int) = when {
            bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() ->
                StandardCharsets.UTF_8 to 3
            bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() ->
                StandardCharsets.UTF_16LE to 2
            bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() ->
                StandardCharsets.UTF_16BE to 2
            else -> StandardCharsets.UTF_8 to 0
        }
        val text = String(bytes, offset, bytes.size - offset, charset)
        return if (text.contains('\uFFFD')) {
            String(bytes, offset, bytes.size - offset, StandardCharsets.ISO_8859_1)
        } else {
            text
        }
    }

    private fun tokenizeTitle(title: String): List<String> =
        title.lowercase().split(Regex("""[^a-z0-9]+"""))
            .filter { it.length >= 3 && it !in setOf("mp3", "m4a", "flac", "wav", "ogg", "opus", "official", "audio", "video") }

    private fun isMatch(fileName: String, titleTokens: List<String>): Boolean {
        if (titleTokens.isEmpty()) return false
        val lower = fileName.lowercase()
        val hits = titleTokens.count { lower.contains(it) }
        return hits >= minOf(2, titleTokens.size) || (titleTokens.first().length >= 4 && lower.contains(titleTokens.first()))
    }

    private fun findLrcInMediaStore(title: String): String? {
        val cleanTitle = title.trim().lowercase()
        if (cleanTitle.length < 3) return null
        return runCatching {
            val collection = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
            )
            context.contentResolver.query(
                collection,
                projection,
                "LOWER(${MediaStore.Files.FileColumns.DISPLAY_NAME}) LIKE '%.lrc'",
                null,
                null,
            )?.use { c ->
                val idCol = c.getColumnIndex(MediaStore.Files.FileColumns._ID)
                val nameCol = c.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                while (c.moveToNext()) {
                    val name = if (nameCol >= 0) c.getString(nameCol).orEmpty() else continue
                    val base = name.substringBeforeLast('.', "").lowercase()
                    if (base == cleanTitle || base.contains(cleanTitle)) {
                        val id = c.getLong(idCol)
                        val lrcUri = ContentUris.withAppendedId(collection, id)
                        val bytes = context.contentResolver.openInputStream(lrcUri)?.use { it.readBytes() }
                        if (bytes != null && bytes.isNotEmpty()) {
                            return@use decodeLyricsBytes(bytes)
                        }
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun customFileFor(mediaId: String, uri: String): File =
        File(lyricsDir, "${trackKey(mediaId, uri)}.lrc")

    private fun trackKey(mediaId: String, uri: String): String {
        val key = mediaId.ifBlank { uri }.ifBlank { "unknown" }
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun resolveFilePath(uri: Uri): String? {
        if (uri.scheme == "file") return uri.path
        if (uri.scheme != "content") return null
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DATA),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private fun readLyricsViaRetriever(uri: Uri): String? = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            val hint = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            if (hint != null && hint.contains('\n') && hint.length > 80) hint else null
        } finally {
            runCatching { mmr.release() }
        }
    }.getOrNull()

    private fun readEmbeddedLyrics(file: File): String? {
        if (!file.exists() || !file.canRead() || file.length() < 32) return null
        return when (file.extension.lowercase()) {
            "mp3", "wav" -> parseId3v2Lyrics(file)
            "m4a", "mp4", "aac", "alac" -> parseMp4Lyrics(file)
            "flac" -> parseFlacLyrics(file)
            "ogg", "opus" -> parseOggLyrics(file)
            else -> parseId3v2Lyrics(file)
        }?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun parseId3v2Lyrics(file: File): String? = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val header = ByteArray(10)
            if (raf.read(header) != 10) return null
            if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                return null
            }
            val majorVersion = header[3].toInt() and 0xFF
            val flags = header[5].toInt() and 0xFF
            val tagSize = syncSafeInt(header, 6).coerceAtMost(8 * 1024 * 1024)
            val tagBytes = ByteArray(tagSize)
            val readCount = raf.read(tagBytes)
            if (readCount <= 0) return null

            var pos = 0
            if ((flags and 0x40) != 0 && majorVersion >= 3 && readCount >= 4) {
                val extSize = if (majorVersion == 4) syncSafeInt(tagBytes, 0) else bigEndianInt(tagBytes, 0) + 4
                pos += extSize.coerceAtLeast(0)
            }

            val isV22 = majorVersion == 2
            val frameHeaderLen = if (isV22) 6 else 10

            while (pos + frameHeaderLen <= readCount) {
                if (tagBytes[pos] == 0.toByte()) break
                val frameId = String(tagBytes, pos, if (isV22) 3 else 4, StandardCharsets.US_ASCII)
                val frameSize = when {
                    isV22 -> ((tagBytes[pos + 3].toInt() and 0xFF) shl 16) or
                            ((tagBytes[pos + 4].toInt() and 0xFF) shl 8) or
                            (tagBytes[pos + 5].toInt() and 0xFF)
                    majorVersion == 4 -> syncSafeInt(tagBytes, pos + 4)
                    else -> bigEndianInt(tagBytes, pos + 4)
                }
                pos += frameHeaderLen
                if (frameSize <= 0 || pos + frameSize > readCount) break

                if (frameId == "USLT" || frameId == "ULT") {
                    val decoded = decodeUsltFrame(tagBytes, pos, frameSize)
                    if (!decoded.isNullOrBlank()) return decoded
                } else if (frameId == "SYLT" || frameId == "SLT") {
                    val decoded = decodeSyltFrame(tagBytes, pos, frameSize)
                    if (!decoded.isNullOrBlank()) return decoded
                }
                pos += frameSize
            }
            null
        }
    }.getOrNull()

    private fun decodeUsltFrame(data: ByteArray, offset: Int, len: Int): String? {
        if (len < 5) return null
        val encByte = data[offset].toInt() and 0xFF
        val charset = id3Charset(encByte)
        val isTwoByte = encByte == 1 || encByte == 2
        var i = offset + 4
        val end = offset + len
        if (isTwoByte) {
            while (i + 1 < end) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) { i += 2; break }
                i += 2
            }
        } else {
            while (i < end) {
                if (data[i] == 0.toByte()) { i++; break }
                i++
            }
        }
        return if (i < end) decodeStringClean(data, i, end - i, charset) else null
    }

    private fun decodeSyltFrame(data: ByteArray, offset: Int, len: Int): String? {
        if (len < 7) return null
        val encByte = data[offset].toInt() and 0xFF
        val charset = id3Charset(encByte)
        val isTwoByte = encByte == 1 || encByte == 2
        if ((data[offset + 4].toInt() and 0xFF) != 2) return null

        var i = offset + 6
        val end = offset + len
        if (isTwoByte) {
            while (i + 1 < end) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) { i += 2; break }
                i += 2
            }
        } else {
            while (i < end) {
                if (data[i] == 0.toByte()) { i++; break }
                i++
            }
        }

        val sb = StringBuilder()
        while (i < end) {
            val textStart = i
            var textEnd = i
            if (isTwoByte) {
                while (textEnd + 1 < end && !(data[textEnd] == 0.toByte() && data[textEnd + 1] == 0.toByte())) textEnd += 2
                i = textEnd + 2
            } else {
                while (textEnd < end && data[textEnd] != 0.toByte()) textEnd++
                i = textEnd + 1
            }
            if (i + 4 > end) break
            val timeMs = bigEndianInt(data, i).toLong() and 0xFFFFFFFFL
            i += 4
            val lineText = decodeStringClean(data, textStart, textEnd - textStart, charset).trim()
            if (lineText.isNotEmpty()) {
                sb.append(String.format("[%02d:%02d.%02d]%s\n", timeMs / 60_000L, (timeMs % 60_000L) / 1_000L, (timeMs % 1_000L) / 10L, lineText))
            }
        }
        return sb.toString().takeIf { it.isNotBlank() }
    }

    private fun parseMp4Lyrics(file: File): String? = runCatching {
        val bytes = RandomAccessFile(file, "r").use { raf ->
            val cap = raf.length().coerceAtMost(12 * 1024 * 1024L).toInt()
            ByteArray(cap).also { raf.readFully(it) }
        }
        val needle = byteArrayOf(0xA9.toByte(), 'l'.code.toByte(), 'y'.code.toByte(), 'r'.code.toByte())
        for (i in 0 until bytes.size - 16) {
            if (bytes[i] == needle[0] && bytes[i + 1] == needle[1] && bytes[i + 2] == needle[2] && bytes[i + 3] == needle[3]) {
                var pos = i + 4
                val limit = (i + 256).coerceAtMost(bytes.size - 8)
                while (pos < limit) {
                    val dataSize = bigEndianInt(bytes, pos)
                    if (pos + 8 <= bytes.size &&
                        bytes[pos + 4] == 'd'.code.toByte() &&
                        bytes[pos + 5] == 'a'.code.toByte() &&
                        bytes[pos + 6] == 't'.code.toByte() &&
                        bytes[pos + 7] == 'a'.code.toByte() &&
                        dataSize in 17..262144 &&
                        pos + dataSize <= bytes.size
                    ) {
                        return decodeStringClean(bytes, pos + 16, dataSize - 16, StandardCharsets.UTF_8)
                    }
                    pos++
                }
            }
        }
        null
    }.getOrNull()

    private fun parseFlacLyrics(file: File): String? = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val magic = ByteArray(4)
            if (raf.read(magic) != 4 || String(magic, StandardCharsets.US_ASCII) != "fLaC") return null
            val hdr = ByteArray(4)
            while (raf.read(hdr) == 4) {
                val isLast = (hdr[0].toInt() and 0x80) != 0
                val blockType = hdr[0].toInt() and 0x7F
                val blockLen = ((hdr[1].toInt() and 0xFF) shl 16) or ((hdr[2].toInt() and 0xFF) shl 8) or (hdr[3].toInt() and 0xFF)
                if (blockType == 4 && blockLen in 8..2_097_152) {
                    val data = ByteArray(blockLen)
                    raf.readFully(data)
                    return parseVorbisComments(data)
                } else {
                    raf.seek(raf.filePointer + blockLen)
                }
                if (isLast) break
            }
            null
        }
    }.getOrNull()

    private fun parseOggLyrics(file: File): String? = runCatching {
        val bytes = RandomAccessFile(file, "r").use { raf ->
            val cap = raf.length().coerceAtMost(1_048_576L).toInt()
            ByteArray(cap).also { raf.readFully(it) }
        }
        val text = String(bytes, StandardCharsets.UTF_8)
        val marker = listOf("LYRICS=", "UNSYNCEDLYRICS=", "lyrics=", "unsyncedlyrics=")
            .firstNotNullOfOrNull { key -> text.indexOf(key).let { if (it >= 0) it + key.length else null } }
            ?: return null
        val end = text.indexOf('\u0000', marker).let { if (it < 0) (marker + 12000).coerceAtMost(text.length) else it }
        text.substring(marker, end).trim()
    }.getOrNull()

    private fun parseVorbisComments(data: ByteArray): String? {
        var pos = 0
        if (pos + 4 > data.size) return null
        pos += 4 + littleEndianInt(data, pos).coerceAtLeast(0)
        if (pos + 4 > data.size) return null
        val count = littleEndianInt(data, pos).coerceIn(0, 512)
        pos += 4
        for (k in 0 until count) {
            if (pos + 4 > data.size) break
            val len = littleEndianInt(data, pos)
            pos += 4
            if (len < 0 || pos + len > data.size) break
            val comment = String(data, pos, len, StandardCharsets.UTF_8)
            pos += len
            val eq = comment.indexOf('=')
            if (eq > 0) {
                val key = comment.substring(0, eq).uppercase()
                if (key == "LYRICS" || key == "UNSYNCEDLYRICS" || key == "SYNCEDLYRICS") {
                    return comment.substring(eq + 1)
                }
            }
        }
        return null
    }

    private fun id3Charset(enc: Int): Charset = when (enc) {
        1 -> Charset.forName("UTF-16")
        2 -> StandardCharsets.UTF_16BE
        3 -> StandardCharsets.UTF_8
        else -> StandardCharsets.ISO_8859_1
    }

    private fun decodeStringClean(bytes: ByteArray, offset: Int, len: Int, charset: Charset): String =
        if (len <= 0) "" else String(bytes, offset, len, charset).trimStart('\uFEFF').trimEnd('\u0000')

    private fun syncSafeInt(b: ByteArray, o: Int): Int =
        ((b[o].toInt() and 0x7F) shl 21) or ((b[o + 1].toInt() and 0x7F) shl 14) or
                ((b[o + 2].toInt() and 0x7F) shl 7) or (b[o + 3].toInt() and 0x7F)

    private fun bigEndianInt(b: ByteArray, o: Int): Int =
        ((b[o].toInt() and 0xFF) shl 24) or ((b[o + 1].toInt() and 0xFF) shl 16) or
                ((b[o + 2].toInt() and 0xFF) shl 8) or (b[o + 3].toInt() and 0xFF)

    private fun littleEndianInt(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8) or
                ((b[o + 2].toInt() and 0xFF) shl 16) or ((b[o + 3].toInt() and 0xFF) shl 24)
}

object LrcParser {
    private val lrcTagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val metadataTagRegex = Regex("""^\[(ar|ti|al|by|offset|length|re|ve):.*]$""", RegexOption.IGNORE_CASE)
    private val bareTimeRegex = Regex("""^\s*[\[(]?(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?[\])]?\s*[-–|:]?\s+(.+)$""")
    private val srtTimeRegex = Regex("""(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*""")

    fun parse(rawText: String, source: LyricsSource = LyricsSource.CUSTOM_SAVED): LyricsDocument {
        val normalized = rawText.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) return LyricsDocument.Empty

        if (srtTimeRegex.containsMatchIn(normalized)) {
            val srtLines = parseSrtOrVtt(normalized)
            if (srtLines.isNotEmpty()) {
                return LyricsDocument(lines = srtLines, isSynced = true, source = source, rawText = normalized)
            }
        }

        val timed = ArrayList<LyricLine>()
        val untimed = ArrayList<LyricLine>()

        for (rawLine in normalized.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty() || metadataTagRegex.matches(line)) continue
            val matches = lrcTagRegex.findAll(line).toList()
            if (matches.isNotEmpty()) {
                val shownText = lrcTagRegex.replace(line, "").trim().ifEmpty { "♪" }
                for (m in matches) {
                    timed += LyricLine(parseMmSsMs(m.groupValues[1], m.groupValues[2], m.groupValues[3]), shownText)
                }
            } else {
                val bare = bareTimeRegex.matchEntire(line)
                if (bare != null) {
                    val ms = parseMmSsMs(bare.groupValues[1], bare.groupValues[2], bare.groupValues[3])
                    val body = bare.groupValues[4].trim()
                    if (body.isNotEmpty()) timed += LyricLine(ms, body)
                } else {
                    untimed += LyricLine(null, line)
                }
            }
        }

        return if (timed.isNotEmpty()) {
            LyricsDocument(timed.sortedBy { it.timestampMs ?: 0L }, true, source, normalized)
        } else {
            LyricsDocument(untimed, false, source, normalized)
        }
    }

    private fun parseSrtOrVtt(normalized: String): List<LyricLine> {
        val result = ArrayList<LyricLine>()
        for (block in normalized.split(Regex("\n\\s*\n"))) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeIdx = lines.indexOfFirst { srtTimeRegex.containsMatchIn(it) }
            if (timeIdx < 0 || timeIdx + 1 >= lines.size) continue
            val m = srtTimeRegex.find(lines[timeIdx]) ?: continue
            val totalMs = (m.groupValues[1].trimEnd(':').toLongOrNull() ?: 0L) * 3_600_000L +
                    (m.groupValues[2].toLongOrNull() ?: 0L) * 60_000L +
                    (m.groupValues[3].toLongOrNull() ?: 0L) * 1_000L +
                    (m.groupValues[4].toLongOrNull() ?: 0L)
            val text = lines.drop(timeIdx + 1).joinToString(" ").replace(Regex("<[^>]+>"), "").trim()
            if (text.isNotEmpty()) result += LyricLine(totalMs, text)
        }
        return result.sortedBy { it.timestampMs ?: 0L }
    }

    private fun parseMmSsMs(minStr: String, secStr: String, fracStr: String): Long {
        val minutes = minStr.toLongOrNull() ?: 0L
        val seconds = secStr.toLongOrNull() ?: 0L
        val millis = when (fracStr.length) {
            0 -> 0L
            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
            else -> fracStr.take(3).toLongOrNull() ?: 0L
        }
        return (minutes * 60_000L) + (seconds * 1_000L) + millis
    }
}