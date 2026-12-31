package com.example.joyit.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.R
import com.example.joyit.core.designsystem.components.SeekBarStylePreview
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.data.local.CrossfadeSecondOptions
import com.example.joyit.data.local.PlayerControlsPrefs
import com.example.joyit.data.local.SeekBarStyle
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.feature.settings.about.SettingsSubPage

/**
 * Compact header matching the sleek tracked style with glowing accent dot.
 */
@Composable
internal fun SettingsVisualHeader(title: String = "SETTINGS") {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = if (colors.isNothing) {
                JoyTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    letterSpacing = 3.2.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                JoyTheme.typography.displayMedium.copy(
                    fontSize = 24.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold,
                )
            },
            color = colors.textPrimary,
        )
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

/**
 * Surface skin + Theme mode quick selector chip card directly on Settings home.
 */
@Composable
internal fun QuickSurfaceAndThemeSection(
    uiStyle: JoyUiStyle,
    themeMode: ThemeMode,
    onUiStyleChange: (JoyUiStyle) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Surface skin",
                    style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = uiStyle.subtitle,
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                JoyUiStyle.entries.forEach { style ->
                    val label = when (style) {
                        JoyUiStyle.GLASS -> "Liquid Glass"
                        JoyUiStyle.NEUMORPH -> "Neumorph"
                        JoyUiStyle.NOTHING -> "Nothing"
                    }
                    SettingsChoiceChip(
                        label = label,
                        selected = style == uiStyle,
                        accent = accent,
                        onClick = { onUiStyleChange(style) },
                    )
                }
            }
            SettingsDivider(startInset = 0.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Theme mode",
                    style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "Light, Dark or match your phone automatically",
                    style = JoyTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.SYSTEM to "System",
                ).forEach { (mode, label) ->
                    SettingsChoiceChip(
                        label = label,
                        selected = mode == themeMode,
                        accent = accent,
                        onClick = { onThemeModeChange(mode) },
                    )
                }
            }
        }
    }
}

/**
 * Horizontal scrollable Now Playing layout picker with real mini schematic previews.
 */
@Composable
internal fun NowPlayingCarouselSection(
    selectedStyle: NowPlayingArtworkStyle,
    onSelect: (NowPlayingArtworkStyle) -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Now Playing screen",
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = selectedStyle.title,
                style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NowPlayingArtworkStyle.entries.forEach { style ->
                val selected = style == selectedStyle
                val shortLabel = when (style) {
                    NowPlayingArtworkStyle.CLASSIC -> "Classic"
                    NowPlayingArtworkStyle.COVER_FLOW -> "CoverFlow"
                    NowPlayingArtworkStyle.CHARACTER -> "Companion"
                    NowPlayingArtworkStyle.RETRO_DECK -> "Retro Deck"
                    NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> "Archive"
                    NowPlayingArtworkStyle.CLEAR_CHROME -> "Chrome"
                    NowPlayingArtworkStyle.TURNTABLE -> "Turntable"
                }
                val cardBorder = if (selected) accent else {
                    if (colors.isLight) colors.textPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.14f)
                }
                val cardBg = if (selected) {
                    accent.copy(alpha = if (colors.isLight) 0.10f else 0.14f)
                } else {
                    if (colors.isLight) Color.White.copy(alpha = 0.65f) else Color(0xFF14161A).copy(alpha = 0.85f)
                }
                Column(
                    modifier = Modifier
                        .width(88.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(if (selected) 1.5.dp else 0.8.dp, cardBorder, RoundedCornerShape(16.dp))
                        .glassClickable { onSelect(style) }
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MiniNowPlayingSchematic(
                        style = style,
                        accent = accent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.84f),
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (selected) accent else Color.Transparent),
                    )
                    Text(
                        text = shortLabel,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * Live Progress Bar Animation section with animated preview above selector chips.
 */
@Composable
internal fun ProgressBarStyleSection(
    selectedStyle: SeekBarStyle,
    onSelect: (SeekBarStyle) -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    val isLight = colors.isLight
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Progress bar animation",
                    style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = selectedStyle.title,
                    style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                )
            }
            // Live moving preview track box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isLight) {
                            colors.textPrimary.copy(alpha = 0.055f)
                        } else {
                            Color.Black.copy(alpha = 0.34f)
                        },
                    )
                    .border(
                        width = 0.7.dp,
                        color = if (isLight) {
                            colors.textPrimary.copy(alpha = 0.10f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                SeekBarStylePreview(
                    style = selectedStyle,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SeekBarStyle.entries.forEach { style ->
                    SettingsChoiceChip(
                        label = style.title,
                        selected = style == selectedStyle,
                        accent = accent,
                        onClick = { onSelect(style) },
                    )
                }
            }
        }
    }
}

