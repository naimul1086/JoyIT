package com.example.joyit

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.core.navigation.ExternalMediaRequest
import com.example.joyit.core.navigation.JoyApp
import com.example.joyit.core.permission.MediaAccessTracker
import com.example.joyit.core.permission.MediaPermissions
import com.example.joyit.feature.onboarding.OnboardingOverlay
import com.example.joyit.feature.onboarding.OnboardingPrefs
import com.example.joyit.feature.splash.SplashScreen
import com.example.joyit.feature.widget.JoyMusicWidgetUpdater
import com.example.joyit.service.playback.PlaybackConnection
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var mediaAccessTracker: MediaAccessTracker

    @Inject
    lateinit var playbackConnection: PlaybackConnection

    private val mainViewModel: MainViewModel by viewModels()
    private var externalRequest by mutableStateOf<ExternalMediaRequest?>(null)
    private var externalRequestCounter = 0L
    private var composeSplashReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { !composeSplashReady }
        splash.setOnExitAnimationListener { splashView -> splashView.remove() }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            captureExternalIntent(intent)
        }
        setContent {
            val saved by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val uiStyle by mainViewModel.uiStyle.collectAsStateWithLifecycle()
            val fontPreset by mainViewModel.fontPreset.collectAsStateWithLifecycle()
            val nowPlayingStyle by mainViewModel.nowPlayingStyle.collectAsStateWithLifecycle()
            val lightPreset by mainViewModel.lightThemePreset.collectAsStateWithLifecycle()
            val darkPreset by mainViewModel.darkThemePreset.collectAsStateWithLifecycle()
            val lightAccent by mainViewModel.lightAccentPreset.collectAsStateWithLifecycle()
            val darkAccent by mainViewModel.darkAccentPreset.collectAsStateWithLifecycle()
            val requested by mainViewModel.permissionsRequested.collectAsStateWithLifecycle()
            val themeMode = saved ?: ThemeMode.SYSTEM

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) {
                mainViewModel.markPermissionsRequested()
                mediaAccessTracker.refresh()
            }

            JoyTheme(
                themeMode = themeMode,
                uiStyle = uiStyle,
                lightPreset = lightPreset,
                darkPreset = darkPreset,
                lightAccentPreset = lightAccent,
                darkAccentPreset = darkAccent,
                fontPreset = fontPreset,
            ) {
                val themeColors = JoyTheme.colors
                LaunchedEffect(themeColors) {
                    JoyMusicWidgetUpdater.syncTheme(this@MainActivity, themeColors)
                }
                SideEffect {
                    composeSplashReady = true
                }
                var splashDone by rememberSaveable { mutableStateOf(false) }
                var appMounted by rememberSaveable { mutableStateOf(externalRequest != null) }
                var showOnboarding by rememberSaveable {
                    mutableStateOf(!OnboardingPrefs.isCompleted(this@MainActivity))
                }

                LaunchedEffect(Unit) {
                    if (!appMounted) {
                        withFrameNanos { }
                        appMounted = true
                    }
                }

                LaunchedEffect(externalRequest) {
                    if (externalRequest != null) {
                        appMounted = true
                        splashDone = true
                        showOnboarding = false
                    }
                }

                LaunchedEffect(requested, splashDone, showOnboarding) {
                    if (requested == false && splashDone && !showOnboarding) {
                        val wanted = MediaPermissions.required().toMutableList()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            wanted += Manifest.permission.POST_NOTIFICATIONS
                        }
                        val missing = wanted.filter {
                            ContextCompat.checkSelfPermission(this@MainActivity, it) !=
                                    PackageManager.PERMISSION_GRANTED
                        }
                        if (missing.isEmpty()) {
                            mainViewModel.markPermissionsRequested()
                        } else {
                            permissionLauncher.launch(missing.toTypedArray())
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    if (appMounted) {
                        JoyApp(
                            themeMode = themeMode,
                            onThemeModeChange = mainViewModel::setThemeMode,
                            uiStyle = uiStyle,
                            onUiStyleChange = mainViewModel::setUiStyle,
                            fontPreset = fontPreset,
                            onFontPresetChange = mainViewModel::setFontPreset,
                            nowPlayingStyle = nowPlayingStyle,
                            onNowPlayingStyleChange = mainViewModel::setNowPlayingStyle,
                            lightThemePreset = lightPreset,
                            onLightThemePresetChange = mainViewModel::setLightThemePreset,
                            darkThemePreset = darkPreset,
                            onDarkThemePresetChange = mainViewModel::setDarkThemePreset,
                            lightAccentPreset = lightAccent,
                            onLightAccentPresetChange = mainViewModel::setLightAccentPreset,
                            darkAccentPreset = darkAccent,
                            onDarkAccentPresetChange = mainViewModel::setDarkAccentPreset,
                            onResetThemeColors = mainViewModel::resetThemeColors,
                            externalRequest = externalRequest,
                            onExternalRequestConsumed = { externalRequest = null },
                        )
                    }

                    AnimatedVisibility(
                        visible = splashDone && showOnboarding,
                        enter = fadeIn(tween(260)),
                        exit = fadeOut(tween(280)),
                    ) {
                        OnboardingOverlay(
                            onFinished = {
                                OnboardingPrefs.markCompleted(this@MainActivity)
                                showOnboarding = false
                            },
                        )
                    }

                    AnimatedVisibility(
                        visible = !splashDone,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(450)),
                    ) {
                        SplashScreen(onFinished = { splashDone = true })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureExternalIntent(intent)
    }

    private fun captureExternalIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        externalRequest = ExternalMediaRequest(
            id = ++externalRequestCounter,
            uri = uri.toString(),
            mimeType = intent.resolveType(this),
        )
    }

    override fun onStart() {
        super.onStart()
        playbackConnection.connect()
    }

    override fun onResume() {
        super.onResume()
        mediaAccessTracker.refresh()
    }
}