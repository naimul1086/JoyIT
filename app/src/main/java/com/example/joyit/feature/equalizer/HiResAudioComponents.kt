package com.example.joyit.feature.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.service.playback.AudioPathInfo
import com.example.joyit.service.playback.HiResEqBand
import com.example.joyit.service.playback.HiResMeterState
import com.example.joyit.service.playback.OutputRouteType
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun HiResAudioPathCard(
    audioPath: AudioPathInfo,
    bitPerfectMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val routeIcon = when (audioPath.outputRouteType) {
        OutputRouteType.USB_DAC -> Icons.Rounded.Usb
        OutputRouteType.WIRED -> Icons.Rounded.Headphones
        OutputRouteType.BLUETOOTH -> Icons.Rounded.Bluetooth
        OutputRouteType.SPEAKER -> Icons.Rounded.Speaker
        OutputRouteType.UNKNOWN -> Icons.Rounded.GraphicEq
    }

    val sourceRateText = if (audioPath.sourceSampleRateHz > 0) "${formatRateKhz(audioPath.sourceSampleRateHz)} kHz" else "—"
    val sourceBitText = if (audioPath.sourceBitDepth > 0) "${audioPath.sourceBitDepth}-bit" else "Auto"
    val sourceLine = buildList {
        add(audioPath.sourceCodec)
        add("$sourceRateText / $sourceBitText")
        if (audioPath.sourceChannels > 0) add("${audioPath.sourceChannels}ch")
        if (audioPath.sourceBitrateKbps > 0) add("${audioPath.sourceBitrateKbps} kbps")
    }.joinToString(" · ")

    val outRateText = if (audioPath.outputSampleRateHz > 0) "${formatRateKhz(audioPath.outputSampleRateHz)} kHz" else "—"
    val outFormatText = when {
        audioPath.outputFloat -> "32-bit float"
        audioPath.outputBitDepth > 0 -> "${audioPath.outputBitDepth}-bit PCM"
        else -> "PCM"
    }

    HiResSectionCard(
        title = "Signal Path",
        trailing = {
            if (audioPath.isHiResSource) {
                HiResStatusBadge(text = "HI-RES")
            } else if (bitPerfectMode || audioPath.usbBitPerfectActive) {
                HiResStatusBadge(text = "BIT-PERFECT")
            }
        },
        modifier = modifier,
    ) {
        HiResPathRow(label = "Source", value = sourceLine, highlight = audioPath.isHiResSource)
        HiResPathRow(label = "Decoder", value = audioPath.decoderName)
        HiResPathRow(label = "DSP", value = audioPath.dspSummary, highlight = bitPerfectMode)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Output",
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.width(62.dp),
            )
            Icon(
                imageVector = routeIcon,
                contentDescription = null,
                tint = if (audioPath.usbBitPerfectActive) JoyAccent.end else colors.iconSecondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "${audioPath.outputDeviceName} · $outRateText · $outFormatText",
                style = JoyTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                ),
                color = if (audioPath.usbBitPerfectActive) JoyAccent.end else colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        audioPath.statusNote?.takeIf { it.isNotBlank() }?.let { note ->
            Text(text = note, style = JoyTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

@Composable
private fun HiResPathRow(
    label: String,
    value: String,
    highlight: Boolean = false,
) {
    val colors = JoyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = JoyTheme.typography.bodySmall,
            color = colors.textSecondary,
            modifier = Modifier.width(62.dp),
        )
        Text(
            text = value,
            style = JoyTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (highlight) JoyAccent.end else colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HiResStatusBadge(text: String) {
    val ink = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    Row(
        modifier = Modifier
            .clip(JoyTheme.shapes.pill)
            .background(JoyAccent.brush)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.HighQuality,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = text,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.6.sp,
            ),
            color = ink,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HiResSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val cardShape = RoundedCornerShape(16.dp)
    val bg = when {
        isNothing -> colors.nothingCanvas
        colors.isNeumorph -> lerp(
            colors.neuSurface,
            if (colors.isLight) Color.White else Color.Black,
            if (colors.isLight) 0.30f else 0.14f,
        )
        else -> colors.textPrimary.copy(alpha = 0.06f)
    }
    val borderColor = if (isNothing) colors.nothingBorder else colors.dividerPrimary.copy(alpha = 0.35f)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(bg)
            .border(0.75.dp, borderColor, cardShape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isNothing) title.uppercase(Locale.US) else title,
                style = if (isNothing) {
                    JoyTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.9.sp,
                    )
                } else {
                    JoyTheme.typography.labelMedium
                },
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
        content()
    }
}

@Composable
internal fun HiResToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = JoyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassClickable(enabled = enabled) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = JoyTheme.typography.bodyMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        HiResSwitch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun HiResSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph
    val thumbOn = if (JoyAccent.start.luminance() > 0.65f) Color(0xFF111111) else Color.White

    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = Modifier.scale(0.84f),
        colors = SwitchDefaults.colors(
            checkedThumbColor = thumbOn,
            checkedTrackColor = JoyAccent.start,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = colors.textSecondary,
            uncheckedTrackColor = when {
                isNothing -> colors.nothingCanvas
                isNeumorph -> lerp(colors.neuSurface, colors.dividerPrimary, if (colors.isLight) 0.55f else 0.45f)
                else -> colors.textPrimary.copy(alpha = 0.12f)
            },
            uncheckedBorderColor = if (isNothing) colors.nothingBorder else Color.Transparent,
        ),
    )
}

