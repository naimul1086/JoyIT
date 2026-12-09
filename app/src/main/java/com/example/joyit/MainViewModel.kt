package com.example.joyit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.joyit.core.designsystem.theme.JoyColorPreset
import com.example.joyit.core.designsystem.theme.JoyUiStyle
import com.example.joyit.core.designsystem.theme.ThemeMode
import com.example.joyit.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode?> = preferences.themeMode
        .map<ThemeMode, ThemeMode?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val uiStyle: StateFlow<JoyUiStyle> = preferences.uiStyle
        .stateIn(viewModelScope, SharingStarted.Eagerly, JoyUiStyle.NEUMORPH)

    val lightThemePreset: StateFlow<JoyColorPreset> = preferences.lightThemePreset
        .stateIn(viewModelScope, SharingStarted.Eagerly, JoyColorPreset.CORAL_STUDIO)

    val darkThemePreset: StateFlow<JoyColorPreset> = preferences.darkThemePreset
        .stateIn(viewModelScope, SharingStarted.Eagerly, JoyColorPreset.CORAL_STUDIO)

    val lightAccentPreset: StateFlow<JoyColorPreset?> = preferences.lightAccentPreset
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val darkAccentPreset: StateFlow<JoyColorPreset?> = preferences.darkAccentPreset
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val permissionsRequested: StateFlow<Boolean?> = preferences.permissionsRequested
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setUiStyle(style: JoyUiStyle) {
        viewModelScope.launch { preferences.setUiStyle(style) }
    }

    fun setLightThemePreset(preset: JoyColorPreset) {
        viewModelScope.launch { preferences.setLightThemePreset(preset) }
    }

    fun setDarkThemePreset(preset: JoyColorPreset) {
        viewModelScope.launch { preferences.setDarkThemePreset(preset) }
    }

    fun setLightAccentPreset(preset: JoyColorPreset?) {
        viewModelScope.launch { preferences.setLightAccentPreset(preset) }
    }

    fun setDarkAccentPreset(preset: JoyColorPreset?) {
        viewModelScope.launch { preferences.setDarkAccentPreset(preset) }
    }

    fun resetThemeColors() {
        viewModelScope.launch { preferences.resetThemeColors(uiStyle.value) }
    }

    fun markPermissionsRequested() {
        viewModelScope.launch { preferences.setPermissionsRequested() }
    }
}