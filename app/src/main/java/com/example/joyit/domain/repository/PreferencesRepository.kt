package com.example.joyit.domain.repository

import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyFontPreset
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.domain.model.AlbumPrefs
import com.example.joyit.domain.model.AudioPrefs
import com.example.joyit.domain.model.LibraryPrefs
import com.example.joyit.domain.model.NowPlayingArtworkStyle
import com.example.joyit.domain.model.SubtitlePrefs
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    val themeMode: Flow<ThemeMode>
    val uiStyle: Flow<JoyUiStyle>
    val fontPreset: Flow<JoyFontPreset>
    val nowPlayingStyle: Flow<NowPlayingArtworkStyle>
    val lightThemePreset: Flow<JoyColorPreset>
    val darkThemePreset: Flow<JoyColorPreset>
    val lightAccentPreset: Flow<JoyColorPreset?>
    val darkAccentPreset: Flow<JoyColorPreset?>
    val libraryPrefs: Flow<LibraryPrefs>
    val albumPrefs: Flow<AlbumPrefs>
    val audioPrefs: Flow<AudioPrefs>
    val subtitlePrefs: Flow<SubtitlePrefs>
    val permissionsRequested: Flow<Boolean>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setUiStyle(style: JoyUiStyle)
    suspend fun setFontPreset(preset: JoyFontPreset)
    suspend fun setNowPlayingStyle(style: NowPlayingArtworkStyle)
    suspend fun setLightThemePreset(preset: JoyColorPreset)
    suspend fun setDarkThemePreset(preset: JoyColorPreset)
    suspend fun setLightAccentPreset(preset: JoyColorPreset?)
    suspend fun setDarkAccentPreset(preset: JoyColorPreset?)
    suspend fun resetThemeColors(uiStyle: JoyUiStyle)
    suspend fun setPermissionsRequested()

    suspend fun updateLibraryPrefs(transform: (LibraryPrefs) -> LibraryPrefs)
    suspend fun updateAlbumPrefs(transform: (AlbumPrefs) -> AlbumPrefs)
    suspend fun updateAudioPrefs(transform: (AudioPrefs) -> AudioPrefs)
    suspend fun updateSubtitlePrefs(transform: (SubtitlePrefs) -> SubtitlePrefs)
}