package com.example.joyit.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassProgressIndicator
import com.example.joyit.core.designsystem.components.MediaThumbnail
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.liquidGlassBodyBrush
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.nothing.nothingDotMatrix
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.core.util.formatResolutionBadge
import com.example.joyit.domain.model.VideoItem
import com.example.joyit.feature.home.HomeFilter
import com.example.joyit.feature.home.QuickFolder
import java.util.Locale

private const val NEW_BADGE_WINDOW_SEC = 24L * 60L * 60L

internal fun formatRemainingLabel(durationMs: Long, positionMs: Long): String? {
    if (durationMs <= 0L) return null
    val remainingMs = (durationMs - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)
    if (remainingMs <= 0L) return null
    val totalSec = remainingMs / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m left"
        hours > 0L -> "${hours}h left"
        minutes > 0L -> "${minutes}m left"
        else -> "${totalSec.coerceAtLeast(1L)}s left"
    }
}

private fun formatBentoRuntime(totalDurationMs: Long): String? {
    if (totalDurationMs <= 0L) return null
    val totalMin = totalDurationMs / 60_000L
    val hours = totalMin / 60L
    val minutes = totalMin % 60L
    return when {
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        totalMin > 0L -> "${totalMin}m"
        else -> "<1m"
    }
}

internal fun isRecentlyAdded(
    dateAddedSec: Long,
    nowSec: Long = System.currentTimeMillis() / 1000L,
): Boolean {
    return dateAddedSec > 0L && (nowSec - dateAddedSec) in 0L..NEW_BADGE_WINDOW_SEC
}

/**
 * Asymmetric Bento Dashboard Strip:
 * Left hero Video tile (108dp tall) showing total count + total runtime, paired with
 * two balanced stacked sub-tiles on the right (Folders + Audio, 49dp each + 10dp gap = 108dp).
 */
@Composable
fun HomeOverviewStrip(
    videoCount: Int,
    folderCount: Int,
    audioCount: Int,
    onVideosClick: () -> Unit,
    onFoldersClick: (() -> Unit)? = null,
    onAudioClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    totalDurationMs: Long = 0L,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JoyDimensions.ScreenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BentoHeroVideoTile(
            videoCount = videoCount,
            totalDurationMs = totalDurationMs,
            highlighted = videoCount > 0,
            onClick = if (videoCount > 0) onVideosClick else null,
            modifier = Modifier
                .weight(1.16f)
                .height(108.dp),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BentoCompactTile(
                icon = Icons.Rounded.FolderOpen,
                value = folderCount.toString(),
                label = if (folderCount == 1) "Folder" else "Folders",
                highlighted = false,
                onClick = onFoldersClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(49.dp),
            )
            BentoCompactTile(
                icon = Icons.Rounded.LibraryMusic,
                value = audioCount.toString(),
                label = "Audio",
                highlighted = videoCount == 0 && audioCount > 0,
                onClick = onAudioClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(49.dp),
            )
        }
    }
}

@Composable
private fun bentoTileContainerModifier(
    highlighted: Boolean,
    shape: RoundedCornerShape,
    cornerRadiusDp: Float,
): Modifier {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd

    return when {
        isNothing -> Modifier
            .clip(shape)
            .background(colors.nothingSurface)
            .then(if (highlighted) Modifier.nothingDotMatrix(alpha = 0.16f) else Modifier)
            .border(
                width = 1.dp,
                color = if (highlighted) colors.nothingDot else colors.nothingBorder,
                shape = shape,
            )

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                elevation = if (highlighted) 6.dp else 4.5.dp,
                offset = 3.8.dp,
                blur = 8.5.dp,
                cornerRadius = cornerRadiusDp.dp,
            )
            .clip(shape)
            .then(
                if (highlighted) Modifier.border(0.85.dp, accent.copy(alpha = 0.34f), shape)
                else Modifier,
            )

        else -> Modifier
            .clip(shape)
            .background(
                liquidGlassBodyBrush(
                    colors = colors,
                    baseFill = if (highlighted) colors.glassElevated else colors.glassPrimary,
                ),
            )
            .border(
                width = 0.75.dp,
                color = if (highlighted) accent.copy(alpha = 0.44f) else colors.glassBorder,
                shape = shape,
            )
    }
}

