package com.example.joyit.feature.home.components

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
import java.util.Locale

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    if (isNothing) {
        Row(
            modifier = modifier.padding(horizontal = JoyDimensions.ScreenHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = "// ${title.uppercase(Locale.ROOT)}",
                style = JoyTheme.typography.titleLarge.copy(letterSpacing = 0.6.sp),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Text(
            text = title,
            style = JoyTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = modifier.padding(horizontal = JoyDimensions.ScreenHorizontal),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ContinueHeader(
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 0,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = JoyDimensions.ScreenHorizontal,
                end = JoyDimensions.ScreenHorizontal - 2.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (isNothing) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = "// CONTINUE WATCHING",
                style = JoyTheme.typography.titleLarge.copy(
                    fontSize = 16.sp,
                    letterSpacing = 0.6.sp,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (count > 1) {
                Text(
                    text = "[${count.toString().padStart(2, '0')}]",
                    style = JoyTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.nothingSurface)
                    .border(1.dp, colors.nothingBorder, CircleShape)
                    .glassClickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = "Clear Continue Watching",
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (count > 1) {
                val pillModifier = if (isNeumorph) {
                    Modifier
                        .neumorphicShadow(
                            shape = CircleShape,
                            surfaceColor = colors.neuSurface,
                            elevation = 4.dp,
                            offset = 2.dp,
                            isCircle = true,
                        )
                        .clip(CircleShape)
                        .background(colors.neuSurface)
                } else {
                    Modifier
                        .clip(CircleShape)
                        .background(colors.glassPrimary)
                        .border(0.65.dp, colors.glassBorder.copy(alpha = 0.72f), CircleShape)
                }
                Text(
                    text = count.toString(),
                    style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textSecondary,
                    modifier = pillModifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (isNeumorph) {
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
}

@Composable
fun MonthHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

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
        if (isNothing) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = "// ${title.uppercase(Locale.ROOT)}",
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                    ),
                    color = colors.textPrimary,
                )
            }
            val chipShape = RoundedCornerShape(8.dp)
            Text(
                text = count.toString().padStart(2, '0'),
                style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = colors.textSecondary,
                modifier = Modifier
                    .clip(chipShape)
                    .background(colors.nothingSurface)
                    .border(1.dp, colors.nothingBorder, chipShape)
                    .padding(horizontal = 8.dp, vertical = 2.5.dp),
            )
        } else {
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
                    style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
            }
            val badgeModifier = if (isNeumorph) {
                Modifier
                    .neumorphicShadow(
                        shape = CircleShape,
                        surfaceColor = colors.neuSurface,
                        elevation = 4.dp,
                        offset = 2.5.dp,
                        cornerRadius = 12.dp,
                    )
                    .clip(CircleShape)
                    .background(colors.neuSurface)
            } else {
                Modifier
                    .clip(CircleShape)
                    .background(colors.glassPrimary)
                    .border(0.6.dp, colors.glassBorder.copy(alpha = 0.65f), CircleShape)
            }
            Text(
                text = if (count == 1) "1 video" else "$count videos",
                style = JoyTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = badgeModifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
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
            .background(Color.Black.copy(alpha = 0.64f))
            .border(
                width = 0.65.dp,
                color = if (isUltraHd) accent.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.24f),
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
private fun NewBadge(
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val shape = RoundedCornerShape(if (compact) 6.dp else 7.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.64f))
            .border(0.6.dp, accent.copy(alpha = 0.78f), shape)
            .padding(
                horizontal = if (compact) 4.5.dp else 5.5.dp,
                vertical = if (compact) 1.5.dp else 2.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 4.dp else 5.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Text(
            text = "NEW",
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = if (compact) 8.5.sp else 9.5.sp,
                lineHeight = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            ),
            color = Color.White,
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
    positionMs: Long = 0L,
    onRemove: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val thumbShape = RoundedCornerShape(14.dp)
    val hasProgress = progress != null
    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }
    val timeTag = remember(hasProgress, video.durationMs, positionMs) {
        if (!hasProgress) {
            null
        } else {
            formatRemainingLabel(video.durationMs, positionMs)
                ?: video.durationMs.takeIf { it > 0L }?.let { formatDuration(it) }
        }
    }

    Column(
        modifier = modifier
            .width(188.dp)
            .glassClickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .then(
                    when {
                        isNothing -> Modifier
                            .clip(thumbShape)
                            .border(1.dp, colors.nothingBorder, thumbShape)

                        isNeumorph -> Modifier
                            .neumorphicShadow(
                                shape = thumbShape,
                                surfaceColor = colors.neuSurface,
                                elevation = 6.dp,
                                offset = 4.dp,
                                cornerRadius = 14.dp,
                            )
                            .clip(thumbShape)

                        else -> Modifier
                            .clip(thumbShape)
                            .border(0.7.dp, colors.glassBorder.copy(alpha = 0.72f), thumbShape)
                    },
                ),
        ) {
            MediaThumbnail(
                model = video.uri,
                durationMs = if (hasProgress) null else video.durationMs,
                modifier = Modifier.fillMaxSize(),
                shape = thumbShape,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent),
                        ),
                    ),
            )
            if (resolution != null) {
                ResolutionBadge(
                    resolution = resolution,
                    compact = true,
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
                        .height(48.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f)),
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
                    .background(colors.videoCanvas.copy(alpha = 0.60f))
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
            if (timeTag != null) {
                Text(
                    text = timeTag,
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 13.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.62f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (progress != null) {
                GlassProgressIndicator(
                    progress = progress.coerceIn(0f, 1f),
                    height = 3.dp,
                    activeStartColor = if (isNothing) accent else colors.accentStart,
                    activeColor = if (isNothing) accent else colors.accentEnd,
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
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val actions = LocalMediaActions.current
    val target = remember(video) { video.toTarget() }
    val selecting = actions.selecting
    val selected = actions.isSelected(target)
    val thumbShape = RoundedCornerShape(15.dp)
    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }
    val isNew = remember(video.id, video.dateAddedSec) {
        isRecentlyAdded(video.dateAddedSec)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableClickable(
                onClick = { if (selecting) actions.toggleSelect(target) else onClick() },
                onLongClick = { actions.toggleSelect(target) },
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .then(
                    when {
                        isNothing -> Modifier
                            .clip(thumbShape)
                            .border(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) accent else colors.nothingBorder,
                                shape = thumbShape,
                            )

                        isNeumorph -> Modifier
                            .neumorphicShadow(
                                shape = thumbShape,
                                surfaceColor = colors.neuSurface,
                                elevation = 6.dp,
                                offset = 4.dp,
                                cornerRadius = 15.dp,
                            )
                            .clip(thumbShape)
                            .then(
                                if (selected) Modifier.border(2.dp, accent, thumbShape)
                                else Modifier,
                            )

                        else -> Modifier
                            .clip(thumbShape)
                            .border(
                                width = if (selected) 1.5.dp else 0.7.dp,
                                color = if (selected) accent else colors.glassBorder.copy(alpha = 0.72f),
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
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent),
                        ),
                    ),
            )
            if (resolution != null) {
                ResolutionBadge(
                    resolution = resolution,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }
            if (isNew && !selecting) {
                NewBadge(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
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
            style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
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
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val actions = LocalMediaActions.current
    val target = remember(video) { video.toTarget() }
    val selecting = actions.selecting
    val selected = actions.isSelected(target)
    val thumbShape = RoundedCornerShape(11.dp)
    val rowShape = RoundedCornerShape(16.dp)
    val glassBorderSubtle = colors.glassBorder.copy(alpha = colors.glassBorder.alpha * 0.75f)
    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }
    val isNew = remember(video.id, video.dateAddedSec) {
        isRecentlyAdded(video.dateAddedSec)
    }

    val rowSurfaceModifier = when {
        isNothing -> Modifier
            .clip(rowShape)
            .background(if (selected) accent.copy(alpha = 0.14f) else colors.nothingSurface)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) accent else colors.nothingBorder,
                shape = rowShape,
            )

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = rowShape,
                surfaceColor = colors.neuSurface,
                elevation = if (selected) 7.dp else 5.dp,
                offset = 3.dp,
                cornerRadius = 16.dp,
            )
            .clip(rowShape)
            .background(if (selected) accent.copy(alpha = 0.14f) else colors.neuSurface)
            .then(
                if (selected) Modifier.border(1.3.dp, accent.copy(alpha = 0.78f), rowShape)
                else Modifier,
            )

        else -> Modifier
            .clip(rowShape)
            .background(
                if (selected) {
                    accent.copy(alpha = if (colors.isLight) 0.16f else 0.22f)
                } else {
                    colors.glassPrimary
                },
            )
            .border(
                width = if (selected) 1.2.dp else 0.7.dp,
                color = if (selected) accent.copy(alpha = 0.76f) else glassBorderSubtle,
                shape = rowShape,
            )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(rowSurfaceModifier)
            .selectableClickable(
                onClick = { if (selecting) actions.toggleSelect(target) else onClick() },
                onLongClick = { actions.toggleSelect(target) },
            )
            .padding(start = 7.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(122.dp)
                .aspectRatio(16f / 10f)
                .clip(thumbShape)
                .border(
                    width = if (isNothing) 0.8.dp else 0.6.dp,
                    color = when {
                        isNothing -> colors.nothingBorder
                        isNeumorph -> colors.dividerPrimary.copy(alpha = 0.35f)
                        else -> glassBorderSubtle
                    },
                    shape = thumbShape,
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
            if (isNew && !selecting) {
                NewBadge(
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = video.title,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center,
            ) {
                SelectionMark(selected = selected)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .glassClickable(onClick = { actions.openMenu(target) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More options",
                    tint = accent,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    val h = JoyDimensions.ScreenHorizontal
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = h),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(3) {
                SkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp),
                    shape = RoundedCornerShape(18.dp),
                )
            }
        }
        SkeletonBox(
            modifier = Modifier
                .padding(horizontal = h)
                .width(164.dp)
                .height(20.dp),
            shape = RoundedCornerShape(8.dp),
        )
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = h)
                .aspectRatio(16f / 9.4f),
            shape = RoundedCornerShape(22.dp),
        )
        repeat(3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = h),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .width(122.dp)
                        .aspectRatio(16f / 10f),
                    shape = RoundedCornerShape(11.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(16.dp),
                        shape = RoundedCornerShape(6.dp),
                    )
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(0.48f)
                            .height(12.dp),
                        shape = RoundedCornerShape(6.dp),
                    )
                }
            }
        }
    }
}