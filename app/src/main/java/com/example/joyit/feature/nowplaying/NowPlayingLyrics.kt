package com.example.joyit.feature.nowplaying

import android.content.Context
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.designsystem.components.GlassDialog
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.formatSize
import com.example.joyit.core.util.smartSearchFilter
import com.example.joyit.data.lyrics.DeviceLyricsFile
import com.example.joyit.data.lyrics.LyricsDocument
import com.example.joyit.data.lyrics.OfflineLyricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LyricsViewModel @Inject constructor(
    private val repository: OfflineLyricsRepository,
) : ViewModel() {

    private val _document = MutableStateFlow(LyricsDocument.Empty)
    val document: StateFlow<LyricsDocument> = _document.asStateFlow()

    private val _hasCustom = MutableStateFlow(false)
    val hasCustom: StateFlow<Boolean> = _hasCustom.asStateFlow()

    private val _offsetMs = MutableStateFlow(0L)
    val offsetMs: StateFlow<Long> = _offsetMs.asStateFlow()

    private val _deviceLyricsFiles = MutableStateFlow<List<DeviceLyricsFile>>(emptyList())
    val deviceLyricsFiles: StateFlow<List<DeviceLyricsFile>> = _deviceLyricsFiles.asStateFlow()

    private val _scanningDeviceLyrics = MutableStateFlow(false)
    val scanningDeviceLyrics: StateFlow<Boolean> = _scanningDeviceLyrics.asStateFlow()

    private var currentMediaId: String = ""
    private var currentUri: String = ""
    private var currentTitle: String = ""

    fun bindTrack(mediaId: String, uri: String, title: String = "") {
        if (mediaId == currentMediaId && uri == currentUri && mediaId.isNotBlank()) return
        currentMediaId = mediaId
        currentUri = uri
        currentTitle = title
        if (mediaId.isBlank() && uri.isBlank()) {
            _document.value = LyricsDocument.Empty
            _hasCustom.value = false
            _offsetMs.value = 0L
            return
        }
        viewModelScope.launch {
            _offsetMs.value = repository.getOffsetMs(mediaId, uri)
            _document.value = repository.loadForTrack(mediaId, uri, title)
            _hasCustom.value = repository.hasCustomLyrics(mediaId, uri)
        }
    }

    fun scanDeviceLyrics() {
        val title = currentTitle
        viewModelScope.launch {
            _scanningDeviceLyrics.value = true
            _deviceLyricsFiles.value = repository.scanDeviceLyrics(title)
            _scanningDeviceLyrics.value = false
        }
    }

    fun importDeviceLyrics(file: DeviceLyricsFile, onDone: (Boolean) -> Unit) {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val text = repository.readLyricsFromUri(file.uri)
            if (text.isNullOrBlank()) {
                onDone(false)
                return@launch
            }
            _document.value = repository.saveCustomLyrics(id, uri, text)
            _hasCustom.value = repository.hasCustomLyrics(id, uri)
            onDone(true)
        }
    }

    fun saveEditedText(rawText: String) {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) return
        viewModelScope.launch {
            _document.value = repository.saveCustomLyrics(id, uri, rawText)
            _hasCustom.value = repository.hasCustomLyrics(id, uri)
        }
    }

    fun saveStampedLrc(lines: List<String>, timestampsMs: List<Long>) {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) return
        viewModelScope.launch {
            repository.setOffsetMs(id, uri, 0L)
            _offsetMs.value = 0L
            _document.value = repository.saveSyncedLrc(id, uri, lines, timestampsMs)
            _hasCustom.value = repository.hasCustomLyrics(id, uri)
        }
    }

    fun autoDistributeTiming(durationMs: Long) {
        val doc = _document.value
        val lines = doc.lines.map { it.text }.filter { it.isNotBlank() }
        if (lines.isEmpty() || durationMs <= 2_000L) return
        val startMs = (durationMs * 0.04f).toLong().coerceAtLeast(1_000L)
        val endMs = (durationMs * 0.92f).toLong().coerceAtLeast(startMs + lines.size * 1_000L)
        val span = (endMs - startMs).coerceAtLeast(1L)
        val stamps = lines.indices.map { i -> startMs + (span * i) / lines.size.coerceAtLeast(1) }
        saveStampedLrc(lines, stamps)
    }

    fun nudgeOffset(deltaMs: Long) {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) return
        val next = (_offsetMs.value + deltaMs).coerceIn(-15_000L, 15_000L)
        _offsetMs.value = next
        repository.setOffsetMs(id, uri, next)
    }

    fun resetOffset() {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) return
        _offsetMs.value = 0L
        repository.setOffsetMs(id, uri, 0L)
    }

    fun importFromUri(context: Context, fileUri: Uri, onDone: (Boolean) -> Unit) {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) { onDone(false); return }
        viewModelScope.launch {
            val text = repository.readLyricsFromUri(fileUri)
            if (text.isNullOrBlank()) { onDone(false); return@launch }
            _document.value = repository.saveCustomLyrics(id, uri, text)
            _hasCustom.value = repository.hasCustomLyrics(id, uri)
            onDone(true)
        }
    }

    fun clearCustom() {
        val id = currentMediaId
        val uri = currentUri
        if (id.isBlank() && uri.isBlank()) return
        viewModelScope.launch {
            repository.clearCustomLyrics(id, uri)
            _offsetMs.value = 0L
            repository.setOffsetMs(id, uri, 0L)
            _document.value = repository.loadForTrack(id, uri, currentTitle)
            _hasCustom.value = repository.hasCustomLyrics(id, uri)
        }
    }
}

