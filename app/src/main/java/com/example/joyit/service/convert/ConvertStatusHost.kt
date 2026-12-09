package com.example.joyit.feature.convert

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.service.convert.ConvertState
import kotlinx.coroutines.delay

/** Floating top status card with live progress of audio extraction / mode export. */
@Composable
fun ConvertStatusHost(modifier: Modifier = Modifier) {
    val viewModel: AudioConvertViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Keep the last message so the card can fade out without flashing empty text.
    var last by remember { mutableStateOf<ConvertState>(ConvertState.Idle) }
    LaunchedEffect(state) {
        if (state !is ConvertState.Idle) last = state
        if (state is ConvertState.Done || state is ConvertState.Failed) {
            delay(4_500)
            viewModel.dismiss()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 64.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = state !is ConvertState.Idle,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
        ) {
            StatusCard(
                state = last,
                onCancel = viewModel::cancel,
                onClose = viewModel::dismiss,
            )
        }
    }
}

@Composable
private fun StatusCard(
    state: ConvertState,
    onCancel: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) JoyAccent.start else JoyAccent.end
    GlassSurface(
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth(),
        shape = JoyTheme.shapes.card,
        fill = colors.backgroundTertiary.copy(alpha = 0.97f),
        elevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val icon = when (state) {
                    is ConvertState.Done -> Icons.Rounded.CheckCircle
                    is ConvertState.Failed -> Icons.Rounded.ErrorOutline
                    is ConvertState.Running -> {
                        if (state.modeLabel != null) Icons.Rounded.AutoAwesome else Icons.Rounded.AudioFile
                    }
                    ConvertState.Idle -> Icons.Rounded.AudioFile
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (state is ConvertState.Failed) colors.iconSecondary else accent,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (state) {
                            is ConvertState.Running -> {
                                state.modeLabel?.let { "Saving $it… ${state.percent}%" }
                                    ?: "Converting to audio… ${state.percent}%"
                            }
                            is ConvertState.Done -> {
                                state.modeLabel?.let { "$it audio saved" } ?: "Audio saved"
                            }
                            is ConvertState.Failed -> "Could not save audio"
                            ConvertState.Idle -> ""
                        },
                        style = JoyTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = when (state) {
                            is ConvertState.Running -> "${state.title}.${state.extension}"
                            is ConvertState.Done -> "${state.title}.${state.extension} · ${state.folder}"
                            is ConvertState.Failed -> state.message
                            ConvertState.Idle -> ""
                        },
                        style = JoyTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .glassClickable(onClick = if (state is ConvertState.Running) onCancel else onClose),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (state is ConvertState.Running) "Cancel" else "Close",
                        tint = colors.iconSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (state is ConvertState.Running) {
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(JoyTheme.shapes.pill)
                        .background(colors.textPrimary.copy(alpha = 0.12f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((state.percent / 100f).coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(JoyTheme.shapes.pill)
                            .background(JoyAccent.brush),
                    )
                }
            }
        }
    }
}