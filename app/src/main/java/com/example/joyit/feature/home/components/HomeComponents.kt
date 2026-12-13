package com.example.joyit.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassProgressIndicator
import com.example.joyit.core.designsystem.components.MediaThumbnail
import com.example.joyit.core.designsystem.components.SelectionMark
import com.example.joyit.core.designsystem.components.SkeletonBox
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.components.selectableClickable
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.formatResolutionBadge
import com.example.joyit.core.util.formatSize
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.domain.model.toTarget
import com.example.joyit.feature.files.LocalMediaActions

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = JoyTheme.typography.titleLarge,
        color = JoyTheme.colors.textPrimary,
        modifier = modifier.padding(horizontal = JoyDimensions.ScreenHorizontal),
    )
}

@Composable
fun ContinueHeader(
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = JoyDimensions.ScreenHorizontal,
                end = JoyDimensions.ScreenHorizontal - 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(colors.accentStart, colors.accentEnd))),
        )
        Text(
            text = "Continue Watching",
            style = JoyTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (colors.isNeumorph) {
            GlassIconButton(
                icon = Icons.Rounded.DeleteSweep,
                contentDescription = "Clear Continue Watching",
                onClick = onClear,
                size = 38.dp,
                iconSize = 19.dp,
                tint = accent,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.glassPrimary)
                    .border(0.7.dp, colors.glassBorder, CircleShape)
                    .glassClickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear Continue Watching",
                    tint = accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
fun MonthHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    val colors = JoyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = JoyDimensions.ScreenHorizontal,
                end = JoyDimensions.ScreenHorizontal,
                top = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(colors.accentStart, colors.accentEnd))),
            )
            Text(
                text = title,
                style = JoyTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
        }
        Text(
            text = if (count == 1) "1 video" else "$count videos",
            style = JoyTheme.typography.labelMedium,
            color = colors.textSecondary,
            modifier = Modifier
                .then(
                    if (colors.isNeumorph) {
                        Modifier.neumorphicShadow(CircleShape, elevation = 4.dp, offset = 2.5.dp)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(colors.glassPrimary)
                            .border(0.6.dp, colors.glassBorder.copy(alpha = 0.65f), CircleShape)
                    },
                )
                .padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun OverlayIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.videoCanvas.copy(alpha = 0.52f))
            .border(0.6.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = colors.onVideo,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun ResolutionBadge(
    resolution: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val isUltraHd = resolution == "4K" || resolution == "2K"
    val shape = RoundedCornerShape(if (compact) 6.dp else 8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.62f))
            .border(
                width = 0.65.dp,
                color = if (isUltraHd) accent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.24f),
                shape = shape,
            )
            .padding(
                horizontal = if (compact) 5.dp else 6.dp,
                vertical = if (compact) 1.5.dp else 2.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = resolution,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = if (compact) 9.5.sp else 10.5.sp,
                lineHeight = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = if (isUltraHd) accent else Color.White,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun VideoCarouselCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    onRemove: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val thumbShape = RoundedCornerShape(14.dp)
    val hasProgress = progress != null
    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }
    Column(
        modifier = modifier
            .width(176.dp)
            .glassClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .then(
                    if (colors.isNeumorph) {
                        Modifier
                            .neumorphicShadow(thumbShape, elevation = 6.dp, offset = 4.dp)
                            .clip(thumbShape)
                    } else {
                        Modifier
                            .clip(thumbShape)
                            .border(0.65.dp, colors.glassBorder.copy(alpha = 0.72f), thumbShape)
                    },
                ),
        ) {
            MediaThumbnail(
                model = video.uri,
                durationMs = if (hasProgress) null else video.durationMs,
                modifier = Modifier.fillMaxSize(),
                shape = thumbShape,
            )
            if (resolution != null) {
                ResolutionBadge(
                    resolution = resolution,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }
            if (hasProgress) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                            ),
                        ),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = if (hasProgress) 13.dp else 6.dp)
                    .size(25.dp)
                    .clip(CircleShape)
                    .background(colors.videoCanvas.copy(alpha = 0.56f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
            }
            if (hasProgress && video.durationMs > 0) {
                Text(
                    text = formatDuration(video.durationMs),
                    style = JoyTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 13.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (progress != null) {
                GlassProgressIndicator(
                    progress = progress,
                    height = 3.dp,
                    activeStartColor = colors.accentStart,
                    activeColor = colors.accentEnd,
                    trackColor = Color.White.copy(alpha = 0.24f),
                    glass = true,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 8.dp, end = 8.dp, bottom = 5.dp),
                )
            }
            if (onRemove != null) {
                OverlayIconButton(
                    icon = Icons.Rounded.Close,
                    description = "Remove from Continue Watching",
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp),
                )
            }
        }
        Text(
            text = video.title,
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = video.bucketName,
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VideoGridCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val actions = LocalMediaActions.current
    val target = remember(video) { video.toTarget() }
    val selecting = actions.selecting
    val selected = actions.isSelected(target)
    val thumbShape = RoundedCornerShape(14.dp)
    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableClickable(
                onClick = { if (selecting) actions.toggleSelect(target) else onClick() },
                onLongClick = { actions.toggleSelect(target) },
            ),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .then(
                    if (colors.isNeumorph) {
                        Modifier
                            .neumorphicShadow(thumbShape, elevation = 6.dp, offset = 4.dp)
                            .clip(thumbShape)
                            .then(
                                if (selected) Modifier.border(2.dp, colors.accentEnd, thumbShape)
                                else Modifier,
                            )
                    } else {
                        Modifier
                            .clip(thumbShape)
                            .border(
                                width = if (selected) 1.5.dp else 0.65.dp,
                                color = if (selected) colors.accentEnd else colors.glassBorder.copy(alpha = 0.72f),
                                shape = thumbShape,
                            )
                    },
                ),
        ) {
            MediaThumbnail(
                model = video.uri,
                durationMs = video.durationMs,
                modifier = Modifier.fillMaxSize(),
                shape = thumbShape,
            )
            if (resolution != null) {
                ResolutionBadge(
                    resolution = resolution,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.videoCanvas.copy(alpha = 0.42f)),
                )
            }
            if (selecting) {
                SelectionMark(
                    selected = selected,
                    onDark = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                )
            } else {
                OverlayIconButton(
                    icon = Icons.Rounded.MoreVert,
                    description = "More options",
                    onClick = { actions.openMenu(target) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp),
                )
            }
        }
        Text(
            text = video.title,
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${video.bucketName} · ${formatSize(video.sizeBytes)}",
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VideoRow(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val actions = LocalMediaActions.current
    val target = remember(video) { video.toTarget() }
    val selecting = actions.selecting
    val selected = actions.isSelected(target)
    val thumbShape = RoundedCornerShape(12.dp)
    val rowShape = RoundedCornerShape(14.dp)
    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .selectableClickable(
                onClick = { if (selecting) actions.toggleSelect(target) else onClick() },
                onLongClick = { actions.toggleSelect(target) },
            )
            .background(if (selected) colors.accentEnd.copy(alpha = 0.12f) else Color.Transparent),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(124.dp)
                .aspectRatio(16f / 10f)
                .then(
                    if (colors.isNeumorph) {
                        Modifier
                            .neumorphicShadow(thumbShape, elevation = 5.dp, offset = 3.dp)
                            .clip(thumbShape)
                    } else {
                        Modifier
                            .clip(thumbShape)
                            .border(0.65.dp, colors.glassBorder.copy(alpha = 0.72f), thumbShape)
                    },
                ),
        ) {
            MediaThumbnail(
                model = video.uri,
                durationMs = video.durationMs,
                modifier = Modifier.fillMaxSize(),
                shape = thumbShape,
            )
            if (resolution != null) {
                ResolutionBadge(
                    resolution = resolution,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .align(Alignment.Top)
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = video.title,
                style = JoyTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${video.bucketName} · ${formatSize(video.sizeBytes)}",
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selecting) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                SelectionMark(selected = selected)
            }
        } else if (colors.isNeumorph) {
            GlassIconButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = "More options",
                onClick = { actions.openMenu(target) },
                size = 38.dp,
                iconSize = 20.dp,
                tint = accent,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .glassClickable(onClick = { actions.openMenu(target) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SkeletonBox(
            modifier = Modifier
                .padding(horizontal = JoyDimensions.ScreenHorizontal)
                .width(160.dp)
                .padding(vertical = 10.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = JoyDimensions.ScreenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false,
        ) {
            items(3) {
                SkeletonBox(
                    modifier = Modifier
                        .width(176.dp)
                        .aspectRatio(16f / 10f),
                    shape = JoyTheme.shapes.button,
                )
            }
        }
        repeat(3) {
            Row(
                modifier = Modifier.padding(horizontal = JoyDimensions.ScreenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .width(124.dp)
                        .aspectRatio(16f / 10f),
                    shape = JoyTheme.shapes.small,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(
                        Modifier
                            .width(150.dp)
                            .padding(vertical = 8.dp),
                    )
                    SkeletonBox(
                        Modifier
                            .width(100.dp)
                            .padding(vertical = 6.dp),
                    )
                }
            }
        }
    }
}