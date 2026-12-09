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
    val isNeumorph = colors.isNeumorph
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val actions = LocalMediaActions.current
    val target = remember(song) { song.toTarget() }
    val selecting = actions.selecting
    val selected = actions.isSelected(target)
    val artShape = if (isNeumorph) CircleShape else RoundedCornerShape(11.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableClickable(
                onClick = { if (selecting) actions.toggleSelect(target) else onClick() },
                onLongClick = { actions.toggleSelect(target) },
            )
            .background(if (selected) colors.accentStart.copy(alpha = 0.12f) else Color.Transparent)
            .padding(
                start = JoyDimensions.ScreenHorizontal,
                end = if (isNeumorph) 14.dp else 10.dp,
                top = if (isNeumorph) 8.dp else 6.dp,
                bottom = if (isNeumorph) 8.dp else 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AudioArtworkImage(
            audioUri = song.uri,
            albumArtUri = song.albumArtUri,
            modifier = Modifier
                .size(if (isNeumorph) 50.dp else 52.dp)
                .then(
                    if (isNeumorph) {
                        Modifier
                            .neumorphicShadow(CircleShape, elevation = 5.dp, offset = 3.dp)
                            .clip(CircleShape)
                            .then(
                                if (isCurrent) Modifier.border(1.8.dp, accent, CircleShape)
                                else Modifier,
                            )
                    } else {
                        Modifier
                            .clip(artShape)
                            .border(
                                width = if (isCurrent) 1.dp else 0.65.dp,
                                color = if (isCurrent) colors.accentEnd else colors.glassBorder.copy(alpha = 0.70f),
                                shape = artShape,
                            )
                    },
                ),
            shape = artShape,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = if (isCurrent) JoyTheme.typography.titleMedium else JoyTheme.typography.bodyLarge,
                color = if (isCurrent) accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${song.artist} · ${formatDuration(song.durationMs)}",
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
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                SelectionMark(selected = selected)
            }
        } else {
            GlassIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                onClick = { actions.openMenu(target) },
                size = 40.dp,
                iconSize = 20.dp,
                tint = colors.iconSecondary,
            )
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
    val artShape = RoundedCornerShape(14.dp)
    val stackShape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)
    val countLabel = if (album.songCount <= 0) "Empty" else album.songCount.toString()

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
                        if (isNeumorph) {
                            Modifier
                                .neumorphicShadow(stackShape, elevation = 3.dp, offset = 2.dp)
                                .clip(stackShape)
                        } else {
                            Modifier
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
                        if (isNeumorph) {
                            Modifier
                                .neumorphicShadow(artShape, elevation = 6.dp, offset = 4.dp)
                                .clip(artShape)
                        } else {
                            Modifier
                                .clip(artShape)
                                .border(0.65.dp, colors.glassBorder.copy(alpha = 0.72f), artShape)
                        },
                    ),
            ) {
                AudioArtworkImage(
                    audioUri = album.coverSongUri,
                    albumArtUri = album.albumArtUri,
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