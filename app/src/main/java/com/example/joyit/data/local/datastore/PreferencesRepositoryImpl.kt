package com.example.joyit.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyFontPreset
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.domain.model.AlbumPrefs
import com.example.joyit.domain.model.AudioPrefs
import com.example.joyit.domain.model.LibraryPrefs
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.domain.model.SubtitleBackground
import com.example.joyit.domain.model.SubtitlePosition
import com.example.joyit.domain.model.SubtitlePrefs
import com.example.joyit.domain.model.SubtitleSize
import com.example.joyit.domain.model.SubtitleTextColor
import com.example.joyit.domain.model.VideoSort
import com.example.joyit.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : PreferencesRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val FONT_PRESET = stringPreferencesKey("font_preset")
        val NOW_PLAYING_STYLE = stringPreferencesKey("now_playing_artwork_style")
        val LIGHT_THEME_PRESET = stringPreferencesKey("light_theme_preset")
        val DARK_THEME_PRESET = stringPreferencesKey("dark_theme_preset")
        val LIGHT_ACCENT_PRESET = stringPreferencesKey("light_accent_preset")
        val DARK_ACCENT_PRESET = stringPreferencesKey("dark_accent_preset")
        val SAVED_STD_LIGHT_THEME = stringPreferencesKey("saved_std_light_theme_preset")
        val SAVED_STD_DARK_THEME = stringPreferencesKey("saved_std_dark_theme_preset")
        val SAVED_STD_LIGHT_ACCENT = stringPreferencesKey("saved_std_light_accent_preset")
        val SAVED_STD_DARK_ACCENT = stringPreferencesKey("saved_std_dark_accent_preset")
        val LIBRARY_SORT = stringPreferencesKey("library_sort")
        val LIBRARY_ASCENDING = booleanPreferencesKey("library_ascending")
        val LIBRARY_GRID = booleanPreferencesKey("library_grid")
        val ALBUM_SORT = stringPreferencesKey("album_sort")
        val ALBUM_ASCENDING = booleanPreferencesKey("album_ascending")
        val ALBUM_GRID = booleanPreferencesKey("album_grid")
        val AUDIO_SORT = stringPreferencesKey("audio_sort")
        val AUDIO_ASCENDING = booleanPreferencesKey("audio_ascending")
        val SUBTITLE_SIZE = stringPreferencesKey("subtitle_size")
        val SUBTITLE_COLOR = stringPreferencesKey("subtitle_color")
        val SUBTITLE_BACKGROUND = stringPreferencesKey("subtitle_background")
        val SUBTITLE_POSITION = stringPreferencesKey("subtitle_position")
        val PERMISSIONS_REQUESTED = booleanPreferencesKey("permissions_requested")
    }

    private val data: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val themeMode: Flow<ThemeMode> =
        data.map { it.readTheme() }.distinctUntilChanged()

    override val uiStyle: Flow<JoyUiStyle> =
        data.map { enumOrDefault(it[Keys.UI_STYLE], JoyUiStyle.NEUMORPH) }.distinctUntilChanged()

    override val fontPreset: Flow<JoyFontPreset> =
        data.map { enumOrDefault(it[Keys.FONT_PRESET], JoyFontPreset.SYSTEM) }.distinctUntilChanged()

    override val nowPlayingStyle: Flow<NowPlayingArtworkStyle> =
        data.map { enumOrDefault(it[Keys.NOW_PLAYING_STYLE], NowPlayingArtworkStyle.CLASSIC) }.distinctUntilChanged()

    override val lightThemePreset: Flow<JoyColorPreset> =
        data.map { enumOrDefault(it[Keys.LIGHT_THEME_PRESET], JoyColorPreset.CORAL_STUDIO) }.distinctUntilChanged()

    override val darkThemePreset: Flow<JoyColorPreset> =
        data.map { enumOrDefault(it[Keys.DARK_THEME_PRESET], JoyColorPreset.CORAL_STUDIO) }.distinctUntilChanged()

    override val lightAccentPreset: Flow<JoyColorPreset?> =
        data.map { enumOrNull<JoyColorPreset>(it[Keys.LIGHT_ACCENT_PRESET]) }.distinctUntilChanged()

    override val darkAccentPreset: Flow<JoyColorPreset?> =
        data.map { enumOrNull<JoyColorPreset>(it[Keys.DARK_ACCENT_PRESET]) }.distinctUntilChanged()

    override val libraryPrefs: Flow<LibraryPrefs> =
        data.map { it.readLibrary() }.distinctUntilChanged()

    override val albumPrefs: Flow<AlbumPrefs> =
        data.map { it.readAlbums() }.distinctUntilChanged()

    override val audioPrefs: Flow<AudioPrefs> =
        data.map { it.readAudio() }.distinctUntilChanged()

    override val subtitlePrefs: Flow<SubtitlePrefs> =
        data.map { it.readSubtitles() }.distinctUntilChanged()

    override val permissionsRequested: Flow<Boolean> =
        data.map { it[Keys.PERMISSIONS_REQUESTED] ?: false }.distinctUntilChanged()

    override suspend fun setPermissionsRequested() {
        dataStore.edit { it[Keys.PERMISSIONS_REQUESTED] = true }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME] = mode.name }
    }

    override suspend fun setFontPreset(preset: JoyFontPreset) {
        dataStore.edit { it[Keys.FONT_PRESET] = preset.name }
    }

    override suspend fun setNowPlayingStyle(style: NowPlayingArtworkStyle) {
        dataStore.edit { it[Keys.NOW_PLAYING_STYLE] = style.name }
    }

    override suspend fun setUiStyle(style: JoyUiStyle) {
        dataStore.edit { prefs ->
            val prevStyle = enumOrDefault(prefs[Keys.UI_STYLE], JoyUiStyle.NEUMORPH)
            val nothingRed = nothingRedPreset()
            prefs[Keys.UI_STYLE] = style.name

            if (style == JoyUiStyle.NOTHING) {
                if (prevStyle != JoyUiStyle.NOTHING) {
                    val curLight = enumOrNull<JoyColorPreset>(prefs[Keys.LIGHT_THEME_PRESET])
                    val curDark = enumOrNull<JoyColorPreset>(prefs[Keys.DARK_THEME_PRESET])
                    val curLightAccent = enumOrNull<JoyColorPreset>(prefs[Keys.LIGHT_ACCENT_PRESET])
                    val curDarkAccent = enumOrNull<JoyColorPreset>(prefs[Keys.DARK_ACCENT_PRESET])

                    if (curLight != null && !isNothingPreset(curLight)) {
                        prefs[Keys.SAVED_STD_LIGHT_THEME] = curLight.name
                    }
                    if (curDark != null && !isNothingPreset(curDark)) {
                        prefs[Keys.SAVED_STD_DARK_THEME] = curDark.name
                    }
                    if (curLightAccent != null && !isNothingPreset(curLightAccent)) {
                        prefs[Keys.SAVED_STD_LIGHT_ACCENT] = curLightAccent.name
                    } else {
                        prefs.remove(Keys.SAVED_STD_LIGHT_ACCENT)
                    }
                    if (curDarkAccent != null && !isNothingPreset(curDarkAccent)) {
                        prefs[Keys.SAVED_STD_DARK_ACCENT] = curDarkAccent.name
                    } else {
                        prefs.remove(Keys.SAVED_STD_DARK_ACCENT)
                    }
                }
                prefs[Keys.LIGHT_THEME_PRESET] = nothingRed.name
                prefs[Keys.DARK_THEME_PRESET] = nothingRed.name
                prefs.remove(Keys.LIGHT_ACCENT_PRESET)
                prefs.remove(Keys.DARK_ACCENT_PRESET)
            } else {
                val fallbackPreset = if (style == JoyUiStyle.NEUMORPH) {
                    JoyColorPreset.CORAL_STUDIO
                } else {
                    JoyColorPreset.ROYAL_VIOLET
                }
                val curLight = enumOrNull<JoyColorPreset>(prefs[Keys.LIGHT_THEME_PRESET])
                val curDark = enumOrNull<JoyColorPreset>(prefs[Keys.DARK_THEME_PRESET])
                val curLightAccent = enumOrNull<JoyColorPreset>(prefs[Keys.LIGHT_ACCENT_PRESET])
                val curDarkAccent = enumOrNull<JoyColorPreset>(prefs[Keys.DARK_ACCENT_PRESET])

                val comingFromNothing = prevStyle == JoyUiStyle.NOTHING ||
                        (curLight != null && isNothingPreset(curLight)) ||
                        (curDark != null && isNothingPreset(curDark))

                if (comingFromNothing) {
                    val savedLight = enumOrNull<JoyColorPreset>(prefs[Keys.SAVED_STD_LIGHT_THEME])
                        ?.takeUnless(::isNothingPreset) ?: fallbackPreset
                    val savedDark = enumOrNull<JoyColorPreset>(prefs[Keys.SAVED_STD_DARK_THEME])
                        ?.takeUnless(::isNothingPreset) ?: fallbackPreset
                    val savedLightAccent = enumOrNull<JoyColorPreset>(prefs[Keys.SAVED_STD_LIGHT_ACCENT])
                        ?.takeUnless(::isNothingPreset)
                    val savedDarkAccent = enumOrNull<JoyColorPreset>(prefs[Keys.SAVED_STD_DARK_ACCENT])
                        ?.takeUnless(::isNothingPreset)

                    prefs[Keys.LIGHT_THEME_PRESET] = savedLight.name
                    prefs[Keys.DARK_THEME_PRESET] = savedDark.name
                    if (savedLightAccent != null) prefs[Keys.LIGHT_ACCENT_PRESET] = savedLightAccent.name
                    else prefs.remove(Keys.LIGHT_ACCENT_PRESET)
                    if (savedDarkAccent != null) prefs[Keys.DARK_ACCENT_PRESET] = savedDarkAccent.name
                    else prefs.remove(Keys.DARK_ACCENT_PRESET)
                } else {
                    if (curLight == null) prefs[Keys.LIGHT_THEME_PRESET] = fallbackPreset.name
                    if (curDark == null) prefs[Keys.DARK_THEME_PRESET] = fallbackPreset.name
                    if (curLightAccent != null && isNothingPreset(curLightAccent)) {
                        prefs.remove(Keys.LIGHT_ACCENT_PRESET)
                    }
                    if (curDarkAccent != null && isNothingPreset(curDarkAccent)) {
                        prefs.remove(Keys.DARK_ACCENT_PRESET)
                    }
                }
            }
        }
    }

    override suspend fun setLightThemePreset(preset: JoyColorPreset) {
        dataStore.edit { prefs ->
            prefs[Keys.LIGHT_THEME_PRESET] = preset.name
            if (!isNothingPreset(preset)) prefs[Keys.SAVED_STD_LIGHT_THEME] = preset.name
        }
    }

    override suspend fun setDarkThemePreset(preset: JoyColorPreset) {
        dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME_PRESET] = preset.name
            if (!isNothingPreset(preset)) prefs[Keys.SAVED_STD_DARK_THEME] = preset.name
        }
    }

    override suspend fun setLightAccentPreset(preset: JoyColorPreset?) {
        dataStore.edit { prefs ->
            if (preset == null) {
                prefs.remove(Keys.LIGHT_ACCENT_PRESET)
                prefs.remove(Keys.SAVED_STD_LIGHT_ACCENT)
            } else {
                prefs[Keys.LIGHT_ACCENT_PRESET] = preset.name
                if (!isNothingPreset(preset)) prefs[Keys.SAVED_STD_LIGHT_ACCENT] = preset.name
            }
        }
    }

    override suspend fun setDarkAccentPreset(preset: JoyColorPreset?) {
        dataStore.edit { prefs ->
            if (preset == null) {
                prefs.remove(Keys.DARK_ACCENT_PRESET)
                prefs.remove(Keys.SAVED_STD_DARK_ACCENT)
            } else {
                prefs[Keys.DARK_ACCENT_PRESET] = preset.name
                if (!isNothingPreset(preset)) prefs[Keys.SAVED_STD_DARK_ACCENT] = preset.name
            }
        }
    }

    override suspend fun resetThemeColors(uiStyle: JoyUiStyle) {
        val defaultPreset = when (uiStyle) {
            JoyUiStyle.NOTHING -> nothingRedPreset()
            JoyUiStyle.NEUMORPH -> JoyColorPreset.CORAL_STUDIO
            JoyUiStyle.GLASS -> JoyColorPreset.ROYAL_VIOLET
        }
        dataStore.edit { prefs ->
            prefs[Keys.LIGHT_THEME_PRESET] = defaultPreset.name
            prefs[Keys.DARK_THEME_PRESET] = defaultPreset.name
            prefs.remove(Keys.LIGHT_ACCENT_PRESET)
            prefs.remove(Keys.DARK_ACCENT_PRESET)
            if (uiStyle != JoyUiStyle.NOTHING) {
                prefs[Keys.SAVED_STD_LIGHT_THEME] = defaultPreset.name
                prefs[Keys.SAVED_STD_DARK_THEME] = defaultPreset.name
                prefs.remove(Keys.SAVED_STD_LIGHT_ACCENT)
                prefs.remove(Keys.SAVED_STD_DARK_ACCENT)
            }
        }
    }

    override suspend fun updateLibraryPrefs(transform: (LibraryPrefs) -> LibraryPrefs) {
        dataStore.edit { prefs ->
            val next = transform(prefs.readLibrary())
            prefs[Keys.LIBRARY_SORT] = next.sort.name
            prefs[Keys.LIBRARY_ASCENDING] = next.ascending
            prefs[Keys.LIBRARY_GRID] = next.grid
        }
    }

    override suspend fun updateAlbumPrefs(transform: (AlbumPrefs) -> AlbumPrefs) {
        dataStore.edit { prefs ->
            val next = transform(prefs.readAlbums())
            prefs[Keys.ALBUM_SORT] = next.sort.name
            prefs[Keys.ALBUM_ASCENDING] = next.ascending
            prefs[Keys.ALBUM_GRID] = next.grid
        }
    }

    override suspend fun updateAudioPrefs(transform: (AudioPrefs) -> AudioPrefs) {
        dataStore.edit { prefs ->
            val next = transform(prefs.readAudio())
            prefs[Keys.AUDIO_SORT] = next.sort.name
            prefs[Keys.AUDIO_ASCENDING] = next.ascending
        }
    }

    override suspend fun updateSubtitlePrefs(transform: (SubtitlePrefs) -> SubtitlePrefs) {
        dataStore.edit { prefs ->
            val next = transform(prefs.readSubtitles())
            prefs[Keys.SUBTITLE_SIZE] = next.size.name
            prefs[Keys.SUBTITLE_COLOR] = next.color.name
            prefs[Keys.SUBTITLE_BACKGROUND] = next.background.name
            prefs[Keys.SUBTITLE_POSITION] = next.position.name
        }
    }

    private fun isNothingPreset(preset: JoyColorPreset): Boolean =
        preset.name.contains("NOTHING", ignoreCase = true) ||
                preset.title.contains("Nothing", ignoreCase = true)

    private fun nothingRedPreset(): JoyColorPreset =
        JoyColorPreset.entries.firstOrNull { isNothingPreset(it) } ?: JoyColorPreset.CRIMSON_RUBY

    private fun Preferences.readTheme(): ThemeMode =
        enumOrDefault(this[Keys.THEME], ThemeMode.SYSTEM)

    private fun Preferences.readLibrary() = LibraryPrefs(
        sort = enumOrDefault(this[Keys.LIBRARY_SORT], VideoSort.DATE_ADDED),
        ascending = this[Keys.LIBRARY_ASCENDING] ?: false,
        grid = this[Keys.LIBRARY_GRID] ?: true,
    )

    private fun Preferences.readAlbums() = AlbumPrefs(
        sort = enumOrDefault(this[Keys.ALBUM_SORT], VideoSort.DATE_ADDED),
        ascending = this[Keys.ALBUM_ASCENDING] ?: false,
        grid = this[Keys.ALBUM_GRID] ?: true,
    )

    private fun Preferences.readAudio() = AudioPrefs(
        sort = enumOrDefault(this[Keys.AUDIO_SORT], VideoSort.DATE_ADDED),
        ascending = this[Keys.AUDIO_ASCENDING] ?: false,
    )

    private fun Preferences.readSubtitles() = SubtitlePrefs(
        size = enumOrDefault(this[Keys.SUBTITLE_SIZE], SubtitleSize.MEDIUM),
        color = enumOrDefault(this[Keys.SUBTITLE_COLOR], SubtitleTextColor.THEME),
        background = enumOrDefault(this[Keys.SUBTITLE_BACKGROUND], SubtitleBackground.OUTLINE),
        position = enumOrDefault(this[Keys.SUBTITLE_POSITION], SubtitlePosition.NORMAL),
    )
}

private inline fun <reified E : Enum<E>> enumOrDefault(name: String?, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default

private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
    if (name == null) null else enumValues<E>().firstOrNull { it.name == name }