/**
 * Dynamic album-color widgets toggle row matching reference layout.
 */
@Composable
internal fun DynamicWidgetToggleRow(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    SettingsCard {
        SettingsToggleItem(
            icon = Icons.Rounded.Widgets,
            title = "Dynamic album-color widgets",
            subtitle = "Tint home widgets using playing cover art",
            checked = enabled,
            onCheckedChange = onToggle,
        )
    }
}

/**
 * Dedicated Player Controls sub-page where users customize seekbar animation,
 * shuffle/repeat/favorite buttons, volume slider, lyric preview line, skip step, and widgets.
 */
@Composable
internal fun PlayerControlsPage(
    contentPadding: PaddingValues,
    prefs: PlayerControlsPrefs,
    onSeekBarStyleChange: (SeekBarStyle) -> Unit,
    onShowShuffleChange: (Boolean) -> Unit,
    onShowRepeatChange: (Boolean) -> Unit,
    onShowFavoriteChange: (Boolean) -> Unit,
    onShowVolumeSliderChange: (Boolean) -> Unit,
    onShowLyricsLineChange: (Boolean) -> Unit,
    onSeekSkipSecondsChange: (Int) -> Unit,
    onDynamicWidgetColorChange: (Boolean) -> Unit,
    onGaplessEnabledChange: (Boolean) -> Unit = {},
    onCrossfadeSecondsChange: (Int) -> Unit = {},
    onBack: () -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    SettingsSubPage(
        title = "Player Controls",
        onBack = onBack,
        contentPadding = contentPadding,
    ) {
        SectionLabel("Progress Bar")
        ProgressBarStyleSection(
            selectedStyle = prefs.seekBarStyle,
            onSelect = onSeekBarStyleChange,
        )

        SectionLabel("Now Playing Buttons & Sliders")
        SettingsCard {
            SettingsToggleItem(
                icon = Icons.Rounded.Shuffle,
                title = "Shuffle button",
                subtitle = "Show shuffle toggle on player controls",
                checked = prefs.showShuffle,
                onCheckedChange = onShowShuffleChange,
            )
            SettingsDivider()
            SettingsToggleItem(
                icon = Icons.Rounded.Repeat,
                title = "Repeat / Loop button",
                subtitle = "Show loop all / loop one toggle",
                checked = prefs.showRepeat,
                onCheckedChange = onShowRepeatChange,
            )
            SettingsDivider()
            SettingsToggleItem(
                icon = Icons.Rounded.Favorite,
                title = "Favorite heart button",
                subtitle = "Quickly save playing tracks to Favorites",
                checked = prefs.showFavorite,
                onCheckedChange = onShowFavoriteChange,
            )
            SettingsDivider()
            SettingsToggleItem(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Volume slider",
                subtitle = "Show inline volume slider inside Now Playing",
                checked = prefs.showVolumeSlider,
                onCheckedChange = onShowVolumeSliderChange,
            )
            SettingsDivider()
            SettingsToggleItem(
                icon = Icons.Rounded.Lyrics,
                title = "Lyric preview line",
                subtitle = "Show active synced lyric line below song title",
                checked = prefs.showLyricsLine,
                onCheckedChange = onShowLyricsLineChange,
            )
        }

        SectionLabel("Smooth Transitions")
        SettingsCard {
            SettingsToggleItem(
                icon = Icons.Rounded.GraphicEq,
                title = "Gapless playback",
                subtitle = "Eliminate silence gaps between consecutive tracks",
                checked = prefs.gaplessEnabled,
                onCheckedChange = onGaplessEnabledChange,
            )
            SettingsDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Crossfade",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Smooth volume transition between audio tracks",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CrossfadeSecondOptions.forEach { seconds ->
                        val chipLabel = if (seconds == 0) "Off" else "${seconds}s"
                        SettingsChoiceChip(
                            label = chipLabel,
                            selected = prefs.crossfadeSeconds == seconds,
                            accent = accent,
                            onClick = { onCrossfadeSecondsChange(seconds) },
                        )
                    }
                }
            }
        }

        SectionLabel("Seek Skip Step")
        SettingsCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Jump duration",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Skip step for quick seek controls",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(5, 10, 15, 30).forEach { seconds ->
                        SettingsChoiceChip(
                            label = "${seconds}s",
                            selected = prefs.seekSkipSeconds == seconds,
                            accent = accent,
                            onClick = { onSeekSkipSecondsChange(seconds) },
                        )
                    }
                }
            }
        }

        SectionLabel("Home Widgets")
        DynamicWidgetToggleRow(
            enabled = prefs.dynamicWidgetColor,
            onToggle = onDynamicWidgetColorChange,
        )
    }
}

