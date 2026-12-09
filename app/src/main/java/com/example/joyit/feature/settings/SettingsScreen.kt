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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonChecked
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.feature.settings.about.AboutCard
import com.example.joyit.feature.settings.about.AboutHubPage
import com.example.joyit.feature.settings.about.CreatorPage
import com.example.joyit.feature.settings.about.PlayerInfoPage
import com.example.joyit.feature.settings.about.SettingsSubPage
import com.example.joyit.feature.settings.about.TeamInfoPage

private val themeLabels = listOf("Light", "Dark", "System")
private val styleLabels = listOf("Liquid Glass", "Solid Neumorph")

private enum class SettingsPage {
    Home,
    Appearance,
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
    var page by rememberSaveable { mutableStateOf(SettingsPage.Home) }

    BackHandler(enabled = page != SettingsPage.Home) {
        page = when (page) {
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
                onOpen = { page = it },
                onOpenRecycleBin = onOpenRecycleBin,
            )

            SettingsPage.Appearance -> AppearancePage(
                contentPadding = contentPadding,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                uiStyle = uiStyle,
                onUiStyleChange = onUiStyleChange,
                lightThemePreset = lightThemePreset,
                onLightThemePresetChange = onLightThemePresetChange,
                darkThemePreset = darkThemePreset,
                onDarkThemePresetChange = onDarkThemePresetChange,
                lightAccentPreset = lightAccentPreset,
                onLightAccentPresetChange = onLightAccentPresetChange,
                darkAccentPreset = darkAccentPreset,
                onDarkAccentPresetChange = onDarkAccentPresetChange,
                onResetThemeColors = onResetThemeColors,
                onBack = { page = SettingsPage.Home },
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
    onOpen: (SettingsPage) -> Unit,
    onOpenRecycleBin: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = contentPadding.calculateTopPadding())
            .padding(horizontal = JoyDimensions.ScreenHorizontal, vertical = JoyDimensions.SpaceStandard)
            .padding(bottom = contentPadding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(if (isNeumorph) 14.dp else 16.dp),
    ) {
        if (isNeumorph) {
            Text(
                text = "SETTINGS",
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 14.sp,
                    letterSpacing = 2.4.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
            )
        } else {
            Text("Settings", style = JoyTheme.typography.displayLarge, color = colors.textPrimary)
        }

        AboutCard(onClick = { onOpen(SettingsPage.About) })

        if (isNeumorph) {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance",
                    subtitle = "24 Light & 24 Dark Themes + Separate Button Colors",
                    trailing = if (uiStyle == JoyUiStyle.NEUMORPH) null else themeLabels[ThemeMode.entries.indexOf(themeMode)],
                    onClick = { onOpen(SettingsPage.Appearance) },
                )
            }
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Library",
                    subtitle = "Sorting and layout of videos and folders",
                    onClick = { onOpen(SettingsPage.Library) },
                )
            }
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Origin Island & Player",
                    subtitle = "Lock-screen artwork & Media Controls",
                    onClick = { onOpen(SettingsPage.Notifications) },
                )
            }
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Delete,
                    title = "Recycle bin",
                    subtitle = "Deleted files are kept for 30 days",
                    onClick = onOpenRecycleBin,
                )
            }
        } else {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Appearance",
                    subtitle = "UI style, theme mode & 24 surface / button colors",
                    trailing = themeLabels[ThemeMode.entries.indexOf(themeMode)],
                    onClick = { onOpen(SettingsPage.Appearance) },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Library",
                    subtitle = "Sorting and layout of videos and folders",
                    onClick = { onOpen(SettingsPage.Library) },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Origin Island & Player",
                    subtitle = "Dynamic capsule, lock screen & MP3 player sync",
                    onClick = { onOpen(SettingsPage.Notifications) },
                )
                SettingsDivider()
                SettingsRow(
                    icon = Icons.Rounded.Delete,
                    title = "Recycle bin",
                    subtitle = "Deleted files are kept for 30 days",
                    onClick = onOpenRecycleBin,
                )
            }
        }
    }
}

