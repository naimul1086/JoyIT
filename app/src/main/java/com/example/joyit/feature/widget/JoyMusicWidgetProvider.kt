package com.example.joyit.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.joyit.MainActivity
import com.example.joyit.R
import com.example.joyit.core.designsystem.theme.JoyColors
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.image.AudioArtworkLoader
import com.example.joyit.data.local.PlayerControlsStore
import com.example.joyit.service.playback.PlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val WIDGET_PREFS = "joyit_widget_state"
private const val KEY_TITLE = "title"
private const val KEY_SUBTITLE = "subtitle"
private const val KEY_URI = "uri"
private const val KEY_PLAYING = "is_playing"
private const val KEY_UI_STYLE = "ui_style"
private const val KEY_IS_LIGHT = "is_light"
private const val KEY_ACCENT = "accent_argb"
private const val KEY_SURFACE = "surface_argb"
private const val KEY_BORDER = "border_argb"
private const val KEY_INK_PRIMARY = "ink_primary_argb"
private const val KEY_INK_SECONDARY = "ink_secondary_argb"
private const val KEY_ON_ACCENT = "on_accent_argb"

private const val ACTION_PLAY_PAUSE = "com.example.joyit.widget.ACTION_PLAY_PAUSE"
private const val ACTION_PREV = "com.example.joyit.widget.ACTION_PREV"
private const val ACTION_NEXT = "com.example.joyit.widget.ACTION_NEXT"

object JoyMusicWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun syncTheme(context: Context, colors: JoyColors) {
        val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
        val surface = when {
            colors.isNothing -> colors.nothingSurface
            colors.isNeumorph -> colors.neuSurface
            else -> colors.backgroundSecondary
        }
        val border = when {
            colors.isNothing -> colors.nothingBorder
            else -> colors.glassBorder
        }
        val onAccent = if (accent.luminance() > 0.65f) 0xFF111111.toInt() else Color.WHITE

        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_UI_STYLE, colors.uiStyle.name)
            .putBoolean(KEY_IS_LIGHT, colors.isLight)
            .putInt(KEY_ACCENT, accent.toArgb())
            .putInt(KEY_SURFACE, surface.toArgb())
            .putInt(KEY_BORDER, border.toArgb())
            .putInt(KEY_INK_PRIMARY, colors.textPrimary.toArgb())
            .putInt(KEY_INK_SECONDARY, colors.textSecondary.toArgb())
            .putInt(KEY_ON_ACCENT, onAccent)
            .apply()

        refreshAllAsync(context)
    }

    fun updatePlayback(context: Context, player: Player) {
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata
        val title = meta?.title?.toString()?.takeIf { it.isNotBlank() }
            ?: meta?.displayTitle?.toString()?.takeIf { it.isNotBlank() }
            ?: "Tap to play music"
        val subtitle = meta?.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: meta?.albumTitle?.toString()?.takeIf { it.isNotBlank() }
            ?: "JoyIT Hi-Res Studio"
        val uri = (item?.localConfiguration?.uri ?: meta?.artworkUri)?.toString().orEmpty()
        val playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED && item != null

        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, title)
            .putString(KEY_SUBTITLE, subtitle)
            .putString(KEY_URI, uri)
            .putBoolean(KEY_PLAYING, playing)
            .apply()

        refreshAllAsync(context)
    }

    fun updatePlaybackPaused(context: Context) {
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_PLAYING, false)
            .apply()
        refreshAllAsync(context)
    }

    fun refreshAllAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            refreshAllBlocking(appContext)
        }
    }

    internal fun refreshAllBlocking(context: Context, explicitIds: IntArray? = null) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = explicitIds ?: manager.getAppWidgetIds(
            ComponentName(context, JoyMusicWidgetProvider::class.java),
        )
        if (ids.isEmpty()) return

        val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val styleName = prefs.getString(KEY_UI_STYLE, JoyUiStyle.NEUMORPH.name) ?: JoyUiStyle.NEUMORPH.name
        val isLight = prefs.getBoolean(KEY_IS_LIGHT, false)
        val baseAccentArgb = prefs.getInt(KEY_ACCENT, 0xFFB79CFF.toInt())
        val surfaceArgb = prefs.getInt(
            KEY_SURFACE,
            when {
                styleName == "NOTHING" && isLight -> 0xFFFFFFFF.toInt()
                styleName == "NOTHING" -> 0xFF141418.toInt()
                isLight -> 0xFFE6E9EF.toInt()
                else -> 0xFF181C26.toInt()
            },
        )
        val borderArgb = prefs.getInt(KEY_BORDER, if (isLight) 0xFFD9D9DF.toInt() else 0xFF34343E.toInt())
        val inkPrimary = prefs.getInt(KEY_INK_PRIMARY, if (isLight) 0xFF181820.toInt() else Color.WHITE)
        val inkSecondary = prefs.getInt(KEY_INK_SECONDARY, if (isLight) 0xFF5D6270.toInt() else 0xFFAAB2C4.toInt())
        val baseOnAccent = prefs.getInt(KEY_ON_ACCENT, Color.WHITE)

        val title = prefs.getString(KEY_TITLE, "Tap to play music") ?: "Tap to play music"
        val subtitle = prefs.getString(KEY_SUBTITLE, "JoyIT Hi-Res Studio") ?: "JoyIT Hi-Res Studio"
        val uriStr = prefs.getString(KEY_URI, "").orEmpty()
        val isPlaying = prefs.getBoolean(KEY_PLAYING, false)

        val rawArt = if (uriStr.isNotBlank()) {
            runCatching { AudioArtworkLoader.load(context, uriStr.toUri(), null, 240) }.getOrNull()
        } else {
            null
        }

        val dynamicEnabled = PlayerControlsStore.ensureLoaded(context).dynamicWidgetColor
        val dynamicAccent = if (dynamicEnabled && rawArt != null) {
            JoyMusicWidgetRenderer.extractAccentColor(rawArt, isLight)
        } else {
            null
        }
        val accentArgb = dynamicAccent ?: baseAccentArgb
        val onAccent = if (dynamicAccent != null) {
            JoyMusicWidgetRenderer.readableOnColor(dynamicAccent)
        } else {
            baseOnAccent
        }
        val bgBitmap = JoyMusicWidgetRenderer.renderCardBackground(
            styleName = styleName,
            isLight = isLight,
            accentArgb = accentArgb,
            surfaceArgb = surfaceArgb,
            borderArgb = borderArgb,
        )
        val artBitmap = JoyMusicWidgetRenderer.renderArtworkBitmap(
            src = rawArt,
            styleName = styleName,
            accentArgb = accentArgb,
            surfaceArgb = surfaceArgb,
            isLight = isLight,
        )
        val playBgBitmap = JoyMusicWidgetRenderer.renderPlayPillBackground(
            accentArgb = accentArgb,
            styleName = styleName,
            isLight = isLight,
        )

        val views = RemoteViews(context.packageName, R.layout.widget_joy_music).apply {
            setImageViewBitmap(R.id.widget_bg, bgBitmap)
            setImageViewBitmap(R.id.widget_artwork, artBitmap)
            setImageViewBitmap(R.id.widget_play_bg, playBgBitmap)

            setTextViewText(
                R.id.widget_badge,
                when {
                    styleName == "NOTHING" && isPlaying -> "PLAYING // JOYIT"
                    styleName == "NOTHING" -> "JOYIT // AUDIO"
                    isPlaying -> "NOW PLAYING"
                    else -> "JOYIT STUDIO"
                },
            )
            setTextColor(R.id.widget_badge, accentArgb)

            setTextViewText(R.id.widget_title, title)
            setTextColor(R.id.widget_title, inkPrimary)

            setTextViewText(R.id.widget_subtitle, subtitle)
            setTextColor(R.id.widget_subtitle, inkSecondary)

            setInt(R.id.widget_btn_prev, "setColorFilter", inkPrimary)
            setInt(R.id.widget_btn_next, "setColorFilter", inkPrimary)
            setImageViewResource(
                R.id.widget_btn_play_pause,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            setInt(R.id.widget_btn_play_pause, "setColorFilter", onAccent)

            val launchPending = PendingIntent.getActivity(
                context,
                100,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            setOnClickPendingIntent(R.id.widget_root, launchPending)
            setOnClickPendingIntent(R.id.widget_btn_prev, actionPendingIntent(context, ACTION_PREV, 101))
            setOnClickPendingIntent(R.id.widget_btn_play_pause_wrap, actionPendingIntent(context, ACTION_PLAY_PAUSE, 102))
            setOnClickPendingIntent(R.id.widget_btn_play_pause, actionPendingIntent(context, ACTION_PLAY_PAUSE, 103))
            setOnClickPendingIntent(R.id.widget_btn_next, actionPendingIntent(context, ACTION_NEXT, 104))
        }

        ids.forEach { widgetId ->
            manager.updateAppWidget(widgetId, views)
        }
    }

    private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            reqCode,
            Intent(context, JoyMusicWidgetProvider::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

class JoyMusicWidgetProvider : AppWidgetProvider() {

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = runCatching { goAsync() }.getOrNull()
        ioScope.launch {
            try {
                JoyMusicWidgetUpdater.refreshAllBlocking(context.applicationContext, appWidgetIds)
            } finally {
                pending?.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        val pending = runCatching { goAsync() }.getOrNull()
        ioScope.launch {
            try {
                JoyMusicWidgetUpdater.refreshAllBlocking(context.applicationContext, intArrayOf(appWidgetId))
            } finally {
                pending?.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_PLAY_PAUSE || action == ACTION_PREV || action == ACTION_NEXT) {
            handlePlaybackAction(context.applicationContext, action)
            return
        }
        super.onReceive(context, intent)
    }

    private fun handlePlaybackAction(appContext: Context, action: String) {
        val pending = runCatching { goAsync() }.getOrNull()
        val token = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        future.addListener(
            {
                try {
                    val controller = runCatching { future.get() }.getOrNull()
                    if (controller == null || controller.mediaItemCount == 0) {
                        val openApp = Intent(appContext, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        appContext.startActivity(openApp)
                    } else {
                        when (action) {
                            ACTION_PLAY_PAUSE -> if (controller.isPlaying) controller.pause() else controller.play()
                            ACTION_PREV -> controller.seekToPrevious()
                            ACTION_NEXT -> controller.seekToNext()
                        }
                        JoyMusicWidgetUpdater.updatePlayback(appContext, controller)
                    }
                } finally {
                    MediaController.releaseFuture(future)
                    pending?.finish()
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }
}