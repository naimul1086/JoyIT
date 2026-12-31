package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.convert.ExportFormatPicker
import com.example.joyit.feature.player.components.playerGlassFill
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.playback.AudioVibePreset
import com.example.joyit.feature.tools.AudioTrimmerSheet
import com.example.joyit.feature.tools.TagCoverEditorSheet
import com.example.joyit.service.playback.AudioVibeState
import com.example.joyit.service.playback.MediaIds
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MIN_SPEED = 0.65f
private const val MAX_SPEED = 1.35f

private val PRESET_OPTIONS = listOf(
    AudioVibePreset.NORMAL,
    AudioVibePreset.SLOWED_REVERB,
    AudioVibePreset.LOFI_CHILL,
    AudioVibePreset.DEEP_SLOWED,
    AudioVibePreset.HALL_REVERB,
    AudioVibePreset.SPED_UP,
)

fun audioPresetIcon(preset: AudioVibePreset): ImageVector = when (preset) {
    AudioVibePreset.NORMAL -> Icons.Rounded.MusicNote
    AudioVibePreset.SLOWED_REVERB -> Icons.Rounded.AutoAwesome
    AudioVibePreset.LOFI_CHILL -> Icons.Rounded.Headphones
    AudioVibePreset.DEEP_SLOWED -> Icons.Rounded.NightsStay
    AudioVibePreset.HALL_REVERB -> Icons.Rounded.SurroundSound
    AudioVibePreset.SPED_UP -> Icons.Rounded.Bolt
    AudioVibePreset.CUSTOM -> Icons.Rounded.Tune
}

private enum class OverflowToolSheet {
    None,
    Trimmer,
    TagEditor,
    AbBookmarks,
}

/**
 * Top-right 3-dot overflow menu on Now Playing: gives quick access to Mode (Lo-fi / Slowed + Reverb),
 * Equalizer, Sleep Timer, Share Story Card, Audio Trimmer / Ringtone Maker, Offline Tag & Cover Editor,
 * and File Actions.
 */