@Composable
private fun AppearancePage(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    uiStyle: JoyUiStyle,
    onUiStyleChange: (JoyUiStyle) -> Unit,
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
    val isNeumorph = colors.isNeumorph
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val systemDark = isSystemInDarkTheme()
    val captions = listOf(
        "Always light",
        "Always dark",
        "Follows your phone (now ${if (systemDark) "dark" else "light"})",
    )
    var editingDark by rememberSaveable { mutableStateOf(!colors.isLight) }

    SettingsSubPage(
        title = if (isNeumorph) "APPEARANCE" else "Appearance",
        onBack = onBack,
        contentPadding = contentPadding,
    ) {
        SectionLabel("Interface Style")
        GlassSegmentedControl(
            options = styleLabels,
            selectedIndex = if (uiStyle == JoyUiStyle.NEUMORPH) 1 else 0,
            onSelect = { index ->
                onUiStyleChange(if (index == 1) JoyUiStyle.NEUMORPH else JoyUiStyle.GLASS)
            },
        )

        if (isNeumorph) {
            SectionLabel("Theme Mode")
            GlassSegmentedControl(
                options = themeLabels,
                selectedIndex = ThemeMode.entries.indexOf(themeMode),
                onSelect = { index -> onThemeModeChange(ThemeMode.entries[index]) },
            )

            SectionLabel("Customize Colors Separately")
            GlassSegmentedControl(
                options = listOf("Customize Light Mode", "Customize Dark Mode"),
                selectedIndex = if (editingDark) 1 else 0,
                onSelect = { editingDark = it == 1 },
            )

            val activeSurface = if (editingDark) darkThemePreset else lightThemePreset
            val onSurfaceSelect = if (editingDark) onDarkThemePresetChange else onLightThemePresetChange
            val activeAccent = if (editingDark) darkAccentPreset else lightAccentPreset
            val onAccentSelect = if (editingDark) onDarkAccentPresetChange else onLightAccentPresetChange

            SettingsCard {
                SurfaceThemePicker(
                    title = if (editingDark) "Dark Surface Theme (24)" else "Light Surface Theme (24)",
                    selected = activeSurface,
                    isLightPreview = !editingDark,
                    onSelect = onSurfaceSelect,
                )
            }

            SettingsCard {
                AccentColorPicker(
                    title = if (editingDark) {
                        "Dark Mode Button & Accent Color (24)"
                    } else {
                        "Light Mode Button & Accent Color (24)"
                    },
                    surfacePreset = activeSurface,
                    selectedAccent = activeAccent,
                    isLightPreview = !editingDark,
                    onSelect = onAccentSelect,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .neumorphicShadow(RoundedCornerShape(22.dp), elevation = 7.dp, offset = 4.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .glassClickable(onClick = onResetThemeColors)
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Reset Light & Dark Colors to Main Default",
                    style = JoyTheme.typography.titleMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = accent,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            SectionLabel("Theme mode")
            SettingsCard {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    if (index > 0) SettingsDivider(startInset = 16.dp)
                    ChoiceRow(
                        title = themeLabels[index],
                        subtitle = captions[index],
                        selected = mode == themeMode,
                        onClick = { onThemeModeChange(mode) },
                    )
                }
            }

            SectionLabel("Light mode color")
            SettingsCard {
                ThemePresetPicker(
                    selected = lightThemePreset,
                    isLightPreview = true,
                    onSelect = onLightThemePresetChange,
                )
                SettingsDivider(startInset = 16.dp)
                AccentColorPicker(
                    title = "Light Button & Accent Color (24)",
                    surfacePreset = lightThemePreset,
                    selectedAccent = lightAccentPreset,
                    isLightPreview = true,
                    onSelect = onLightAccentPresetChange,
                )
            }

            SectionLabel("Dark mode color")
            SettingsCard {
                ThemePresetPicker(
                    selected = darkThemePreset,
                    isLightPreview = false,
                    onSelect = onDarkThemePresetChange,
                )
                SettingsDivider(startInset = 16.dp)
                AccentColorPicker(
                    title = "Dark Button & Accent Color (24)",
                    surfacePreset = darkThemePreset,
                    selectedAccent = darkAccentPreset,
                    isLightPreview = false,
                    onSelect = onDarkAccentPresetChange,
                )
            }

            GlassButton(
                text = "Reset colors to default",
                onClick = onResetThemeColors,
                modifier = Modifier.fillMaxWidth(),
            )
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

            SectionLabel("Layout")
            SettingsCard {
                ChoiceRow(
                    title = "Grid",
                    subtitle = null,
                    selected = grid,
                    onClick = { viewModel.setGrid(folders, true) },
                )
                SettingsDivider(startInset = 16.dp)
                ChoiceRow(
                    title = "List",
                    subtitle = null,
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
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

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
    val notificationsEnabled = remember(refreshTick) {
        notificationPermissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val batteryUnrestricted = remember(refreshTick) {
        runCatching {
            context.getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        }.getOrDefault(false)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        refreshTick++
    }

    SettingsSubPage(
        title = "Origin Island & Player",
        onBack = onBack,
        contentPadding = contentPadding,
    ) {
        SectionLabel("Live integration status")
        SettingsCard {
            ReadinessRow(
                icon = Icons.Rounded.Notifications,
                title = "Media notification & Lock screen",
                detail = if (notificationsEnabled) {
                    "Ready for Origin Island capsule, lock screen controls, and system player switcher."
                } else {
                    "Notifications are off. Enable them so Origin Island and lock screen media controls appear."
                },
                ready = notificationsEnabled,
                readyLabel = if (notificationsEnabled) "Ready" else "Action needed",
            )
            SettingsDivider()
            ReadinessRow(
                icon = Icons.Rounded.BatteryChargingFull,
                title = "Background playback & Origin Island",
                detail = if (batteryUnrestricted) {
                    "Unrestricted background run is active so playback stays alive with the screen off."
                } else {
                    "Battery optimization is active. Set JoyIT to Unrestricted so OriginOS keeps the island active."
                },
                ready = batteryUnrestricted,
                readyLabel = if (batteryUnrestricted) "Unrestricted" else "Optimized",
            )
            SettingsDivider()
            ReadinessRow(
                icon = Icons.Rounded.RadioButtonChecked,
                title = "System MP3 player & Audio Mode",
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
                    text = "For OriginOS / iQOO devices: allow notifications for JoyIT, turn on Origin Island " +
                            "media playback in system settings, and set Battery usage to Unrestricted / High background power.",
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
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    val statusColor = if (ready) accent else colors.textSecondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .then(
                    if (colors.isNeumorph) {
                        Modifier.neumorphicInset(CircleShape, elevation = 4.dp, offset = 2.5.dp)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(statusColor.copy(alpha = if (colors.isLight) 0.14f else 0.20f))
                    },
                ),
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
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = JoyTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = readyLabel,
                        style = JoyTheme.typography.labelMedium,
                        color = statusColor,
                    )
                }
            }
            Text(
                text = detail,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}