package com.example.joyit.feature.player.components

import android.content.pm.ActivityInfo
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.ui.graphics.vector.ImageVector

/** Screen rotation behaviour. The rotate button cycles through these in order. */
enum class RotationMode(val label: String, val orientation: Int, val icon: ImageVector) {
    /** Follows the phone's sensor, even when the system auto-rotate switch is off. */
    AUTO("Auto rotate", ActivityInfo.SCREEN_ORIENTATION_SENSOR, Icons.Rounded.ScreenRotation),
    LANDSCAPE("Landscape locked", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, Icons.Rounded.ScreenLockLandscape),
    PORTRAIT("Portrait locked", ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT, Icons.Rounded.ScreenLockPortrait),
}

/** Which overlay panel is open on top of the player. */
enum class PlayerPanelType { None, Menu, Speed, Subtitles, Audio, Info, SleepTimer }