@Composable
private fun SettingsChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val chipShape = RoundedCornerShape(11.dp)
    val bg by animateColorAsState(
        targetValue = when {
            isNothing && selected -> accent.copy(alpha = 0.22f)
            isNothing -> colors.nothingSurfaceElevated
            selected -> accent
            isLight -> colors.textPrimary.copy(alpha = 0.07f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(180),
        label = "chipBg",
    )
    val contentColor = when {
        selected && (isNothing || isNeumorph) -> accent
        selected -> if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White
        else -> colors.textPrimary.copy(alpha = 0.85f)
    }
    val chipMod = when {
        isNeumorph && selected -> Modifier
            .neumorphicInset(
                shape = chipShape,
                insetColor = colors.neuInset,
                offset = 1.8.dp,
                blur = 4.dp,
                cornerRadius = 11.dp,
            )
            .clip(chipShape)
            .border(0.85.dp, accent.copy(alpha = 0.55f), chipShape)
        isNeumorph -> Modifier
            .neumorphicShadow(
                shape = chipShape,
                surfaceColor = colors.neuSurface,
                offset = 2.6.dp,
                blur = 5.5.dp,
                cornerRadius = 11.dp,
            )
            .clip(chipShape)
        isNothing -> Modifier
            .clip(chipShape)
            .background(bg)
            .border(1.dp, if (selected) accent else colors.nothingBorder, chipShape)
        else -> Modifier
            .clip(chipShape)
            .background(bg)
            .border(
                width = if (selected) 0.dp else 0.7.dp,
                color = if (selected) {
                    Color.Transparent
                } else if (isLight) {
                    colors.textPrimary.copy(alpha = 0.12f)
                } else {
                    Color.White.copy(alpha = 0.12f)
                },
                shape = chipShape,
            )
    }
    Box(
        modifier = Modifier
            .height(34.dp)
            .then(chipMod)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun SettingsToggleItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = if (colors.isLight) 0.14f else 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        JoyPillToggle(
            checked = checked,
            accent = accent,
            onToggle = { onCheckedChange(!checked) },
        )
    }
}

/**
 * Clean pill toggle switch with check / cross thumb glyph matching the reference screenshot.
 */
@Composable
private fun JoyPillToggle(
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    val colors = JoyTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            accent
        } else if (colors.isLight) {
            colors.textPrimary.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.16f)
        },
        animationSpec = tween(180),
        label = "toggleTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(180),
        label = "toggleThumb",
    )
    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 0.7.dp,
                color = if (checked) accent else Color.White.copy(alpha = 0.18f),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = onToggle,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                tint = if (checked) accent else Color(0xFF22252A),
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

/**
 * Crisp drawn mini wireframe previews for all 7 Now Playing styles in the Settings carousel.
 */
