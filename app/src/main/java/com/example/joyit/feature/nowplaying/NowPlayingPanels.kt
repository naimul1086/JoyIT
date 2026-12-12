package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.GlassIconBadge
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.player.components.PlayerPanel

@Composable
fun QueuePanel(
    queue: List<QueueEntry>,
    currentIndex: Int,
    isPlaying: Boolean,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val accentOnInk = if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (currentIndex - 1).coerceAtLeast(0))

    PlayerPanel(
        title = "Up next (${queue.size})",
        onDismiss = onDismiss,
        scrollBody = false,
    ) {
        LazyColumn(
            state = listState,
            contentPadding = if (isNeumorph || isNothing) PaddingValues(horizontal = 16.dp, vertical = 10.dp) else PaddingValues(0.dp),
            verticalArrangement = Arrangement.spacedBy(if (isNeumorph || isNothing) 10.dp else 0.dp),
        ) {
            itemsIndexed(queue, key = { index, _ -> index }) { index, entry ->
                val isCurrent = index == currentIndex
                if (isNothing) {
                    val cardShape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(if (isCurrent) accent.copy(alpha = 0.12f) else colors.nothingSurface)
                            .border(
                                width = 1.dp,
                                color = if (isCurrent) accent else colors.nothingBorder,
                                shape = cardShape,
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlassIconBadge(
                            modifier = Modifier.size(30.dp),
                            shape = CircleShape,
                            elevation = 0.dp,
                            floating = false,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) accent else colors.textTertiary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                color = if (isCurrent) accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.subtitle.isNotBlank()) {
                                Text(
                                    text = entry.subtitle,
                                    style = JoyTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))),
                                contentAlignment = Alignment.Center,
                            ) {
                                EqualizerBars(
                                    playing = isPlaying,
                                    color = accentOnInk,
                                )
                            }
                        }
                    }
                } else if (isNeumorph) {
                    val cardShape = RoundedCornerShape(18.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isCurrent) {
                                    Modifier
                                        .neumorphicShadow(cardShape)
                                        .clip(cardShape)
                                        .background(colors.neuSurface)
                                } else {
                                    Modifier.clip(cardShape)
                                },
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        GlassIconBadge(
                            modifier = Modifier.size(30.dp),
                            shape = CircleShape,
                            elevation = 3.dp,
                            floating = false,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isCurrent) accent else colors.textTertiary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                color = if (isCurrent) accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.subtitle.isNotBlank()) {
                                Text(
                                    text = entry.subtitle,
                                    style = JoyTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .shadow(
                                        elevation = 8.dp,
                                        shape = CircleShape,
                                        clip = false,
                                        ambientColor = colors.accentGlow,
                                        spotColor = colors.accentGlow,
                                    )
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))),
                                contentAlignment = Alignment.Center,
                            ) {
                                EqualizerBars(
                                    playing = isPlaying,
                                    color = accentOnInk,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = JoyTheme.typography.bodySmall,
                            color = if (isCurrent) accent else colors.textTertiary,
                            modifier = Modifier.widthIn(min = 28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                                color = if (isCurrent) accent else colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (entry.subtitle.isNotBlank()) {
                                Text(
                                    text = entry.subtitle,
                                    style = JoyTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (isCurrent) EqualizerBars(playing = isPlaying, color = accent)
                    }
                }
            }
        }
    }
}