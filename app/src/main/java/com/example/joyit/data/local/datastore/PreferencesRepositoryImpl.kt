package com.example.joyit.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.domain.model.AlbumPrefs
import com.example.joyit.domain.model.AudioPrefs
import com.example.joyit.domain.model.LibraryPrefs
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
        val LIGHT_THEME_PRESET = stringPreferencesKey("light_theme_preset")
        val DARK_THEME_PRESET = stringPreferencesKey("dark_theme_preset")
        val LIGHT_ACCENT_PRESET = stringPreferencesKey("light_accent_preset")
        val DARK_ACCENT_PRESET = stringPreferencesKey("dark_accent_preset")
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

    override suspend fun setUiStyle(style: JoyUiStyle) {
        dataStore.edit { prefs ->
            prefs[Keys.UI_STYLE] = style.name
            if (style == JoyUiStyle.NEUMORPH &&
                prefs[Keys.LIGHT_THEME_PRESET] == null &&
                prefs[Keys.DARK_THEME_PRESET] == null
            ) {
                prefs[Keys.LIGHT_THEME_PRESET] = JoyColorPreset.CORAL_STUDIO.name
                prefs[Keys.DARK_THEME_PRESET] = JoyColorPreset.CORAL_STUDIO.name
            }
        }
    }

    override suspend fun setLightThemePreset(preset: JoyColorPreset) {
        dataStore.edit { it[Keys.LIGHT_THEME_PRESET] = preset.name }
    }

    override suspend fun setDarkThemePreset(preset: JoyColorPreset) {
        dataStore.edit { it[Keys.DARK_THEME_PRESET] = preset.name }
    }

    override suspend fun setLightAccentPreset(preset: JoyColorPreset?) {
        dataStore.edit { prefs ->
            if (preset == null) prefs.remove(Keys.LIGHT_ACCENT_PRESET)
            else prefs[Keys.LIGHT_ACCENT_PRESET] = preset.name
        }
    }

    override suspend fun setDarkAccentPreset(preset: JoyColorPreset?) {
        dataStore.edit { prefs ->
            if (preset == null) prefs.remove(Keys.DARK_ACCENT_PRESET)
            else prefs[Keys.DARK_ACCENT_PRESET] = preset.name
        }
    }

    override suspend fun resetThemeColors(uiStyle: JoyUiStyle) {
        val defaultPreset = if (uiStyle == JoyUiStyle.NEUMORPH) {
            JoyColorPreset.CORAL_STUDIO
        } else {
            JoyColorPreset.ROYAL_VIOLET
        }
        dataStore.edit { prefs ->
            prefs[Keys.LIGHT_THEME_PRESET] = defaultPreset.name
            prefs[Keys.DARK_THEME_PRESET] = defaultPreset.name
            prefs.remove(Keys.LIGHT_ACCENT_PRESET)
            prefs.remove(Keys.DARK_ACCENT_PRESET)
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