@Composable
internal fun MiniNowPlayingSchematic(
    style: NowPlayingArtworkStyle,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when (style) {
                    NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> Color(0xFFEDE8DF)
                    NowPlayingArtworkStyle.CLEAR_CHROME -> Color(0xFF060709)
                    NowPlayingArtworkStyle.RETRO_DECK -> Color(0xFF0F1012)
                    NowPlayingArtworkStyle.TURNTABLE -> Color(0xFF0D1112)
                    else -> Color(0xFF101114)
                },
            )
            .border(
                width = 0.7.dp,
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (style) {
            NowPlayingArtworkStyle.CLASSIC -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF23262E))
                            .border(1.8.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f)),
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.7f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(3) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(if (i == 1) 8.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(if (i == 1) accent else Color.White.copy(alpha = 0.35f)),
                                )
                            }
                        }
                    }
                }
            }

            NowPlayingArtworkStyle.COVER_FLOW -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(end = 22.dp)
                            .size(width = 18.dp, height = 28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                    )
                    Box(
                        modifier = Modifier
                            .padding(start = 22.dp)
                            .size(width = 18.dp, height = 28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 26.dp, height = 38.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Brush.verticalGradient(listOf(accent, Color(0xFF1F222A))))
                            .border(0.8.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(5.dp)),
                    )
                }
            }

            NowPlayingArtworkStyle.CHARACTER -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(0.76f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFF8C32), Color(0xFFFF6A00)))),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.character_backpack),
                            contentDescription = "Vibe Companion",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            NowPlayingArtworkStyle.RETRO_DECK -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        listOf(8, 16, 24, 30, 22, 14, 18).forEachIndexed { idx, h ->
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(h.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (idx < 4) Color(0xFFE56414) else Color(0xFF0E7B7A)),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFB5A58E))
                            .border(0.7.dp, Color(0xFF2B2825), RoundedCornerShape(3.dp)),
                    )
                }
            }

            NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFE65319)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF151515))
                            .padding(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFFE7E2D8)),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color(0xFF2B2825)),
                    )
                }
            }

            NowPlayingArtworkStyle.CLEAR_CHROME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF181C22))
                            .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                            .padding(4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFFF3F4F6)),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(accent))
                            Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(accent))
                        }
                    }
                }
            }

            NowPlayingArtworkStyle.TURNTABLE -> {
                // Half-cropped vinyl platter + silver tonearm + side vertical dock + mini wave bar
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val center = Offset(w * 0.06f, h * 0.42f)
                    val radius = h * 0.38f

                    // Vinyl body
                    drawCircle(
                        color = Color(0xFF1B1D21),
                        radius = radius,
                        center = center,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = radius - 0.8f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.12f),
                        radius = radius * 0.78f,
                        center = center,
                        style = Stroke(width = 0.7.dp.toPx()),
                    )
                    // Center album label
                    drawCircle(
                        brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), Color(0xFFE8E2D8))),
                        radius = radius * 0.44f,
                        center = center,
                    )
                    // Spindle dot
                    drawCircle(
                        color = Color(0xFF0A0B0D),
                        radius = 2.dp.toPx(),
                        center = center,
                    )

                    // Silver tonearm pivoting onto vinyl
                    val pivot = Offset(w * 0.80f, h * 0.18f)
                    val tip = Offset(w * 0.48f, h * 0.50f)
                    drawLine(
                        color = Color(0xFFE5E8EE),
                        start = pivot,
                        end = tip,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(
                        color = Color(0xFFD5DAE2),
                        radius = 4.dp.toPx(),
                        center = pivot,
                    )

                    // Right-side mini vertical dock dots + accent squircle play button
                    val dockX = w * 0.84f
                    drawCircle(color = Color.White.copy(alpha = 0.40f), radius = 2.dp.toPx(), center = Offset(dockX, h * 0.42f))
                    drawCircle(color = Color.White.copy(alpha = 0.40f), radius = 2.dp.toPx(), center = Offset(dockX, h * 0.51f))
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(dockX - 3.5.dp.toPx(), h * 0.57f),
                        size = Size(7.dp.toPx(), 7.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                    drawCircle(color = Color.White.copy(alpha = 0.40f), radius = 2.dp.toPx(), center = Offset(dockX, h * 0.72f))

                    // Bottom tiny sine progress wave
                    val yBase = h * 0.86f
                    val path = Path().apply {
                        moveTo(w * 0.12f, yBase)
                        quadraticTo(w * 0.25f, yBase - 3.dp.toPx(), w * 0.38f, yBase)
                        quadraticTo(w * 0.50f, yBase + 3.dp.toPx(), w * 0.62f, yBase)
                    }
                    drawPath(
                        path = path,
                        color = accent,
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.22f),
                        start = Offset(w * 0.62f, yBase),
                        end = Offset(w * 0.88f, yBase),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}