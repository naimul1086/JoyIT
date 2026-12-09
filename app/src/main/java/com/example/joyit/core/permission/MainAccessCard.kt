package com.example.joyit.core.permission

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassCard
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Asks for media access ([partial] = false) or for full access after the user picked only some videos. */
@Composable
fun MediaAccessCard(
    partial: Boolean,
    onPermissionResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { onPermissionResult() }

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (partial) "Limited access" else "Allow media access",
            style = JoyTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        Text(
            text = if (partial) {
                "Only the videos you selected are visible."
            } else {
                "JoyIT needs permission to find the videos and music on your device."
            },
            style = JoyTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
        GlassButton(
            text = if (partial) "Allow full access" else "Allow access",
            onClick = { launcher.launch(MediaPermissions.required()) },
        )
        if (!partial) {
            GlassButton(
                text = "Open settings",
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}