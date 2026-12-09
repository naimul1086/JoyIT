@file:OptIn(UnstableApi::class)

package com.example.joyit.feature.player.components

import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import com.example.joyit.core.designsystem.theme.JoyColors
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.findActivity
import com.example.joyit.domain.model.SubtitleBackground
import com.example.joyit.domain.model.SubtitlePrefs
import com.example.joyit.domain.model.SubtitleTextColor
import kotlinx.coroutines.delay

/** How the picture fills the screen. The button cycles through these in order. */
enum class VideoScaleMode(val label: String, val resizeMode: Int) {
    FIT("Fit", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    CROP("Crop to fill", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    STRETCH("Stretch", AspectRatioFrameLayout.RESIZE_MODE_FILL),
}

private class SurfaceViews {
    var playerView: PlayerView? = null
    var subtitleView: SubtitleView? = null
}

/**
 * The video picture and its subtitles. Our own Compose layer draws every control on top.
 * [subtitleLift] raises the subtitles (a fraction of the height) while the controls are showing.
 */
@Composable
fun PlayerSurface(
    player: Player?,
    resizeMode: Int,
    subtitlePrefs: SubtitlePrefs,
    subtitleLift: Float,
    modifier: Modifier = Modifier,
    onVideoSurfaceReady: () -> Unit = {},
) {
    val views = remember { SurfaceViews() }
    val latestOnSurfaceReady by rememberUpdatedState(onVideoSurfaceReady)
    val colors = JoyTheme.colors

    AndroidView(
        modifier = modifier,
        factory = { context ->
            val pictureView = PlayerView(context).apply {
                useController = false
                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                setShutterBackgroundColor(android.graphics.Color.BLACK)
                setBackgroundColor(android.graphics.Color.BLACK)
            }
            (pictureView.videoSurfaceView as? SurfaceView)?.holder?.addCallback(
                object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        if (views.playerView?.player != null) {
                            latestOnSurfaceReady()
                        }
                    }

                    override fun surfaceChanged(
                        holder: SurfaceHolder,
                        format: Int,
                        width: Int,
                        height: Int,
                    ) = Unit

                    override fun surfaceDestroyed(holder: SurfaceHolder) = Unit
                },
            )
            // Spans the whole screen, so subtitles stay visible when the picture is cropped.
            val screenSubtitles = SubtitleView(context)
            views.playerView = pictureView
            views.subtitleView = screenSubtitles
            FrameLayout(context).apply {
                addView(
                    pictureView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                    ),
                )
                addView(
                    screenSubtitles,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
        },
        update = {
            val pictureView = views.playerView
            val screenSubtitles = views.subtitleView
            if (pictureView != null && screenSubtitles != null) {
                if (pictureView.player !== player) pictureView.player = player
                if (pictureView.resizeMode != resizeMode) pictureView.resizeMode = resizeMode

                if (player != null &&
                    (pictureView.videoSurfaceView as? SurfaceView)?.holder?.surface?.isValid == true
                ) {
                    latestOnSurfaceReady()
                }

                val cropped = resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                pictureView.subtitleView?.visibility = if (cropped) View.GONE else View.VISIBLE
                screenSubtitles.visibility = if (cropped) View.VISIBLE else View.GONE
                pictureView.subtitleView?.applyPrefs(subtitlePrefs, subtitleLift, colors)
                screenSubtitles.applyPrefs(subtitlePrefs, subtitleLift, colors)
            }
        },
        onRelease = { views.playerView?.player = null },
    )

    // Feed subtitle cues to the screen-wide view.
    DisposableEffect(player) {
        val screenSubtitles = views.subtitleView
        if (player == null || screenSubtitles == null) {
            onDispose { }
        } else {
            screenSubtitles.setCues(player.currentCues.cues)
            val listener = object : Player.Listener {
                override fun onCues(cueGroup: CueGroup) {
                    screenSubtitles.setCues(cueGroup.cues)
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                screenSubtitles.setCues(null)
            }
        }
    }
}

private fun SubtitleView.applyPrefs(prefs: SubtitlePrefs, lift: Float, colors: JoyColors) {
    setApplyEmbeddedStyles(false)
    setApplyEmbeddedFontSizes(false)
    setFractionalTextSize(prefs.size.fraction)
    setBottomPaddingFraction((prefs.position.bottomFraction + lift).coerceAtMost(0.5f))

    val transparent = android.graphics.Color.TRANSPARENT
    val isThemeSync = prefs.color == SubtitleTextColor.THEME
    val themeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd

    val foregroundColor = when {
        !isThemeSync -> prefs.color.argb
        colors.isLight && prefs.background == SubtitleBackground.BOX ->
            lerp(colors.textPrimary, themeAccent, 0.18f).toArgb()
        colors.isLight -> lerp(Color.White, themeAccent, 0.22f).toArgb()
        else -> lerp(Color.White, themeAccent, 0.28f).toArgb()
    }

    val backgroundColor = when {
        prefs.background != SubtitleBackground.BOX -> transparent
        isThemeSync && colors.isLight ->
            lerp(colors.background, themeAccent, 0.10f).copy(alpha = 0.90f).toArgb()
        isThemeSync ->
            lerp(colors.backgroundSecondary, themeAccent, 0.18f).copy(alpha = 0.86f).toArgb()
        else -> 0xB3000000.toInt()
    }

    val edgeColor = when {
        isThemeSync && colors.isLight -> lerp(Color(0xFF140C24), themeAccent, 0.35f).toArgb()
        isThemeSync -> lerp(Color.Black, themeAccent, 0.25f).toArgb()
        else -> android.graphics.Color.BLACK
    }

    val edgeType = if (prefs.background == SubtitleBackground.OUTLINE) {
        CaptionStyleCompat.EDGE_TYPE_OUTLINE
    } else {
        CaptionStyleCompat.EDGE_TYPE_NONE
    }

    setStyle(
        CaptionStyleCompat(
            foregroundColor,
            backgroundColor,
            transparent,
            edgeType,
            edgeColor,
            null,
        ),
    )
}

/** Hides the status and navigation bars while this is in the composition, and restores them afterwards. */
@Composable
fun ImmersiveMode() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Immutable
data class ProgressSnapshot(
    val positionMs: Long = 0L,
    val bufferedMs: Long = 0L,
    val durationMs: Long = 0L,
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    val bufferedFraction: Float
        get() = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/** Position, buffered position and duration. Only the composables that read this state recompose. */
@Composable
fun rememberProgressSnapshot(player: Player?, isPlaying: Boolean): State<ProgressSnapshot> =
    produceState(initialValue = ProgressSnapshot(), player, isPlaying) {
        while (true) {
            if (player != null) {
                val duration = player.duration
                value = ProgressSnapshot(
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    bufferedMs = player.bufferedPosition.coerceAtLeast(0L),
                    durationMs = if (duration == C.TIME_UNSET) 0L else duration.coerceAtLeast(0L),
                )
            }
            delay(if (isPlaying) 250L else 500L)
        }
    }

/** Keeps the screen awake while [enabled] (video is playing), and releases it when the player closes. */
@Composable
fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}