@Composable
fun NowPlayingLyricsCard(
    document: LyricsDocument,
    hasCustom: Boolean,
    offsetMs: Long,
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    onSeekTo: (Long) -> Unit,
    onImportFile: () -> Unit,
    onOpenPasteEditor: () -> Unit,
    onClearCustom: () -> Unit,
    onSaveStampedLrc: (List<String>, List<Long>) -> Unit,
    onAutoDistributeTiming: (Long) -> Unit,
    onNudgeOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val listState = rememberLazyListState()
    var isSyncStudio by remember(document.rawText) { mutableStateOf(false) }

    val adjustedPosition = (positionMs - offsetMs).coerceAtLeast(0L)
    val activeIndex = remember(document, adjustedPosition) {
        if (!document.isSynced || document.lines.isEmpty()) -1
        else {
            var match = -1
            for (i in document.lines.indices) {
                val ts = document.lines[i].timestampMs ?: continue
                if (ts <= adjustedPosition) match = i else break
            }
            match
        }
    }

    LaunchedEffect(activeIndex, isSyncStudio) {
        if (!isSyncStudio && activeIndex >= 0 && activeIndex < document.lines.size) {
            listState.animateScrollToItem(index = (activeIndex - 1).coerceAtLeast(0))
        }
    }

    val cardShape = if (isNothing) RoundedCornerShape(18.dp) else JoyTheme.shapes.panel
    val cardFill = when {
        isNothing -> colors.nothingSurface
        colors.isNeumorph -> colors.neuSurface
        isLight -> Color.White.copy(alpha = 0.48f)
        else -> Color(0xFF141122).copy(alpha = 0.56f)
    }
    val cardBorder = if (isNothing) {
        colors.nothingBorder
    } else {
        colors.glassBorder.copy(alpha = if (isLight) 0.72f else 0.30f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardFill)
            .border(1.dp, cardBorder, cardShape)
            .padding(14.dp),
    ) {
        if (isSyncStudio && !document.isEmpty) {
            LyricsSyncStudio(
                rawLines = remember(document) { document.lines.map { it.text }.filter { it.isNotBlank() } },
                positionMs = positionMs,
                accent = accent,
                onSeekTo = onSeekTo,
                onCancel = { isSyncStudio = false },
                onSave = { lines, stamps ->
                    isSyncStudio = false
                    onSaveStampedLrc(lines, stamps)
                },
            )
        } else if (document.isEmpty) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("No offline lyrics found", style = JoyTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pick a lyrics file from your phone or paste lyrics.\nPlain text can be synced live with 1 tap.",
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmallGlassActionChip(Icons.Rounded.FolderOpen, "Add from phone", accent, true, onImportFile)
                    SmallGlassActionChip(Icons.Rounded.Edit, "Paste", accent, false, onOpenPasteEditor)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${document.source.label} · ${if (document.isSynced) "Synced" else "Plain text"}",
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                        ),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    MiniTextAction("Phone", onImportFile)
                    MiniTextAction("Edit", onOpenPasteEditor)
                    if (hasCustom) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .glassClickable(onClick = onClearCustom),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Reset lyrics", tint = accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (!document.isSynced) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(JoyTheme.shapes.small)
                            .background(accent.copy(alpha = if (isLight) 0.12f else 0.18f))
                            .border(0.7.dp, accent.copy(alpha = 0.38f), JoyTheme.shapes.small)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "No timestamps yet:",
                            style = JoyTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .clip(JoyTheme.shapes.pill)
                                .background(JoyAccent.brush)
                                .glassClickable { isSyncStudio = true }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, tint = onAccent, modifier = Modifier.size(12.dp))
                                Text("Tap to Sync", style = JoyTheme.typography.labelMedium.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold), color = onAccent)
                            }
                        }
                        if (durationMs > 5_000L) {
                            Box(
                                modifier = Modifier
                                    .clip(JoyTheme.shapes.pill)
                                    .background(colors.textPrimary.copy(alpha = 0.10f))
                                    .glassClickable { onAutoDistributeTiming(durationMs) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                                    Text("Auto", style = JoyTheme.typography.labelMedium.copy(fontSize = 10.5.sp), color = colors.textPrimary)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(document.lines) { index, line ->
                        val isActive = index == activeIndex
                        val targetColor = when {
                            isActive -> colors.textPrimary
                            document.isSynced -> colors.textSecondary.copy(alpha = 0.62f)
                            else -> colors.textPrimary.copy(alpha = 0.88f)
                        }
                        val lineColor by animateColorAsState(targetColor, label = "lyricLineColor")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(JoyTheme.shapes.small)
                                .then(
                                    if (isActive) {
                                        Modifier
                                            .background(accent.copy(alpha = if (isLight) 0.14f else 0.22f))
                                            .then(if (isNothing) Modifier.border(1.dp, accent, JoyTheme.shapes.small) else Modifier)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable(
                                    enabled = line.timestampMs != null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { line.timestampMs?.let { onSeekTo((it + offsetMs).coerceAtLeast(0L)) } },
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = line.text,
                                style = if (isActive) JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                else JoyTheme.typography.bodyMedium,
                                color = lineColor,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                if (document.isSynced) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniTextAction("-0.5s") { onNudgeOffset(-500L) }
                            val sign = if (offsetMs > 0) "+" else ""
                            MiniTextAction("Sync ${sign}${offsetMs / 1000.0}s", onResetOffset)
                            MiniTextAction("+0.5s") { onNudgeOffset(500L) }
                        }
                        MiniTextAction("Re-sync") { isSyncStudio = true }
                    }
                }
            }
        }
    }
}
@Composable
fun DeviceLyricsPickerDialog(
    visible: Boolean,
    files: List<DeviceLyricsFile>,
    scanning: Boolean,
    accent: Color,
    onSelectFile: (DeviceLyricsFile) -> Unit,
    onBrowseSystemPicker: () -> Unit,
    onRescan: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    var search by remember(visible) { mutableStateOf("") }
    val filtered = remember(files, search) {
        smartSearchFilter(
            items = files,
            query = search,
            primary = { it.displayName },
            secondary = { listOf(it.folderName, it.extension) },
        )
    }

    GlassDialog(
        visible = visible,
        title = "Lyrics files on phone",
        message = if (scanning) "Scanning storage for .lrc, .srt, .vtt & lyrics files..." else "${files.size} file(s) found. Tap one to apply.",
        confirmText = "Browse files",
        onConfirm = onBrowseSystemPicker,
        dismissText = "Close",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(JoyTheme.shapes.pill)
                    .background(
                        when {
                            isNothing -> colors.nothingCanvas
                            colors.isNeumorph -> colors.neuCanvas.copy(alpha = 0.78f)
                            else -> colors.textPrimary.copy(alpha = if (colors.isLight) 0.06f else 0.10f)
                        },
                    )
                    .border(
                        width = if (isNothing) 1.dp else 0.75.dp,
                        color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.45f),
                        shape = JoyTheme.shapes.pill,
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (search.isEmpty()) {
                        Text(
                            text = "Search .lrc / filename...",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        textStyle = JoyTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!scanning) {
                    MiniTextAction("Refresh", onRescan)
                }
            }

            if (scanning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(30.dp),
                    )
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (files.isEmpty()) {
                            "No .lrc / lyrics files found automatically.\nTap \"Browse files\" below to select from any folder."
                        } else {
                            "No files matching \"$search\""
                        },
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.uri.toString() + it.displayName }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(JoyTheme.shapes.button)
                                .background(
                                    when {
                                        item.isBestMatch -> accent.copy(alpha = if (colors.isLight) 0.11f else 0.18f)
                                        isNothing -> colors.nothingCanvas
                                        else -> colors.textPrimary.copy(alpha = if (colors.isLight) 0.05f else 0.08f)
                                    },
                                )
                                .border(
                                    width = if (isNothing) 1.dp else 0.75.dp,
                                    color = when {
                                        item.isBestMatch -> accent.copy(alpha = if (isNothing) 1f else 0.45f)
                                        isNothing -> colors.nothingBorder
                                        else -> colors.glassBorder.copy(alpha = 0.35f)
                                    },
                                    shape = JoyTheme.shapes.button,
                                )
                                .glassClickable { onSelectFile(item) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(JoyTheme.shapes.small)
                                    .background(accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = item.extension,
                                    style = JoyTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.folderName} · ${formatSize(item.sizeBytes)}",
                                    style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (item.isBestMatch) {
                                Box(
                                    modifier = Modifier
                                        .clip(JoyTheme.shapes.pill)
                                        .background(JoyAccent.brush)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = "Match",
                                        style = JoyTheme.typography.labelMedium.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = onAccent,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsSyncStudio(
    rawLines: List<String>,
    positionMs: Long,
    accent: Color,
    onSeekTo: (Long) -> Unit,
    onCancel: () -> Unit,
    onSave: (List<String>, List<Long>) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    var currentIdx by remember { mutableIntStateOf(0) }
    val stamps = remember(rawLines) { mutableStateListOf<Long>() }
    val isDone = currentIdx >= rawLines.size
    val currentLine = rawLines.getOrNull(currentIdx) ?: "All lines marked!"
    val nextLine = rawLines.getOrNull(currentIdx + 1)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tap-to-Sync · ${minOf(currentIdx + 1, rawLines.size)}/${rawLines.size}",
                style = JoyTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                ),
                color = accent,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniTextAction("Restart") {
                    stamps.clear()
                    currentIdx = 0
                    onSeekTo(0L)
                }
                MiniTextAction("Cancel", onCancel)
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = currentLine,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (nextLine != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Next: $nextLine",
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isDone) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(JoyTheme.shapes.pill)
                        .background(JoyAccent.brush)
                        .glassClickable {
                            stamps.add(positionMs.coerceAtLeast(0L))
                            currentIdx++
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Mark Line Now (${formatDuration(positionMs)})",
                        style = JoyTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = onAccent,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(JoyTheme.shapes.pill)
                        .background(if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = 0.08f))
                        .then(if (isNothing) Modifier.border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill) else Modifier)
                        .glassClickable(enabled = stamps.isNotEmpty()) {
                            if (stamps.isNotEmpty()) {
                                val prev = stamps.removeAt(stamps.lastIndex)
                                currentIdx = (currentIdx - 1).coerceAtLeast(0)
                                onSeekTo((prev - 800L).coerceAtLeast(0L))
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Undo, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        Text("Undo", style = JoyTheme.typography.labelMedium, color = colors.textPrimary)
                    }
                }
                if (!isDone) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(JoyTheme.shapes.pill)
                            .background(if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = 0.08f))
                            .then(if (isNothing) Modifier.border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill) else Modifier)
                            .glassClickable {
                                val stamp = stamps.lastOrNull()?.plus(500L) ?: positionMs
                                stamps.add(stamp)
                                currentIdx++
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Text("Skip", style = JoyTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(JoyTheme.shapes.pill)
                        .background(
                            when {
                                stamps.isNotEmpty() -> accent.copy(alpha = 0.22f)
                                isNothing -> colors.nothingCanvas
                                else -> colors.textPrimary.copy(alpha = 0.06f)
                            },
                        )
                        .then(
                            if (isNothing) {
                                Modifier.border(1.dp, if (stamps.isNotEmpty()) accent else colors.nothingBorder, JoyTheme.shapes.pill)
                            } else {
                                Modifier
                            },
                        )
                        .glassClickable(enabled = stamps.isNotEmpty()) {
                            val finalStamps = stamps.toMutableList()
                            var tail = (finalStamps.lastOrNull() ?: positionMs) + 2_500L
                            while (finalStamps.size < rawLines.size) {
                                finalStamps.add(tail)
                                tail += 2_500L
                            }
                            onSave(rawLines, finalStamps)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Done, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                        Text("Save", style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = accent)
                    }
                }
            }
        }
    }
}

