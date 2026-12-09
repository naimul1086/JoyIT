package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.ThemeMode

@Composable
private fun GlassShowcase() {
    val colors = JoyTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // A neutral band behind the glass, to make the translucency visible
        Box(
            modifier = Modifier
                .padding(top = 150.dp)
                .fillMaxWidth()
                .height(90.dp)
                .background(colors.textPrimary.copy(alpha = 0.22f)),
        )
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "White Glass",
                    style = JoyTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Milky · Frosted · Soft",
                    style = JoyTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassIconButton(Icons.Rounded.SkipPrevious, "Previous", onClick = {})
                GlassIconButton(Icons.Rounded.PlayArrow, "Play", onClick = {}, size = 64.dp, iconSize = 30.dp)
                GlassIconButton(Icons.Rounded.SkipNext, "Next", onClick = {})
                GlassIconButton(Icons.Rounded.Favorite, "Favorite", onClick = {}, enabled = false)
            }
            GlassButton(text = "Play", icon = Icons.Rounded.PlayArrow, onClick = {})
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun GlassLightPreview() {
    JoyTheme(themeMode = ThemeMode.LIGHT) { GlassShowcase() }
}

@Preview(name = "Dark", showBackground = true, widthDp = 360, heightDp = 420)
@Composable
private fun GlassDarkPreview() {
    JoyTheme(themeMode = ThemeMode.DARK) { GlassShowcase() }
}