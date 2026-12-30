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
import com.example.joyit.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewCarousel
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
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
import com.example.joyit.data.local.PlayerControlsStore
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.feature.settings.about.AboutCard
import com.example.joyit.feature.settings.about.AboutHubPage
import com.example.joyit.feature.settings.about.CreatorPage
import com.example.joyit.feature.settings.about.PlayerInfoPage
import com.example.joyit.feature.settings.about.SettingsSubPage
import com.example.joyit.feature.settings.about.TeamInfoPage

private val themeLabels = listOf("Light", "Dark", "System")

private enum class SettingsPage {
    Home,
    Appearance,
    AppearanceStyle,
    AppearanceThemeMode,
    AppearanceColors,
    AppearanceFonts,
    AppearanceNowPlaying,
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
) {
    val context = LocalContext.current
    remember(context) { PlayerControlsStore.ensureLoaded(context) }
    val playerControlsPrefs by PlayerControlsStore.prefs.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(SettingsPage.Home) }

    BackHandler(enabled = page != SettingsPage.Home) {
        page = when (page) {
            SettingsPage.AppearanceStyle,
            SettingsPage.AppearanceThemeMode,
            SettingsPage.AppearanceColors,
            SettingsPage.AppearanceFonts,
            SettingsPage.AppearanceNowPlaying -> SettingsPage.Appearance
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
                themeMode = themeMode,
                uiStyle = uiStyle,
                fontPreset = fontPreset,
                nowPlayingStyle = nowPlayingStyle,
                seekBarStyleTitle = playerControlsPrefs.seekBarStyle.title,
                onOpen = { page = it },
                onOpenRecycleBin = onOpenRecycleBin,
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
                onDynamicWidgetColorChange = { PlayerControlsStore.setDynamicWidgetColor(context, it) },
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
                dynamicWidgetColor = playerControlsPrefs.dynamicWidgetColor,
                onDynamicWidgetColorChange = { PlayerControlsStore.setDynamicWidgetColor(context, it) },
                lightThemePreset = lightThemePreset,
                darkThemePreset = darkThemePreset,
                onOpen = { page = it },
                onBack = { page = SettingsPage.Home },
            )

            SettingsPage.AppearanceStyle -> AppearanceStylePage(
                contentPadding = contentPadding,
                uiStyle = uiStyle,
                onUiStyleChange = onUiStyleChange,
                onBack = { page = SettingsPage.Appearance },
            )

            SettingsPage.AppearanceThemeMode -> AppearanceThemeModePage(
                contentPadding = contentPadding,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onBack = { page = SettingsPage.Appearance },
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

            SettingsPage.AppearanceNowPlaying -> AppearanceNowPlayingPage(
                contentPadding = contentPadding,
                nowPlayingStyle = nowPlayingStyle,
                onNowPlayingStyleChange = onNowPlayingStyleChange,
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
private fun AppearanceHubPage(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    uiStyle: JoyUiStyle,
    onUiStyleChange: (JoyUiStyle) -> Unit,
    fontPreset: JoyFontPreset,
    nowPlayingStyle: NowPlayingArtworkStyle,
    onNowPlayingStyleChange: (NowPlayingArtworkStyle) -> Unit,
    dynamicWidgetColor: Boolean,
    onDynamicWidgetColorChange: (Boolean) -> Unit,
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
    val themeName = themeLabels[ThemeMode.entries.indexOf(themeMode)]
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

        DynamicWidgetToggleRow(
            enabled = dynamicWidgetColor,
            onToggle = onDynamicWidgetColorChange,
        )

        SectionLabel("More Options")
        SettingsCard {
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = "UI Style",
                subtitle = uiStyle.subtitle,
                trailing = uiStyle.title,
                onClick = { onOpen(SettingsPage.AppearanceStyle) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.DarkMode,
                title = "Theme Mode",
                subtitle = "Light, Dark or follow system",
                trailing = themeName,
                onClick = { onOpen(SettingsPage.AppearanceThemeMode) },
            )
            SettingsDivider()
            SettingsRow(
                icon = Icons.Rounded.ViewCarousel,
                title = "Now Playing Layout",
                subtitle = nowPlayingStyle.subtitle,
                trailing = nowPlayingStyle.title,
                onClick = { onOpen(SettingsPage.AppearanceNowPlaying) },
            )
            SettingsDivider()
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
private fun AppearanceStylePage(
    contentPadding: PaddingValues,
    uiStyle: JoyUiStyle,
    onUiStyleChange: (JoyUiStyle) -> Unit,
    onBack: () -> Unit,
) {
    SettingsSubPage(title = "UI Style", onBack = onBack, contentPadding = contentPadding) {
        SectionLabel("Select visual language")
        SettingsCard {
            JoyUiStyle.entries.forEachIndexed { index, style ->
                if (index > 0) SettingsDivider(startInset = 16.dp)
                ChoiceRow(
                    title = style.title,
                    subtitle = style.subtitle,
                    selected = uiStyle == style,
                    onClick = { onUiStyleChange(style) },
                )
            }
        }
        Text(
            text = "Each style uses its own default palette & font (Liquid Glass: Purple, Neumorph: Coral Orange, Nothing: Red & Doto) and remembers any custom colors or fonts you choose.",
            style = JoyTheme.typography.bodySmall,
            color = JoyTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun AppearanceThemeModePage(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBack: () -> Unit,
) {
    val descriptions = listOf(
        "Bright surfaces and crisp high-contrast ink",
        "Deep obsidian surfaces for comfortable night viewing",
        "Automatically match Android system dark mode",
    )
    SettingsSubPage(title = "Theme Mode", onBack = onBack, contentPadding = contentPadding) {
        SectionLabel("Brightness preference")
        SettingsCard {
            ThemeMode.entries.forEachIndexed { index, mode ->
                if (index > 0) SettingsDivider(startInset = 16.dp)
                ChoiceRow(
                    title = themeLabels[index],
                    subtitle = descriptions[index],
                    selected = themeMode == mode,
                    onClick = { onThemeModeChange(mode) },
                )
            }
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

@Composable
private fun AppearanceNowPlayingPage(
    contentPadding: PaddingValues,
    nowPlayingStyle: NowPlayingArtworkStyle,
    onNowPlayingStyleChange: (NowPlayingArtworkStyle) -> Unit,
    onBack: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val selectedInk = if (accent.luminance() > 0.65f) Color(0xFF14161D) else Color.White

    SettingsSubPage(title = "Now Playing Layout", onBack = onBack, contentPadding = contentPadding) {
        SectionLabel("Choose artwork & queue view")

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NowPlayingArtworkStyle.entries.forEach { style ->
                val selected = nowPlayingStyle == style
                val cardShape = RoundedCornerShape(22.dp)
                val cardModifier = when {
                    isNothing -> Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(colors.nothingSurface)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else colors.nothingBorder,
                            shape = cardShape,
                        )
                    isNeumorph -> Modifier
                        .fillMaxWidth()
                        .neumorphicShadow(
                            shape = cardShape,
                            surfaceColor = colors.neuSurface,
                            elevation = if (selected) 10.dp else 7.dp,
                            offset = 5.dp,
                            cornerRadius = 22.dp,
                        )
                        .clip(cardShape)
                        .background(colors.neuSurface)
                        .then(
                            if (selected) Modifier.border(1.3.dp, accent.copy(alpha = 0.72f), cardShape)
                            else Modifier,
                        )
                    else -> Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            if (selected) accent.copy(alpha = 0.14f) else colors.glassPrimary,
                        )
                        .border(
                            width = if (selected) 1.3.dp else 0.8.dp,
                            color = if (selected) accent.copy(alpha = 0.78f) else colors.glassBorder,
                            shape = cardShape,
                        )
                }

                Row(
                    modifier = cardModifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { onNowPlayingStyleChange(style) },
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    NowPlayingLayoutPreview(style = style, accent = accent)

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = style.title,
                            style = JoyTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = style.subtitle,
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }

                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .then(
                                    if (!isNothing) {
                                        Modifier.accentGlowShadow(
                                            glowColor = colors.accentGlow,
                                            offsetY = 2.dp,
                                            blur = 8.dp,
                                            isCircle = true,
                                        )
                                    } else Modifier,
                                )
                                .clip(CircleShape)
                                .then(
                                    if (isNothing) Modifier.background(accent)
                                    else Modifier.background(Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd)))
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = selectedInk,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.dp,
                                    color = if (isNothing) colors.nothingBorder else colors.dividerPrimary,
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }

        Text(
            text = "Changes apply immediately to the Now Playing screen. You can also switch layouts anytime from the player top bar.",
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
    }
}

@Composable
private fun NowPlayingLayoutPreview(
    style: NowPlayingArtworkStyle,
    accent: Color,
) {
    val colors = JoyTheme.colors
    val frameBg = if (colors.isLight) Color(0xFF171922) else Color(0xFF0E1016)
    val cardFill = Color.White.copy(alpha = 0.14f)
    val mutedInk = Color.White.copy(alpha = 0.32f)

    Box(
        modifier = Modifier
            .size(width = 74.dp, height = 94.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.34f), frameBg),
                ),
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
            .padding(7.dp),
    ) {
        when (style) {
            NowPlayingArtworkStyle.CLASSIC -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(cardFill)
                            .border(2.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.8f)),
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.8f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(3) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(if (i == 1) 12.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(if (i == 1) accent else mutedInk),
                                )
                            }
                        }
                    }
                }
            }

            NowPlayingArtworkStyle.COVER_FLOW -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(end = 18.dp)
                                .size(width = 24.dp, height = 34.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp)),
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 18.dp)
                                .size(width = 24.dp, height = 34.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(5.dp)),
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 32.dp, height = 46.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Brush.verticalGradient(listOf(accent, Color(0xFF232631))))
                                .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(6.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(12.dp)
                                    .background(Color.Black.copy(alpha = 0.55f)),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                    )
                }
            }

            NowPlayingArtworkStyle.CHARACTER -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.76f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFFF8C32), Color(0xFFFF6A00)),
                                ),
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f), Color(0xFFFF9238))),
                                RoundedCornerShape(10.dp),
                            ),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.character_backpack),
                            contentDescription = "Vibe Companion preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            listOf(5, 9, 13, 8, 11, 6).forEach { h ->
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(h.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.9f)),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF6A00)),
                    )
                }
            }

            NowPlayingArtworkStyle.RETRO_DECK -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF171819))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 3.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        listOf(10, 18, 28, 36, 26, 16, 22).forEachIndexed { idx, h ->
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(h.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (idx < 4) Color(0xFFE56414) else Color(0xFF0E7B7A)),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFB5A58E))
                            .border(0.8.dp, Color(0xFF2B2825), RoundedCornerShape(4.dp)),
                    )
                }
            }

            NowPlayingArtworkStyle.ARCHIVE_CASSETTE -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFEDE8DF))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFFE65319)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF151515))
                            .padding(4.dp),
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
                            .height(3.dp)
                            .background(Color(0xFF2B2825)),
                    )
                }
            }

            NowPlayingArtworkStyle.CLEAR_CHROME -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF060709))
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF181C22))
                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(4.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFFF3F4F6)),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.size(13.dp).clip(CircleShape).background(accent))
                            Box(modifier = Modifier.size(13.dp).clip(CircleShape).background(accent))
                        }
                    }
                }
            }

            NowPlayingArtworkStyle.TURNTABLE -> {
                MiniNowPlayingSchematic(
                    style = NowPlayingArtworkStyle.TURNTABLE,
                    accent = accent,
                    modifier = Modifier.fillMaxSize(),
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