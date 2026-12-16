package com.example.joyit.core.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyFontPreset
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.feature.albums.AlbumsScreen
import com.example.joyit.feature.albums.FolderDetailScreen
import com.example.joyit.feature.audio.AlbumDetailScreen
import com.example.joyit.feature.audio.AudioScreen
import com.example.joyit.feature.home.HomeScreen
import com.example.joyit.feature.nowplaying.NowPlayingScreen
import com.example.joyit.feature.player.VideoPlayerScreen
import com.example.joyit.feature.recyclebin.RecycleBinScreen
import com.example.joyit.feature.settings.SettingsScreen

private val PlayerSheetEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun JoyNavHost(
    navController: NavHostController,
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
    searchQuery: String,
    modifier: Modifier = Modifier,
) {
    val openVideo: (Long) -> Unit = { videoId ->
        navController.navigate(JoyRoutes.player(videoId)) { launchSingleTop = true }
    }
    val openTab: (JoyTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = JoyTab.Home.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) },
        exitTransition = {
            if (targetState.destination.route == JoyRoutes.NOW_PLAYING) {
                scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(durationMillis = 480, easing = PlayerSheetEasing),
                ) + fadeOut(tween(durationMillis = 400, easing = PlayerSheetEasing))
            } else {
                fadeOut(tween(180))
            }
        },
        popEnterTransition = {
            if (initialState.destination.route == JoyRoutes.NOW_PLAYING) {
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = tween(durationMillis = 460, easing = PlayerSheetEasing),
                ) + fadeIn(tween(durationMillis = 400, easing = PlayerSheetEasing))
            } else {
                fadeIn(tween(220))
            }
        },
        popExitTransition = { fadeOut(tween(180)) },
    ) {
        composable(JoyTab.Home.route) {
            HomeScreen(
                contentPadding = contentPadding,
                searchQuery = searchQuery,
                onOpenVideo = openVideo,
                onOpenAlbums = { openTab(JoyTab.Albums) },
                onOpenAudio = { openTab(JoyTab.Audio) },
            )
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
        composable(
            route = JoyRoutes.NOW_PLAYING,
            enterTransition = {
                slideInVertically(
                    animationSpec = tween(durationMillis = 480, easing = PlayerSheetEasing),
                    initialOffsetY = { (it * 0.92f).toInt() },
                ) + scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 0.94f),
                    animationSpec = tween(durationMillis = 480, easing = PlayerSheetEasing),
                ) + fadeIn(tween(durationMillis = 340, easing = PlayerSheetEasing))
            },
            exitTransition = { fadeOut(tween(220)) },
            popEnterTransition = { fadeIn(tween(240)) },
            popExitTransition = {
                slideOutVertically(
                    animationSpec = tween(durationMillis = 440, easing = PlayerSheetEasing),
                    targetOffsetY = { (it * 0.92f).toInt() },
                ) + scaleOut(
                    targetScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 0.94f),
                    animationSpec = tween(durationMillis = 440, easing = PlayerSheetEasing),
                ) + fadeOut(tween(durationMillis = 360, delayMillis = 50, easing = PlayerSheetEasing))
            },
        ) {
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
                fontPreset = fontPreset,
                onFontPresetChange = onFontPresetChange,
                nowPlayingStyle = nowPlayingStyle,
                onNowPlayingStyleChange = onNowPlayingStyleChange,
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