@Composable
internal fun HiResLabeledSeekRow(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    step: Float,
    enabled: Boolean,
    formatValue: (Float) -> String,
    onValueChange: (Float) -> Unit,
) {
    val colors = JoyTheme.colors
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val span = (max - min).coerceAtLeast(0.001f)
    val currentFraction = dragFraction ?: ((value - min) / span).coerceIn(0f, 1f)
    val shownValue = dragFraction?.let { snapValue(min + it * span, min, max, step) } ?: value

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = JoyTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatValue(shownValue),
                style = JoyTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = if (enabled) colors.textPrimary else colors.textSecondary,
            )
        }
        GlassSeekBar(
            progress = currentFraction,
            buffered = 0f,
            onSeekPreview = { f ->
                dragFraction = f
                onValueChange(snapValue(min + f * span, min, max, step))
            },
            onSeekCommit = { f ->
                onValueChange(snapValue(min + f * span, min, max, step))
                dragFraction = null
            },
            enabled = enabled,
            activeColor = JoyAccent.end,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun HiResChip(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val selectedInk = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val pillShape = JoyTheme.shapes.pill

    val chipMod = when {
        selected -> Modifier
            .height(30.dp)
            .then(
                if (isNothing) {
                    Modifier
                } else {
                    Modifier.accentGlowShadow(
                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.24f else 0.34f),
                        offsetY = 2.dp,
                        blur = 6.dp,
                        cornerRadius = 15.dp,
                    )
                },
            )
            .clip(pillShape)
            .background(JoyAccent.brush)
            .then(
                if (!isNeumorph && !isNothing) {
                    Modifier.border(0.8.dp, Color.White.copy(alpha = 0.42f), pillShape)
                } else {
                    Modifier
                },
            )
        isNothing -> Modifier
            .height(30.dp)
            .clip(pillShape)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, pillShape)
        isNeumorph -> {
            val raisedPill = lerp(colors.neuSurface, Color.White, if (colors.isLight) 0.58f else 0.12f)
            Modifier
                .height(30.dp)
                .neumorphicShadow(
                    shape = pillShape,
                    surfaceColor = raisedPill,
                    offset = 2.dp,
                    blur = 5.dp,
                    cornerRadius = 15.dp,
                    floating = true,
                )
                .clip(pillShape)
                .border(0.6.dp, Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f), pillShape)
        }
        else -> Modifier
            .height(30.dp)
            .clip(pillShape)
            .background(colors.iconGlassFill)
            .border(0.75.dp, colors.iconGlassBorder, pillShape)
    }

    Box(
        modifier = chipMod.glassClickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = JoyTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) selectedInk else colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
