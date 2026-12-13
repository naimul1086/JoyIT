package com.example.joyit.feature.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.service.playback.SleepTimerState

/**
 * The 3-dot menu: advanced options. Opens below the top bar, on the right.
 * Floats cleanly over video with zero shadows in Nothing UI, matte relief in Neumorph,
 * and crystal sheen in Liquid Glass.
 */
@Composable
fun VideoOptionsMenu(
    speed: Float,
    scaleLabel: String,
    sleepLabel: String,
    onSpeed: () -> Unit,
    onScale: () -> Unit,
    onSleepTimer: () -> Unit,
    onEqualizer: () -> Unit,
    onAudioTracks: () -> Unit,
    onPlayAsAudio: () -> Unit,
    onConvertToAudio: () -> Unit,
    showConvertToAudio: Boolean = true,
    onSubtitleStyle: () -> Unit,
    onInfo: () -> Unit,
    onPictureInPicture: (() -> Unit)?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    onCopyOrMove: () -> Unit = {},
    voiceBoostLabel: String? = null,
    onVoiceBoost: () -> Unit = {},
) {
    val isNothing = JoyTheme.colors.isNothing
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
        contentAlignment = Alignment.TopEnd,
    ) {
        val panelMaxHeight = minOf(maxHeight - 60.dp, 380.dp).coerceAtLeast(120.dp)
        GlassSurface(
            modifier = Modifier
                .padding(top = 48.dp, end = 12.dp)
                .widthIn(min = 236.dp, max = 272.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = playerGlassFill(),
            elevation = if (isNothing) 0.dp else 14.dp,
            floating = !isNothing,
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = panelMaxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
            ) {
                // Playback & Display
                OptionsMenuRow(Icons.Rounded.Speed, "Playback speed", formatSpeed(speed), onSpeed)
                OptionsMenuRow(Icons.Rounded.AspectRatio, "Screen fit", scaleLabel, onScale)
                if (onPictureInPicture != null) {
                    OptionsMenuRow(Icons.Rounded.PictureInPictureAlt, "Picture-in-picture", null, onPictureInPicture)
                }
                MenuGroupDivider()
                // Audio & Subtitles
                OptionsMenuRow(Icons.Rounded.MusicNote, "Audio track", null, onAudioTracks)
                OptionsMenuRow(Icons.Rounded.RecordVoiceOver, "Voice & Boost", voiceBoostLabel, onVoiceBoost)
                OptionsMenuRow(Icons.Rounded.GraphicEq, "Equalizer", null, onEqualizer)
                OptionsMenuRow(Icons.Rounded.Subtitles, "Subtitle style", null, onSubtitleStyle)
                MenuGroupDivider()
                // Audio Mode & Timer
                OptionsMenuRow(Icons.Rounded.Headphones, "Play as audio", null, onPlayAsAudio)
                if (showConvertToAudio) {
                    OptionsMenuRow(Icons.Rounded.AudioFile, "Convert to audio", null, onConvertToAudio)
                }
                OptionsMenuRow(Icons.Rounded.Timer, "Sleep timer", sleepLabel, onSleepTimer)
                MenuGroupDivider()
                // File Actions
                OptionsMenuRow(Icons.AutoMirrored.Rounded.DriveFileMove, "Copy / Move", null, onCopyOrMove)
                OptionsMenuRow(Icons.Rounded.Info, "Video info", null, onInfo)
                OptionsMenuRow(Icons.Rounded.Delete, "Delete", null, onDelete)
            }
        }
    }
}

@Composable
private fun MenuGroupDivider() {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .height(if (isNothing) 1.dp else 0.6.dp)
            .background(if (isNothing) colors.nothingBorder else colors.dividerSecondary),
    )
}

