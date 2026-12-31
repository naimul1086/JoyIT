package com.example.joyit.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Visual animation style for playback progress bars across JoyIT. */
enum class SeekBarStyle(val title: String) {
    CLASSIC("Classic"),
    WAVY("Wavy"),
    FLUID_WAVE("Fluid Wave"),
    WAVEFORM("Waveform"),
    SHIMMER("Shimmer"),
}

val CrossfadeSecondOptions: List<Int> = listOf(0, 2, 5, 8, 12)

/** User-customizable Now Playing controls, progress bar & playback transition preferences. */
data class PlayerControlsPrefs(
    val seekBarStyle: SeekBarStyle = SeekBarStyle.CLASSIC,
    val showShuffle: Boolean = true,
    val showRepeat: Boolean = true,
    val showFavorite: Boolean = true,
    val showVolumeSlider: Boolean = true,
    val showLyricsLine: Boolean = true,
    val dynamicWidgetColor: Boolean = true,
    val seekSkipSeconds: Int = 10,
    val gaplessEnabled: Boolean = true,
    val crossfadeSeconds: Int = 0,
)

/**
 * Offline SharedPreferences-backed reactive store for Player Controls, Progress Bar styling,
 * Gapless playback & Crossfade transitions.
 */
object PlayerControlsStore {
    private const val PREFS_NAME = "joyit_player_controls"
    private const val KEY_SEEK_STYLE = "seek_bar_style"
    private const val KEY_SHOW_SHUFFLE = "show_shuffle"
    private const val KEY_SHOW_REPEAT = "show_repeat"
    private const val KEY_SHOW_FAVORITE = "show_favorite"
    private const val KEY_SHOW_VOLUME = "show_volume_slider"
    private const val KEY_SHOW_LYRICS_LINE = "show_lyrics_line"
    private const val KEY_DYNAMIC_WIDGET = "dynamic_widget_color"
    private const val KEY_SKIP_SECONDS = "seek_skip_seconds"
    private const val KEY_GAPLESS_ENABLED = "gapless_enabled"
    private const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"

    @Volatile
    private var loaded = false

    private val _prefs = MutableStateFlow(PlayerControlsPrefs())
    val prefs: StateFlow<PlayerControlsPrefs> = _prefs.asStateFlow()

    fun ensureLoaded(context: Context): PlayerControlsPrefs {
        if (loaded) return _prefs.value
        synchronized(this) {
            if (!loaded) {
                val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val styleName = p.getString(KEY_SEEK_STYLE, SeekBarStyle.CLASSIC.name)
                val style = SeekBarStyle.entries.firstOrNull { it.name == styleName } ?: SeekBarStyle.CLASSIC
                _prefs.value = PlayerControlsPrefs(
                    seekBarStyle = style,
                    showShuffle = p.getBoolean(KEY_SHOW_SHUFFLE, true),
                    showRepeat = p.getBoolean(KEY_SHOW_REPEAT, true),
                    showFavorite = p.getBoolean(KEY_SHOW_FAVORITE, true),
                    showVolumeSlider = p.getBoolean(KEY_SHOW_VOLUME, true),
                    showLyricsLine = p.getBoolean(KEY_SHOW_LYRICS_LINE, true),
                    dynamicWidgetColor = p.getBoolean(KEY_DYNAMIC_WIDGET, true),
                    seekSkipSeconds = p.getInt(KEY_SKIP_SECONDS, 10).coerceIn(5, 30),
                    gaplessEnabled = p.getBoolean(KEY_GAPLESS_ENABLED, true),
                    crossfadeSeconds = p.getInt(KEY_CROSSFADE_SECONDS, 0).coerceIn(0, 12),
                )
                loaded = true
            }
        }
        return _prefs.value
    }

    private fun update(context: Context, transform: (PlayerControlsPrefs) -> PlayerControlsPrefs) {
        val current = ensureLoaded(context)
        val next = transform(current)
        _prefs.value = next
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SEEK_STYLE, next.seekBarStyle.name)
            .putBoolean(KEY_SHOW_SHUFFLE, next.showShuffle)
            .putBoolean(KEY_SHOW_REPEAT, next.showRepeat)
            .putBoolean(KEY_SHOW_FAVORITE, next.showFavorite)
            .putBoolean(KEY_SHOW_VOLUME, next.showVolumeSlider)
            .putBoolean(KEY_SHOW_LYRICS_LINE, next.showLyricsLine)
            .putBoolean(KEY_DYNAMIC_WIDGET, next.dynamicWidgetColor)
            .putInt(KEY_SKIP_SECONDS, next.seekSkipSeconds)
            .putBoolean(KEY_GAPLESS_ENABLED, next.gaplessEnabled)
            .putInt(KEY_CROSSFADE_SECONDS, next.crossfadeSeconds)
            .apply()
    }

    fun setSeekBarStyle(context: Context, style: SeekBarStyle) =
        update(context) { it.copy(seekBarStyle = style) }

    fun setShowShuffle(context: Context, show: Boolean) =
        update(context) { it.copy(showShuffle = show) }

    fun setShowRepeat(context: Context, show: Boolean) =
        update(context) { it.copy(showRepeat = show) }

    fun setShowFavorite(context: Context, show: Boolean) =
        update(context) { it.copy(showFavorite = show) }

    fun setShowVolumeSlider(context: Context, show: Boolean) =
        update(context) { it.copy(showVolumeSlider = show) }

    fun setShowLyricsLine(context: Context, show: Boolean) =
        update(context) { it.copy(showLyricsLine = show) }

    fun setDynamicWidgetColor(context: Context, enabled: Boolean) =
        update(context) { it.copy(dynamicWidgetColor = enabled) }

    fun setSeekSkipSeconds(context: Context, seconds: Int) =
        update(context) { it.copy(seekSkipSeconds = seconds.coerceIn(5, 30)) }

    fun setGaplessEnabled(context: Context, enabled: Boolean) =
        update(context) { it.copy(gaplessEnabled = enabled) }

    fun setCrossfadeSeconds(context: Context, seconds: Int) =
        update(context) { it.copy(crossfadeSeconds = seconds.coerceIn(0, 12)) }
}