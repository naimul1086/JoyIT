package com.example.joyit.feature.audio.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.AudioArtworkImage
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.SelectionMark
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.components.selectableClickable
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.domain.model.AudioAlbum
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.files.LocalMediaActions
@Composable
fun SongRow(
    song: AudioItem,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val actions = LocalMediaActions.current
    val target = remember(song) { song.toTarget() }
    val selecting = actions.selecting
    val selected = actions.isSelected(target)
    val rowShape = RoundedCornerShape(15.dp)
    val artShape = if (isNeumorph) CircleShape else RoundedCornerShape(11.dp)
    val artistLabel = song.artist.ifBlank { "Unknown artist" }
    val glassBorderSubtle = colors.glassBorder.copy(alpha = colors.glassBorder.alpha * 0.75f)

    val rowModifier = when {
        isNothing -> Modifier
            .clip(rowShape)
            .background(
                when {
                    selected -> accent.copy(alpha = 0.14f)
                    isCurrent -> accent.copy(alpha = 0.08f)
                    else -> colors.nothingSurface
                },
            )
            .border(
                width = if (selected || isCurrent) 1.3.dp else 1.dp,
                color = when {
                    selected -> accent
                    isCurrent -> accent.copy(alpha = 0.72f)
                    else -> colors.nothingBorder
                },
                shape = rowShape,
            )

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = rowShape,
                surfaceColor = colors.neuSurface,
                elevation = if (selected || isCurrent) 6.dp else 4.dp,
                offset = 2.5.dp,
                cornerRadius = 15.dp,
            )
            .clip(rowShape)
            .background(
                when {
                    selected -> accent.copy(alpha = 0.14f)
                    isCurrent -> accent.copy(alpha = 0.08f)
                    else -> colors.neuSurface
                },
            )
            .then(
                if (selected || isCurrent) {
                    Modifier.border(
                        width = if (selected) 1.4.dp else 1.dp,
                        color = accent.copy(alpha = if (selected) 0.80f else 0.55f),
                        shape = rowShape,
                    )
                } else {
                    Modifier
                },
            )

        else -> Modifier
            .clip(rowShape)
            .background(
                when {
                    selected -> accent.copy(alpha = if (colors.isLight) 0.16f else 0.22f)
                    isCurrent -> accent.copy(alpha = if (colors.isLight) 0.11f else 0.15f)
                    else -> colors.glassPrimary
                },
            )
            .border(
                width = if (selected || isCurrent) 1.1.dp else 0.7.dp,
                color = when {
                    selected -> accent.copy(alpha = 0.78f)
                    isCurrent -> accent.copy(alpha = 0.58f)
                    else -> glassBorderSubtle
                },
                shape = rowShape,
            )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JoyDimensions.ScreenHorizontal)
            .then(rowModifier)
            .selectableClickable(
                onClick = { if (selecting) actions.toggleSelect(target) else onClick() },
                onLongClick = { actions.toggleSelect(target) },
            )
            .padding(start = 8.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AudioArtworkImage(
            audioUri = song.uri,
            albumArtUri = song.albumArtUri,
            modifier = Modifier
                .size(48.dp)
                .clip(artShape)
                .border(
                    width = if (isCurrent) 1.2.dp else 0.65.dp,
                    color = when {
                        isCurrent -> accent
                        isNothing -> colors.nothingBorder
                        isNeumorph -> colors.dividerPrimary.copy(alpha = 0.40f)
                        else -> glassBorderSubtle
                    },
                    shape = artShape,
                ),
            shape = artShape,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = song.title,
                style = JoyTheme.typography.bodyLarge.copy(
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (isCurrent) accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$artistLabel · ${formatDuration(song.durationMs)}",
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isCurrent && !selecting) {
            EqualizerBars(playing = isPlaying)
        }

        if (selecting) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                SelectionMark(selected = selected)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .glassClickable(onClick = { actions.openMenu(target) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = if (isCurrent) accent else colors.iconSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AlbumMoreBadge(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val fill = lerp(Color(0xFF14121D), colors.accentGlow, 0.16f).copy(alpha = 0.54f)
    val borderBrush = Brush.linearGradient(
        listOf(
            Color.White.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.35f),
        ),
    )
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(fill)
            .border(0.7.dp, borderBrush, CircleShape)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = "Album options",
            tint = Color.White,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
fun AlbumCard(
    album: AudioAlbum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMenuClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val artShape = RoundedCornerShape(14.dp)
    val stackShape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)
    val countLabel = if (album.songCount <= 0) "Empty" else album.songCount.toString()
    val coverFallbacks = remember(album.coverFallbacks) {
        album.coverFallbacks.map { it.audioUri to it.albumArtUri }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.02f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(4.dp)
                    .then(
                        when {
                            isNothing -> Modifier
                                .clip(stackShape)
                                .background(colors.nothingSurfaceElevated)
                                .border(0.85.dp, colors.nothingBorder, stackShape)
                            isNeumorph -> Modifier
                                .neumorphicShadow(stackShape, elevation = 3.dp, offset = 2.dp)
                                .clip(stackShape)
                            else -> Modifier
                                .clip(stackShape)
                                .background(
                                    lerp(colors.glassElevated, colors.accentEnd, 0.16f)
                                        .copy(alpha = if (colors.isLight) 0.72f else 0.45f),
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = colors.glassBorder.copy(alpha = 0.55f),
                                    shape = stackShape,
                                )
                        },
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(
                        when {
                            isNothing -> Modifier
                                .clip(artShape)
                                .border(1.dp, colors.nothingBorder, artShape)
                            isNeumorph -> Modifier
                                .neumorphicShadow(artShape, elevation = 6.dp, offset = 4.dp)
                                .clip(artShape)
                            else -> Modifier
                                .clip(artShape)
                                .border(0.65.dp, colors.glassBorder.copy(alpha = 0.72f), artShape)
                        },
                    ),
            ) {
                AudioArtworkImage(
                    audioUri = album.coverSongUri,
                    albumArtUri = album.albumArtUri,
                    fallbacks = coverFallbacks,
                    sizePx = 512,
                    styledFallback = true,
                    modifier = Modifier.fillMaxSize(),
                    shape = artShape,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(38.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.54f)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(colors.videoCanvas.copy(alpha = 0.56f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = colors.accentEnd,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = countLabel,
                        style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
                if (onMenuClick != null) {
                    AlbumMoreBadge(
                        onClick = onMenuClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp),
                    )
                }
            }
        }
        Text(
            text = album.name,
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${album.artist} · ${
                if (album.songCount == 1) "1 song"
                else "${album.songCount} songs"
            }",
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}