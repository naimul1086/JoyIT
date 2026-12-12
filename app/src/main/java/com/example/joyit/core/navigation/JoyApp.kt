package com.example.joyit.core.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.joyit.R
import com.example.joyit.core.designsystem.components.GlassBottomNavigation
import com.example.joyit.core.designsystem.components.GlassNavItem
import com.example.joyit.core.designsystem.components.GlassToolbar
import com.example.joyit.core.designsystem.components.JoyWordmark
import com.example.joyit.core.designsystem.components.ThemePullBulbOverlay
import com.example.joyit.core.designsystem.components.ToolbarSearch
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyFontPreset
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.core.designsystem.theme.joyBackdropBrush
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.feature.convert.ConvertStatusHost
import com.example.joyit.feature.files.LocalMediaActions
import com.example.joyit.feature.files.MediaActionsHost
import com.example.joyit.feature.files.rememberMediaActions
import com.example.joyit.feature.player.MiniPlayerHost
import com.example.joyit.feature.player.SleepTimerReminderHost

private val DockGlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

data class ExternalMediaRequest(
    val id: Long,
    val uri: String,
    val mimeType: String?,
)

@Composable
fun JoyApp(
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
    externalRequest: ExternalMediaRequest? = null,
    onExternalRequestConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val appViewModel: JoyAppViewModel = hiltViewModel()
    val mediaActions = rememberMediaActions(
        onPlayVideo = { videoId: Long ->
            navController.navigate(JoyRoutes.player(videoId)) { launchSingleTop = true }
        },
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isFolderDetail = currentRoute == JoyRoutes.FOLDER
    val isAudioAlbum = currentRoute == JoyRoutes.AUDIO_ALBUM
    val isRecycleBin = currentRoute == JoyRoutes.RECYCLE_BIN
    val isPlayer = currentRoute == JoyRoutes.PLAYER
    val isNowPlaying = currentRoute == JoyRoutes.NOW_PLAYING
    val isHome = currentRoute == JoyTab.Home.route

    val fullScreen = isPlayer || isNowPlaying
    val ownTopBar = isFolderDetail || isAudioAlbum || isRecycleBin || fullScreen

    val currentTab = when {
        isFolderDetail -> JoyTab.Albums
        isAudioAlbum || isNowPlaying -> JoyTab.Audio
        isRecycleBin -> JoyTab.Settings
        else -> JoyTab.entries.firstOrNull { it.route == currentRoute } ?: JoyTab.Home
    }
    val navItems = remember { JoyTab.entries.map { GlassNavItem(it.label, it.icon) } }
    val tabRoutes = remember { JoyTab.entries.map { it.route } }

    LaunchedEffect(Unit) {
        appViewModel.openPlayerRequests.collect {
            navController.navigate(JoyRoutes.NOW_PLAYING) { launchSingleTop = true }
        }
    }

    LaunchedEffect(externalRequest?.id) {
        val request = externalRequest ?: return@LaunchedEffect
        appViewModel.submitExternalRequest(request)
        onExternalRequestConsumed()
    }

    LaunchedEffect(Unit) {
        appViewModel.externalDestinations.collect { result ->
            when (result) {
                is ExternalOpenDestination.Video -> {
                    navController.navigate(JoyRoutes.player(result.videoId)) { launchSingleTop = true }
                }
                ExternalOpenDestination.Audio -> {
                    navController.navigate(JoyRoutes.NOW_PLAYING) { launchSingleTop = true }
                }
                is ExternalOpenDestination.Failed -> {
                    mediaActions.showMessage(result.message)
                }
            }
        }
    }

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(currentRoute) {
        if (currentRoute != null && currentRoute != JoyTab.Home.route && currentRoute in tabRoutes) {
            searchActive = false
            searchQuery = ""
        }
    }
    BackHandler(enabled = searchActive && isHome) {
        searchActive = false
        searchQuery = ""
    }

    val goToTab: (JoyTab) -> Unit = { tab ->
        if (tab == currentTab && currentRoute != tab.route) {
            navController.popBackStack(tab.route, inclusive = false)
        } else if (tab != currentTab) {
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val captureLayer = rememberGraphicsLayer()
    val backdropLayer = rememberGraphicsLayer()
    var backdropOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var bottomOverlayHeightPx by remember { mutableIntStateOf(0) }
    val bottomOverlayHeightDp = with(density) { bottomOverlayHeightPx.toDp() }
    val colors = JoyTheme.colors
    val showPullBulb = !ownTopBar && !searchActive && !mediaActions.selecting

    CompositionLocalProvider(LocalMediaActions provides mediaActions) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .drawWithContent {
                        captureLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(captureLayer)
                    },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            backdropOriginInRoot = coords.positionInRoot()
                        }
                        .drawWithContent {
                            backdropLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(backdropLayer)
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(joyBackdropBrush())
                            .joyNothingDotMatrix(
                                enabled = colors.isNothing,
                                dotColor = colors.textPrimary,
                            ),
                    )

                    Scaffold(
                        containerColor = Color.Transparent,
                        topBar = {
                            if (!ownTopBar) {
                                GlassToolbar(
                                    title = "JoyIT",
                                    titleContent = { JoyWordmark() },
                                    leading = {
                                        val logoRes = if (colors.isLight) {
                                            R.drawable.app_logo_light
                                        } else {
                                            R.drawable.app_logo_night
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Image(
                                                painter = painterResource(id = logoRes),
                                                contentDescription = "JoyIT logo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        scaleX = 1.58f
                                                        scaleY = 1.58f
                                                        translationX = if (colors.isLight) -size.width * 0.008f else 0f
                                                        translationY = size.height * 0.025f
                                                    },
                                            )
                                        }
                                    },
                                    search = if (isHome) {
                                        ToolbarSearch(
                                            active = searchActive,
                                            query = searchQuery,
                                            onQueryChange = { searchQuery = it },
                                            onOpen = { searchActive = true },
                                            onClose = {
                                                searchActive = false
                                                searchQuery = ""
                                            },
                                        )
                                    } else {
                                        null
                                    },
                                    endSpacer = if (showPullBulb && isHome) 42.dp else 0.dp,
                                )
                            }
                        },
                    ) { innerPadding ->
                        val contentPadding = PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection),
                            top = innerPadding.calculateTopPadding(),
                            end = innerPadding.calculateEndPadding(layoutDirection),
                            bottom = if (fullScreen) {
                                innerPadding.calculateBottomPadding()
                            } else {
                                maxOf(innerPadding.calculateBottomPadding(), bottomOverlayHeightDp)
                            },
                        )
                        JoyNavHost(
                            navController = navController,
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
                            searchQuery = searchQuery,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !fullScreen && !mediaActions.selecting,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = slideInVertically(
                        animationSpec = tween(durationMillis = 440, easing = DockGlideEasing),
                        initialOffsetY = { (it * 0.90f).toInt() },
                    ) + scaleIn(
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(0.5f, 1f),
                        animationSpec = tween(durationMillis = 440, easing = DockGlideEasing),
                    ) + fadeIn(tween(durationMillis = 360, easing = DockGlideEasing)),
                    exit = slideOutVertically(
                        animationSpec = tween(durationMillis = 360, easing = DockGlideEasing),
                        targetOffsetY = { -(it * 0.36f).toInt() },
                    ) + scaleOut(
                        targetScale = 0.92f,
                        transformOrigin = TransformOrigin(0.5f, 1f),
                        animationSpec = tween(durationMillis = 360, easing = DockGlideEasing),
                    ) + fadeOut(tween(durationMillis = 280, easing = DockGlideEasing)),
                ) {
                    Column(
                        modifier = Modifier
                            .onSizeChanged { bottomOverlayHeightPx = it.height }
                            .navigationBarsPadding()
                            .padding(
                                start = JoyDimensions.BottomNavHorizontalMargin,
                                end = JoyDimensions.BottomNavHorizontalMargin,
                                bottom = JoyDimensions.BottomNavBottomMargin,
                            ),
                    ) {
                        MiniPlayerHost(
                            onOpen = {
                                navController.navigate(JoyRoutes.NOW_PLAYING) { launchSingleTop = true }
                            },
                            backdropLayer = backdropLayer,
                            backdropOriginInRoot = backdropOriginInRoot,
                        )
                        GlassBottomNavigation(
                            items = navItems,
                            selectedIndex = currentTab.ordinal,
                            onItemClick = { index -> goToTab(JoyTab.entries[index]) },
                            backdropLayer = backdropLayer,
                            backdropOriginInRoot = backdropOriginInRoot,
                        )
                    }
                }

                MediaActionsHost(controller = mediaActions)
                ConvertStatusHost()
                SleepTimerReminderHost()
            }

            ThemePullBulbOverlay(
                visible = showPullBulb,
                captureLayer = captureLayer,
                onToggleTheme = {
                    val targetMode = if (colors.isLight) ThemeMode.DARK else ThemeMode.LIGHT
                    onThemeModeChange(targetMode)
                },
            )
        }
    }
}

private fun Modifier.joyNothingDotMatrix(
    enabled: Boolean,
    dotColor: Color,
    step: Dp = 18.dp,
    dotRadius: Dp = 0.9.dp,
    alpha: Float = 0.055f,
): Modifier = if (!enabled) {
    this
} else {
    this.drawBehind {
        val stepPx = step.toPx().coerceAtLeast(1f)
        val radiusPx = dotRadius.toPx()
        val tint = dotColor.copy(alpha = alpha)
        var y = stepPx * 0.5f
        while (y < size.height) {
            var x = stepPx * 0.5f
            while (x < size.width) {
                drawCircle(color = tint, radius = radiusPx, center = Offset(x, y))
                x += stepPx
            }
            y += stepPx
        }
    }
}