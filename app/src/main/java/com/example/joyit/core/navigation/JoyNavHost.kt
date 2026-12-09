package com.example.joyit.core.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.feature.albums.AlbumsScreen
import com.example.joyit.feature.albums.FolderDetailScreen
import com.example.joyit.feature.audio.AlbumDetailScreen
import com.example.joyit.feature.audio.AudioScreen
import com.example.joyit.feature.home.HomeScreen
import com.example.joyit.feature.nowplaying.NowPlayingScreen
import com.example.joyit.feature.player.VideoPlayerScreen
import com.example.joyit.feature.recyclebin.RecycleBinScreen
import com.example.joyit.feature.settings.SettingsScreen

@Composable
fun JoyNavHost(
    navController: NavHostController,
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
    searchQuery: String,
    modifier: Modifier = Modifier,
) {
    val openVideo: (Long) -> Unit = { videoId ->
        navController.navigate(JoyRoutes.player(videoId)) { launchSingleTop = true }
    }

    NavHost(
        navController = navController,
        startDestination = JoyTab.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
        popEnterTransition = { fadeIn() },
        popExitTransition = { fadeOut() },
    ) {
        composable(JoyTab.Home.route) {
            HomeScreen(contentPadding, searchQuery, onOpenVideo = openVideo)
        }
        composable(JoyTab.Albums.route) {
            AlbumsScreen(
                contentPadding = contentPadding,
                onOpenFolder = { bucketId -> navController.navigate(JoyRoutes.folder(bucketId)) },
            )
        }
        composable(
            route = JoyRoutes.FOLDER,
            arguments = listOf(navArgument(JoyRoutes.FOLDER_ARG) { type = NavType.LongType }),
        ) {
            FolderDetailScreen(
                contentPadding = contentPadding,
                onBack = { navController.popBackStack() },
                onOpenVideo = openVideo,
            )
        }
        composable(
            route = JoyRoutes.PLAYER,
            arguments = listOf(navArgument(JoyRoutes.PLAYER_ARG) { type = NavType.LongType }),
        ) {
            VideoPlayerScreen(
                onBack = { navController.popBackStack() },
                onOpenAudio = {
                    navController.navigate(JoyRoutes.NOW_PLAYING) {
                        popUpTo(JoyRoutes.PLAYER) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(JoyTab.Audio.route) {
            AudioScreen(
                contentPadding = contentPadding,
                onOpenAlbum = { albumId -> navController.navigate(JoyRoutes.audioAlbum(albumId)) },
            )
        }
        composable(
            route = JoyRoutes.AUDIO_ALBUM,
            arguments = listOf(navArgument(JoyRoutes.AUDIO_ALBUM_ARG) { type = NavType.LongType }),
        ) {
            AlbumDetailScreen(
                contentPadding = contentPadding,
                onBack = { navController.popBackStack() },
            )
        }
        composable(JoyRoutes.NOW_PLAYING) {
            NowPlayingScreen(
                onBack = { navController.popBackStack() },
                onWatchVideo = { videoId ->
                    navController.navigate(JoyRoutes.player(videoId)) {
                        popUpTo(JoyRoutes.NOW_PLAYING) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(JoyTab.Settings.route) {
            SettingsScreen(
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
                onOpenRecycleBin = { navController.navigate(JoyRoutes.RECYCLE_BIN) },
            )
        }
        composable(JoyRoutes.RECYCLE_BIN) {
            RecycleBinScreen(
                contentPadding = contentPadding,
                onBack = { navController.popBackStack() },
            )
        }
    }
}