internal fun HiResParametricEqGraph(
    bands: List<HiResEqBand>,
    selectedIndex: Int,
    enabled: Boolean,
    graphHeight: Dp,
    onSelectBand: (Int) -> Unit,
    onBandGainChange: (index: Int, gainDb: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val currentBands by rememberUpdatedState(bands)
    val currentOnGain by rememberUpdatedState(onBandGainChange)
    val currentOnSelect by rememberUpdatedState(onSelectBand)
    val gridColor = colors.dividerPrimary.copy(alpha = 0.35f)
    val zeroColor = colors.textSecondary.copy(alpha = 0.45f)
    val lineColor = if (enabled) JoyAccent.end else colors.textSecondary.copy(alpha = 0.55f)
    val dotFill = if (enabled) JoyAccent.start else colors.textSecondary

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(graphHeight)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.textPrimary.copy(alpha = if (colors.isLight) 0.04f else 0.08f))
                .border(0.7.dp, colors.dividerPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .pointerInput(enabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val count = currentBands.size
                        if (count == 0) return@awaitEachGesture
                        val padY = 18.dp.toPx()
                        val padX = 14.dp.toPx()
                        val usableW = (size.width - 2f * padX).coerceAtLeast(1f)
                        val idx = (((down.position.x - padX) / usableW) * (count - 1))
                            .roundToInt()
                            .coerceIn(0, count - 1)
                        currentOnSelect(idx)

                        fun applyY(y: Float) {
                            if (!enabled) return
                            val spanY = (size.height - 2f * padY).coerceAtLeast(1f)
                            val frac = (1f - (y - padY) / spanY).coerceIn(0f, 1f)
                            val db = snapValue(
                                HIRES_EQ_MIN_DB + frac * (HIRES_EQ_MAX_DB - HIRES_EQ_MIN_DB),
                                HIRES_EQ_MIN_DB,
                                HIRES_EQ_MAX_DB,
                                0.25f,
                            )
                            currentOnGain(idx, db)
                        }

                        applyY(down.position.y)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            applyY(change.position.y)
                            change.consume()
                        }
                    }
                },
        ) {
            val count = bands.size
            if (count == 0) return@Canvas
            val padY = 18.dp.toPx()
            val padX = 14.dp.toPx()
            val usableW = (size.width - 2f * padX).coerceAtLeast(1f)
            val usableH = (size.height - 2f * padY).coerceAtLeast(1f)
            val zeroY = padY + usableH * 0.5f

            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            listOf(0f, 0.25f, 0.75f, 1f).forEach { frac ->
                val y = padY + usableH * frac
                drawLine(gridColor, Offset(padX, y), Offset(size.width - padX, y), 1f, pathEffect = dash)
            }
            drawLine(zeroColor, Offset(padX, zeroY), Offset(size.width - padX, zeroY), 1.4f)

            val stepX = if (count > 1) usableW / (count - 1) else 0f
            val points = bands.mapIndexed { i, band ->
                val x = padX + stepX * i
                val norm = ((band.gainDb - HIRES_EQ_MIN_DB) / (HIRES_EQ_MAX_DB - HIRES_EQ_MIN_DB)).coerceIn(0f, 1f)
                val y = padY + usableH * (1f - norm)
                drawLine(
                    color = if (i == selectedIndex) lineColor.copy(alpha = 0.55f) else gridColor.copy(alpha = 0.6f),
                    start = Offset(x, padY),
                    end = Offset(x, size.height - padY),
                    strokeWidth = if (i == selectedIndex) 2f else 1f,
                )
                Offset(x, y)
            }

            val curve = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) * 0.5f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(curve)
                lineTo(points.last().x, zeroY)
                lineTo(points.first().x, zeroY)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                    startY = padY,
                    endY = size.height - padY,
                ),
            )
            drawPath(curve, lineColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            points.forEachIndexed { i, pt ->
                val isSelected = i == selectedIndex
                if (isSelected && enabled) {
                    drawCircle(lineColor.copy(alpha = 0.28f), 10.dp.toPx(), pt)
                }
                drawCircle(if (isSelected) lineColor else dotFill, if (isSelected) 5.5.dp.toPx() else 3.8.dp.toPx(), pt)
                drawCircle(Color.White.copy(alpha = 0.9f), if (isSelected) 2.2.dp.toPx() else 1.4.dp.toPx(), pt)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            bands.forEachIndexed { i, band ->
                Text(
                    text = formatHiResHz(band.frequencyHz),
                    style = JoyTheme.typography.bodySmall.copy(
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (i == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (i == selectedIndex) JoyAccent.end else colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.glassClickable { onSelectBand(i) },
                )
            }
        }
    }
}

@Composable
internal fun HiResThinDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(JoyTheme.colors.dividerPrimary.copy(alpha = 0.28f)),
    )
}

private fun snapValue(raw: Float, min: Float, max: Float, step: Float): Float =
    (((raw / step).roundToInt()) * step).coerceIn(min, max)

internal fun formatHiResHz(hz: Int): String = if (hz >= 1000) "${hz / 1000}k" else "$hz"

