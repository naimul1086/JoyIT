package com.example.joyit.feature.audio.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.AudioArtworkImage
import com.example.joyit.core.designsystem.components.EqualizerBars
import com.example.joyit.core.designsystem.components.SelectionMark
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.components.selectableClickable
import com.example.joyit.core.designsystem.nothing.nothingDotMatrix
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.domain.model.AudioAlbum
import com.example.joyit.domain.model.AudioItem
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.audio.AudioArtistGroup
import com.example.joyit.feature.audio.AudioFolderGroup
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

@Composable
fun AlbumVinylCard(
    album: AudioAlbum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpinning: Boolean = false,
    onMenuClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val sleeveShape = RoundedCornerShape(16.dp)
    val countLabel = if (album.songCount <= 0) "Empty" else album.songCount.toString()
    val coverFallbacks = remember(album.coverFallbacks) {
        album.coverFallbacks.map { it.audioUri to it.albumArtUri }
    }

    val spinAngle = if (isSpinning) {
        val transition = rememberInfiniteTransition(label = "vinylSpin")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "vinylAngle",
        )
        angle
    } else {
        0f
    }

    val cardModifier = when {
        isNothing -> Modifier
            .clip(sleeveShape)
            .background(colors.nothingSurface)
            .border(1.dp, if (isSpinning) accent else colors.nothingBorder, sleeveShape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = sleeveShape,
                surfaceColor = colors.neuSurface,
                offset = 4.dp,
                blur = 9.dp,
                cornerRadius = 16.dp,
            )
            .clip(sleeveShape)
            .background(colors.neuSurface)
            .then(
                if (isSpinning) Modifier.border(1.dp, accent.copy(alpha = 0.65f), sleeveShape)
                else Modifier,
            )
        else -> Modifier
            .clip(sleeveShape)
            .background(colors.glassPrimary)
            .border(
                width = if (isSpinning) 1.dp else 0.7.dp,
                color = if (isSpinning) accent.copy(alpha = 0.7f) else colors.glassBorder,
                shape = sleeveShape,
            )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .then(cardModifier)
                .padding(10.dp),
        ) {
            // Circular Vinyl platter with concentric grooves and inner cover art label
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = spinAngle }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1E1E24),
                                Color(0xFF101116),
                                Color(0xFF23242D),
                                Color(0xFF0E0F13),
                            ),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.5f
                    val grooveColor = Color.White.copy(alpha = 0.07f)
                    listOf(0.88f, 0.76f, 0.65f).forEach { factor ->
                        drawCircle(
                            color = grooveColor,
                            radius = r * factor,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
                AudioArtworkImage(
                    audioUri = album.coverSongUri,
                    albumArtUri = album.albumArtUri,
                    fallbacks = coverFallbacks,
                    sizePx = 384,
                    styledFallback = true,
                    modifier = Modifier
                        .fillMaxSize(0.56f)
                        .clip(CircleShape)
                        .border(1.2.dp, accent.copy(alpha = 0.6f), CircleShape),
                    shape = CircleShape,
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isNeumorph) colors.neuSurface else colors.background)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .clip(CircleShape)
                    .background(colors.videoCanvas.copy(alpha = 0.68f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 2.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = colors.accentEnd,
                    modifier = Modifier.size(12.dp),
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
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }

        Text(
            text = album.name,
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (isSpinning) accent else colors.textPrimary,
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

@Composable
fun AudioFolderCard(
    folder: AudioFolderGroup,
    tagColor: Color?,
    onClick: () -> Unit,
    onPinToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = tagColor ?: if (colors.isLight) colors.accentStart else colors.accentEnd
    val shape = RoundedCornerShape(14.dp)
    val stackShape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableClickable(onClick = onClick, onLongClick = onPinToggle),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.04f),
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
                                .border(0.85.dp, tagColor?.copy(alpha = 0.72f) ?: colors.nothingBorder, stackShape)
                            isNeumorph -> Modifier
                                .neumorphicShadow(stackShape, elevation = 3.dp, offset = 2.dp)
                                .clip(stackShape)
                                .then(
                                    if (tagColor != null) Modifier.background(tagColor.copy(alpha = 0.34f))
                                    else Modifier,
                                )
                            else -> Modifier
                                .clip(stackShape)
                                .background(
                                    lerp(colors.glassElevated, accent, 0.22f)
                                        .copy(alpha = if (colors.isLight) 0.72f else 0.48f),
                                )
                                .border(
                                    width = 0.6.dp,
                                    color = tagColor?.copy(alpha = 0.65f) ?: colors.glassBorder.copy(alpha = 0.55f),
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
                                .clip(shape)
                                .border(1.dp, tagColor?.copy(alpha = 0.72f) ?: colors.nothingBorder, shape)
                            isNeumorph -> Modifier
                                .neumorphicShadow(shape, elevation = 5.dp, offset = 4.dp, blur = 9.dp)
                                .clip(shape)
                                .then(
                                    if (tagColor != null) Modifier.border(1.dp, tagColor.copy(alpha = 0.65f), shape)
                                    else Modifier,
                                )
                            else -> Modifier
                                .clip(shape)
                                .border(
                                    width = if (tagColor != null) 1.dp else 0.65.dp,
                                    color = tagColor?.copy(alpha = 0.65f) ?: colors.glassBorder.copy(alpha = 0.72f),
                                    shape = shape,
                                )
                        },
                    ),
            ) {
                val mosaic = folder.mosaicCovers
                when {
                    mosaic.size >= 4 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                AudioArtworkImage(
                                    audioUri = mosaic[0].first,
                                    albumArtUri = mosaic[0].second,
                                    sizePx = 256,
                                    styledFallback = true,
                                    shape = RectangleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                AudioArtworkImage(
                                    audioUri = mosaic[1].first,
                                    albumArtUri = mosaic[1].second,
                                    sizePx = 256,
                                    styledFallback = true,
                                    shape = RectangleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                AudioArtworkImage(
                                    audioUri = mosaic[2].first,
                                    albumArtUri = mosaic[2].second,
                                    sizePx = 256,
                                    styledFallback = true,
                                    shape = RectangleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                AudioArtworkImage(
                                    audioUri = mosaic[3].first,
                                    albumArtUri = mosaic[3].second,
                                    sizePx = 256,
                                    styledFallback = true,
                                    shape = RectangleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }

                    mosaic.size >= 2 -> {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            AudioArtworkImage(
                                audioUri = mosaic[0].first,
                                albumArtUri = mosaic[0].second,
                                sizePx = 320,
                                styledFallback = true,
                                shape = RectangleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                            AudioArtworkImage(
                                audioUri = mosaic[1].first,
                                albumArtUri = mosaic[1].second,
                                sizePx = 320,
                                styledFallback = true,
                                shape = RectangleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }

                    folder.coverUri.isNotBlank() -> {
                        AudioArtworkImage(
                            audioUri = folder.coverUri,
                            albumArtUri = folder.coverArtUri,
                            sizePx = 512,
                            styledFallback = true,
                            shape = shape,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    else -> {
                        val emptyBg = if (isNothing) {
                            Modifier
                                .fillMaxSize()
                                .background(colors.nothingSurfaceElevated)
                                .nothingDotMatrix(alpha = 0.08f)
                        } else {
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            lerp(colors.backgroundTertiary, accent, 0.20f),
                                            lerp(colors.backgroundSecondary, colors.accentEnd, 0.12f),
                                        ),
                                    ),
                                )
                        }
                        Box(modifier = emptyBg, contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = accent.copy(alpha = 0.85f),
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }

                if (folder.isPinned) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colors.videoCanvas.copy(alpha = 0.64f))
                            .border(0.65.dp, accent.copy(alpha = 0.72f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned folder",
                            tint = accent,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f)),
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
                        tint = accent,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = folder.songCount.toString(),
                        style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (tagColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(tagColor),
                )
            }
            Text(
                text = folder.name,
                style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "${if (folder.songCount == 1) "1 song" else "${folder.songCount} songs"} · ${formatDuration(folder.totalDurationMs)}",
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AudioArtistRow(
    artist: AudioArtistGroup,
    isCurrentArtist: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val rowShape = RoundedCornerShape(15.dp)

    val rowModifier = when {
        isNothing -> Modifier
            .clip(rowShape)
            .background(if (isCurrentArtist) accent.copy(alpha = 0.08f) else colors.nothingSurface)
            .border(
                width = if (isCurrentArtist) 1.2.dp else 1.dp,
                color = if (isCurrentArtist) accent.copy(alpha = 0.72f) else colors.nothingBorder,
                shape = rowShape,
            )
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = rowShape,
                surfaceColor = colors.neuSurface,
                elevation = if (isCurrentArtist) 6.dp else 4.dp,
                offset = 2.5.dp,
                cornerRadius = 15.dp,
            )
            .clip(rowShape)
            .background(if (isCurrentArtist) accent.copy(alpha = 0.08f) else colors.neuSurface)
            .then(
                if (isCurrentArtist) Modifier.border(1.dp, accent.copy(alpha = 0.55f), rowShape)
                else Modifier,
            )
        else -> Modifier
            .clip(rowShape)
            .background(if (isCurrentArtist) accent.copy(alpha = 0.12f) else colors.glassPrimary)
            .border(
                width = if (isCurrentArtist) 1.dp else 0.7.dp,
                color = if (isCurrentArtist) accent.copy(alpha = 0.6f) else colors.glassBorder.copy(alpha = 0.75f),
                shape = rowShape,
            )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JoyDimensions.ScreenHorizontal)
            .then(rowModifier)
            .glassClickable(onClick = onClick)
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AudioArtworkImage(
            audioUri = artist.coverUri,
            albumArtUri = artist.coverArtUri,
            fallbacks = artist.coverFallbacks,
            sizePx = 220,
            styledFallback = true,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .border(
                    width = if (isCurrentArtist) 1.2.dp else 0.7.dp,
                    color = if (isCurrentArtist) accent else colors.glassBorder.copy(alpha = 0.65f),
                    shape = CircleShape,
                ),
            shape = CircleShape,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = artist.name,
                style = JoyTheme.typography.bodyLarge.copy(
                    fontWeight = if (isCurrentArtist) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (isCurrentArtist) accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val albumLabel = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums"
            val songLabel = if (artist.songCount == 1) "1 song" else "${artist.songCount} songs"
            Text(
                text = "$albumLabel · $songLabel · ${formatDuration(artist.totalDurationMs)}",
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = "Open artist",
            tint = if (isCurrentArtist) accent else colors.iconSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}