@Composable
private fun BentoHeroVideoTile(
    videoCount: Int,
    totalDurationMs: Long,
    highlighted: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val corner = if (isNothing) 16f else 20f
    val shape = RoundedCornerShape(corner.dp)
    val runtimeLabel = remember(totalDurationMs) { formatBentoRuntime(totalDurationMs) }

    Column(
        modifier = modifier
            .then(bentoTileContainerModifier(highlighted, shape, corner))
            .then(if (onClick != null) Modifier.glassClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.VideoLibrary,
                contentDescription = null,
                tint = if (highlighted) accent else colors.iconPrimary,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.weight(1f))
            if (runtimeLabel != null) {
                Text(
                    text = if (isNothing) runtimeLabel.uppercase(Locale.ROOT) else runtimeLabel,
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = accent,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = videoCount.toString(),
                style = JoyTheme.typography.titleLarge.copy(
                    fontSize = 25.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isNothing) {
                    if (videoCount == 1) "VIDEO LIBRARY" else "VIDEOS LIBRARY"
                } else {
                    if (videoCount == 1) "Video Library" else "Videos"
                },
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = if (isNothing) 10.sp else 12.sp,
                    letterSpacing = if (isNothing) 0.6.sp else 0.sp,
                ),
                color = colors.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BentoCompactTile(
    icon: ImageVector,
    value: String,
    label: String,
    highlighted: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val corner = if (isNothing) 14f else 16f
    val shape = RoundedCornerShape(corner.dp)

    Row(
        modifier = modifier
            .then(bentoTileContainerModifier(highlighted, shape, corner))
            .then(if (onClick != null) Modifier.glassClickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (highlighted) accent else colors.iconPrimary,
            modifier = Modifier.size(17.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = value,
                style = JoyTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (isNothing) label.uppercase(Locale.ROOT) else label,
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = if (isNothing) 9.5.sp else 10.5.sp,
                    letterSpacing = if (isNothing) 0.5.sp else 0.sp,
                ),
                color = colors.textSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun ContinueHeroCard(
    video: VideoItem,
    progress: Float,
    positionMs: Long = 0L,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val ctaInk = if (accent.luminance() > 0.65f) Color(0xFF14161D) else Color.White
    val corner = if (isNothing) 18.dp else 22.dp
    val shape = RoundedCornerShape(corner)
    val badgeShape = if (isNothing) RoundedCornerShape(8.dp) else CircleShape

    val resolution = remember(video.width, video.height) {
        formatResolutionBadge(video.width, video.height)
    }
    val metaText = remember(video.bucketName, video.durationMs, positionMs) {
        listOfNotNull(
            video.bucketName.takeIf { it.isNotBlank() },
            formatRemainingLabel(video.durationMs, positionMs),
            video.durationMs.takeIf { it > 0L }?.let { formatDuration(it) },
        ).joinToString(" · ")
    }

    val frameModifier = when {
        isNothing -> Modifier
            .clip(shape)
            .border(1.dp, colors.nothingBorder, shape)

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                elevation = 8.dp,
                offset = 5.dp,
                cornerRadius = corner,
            )
            .clip(shape)

        else -> Modifier
            .accentGlowShadow(
                glowColor = colors.accentGlow.copy(alpha = if (colors.isLight) 0.16f else 0.24f),
                offsetY = 6.dp,
                blur = 18.dp,
                cornerRadius = corner,
            )
            .clip(shape)
            .border(0.85.dp, colors.glassBorder.copy(alpha = 0.78f), shape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = JoyDimensions.ScreenHorizontal)
            .aspectRatio(16f / 9.4f)
            .then(frameModifier)
            .glassClickable(onClick = onClick),
    ) {
        MediaThumbnail(
            model = video.uri,
            durationMs = null,
            modifier = Modifier.fillMaxSize(),
            shape = shape,
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(58.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.44f), Color.Transparent),
                    ),
                ),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.68f)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.42f to Color.Black.copy(alpha = 0.30f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(badgeShape)
                    .background(Color.Black.copy(alpha = 0.58f))
                    .border(0.65.dp, Color.White.copy(alpha = 0.24f), badgeShape)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Text(
                    text = "RESUME",
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            if (resolution != null) {
                val isUltraHd = resolution == "4K" || resolution == "2K"
                val resShape = RoundedCornerShape(8.dp)
                Box(
                    modifier = Modifier
                        .clip(resShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(
                            width = 0.65.dp,
                            color = if (isUltraHd) accent.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.24f),
                            shape = resShape,
                        )
                        .padding(horizontal = 7.dp, vertical = 3.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = resolution,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isUltraHd) accent else Color.White,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.50f))
                .border(0.65.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                .glassClickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove from Continue Watching",
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = video.title,
                        style = JoyTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (metaText.isNotEmpty()) {
                        Text(
                            text = metaText,
                            style = JoyTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .then(
                            if (!isNothing) {
                                Modifier.accentGlowShadow(
                                    glowColor = colors.accentGlow.copy(alpha = 0.26f),
                                    offsetY = 3.dp,
                                    blur = 10.dp,
                                    isCircle = true,
                                )
                            } else Modifier,
                        )
                        .clip(CircleShape)
                        .then(
                            if (isNothing) {
                                Modifier.background(accent)
                            } else {
                                Modifier.background(
                                    Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)),
                                )
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume video",
                        tint = ctaInk,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            GlassProgressIndicator(
                progress = progress.coerceIn(0f, 1f),
                height = 3.5.dp,
                activeStartColor = if (isNothing) accent else colors.accentStart,
                activeColor = if (isNothing) accent else colors.accentEnd,
                trackColor = Color.White.copy(alpha = 0.26f),
                glass = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun HomeFilterStrip(
    activeFilter: HomeFilter,
    hasRecent: Boolean,
    hasHighDef: Boolean,
    quickFolders: List<QuickFolder>,
    onSelect: (HomeFilter) -> Unit,
    modifier: Modifier = Modifier,
    hasFavorites: Boolean = false,
    hasUnplayed: Boolean = false,
) {
    val chips = remember(hasRecent, hasHighDef, hasFavorites, hasUnplayed, quickFolders) {
        buildList {
            add(HomeFilter.All to "All")
            if (hasRecent) add(HomeFilter.Recent to "Recent")
            if (hasHighDef) add(HomeFilter.HighDef to "HD+")
            if (hasFavorites) add(HomeFilter.Favorites to "Favorites")
            if (hasUnplayed) add(HomeFilter.Unplayed to "Unplayed")
            quickFolders.forEach { folder ->
                add(HomeFilter.Folder(folder.bucketId, folder.name) to folder.name)
            }
        }
    }
    if (chips.size <= 1) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = JoyDimensions.ScreenHorizontal, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = chips,
            key = { (filter, _) ->
                when (filter) {
                    HomeFilter.All -> "all"
                    HomeFilter.Recent -> "recent"
                    HomeFilter.HighDef -> "hd"
                    HomeFilter.Favorites -> "favorites"
                    HomeFilter.Unplayed -> "unplayed"
                    is HomeFilter.Folder -> "folder_${filter.bucketId}"
                }
            },
        ) { (filter, label) ->
            HomeFilterChip(
                label = label,
                selected = activeFilter == filter,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@Composable
private fun HomeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val selectedInk = if (accent.luminance() > 0.65f) Color(0xFF14161D) else Color.White
    val shape = if (isNothing) RoundedCornerShape(10.dp) else CircleShape

    val chipModifier = when {
        isNothing -> Modifier
            .clip(shape)
            .background(if (selected) accent else colors.nothingSurface)
            .border(1.dp, if (selected) accent else colors.nothingBorder, shape)

        isNeumorph && selected -> Modifier
            .neumorphicInset(
                shape = shape,
                insetColor = colors.neuInset,
                offset = 1.8.dp,
                blur = 4.dp,
                cornerRadius = 17.dp,
            )
            .clip(shape)
            .border(0.9.dp, accent.copy(alpha = 0.52f), shape)

        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = shape,
                surfaceColor = colors.neuSurface,
                offset = 3.dp,
                blur = 6.dp,
                cornerRadius = 17.dp,
            )
            .clip(shape)

        else -> Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.20f) else colors.glassPrimary)
            .border(
                width = if (selected) 1.dp else 0.7.dp,
                color = if (selected) accent.copy(alpha = 0.78f) else colors.glassBorder,
                shape = shape,
            )
    }

    val textColor = when {
        isNothing && selected -> selectedInk
        isNeumorph && selected -> accent
        selected -> colors.textPrimary
        else -> colors.textSecondary
    }

    Box(
        modifier = chipModifier
            .height(34.dp)
            .widthIn(max = 148.dp)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (isNothing) label.uppercase(Locale.ROOT) else label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = if (isNothing) 11.sp else 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                letterSpacing = if (isNothing) 0.5.sp else 0.sp,
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}