@file:OptIn(UnstableApi::class)

package com.example.joyit.feature.tools

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.example.joyit.R
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.image.AudioArtworkLoader
import com.example.joyit.data.local.TrackMetadataStore
import com.example.joyit.core.util.formatDuration
import com.example.joyit.feature.player.components.playerGlassFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

private const val RINGTONE_FOLDER = "Music/JoyIT/Ringtones"
private const val TRIM_FOLDER = "Music/JoyIT/Audios"
private const val TRIM_CHANNEL_ID = "joyit_tools"
private const val MIN_CLIP_MS = 1_000L

@Composable
fun AudioTrimmerSheet(
    sourceUri: String,
    trackTitle: String,
    durationMs: Long,
    onPauseMainPlayer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph
    val isLight = colors.isLight
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val switchThumbOn = if (JoyAccent.start.luminance() > 0.65f) Color(0xFF111111) else Color.White

    val safeDuration = durationMs.coerceAtLeast(2_000L)
    var startMs by remember(sourceUri) { mutableLongStateOf(0L) }
    var endMs by remember(sourceUri, safeDuration) {
        mutableLongStateOf(minOf(safeDuration, 30_000L).coerceAtLeast(MIN_CLIP_MS))
    }
    var playheadMs by remember(sourceUri) { mutableLongStateOf(0L) }
    var saveAsRingtone by remember { mutableStateOf(true) }
    var applyAsDefaultRingtone by remember { mutableStateOf(false) }
    var previewing by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val previewPlayer = remember(context) {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(sourceUri) {
        if (sourceUri.isNotBlank()) {
            previewPlayer.setMediaItem(MediaItem.fromUri(sourceUri.toUri()))
            previewPlayer.prepare()
        }
        onDispose {
            runCatching { previewPlayer.release() }
        }
    }

    LaunchedEffect(previewing, startMs, endMs) {
        if (!previewing) return@LaunchedEffect
        onPauseMainPlayer()
        previewPlayer.seekTo(startMs)
        playheadMs = startMs
        previewPlayer.playWhenReady = true
        while (previewing) {
            val pos = previewPlayer.currentPosition
            playheadMs = pos.coerceIn(startMs, endMs)
            if (pos >= endMs || previewPlayer.playbackState == Player.STATE_ENDED) {
                previewPlayer.pause()
                previewing = false
                playheadMs = startMs
                break
            }
            delay(60L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .pointerInput(Unit) { detectTapGestures(onTap = { if (!exporting) onDismiss() }) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassSurface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = if (isNothing) RoundedCornerShape(22.dp) else JoyTheme.shapes.panel,
            fill = if (isNothing) colors.nothingSurface else playerGlassFill(),
            elevation = if (isNothing) 0.dp else 16.dp,
            floating = !isNothing,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.textSecondary.copy(alpha = 0.28f)),
                    )
                }

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNothing) "TRIM // RINGTONE" else "Trim & Ringtone",
                            style = JoyTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (isNothing) FontFamily.Monospace else null,
                                letterSpacing = if (isNothing) 0.8.sp else 0.sp,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = trackTitle.ifBlank { "Current track" },
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = 0.08f),
                            )
                            .then(
                                if (isNothing) Modifier.border(1.dp, colors.nothingBorder, CircleShape)
                                else Modifier,
                            )
                            .glassClickable {
                                if (!exporting) {
                                    previewing = false
                                    onDismiss()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Start / Clip / End readout bar
                val clipLenMs = (endMs - startMs).coerceAtLeast(0L)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (isLight) 0.05f else 0.07f),
                        )
                        .border(
                            width = if (isNothing) 1.dp else 0.8.dp,
                            color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TimeReadoutColumn(label = "START", value = formatDuration(startMs), color = colors.textPrimary, isNothing = isNothing)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "LENGTH",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp,
                                fontFamily = if (isNothing) FontFamily.Monospace else null,
                            ),
                            color = colors.textSecondary,
                        )
                        Text(
                            text = formatDuration(clipLenMs),
                            style = JoyTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (isNothing) FontFamily.Monospace else null,
                            ),
                            color = accent,
                        )
                    }
                    TimeReadoutColumn(
                        label = "END",
                        value = formatDuration(endMs),
                        color = colors.textPrimary,
                        isNothing = isNothing,
                        alignEnd = true,
                    )
                }

                // Dual-handle visual waveform crop timeline (crops from LEFT = start, RIGHT = end!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WaveformTrimTimeline(
                        seedKey = trackTitle.ifBlank { sourceUri },
                        startFraction = (startMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        endFraction = (endMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                        playheadFraction = if (previewing) {
                            (playheadMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        } else {
                            null
                        },
                        accentColor = accent,
                        onRangeChange = { newStartF, newEndF ->
                            val rawStart = (newStartF * safeDuration).toLong()
                            val rawEnd = (newEndF * safeDuration).toLong()
                            val clampedStart = rawStart.coerceIn(0L, (safeDuration - MIN_CLIP_MS).coerceAtLeast(0L))
                            val clampedEnd = rawEnd.coerceIn((clampedStart + MIN_CLIP_MS).coerceAtMost(safeDuration), safeDuration)
                            startMs = clampedStart
                            endMs = clampedEnd
                        },
                    )
                    // Fine-tune -1s / +1s nudges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NudgeChip("-1s", isNothing) {
                                startMs = (startMs - 1_000L).coerceAtLeast(0L)
                            }
                            NudgeChip("+1s", isNothing) {
                                startMs = (startMs + 1_000L).coerceAtMost((endMs - MIN_CLIP_MS).coerceAtLeast(0L))
                            }
                        }
                        Text(
                            text = "Drag handles to crop",
                            style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NudgeChip("-1s", isNothing) {
                                endMs = (endMs - 1_000L).coerceAtLeast((startMs + MIN_CLIP_MS).coerceAtMost(safeDuration))
                            }
                            NudgeChip("+1s", isNothing) {
                                endMs = (endMs + 1_000L).coerceAtMost(safeDuration)
                            }
                        }
                    }
                }

                // Save as ringtone toggle card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (isLight) 0.04f else 0.06f),
                        )
                        .border(
                            width = if (isNothing) 1.dp else 0.6.dp,
                            color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Save as Ringtone",
                            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (saveAsRingtone) RINGTONE_FOLDER else TRIM_FOLDER,
                            style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = colors.textSecondary,
                        )
                    }
                    Switch(
                        checked = saveAsRingtone,
                        onCheckedChange = { saveAsRingtone = it },
                        modifier = Modifier.scale(0.84f),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = switchThumbOn,
                            checkedTrackColor = JoyAccent.start,
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = when {
                                isNothing -> colors.nothingSurface
                                isNeumorph -> lerp(colors.neuSurface, colors.dividerPrimary, if (isLight) 0.55f else 0.45f)
                                else -> colors.textPrimary.copy(alpha = 0.14f)
                            },
                            uncheckedBorderColor = if (isNothing) colors.nothingBorder else Color.Transparent,
                        ),
                    )
                }

                // Optional: apply saved ringtone as phone default immediately before closing
                if (saveAsRingtone) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (isLight) 0.04f else 0.06f),
                            )
                            .border(
                                width = if (isNothing) 1.dp else 0.6.dp,
                                color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Set as phone ringtone",
                                style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Apply immediately after saving",
                                style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = applyAsDefaultRingtone,
                            onCheckedChange = { enabled ->
                                if (enabled && !Settings.System.canWrite(context)) {
                                    applyAsDefaultRingtone = false
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            },
                                        )
                                    }
                                    statusText = "Allow Modify System Settings once, then enable toggle."
                                } else {
                                    applyAsDefaultRingtone = enabled
                                }
                            },
                            modifier = Modifier.scale(0.84f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = switchThumbOn,
                                checkedTrackColor = JoyAccent.start,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = when {
                                    isNothing -> colors.nothingSurface
                                    isNeumorph -> lerp(colors.neuSurface, colors.dividerPrimary, if (isLight) 0.55f else 0.45f)
                                    else -> colors.textPrimary.copy(alpha = 0.14f)
                                },
                                uncheckedBorderColor = if (isNothing) colors.nothingBorder else Color.Transparent,
                            ),
                        )
                    }
                }

                if (statusText != null) {
                    Text(
                        text = statusText!!,
                        style = JoyTheme.typography.bodySmall,
                        color = accent,
                    )
                }

                // Equal-width single-line Preview & Save CTA buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val previewEnabled = !exporting && sourceUri.isNotBlank()
                    val previewShape = JoyTheme.shapes.button
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(previewShape)
                            .background(
                                when {
                                    isNothing -> colors.nothingCanvas
                                    else -> colors.textPrimary.copy(alpha = if (isLight) 0.07f else 0.11f)
                                },
                            )
                            .border(
                                width = if (isNothing) 1.dp else 0.8.dp,
                                color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.45f),
                                shape = previewShape,
                            )
                            .glassClickable(enabled = previewEnabled) {
                                if (previewing) {
                                    previewing = false
                                    previewPlayer.pause()
                                    playheadMs = startMs
                                } else {
                                    previewing = true
                                }
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (previewing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (previewEnabled) colors.textPrimary else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (previewing) "Stop" else "Preview",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            ),
                            color = if (previewEnabled) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    val saveEnabled = !exporting && sourceUri.isNotBlank() && endMs > startMs + 400L
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .then(
                                if (isNothing || !saveEnabled) {
                                    Modifier
                                } else {
                                    Modifier.accentGlowShadow(
                                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.40f),
                                        offsetY = 3.dp,
                                        blur = 9.dp,
                                        cornerRadius = 16.dp,
                                    )
                                },
                            )
                            .clip(JoyTheme.shapes.button)
                            .background(
                                if (saveEnabled) {
                                    JoyAccent.brush
                                } else {
                                    Brush.linearGradient(
                                        listOf(colors.textSecondary.copy(alpha = 0.25f), colors.textSecondary.copy(alpha = 0.25f)),
                                    )
                                },
                            )
                            .glassClickable(enabled = saveEnabled) {
                                previewing = false
                                previewPlayer.pause()
                                exporting = true
                                statusText = "Exporting clip..."
                                val appContext = context.applicationContext
                                val wantsRingtone = saveAsRingtone
                                val wantsDefault = saveAsRingtone && applyAsDefaultRingtone
                                val targetFolder = if (wantsRingtone) RINGTONE_FOLDER else TRIM_FOLDER
                                scope.launch {
                                    val res = runCatching {
                                        exportTrimmedClip(
                                            context = appContext,
                                            sourceUri = sourceUri.toUri(),
                                            title = trackTitle,
                                            startMs = startMs,
                                            endMs = endMs,
                                            asRingtone = wantsRingtone,
                                        )
                                    }
                                    exporting = false
                                    res.onSuccess { uri ->
                                        val applied = if (wantsDefault && Settings.System.canWrite(appContext)) {
                                            runCatching {
                                                RingtoneManager.setActualDefaultRingtoneUri(
                                                    appContext,
                                                    RingtoneManager.TYPE_RINGTONE,
                                                    uri,
                                                )
                                            }.isSuccess
                                        } else {
                                            false
                                        }
                                        notifyClipSaved(
                                            context = appContext,
                                            title = trackTitle,
                                            folder = targetFolder,
                                            asRingtone = wantsRingtone,
                                            appliedAsDefault = applied,
                                        )
                                        onDismiss()
                                    }.onFailure { err ->
                                        statusText = "Failed: ${err.message ?: "Could not trim audio"}"
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (saveAsRingtone) Icons.Rounded.NotificationsActive else Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (exporting) "Trimming..." else if (saveAsRingtone) "Save Ringtone" else "Save Clip",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            ),
                            color = onAccent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun TimeReadoutColumn(
    label: String,
    value: String,
    color: Color,
    isNothing: Boolean,
    alignEnd: Boolean = false,
) {
    Column(
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                fontFamily = if (isNothing) FontFamily.Monospace else null,
            ),
            color = JoyTheme.colors.textSecondary,
        )
        Text(
            text = value,
            style = JoyTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (isNothing) FontFamily.Monospace else null,
            ),
            color = color,
        )
    }
}

