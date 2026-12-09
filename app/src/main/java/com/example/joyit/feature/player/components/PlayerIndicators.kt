package com.example.joyit.feature.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.components.GlassProgressIndicator
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private const val DEFAULT_HOLD_MS = 1_500L
private const val RELEASE_HOLD_MS = 1_500L

enum class LevelKind { BRIGHTNESS, VOLUME }

sealed interface PlayerIndicator {
    data class Speed(val label: String) : PlayerIndicator
    data class Level(val kind: LevelKind, val fraction: Float) : PlayerIndicator
    data class Seek(val targetMs: Long, val deltaMs: Long, val durationMs: Long) : PlayerIndicator
    data class Message(val text: String) : PlayerIndicator
}

@Stable
class IndicatorState {
    var content by mutableStateOf<PlayerIndicator?>(null)
        private set
    var visible by mutableStateOf(false)
        private set
    var sticky by mutableStateOf(false)
        private set
    var holdMs by mutableLongStateOf(DEFAULT_HOLD_MS)
        private set

    /** Bumped on every interaction so the hide timer starts over. */
    var version by mutableIntStateOf(0)
        private set

    fun show(indicator: PlayerIndicator, sticky: Boolean = false, holdMs: Long = DEFAULT_HOLD_MS) {
        content = indicator
        visible = true
        this.sticky = sticky
        this.holdMs = holdMs
        version++
    }

    /** The user let go of a held indicator: keep it 1.5s, then fade out. */
    fun release() {
        sticky = false
        holdMs = RELEASE_HOLD_MS
        version++
    }

    fun hide() {
        visible = false
    }
}

@Composable
fun rememberIndicatorState(): IndicatorState = remember { IndicatorState() }

@Composable
fun PlayerIndicatorOverlay(
    state: IndicatorState,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.version, state.sticky) {
        if (state.visible && !state.sticky) {
            delay(state.holdMs)
            state.hide()
        }
    }

    AnimatedVisibility(
        visible = state.visible,
        modifier = modifier,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(350)),
    ) {
        state.content?.let { IndicatorContent(it) }
    }
}

/** Transparent HUD over video: theme-synced text/icons + liquid-glass progress bar without any card background. */
@Composable
private fun IndicatorContent(indicator: PlayerIndicator) {
    val colors = JoyTheme.colors
    val startAccent = remember(colors.accentStart) {
        if (colors.accentStart.luminance() < 0.24f) lerp(colors.accentStart, Color.White, 0.38f) else colors.accentStart
    }
    val endAccent = remember(colors.accentEnd) {
        if (colors.accentEnd.luminance() < 0.26f) lerp(colors.accentEnd, Color.White, 0.40f) else colors.accentEnd
    }
    val softAccent = remember(endAccent) {
        lerp(endAccent, Color.White, 0.32f)
    }

    val shadow = Shadow(
        color = colors.videoCanvas.copy(alpha = 0.78f),
        offset = Offset(0f, 2f),
        blurRadius = 10f,
    )
    val strong = JoyTheme.typography.titleMedium.copy(shadow = shadow, textAlign = TextAlign.Center)
    val medium = JoyTheme.typography.bodyMedium.copy(shadow = shadow)
    val small = JoyTheme.typography.labelMedium.copy(shadow = shadow)

    Row(
        modifier = Modifier
            .widthIn(max = 320.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (indicator) {
            is PlayerIndicator.Speed -> {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = null,
                    tint = endAccent,
                    modifier = Modifier.size(22.dp),
                )
                Text(text = indicator.label, style = strong, color = endAccent)
            }

            is PlayerIndicator.Level -> {
                val icon = when (indicator.kind) {
                    LevelKind.BRIGHTNESS -> Icons.Rounded.BrightnessMedium
                    LevelKind.VOLUME ->
                        if (indicator.fraction <= 0f) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        }
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = endAccent,
                    modifier = Modifier.size(22.dp),
                )
                GlassProgressIndicator(
                    progress = indicator.fraction,
                    modifier = Modifier.width(108.dp),
                    height = 6.5.dp,
                    activeStartColor = startAccent,
                    activeColor = endAccent,
                    trackColor = Color.White.copy(alpha = 0.24f),
                    glass = true,
                )
                Text(
                    text = "${(indicator.fraction * 100).roundToInt()}%",
                    style = small,
                    color = colors.onVideo,
                )
            }

            is PlayerIndicator.Seek -> {
                val sign = if (indicator.deltaMs >= 0) "+" else "-"
                Text(
                    text = "${formatDuration(indicator.targetMs)} / ${formatDuration(indicator.durationMs)}",
                    style = strong,
                    color = endAccent,
                )
                Text(
                    text = "$sign${formatDuration(abs(indicator.deltaMs))}",
                    style = medium,
                    color = softAccent,
                )
            }

            is PlayerIndicator.Message -> {
                Text(text = indicator.text, style = strong, color = softAccent)
            }
        }
    }
}