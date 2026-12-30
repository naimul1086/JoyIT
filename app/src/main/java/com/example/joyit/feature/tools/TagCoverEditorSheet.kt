package com.example.joyit.feature.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.joyit.core.designsystem.components.AudioArtworkImage
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.data.local.TrackMetadataStore
import com.example.joyit.feature.player.components.playerGlassFill
import kotlinx.coroutines.launch

@Composable
fun TagCoverEditorSheet(
    audioId: Long,
    audioUri: String,
    initialTitle: String,
    initialSubtitle: String,
    onSaved: () -> Unit,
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

    val existing = remember(audioId) { TrackMetadataStore.getOverride(context, audioId) }
    val defaultParts = remember(initialSubtitle) {
        val parts = initialSubtitle.split("•").map { it.trim() }
        (parts.getOrNull(0).orEmpty()) to (parts.getOrNull(1).orEmpty())
    }

    var title by remember(audioId) { mutableStateOf(existing?.title ?: initialTitle) }
    var artist by remember(audioId) { mutableStateOf(existing?.artist ?: defaultParts.first) }
    var album by remember(audioId) { mutableStateOf(existing?.album ?: defaultParts.second) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var saving by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            pickedCoverUri = uri
            statusText = "New cover selected — tap Save Changes!"
        }
    }

    fun launchPicker() {
        if (!saving) {
            photoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim)
            .imePadding()
            .pointerInput(Unit) { detectTapGestures(onTap = { if (!saving) onDismiss() }) },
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNothing) "TAGS // COVER" else "Edit Tags & Cover",
                            style = JoyTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = if (isNothing) FontFamily.Monospace else null,
                                letterSpacing = if (isNothing) 0.8.sp else 0.sp,
                            ),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Updates live across JoyIT & widget",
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
                            .glassClickable { if (!saving) onDismiss() },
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

                // Centered interactive Cover Art preview with camera badge
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val coverShape = RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .glassClickable(enabled = !saving, onClick = ::launchPicker),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(coverShape)
                                .border(1.2.dp, accent.copy(alpha = 0.45f), coverShape),
                        ) {
                            if (pickedCoverUri != null) {
                                AsyncImage(
                                    model = pickedCoverUri,
                                    contentDescription = "Selected cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                AudioArtworkImage(
                                    audioUri = audioUri,
                                    sizePx = 320,
                                    styledFallback = true,
                                    shape = coverShape,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(JoyAccent.brush)
                                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Change cover photo",
                                tint = onAccent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Text(
                        text = if (pickedCoverUri != null) "Tap cover to pick another photo" else "Tap cover to change artwork",
                        style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = accent,
                    )
                }

                TagInputField(
                    label = "Song Title",
                    placeholder = "Enter title",
                    icon = Icons.Rounded.MusicNote,
                    value = title,
                    onValueChange = { title = it },
                )
                TagInputField(
                    label = "Artist",
                    placeholder = "Enter artist name",
                    icon = Icons.Rounded.Person,
                    value = artist,
                    onValueChange = { artist = it },
                )
                TagInputField(
                    label = "Album",
                    placeholder = "Enter album name",
                    icon = Icons.Rounded.Album,
                    value = album,
                    onValueChange = { album = it },
                )

                if (statusText != null) {
                    Text(
                        text = statusText!!,
                        style = JoyTheme.typography.bodySmall,
                        color = accent,
                    )
                }

                // Actions: Reset + Primary Gradient Save CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassButton(
                        text = "Reset",
                        icon = Icons.Rounded.RestartAlt,
                        enabled = !saving && audioId > 0L,
                        onClick = {
                            TrackMetadataStore.clearAllOverrides(context, audioId)
                            pickedCoverUri = null
                            statusText = "Reset to original tags & cover."
                            onSaved()
                        },
                        modifier = Modifier.weight(0.40f),
                    )
                    val saveEnabled = !saving && audioId > 0L
                    Row(
                        modifier = Modifier
                            .weight(0.60f)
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
                                if (saveEnabled) JoyAccent.brush else Brush.linearGradient(
                                    listOf(colors.textSecondary.copy(alpha = 0.25f), colors.textSecondary.copy(alpha = 0.25f)),
                                ),
                            )
                            .glassClickable(enabled = saveEnabled) {
                                saving = true
                                scope.launch {
                                    val coverUri = pickedCoverUri
                                    if (coverUri != null) {
                                        TrackMetadataStore.saveCustomCover(context, audioId, coverUri)
                                    }
                                    TrackMetadataStore.saveTags(context, audioId, title, artist, album)
                                    saving = false
                                    onSaved()
                                    onDismiss()
                                }
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (saving) "Saving..." else "Save Changes",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            ),
                            color = onAccent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagInputField(
    label: String,
    placeholder: String,
    icon: ImageVector,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isLight = colors.isLight
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val shape = RoundedCornerShape(14.dp)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(if (isNothing) colors.nothingCanvas else colors.textPrimary.copy(alpha = if (isLight) 0.05f else 0.07f))
                .border(
                    width = if (isNothing) 1.dp else 0.8.dp,
                    color = if (isNothing) colors.nothingBorder else colors.glassBorder.copy(alpha = 0.42f),
                    shape = shape,
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = JoyTheme.typography.bodyMedium,
                        color = colors.textSecondary.copy(alpha = 0.55f),
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    cursorBrush = SolidColor(accent),
                    textStyle = JoyTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}