private fun formatRateKhz(hz: Int): String {
    val khz = hz / 1000.0
    return if (khz == khz.toInt().toDouble()) khz.toInt().toString() else String.format(Locale.US, "%.1f", khz)
}

internal fun formatHiResDb(db: Float): String = when {
    db > 0.04f -> String.format(Locale.US, "+%.1f", db)
    db < -0.04f -> String.format(Locale.US, "%.1f", db)
    else -> "0.0"
}

internal fun formatHiResBalance(balance: Float): String = when {
    abs(balance) < 0.02f -> "Center"
    balance < 0f -> "L ${(abs(balance) * 100f).roundToInt()}%"
    else -> "R ${(balance * 100f).roundToInt()}%"
}

/**
 * Compact real-time stereo peak dBFS & limiter gain-reduction bar.
 * Tap anywhere on the bar to clear peak-hold and clip latch.
 */
@Composable
internal fun HiResLiveMeterBar(
    meter: HiResMeterState,
    autoHeadroomDb: Float,
    onResetPeak: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val shape = RoundedCornerShape(12.dp)
    val trackBg = colors.textPrimary.copy(alpha = if (colors.isLight) 0.06f else 0.12f)
    val borderColor = if (meter.clipDetected) {
        Color(0xFFE53935).copy(alpha = 0.7f)
    } else if (colors.isNothing) {
        colors.nothingBorder
    } else {
        colors.dividerPrimary.copy(alpha = 0.32f)
    }

    fun dbToFrac(db: Float): Float = ((db + 60f) / 60f).coerceIn(0f, 1f)

    val peakFracL = dbToFrac(meter.peakLeftDb)
    val peakFracR = dbToFrac(meter.peakRightDb)
    val holdFrac = dbToFrac(meter.peakHoldDb)
    val statusText = when {
        meter.clipDetected -> "CLIP"
        meter.limiterGrDb < -0.2f -> "GR ${String.format(Locale.US, "%.1f", meter.limiterGrDb)}"
        meter.peakHoldDb <= -59f -> "-∞ dB"
        else -> "${formatHiResDb(meter.peakHoldDb)} dB"
    }
    val statusColor = when {
        meter.clipDetected -> Color(0xFFFF5252)
        meter.limiterGrDb < -0.2f -> Color(0xFFFFB74D)
        else -> colors.textPrimary
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(trackBg)
            .border(0.7.dp, borderColor, shape)
            .glassClickable(onClick = onResetPeak)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PEAK / HEADROOM",
                style = JoyTheme.typography.bodySmall.copy(
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.6.sp,
                ),
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            if (autoHeadroomDb < -0.05f) {
                Text(
                    text = "HR ${formatHiResDb(autoHeadroomDb)}  ",
                    style = JoyTheme.typography.bodySmall.copy(
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = JoyAccent.end,
                )
            }
            Text(
                text = statusText,
                style = JoyTheme.typography.bodySmall.copy(
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = statusColor,
            )
        }

        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val hBar = 4.dp.toPx()
            val gap = 3.dp.toPx()
            val corner = CornerRadius(hBar / 2f, hBar / 2f)
            val barBrush = Brush.horizontalGradient(
                0f to Color(0xFF26C6DA),
                0.70f to Color(0xFF66BB6A),
                0.88f to Color(0xFFFFB74D),
                1.0f to Color(0xFFFF5252),
            )
            val bgBar = colors.textPrimary.copy(alpha = 0.12f)

            // Left channel
            drawRoundRect(bgBar, Offset.Zero, Size(size.width, hBar), corner)
            if (peakFracL > 0.005f) {
                drawRoundRect(barBrush, Offset.Zero, Size(size.width * peakFracL, hBar), corner)
            }
            // Right channel
            val yR = hBar + gap
            drawRoundRect(bgBar, Offset(0f, yR), Size(size.width, hBar), corner)
            if (peakFracR > 0.005f) {
                drawRoundRect(barBrush, Offset(0f, yR), Size(size.width * peakFracR, hBar), corner)
            }
            // Peak hold tick across both channels
            if (holdFrac > 0.01f) {
                val tx = (size.width * holdFrac).coerceIn(1f, size.width - 1f)
                val tickColor = if (meter.clipDetected) Color(0xFFFF5252) else Color.White.copy(alpha = 0.9f)
                drawLine(tickColor, Offset(tx, 0f), Offset(tx, yR + hBar), strokeWidth = 2.dp.toPx())
            }
        }
    }
}