@Composable
fun EditLyricsDialog(
    visible: Boolean,
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var text by remember(visible, initialText) { mutableStateOf(initialText) }
    GlassDialog(
        visible = visible,
        title = "Offline Lyrics",
        message = "Paste LRC ([00:15.00] Line), SRT, or plain lyrics. Plain text can be synced right after saving.",
        confirmText = "Save",
        onConfirm = { onSave(text) },
        dismissText = "Cancel",
        onDismiss = onDismiss,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 230.dp)
                .clip(JoyTheme.shapes.button)
                .background(
                    when {
                        isNothing -> colors.nothingCanvas
                        colors.isNeumorph -> colors.neuCanvas.copy(alpha = 0.78f)
                        else -> colors.textPrimary.copy(alpha = 0.06f)
                    },
                )
                .border(
                    width = if (isNothing) 1.dp else 0.8.dp,
                    color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.5f),
                    shape = JoyTheme.shapes.button,
                )
                .padding(12.dp),
        ) {
            if (text.isEmpty()) {
                Text(
                    text = "[00:12.40] Paste LRC / SRT or plain lyrics here...",
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textTertiary,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = JoyTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SmallGlassActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    Row(
        modifier = Modifier
            .clip(JoyTheme.shapes.pill)
            .background(
                brush = when {
                    primary -> JoyAccent.brush
                    colors.isNothing -> Brush.linearGradient(listOf(colors.nothingCanvas, colors.nothingCanvas))
                    else -> Brush.linearGradient(
                        listOf(lerp(colors.glassPrimary, accent, 0.14f), lerp(colors.glassPrimary, accent, 0.14f)),
                    )
                },
            )
            .then(
                if (!primary && colors.isNothing) {
                    Modifier.border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
                } else {
                    Modifier
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (primary) onAccent else accent, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (primary) onAccent else colors.textPrimary,
        )
    }
}

@Composable
private fun MiniTextAction(
    label: String,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .clip(JoyTheme.shapes.pill)
            .background(if (colors.isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = 0.08f))
            .then(
                if (colors.isNothing) {
                    Modifier.border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
                } else {
                    Modifier
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
            color = colors.textSecondary,
        )
    }
}