@Composable
fun NowPlayingOverflowMenu(
    activeModeName: String,
    modeActive: Boolean,
    eqEnabled: Boolean,
    sleepLabel: String,
    sleepActive: Boolean,
    isVideo: Boolean,
    onModeClick: () -> Unit,
    onEqClick: () -> Unit,
    onSleepClick: () -> Unit,
    onFileOptionsClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nowPlayingViewModel: NowPlayingViewModel = hiltViewModel()
    val npState by nowPlayingViewModel.uiState.collectAsStateWithLifecycle()
    val abLoop by nowPlayingViewModel.abLoop.collectAsStateWithLifecycle()
    val bookmarks by nowPlayingViewModel.bookmarks.collectAsStateWithLifecycle()
    val audioId = remember(npState.mediaId) { MediaIds.audioIdOrNull(npState.mediaId) }
    var activeTool by remember { mutableStateOf(OverflowToolSheet.None) }
    var sharingCard by remember { mutableStateOf(false) }

    when (activeTool) {
        OverflowToolSheet.Trimmer -> {
            AudioTrimmerSheet(
                sourceUri = npState.uri,
                trackTitle = npState.title.ifBlank { "JoyIT Track" },
                durationMs = npState.durationMs,
                onPauseMainPlayer = { nowPlayingViewModel.player.value?.pause() },
                onDismiss = {
                    activeTool = OverflowToolSheet.None
                    onDismiss()
                },
            )
            return
        }
        OverflowToolSheet.TagEditor -> {
            if (audioId != null && audioId > 0L) {
                TagCoverEditorSheet(
                    audioId = audioId,
                    audioUri = npState.uri,
                    initialTitle = npState.title,
                    initialSubtitle = npState.subtitle,
                    onSaved = { },
                    onDismiss = {
                        activeTool = OverflowToolSheet.None
                        onDismiss()
                    },
                )
                return
            } else {
                activeTool = OverflowToolSheet.None
            }
        }
        OverflowToolSheet.AbBookmarks -> {
            AbLoopBookmarksSheet(
                viewModel = nowPlayingViewModel,
                onDismiss = {
                    activeTool = OverflowToolSheet.None
                    onDismiss()
                },
            )
            return
        }
        OverflowToolSheet.None -> Unit
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
        contentAlignment = Alignment.TopEnd,
    ) {
        GlassSurface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp, end = 16.dp)
                .widthIn(min = 248.dp, max = 290.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = if (colors.isNothing) RoundedCornerShape(18.dp) else JoyTheme.shapes.card,
            fill = if (colors.isNothing) colors.nothingSurface else playerGlassFill(),
            elevation = 12.dp,
            floating = true,
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                OverflowRow(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Mode",
                    trailing = activeModeName,
                    highlighted = modeActive,
                    onClick = onModeClick,
                )
                OverflowRow(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Equalizer",
                    trailing = if (eqEnabled) "On" else "Off",
                    highlighted = eqEnabled,
                    onClick = onEqClick,
                )
                OverflowRow(
                    icon = Icons.Rounded.Timer,
                    label = "Sleep timer",
                    trailing = if (sleepActive) sleepLabel else null,
                    highlighted = sleepActive,
                    onClick = onSleepClick,
                )
                OverflowRow(
                    icon = Icons.Rounded.Bookmarks,
                    label = "A-B Loop & Bookmarks",
                    trailing = when {
                        abLoop.isActive -> "A-B On"
                        bookmarks.isNotEmpty() -> "${bookmarks.size}"
                        else -> null
                    },
                    highlighted = abLoop.isActive || bookmarks.isNotEmpty(),
                    showArrow = true,
                    onClick = { activeTool = OverflowToolSheet.AbBookmarks },
                )
                if (!isVideo && npState.uri.isNotBlank()) {
                    OverflowRow(
                        icon = Icons.Rounded.Share,
                        label = if (sharingCard) "Creating card..." else "Share story card",
                        trailing = null,
                        highlighted = false,
                        onClick = {
                            if (!sharingCard) {
                                sharingCard = true
                                val accentArgb = (if (colors.isLight) colors.accentStart else colors.accentEnd).toArgb()
                                val bgTopArgb = colors.background.toArgb()
                                val bgBottomArgb = colors.backgroundSecondary.toArgb()
                                val isLightTheme = colors.isLight
                                val isNothingTheme = colors.isNothing
                                val title = npState.title
                                val subtitle = npState.subtitle
                                val uri = npState.uri
                                scope.launch {
                                    try {
                                        shareNowPlayingStoryCard(
                                            context = context,
                                            title = title,
                                            subtitle = subtitle,
                                            audioUri = uri,
                                            accentColor = accentArgb,
                                            bgTopColor = bgTopArgb,
                                            bgBottomColor = bgBottomArgb,
                                            isLight = isLightTheme,
                                            isNothing = isNothingTheme,
                                        )
                                    } finally {
                                        sharingCard = false
                                        onDismiss()
                                    }
                                }
                            }
                        },
                    )
                    OverflowRow(
                        icon = Icons.Rounded.ContentCut,
                        label = "Trim / Ringtone",
                        trailing = null,
                        highlighted = false,
                        showArrow = true,
                        onClick = { activeTool = OverflowToolSheet.Trimmer },
                    )
                }
                if (!isVideo && audioId != null && audioId > 0L) {
                    OverflowRow(
                        icon = Icons.Rounded.Edit,
                        label = "Edit tags & cover",
                        trailing = null,
                        highlighted = false,
                        showArrow = true,
                        onClick = { activeTool = OverflowToolSheet.TagEditor },
                    )
                }
                OverflowRow(
                    icon = Icons.Rounded.MoreHoriz,
                    label = if (isVideo) "Video options" else "Song options",
                    trailing = null,
                    highlighted = false,
                    showArrow = true,
                    onClick = onFileOptionsClick,
                )
            }
        }
    }
}

