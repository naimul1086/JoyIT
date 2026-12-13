package com.example.joyit.feature.files

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassDialog
import com.example.joyit.core.designsystem.components.GlassNavShape
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.domain.model.DetailRow
import com.example.joyit.domain.model.MediaFolderOption
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.domain.model.MediaType
import com.example.joyit.feature.convert.ExportFormatPicker
import com.example.joyit.feature.nowplaying.audioPresetIcon
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.playback.AudioVibePreset
import com.example.joyit.service.playback.AudioVibeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Draws the three-dot sheet, the dialogs and the small result message. Place it above everything in JoyApp. */
@Composable
fun MediaActionsHost(
    controller: MediaActionsController,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val menuTarget = controller.menuTarget
    val albumMenuTarget = controller.albumMenuTarget
    val dialog = controller.dialog
    val toast = controller.toast
    val selecting = controller.selecting

    var lastMenuTarget by remember { mutableStateOf(menuTarget) }
    LaunchedEffect(menuTarget) { if (menuTarget != null) lastMenuTarget = menuTarget }
    val sheetTarget = menuTarget ?: lastMenuTarget

    var lastAlbumTarget by remember { mutableStateOf(albumMenuTarget) }
    LaunchedEffect(albumMenuTarget) { if (albumMenuTarget != null) lastAlbumTarget = albumMenuTarget }
    val sheetAlbumTarget = albumMenuTarget ?: lastAlbumTarget

    var lastDialog by remember { mutableStateOf(dialog) }
    LaunchedEffect(dialog) { if (dialog != null) lastDialog = dialog }
    val shownDialog = dialog ?: lastDialog

    var lastToast by remember { mutableStateOf(toast) }
    LaunchedEffect(toast) {
        if (toast != null) {
            lastToast = toast
            delay(2_600)
            controller.clearToast()
        }
    }

    var lastCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(controller.selectedCount) {
        if (controller.selectedCount > 0) lastCount = controller.selectedCount
    }

    if (selecting) {
        BackHandler { controller.clearSelection() }
    }
    if (menuTarget != null || albumMenuTarget != null || dialog != null) {
        BackHandler {
            controller.closeMenu()
            controller.closeAlbumMenu()
            controller.dismissDialog()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = selecting,
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { -it },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(150)) { -it },
        ) {
            SelectionTopBar(
                count = if (controller.selectedCount > 0) controller.selectedCount else lastCount,
                controller = controller,
            )
        }

        AnimatedVisibility(
            visible = selecting,
            enter = fadeIn(tween(150)) + slideInVertically(tween(180)) { it },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(150)) { it },
        ) {
            SelectionBottomBar(controller = controller)
        }

        AnimatedVisibility(
            visible = menuTarget != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
        ) {
            if (sheetTarget != null) ActionSheet(target = sheetTarget, controller = controller)
        }

        AnimatedVisibility(
            visible = albumMenuTarget != null,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
        ) {
            if (sheetAlbumTarget != null) AlbumActionSheet(target = sheetAlbumTarget, controller = controller)
        }

        val visible = dialog != null
        when (val d = shownDialog) {
            is ActionDialog.Rename -> RenameDialog(visible = visible, dialog = d, controller = controller)
            is ActionDialog.ConvertToAudio -> ConvertToAudioDialog(
                visible = visible,
                dialog = d,
                controller = controller,
            )
            is ActionDialog.Delete -> GlassDialog(
                visible = visible,
                title = "Delete Files?",
                message = controller.deleteMessage(d.targets.size),
                confirmText = "Delete",
                onConfirm = { controller.confirmDelete(d.targets) },
                dismissText = "Cancel",
                onDismiss = controller::dismissDialog,
            )
            is ActionDialog.Details -> GlassDialog(
                visible = visible,
                title = "File details",
                message = "",
                confirmText = "Close",
                onConfirm = controller::dismissDialog,
            ) {
                DetailsBody(d.rows)
            }
            is ActionDialog.AddToPlaylist -> AddToPlaylistDialog(
                visible = visible,
                dialog = d,
                controller = controller,
            )
            is ActionDialog.CopyOrMove -> CopyOrMoveDialog(
                visible = visible,
                dialog = d,
                controller = controller,
            )
            is ActionDialog.CreateAlbum -> CreateAlbumDialog(
                visible = visible,
                dialog = d,
                controller = controller,
            )
            is ActionDialog.RenameAlbum -> RenameAlbumDialog(
                visible = visible,
                dialog = d,
                controller = controller,
            )
            is ActionDialog.SaveAudioMode -> SaveAudioModeDialog(
                visible = visible,
                dialog = d,
                controller = controller,
            )
            is ActionDialog.Confirm -> GlassDialog(
                visible = visible,
                title = d.title,
                message = d.message,
                confirmText = d.confirmText,
                onConfirm = {
                    controller.dismissDialog()
                    d.onConfirm()
                },
                dismissText = "Cancel",
                onDismiss = controller::dismissDialog,
            )
            null -> Unit
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 140.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = toast != null,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(300)),
            ) {
                GlassSurface(
                    shape = JoyTheme.shapes.pill,
                    fill = when {
                        isNothing -> colors.nothingSurface
                        isNeumorph -> colors.neuSurfaceElevated
                        colors.isLight -> Color.White.copy(alpha = 0.84f)
                        else -> colors.backgroundTertiary.copy(alpha = 0.94f)
                    },
                    elevation = if (isNothing) 0.dp else 10.dp,
                ) {
                    Text(
                        text = lastToast.orEmpty(),
                        style = JoyTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun selectionBarFill(): Color {
    val colors = JoyTheme.colors
    if (colors.isNothing) return colors.nothingSurface
    if (colors.isNeumorph) return colors.neuSurfaceElevated
    return if (colors.isLight) {
        Color(0xFFF6F2FC).copy(alpha = 0.96f)
    } else {
        Color(0xFF231D33).copy(alpha = 0.96f)
    }
}

@Composable
private fun SelectionTopBar(
    count: Int,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = JoyDimensions.ScreenHorizontal, vertical = 4.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        GlassSurface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(52.dp)
                .pointerInput(Unit) { detectTapGestures { } },
            shape = GlassNavShape,
            fill = selectionBarFill(),
            elevation = if (isNothing) 0.dp else 10.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .glassClickable(onClick = { controller.clearSelection() }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel selection",
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "$count selected",
                    style = JoyTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.titleMedium.fontFamily,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
                SelectAllChip(allSelected = controller.allSelected, onClick = { controller.selectAll() })
            }
        }
    }
}

@Composable
private fun SelectAllChip(
    allSelected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val tint = if (allSelected) colors.textPrimary else onAccent
    val idle = when {
        isNothing -> colors.nothingCanvas
        isNeumorph -> lerp(
            colors.neuSurface,
            colors.textPrimary,
            if (colors.isLight) 0.05f else 0.08f,
        )
        else -> colors.textPrimary.copy(alpha = 0.10f)
    }
    Row(
        modifier = Modifier
            .height(36.dp)
            .then(
                if (isNeumorph && !allSelected) {
                    Modifier.neumorphicShadow(
                        shape = JoyTheme.shapes.pill,
                        offset = 2.dp,
                        spread = 3.5.dp,
                    )
                } else {
                    Modifier
                },
            )
            .clip(JoyTheme.shapes.pill)
            .background(if (allSelected) Brush.linearGradient(listOf(idle, idle)) else JoyAccent.brush)
            .then(
                when {
                    isNothing && allSelected -> Modifier.border(
                        1.dp,
                        colors.nothingBorder,
                        JoyTheme.shapes.pill,
                    )
                    isNothing -> Modifier.border(
                        1.dp,
                        accent,
                        JoyTheme.shapes.pill,
                    )
                    isNeumorph && allSelected -> Modifier.border(
                        0.7.dp,
                        colors.dividerSecondary.copy(alpha = 0.65f),
                        JoyTheme.shapes.pill,
                    )
                    else -> Modifier
                },
            )
            .glassClickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (allSelected) Icons.Rounded.Deselect else Icons.Rounded.SelectAll,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = if (allSelected) "Unselect all" else "Select all",
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun SelectionBottomBar(controller: MediaActionsController) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val insidePlaylist = controller.activePlaylistId != null
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = JoyDimensions.BottomNavHorizontalMargin,
                end = JoyDimensions.BottomNavHorizontalMargin,
                bottom = JoyDimensions.BottomNavBottomMargin,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassSurface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(62.dp)
                .then(
                    if (isNeumorph || isNothing) {
                        Modifier
                    } else {
                        Modifier.border(
                            width = 1.dp,
                            color = JoyAccent.glow.copy(alpha = 0.30f),
                            shape = GlassNavShape,
                        )
                    },
                )
                .pointerInput(Unit) { detectTapGestures { } },
            shape = GlassNavShape,
            fill = selectionBarFill(),
            elevation = if (isNothing) 0.dp else 12.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarAction(Icons.Rounded.Favorite, "Favorite", { controller.favoriteSelected() }, Modifier.weight(1f))
                if (insidePlaylist) {
                    BarAction(Icons.Rounded.RemoveCircleOutline, "Remove", { controller.removeSelectedFromPlaylist() }, Modifier.weight(1f))
                } else {
                    BarAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", { controller.addSelectedToPlaylist() }, Modifier.weight(1f))
                }
                BarAction(Icons.AutoMirrored.Rounded.DriveFileMove, "Move/Copy", { controller.copyOrMoveSelected() }, Modifier.weight(1f))
                BarAction(Icons.Rounded.Share, "Share", { controller.shareSelected() }, Modifier.weight(1f))
                BarAction(Icons.Rounded.Delete, "Delete", { controller.deleteSelected() }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Column(
        modifier = modifier
            .fillMaxHeight()
            .glassClickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActionSheet(
    target: MediaTarget,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val favorite by remember(target.type, target.id) { controller.favoriteFlow(target) }
        .collectAsStateWithLifecycle(initialValue = false)
    val alreadyConverted by produceState(initialValue = false, target) {
        value = if (target.type == MediaType.VIDEO) controller.isConverted(target) else false
    }
    val insidePlaylist = controller.menuPlaylistId != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .pointerInput(Unit) { detectTapGestures(onTap = { controller.closeMenu() }) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassSurface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(12.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = when {
                isNothing -> colors.nothingSurface
                isNeumorph -> colors.neuSurfaceElevated
                colors.isLight -> Color.White.copy(alpha = 0.80f)
                else -> colors.backgroundTertiary.copy(alpha = 0.94f)
            },
            elevation = if (isNothing) 0.dp else 16.dp,
        ) {
            Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                Text(
                    text = target.title,
                    style = JoyTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    SheetRow(
                        icon = Icons.Rounded.PlayArrow,
                        label = if (target.type == MediaType.VIDEO) "Play video" else "Play audio",
                        onClick = { controller.play(target) },
                    )
                    if (target.type == MediaType.VIDEO && !alreadyConverted) {
                        SheetRow(
                            icon = Icons.Rounded.AudioFile,
                            label = "Convert to audio",
                            onClick = { controller.askConvertToAudio(target) },
                        )
                    }
                    SheetRow(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Save as mode (Lo-fi / Slowed)",
                        onClick = { controller.askSaveAudioMode(target) },
                    )
                    SheetRow(
                        icon = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        label = if (favorite) "Remove from favorites" else "Add to favorites",
                        onClick = { controller.toggleFavorite(target) },
                    )
                    if (insidePlaylist) {
                        SheetRow(Icons.Rounded.RemoveCircleOutline, "Remove from playlist") {
                            controller.removeFromPlaylist(target)
                        }
                    } else {
                        SheetRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to playlist") {
                            controller.askAddToPlaylist(listOf(target))
                        }
                    }
                    SheetRow(Icons.AutoMirrored.Rounded.DriveFileMove, "Copy / Move") {
                        controller.askCopyOrMove(listOf(target))
                    }
                    SheetRow(Icons.Rounded.Share, "Share") { controller.share(target) }
                    SheetRow(Icons.Rounded.Edit, "Rename") { controller.askRename(target) }
                    SheetRow(Icons.Rounded.Delete, "Delete") { controller.askDelete(listOf(target)) }
                    SheetRow(Icons.Rounded.Info, "File details") { controller.showDetails(target) }
                }
            }
        }
    }
}

@Composable
private fun ConvertToAudioDialog(
    visible: Boolean,
    dialog: ActionDialog.ConvertToAudio,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    var options by remember(dialog) { mutableStateOf(AudioExportOptions()) }
    val previewMod = when {
        isNothing -> Modifier
            .fillMaxWidth()
            .clip(JoyTheme.shapes.button)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, JoyTheme.shapes.button)
        isNeumorph -> Modifier
            .fillMaxWidth()
            .neumorphicShadow(
                shape = JoyTheme.shapes.button,
                surfaceColor = colors.neuSurfaceElevated,
                offset = 1.8.dp,
                spread = 3.dp,
            )
            .clip(JoyTheme.shapes.button)
            .background(colors.neuSurfaceElevated)
            .border(0.6.dp, colors.dividerSecondary.copy(alpha = 0.45f), JoyTheme.shapes.button)
        else -> Modifier
            .fillMaxWidth()
            .clip(JoyTheme.shapes.button)
            .background(colors.textPrimary.copy(alpha = if (colors.isLight) 0.05f else 0.08f))
            .border(0.75.dp, colors.iconGlassBorder.copy(alpha = 0.45f), JoyTheme.shapes.button)
    }

    GlassDialog(
        visible = visible,
        title = "Convert to audio",
        message = "Saves to Music/JoyIT/Audios.",
        confirmText = "Export ${options.format.label}",
        onConfirm = { controller.confirmConvertToAudio(dialog.target, options) },
        dismissText = "Cancel",
        onDismiss = controller::dismissDialog,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExportFormatPicker(
                options = options,
                onOptionsChange = { options = it },
            )
            Column(
                modifier = previewMod.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Output file",
                    style = JoyTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Text(
                    text = "${dialog.previewBase}.${options.format.extension}",
                    style = JoyTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodyMedium.fontFamily,
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
@Composable
private fun SaveAudioModeDialog(
    visible: Boolean,
    dialog: ActionDialog.SaveAudioMode,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    val currentVibe by controller.currentVibeState.collectAsStateWithLifecycle()
    var options by remember(dialog) { mutableStateOf(AudioExportOptions()) }

    val modes = buildList {
        add(AudioVibeState.forPreset(AudioVibePreset.SLOWED_REVERB))
        add(AudioVibeState.forPreset(AudioVibePreset.LOFI_CHILL))
        add(AudioVibeState.forPreset(AudioVibePreset.DEEP_SLOWED))
        add(AudioVibeState.forPreset(AudioVibePreset.HALL_REVERB))
        add(AudioVibeState.forPreset(AudioVibePreset.SPED_UP))
        if (currentVibe.preset == AudioVibePreset.CUSTOM && currentVibe.isActive) {
            add(currentVibe)
        }
    }

    GlassDialog(
        visible = visible,
        title = "Save as audio mode",
        message = "Saves to Music/JoyIT/Audios with the mode name.",
        confirmText = "Close",
        onConfirm = controller::dismissDialog,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExportFormatPicker(
                options = options,
                onOptionsChange = { options = it },
                compact = true,
            )
            Column(
                modifier = Modifier
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                modes.forEach { modeState ->
                    val preset = modeState.preset
                    val fileName = "${dialog.previewBase}_${preset.fileTag}.${options.format.extension}"
                    val rowMod = when {
                        isNothing -> Modifier
                            .fillMaxWidth()
                            .clip(JoyTheme.shapes.button)
                            .background(colors.nothingCanvas)
                            .border(1.dp, colors.nothingBorder, JoyTheme.shapes.button)
                        isNeumorph -> Modifier
                            .fillMaxWidth()
                            .neumorphicShadow(
                                shape = JoyTheme.shapes.button,
                                surfaceColor = colors.neuSurfaceElevated,
                                offset = 2.dp,
                                spread = 3.5.dp,
                            )
                            .clip(JoyTheme.shapes.button)
                            .background(colors.neuSurfaceElevated)
                            .border(0.6.dp, colors.dividerSecondary.copy(alpha = 0.45f), JoyTheme.shapes.button)
                        else -> Modifier
                            .fillMaxWidth()
                            .clip(JoyTheme.shapes.button)
                            .background(colors.textPrimary.copy(alpha = if (colors.isLight) 0.05f else 0.08f))
                            .border(
                                width = 0.75.dp,
                                color = colors.iconGlassBorder.copy(alpha = 0.45f),
                                shape = JoyTheme.shapes.button,
                            )
                    }
                    Row(
                        modifier = rowMod
                            .glassClickable { controller.confirmSaveAudioMode(dialog.target, modeState, options) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isNothing -> accent.copy(alpha = 0.14f)
                                        isNeumorph -> lerp(
                                            colors.neuSurfaceElevated,
                                            accent,
                                            if (colors.isLight) 0.14f else 0.22f,
                                        )
                                        else -> accent.copy(alpha = if (colors.isLight) 0.14f else 0.22f)
                                    },
                                )
                                .then(
                                    if (isNothing) {
                                        Modifier.border(1.dp, accent.copy(alpha = 0.65f), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = audioPresetIcon(preset),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.title,
                                style = JoyTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = fileName,
                                style = JoyTheme.typography.bodySmall.copy(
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
    }
}

@Composable
private fun AlbumActionSheet(
    target: AlbumActionTarget,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .pointerInput(Unit) { detectTapGestures(onTap = { controller.closeAlbumMenu() }) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlassSurface(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(12.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = when {
                isNothing -> colors.nothingSurface
                isNeumorph -> colors.neuSurfaceElevated
                colors.isLight -> Color.White.copy(alpha = 0.84f)
                else -> colors.backgroundTertiary.copy(alpha = 0.94f)
            },
            elevation = if (isNothing) 0.dp else 16.dp,
        ) {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) {
                Text(
                    text = target.title,
                    style = JoyTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Text(
                    text = target.subtitle,
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                )
                if (target is AlbumActionTarget.CustomFolder) {
                    val mediaWord = if (target.type == MediaType.VIDEO) "video" else "song"
                    Text(
                        text = "Tip: Use ⋮ → Copy / Move on any $mediaWord to add files into this album.",
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }
                SheetRow(
                    icon = Icons.Rounded.Edit,
                    label = "Rename album",
                    onClick = { controller.askRenameAlbum(target) },
                )
                SheetRow(
                    icon = Icons.Rounded.Delete,
                    label = "Delete album",
                    onClick = { controller.askDeleteAlbum(target) },
                )
            }
        }
    }
}

@Composable
private fun SheetRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .then(
                    if (isNeumorph) {
                        Modifier.neumorphicShadow(
                            shape = CircleShape,
                            offset = 2.dp,
                            spread = 3.dp,
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(CircleShape)
                .background(
                    when {
                        isNothing -> colors.nothingCanvas
                        isNeumorph -> colors.neuSurface
                        else -> colors.iconGlassFill
                    },
                )
                .then(
                    when {
                        isNothing -> Modifier.border(1.dp, colors.nothingBorder, CircleShape)
                        isNeumorph -> Modifier
                        else -> Modifier.border(0.75.dp, colors.iconGlassBorder, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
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
            style = JoyTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
    }
}

@Composable
private fun dialogFieldContainer(): Modifier {
    val colors = JoyTheme.colors
    return when {
        colors.isNothing -> Modifier
            .clip(JoyTheme.shapes.button)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, JoyTheme.shapes.button)
        colors.isNeumorph -> Modifier
            .clip(JoyTheme.shapes.button)
            .background(
                lerp(
                    colors.neuSurface,
                    colors.textPrimary,
                    if (colors.isLight) 0.04f else 0.065f,
                ),
            )
            .border(0.75.dp, colors.dividerSecondary.copy(alpha = 0.65f), JoyTheme.shapes.button)
        else -> Modifier
            .clip(JoyTheme.shapes.button)
            .background(colors.textPrimary.copy(alpha = if (colors.isLight) 0.05f else 0.07f))
            .border(0.75.dp, colors.iconGlassBorder.copy(alpha = 0.45f), JoyTheme.shapes.button)
    }
}

@Composable
private fun CreateAlbumDialog(
    visible: Boolean,
    dialog: ActionDialog.CreateAlbum,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var text by remember(dialog) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val locationHint = if (dialog.type == MediaType.VIDEO) "Movies/<album name>" else "Music/<album name>"
    GlassDialog(
        visible = visible,
        title = "Create album",
        message = "Creates a folder in $locationHint on your device.",
        confirmText = "Create",
        onConfirm = { controller.confirmCreateAlbum(dialog.type, text) },
        dismissText = "Cancel",
        onDismiss = controller::dismissDialog,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(dialogFieldContainer())
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (text.isEmpty()) {
                Text("Album name", style = JoyTheme.typography.bodyLarge, color = colors.textSecondary)
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(48) },
                singleLine = true,
                textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        LaunchedEffect(visible) {
            if (visible) focusRequester.requestFocus()
        }
    }
}

@Composable
private fun RenameAlbumDialog(
    visible: Boolean,
    dialog: ActionDialog.RenameAlbum,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var text by remember(dialog) { mutableStateOf(dialog.target.title) }
    val focusRequester = remember { FocusRequester() }
    GlassDialog(
        visible = visible,
        title = "Rename album",
        message = "",
        confirmText = "Save",
        onConfirm = { controller.confirmRenameAlbum(dialog.target, text) },
        dismissText = "Cancel",
        onDismiss = controller::dismissDialog,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(dialogFieldContainer())
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            if (text.isEmpty()) {
                Text("Album name", style = JoyTheme.typography.bodyLarge, color = colors.textSecondary)
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it.take(48) },
                singleLine = true,
                textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        LaunchedEffect(visible) {
            if (visible) focusRequester.requestFocus()
        }
    }
}

@Composable
private fun CopyOrMoveDialog(
    visible: Boolean,
    dialog: ActionDialog.CopyOrMove,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val scope = rememberCoroutineScope()
    val mediaType = dialog.targets.first().type
    var isMove by remember(dialog) { mutableStateOf(dialog.initialMove) }
    var folders by remember(dialog) { mutableStateOf<List<MediaFolderOption>>(emptyList()) }
    var selectedPath by remember(dialog) { mutableStateOf<String?>(null) }
    var creating by remember(dialog) { mutableStateOf(false) }
    var newFolderName by remember(dialog) { mutableStateOf("") }
    var refreshTick by remember(dialog) { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(dialog, refreshTick, visible) {
        if (visible) {
            val loaded = controller.loadFolders(mediaType)
            folders = loaded
            if (selectedPath == null || loaded.none { it.relativePath == selectedPath }) {
                selectedPath = loaded.firstOrNull()?.relativePath
            }
        }
    }

    val title = if (dialog.targets.size == 1) {
        if (isMove) "Move file" else "Copy file"
    } else {
        if (isMove) "Move ${dialog.targets.size} files" else "Copy ${dialog.targets.size} files"
    }

    GlassDialog(
        visible = visible,
        title = title,
        message = "",
        confirmText = if (isMove) "Move here" else "Copy here",
        onConfirm = {
            val path = selectedPath
            if (path != null) {
                controller.confirmCopyOrMove(dialog.targets, path, isMove)
            }
        },
        dismissText = "Cancel",
        onDismiss = controller::dismissDialog,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassSegmentedControl(
                options = listOf("Move", "Copy"),
                selectedIndex = if (isMove) 0 else 1,
                onSelect = { isMove = it == 0 },
            )
            Column(
                modifier = Modifier
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (creating) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .then(dialogFieldContainer())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            if (newFolderName.isEmpty()) {
                                Text("New folder name", style = JoyTheme.typography.bodyLarge, color = colors.textSecondary)
                            }
                            BasicTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it.take(48) },
                                singleLine = true,
                                textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        Text(
                            text = "Create",
                            style = JoyTheme.typography.titleMedium,
                            color = JoyAccent.end,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                ) {
                                    if (newFolderName.isNotBlank()) {
                                        val name = newFolderName
                                        newFolderName = ""
                                        creating = false
                                        scope.launch {
                                            val created = controller.createCustomFolder(mediaType, name)
                                            if (created != null) {
                                                selectedPath = created.relativePath
                                                refreshTick++
                                            }
                                        }
                                    }
                                }
                                .padding(8.dp),
                        )
                    }
                    LaunchedEffect(Unit) { focusRequester.requestFocus() }
                } else {
                    PickerRow(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = "Create new folder",
                        onClick = { creating = true },
                    )
                }
                folders.forEach { folder ->
                    val chosen = folder.relativePath == selectedPath
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(JoyTheme.shapes.small)
                            .background(
                                if (chosen) {
                                    when {
                                        isNothing -> JoyAccent.start.copy(alpha = 0.14f)
                                        isNeumorph -> lerp(colors.neuSurface, JoyAccent.start, 0.14f)
                                        else -> JoyAccent.start.copy(alpha = 0.14f)
                                    }
                                } else {
                                    Color.Transparent
                                },
                            )
                            .then(
                                if (chosen && isNothing) {
                                    Modifier.border(1.dp, JoyAccent.end.copy(alpha = 0.65f), JoyTheme.shapes.small)
                                } else {
                                    Modifier
                                },
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.RadioButton,
                            ) { selectedPath = folder.relativePath }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                style = if (chosen) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = folder.relativePath.trimEnd('/'),
                                style = JoyTheme.typography.bodySmall.copy(
                                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodySmall.fontFamily,
                                ),
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (chosen) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = JoyAccent.end,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddToPlaylistDialog(
    visible: Boolean,
    dialog: ActionDialog.AddToPlaylist,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val type = dialog.targets.first().type
    val playlists by remember(type) { controller.playlistsFlow(type) }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    var creating by remember(dialog) { mutableStateOf(false) }
    var newName by remember(dialog) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    GlassDialog(
        visible = visible,
        title = "Add to playlist",
        message = "",
        confirmText = "Close",
        onConfirm = controller::dismissDialog,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 300.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (creating) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(dialogFieldContainer())
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (newName.isEmpty()) {
                            Text("Playlist name", style = JoyTheme.typography.bodyLarge, color = colors.textSecondary)
                        }
                        BasicTextField(
                            value = newName,
                            onValueChange = { newName = it.take(60) },
                            singleLine = true,
                            textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    Text(
                        text = "Create",
                        style = JoyTheme.typography.titleMedium,
                        color = JoyAccent.end,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                if (newName.isNotBlank()) {
                                    controller.createPlaylist(newName, type)
                                    newName = ""
                                    creating = false
                                }
                            }
                            .padding(8.dp),
                    )
                }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
            } else {
                PickerRow(
                    icon = Icons.Rounded.Add,
                    label = "New playlist",
                    onClick = { creating = true },
                )
            }
            if (playlists.isEmpty() && !creating) {
                Text(
                    text = "No playlists yet.",
                    style = JoyTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            playlists.forEach { playlist ->
                PickerRow(
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    label = playlist.name,
                    onClick = { controller.addToPlaylist(dialog.targets, playlist) },
                )
            }
        }
    }
}

@Composable
private fun PickerRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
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
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.bodyLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RenameDialog(
    visible: Boolean,
    dialog: ActionDialog.Rename,
    controller: MediaActionsController,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var text by remember(dialog) { mutableStateOf(dialog.initial) }
    val focusRequester = remember { FocusRequester() }
    GlassDialog(
        visible = visible,
        title = "Rename",
        message = "The file type (extension) stays the same.",
        confirmText = "Rename",
        onConfirm = { controller.confirmRename(dialog.target, text) },
        dismissText = "Cancel",
        onDismiss = controller::dismissDialog,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(dialogFieldContainer())
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        }
        LaunchedEffect(visible) {
            if (visible) focusRequester.requestFocus()
        }
    }
}

@Composable
private fun DetailsBody(rows: List<DetailRow>) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    Column(
        modifier = Modifier
            .heightIn(max = 320.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (rows.isEmpty()) {
            Text(
                text = "No information available. The file may have been moved or deleted.",
                style = JoyTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }
        rows.forEach { row ->
            Column {
                Text(
                    text = row.label,
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = row.value,
                    style = JoyTheme.typography.bodyMedium.copy(
                        fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.bodyMedium.fontFamily,
                    ),
                    color = colors.textPrimary,
                )
            }
        }
    }
}