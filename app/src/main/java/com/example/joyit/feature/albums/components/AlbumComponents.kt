package com.example.joyit.feature.albums.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.MediaThumbnail
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.nothing.nothingDotMatrix
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.domain.model.VideoFolder

private fun VideoFolder.subtitle(): String {
    val count = if (videoCount == 1) "1 video" else "$videoCount videos"
    return if (totalDurationMs > 0) "$count · ${formatDuration(totalDurationMs)}" else count
}

@Composable
private fun OverlayMoreButton(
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
private fun FolderVisualThumbnail(
    folder: VideoFolder,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    stackPeakWidthFraction: Float = 0.84f,
    onMenuClick: (() -> Unit)? = null,
    showBadge: Boolean = true,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val stackShape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)
    val countText = if (folder.videoCount <= 0) "Empty" else folder.videoCount.toString()
    val hasThumb = folder.thumbnailUri.isNotBlank() || folder.fallbackThumbnailUris.isNotEmpty()

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(stackPeakWidthFraction)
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
                            .clip(shape)
                            .border(1.dp, colors.nothingBorder, shape)
                        isNeumorph -> Modifier
                            .neumorphicShadow(shape, elevation = 6.dp, offset = 4.dp)
                            .clip(shape)
                        else -> Modifier
                            .clip(shape)
                            .border(0.65.dp, colors.glassBorder.copy(alpha = 0.72f), shape)
                    },
                ),
        ) {
            if (hasThumb) {
                MediaThumbnail(
                    model = folder.thumbnailUri,
                    fallbackModels = folder.fallbackThumbnailUris,
                    allowAudioArtworkFallback = true,
                    styledFallback = showBadge,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                    fallbackIcon = Icons.Rounded.Folder,
                )
            } else {
                val emptyBg = if (isNothing) {
                    Modifier
                        .fillMaxSize()
                        .background(colors.nothingSurface)
                        .nothingDotMatrix(step = 10.dp, dotRadius = 0.85.dp, alpha = 0.24f)
                } else {
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    lerp(colors.backgroundTertiary, colors.accentStart, 0.16f),
                                    lerp(colors.backgroundSecondary, colors.accentEnd, 0.12f),
                                ),
                            ),
                        )
                }
                Box(
                    modifier = emptyBg,
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            if (showBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(38.dp)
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
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = colors.accentEnd,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = countText,
                        style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
            if (onMenuClick != null) {
                OverlayMoreButton(
                    onClick = onMenuClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp),
                )
            }
        }
    }
}

@Composable
fun FolderGridCard(
    folder: VideoFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMenuClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val thumbShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FolderVisualThumbnail(
            folder = folder,
            shape = thumbShape,
            onMenuClick = onMenuClick,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10.5f),
        )
        Text(
            text = folder.name,
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = folder.subtitle(),
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun FolderListRow(
    folder: VideoFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMenuClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val thumbShape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .glassClickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FolderVisualThumbnail(
            folder = folder,
            shape = thumbShape,
            showBadge = false,
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(16f / 10.5f),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .align(Alignment.Top)
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = folder.name,
                style = JoyTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = folder.subtitle(),
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onMenuClick != null) {
            if (colors.isNeumorph) {
                GlassIconButton(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = "Album options",
                    onClick = onMenuClick,
                    size = 38.dp,
                    iconSize = 20.dp,
                    tint = accent,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .glassClickable(onClick = onMenuClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Album options",
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumsSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        repeat(2) {
            Row(
                modifier = Modifier.padding(horizontal = JoyDimensions.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(JoyDimensions.GridSpacing),
            ) {
                repeat(2) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f),
                            shape = RoundedCornerShape(13.dp),
                        )
                        SkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(14.dp),
                        )
                        SkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth(0.50f)
                                .height(11.dp),
                        )
                    }
                }
            }
        }
    }
}