@Composable
private fun OverflowRow(
    icon: ImageVector,
    label: String,
    trailing: String?,
    highlighted: Boolean,
    showArrow: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val badgeFill = when {
        isNothing && highlighted -> accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f)
        isNothing -> colors.nothingCanvas
        isNeumorph && highlighted -> lerp(
            lerp(colors.neuSurface, Color.White, if (colors.isLight) 0.58f else 0.12f),
            accent,
            if (colors.isLight) 0.14f else 0.24f,
        )
        isNeumorph -> colors.iconGlassFill
        highlighted -> accent.copy(alpha = if (colors.isLight) 0.16f else 0.24f)
        else -> colors.iconGlassFill
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassIconBadge(
            modifier = Modifier.size(34.dp),
            shape = CircleShape,
            fill = badgeFill,
            elevation = if (isNothing) 0.dp else 3.dp,
            floating = false,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = label,
            style = JoyTheme.typography.bodyLarge.copy(
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = JoyTheme.typography.labelMedium,
                color = if (highlighted) accent else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showArrow) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Real-time Lo-fi, Slowed + Reverb, Sped Up and Custom DSP mode panel with direct export-to-device support.
 */
@Composable
fun AudioModePanel(
    state: AudioVibeState,
    trackTitle: String = "",
    onSelectPreset: (AudioVibePreset) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchLockChange: (Boolean) -> Unit,
    onReverbChange: (Float) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onSaveInMode: (AudioExportOptions) -> Unit = {},
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val switchThumbOn = if (JoyAccent.start.luminance() > 0.65f) Color(0xFF111111) else Color.White

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
    ) {
        val landscape = maxWidth > maxHeight
        val position = if (landscape) {
            Modifier
                .align(Alignment.CenterEnd)
                .width(380.dp)
        } else {
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 400.dp)
                .fillMaxWidth()
        }

        GlassSurface(
            modifier = position
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
                .heightIn(max = maxHeight * 0.90f)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = if (isNothing) RoundedCornerShape(18.dp) else JoyTheme.shapes.panel,
            fill = if (isNothing) colors.nothingSurface else playerGlassFill(),
            elevation = 12.dp,
            floating = true,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .glassClickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Close audio mode",
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Text(
                            text = if (isNothing) "AUDIO MODE // DSP" else "Audio mode",
                            style = if (isNothing) {
                                JoyTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.0.sp,
                                )
                            } else {
                                JoyTheme.typography.titleMedium
                            },
                            color = colors.textPrimary,
                        )
                        Text(
                            text = if (state.preset == AudioVibePreset.CUSTOM) {
                                "Custom mix active"
                            } else {
                                state.preset.subtitle
                            },
                            style = JoyTheme.typography.bodySmall,
                            color = if (state.isActive) accent else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (state.isActive) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .glassClickable(onClick = onReset),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset mode to normal",
                                tint = accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                // 2-column preset cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PRESET_OPTIONS.chunked(2).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowPresets.forEach { preset ->
                                VibePresetCard(
                                    preset = preset,
                                    selected = state.preset == preset,
                                    onClick = { onSelectPreset(preset) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Fine-tune section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vinyl pitch lock",
                                style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Lower pitch naturally as speed slows",
                                style = JoyTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = state.pitchLock,
                            onCheckedChange = onPitchLockChange,
                            modifier = Modifier.scale(0.85f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = switchThumbOn,
                                checkedTrackColor = JoyAccent.start,
                                checkedBorderColor = Color.Transparent,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = when {
                                    isNothing -> colors.nothingCanvas
                                    isNeumorph -> lerp(colors.neuSurface, colors.dividerPrimary, if (isLight) 0.55f else 0.45f)
                                    else -> colors.textPrimary.copy(alpha = 0.12f)
                                },
                                uncheckedBorderColor = if (isNothing) colors.nothingBorder else Color.Transparent,
                            ),
                        )
                    }

                    VibeSliderRow(
                        label = "Speed",
                        valueText = String.format(Locale.US, "%.2fx", state.speed),
                        fraction = ((state.speed - MIN_SPEED) / (MAX_SPEED - MIN_SPEED)).coerceIn(0f, 1f),
                        onValueFraction = { f ->
                            val raw = MIN_SPEED + f * (MAX_SPEED - MIN_SPEED)
                            val snapped = (raw * 100f).roundToInt() / 100f
                            onSpeedChange(snapped)
                        },
                        quickChip = if (abs(state.speed - 1.0f) > 0.01f) "1.0x" else null,
                        onQuickChip = { onSpeedChange(1.0f) },
                    )

                    VibeSliderRow(
                        label = "Hall reverb",
                        valueText = "${(state.reverb * 100f).roundToInt()}%",
                        fraction = state.reverb.coerceIn(0f, 1f),
                        onValueFraction = onReverbChange,
                    )

                    VibeSliderRow(
                        label = "Lo-fi warmth",
                        valueText = "${(state.warmth * 100f).roundToInt()}%",
                        fraction = state.warmth.coerceIn(0f, 1f),
                        onValueFraction = onWarmthChange,
                    )

                    if (state.isActive) {
                        var exportOptions by remember { mutableStateOf(AudioExportOptions()) }
                        val previewName = if (trackTitle.isNotBlank()) {
                            "${trackTitle.take(24)}_${state.preset.fileTag}.${exportOptions.format.extension}"
                        } else {
                            "<song>_${state.preset.fileTag}.${exportOptions.format.extension}"
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        ExportFormatPicker(
                            options = exportOptions,
                            onOptionsChange = { exportOptions = it },
                            compact = true,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isNothing) {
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
                                .background(JoyAccent.brush)
                                .glassClickable(onClick = { onSaveInMode(exportOptions) })
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = onAccent,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Save ${exportOptions.format.label} (${state.preset.title})",
                                    style = JoyTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    color = onAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = previewName,
                                    style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                    color = onAccent.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VibePresetCard(
    preset: AudioVibePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (isLight) colors.accentStart else colors.accentEnd
    val shape = JoyTheme.shapes.button
    val selectedInk = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White

    val cardMod = when {
        selected -> modifier
            .then(
                if (isNothing) {
                    Modifier
                } else {
                    Modifier.accentGlowShadow(
                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.38f),
                        offsetY = 2.5.dp,
                        blur = 8.dp,
                        cornerRadius = 16.dp,
                    )
                },
            )
            .clip(shape)
            .background(JoyAccent.brush)
            .then(
                if (!isNeumorph && !isNothing) {
                    Modifier.border(0.8.dp, Color.White.copy(alpha = 0.30f), shape)
                } else {
                    Modifier
                },
            )
        isNothing -> modifier
            .clip(shape)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, shape)
        isNeumorph -> {
            val raisedCard = lerp(
                colors.neuSurface,
                Color.White,
                if (isLight) 0.58f else 0.12f,
            )
            modifier
                .neumorphicShadow(
                    shape = shape,
                    surfaceColor = raisedCard,
                    offset = 2.5.dp,
                    blur = 6.dp,
                    cornerRadius = 16.dp,
                    floating = true,
                )
                .clip(shape)
                .border(
                    0.6.dp,
                    Color.White.copy(alpha = if (isLight) 0.76f else 0.14f),
                    shape,
                )
        }
        else -> {
            val idle = colors.textPrimary.copy(alpha = if (isLight) 0.06f else 0.08f)
            val borderColor = colors.glassBorder.copy(alpha = if (isLight) 0.50f else 0.16f)
            modifier
                .clip(shape)
                .background(Brush.linearGradient(listOf(idle, idle)))
                .border(0.8.dp, borderColor, shape)
        }
    }

    Row(
        modifier = cardMod
            .glassClickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    when {
                        selected -> selectedInk.copy(alpha = 0.16f)
                        isNothing -> colors.nothingSurface
                        isNeumorph -> lerp(colors.neuSurface, Color.White, if (isLight) 0.85f else 0.20f)
                        else -> colors.textPrimary.copy(alpha = if (isLight) 0.07f else 0.10f)
                    },
                )
                .border(
                    width = if (isNothing) 1.dp else 0.6.dp,
                    color = when {
                        selected -> selectedInk.copy(alpha = 0.25f)
                        isNothing -> colors.nothingBorder
                        isNeumorph -> Color.White.copy(alpha = if (isLight) 0.80f else 0.16f)
                        else -> colors.iconGlassBorder
                    },
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = audioPresetIcon(preset),
                contentDescription = null,
                tint = if (selected) selectedInk else accent,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.title,
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = if (selected) selectedInk else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.subtitle,
                style = JoyTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = if (selected) selectedInk.copy(alpha = 0.82f) else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Active",
                tint = selectedInk,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun VibeSliderRow(
    label: String,
    valueText: String,
    fraction: Float,
    onValueFraction: (Float) -> Unit,
    quickChip: String? = null,
    onQuickChip: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shownFraction = dragging ?: fraction

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = JoyTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (quickChip != null && onQuickChip != null) {
                Box(
                    modifier = Modifier
                        .clip(JoyTheme.shapes.pill)
                        .background(
                            if (isNeumorph) {
                                lerp(colors.neuSurface, accent, if (colors.isLight) 0.14f else 0.22f)
                            } else {
                                accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f)
                            },
                        )
                        .then(
                            if (isNothing) {
                                Modifier.border(1.dp, accent, JoyTheme.shapes.pill)
                            } else {
                                Modifier
                            },
                        )
                        .glassClickable(onClick = onQuickChip)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = quickChip,
                        style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = accent,
                    )
                }
            }
            Text(
                text = valueText,
                style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
        }
        GlassSeekBar(
            progress = shownFraction,
            buffered = 0f,
            onSeekPreview = { f ->
                dragging = f
                onValueFraction(f)
            },
            onSeekCommit = { f ->
                onValueFraction(f)
                dragging = null
            },
            activeColor = accent,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}