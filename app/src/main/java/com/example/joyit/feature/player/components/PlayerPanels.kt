package com.example.joyit.feature.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatSize
import com.example.joyit.core.util.smartSearchFilter
import com.example.joyit.data.subtitle.DeviceSubtitleFile
import com.example.joyit.domain.model.SubtitleBackground
import com.example.joyit.domain.model.SubtitlePosition
import com.example.joyit.domain.model.SubtitlePrefs
import com.example.joyit.domain.model.SubtitleSize
import com.example.joyit.domain.model.SubtitleTextColor
import com.example.joyit.feature.player.InfoRow
import com.example.joyit.feature.player.TrackOption

@Composable
fun PlayerPanel(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    scrollBody: Boolean = true,
    onBackClick: (() -> Unit)? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.scrim.copy(alpha = if (isNothing) 0.46f else 0.36f))
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
    ) {
        val landscape = maxWidth > maxHeight
        val panelModifier = if (landscape) {
            Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 10.dp, top = 10.dp, bottom = 10.dp)
                .width(332.dp)
                .heightIn(max = maxHeight * 0.86f)
        } else {
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 376.dp)
                .fillMaxWidth()
                .heightIn(max = minOf(maxHeight * 0.60f, 416.dp))
        }
        GlassSurface(
            modifier = panelModifier.pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = playerGlassFill(),
            elevation = if (isNothing) 0.dp else 12.dp,
            floating = !isNothing,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (onBackClick != null) 10.dp else 16.dp,
                            end = 10.dp,
                            top = 8.dp,
                            bottom = 6.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onBackClick != null) {
                        GlassIconBadge(
                            modifier = Modifier
                                .size(34.dp)
                                .glassClickable(onClick = onBackClick),
                            shape = CircleShape,
                            elevation = if (isNothing) 0.dp else 2.dp,
                            floating = false,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        text = title,
                        style = JoyTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    headerAction?.invoke()
                    GlassIconBadge(
                        modifier = Modifier
                            .size(34.dp)
                            .glassClickable(onClick = onDismiss),
                        shape = CircleShape,
                        elevation = if (isNothing) 0.dp else 2.dp,
                        floating = false,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = accent,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isNothing) 1.dp else 0.7.dp)
                        .background(if (isNothing) colors.nothingBorder else colors.dividerSecondary),
                )
                Column(
                    modifier = if (scrollBody) {
                        Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 8.dp)
                    } else {
                        Modifier
                            .weight(1f, fill = false)
                            .padding(bottom = 6.dp)
                    },
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val rowShape = JoyTheme.shapes.small
    val bgModifier = when {
        !selected -> Modifier
            .clip(rowShape)
            .background(Color.Transparent)
        isNothing -> Modifier
            .clip(rowShape)
            .background(accent.copy(alpha = if (colors.isLight) 0.12f else 0.16f))
            .border(1.dp, accent.copy(alpha = 0.72f), rowShape)
        isNeumorph -> {
            val activeSurface = lerp(
                colors.neuSurfaceElevated,
                accent,
                if (colors.isLight) 0.14f else 0.20f,
            )
            Modifier
                .neumorphicShadow(
                    shape = rowShape,
                    surfaceColor = activeSurface,
                    offset = 1.8.dp,
                    blur = 4.dp,
                    cornerRadius = 12.dp,
                    floating = false,
                )
                .clip(rowShape)
                .background(activeSurface)
                .border(0.6.dp, accent.copy(alpha = 0.45f), rowShape)
        }
        else -> Modifier
            .clip(rowShape)
            .background(accent.copy(alpha = 0.14f))
            .border(0.8.dp, accent.copy(alpha = 0.44f), rowShape)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .then(bgModifier)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JoyTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = when {
                    !enabled -> colors.textDisabled
                    selected -> accent
                    else -> colors.textPrimary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = if (enabled) colors.textSecondary else colors.textDisabled,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun AudioPanel(
    tracks: List<TrackOption>,
    onSelect: (TrackOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    PlayerPanel(title = "Audio Track", onDismiss = onDismiss) {
        Spacer(modifier = Modifier.height(6.dp))
        if (tracks.isEmpty()) {
            Text(
                text = "This video has no audio tracks.",
                style = JoyTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        tracks.forEach { track ->
            OptionRow(
                title = track.label,
                detail = if (track.supported) track.detail else "Not supported on this device",
                selected = track.selected,
                enabled = track.supported,
                onClick = { onSelect(track) },
            )
        }
    }
}

@Composable
fun SubtitlePanel(
    tracks: List<TrackOption>,
    prefs: SubtitlePrefs,
    initialTab: Int,
    deviceSubtitles: List<DeviceSubtitleFile>,
    scanningSubtitles: Boolean,
    onScanDeviceSubtitles: () -> Unit,
    onSelectDeviceSubtitle: (DeviceSubtitleFile) -> Unit,
    onBrowseSystemPicker: () -> Unit,
    onSelectTrack: (TrackOption?) -> Unit,
    onStyleChange: ((SubtitlePrefs) -> SubtitlePrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var tab by remember { mutableIntStateOf(initialTab) }
    var browsingDevice by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(browsingDevice) {
        if (browsingDevice && deviceSubtitles.isEmpty()) onScanDeviceSubtitles()
    }

    if (browsingDevice) {
        val filtered = remember(deviceSubtitles, query) {
            smartSearchFilter(
                items = deviceSubtitles,
                query = query,
                primary = { it.displayName },
                secondary = { listOf(it.folderName, it.extension) },
            )
        }
        val searchBoxMod = when {
            isNothing -> Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(38.dp)
                .clip(JoyTheme.shapes.pill)
                .background(colors.nothingCanvas)
                .border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
                .padding(horizontal = 12.dp)
            isNeumorph -> Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(38.dp)
                .neumorphicShadow(
                    shape = JoyTheme.shapes.pill,
                    surfaceColor = colors.neuSurfaceElevated,
                    offset = 1.5.dp,
                    blur = 4.dp,
                    cornerRadius = 50.dp,
                    floating = false,
                )
                .clip(JoyTheme.shapes.pill)
                .background(colors.neuSurfaceElevated)
                .border(0.6.dp, colors.dividerSecondary.copy(alpha = 0.55f), JoyTheme.shapes.pill)
                .padding(horizontal = 12.dp)
            else -> Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .height(38.dp)
                .clip(JoyTheme.shapes.pill)
                .background(colors.glassOverlay)
                .border(0.85.dp, colors.glassBorder, JoyTheme.shapes.pill)
                .padding(horizontal = 12.dp)
        }
        val browseBtnMod = when {
            isNothing -> Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .height(38.dp)
                .clip(JoyTheme.shapes.pill)
                .background(colors.nothingCanvas)
                .border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
            isNeumorph -> {
                val raisedPill = lerp(
                    colors.neuSurface,
                    Color.White,
                    if (colors.isLight) 0.58f else 0.12f,
                )
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .height(38.dp)
                    .neumorphicShadow(
                        shape = JoyTheme.shapes.pill,
                        surfaceColor = raisedPill,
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
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .height(38.dp)
                .clip(JoyTheme.shapes.pill)
                .background(colors.glassOverlay)
                .border(0.8.dp, colors.glassBorder, JoyTheme.shapes.pill)
        }
        PlayerPanel(
            title = "Phone Subtitles (${filtered.size})",
            onDismiss = onDismiss,
            scrollBody = false,
            onBackClick = { browsingDevice = false },
            headerAction = {
                GlassIconBadge(
                    modifier = Modifier
                        .size(34.dp)
                        .glassClickable(onClick = onScanDeviceSubtitles),
                    shape = CircleShape,
                    elevation = if (isNothing) 0.dp else 2.dp,
                    floating = false,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rescan subtitles",
                        tint = accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
            },
        ) {
            Row(
                modifier = searchBoxMod,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search .srt, .vtt, .ass, .lrc...",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = JoyTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = colors.textPrimary,
                        ),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = accent,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { query = "" },
                            ),
                    )
                }
            }
            if (scanningSubtitles) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            color = accent,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.2.dp,
                        )
                        Text(
                            text = "Scanning subtitle files...",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
            } else if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (query.isBlank()) "No subtitle files found" else "No match for \"$query\"",
                        style = JoyTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Use the file picker below if stored in a restricted folder.",
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    items(filtered, key = { "${it.uri}_${it.displayName}" }) { sub ->
                        val badgeFill = when {
                            isNothing && sub.isBestMatch -> accent.copy(alpha = 0.16f)
                            isNothing -> colors.nothingCanvas
                            isNeumorph && sub.isBestMatch -> lerp(
                                lerp(colors.neuSurface, Color.White, if (colors.isLight) 0.58f else 0.12f),
                                accent,
                                0.18f,
                            )
                            isNeumorph -> colors.iconGlassFill
                            sub.isBestMatch -> accent.copy(alpha = 0.16f)
                            else -> colors.iconGlassFill
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(JoyTheme.shapes.small)
                                .background(if (sub.isBestMatch) accent.copy(alpha = 0.08f) else Color.Transparent)
                                .then(
                                    if (isNothing && sub.isBestMatch) {
                                        Modifier.border(
                                            1.dp,
                                            accent.copy(alpha = 0.62f),
                                            JoyTheme.shapes.small,
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSelectDeviceSubtitle(sub) },
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassIconBadge(
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                fill = badgeFill,
                                elevation = if (isNothing) 0.dp else 3.dp,
                                floating = false,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = sub.displayName,
                                        style = JoyTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (sub.isBestMatch) {
                                        Box(
                                            modifier = Modifier
                                                .clip(JoyTheme.shapes.pill)
                                                .background(accent.copy(alpha = 0.18f))
                                                .then(
                                                    if (isNothing) {
                                                        Modifier.border(
                                                            1.dp,
                                                            accent.copy(alpha = 0.65f),
                                                            JoyTheme.shapes.pill,
                                                        )
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = "Match",
                                                style = JoyTheme.typography.labelMedium.copy(
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                                                ),
                                                color = accent,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${sub.folderName} · ${formatSize(sub.sizeBytes)} · ${sub.extension}",
                                    style = JoyTheme.typography.bodySmall.copy(
                                        fontSize = 11.sp,
                                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodySmall.fontFamily,
                                    ),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = browseBtnMod
                    .glassClickable(onClick = onBrowseSystemPicker)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Browse system files",
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    color = colors.textSecondary,
                )
            }
        }
        return
    }
    PlayerPanel(title = "Subtitles", onDismiss = onDismiss) {
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            GlassSegmentedControl(
                options = listOf("Tracks", "Style"),
                selectedIndex = tab,
                onSelect = { tab = it },
            )
        }
        if (tab == 0) {
            OptionRow("Off", null, tracks.none { it.selected }, onClick = { onSelectTrack(null) })
            tracks.forEach { track ->
                OptionRow(
                    title = track.label,
                    detail = if (track.supported) track.detail else "Not supported on this device",
                    selected = track.selected,
                    enabled = track.supported,
                    onClick = { onSelectTrack(track) },
                )
            }
            val addSubMod = when {
                isNothing -> Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .heightIn(min = 48.dp)
                    .clip(JoyTheme.shapes.button)
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent.copy(alpha = 0.72f), JoyTheme.shapes.button)
                isNeumorph -> {
                    val raisedBtn = lerp(
                        colors.neuSurface,
                        Color.White,
                        if (colors.isLight) 0.58f else 0.12f,
                    )
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .heightIn(min = 48.dp)
                        .neumorphicShadow(
                            shape = JoyTheme.shapes.button,
                            surfaceColor = raisedBtn,
                            offset = 2.5.dp,
                            blur = 6.dp,
                            cornerRadius = 14.dp,
                            floating = true,
                        )
                        .clip(JoyTheme.shapes.button)
                        .border(
                            0.6.dp,
                            Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                            JoyTheme.shapes.button,
                        )
                }
                else -> Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .heightIn(min = 48.dp)
                    .clip(JoyTheme.shapes.button)
                    .background(accent.copy(alpha = 0.13f))
                    .border(0.85.dp, accent.copy(alpha = 0.42f), JoyTheme.shapes.button)
            }
            Row(
                modifier = addSubMod
                    .glassClickable {
                        query = ""
                        browsingDevice = true
                        onScanDeviceSubtitles()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Subtitles,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add subtitle from phone",
                        style = JoyTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Auto-finds .srt, .vtt, .ass, .ttml & .lrc",
                        style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                    )
                }
            }
        } else {
            SubtitleStylePreview(prefs = prefs)
            StyleLabel("Color")
            SubtitleColorRow(
                selected = prefs.color,
                accent = accent,
                onSelect = { chosen -> onStyleChange { p -> p.copy(color = chosen) } },
            )
            StyleLabel("Size")
            ChipRow(SubtitleSize.entries, prefs.size, { it.label }) { chosen ->
                onStyleChange { p -> p.copy(size = chosen) }
            }
            StyleLabel("Background")
            ChipRow(SubtitleBackground.entries, prefs.background, { it.label }) { chosen ->
                onStyleChange { p -> p.copy(background = chosen) }
            }
            StyleLabel("Position")
            ChipRow(SubtitlePosition.entries, prefs.position, { it.label }) { chosen ->
                onStyleChange { p -> p.copy(position = chosen) }
            }
        }
    }
}

@Composable
private fun SubtitleStylePreview(prefs: SubtitlePrefs) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isThemeSync = prefs.color == SubtitleTextColor.THEME
    val themeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val previewTextColor = when {
        !isThemeSync -> Color(prefs.color.argb)
        colors.isLight && prefs.background == SubtitleBackground.BOX ->
            lerp(colors.textPrimary, themeAccent, 0.18f)
        colors.isLight -> lerp(Color.White, themeAccent, 0.22f)
        else -> lerp(Color.White, themeAccent, 0.28f)
    }
    val previewBoxColor = when {
        prefs.background != SubtitleBackground.BOX -> Color.Transparent
        isThemeSync && colors.isLight -> lerp(colors.background, themeAccent, 0.10f).copy(alpha = 0.90f)
        isThemeSync -> lerp(colors.backgroundSecondary, themeAccent, 0.18f).copy(alpha = 0.86f)
        else -> Color.Black.copy(alpha = 0.70f)
    }
    val previewSize = when (prefs.size) {
        SubtitleSize.SMALL -> 11.5.sp
        SubtitleSize.MEDIUM -> 13.5.sp
        SubtitleSize.LARGE -> 15.5.sp
        SubtitleSize.EXTRA_LARGE -> 17.5.sp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp)
            .height(44.dp)
            .clip(JoyTheme.shapes.small)
            .background(Color(0xFF14111D))
            .border(
                width = if (isNothing) 1.dp else 0.7.dp,
                color = if (isNothing) colors.nothingBorder else colors.dividerSecondary,
                shape = JoyTheme.shapes.small,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(JoyTheme.shapes.small)
                .background(previewBoxColor)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = if (isThemeSync) "Theme synced subtitle preview" else "Subtitle style preview",
                style = JoyTheme.typography.bodyMedium.copy(
                    fontSize = previewSize,
                    fontWeight = FontWeight.Medium,
                ),
                color = previewTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SubtitleColorRow(
    selected: SubtitleTextColor,
    accent: Color,
    onSelect: (SubtitleTextColor) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val pillShape = JoyTheme.shapes.pill
    val selectedInk = if (colors.accentEnd.luminance() > 0.62f) Color(0xFF141418) else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SubtitleTextColor.entries.forEach { option ->
            val isSelected = option == selected
            val isTheme = option == SubtitleTextColor.THEME
            val pillMod = when {
                isSelected && isNothing -> Modifier
                    .height(32.dp)
                    .clip(pillShape)
                    .background(JoyAccent.brush)
                    .border(1.dp, colors.accentEnd, pillShape)
                isSelected -> Modifier
                    .height(32.dp)
                    .accentGlowShadow(
                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.38f),
                        offsetY = 2.dp,
                        blur = 7.dp,
                        cornerRadius = 16.dp,
                    )
                    .clip(pillShape)
                    .background(JoyAccent.brush)
                    .then(
                        if (!isNeumorph) {
                            Modifier.border(0.8.dp, Color.White.copy(alpha = 0.45f), pillShape)
                        } else {
                            Modifier
                        },
                    )
                isNothing -> Modifier
                    .height(32.dp)
                    .clip(pillShape)
                    .background(colors.nothingCanvas)
                    .border(1.dp, colors.nothingBorder, pillShape)
                isNeumorph -> {
                    val raisedPill = lerp(
                        colors.neuSurface,
                        Color.White,
                        if (colors.isLight) 0.58f else 0.12f,
                    )
                    Modifier
                        .height(32.dp)
                        .neumorphicShadow(
                            shape = pillShape,
                            surfaceColor = raisedPill,
                            offset = 2.5.dp,
                            blur = 5.5.dp,
                            cornerRadius = 16.dp,
                            floating = true,
                        )
                        .clip(pillShape)
                        .border(
                            0.6.dp,
                            Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                            pillShape,
                        )
                }
                else -> Modifier
                    .height(32.dp)
                    .clip(pillShape)
                    .background(colors.glassOverlay)
                    .border(0.8.dp, colors.glassBorder, pillShape)
            }
            Row(
                modifier = pillMod
                    .glassClickable { onSelect(option) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .then(
                            if (isTheme) {
                                Modifier.background(JoyAccent.brush)
                            } else {
                                Modifier.background(Color(option.argb))
                            },
                        )
                        .border(
                            width = 0.8.dp,
                            color = if (isSelected) selectedInk.copy(alpha = 0.82f) else accent.copy(alpha = 0.35f),
                            shape = CircleShape,
                        ),
                )
                Text(
                    text = option.label,
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) selectedInk else colors.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StyleLabel(text: String) {
    Text(
        text = text,
        style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp),
        color = JoyTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 5.dp),
    )
}

@Composable
private fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val pillShape = JoyTheme.shapes.pill
    val selectedInk = if (colors.accentEnd.luminance() > 0.62f) Color(0xFF141418) else Color.White
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val chipMod = when {
                isSelected && isNothing -> Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(pillShape)
                    .background(JoyAccent.brush)
                    .border(1.dp, colors.accentEnd, pillShape)
                isSelected -> Modifier
                    .weight(1f)
                    .height(32.dp)
                    .accentGlowShadow(
                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.38f),
                        offsetY = 2.dp,
                        blur = 7.dp,
                        cornerRadius = 16.dp,
                    )
                    .clip(pillShape)
                    .background(JoyAccent.brush)
                    .then(
                        if (!isNeumorph) {
                            Modifier.border(0.8.dp, Color.White.copy(alpha = 0.45f), pillShape)
                        } else {
                            Modifier
                        },
                    )
                isNothing -> Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(pillShape)
                    .background(colors.nothingCanvas)
                    .border(1.dp, colors.nothingBorder, pillShape)
                isNeumorph -> {
                    val raisedPill = lerp(
                        colors.neuSurface,
                        Color.White,
                        if (colors.isLight) 0.58f else 0.12f,
                    )
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .neumorphicShadow(
                            shape = pillShape,
                            surfaceColor = raisedPill,
                            offset = 2.5.dp,
                            blur = 5.5.dp,
                            cornerRadius = 16.dp,
                            floating = true,
                        )
                        .clip(pillShape)
                        .border(
                            0.6.dp,
                            Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                            pillShape,
                        )
                }
                else -> Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(pillShape)
                    .background(colors.glassOverlay)
                    .border(0.8.dp, colors.glassBorder, pillShape)
            }
            Box(
                modifier = chipMod.glassClickable { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) selectedInk else colors.textPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun InfoPanel(rows: List<InfoRow>, onDismiss: () -> Unit) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    PlayerPanel(title = "Video Info", onDismiss = onDismiss) {
        Spacer(modifier = Modifier.height(6.dp))
        if (rows.isEmpty()) {
            Text(
                text = "No information available yet.",
                style = JoyTheme.typography.bodyMedium,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )
        }
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = row.label,
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.widthIn(min = 88.dp, max = 104.dp),
                )
                Text(
                    text = row.value,
                    style = JoyTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodyMedium.fontFamily,
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun VideoMenu(
    speed: Float,
    scaleLabel: String,
    onSpeed: () -> Unit,
    onScale: () -> Unit,
    onSubtitleStyle: () -> Unit,
    onInfo: () -> Unit,
    onPictureInPicture: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val isNothing = JoyTheme.colors.isNothing
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
        contentAlignment = Alignment.TopEnd,
    ) {
        GlassSurface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp, end = 12.dp)
                .widthIn(min = 240.dp, max = 280.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.card,
            fill = playerGlassFill(),
            elevation = if (isNothing) 0.dp else 12.dp,
            floating = !isNothing,
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                MenuRow(Icons.Rounded.Speed, "Playback speed", formatSpeed(speed), onSpeed)
                MenuRow(Icons.Rounded.AspectRatio, "Screen fit", scaleLabel, onScale)
                MenuRow(Icons.Rounded.Subtitles, "Subtitle style", null, onSubtitleStyle)
                MenuRow(Icons.Rounded.Info, "Video info", null, onInfo)
                if (onPictureInPicture != null) {
                    MenuRow(Icons.Rounded.PictureInPictureAlt, "Picture-in-picture", null, onPictureInPicture)
                }
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, label: String, trailing: String?, onClick: () -> Unit) {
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassIconBadge(
            modifier = Modifier.size(32.dp),
            shape = CircleShape,
            elevation = if (isNothing) 0.dp else 3.dp,
            floating = false,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        }
        Text(label, style = JoyTheme.typography.bodyLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
        if (trailing != null) {
            Text(
                trailing,
                style = JoyTheme.typography.bodyMedium.copy(
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodyMedium.fontFamily,
                ),
                color = colors.textSecondary,
            )
        }
    }
}