@Composable
private fun OptionsMenuRow(
    icon: ImageVector,
    label: String,
    trailing: String?,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        GlassIconBadge(
            modifier = Modifier.size(32.dp),
            shape = CircleShape,
            elevation = if (isNothing) 0.dp else 3.dp,
            floating = false,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            text = label,
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = JoyTheme.typography.bodySmall.copy(
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodySmall.fontFamily,
                ),
                color = colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SleepTimerPanel(
    state: SleepTimerState,
    onStartMinutes: (Int) -> Unit,
    onEndOfVideo: () -> Unit,
    onOff: () -> Unit,
    onDismiss: () -> Unit,
    itemName: String = "video",
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val selectedInk = if (colors.accentEnd.luminance() > 0.62f) Color(0xFF141418) else Color.White
    var custom by remember { mutableIntStateOf(20) }
    val isActive = state !is SleepTimerState.Off
    val statusTitle = when (state) {
        SleepTimerState.Off -> "Timer is off"
        SleepTimerState.EndOfItem -> "Stops after this $itemName"
        is SleepTimerState.Counting -> "Pauses in ${formatDuration(state.remainingMs)}"
    }
    val statusSub = when (state) {
        SleepTimerState.Off -> "Choose a quick preset or set a custom duration"
        SleepTimerState.EndOfItem -> "Playback will pause once the $itemName finishes"
        is SleepTimerState.Counting -> "Counting down • Tap Turn off to cancel"
    }
    val cardShape = RoundedCornerShape(16.dp)
    val statusCardMod = when {
        isNothing -> {
            val fill = if (isActive) {
                accent.copy(alpha = if (colors.isLight) 0.12f else 0.16f)
            } else {
                colors.nothingCanvas
            }
            Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(fill)
                .border(
                    width = 1.dp,
                    color = if (isActive) accent.copy(alpha = 0.72f) else colors.nothingBorder,
                    shape = cardShape,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        }
        isNeumorph -> {
            val cardFill = if (isActive) {
                lerp(colors.neuSurfaceElevated, accent, if (colors.isLight) 0.14f else 0.20f)
            } else {
                colors.neuSurfaceElevated
            }
            Modifier
                .fillMaxWidth()
                .neumorphicShadow(
                    shape = cardShape,
                    surfaceColor = cardFill,
                    offset = 2.dp,
                    blur = 5.dp,
                    cornerRadius = 16.dp,
                    floating = false,
                )
                .clip(cardShape)
                .background(cardFill)
                .border(
                    width = 0.6.dp,
                    color = if (isActive) accent.copy(alpha = 0.50f) else colors.dividerSecondary.copy(alpha = 0.45f),
                    shape = cardShape,
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        }
        else -> Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                if (isActive) JoyAccent.start.copy(alpha = 0.14f)
                else colors.glassOverlay,
            )
            .border(
                width = 0.85.dp,
                color = if (isActive) accent.copy(alpha = 0.52f) else colors.glassBorder,
                shape = cardShape,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
    }
    val customCardMod = when {
        isNothing -> Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, cardShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
        isNeumorph -> Modifier
            .fillMaxWidth()
            .neumorphicShadow(
                shape = cardShape,
                surfaceColor = colors.neuSurfaceElevated,
                offset = 2.dp,
                blur = 5.dp,
                cornerRadius = 16.dp,
                floating = false,
            )
            .clip(cardShape)
            .background(colors.neuSurfaceElevated)
            .border(0.6.dp, colors.dividerSecondary.copy(alpha = 0.45f), cardShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
        else -> Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(colors.glassOverlay)
            .border(0.85.dp, colors.glassBorder, cardShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    }

    PlayerPanel(title = "Sleep timer", onDismiss = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live status card
            Row(
                modifier = statusCardMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .then(
                                if (!isNothing) {
                                    Modifier.accentGlowShadow(
                                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.42f),
                                        offsetY = 2.dp,
                                        blur = 8.dp,
                                        isCircle = true,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clip(CircleShape)
                            .background(JoyAccent.brush)
                            .then(
                                if (isNothing) {
                                    Modifier.border(1.dp, accent, CircleShape)
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = selectedInk,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    GlassIconBadge(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        elevation = if (isNothing) 0.dp else 3.dp,
                        floating = false,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = statusSub,
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isActive) {
                    val turnOffMod = when {
                        isNothing -> Modifier
                            .clip(JoyTheme.shapes.pill)
                            .background(colors.nothingSurface)
                            .border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
                        isNeumorph -> {
                            val raisedFill = lerp(
                                colors.neuSurface,
                                Color.White,
                                if (colors.isLight) 0.58f else 0.12f,
                            )
                            Modifier
                                .neumorphicShadow(
                                    shape = JoyTheme.shapes.pill,
                                    surfaceColor = raisedFill,
                                    offset = 2.5.dp,
                                    blur = 5.5.dp,
                                    cornerRadius = 50.dp,
                                    floating = true,
                                )
                                .clip(JoyTheme.shapes.pill)
                                .border(
                                    0.6.dp,
                                    Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                                    JoyTheme.shapes.pill,
                                )
                        }
                        else -> Modifier
                            .clip(JoyTheme.shapes.pill)
                            .background(colors.glassElevated)
                            .border(0.8.dp, colors.glassBorder, JoyTheme.shapes.pill)
                    }
                    Box(
                        modifier = turnOffMod
                            .glassClickable(onClick = onOff)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "Turn off",
                            style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            // Quick duration pills (2 clean rows of 3)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SleepPresetChip(
                        label = "Off",
                        selected = state is SleepTimerState.Off,
                        onClick = onOff,
                        modifier = Modifier.weight(1f),
                    )
                    SleepPresetChip(
                        label = "15 min",
                        selected = state is SleepTimerState.Counting && state.totalMs == 15 * 60_000L,
                        onClick = { onStartMinutes(15) },
                        modifier = Modifier.weight(1f),
                    )
                    SleepPresetChip(
                        label = "30 min",
                        selected = state is SleepTimerState.Counting && state.totalMs == 30 * 60_000L,
                        onClick = { onStartMinutes(30) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SleepPresetChip(
                        label = "45 min",
                        selected = state is SleepTimerState.Counting && state.totalMs == 45 * 60_000L,
                        onClick = { onStartMinutes(45) },
                        modifier = Modifier.weight(1f),
                    )
                    SleepPresetChip(
                        label = "60 min",
                        selected = state is SleepTimerState.Counting && state.totalMs == 60 * 60_000L,
                        onClick = { onStartMinutes(60) },
                        modifier = Modifier.weight(1f),
                    )
                    SleepPresetChip(
                        label = "End of $itemName",
                        selected = state is SleepTimerState.EndOfItem,
                        onClick = onEndOfVideo,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Compact custom duration card
            Row(
                modifier = customCardMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Custom",
                    style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.weight(1f))
                StepButton(Icons.Rounded.Remove, "Decrease 5 minutes") {
                    custom = (custom - 5).coerceAtLeast(5)
                }
                Text(
                    text = "$custom min",
                    style = JoyTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.titleMedium.fontFamily,
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 58.dp),
                )
                StepButton(Icons.Rounded.Add, "Increase 5 minutes") {
                    custom = (custom + 5).coerceAtMost(240)
                }
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .then(
                            if (!isNothing) {
                                Modifier.accentGlowShadow(
                                    glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.40f),
                                    offsetY = 2.dp,
                                    blur = 8.dp,
                                    cornerRadius = 18.dp,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clip(JoyTheme.shapes.pill)
                        .background(JoyAccent.brush)
                        .then(
                            when {
                                isNothing -> Modifier.border(1.dp, accent, JoyTheme.shapes.pill)
                                !isNeumorph -> Modifier.border(0.8.dp, Color.White.copy(alpha = 0.45f), JoyTheme.shapes.pill)
                                else -> Modifier
                            },
                        )
                        .glassClickable(onClick = { onStartMinutes(custom) })
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Start",
                        style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = selectedInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val pillShape = JoyTheme.shapes.pill
    val accent = JoyAccent.end
    val selectedInk = if (accent.luminance() > 0.62f) Color(0xFF141418) else Color.White
    val chipMod = when {
        selected && isNothing -> modifier
            .height(40.dp)
            .clip(pillShape)
            .background(JoyAccent.brush)
            .border(1.dp, accent, pillShape)
        selected -> modifier
            .height(40.dp)
            .accentGlowShadow(
                glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.40f),
                offsetY = 2.dp,
                blur = 8.dp,
                cornerRadius = 20.dp,
            )
            .clip(pillShape)
            .background(JoyAccent.brush)
            .then(
                if (!isNeumorph) {
                    Modifier.border(0.85.dp, Color.White.copy(alpha = 0.45f), pillShape)
                } else {
                    Modifier
                },
            )
        isNothing -> modifier
            .height(40.dp)
            .clip(pillShape)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, pillShape)
        isNeumorph -> {
            val raisedPill = lerp(
                colors.neuSurface,
                Color.White,
                if (colors.isLight) 0.58f else 0.12f,
            )
            modifier
                .height(40.dp)
                .neumorphicShadow(
                    shape = pillShape,
                    surfaceColor = raisedPill,
                    offset = 2.5.dp,
                    blur = 5.5.dp,
                    cornerRadius = 50.dp,
                    floating = true,
                )
                .clip(pillShape)
                .border(
                    0.6.dp,
                    Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                    pillShape,
                )
        }
        else -> modifier
            .height(40.dp)
            .clip(pillShape)
            .background(colors.glassOverlay)
            .border(0.8.dp, colors.glassBorder, pillShape)
    }
    Box(
        modifier = chipMod
            .glassClickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) selectedInk else colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    GlassIconBadge(
        modifier = Modifier
            .size(34.dp)
            .glassClickable(onClick = onClick),
        shape = CircleShape,
        elevation = if (colors.isNothing) 0.dp else 3.dp,
        floating = false,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = accent,
            modifier = Modifier.size(17.dp),
        )
    }
}

/**
 * Minimal background-free floating "Start over" prompt over the video, synced with the active theme accent.
 */
@Composable
fun StartOverNotice(
    positionMs: Long?,
    onStartOver: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val endAccent = remember(colors.accentEnd) {
        if (colors.accentEnd.luminance() < 0.26f) lerp(colors.accentEnd, Color.White, 0.40f) else colors.accentEnd
    }
    val textShadow = Shadow(
        color = colors.videoCanvas.copy(alpha = 0.85f),
        offset = Offset(0f, 1.5f),
        blurRadius = 8f,
    )
    // Keep the last value so the notice can slide out cleanly without flashing empty text.
    var last by remember { mutableStateOf(positionMs) }
    LaunchedEffect(positionMs) {
        if (positionMs != null) last = positionMs
    }
    AnimatedVisibility(
        visible = positionMs != null,
        modifier = modifier,
        enter = slideInHorizontally { -it } + fadeIn(),
        exit = slideOutHorizontally { -it } + fadeOut(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(JoyTheme.shapes.pill)
                    .glassClickable(onClick = onStartOver)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        tint = colors.videoCanvas.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(20.dp)
                            .offset(y = 1.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        tint = endAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = "Start over",
                        style = JoyTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            shadow = textShadow,
                        ),
                        color = colors.onVideo,
                    )
                    Text(
                        text = "Resumed at ${formatDuration(last ?: 0L)}",
                        style = JoyTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            shadow = textShadow,
                        ),
                        color = endAccent,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .glassClickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = colors.videoCanvas.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(16.dp)
                        .offset(y = 1.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = colors.onVideo.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}