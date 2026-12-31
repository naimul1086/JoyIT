package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.feature.player.components.PlayerPanel

@Composable
fun AbLoopBookmarksSheet(
    viewModel: NowPlayingViewModel,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    val abLoop by viewModel.abLoop.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var noteText by remember { mutableStateOf("") }

    val startSet = abLoop.startMs != null
    val endSet = abLoop.endMs != null
    val cardShape = RoundedCornerShape(16.dp)
    val sectionCardMod = when {
        isNothing -> Modifier
            .clip(cardShape)
            .background(colors.nothingSurface)
            .border(1.dp, colors.nothingBorder, cardShape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = cardShape,
                surfaceColor = colors.neuSurface,
                offset = 3.dp,
                blur = 7.dp,
                cornerRadius = 16.dp,
            )
            .clip(cardShape)
        else -> Modifier
            .clip(cardShape)
            .background(colors.glassPrimary)
            .border(0.75.dp, colors.glassBorder, cardShape)
    }

    PlayerPanel(
        title = "A-B Loop & Bookmarks",
        onDismiss = onDismiss,
        scrollBody = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(sectionCardMod)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "A-B Repeat Loop",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                    }
                    Text(
                        text = when {
                            abLoop.isActive -> "${formatDuration(abLoop.startMs ?: 0L)} - ${formatDuration(abLoop.endMs ?: 0L)}"
                            startSet -> "A: ${formatDuration(abLoop.startMs ?: 0L)}"
                            else -> "Inactive"
                        },
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = if (abLoop.isActive) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (abLoop.isActive || startSet) accent else colors.textTertiary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AbToolChip(
                        label = if (startSet) "A ${formatDuration(abLoop.startMs ?: 0L)}" else "Set A",
                        selected = startSet,
                        onClick = viewModel::setAbPointA,
                        modifier = Modifier.weight(1f),
                    )
                    AbToolChip(
                        label = if (endSet) "B ${formatDuration(abLoop.endMs ?: 0L)}" else "Set B",
                        selected = endSet,
                        onClick = viewModel::setAbPointB,
                        modifier = Modifier.weight(1f),
                    )
                    AbToolChip(
                        label = "Clear",
                        icon = Icons.Rounded.RestartAlt,
                        selected = false,
                        enabled = startSet || endSet,
                        onClick = viewModel::clearAbLoop,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(sectionCardMod)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Timestamp Bookmarks (${bookmarks.size})",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                    }
                }

                val fieldShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BasicTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(40) },
                        singleLine = true,
                        textStyle = JoyTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(fieldShape)
                                    .background(
                                        when {
                                            isNothing -> colors.nothingCanvas
                                            isNeumorph -> colors.neuInset.copy(alpha = 0.85f)
                                            else -> colors.textPrimary.copy(alpha = 0.08f)
                                        },
                                    )
                                    .border(
                                        width = 0.8.dp,
                                        color = when {
                                            isNothing -> colors.nothingBorder
                                            isNeumorph -> accent.copy(alpha = 0.28f)
                                            else -> colors.glassBorder
                                        },
                                        shape = fieldShape,
                                    )
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (noteText.isEmpty()) {
                                    Text(
                                        text = "Label (optional)",
                                        style = JoyTheme.typography.bodySmall,
                                        color = colors.textTertiary,
                                        maxLines = 1,
                                    )
                                }
                                inner()
                            }
                        },
                    )

                    AbToolChip(
                        label = "Pin",
                        icon = Icons.Rounded.BookmarkAdd,
                        selected = false,
                        onClick = {
                            viewModel.addBookmark(noteText)
                            noteText = ""
                        },
                    )
                }

                if (bookmarks.isEmpty()) {
                    Text(
                        text = "Save timestamps to jump back to favorite verses, choruses, or podcast chapters.",
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bookmarks.forEach { entry ->
                            val rowShape = RoundedCornerShape(12.dp)
                            val rowMod = when {
                                isNothing -> Modifier
                                    .clip(rowShape)
                                    .background(colors.nothingSurfaceElevated)
                                    .border(1.dp, colors.nothingBorder, rowShape)
                                isNeumorph -> Modifier
                                    .neumorphicShadow(
                                        shape = rowShape,
                                        surfaceColor = colors.neuSurface,
                                        offset = 2.2.dp,
                                        blur = 5.dp,
                                        cornerRadius = 12.dp,
                                    )
                                    .clip(rowShape)
                                else -> Modifier
                                    .clip(rowShape)
                                    .background(colors.glassPrimary)
                                    .border(0.6.dp, colors.glassBorder, rowShape)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(rowMod)
                                    .glassClickable { viewModel.jumpToPosition(entry.positionMs) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Jump",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = formatDuration(entry.positionMs),
                                    style = JoyTheme.typography.labelMedium.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = accent,
                                )
                                Text(
                                    text = entry.label,
                                    style = JoyTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .glassClickable { viewModel.removeBookmark(entry.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Delete bookmark",
                                        tint = colors.textTertiary,
                                        modifier = Modifier.size(14.dp),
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
private fun AbToolChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val shape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape
    val mod = when {
        isNothing && selected -> Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.22f))
            .border(1.dp, accent, shape)
        isNothing -> Modifier
            .clip(shape)
            .background(colors.nothingSurfaceElevated)
            .border(1.dp, colors.nothingBorder, shape)
        isNeumorph && selected -> Modifier
            .neumorphicInset(
                shape = shape,
                insetColor = colors.neuInset,
                offset = 1.6.dp,
                blur = 3.8.dp,
                cornerRadius = 17.dp,
            )
            .clip(shape)
            .border(0.85.dp, accent.copy(alpha = 0.55f), shape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                offset = 2.5.dp,
                blur = 5.5.dp,
                cornerRadius = 17.dp,
            )
            .clip(shape)
        selected -> Modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.20f))
            .border(0.8.dp, accent, shape)
        else -> Modifier
            .clip(shape)
            .background(colors.glassPrimary)
            .border(0.7.dp, colors.glassBorder, shape)
    }
    Row(
        modifier = modifier
            .height(34.dp)
            .then(mod)
            .glassClickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (!enabled) colors.textTertiary else if (selected) accent else colors.iconPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = when {
                !enabled -> colors.textTertiary
                selected -> accent
                else -> colors.textPrimary
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}