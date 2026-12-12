package com.example.joyit.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.player.components.playerGlassFill
import com.example.joyit.service.playback.VoiceBoostManager
import com.example.joyit.service.playback.VoiceBoostPreset
import com.example.joyit.service.playback.VoiceBoostState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class VoiceBoostViewModel @Inject constructor(
    private val manager: VoiceBoostManager,
) : ViewModel() {
    val state: StateFlow<VoiceBoostState> = manager.state

    fun selectPreset(preset: VoiceBoostPreset) = manager.selectPreset(preset)
    fun setVoiceClarity(enabled: Boolean) = manager.setVoiceClarity(enabled)
    fun setNightMode(enabled: Boolean) = manager.setNightMode(enabled)
    fun setSoundClarity(amount: Float) = manager.setSoundClarity(amount)
    fun setStereoWidth(amount: Float) = manager.setStereoWidth(amount)
    fun setBassBoost(amount: Float) = manager.setBassBoost(amount)
    fun setSoundBoostPercent(percent: Int) = manager.setSoundBoostPercent(percent)
    fun reset() = manager.reset()
}

private val BoostStepPresets = listOf(0, 50, 100, 150, 200)

@Composable
fun VoiceBoostPanel(
    state: VoiceBoostState,
    onVoiceClarityChange: (Boolean) -> Unit,
    onSoundBoostChange: (Int) -> Unit = {},
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    trackTitle: String = "",
    onSelectPreset: (VoiceBoostPreset) -> Unit = {},
    onNightModeChange: (Boolean) -> Unit = {},
    onSoundClarityChange: (Float) -> Unit = {},
    onStereoWidthChange: (Float) -> Unit = {},
    onBassBoostChange: (Float) -> Unit = {},
    onBoostChange: (Int) -> Unit = onSoundBoostChange,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accent = if (isLight) JoyAccent.start else JoyAccent.end
    val selectedInk = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scrim.copy(alpha = if (isNothing) 0.46f else 0.34f))
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
    ) {
        val landscape = maxWidth > maxHeight
        val panelModifier = if (landscape) {
            Modifier
                .align(Alignment.CenterEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 10.dp, top = 10.dp, bottom = 10.dp)
                .width(328.dp)
                .heightIn(max = maxHeight * 0.86f)
        } else {
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 372.dp)
                .fillMaxWidth()
                .heightIn(max = minOf(maxHeight * 0.56f, 386.dp))
        }

        val cardSurfaceModifier = when {
            isNothing -> Modifier
                .fillMaxWidth()
                .clip(JoyTheme.shapes.button)
                .background(colors.nothingCanvas)
                .border(1.dp, colors.nothingBorder, JoyTheme.shapes.button)
            isNeumorph -> Modifier
                .fillMaxWidth()
                .neumorphicShadow(
                    shape = JoyTheme.shapes.button,
                    surfaceColor = colors.neuSurfaceElevated,
                    offset = 2.dp,
                    spread = 3.5.dp,
                )
                .clip(JoyTheme.shapes.button)
                .background(colors.neuSurfaceElevated)
                .border(0.6.dp, colors.dividerSecondary.copy(alpha = 0.45f), JoyTheme.shapes.button)
            else -> Modifier
                .fillMaxWidth()
                .clip(JoyTheme.shapes.button)
                .background(colors.textPrimary.copy(alpha = if (isLight) 0.05f else 0.07f))
                .border(0.7.dp, colors.dividerSecondary, JoyTheme.shapes.button)
        }

        GlassSurface(
            modifier = panelModifier.pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = JoyTheme.shapes.panel,
            fill = playerGlassFill(),
            elevation = if (isNothing) 0.dp else 12.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Pinned minimal header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Sound & Voice",
                        style = JoyTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.isActive) {
                        val badgeText = state.badgeLabel?.takeIf { it.isNotBlank() } ?: state.preset.title
                        Box(
                            modifier = Modifier
                                .clip(JoyTheme.shapes.pill)
                                .background(
                                    when {
                                        isNothing -> accent.copy(alpha = 0.14f)
                                        isNeumorph -> lerp(colors.neuSurface, accent, if (isLight) 0.14f else 0.22f)
                                        else -> accent.copy(alpha = 0.16f)
                                    },
                                )
                                .then(
                                    if (isNothing) {
                                        Modifier.border(1.dp, accent.copy(alpha = 0.72f), JoyTheme.shapes.pill)
                                    } else {
                                        Modifier
                                    },
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = badgeText,
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                                ),
                                color = accent,
                                maxLines = 1,
                            )
                        }
                    } else if (trackTitle.isNotBlank()) {
                        Text(
                            text = trackTitle,
                            style = JoyTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (state.isActive) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .glassClickable(onClick = onReset),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset sound settings",
                                tint = colors.iconSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .glassClickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = colors.iconSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isNothing) 1.dp else 0.7.dp)
                        .background(
                            when {
                                isNothing -> colors.nothingBorder
                                isNeumorph -> colors.dividerSecondary.copy(alpha = 0.45f)
                                else -> colors.dividerSecondary
                            },
                        ),
                )

                // Compact scrollable controls
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Preset pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        VoiceBoostPreset.entries
                            .filter { it != VoiceBoostPreset.CUSTOM }
                            .forEach { preset ->
                                val selected = state.preset == preset
                                val idle = when {
                                    isNothing -> colors.nothingCanvas
                                    isNeumorph -> lerp(
                                        colors.neuSurface,
                                        colors.textPrimary,
                                        if (isLight) 0.045f else 0.075f,
                                    )
                                    else -> colors.textPrimary.copy(alpha = 0.08f)
                                }
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .then(
                                            if (isNeumorph && selected) {
                                                Modifier.neumorphicShadow(
                                                    shape = JoyTheme.shapes.pill,
                                                    offset = 2.dp,
                                                    spread = 3.5.dp,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clip(JoyTheme.shapes.pill)
                                        .background(
                                            if (selected) JoyAccent.brush
                                            else Brush.linearGradient(listOf(idle, idle)),
                                        )
                                        .then(
                                            when {
                                                isNothing && selected -> Modifier.border(
                                                    1.dp,
                                                    accent,
                                                    JoyTheme.shapes.pill,
                                                )
                                                isNothing -> Modifier.border(
                                                    1.dp,
                                                    colors.nothingBorder,
                                                    JoyTheme.shapes.pill,
                                                )
                                                isNeumorph && !selected -> Modifier.border(
                                                    0.7.dp,
                                                    colors.dividerSecondary.copy(alpha = 0.65f),
                                                    JoyTheme.shapes.pill,
                                                )
                                                else -> Modifier
                                            },
                                        )
                                        .glassClickable { onSelectPreset(preset) }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = preset.title,
                                        style = JoyTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (selected) selectedInk else colors.textPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                    }

                    // 2-up minimal quick switches
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CompactModePill(
                            icon = Icons.Rounded.RecordVoiceOver,
                            label = "Voice Clarity",
                            checked = state.voiceClarity,
                            accent = accent,
                            onToggle = { onVoiceClarityChange(!state.voiceClarity) },
                            modifier = Modifier.weight(1f),
                        )
                        CompactModePill(
                            icon = Icons.Rounded.NightsStay,
                            label = "Night Mode",
                            checked = state.nightMode,
                            accent = accent,
                            onToggle = { onNightModeChange(!state.nightMode) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Sound Boost card
                    Column(
                        modifier = cardSurfaceModifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        var boostDrag by remember { mutableStateOf<Float?>(null) }
                        val boostFraction = boostDrag ?: (state.soundBoostPercent / 200f).coerceIn(0f, 1f)
                        val shownPercent = ((boostFraction * 200f) / 5f).roundToInt() * 5

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (shownPercent > 0) accent else colors.iconSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sound Boost",
                                style = JoyTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (shownPercent == 0) "Off" else "+$shownPercent%",
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                                ),
                                color = if (shownPercent > 0) accent else colors.textSecondary,
                            )
                        }

                        GlassSeekBar(
                            progress = boostFraction,
                            buffered = 0f,
                            onSeekPreview = { f ->
                                boostDrag = f
                                onBoostChange((((f * 200f) / 5f).roundToInt() * 5).coerceIn(0, 200))
                            },
                            onSeekCommit = { f ->
                                onBoostChange((((f * 200f) / 5f).roundToInt() * 5).coerceIn(0, 200))
                                boostDrag = null
                            },
                            activeColor = if (shownPercent > 0) accent else colors.textSecondary,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            BoostStepPresets.forEach { presetPct ->
                                val selected = state.soundBoostPercent == presetPct
                                val idle = when {
                                    isNothing -> colors.nothingSurface
                                    isNeumorph -> colors.neuSurfaceElevated
                                    else -> colors.textPrimary.copy(alpha = 0.07f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp)
                                        .then(
                                            if (isNeumorph) {
                                                Modifier.neumorphicShadow(
                                                    shape = JoyTheme.shapes.pill,
                                                    offset = 1.8.dp,
                                                    spread = 3.dp,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clip(JoyTheme.shapes.pill)
                                        .background(
                                            if (selected) JoyAccent.brush
                                            else Brush.linearGradient(listOf(idle, idle)),
                                        )
                                        .then(
                                            when {
                                                isNothing && selected -> Modifier.border(
                                                    1.dp,
                                                    accent,
                                                    JoyTheme.shapes.pill,
                                                )
                                                isNothing -> Modifier.border(
                                                    1.dp,
                                                    colors.nothingBorder,
                                                    JoyTheme.shapes.pill,
                                                )
                                                isNeumorph && !selected -> Modifier.border(
                                                    0.6.dp,
                                                    colors.dividerSecondary.copy(alpha = 0.55f),
                                                    JoyTheme.shapes.pill,
                                                )
                                                else -> Modifier
                                            },
                                        )
                                        .glassClickable { onBoostChange(presetPct) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (presetPct == 0) "Off" else "+$presetPct%",
                                        style = JoyTheme.typography.labelMedium.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                                        ),
                                        color = if (selected) selectedInk else colors.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Audio Sculpting sliders
                    Column(
                        modifier = cardSurfaceModifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        CompactEffectRow(
                            icon = Icons.Rounded.HighQuality,
                            title = "Sound Clarity",
                            value = state.soundClarity,
                            accent = accent,
                            onValueChange = onSoundClarityChange,
                        )
                        CompactEffectRow(
                            icon = Icons.Rounded.SurroundSound,
                            title = "Stereo Wide",
                            value = state.stereoWidth,
                            accent = accent,
                            onValueChange = onStereoWidthChange,
                        )
                        CompactEffectRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Deep Bass",
                            value = state.bassBoost,
                            accent = accent,
                            onValueChange = onBassBoostChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactModePill(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing

    val bg by animateColorAsState(
        targetValue = when {
            isNothing && checked -> lerp(
                colors.nothingCanvas,
                accent,
                if (colors.isLight) 0.12f else 0.18f,
            )
            isNothing -> colors.nothingCanvas
            isNeumorph && checked -> lerp(
                colors.neuSurfaceElevated,
                accent,
                if (colors.isLight) 0.16f else 0.24f,
            )
            isNeumorph -> lerp(
                colors.neuSurfaceElevated,
                colors.textPrimary,
                if (colors.isLight) 0.04f else 0.07f,
            )
            checked -> accent.copy(alpha = 0.16f)
            else -> colors.textPrimary.copy(alpha = if (colors.isLight) 0.05f else 0.07f)
        },
        animationSpec = tween(160),
        label = "mode_pill_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isNothing && checked -> accent
            isNothing -> colors.nothingBorder
            checked -> accent.copy(alpha = 0.65f)
            isNeumorph -> colors.dividerSecondary.copy(alpha = 0.65f)
            else -> colors.dividerSecondary
        },
        animationSpec = tween(160),
        label = "mode_pill_border",
    )

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(
                if (isNeumorph && checked) {
                    Modifier.neumorphicShadow(
                        shape = JoyTheme.shapes.button,
                        surfaceColor = colors.neuSurfaceElevated,
                        offset = 2.dp,
                        spread = 3.5.dp,
                    )
                } else {
                    Modifier
                },
            )
            .clip(JoyTheme.shapes.button)
            .background(bg)
            .border(if (isNothing) 1.dp else 0.8.dp, borderColor, JoyTheme.shapes.button)
            .glassClickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) accent else colors.iconSecondary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (checked) accent else colors.textTertiary.copy(alpha = 0.45f)),
        )
    }
}

@Composable
private fun CompactEffectRow(
    icon: ImageVector,
    title: String,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    var drag by remember { mutableStateOf<Float?>(null) }
    val fraction = (drag ?: value).coerceIn(0f, 1f)
    val shownPct = (fraction * 100f).roundToInt()
    val active = fraction > 0.01f

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accent else colors.iconSecondary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = JoyTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$shownPct%",
                style = JoyTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = if (isNothing) FontFamily.Monospace else JoyTheme.typography.labelMedium.fontFamily,
                ),
                color = if (active) accent else colors.textTertiary,
            )
        }
        GlassSeekBar(
            progress = fraction,
            buffered = 0f,
            onSeekPreview = { f ->
                drag = f
                onValueChange(f.coerceIn(0f, 1f))
            },
            onSeekCommit = { f ->
                onValueChange(f.coerceIn(0f, 1f))
                drag = null
            },
            activeColor = if (active) accent else colors.textSecondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}