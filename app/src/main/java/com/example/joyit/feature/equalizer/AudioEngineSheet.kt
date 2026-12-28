package com.example.joyit.feature.equalizer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.service.playback.EqualizerState

private const val TAB_SYSTEM_EQ = 0
private const val TAB_HIRES = 1

/**
 * Side-by-side container allowing instant switching between JoyIT's
 * new 64-bit Hi-Res Audio Engine ([HiResAudioPanel]) and the legacy
 * system AudioFx equalizer with live spectrum ([EqualizerPanel]).
 */
@Composable
fun AudioEngineSheet(
    eqState: EqualizerState,
    onEqEnabledChange: (Boolean) -> Unit,
    onEqBandChange: (index: Int, levelMb: Int) -> Unit,
    onEqPreset: (Int) -> Unit,
    onEqBass: (Int) -> Unit,
    onEqVirtualizer: (Int) -> Unit,
    onEqReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = TAB_SYSTEM_EQ,
) {
    var selectedTab by rememberSaveable {
        mutableIntStateOf(initialTab.coerceIn(TAB_SYSTEM_EQ, TAB_HIRES))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        val panelTopClearance = if (landscape) 52.dp else 56.dp

        Crossfade(
            targetState = selectedTab,
            animationSpec = tween(durationMillis = 180),
            label = "audioEngineTab",
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = panelTopClearance),
        ) { tab ->
            when (tab) {
                TAB_HIRES -> HiResAudioPanel(
                    onDismiss = onDismiss,
                    onSwitchToSystemEq = { selectedTab = TAB_SYSTEM_EQ },
                )
                else -> EqualizerPanel(
                    state = eqState,
                    onEnabledChange = onEqEnabledChange,
                    onBandChange = onEqBandChange,
                    onPreset = onEqPreset,
                    onBass = onEqBass,
                    onVirtualizer = onEqVirtualizer,
                    onReset = onEqReset,
                    onDismiss = onDismiss,
                )
            }
        }

        // Theme-synced floating tab switcher (Liquid Glass / Neumorph / Nothing UI).
        Box(
            modifier = Modifier
                .align(if (landscape) Alignment.TopEnd else Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(
                    top = 8.dp,
                    start = 14.dp,
                    end = 14.dp,
                )
                .widthIn(max = if (landscape) 320.dp else 300.dp)
                .fillMaxWidth()
                .zIndex(2f),
        ) {
            GlassSegmentedControl(
                options = listOf("System EQ", "Hi-Res 64-bit"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}