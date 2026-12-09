package com.example.joyit.feature.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.MediaThumbnail
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatSize
import com.example.joyit.feature.player.QueueEntry
import com.example.joyit.feature.player.QueueOrderMode

private fun QueueOrderMode.icon(): ImageVector = when (this) {
    QueueOrderMode.IN_ORDER -> Icons.Rounded.FormatListNumbered
    QueueOrderMode.SHUFFLE -> Icons.Rounded.Shuffle
    QueueOrderMode.REPEAT_ALL -> Icons.Rounded.Repeat
    QueueOrderMode.REPEAT_ONE -> Icons.Rounded.RepeatOne
}

/**
 * Compact minimal video queue overlay.
 * Landscape: floating right panel. Portrait: compact bottom sheet. Tap outside to close.
 */
@Composable
fun VideoQueuePanel(
    queue: List<QueueEntry>,
    currentIndex: Int,
    isPlaying: Boolean,
    orderMode: QueueOrderMode,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onCycleOrder: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.scrim.copy(alpha = 0.34f))
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
    ) {
        val landscape = maxWidth > maxHeight
        val panelModifier = if (landscape) {
            Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 10.dp, top = 10.dp, bottom = 10.dp)
                .width(328.dp)
                .heightIn(max = maxHeight * 0.86f)
        } else {
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 372.dp)
                .fillMaxWidth()
                .heightIn(max = minOf(maxHeight * 0.56f, 400.dp))
        }

        GlassSurface(
            modifier = panelModifier.pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = playerGlassFill(),
            elevation = 12.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pinned minimal header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Up Next",
                        style = JoyTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(JoyTheme.shapes.pill)
                            .background(colors.textPrimary.copy(alpha = 0.08f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${queue.size}",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textSecondary,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier
                            .clip(JoyTheme.shapes.pill)
                            .background(accent.copy(alpha = 0.14f))
                            .glassClickable(onClick = onCycleOrder)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = orderMode.icon(),
                            contentDescription = "Playback order: ${orderMode.label}",
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = orderMode.label,
                            style = JoyTheme.typography.labelMedium.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = accent,
                            maxLines = 1,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .glassClickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close queue",
                            tint = colors.iconSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.7.dp)
                        .background(colors.dividerSecondary),
                )

                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0),
                )
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    itemsIndexed(
                        items = queue,
                        key = { _, entry -> if (entry.videoId >= 0) entry.videoId else -1L - entry.index },
                    ) { _, entry ->
                        VideoQueueRow(
                            entry = entry,
                            isCurrent = entry.index == currentIndex,
                            isPlaying = isPlaying,
                            canRemove = queue.size > 1,
                            accent = accent,
                            onClick = { onSelect(entry.index) },
                            onRemove = { onRemove(entry.index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoQueueRow(
    entry: QueueEntry,
    isCurrent: Boolean,
    isPlaying: Boolean,
    canRemove: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = JoyTheme.colors
    val details = listOfNotNull(
        entry.quality.takeIf { it.isNotBlank() },
        entry.sizeBytes.takeIf { it > 0 }?.let { formatSize(it) },
    ).joinToString(" · ")

    val rowBg = if (isCurrent) accent.copy(alpha = 0.14f) else Color.Transparent
    val rowBorder = if (isCurrent) accent.copy(alpha = 0.42f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(JoyTheme.shapes.small)
            .background(rowBg)
            .border(0.7.dp, rowBorder, JoyTheme.shapes.small)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MediaThumbnail(
            model = entry.uri,
            durationMs = entry.durationMs,
            modifier = Modifier
                .width(76.dp)
                .aspectRatio(16f / 10f),
            shape = RoundedCornerShape(8.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = entry.title,
                style = JoyTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (isCurrent) accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isCurrent) {
                    EqualizerBars(
                        playing = isPlaying,
                        color = accent,
                        barsSize = 14.dp,
                    )
                }
                if (details.isNotEmpty()) {
                    Text(
                        text = details,
                        style = JoyTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (canRemove) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .glassClickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove from queue",
                    tint = colors.iconSecondary.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}