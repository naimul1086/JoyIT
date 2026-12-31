package com.example.joyit.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Visibility
import com.example.joyit.core.designsystem.components.GlassDialog
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyFontPreset
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.core.designsystem.theme.joyTypography
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.data.local.LibraryOrganizationStore
import com.example.joyit.data.local.PlayerControlsStore
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.feature.settings.about.AboutCard
import com.example.joyit.feature.settings.about.AboutHubPage
import com.example.joyit.feature.settings.about.CreatorPage
import com.example.joyit.feature.settings.about.PlayerInfoPage
import com.example.joyit.feature.settings.about.SettingsSubPage
import com.example.joyit.feature.settings.about.TeamInfoPage
import com.example.joyit.feature.stats.ListeningStatsScreen
import com.example.joyit.feature.stats.ListeningStatsUiState
import com.example.joyit.feature.stats.ListeningStatsViewModel
import com.example.joyit.feature.widget.JoyMusicWidgetUpdater

private val themeLabels = listOf("Light", "Dark", "System")

private enum class SettingsPage {
    Home,
    Stats,
    Appearance,
    AppearanceColors,
    AppearanceFonts,
    PlayerControls,
    Library,
    Notifications,
    About,
    PlayerInfo,
    TeamInfo,
    Creator,
}

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    uiStyle: JoyUiStyle,
    onUiStyleChange: (JoyUiStyle) -> Unit,
    fontPreset: JoyFontPreset,
    onFontPresetChange: (JoyFontPreset) -> Unit,
    nowPlayingStyle: NowPlayingArtworkStyle,
    onNowPlayingStyleChange: (NowPlayingArtworkStyle) -> Unit,
    lightThemePreset: JoyColorPreset,
    onLightThemePresetChange: (JoyColorPreset) -> Unit,
    darkThemePreset: JoyColorPreset,
    onDarkThemePresetChange: (JoyColorPreset) -> Unit,
    lightAccentPreset: JoyColorPreset?,
    onLightAccentPresetChange: (JoyColorPreset?) -> Unit,
    darkAccentPreset: JoyColorPreset?,
    onDarkAccentPresetChange: (JoyColorPreset?) -> Unit,
    onResetThemeColors: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    statsViewModel: ListeningStatsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    remember(context) { PlayerControlsStore.ensureLoaded(context) }
    val playerControlsPrefs by PlayerControlsStore.prefs.collectAsStateWithLifecycle()
    val stats by statsViewModel.uiState.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(SettingsPage.Home) }
    BackHandler(enabled = page != SettingsPage.Home) {
        page = when (page) {
            SettingsPage.AppearanceColors,
            SettingsPage.AppearanceFonts -> SettingsPage.Appearance
            SettingsPage.PlayerInfo,
            SettingsPage.TeamInfo,
            SettingsPage.Creator -> SettingsPage.About
            else -> SettingsPage.Home
        }
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
        label = "settingsPage",
    ) { current ->
        when (current) {
            SettingsPage.Home -> SettingsHome(
                contentPadding = contentPadding,
                stats = stats,
                themeMode = themeMode,
                uiStyle = uiStyle,
                fontPreset = fontPreset,
                nowPlayingStyle = nowPlayingStyle,
                seekBarStyleTitle = playerControlsPrefs.seekBarStyle.title,
                onOpen = { page = it },
                onOpenRecycleBin = onOpenRecycleBin,
            )
            SettingsPage.Stats -> ListeningStatsScreen(
                contentPadding = contentPadding,
                onBack = { page = SettingsPage.Home },
                viewModel = statsViewModel,
            )
            SettingsPage.PlayerControls -> PlayerControlsPage(
                contentPadding = contentPadding,
                prefs = playerControlsPrefs,
                onSeekBarStyleChange = { PlayerControlsStore.setSeekBarStyle(context, it) },
                onShowShuffleChange = { PlayerControlsStore.setShowShuffle(context, it) },
                onShowRepeatChange = { PlayerControlsStore.setShowRepeat(context, it) },
                onShowFavoriteChange = { PlayerControlsStore.setShowFavorite(context, it) },
                onShowVolumeSliderChange = { PlayerControlsStore.setShowVolumeSlider(context, it) },
                onShowLyricsLineChange = { PlayerControlsStore.setShowLyricsLine(context, it) },
                onSeekSkipSecondsChange = { PlayerControlsStore.setSeekSkipSeconds(context, it) },
                onDynamicWidgetColorChange = {
                    PlayerControlsStore.setDynamicWidgetColor(context, it)
                    JoyMusicWidgetUpdater.refreshAllAsync(context)
                },
                onGaplessEnabledChange = { PlayerControlsStore.setGaplessEnabled(context, it) },
                onCrossfadeSecondsChange = { PlayerControlsStore.setCrossfadeSeconds(context, it) },
                onBack = { page = SettingsPage.Home },
            )
            SettingsPage.Appearance -> AppearanceHubPage(
                contentPadding = contentPadding,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                uiStyle = uiStyle,
                onUiStyleChange = onUiStyleChange,
                fontPreset = fontPreset,
                nowPlayingStyle = nowPlayingStyle,
                onNowPlayingStyleChange = onNowPlayingStyleChange,
                lightThemePreset = lightThemePreset,
                darkThemePreset = darkThemePreset,
                onOpen = { page = it },
                onBack = { page = SettingsPage.Home },
            )
            SettingsPage.AppearanceColors -> AppearanceColorsPage(
                contentPadding = contentPadding,
                uiStyle = uiStyle,
                themeMode = themeMode,
                lightThemePreset = lightThemePreset,
                onLightThemePresetChange = onLightThemePresetChange,
                darkThemePreset = darkThemePreset,
                onDarkThemePresetChange = onDarkThemePresetChange,
                lightAccentPreset = lightAccentPreset,
                onLightAccentPresetChange = onLightAccentPresetChange,
                darkAccentPreset = darkAccentPreset,
                onDarkAccentPresetChange = onDarkAccentPresetChange,
                onResetThemeColors = onResetThemeColors,
                onBack = { page = SettingsPage.Appearance },
            )
            SettingsPage.AppearanceFonts -> AppearanceFontsPage(
                contentPadding = contentPadding,
                uiStyle = uiStyle,
                fontPreset = fontPreset,
                onFontPresetChange = onFontPresetChange,
                onBack = { page = SettingsPage.Appearance },
            )
            SettingsPage.Library -> LibraryPage(
                contentPadding = contentPadding,
                viewModel = viewModel,
                onBack = { page = SettingsPage.Home },
            )
            SettingsPage.Notifications -> NotificationsPage(
                contentPadding = contentPadding,
                onBack = { page = SettingsPage.Home },
            )
            SettingsPage.About -> AboutHubPage(
                onBack = { page = SettingsPage.Home },
                contentPadding = contentPadding,
                onPlayerInfo = { page = SettingsPage.PlayerInfo },
                onTeamInfo = { page = SettingsPage.TeamInfo },
                onCreator = { page = SettingsPage.Creator },
            )
            SettingsPage.PlayerInfo -> PlayerInfoPage(
                onBack = { page = SettingsPage.About },
                contentPadding = contentPadding,
            )
            SettingsPage.TeamInfo -> TeamInfoPage(
                onBack = { page = SettingsPage.About },
                contentPadding = contentPadding,
                onCreator = { page = SettingsPage.Creator },
            )
            SettingsPage.Creator -> CreatorPage(
                onBack = { page = SettingsPage.About },
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun SettingsHome(
    contentPadding: PaddingValues,
    stats: ListeningStatsUiState,
    themeMode: ThemeMode,
    uiStyle: JoyUiStyle,
    fontPreset: JoyFontPreset,
    nowPlayingStyle: NowPlayingArtworkStyle,
    seekBarStyleTitle: String,
    onOpen: (SettingsPage) -> Unit,
    onOpenRecycleBin: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val themeName = themeLabels[ThemeMode.entries.indexOf(themeMode)]
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = contentPadding.calculateTopPadding())
            .padding(horizontal = JoyDimensions.ScreenHorizontal, vertical = JoyDimensions.SpaceStandard)
            .padding(bottom = contentPadding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(if (isNeumorph || isNothing) 14.dp else 16.dp),
    ) {
        SettingsVisualHeader(title = "SETTINGS")
        ListeningStatsPreviewCard(
            stats = stats,
            onClick = { onOpen(SettingsPage.Stats) },
        )

        SectionLabel("Personalization")
        SettingsCard {
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = "Appearance",
                subtitle = "${uiStyle.title} • $themeName • ${nowPlayingStyle.title} • ${fontPreset.title}",
                onClick = { onOpen(SettingsPage.Appearance) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = "Player Controls",
                subtitle = "Shuffle, loop, favorite, volume slider & seekbar style",
                trailing = seekBarStyleTitle,
                onClick = { onOpen(SettingsPage.PlayerControls) },
            )
        }

        SectionLabel("Library & Playback")
        SettingsCard {
            SettingsRow(
                icon = Icons.Rounded.VideoLibrary,
                title = "Library",
                subtitle = "Sorting and layout of videos and folders",
                onClick = { onOpen(SettingsPage.Library) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = "Notifications & Playback",
                subtitle = "Media controls, lock screen & background playback",
                onClick = { onOpen(SettingsPage.Notifications) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.Delete,
                title = "Recycle bin",
                subtitle = "Restore or permanently erase deleted items",
                onClick = onOpenRecycleBin,
            )
        }

        AboutCard(onClick = { onOpen(SettingsPage.About) })
    }
}

@Composable
private fun ListeningStatsPreviewCard(
    stats: ListeningStatsUiState,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isLight = colors.isLight
    val accent = if (isLight) colors.accentStart else colors.accentEnd
    SettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassClickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (isLight) 0.14f else 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.42f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isNothing) "JOYIT // WRAPPED" else "JoyIT Wrapped",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stats.latestPlayedTitle?.takeIf { it.isNotBlank() }
                                ?.let { "Last: $it" }
                                ?: "Top tracks, artists & listening time",
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open stats",
                    tint = colors.textTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WrappedMetricCell(
                    label = "Plays",
                    value = stats.totalPlays.toString(),
                    accent = accent,
                    modifier = Modifier.weight(1f),
                )
                WrappedMetricCell(
                    label = "Minutes",
                    value = stats.estimatedMinutes.toString(),
                    accent = accent,
                    modifier = Modifier.weight(1f),
                )
                WrappedMetricCell(
                    label = "Favorites",
                    value = stats.favoritesCount.toString(),
                    accent = accent,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun WrappedMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val tileShape = RoundedCornerShape(12.dp)
    val tileBg = if (colors.isNothing) {
        colors.backgroundTertiary.copy(alpha = 0.72f)
    } else {
        accent.copy(alpha = if (colors.isLight) 0.08f else 0.11f)
    }
    Column(
        modifier = modifier
            .clip(tileShape)
            .background(tileBg)
            .border(
                width = 0.75.dp,
                color = if (colors.isNothing) colors.nothingBorder else accent.copy(alpha = 0.22f),
                shape = tileShape,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = JoyTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            color = accent,
            maxLines = 1,
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(fontSize = 10.5.sp),
            color = colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun AppearanceHubPage(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    uiStyle: JoyUiStyle,
    onUiStyleChange: (JoyUiStyle) -> Unit,
    fontPreset: JoyFontPreset,
    nowPlayingStyle: NowPlayingArtworkStyle,
    onNowPlayingStyleChange: (NowPlayingArtworkStyle) -> Unit,
    lightThemePreset: JoyColorPreset,
    darkThemePreset: JoyColorPreset,
    onOpen: (SettingsPage) -> Unit,
    onBack: () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val activePaletteLabel = if (effectiveDark) darkThemePreset.title else lightThemePreset.title

    SettingsSubPage(title = "Appearance", onBack = onBack, contentPadding = contentPadding) {
        QuickSurfaceAndThemeSection(
            uiStyle = uiStyle,
            themeMode = themeMode,
            onUiStyleChange = onUiStyleChange,
            onThemeModeChange = onThemeModeChange,
        )

        NowPlayingCarouselSection(
            selectedStyle = nowPlayingStyle,
            onSelect = onNowPlayingStyleChange,
        )

        SectionLabel("Colors & Typography")
        SettingsCard {
            SettingsRow(
                icon = Icons.Rounded.ColorLens,
                title = "Colors & Accents",
                subtitle = "Surface & accent · Active: $activePaletteLabel",
                trailing = "${JoyColorPreset.entries.size} Presets",
                onClick = { onOpen(SettingsPage.AppearanceColors) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.TextFields,
                title = "Fonts",
                subtitle = "Typography across menus, players & lists",
                trailing = fontPreset.title,
                onClick = { onOpen(SettingsPage.AppearanceFonts) },
            )
        }
    }
}

@Composable
private fun AppearanceColorsPage(
    contentPadding: PaddingValues,
    uiStyle: JoyUiStyle,
    themeMode: ThemeMode,
    lightThemePreset: JoyColorPreset,
    onLightThemePresetChange: (JoyColorPreset) -> Unit,
    darkThemePreset: JoyColorPreset,
    onDarkThemePresetChange: (JoyColorPreset) -> Unit,
    lightAccentPreset: JoyColorPreset?,
    onLightAccentPresetChange: (JoyColorPreset?) -> Unit,
    darkAccentPreset: JoyColorPreset?,
    onDarkAccentPresetChange: (JoyColorPreset?) -> Unit,
    onResetThemeColors: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = JoyTheme.colors
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val initialColorTab = if (effectiveDark) 1 else 0
    var colorTab by rememberSaveable(effectiveDark) { mutableIntStateOf(initialColorTab) }
    val previewingDark = colorTab == 1
    val selectedSurface = if (previewingDark) darkThemePreset else lightThemePreset
    val selectedAccent = if (previewingDark) darkAccentPreset else lightAccentPreset

    SettingsSubPage(title = "Colors & Accents", onBack = onBack, contentPadding = contentPadding) {
        if (uiStyle == JoyUiStyle.NOTHING) {
            SectionLabel("Nothing Signature Palette")
            SettingsCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Nothing Red Accent & Monochrome Surface",
                        style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Nothing UI pairs pure light/obsidian surfaces with Nothing Red (#D71921). You can customize accents anytime below or switch back to Neumorph / Liquid Glass to restore your previous colors.",
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        SectionLabel("Customize mode")
        GlassSegmentedControl(
            options = listOf("Light Mode", "Dark Mode"),
            selectedIndex = colorTab,
            onSelect = { colorTab = it },
        )

        SectionLabel(if (previewingDark) "Dark Background Surface" else "Light Background Surface")
        SettingsCard {
            SurfaceThemePicker(
                title = if (previewingDark) "Dark Surface" else "Light Surface",
                selected = selectedSurface,
                isLightPreview = !previewingDark,
                onSelect = { preset ->
                    if (previewingDark) onDarkThemePresetChange(preset)
                    else onLightThemePresetChange(preset)
                },
            )
        }

        SectionLabel(if (previewingDark) "Dark Button & Accent Color" else "Light Button & Accent Color")
        SettingsCard {
            AccentColorPicker(
                title = if (previewingDark) "Dark Accent" else "Light Accent",
                surfacePreset = selectedSurface,
                selectedAccent = selectedAccent,
                isLightPreview = !previewingDark,
                onSelect = { preset ->
                    if (previewingDark) onDarkAccentPresetChange(preset)
                    else onLightAccentPresetChange(preset)
                },
            )
        }

        GlassButton(
            text = "Reset Default Colors",
            icon = Icons.Rounded.Palette,
            onClick = onResetThemeColors,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppearanceFontsPage(
    contentPadding: PaddingValues,
    uiStyle: JoyUiStyle,
    fontPreset: JoyFontPreset,
    onFontPresetChange: (JoyFontPreset) -> Unit,
    onBack: () -> Unit,
) {
    val colors = JoyTheme.colors
    val defaultFont = if (uiStyle == JoyUiStyle.NOTHING) JoyFontPreset.DOTO else JoyFontPreset.SYSTEM
    val previewTypo = remember(fontPreset) { joyTypography(fontPreset) }

    SettingsSubPage(title = "Fonts", onBack = onBack, contentPadding = contentPadding) {
        SectionLabel("Live Preview")
        SettingsCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = fontPreset.title,
                    style = previewTypo.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "The quick brown fox jumps over the lazy dog • 01:24 / 04:18",
                    style = previewTypo.bodyMedium,
                    color = colors.textSecondary,
                )
            }
        }

        if (fontPreset != defaultFont) {
            GlassButton(
                text = "Reset Default Font (${defaultFont.title})",
                icon = Icons.Rounded.TextFields,
                onClick = { onFontPresetChange(defaultFont) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionLabel("Choose App Font (${JoyFontPreset.entries.size} styles)")
        SettingsCard {
            JoyFontPreset.entries.forEachIndexed { index, preset ->
                if (index > 0) SettingsDivider(startInset = 68.dp)
                FontChoiceRow(
                    preset = preset,
                    selected = fontPreset == preset,
                    onClick = { onFontPresetChange(preset) },
                )
            }
        }
    }
}

private fun sortLabel(sort: VideoSort): String = when (sort) {
    VideoSort.NAME -> "Name"
    VideoSort.DATE_ADDED -> "Date added"
    VideoSort.DURATION -> "Duration"
    VideoSort.SIZE -> "Size"
}

@Composable
private fun LibraryPage(
    contentPadding: PaddingValues,
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    remember(context) { LibraryOrganizationStore.ensureLoaded(context) }
    val orgState by LibraryOrganizationStore.state.collectAsStateWithLifecycle()
    val library by viewModel.libraryPrefs.collectAsStateWithLifecycle()
    val albums by viewModel.albumPrefs.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val folders = tab == 1
    val sort: VideoSort? = if (folders) albums?.sort else library?.sort
    val ascending: Boolean? = if (folders) albums?.ascending else library?.ascending
    val grid: Boolean? = if (folders) albums?.grid else library?.grid

    SettingsSubPage(title = "Library", onBack = onBack, contentPadding = contentPadding) {
        Box(modifier = Modifier.fillMaxWidth()) {
            GlassSegmentedControl(
                options = listOf("Videos", "Folders"),
                selectedIndex = tab,
                onSelect = { tab = it },
            )
        }
        Text(
            text = if (folders) {
                "How the folder list on the Albums tab is arranged."
            } else {
                "How the video list on Home is arranged."
            },
            style = JoyTheme.typography.bodySmall,
            color = JoyTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        if (sort != null && ascending != null && grid != null) {
            SectionLabel("Sort by")
            SettingsCard {
                VideoSort.entries.forEachIndexed { index, option ->
                    if (index > 0) SettingsDivider(startInset = 16.dp)
                    ChoiceRow(
                        title = sortLabel(option),
                        subtitle = null,
                        selected = sort == option,
                        onClick = { viewModel.setSort(folders, option) },
                    )
                }
            }
            SectionLabel("Order")
            SettingsCard {
                ChoiceRow(
                    title = "Ascending",
                    subtitle = null,
                    selected = ascending,
                    onClick = { viewModel.setAscending(folders, true) },
                )
                SettingsDivider(startInset = 16.dp)
                ChoiceRow(
                    title = "Descending",
                    subtitle = null,
                    selected = !ascending,
                    onClick = { viewModel.setAscending(folders, false) },
                )
            }
            SectionLabel("View")
            SettingsCard {
                ChoiceRow(
                    title = "Grid",
                    subtitle = "Two-column cards",
                    selected = grid,
                    onClick = { viewModel.setGrid(folders, true) },
                )
                SettingsDivider(startInset = 16.dp)
                ChoiceRow(
                    title = "List",
                    subtitle = "Single-column rows",
                    selected = !grid,
                    onClick = { viewModel.setGrid(folders, false) },
                )
            }
        }

        SectionLabel("Organization & Filtering")
        SettingsCard {
            SettingsToggleItem(
                icon = Icons.Rounded.Timer,
                title = "Hide short audio (<30s)",
                subtitle = "Filter out ringtones, clips & voice notes under 30 seconds",
                checked = orgState.hideShortAudio,
                onCheckedChange = { LibraryOrganizationStore.setHideShortAudio(context, it) },
            )
            SettingsDivider(startInset = 68.dp)
            var showHiddenFoldersDialog by remember { mutableStateOf(false) }
            val hiddenFolders = remember(orgState.excludedFolders) {
                orgState.excludedFolders.sortedBy { it.lowercase() }
            }
            SettingsRow(
                icon = Icons.Rounded.VisibilityOff,
                title = "Hidden folders",
                subtitle = if (hiddenFolders.isEmpty()) {
                    "No folders are hidden right now"
                } else {
                    "Tap to manage ${hiddenFolders.size} hidden folders"
                },
                trailing = if (hiddenFolders.isEmpty()) "None" else "Manage (${hiddenFolders.size})",
                onClick = { if (hiddenFolders.isNotEmpty()) showHiddenFoldersDialog = true },
            )
            GlassDialog(
                visible = showHiddenFoldersDialog && hiddenFolders.isNotEmpty(),
                title = "Hidden folders",
                message = "Unhide individual folders or restore all of them at once.",
                confirmText = "Unhide all",
                onConfirm = {
                    LibraryOrganizationStore.clearExcludedFolders(context)
                    showHiddenFoldersDialog = false
                },
                dismissText = "Done",
                onDismiss = { showHiddenFoldersDialog = false },
                content = {
                    val colors = JoyTheme.colors
                    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        hiddenFolders.forEach { folderName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            colors.isNothing -> colors.nothingSurfaceElevated
                                            colors.isNeumorph -> colors.neuSurface
                                            else -> colors.glassPrimary
                                        },
                                    )
                                    .border(
                                        width = if (colors.isNothing) 1.dp else 0.75.dp,
                                        color = if (colors.isNothing) colors.nothingBorder else colors.dividerPrimary,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = folderName,
                                    style = JoyTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(JoyTheme.shapes.pill)
                                        .background(accent.copy(alpha = if (colors.isLight) 0.14f else 0.20f))
                                        .border(0.8.dp, accent.copy(alpha = 0.55f), JoyTheme.shapes.pill)
                                        .glassClickable {
                                            val wasLast = hiddenFolders.size <= 1
                                            LibraryOrganizationStore.toggleExcludeFolder(context, folderName)
                                            if (wasLast) showHiddenFoldersDialog = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Unhide",
                                        style = JoyTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                        color = accent,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun NotificationsPage(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationPermissionGranted = remember(refreshTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }
    val notificationsEnabled = remember(refreshTick, notificationPermissionGranted) {
        NotificationManagerCompat.from(context).areNotificationsEnabled() && notificationPermissionGranted
    }
    val batteryUnrestricted = remember(refreshTick) {
        val pm = context.getSystemService(PowerManager::class.java)
        pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshTick++
    }

    SettingsSubPage(
        title = "Notifications & Playback",
        onBack = onBack,
        contentPadding = contentPadding,
    ) {
        SectionLabel("Playback status")
        SettingsCard {
            ReadinessRow(
                icon = Icons.Rounded.Notifications,
                title = "Media notification & Lock screen",
                detail = if (notificationsEnabled) {
                    "Ready for system media notification, lock screen controls, and player switcher."
                } else {
                    "Notifications are off. Enable them so media notification and lock screen controls appear."
                },
                ready = notificationsEnabled,
                readyLabel = if (notificationsEnabled) "Ready" else "Action needed",
            )
            SettingsDivider()
            ReadinessRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Background playback",
                detail = if (batteryUnrestricted) {
                    "Unrestricted background run is active so playback stays alive with the screen off."
                } else {
                    "Battery optimization is active. Set JoyIT to Unrestricted so playback keeps running in the background."
                },
                ready = batteryUnrestricted,
                readyLabel = if (batteryUnrestricted) "Unrestricted" else "Optimized",
            )
            SettingsDivider()
            ReadinessRow(
                icon = Icons.Rounded.RadioButtonChecked,
                title = "System media session & Audio Mode",
                detail = "Both audio tracks and videos switched to Audio Mode register under Music MediaSession.",
                ready = true,
                readyLabel = "Active",
            )
        }

        SectionLabel("Device setup")
        SettingsCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Allow notifications for JoyIT and set Battery usage to Unrestricted / No restrictions " +
                            "so media controls stay visible and playback continues smoothly with the screen off.",
                    style = JoyTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                if (!notificationPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    GlassButton(
                        text = "Allow notifications",
                        icon = Icons.Rounded.Notifications,
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("allow_notifications_button"),
                    )
                }
                GlassButton(
                    text = "Open notification settings",
                    icon = Icons.Rounded.Tune,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notification_settings_button"),
                )
                GlassButton(
                    text = "Battery & background settings",
                    icon = Icons.Rounded.BatteryChargingFull,
                    onClick = {
                        val openedBattery = runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                            )
                            true
                        }.getOrDefault(false)
                        if (!openedBattery) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    },
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("battery_settings_button"),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tip: You can also export videos or Audio Mode mixes as standard .mp3 files " +
                            "so your phone's built-in MP3 player indexes them automatically in Music/JoyIT/Audios.",
                    style = JoyTheme.typography.bodySmall,
                    color = accent,
                )
            }
        }
    }
}

@Composable
private fun ReadinessRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    detail: String,
    ready: Boolean,
    readyLabel: String,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val statusColor = if (ready) accent else colors.textSecondary
    val iconShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val boxModifier = when {
            isNothing -> Modifier
                .size(40.dp)
                .clip(iconShape)
                .background(colors.nothingSurface)
                .border(1.dp, colors.nothingBorder, iconShape)
            colors.isNeumorph -> Modifier
                .size(40.dp)
                .neumorphicShadow(
                    shape = iconShape,
                    surfaceColor = colors.neuSurface,
                    elevation = 4.dp,
                    offset = 2.5.dp,
                    cornerRadius = 12.dp,
                )
                .clip(iconShape)
                .background(colors.neuSurface)
            else -> Modifier
                .size(40.dp)
                .clip(iconShape)
                .background(statusColor.copy(alpha = 0.14f))
        }
        Box(
            modifier = boxModifier,
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = readyLabel,
                    style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = statusColor,
                )
            }
            Text(
                text = detail,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}