@Composable
private fun NudgeChip(
    text: String,
    isNothing: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val shape = JoyTheme.shapes.pill
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (colors.isLight) 0.06f else 0.09f),
            )
            .border(
                width = if (isNothing) 1.dp else 0.6.dp,
                color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.35f),
                shape = shape,
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (isNothing) FontFamily.Monospace else null,
            ),
            color = colors.textPrimary,
        )
    }
}

/**
 * Custom dual-handle waveform trim timeline:
 * - Drag LEFT handle inward to crop from the beginning.
 * - Drag RIGHT handle inward to crop from the end.
 * - Cropped regions dim out cleanly so you immediately see what stays and what gets cut.
 */
@Composable
private fun WaveformTrimTimeline(
    seedKey: String,
    startFraction: Float,
    endFraction: Float,
    playheadFraction: Float?,
    accentColor: Color,
    onRangeChange: (Float, Float) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isLight = colors.isLight
    val shape = RoundedCornerShape(16.dp)
    val bars = remember(seedKey) {
        val seed = abs(seedKey.hashCode())
        List(48) { idx ->
            val h1 = ((seed + idx * 53) % 100) / 100f
            val h2 = ((seed / 7 + idx * 29) % 100) / 100f
            (0.24f + 0.76f * (0.55f * h1 + 0.45f * h2)).coerceIn(0.22f, 1f)
        }
    }
    val currentStart by rememberUpdatedState(startFraction)
    val currentEnd by rememberUpdatedState(endFraction)
    val currentCallback by rememberUpdatedState(onRangeChange)
    val bgTrack = if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (isLight) 0.05f else 0.08f)
    val borderCol = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.35f)
    val dimMask = if (isLight) Color.Black.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.48f)
    val inactiveBar = colors.textSecondary.copy(alpha = if (isLight) 0.34f else 0.28f)
    val handleInk = if (accentColor.luminance() > 0.65f) Color(0xFF111111) else Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(shape)
            .background(bgTrack)
            .border(if (isNothing) 1.dp else 0.8.dp, borderCol, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val handlePad = 14.dp.toPx()
                    val usable = (size.width - handlePad * 2f).coerceAtLeast(1f)
                    val startX = handlePad + currentStart * usable
                    val endX = handlePad + currentEnd * usable
                    val dragStart = abs(down.position.x - startX) <= abs(down.position.x - endX)

                    fun applyAt(px: Float) {
                        val f = ((px - handlePad) / usable).coerceIn(0f, 1f)
                        if (dragStart) {
                            currentCallback(f, currentEnd)
                        } else {
                            currentCallback(currentStart, f)
                        }
                    }

                    applyAt(down.position.x)
                    drag(down.id) { change ->
                        change.consume()
                        applyAt(change.position.x)
                    }
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val handleW = 12.dp.toPx()
            val handlePad = 14.dp.toPx()
            val usable = (size.width - handlePad * 2f).coerceAtLeast(1f)
            val leftX = handlePad + startFraction * usable
            val rightX = handlePad + endFraction * usable
            val centerY = size.height / 2f
            val maxBarH = size.height * 0.62f

            // Active window highlight fill
            drawRect(
                color = accentColor.copy(alpha = if (isLight) 0.14f else 0.18f),
                topLeft = Offset(leftX, 0f),
                size = Size((rightX - leftX).coerceAtLeast(0f), size.height),
            )

            // Waveform bars (accent inside active window, muted outside)
            val barCount = bars.size
            val slotW = usable / barCount
            val barW = (slotW * 0.56f).coerceAtLeast(2.dp.toPx())
            for (i in 0 until barCount) {
                val bx = handlePad + i * slotW + (slotW - barW) / 2f
                val bh = bars[i] * maxBarH
                val inWindow = (bx + barW / 2f) in leftX..rightX
                drawRoundRect(
                    color = if (inWindow) accentColor else inactiveBar,
                    topLeft = Offset(bx, centerY - bh / 2f),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
            }

            // Dimmed cropped regions on LEFT (start cropped) & RIGHT (end cropped)
            if (leftX > 0f) {
                drawRect(
                    color = dimMask,
                    topLeft = Offset(0f, 0f),
                    size = Size(leftX, size.height),
                )
            }
            if (rightX < size.width) {
                drawRect(
                    color = dimMask,
                    topLeft = Offset(rightX, 0f),
                    size = Size((size.width - rightX).coerceAtLeast(0f), size.height),
                )
            }

            // Top & bottom trim window rails
            val railH = 3.dp.toPx()
            drawRect(
                color = accentColor,
                topLeft = Offset(leftX, 0f),
                size = Size((rightX - leftX).coerceAtLeast(0f), railH),
            )
            drawRect(
                color = accentColor,
                topLeft = Offset(leftX, size.height - railH),
                size = Size((rightX - leftX).coerceAtLeast(0f), railH),
            )

            // Playhead line during live preview
            if (playheadFraction != null) {
                val px = handlePad + playheadFraction * usable
                drawLine(
                    color = Color.White,
                    start = Offset(px, 4.dp.toPx()),
                    end = Offset(px, size.height - 4.dp.toPx()),
                    strokeWidth = 2.2.dp.toPx(),
                )
            }

            // Left handle (crops from front)
            val lhLeft = (leftX - handleW / 2f).coerceAtLeast(0f)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(lhLeft, 0f),
                size = Size(handleW, size.height),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawRoundRect(
                color = handleInk.copy(alpha = 0.85f),
                topLeft = Offset(lhLeft + handleW * 0.38f, size.height * 0.32f),
                size = Size(handleW * 0.24f, size.height * 0.36f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )

            // Right handle (crops from back)
            val rhLeft = (rightX - handleW / 2f).coerceAtMost(size.width - handleW)
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(rhLeft, 0f),
                size = Size(handleW, size.height),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawRoundRect(
                color = handleInk.copy(alpha = 0.85f),
                topLeft = Offset(rhLeft + handleW * 0.38f, size.height * 0.32f),
                size = Size(handleW * 0.24f, size.height * 0.36f),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

private suspend fun exportTrimmedClip(
    context: Context,
    sourceUri: Uri,
    title: String,
    startMs: Long,
    endMs: Long,
    asRingtone: Boolean,
): Uri {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        throw IOException("Audio trimming requires Android 10 or newer.")
    }
    val dir = File(context.cacheDir, "trim").apply { mkdirs() }
    val tempOut = File(dir, "joyit_trim_${System.nanoTime()}.m4a")
    try {
        suspendCancellableCoroutine { cont ->
            val transformer = Transformer.Builder(context)
                .setLooper(Looper.getMainLooper())
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cont.isActive) cont.resume(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        if (cont.isActive) cont.resumeWithException(exportException)
                    }
                })
                .build()
            cont.invokeOnCancellation { runCatching { transformer.cancel() } }
            val clippedItem = MediaItem.Builder()
                .setUri(sourceUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(startMs)
                        .setEndPositionMs(endMs)
                        .build(),
                )
                .build()
            val edited = EditedMediaItem.Builder(clippedItem)
                .setRemoveVideo(true)
                .build()
            transformer.start(edited, tempOut.absolutePath)
        }
        return withContext(Dispatchers.IO) {
            val safeTitle = title
                .replace(Regex("[^a-zA-Z0-9._ -]"), "")
                .trim()
                .ifBlank { "JoyIT_Clip" }
                .take(36)
            val suffix = if (asRingtone) "Ringtone" else "Clip"
            val fileBase = "${safeTitle}_${suffix}_${System.currentTimeMillis() % 10000}"
            val folder = if (asRingtone) RINGTONE_FOLDER else TRIM_FOLDER
            val resolver = context.contentResolver
            val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val clipDurationMs = (endMs - startMs).coerceAtLeast(1_000L)
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$fileBase.m4a")
                put(MediaStore.MediaColumns.MIME_TYPE, "audio/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                put(MediaStore.Audio.Media.TITLE, "$safeTitle ($suffix)")
                put(MediaStore.Audio.Media.DURATION, clipDurationMs)
                // Always mark IS_MUSIC = 1 so JoyIT & other music players index it immediately.
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
                put(MediaStore.Audio.Media.IS_RINGTONE, if (asRingtone) 1 else 0)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val destUri = resolver.insert(collection, values) ?: throw IOException("MediaStore insert failed")
            resolver.openOutputStream(destUri)?.use { out ->
                tempOut.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IOException("Could not open output stream")
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(destUri, values, null, null)

            // Inherit custom cover art (and artist/album overrides) from the source track,
            // or preserve its embedded cover art so ringtones/clips never lose artwork.
            val sourceAudioId = runCatching { ContentUris.parseId(sourceUri) }.getOrDefault(-1L)
            val newAudioId = runCatching { ContentUris.parseId(destUri) }.getOrDefault(-1L)
            if (newAudioId > 0L) {
                val copiedCustom = if (sourceAudioId > 0L) {
                    TrackMetadataStore.inheritFrom(
                        context = context,
                        sourceAudioId = sourceAudioId,
                        targetAudioId = newAudioId,
                    )
                } else {
                    false
                }
                if (!copiedCustom) {
                    runCatching {
                        val embedded = AudioArtworkLoader.load(context, sourceUri, null, 720)
                        if (embedded != null) {
                            TrackMetadataStore.saveCoverBitmap(context, newAudioId, embedded)
                            embedded.recycle()
                        }
                    }
                }
            }

            // Trigger immediate MediaStore & ContentObserver refresh so the clip shows up instantly.
            runCatching { resolver.notifyChange(destUri, null) }
            runCatching { resolver.notifyChange(collection, null) }
            runCatching { resolver.notifyChange(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, null) }

            val scanPath = runCatching {
                resolver.query(destUri, arrayOf(MediaStore.Audio.Media.DATA), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: File(Environment.getExternalStorageDirectory(), "$folder/$fileBase.m4a").absolutePath
            runCatching {
                MediaScannerConnection.scanFile(
                    context.applicationContext,
                    arrayOf(scanPath),
                    arrayOf("audio/mp4"),
                ) { _, _ ->
                    runCatching { resolver.notifyChange(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, null) }
                }
            }
            destUri
        }
    } finally {
        runCatching { tempOut.delete() }
    }
}

private fun notifyClipSaved(
    context: Context,
    title: String,
    folder: String,
    asRingtone: Boolean,
    appliedAsDefault: Boolean,
) {
    val label = title.ifBlank { "Audio clip" }
    val heading = when {
        appliedAsDefault -> "Ringtone saved & applied"
        asRingtone -> "Ringtone saved"
        else -> "Audio clip saved"
    }
    val message = if (appliedAsDefault) {
        "$label set as phone ringtone ($folder)"
    } else {
        "$label saved to $folder"
    }

    Toast.makeText(context, heading, Toast.LENGTH_SHORT).show()

    val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!canPost) return

    runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(TRIM_CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    TRIM_CHANNEL_ID,
                    "JoyIT Tools",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        val notification = NotificationCompat.Builder(context, TRIM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_audio)
            .setContentTitle(heading)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify((System.currentTimeMillis() % 100_000L).toInt() + 4100, notification)
    }
}