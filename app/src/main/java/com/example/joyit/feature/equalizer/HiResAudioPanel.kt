package com.example.joyit.feature.equalizer

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSegmentedControl
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.player.components.playerGlassFill
import com.example.joyit.service.playback.AudioPathInfo
import com.example.joyit.service.playback.CrossfeedPreset
import com.example.joyit.service.playback.HiResAudioState
import com.example.joyit.service.playback.HiResMeterState
import com.example.joyit.service.playback.HiResPreset
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

internal const val HIRES_EQ_MIN_DB = -15f
internal const val HIRES_EQ_MAX_DB = 15f
private const val TONE_MIN_DB = -12f
private const val TONE_MAX_DB = 12f
private const val PREAMP_MIN_DB = -15f
private const val PREAMP_MAX_DB = 6f
private const val MIN_Q = 0.3f
private const val MAX_Q = 8.0f
private const val MIN_WIDTH = 0f
private const val MAX_WIDTH = 1.6f

private const val SECTION_EQ = 0
private const val SECTION_TONE = 1
private const val SECTION_PATH = 2
private const val SECTION_PRO = 3

/**
 * Compact tabbed Hi-Res Audio Engine panel matching EqualizerPanel's exact footprint
 * across Liquid Glass, Neumorph, and Nothing UI styles.
 */
@Composable
fun HiResAudioPanel(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSwitchToSystemEq: (() -> Unit)? = null,
    viewModel: HiResAudioViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val audioPath by viewModel.audioPath.collectAsStateWithLifecycle()
    var meter by remember { mutableStateOf(HiResMeterState()) }

    // Poll lock-free peak/headroom meter only while this dialog is visible.
    LaunchedEffect(viewModel) {
        while (true) {
            meter = viewModel.readMeter()
            delay(45L)
        }
    }

    HiResAudioPanelContent(
        state = state,
        audioPath = audioPath,
        meter = meter,
        onResetPeak = {
            viewModel.resetPeakHold()
            meter = viewModel.readMeter()
        },
        onBitPerfectChange = viewModel::setBitPerfectMode,
        onUsbBitPerfectChange = viewModel::setUsbBitPerfectEnabled,
        onPreferFloatChange = viewModel::setPreferFloatOutput,
        onPreferFfmpegChange = viewModel::setPreferFfmpegDecoder,
        onDitherChange = viewModel::setDitherEnabled,
        onLimiterChange = viewModel::setLimiterEnabled,
        onAutoHeadroomChange = viewModel::setAutoHeadroom,
        onPreampChange = viewModel::setPreampDb,
        onEqEnabledChange = viewModel::setEqEnabled,
        onPresetSelect = viewModel::selectPreset,
        onBandGainChange = viewModel::setBandGain,
        onBandQChange = viewModel::setBandQ,
        onToneBassChange = viewModel::setToneBassDb,
        onToneTrebleChange = viewModel::setToneTrebleDb,
        onCrossfeedSelect = viewModel::setCrossfeed,
        onStereoWidthChange = viewModel::setStereoWidth,
        onBalanceChange = viewModel::setBalance,
        onResetDsp = viewModel::resetDsp,
        onDismiss = onDismiss,
        onSwitchToSystemEq = onSwitchToSystemEq,
        modifier = modifier,
    )
}

