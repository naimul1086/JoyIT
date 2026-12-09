package com.example.joyit.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

enum class JoyTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Home("home", "Home", Icons.Rounded.Home),
    Albums("albums", "Albums", Icons.Rounded.VideoLibrary),
    Audio("audio", "Audio", Icons.Rounded.LibraryMusic),
    Settings("settings", "Settings", Icons.Rounded.Settings),
}