@Composable
fun HiResAudioPanelContent(
    state: HiResAudioState,
    audioPath: AudioPathInfo,
    meter: HiResMeterState,
    onResetPeak: () -> Unit,
    onBitPerfectChange: (Boolean) -> Unit,
    onUsbBitPerfectChange: (Boolean) -> Unit,
    onPreferFloatChange: (Boolean) -> Unit,
    onPreferFfmpegChange: (Boolean) -> Unit,
    onDitherChange: (Boolean) -> Unit,
    onLimiterChange: (Boolean) -> Unit,
    onAutoHeadroomChange: (Boolean) -> Unit,
    onPreampChange: (Float) -> Unit,
    onEqEnabledChange: (Boolean) -> Unit,
    onPresetSelect: (HiResPreset) -> Unit,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    onBandQChange: (index: Int, q: Float) -> Unit,
    onToneBassChange: (Float) -> Unit,
    onToneTrebleChange: (Float) -> Unit,
    onCrossfeedSelect: (CrossfeedPreset) -> Unit,
    onStereoWidthChange: (Float) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onResetDsp: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSwitchToSystemEq: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val dspActive = !state.bitPerfectMode
    var activeSection by rememberSaveable { mutableIntStateOf(SECTION_EQ) }
    var selectedBandIndex by remember { mutableIntStateOf(0) }
    val safeBandIndex = selectedBandIndex.coerceIn(0, (state.bands.size - 1).coerceAtLeast(0))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
    ) {
        val landscape = maxWidth > maxHeight
        // Exact compact footprint matching classic EqualizerPanel.
        val position = if (landscape) {
            Modifier.align(Alignment.CenterEnd).width(340.dp)
        } else {
            Modifier.align(Alignment.BottomCenter).widthIn(max = 360.dp).fillMaxWidth()
        }
        val graphHeight = if (landscape) 108.dp else 134.dp

        GlassSurface(
            modifier = position
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
                .heightIn(max = maxHeight * 0.78f)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = if (isNothing) RoundedCornerShape(18.dp) else JoyTheme.shapes.panel,
            fill = if (isNothing) colors.nothingSurface else playerGlassFill(),
            elevation = 14.dp,
            floating = true,
        ) {
            Column(
                modifier = Modifier.padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header with in-dialog System EQ switch
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close Hi-Res Audio",
                        onClick = onDismiss,
                        size = 36.dp,
                        iconSize = 18.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isNothing) "HI-RES // 64B" else "Hi-Res Audio",
                            style = if (isNothing) {
                                JoyTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 0.8.sp,
                                )
                            } else {
                                JoyTheme.typography.titleMedium
                            },
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (state.bitPerfectMode) "Bit-Perfect bypass" else audioPath.dspSummary,
                            style = JoyTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = if (state.bitPerfectMode) JoyAccent.end else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (onSwitchToSystemEq != null) {
                        HiResChip(
                            text = "System EQ",
                            selected = false,
                            enabled = true,
                            onClick = onSwitchToSystemEq,
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset DSP",
                        onClick = onResetDsp,
                        size = 36.dp,
                        iconSize = 18.dp,
                        tint = colors.iconSecondary,
                    )
                }

                // Always-visible compact live Peak / Headroom dB meter
                HiResLiveMeterBar(
                    meter = meter,
                    autoHeadroomDb = if (state.autoHeadroom && !state.bitPerfectMode) state.effectivePreampDb - state.preampDb else 0f,
                    onResetPeak = onResetPeak,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )

                // In-dialog 4-part tab switcher
                GlassSegmentedControl(
                    options = listOf("EQ", "Tone", "Path", "Pro"),
                    selectedIndex = activeSection,
                    onSelect = { activeSection = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )

                // Active compact tab body (scrollable only if phone screen is very short)
                Crossfade(
                    targetState = activeSection,
                    animationSpec = tween(150),
                    label = "hiResTab",
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                ) { tab ->
                    when (tab) {
                        SECTION_EQ -> Column(
                            modifier = Modifier.fillMaxWidth().alpha(if (dspActive) 1f else 0.45f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    HiResPreset.entries.forEach { preset ->
                                        HiResChip(
                                            text = preset.label,
                                            selected = state.preset == preset,
                                            enabled = dspActive,
                                            onClick = { if (preset != HiResPreset.CUSTOM) onPresetSelect(preset) },
                                        )
                                    }
                                }
                                HiResSwitch(
                                    checked = state.eqEnabled && dspActive,
                                    enabled = dspActive,
                                    onCheckedChange = onEqEnabledChange,
                                )
                            }

                            if (state.bands.isNotEmpty()) {
                                HiResParametricEqGraph(
                                    bands = state.bands,
                                    selectedIndex = safeBandIndex,
                                    enabled = state.eqEnabled && dspActive,
                                    graphHeight = graphHeight,
                                    onSelectBand = { selectedBandIndex = it },
                                    onBandGainChange = { idx, gain ->
                                        selectedBandIndex = idx
                                        onBandGainChange(idx, gain)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val band = state.bands[safeBandIndex]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        HiResLabeledSeekRow(
                                            label = "${formatHiResHz(band.frequencyHz)} Hz Gain",
                                            value = band.gainDb,
                                            min = HIRES_EQ_MIN_DB,
                                            max = HIRES_EQ_MAX_DB,
                                            step = 0.25f,
                                            enabled = dspActive,
                                            formatValue = { "${formatHiResDb(it)} dB" },
                                            onValueChange = { onBandGainChange(safeBandIndex, it) },
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        HiResLabeledSeekRow(
                                            label = "Q Width",
                                            value = band.q,
                                            min = MIN_Q,
                                            max = MAX_Q,
                                            step = 0.05f,
                                            enabled = dspActive,
                                            formatValue = { String.format(Locale.US, "%.2f", it) },
                                            onValueChange = { onBandQChange(safeBandIndex, it) },
                                        )
                                    }
                                }
                            }
                        }

                        SECTION_TONE -> HiResSectionCard(
                            title = "Tone & Stereo Stage",
                            modifier = Modifier.fillMaxWidth().alpha(if (dspActive) 1f else 0.45f),
                        ) {
                            HiResLabeledSeekRow(
                                label = "Bass Shelf (90 Hz)",
                                value = state.toneBassDb,
                                min = TONE_MIN_DB,
                                max = TONE_MAX_DB,
                                step = 0.5f,
                                enabled = dspActive,
                                formatValue = { "${formatHiResDb(it)} dB" },
                                onValueChange = onToneBassChange,
                            )
                            HiResLabeledSeekRow(
                                label = "Treble Shelf (10 kHz)",
                                value = state.toneTrebleDb,
                                min = TONE_MIN_DB,
                                max = TONE_MAX_DB,
                                step = 0.5f,
                                enabled = dspActive,
                                formatValue = { "${formatHiResDb(it)} dB" },
                                onValueChange = onToneTrebleChange,
                            )
                            HiResThinDivider()
                            Text(
                                text = "BS2B Crossfeed · ${state.crossfeed.subtitle}",
                                style = JoyTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CrossfeedPreset.entries.forEach { preset ->
                                    HiResChip(
                                        text = preset.label,
                                        selected = state.crossfeed == preset,
                                        enabled = dspActive,
                                        onClick = { onCrossfeedSelect(preset) },
                                    )
                                }
                            }
                            HiResThinDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    HiResLabeledSeekRow(
                                        label = "Stereo Width",
                                        value = state.stereoWidth,
                                        min = MIN_WIDTH,
                                        max = MAX_WIDTH,
                                        step = 0.05f,
                                        enabled = dspActive,
                                        formatValue = { "${(it * 100f).roundToInt()}%" },
                                        onValueChange = onStereoWidthChange,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    HiResLabeledSeekRow(
                                        label = "Balance",
                                        value = state.balance,
                                        min = -1f,
                                        max = 1f,
                                        step = 0.02f,
                                        enabled = dspActive,
                                        formatValue = ::formatHiResBalance,
                                        onValueChange = onBalanceChange,
                                    )
                                }
                            }
                        }

                        SECTION_PATH -> Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HiResAudioPathCard(
                                audioPath = audioPath,
                                bitPerfectMode = state.bitPerfectMode,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HiResSectionCard(
                                title = "Level & Headroom",
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "L ${formatHiResDb(meter.peakLeftDb)} dB · R ${formatHiResDb(meter.peakRightDb)} dB · Hold ${formatHiResDb(meter.peakHoldDb)} dB",
                                    style = JoyTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "Limiter GR ${String.format(Locale.US, "%.1f", meter.limiterGrDb)} dB · Eff. Preamp ${formatHiResDb(state.effectivePreampDb)} dB",
                                    style = JoyTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = colors.textSecondary,
                                )
                                Text(
                                    text = if (meter.clipDetected) {
                                        "Clip detected — tap meter bar above to clear, or enable Auto-Headroom."
                                    } else {
                                        "Clean headroom — tap meter bar above anytime to reset peak hold."
                                    },
                                    style = JoyTheme.typography.bodySmall,
                                    color = if (meter.clipDetected) JoyAccent.end else colors.textSecondary,
                                )
                            }
                        }

                        else -> HiResSectionCard(
                            title = "Engine & Precision",
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            HiResToggleRow(
                                title = "Bit-Perfect Bypass",
                                subtitle = "Skips all JoyIT DSP & system audiofx",
                                checked = state.bitPerfectMode,
                                onCheckedChange = onBitPerfectChange,
                            )
                            HiResThinDivider()
                            HiResToggleRow(
                                title = "USB DAC Bit-Perfect",
                                subtitle = when {
                                    audioPath.usbBitPerfectActive -> "Active via native Android mixer"
                                    audioPath.bitPerfectApiSupported -> "Android 14+ direct USB mixer"
                                    else -> "Requires Android 14+ (API 34+)"
                                },
                                checked = state.usbBitPerfectEnabled,
                                onCheckedChange = onUsbBitPerfectChange,
                            )
                            HiResThinDivider()
                            HiResToggleRow(
                                title = "32-bit Float Output",
                                subtitle = "Restart playback to apply",
                                checked = state.preferFloatOutput,
                                onCheckedChange = onPreferFloatChange,
                            )
                            HiResThinDivider()
                            HiResToggleRow(
                                title = "Prefer FFmpeg Decoder",
                                subtitle = "Lossless float decode (restart playback)",
                                checked = state.preferFfmpegDecoder,
                                onCheckedChange = onPreferFfmpegChange,
                            )
                            HiResThinDivider()
                            HiResLabeledSeekRow(
                                label = "Manual Preamp (Eff. ${formatHiResDb(state.effectivePreampDb)} dB)",
                                value = state.preampDb,
                                min = PREAMP_MIN_DB,
                                max = PREAMP_MAX_DB,
                                step = 0.25f,
                                enabled = dspActive,
                                formatValue = { "${formatHiResDb(it)} dB" },
                                onValueChange = onPreampChange,
                            )
                            HiResThinDivider()
                            HiResToggleRow(
                                title = "Auto-Headroom",
                                subtitle = "Auto-subtracts peak EQ boost",
                                checked = state.autoHeadroom,
                                enabled = dspActive,
                                onCheckedChange = onAutoHeadroomChange,
                            )
                            HiResToggleRow(
                                title = "True-Peak Limiter (-0.3 dBFS)",
                                subtitle = "2.5 ms lookahead soft ceiling",
                                checked = state.limiterEnabled,
                                enabled = dspActive,
                                onCheckedChange = onLimiterChange,
                            )
                            HiResToggleRow(
                                title = "TPDF Dithering",
                                subtitle = "Clean 16/24-bit integer output",
                                checked = state.ditherEnabled,
                                enabled = dspActive,
                                onCheckedChange = onDitherChange,
                            )
                        }
                    }
                }
            }
        }
    }
}