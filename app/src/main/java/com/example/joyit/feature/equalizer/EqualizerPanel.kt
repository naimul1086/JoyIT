package com.example.joyit.feature.equalizer

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.core.designsystem.components.GlassButton
import com.example.joyit.core.designsystem.components.GlassIconButton
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.GlassSurface
import com.example.joyit.core.designsystem.components.accentGlowShadow
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.feature.player.components.playerGlassFill
import com.example.joyit.service.playback.EqBand
import com.example.joyit.service.playback.EqualizerState
import java.util.Locale
import kotlin.math.roundToInt

private fun formatHz(hz: Int): String =
    if (hz >= 1000) {
        val k = hz / 1000f
        if (k == k.toInt().toFloat()) "${k.toInt()} kHz" else String.format(Locale.US, "%.1f kHz", k)
    } else {
        "$hz Hz"
    }

private fun formatDb(mb: Int): String {
    val db = mb / 100f
    return when {
        db > 0.05f -> String.format(Locale.US, "+%.1f", db)
        db < -0.05f -> String.format(Locale.US, "%.1f", db)
        else -> "0"
    }
}

@Composable
fun EqualizerPanel(
    state: EqualizerState,
    onEnabledChange: (Boolean) -> Unit,
    onBandChange: (index: Int, levelMb: Int) -> Unit,
    onPreset: (Int) -> Unit,
    onBass: (Int) -> Unit,
    onVirtualizer: (Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val switchThumbOn = if (JoyAccent.start.luminance() > 0.65f) Color(0xFF111111) else Color.White

    val eqViewModel: EqualizerViewModel = hiltViewModel()
    val rawSpectrum by eqViewModel.spectrum.collectAsStateWithLifecycle()
    val spectrumPermissionGranted by eqViewModel.spectrumPermissionGranted.collectAsStateWithLifecycle()
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        eqViewModel.onSpectrumPermissionChanged()
    }

    LaunchedEffect(Unit) {
        eqViewModel.retry()
        if (!spectrumPermissionGranted) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        eqViewModel.startSpectrum()
        onDispose { eqViewModel.stopSpectrum() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
    ) {
        val landscape = maxWidth > maxHeight
        val position = if (landscape) {
            Modifier
                .align(Alignment.CenterEnd)
                .width(340.dp)
        } else {
            Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
        }
        val graphHeight = if (landscape) 122.dp else 156.dp

        GlassSurface(
            modifier = position
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(10.dp)
                .heightIn(max = maxHeight * 0.90f)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) },
            shape = if (isNothing) RoundedCornerShape(18.dp) else JoyTheme.shapes.panel,
            fill = if (isNothing) colors.nothingSurface else playerGlassFill(),
            elevation = 14.dp,
            floating = true,
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Close equalizer",
                        onClick = onDismiss,
                        size = 38.dp,
                        iconSize = 19.dp,
                    )
                    Text(
                        text = if (isNothing) "EQUALIZER // DSP" else "Equalizer",
                        style = if (isNothing) {
                            JoyTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.0.sp,
                            )
                        } else {
                            JoyTheme.typography.titleMedium
                        },
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.available) {
                        GlassIconButton(
                            icon = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset to flat",
                            onClick = onReset,
                            size = 38.dp,
                            iconSize = 19.dp,
                            tint = colors.iconSecondary,
                        )
                        Switch(
                            checked = state.enabled,
                            onCheckedChange = onEnabledChange,
                            modifier = Modifier.scale(0.84f),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = switchThumbOn,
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
                }

                if (!state.available) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "The equalizer is not available right now.",
                            style = JoyTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        state.problem?.let {
                            Text(
                                text = it,
                                style = JoyTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        GlassButton(text = "Try again", onClick = eqViewModel::retry)
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PresetChip(text = "Custom", selected = state.preset == -1, onClick = {})
                        state.presets.forEachIndexed { index, name ->
                            PresetChip(
                                text = name,
                                selected = state.preset == index,
                                onClick = { onPreset(index) },
                            )
                        }
                    }

                    SpectrumEqualizerGraph(
                        bands = state.bands,
                        levelsMb = state.levelsMb,
                        rawSpectrum = rawSpectrum,
                        enabled = state.enabled,
                        graphHeight = graphHeight,
                        onBandChange = onBandChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    )

                    if (!spectrumPermissionGranted) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            val pillMod = when {
                                isNothing -> Modifier
                                    .clip(JoyTheme.shapes.pill)
                                    .background(colors.nothingCanvas)
                                    .border(1.dp, colors.nothingBorder, JoyTheme.shapes.pill)
                                isNeumorph -> {
                                    val raisedPill = lerp(
                                        colors.neuSurface,
                                        Color.White,
                                        if (colors.isLight) 0.58f else 0.12f,
                                    )
                                    Modifier
                                        .neumorphicShadow(
                                            shape = JoyTheme.shapes.pill,
                                            surfaceColor = raisedPill,
                                            offset = 2.5.dp,
                                            blur = 5.5.dp,
                                            cornerRadius = 50.dp,
                                            floating = true,
                                        )
                                        .clip(JoyTheme.shapes.pill)
                                        .border(
                                            0.6.dp,
                                            Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                                            JoyTheme.shapes.pill,
                                        )
                                }
                                else -> Modifier
                                    .clip(JoyTheme.shapes.pill)
                                    .background(colors.iconGlassFill)
                                    .border(0.75.dp, colors.iconGlassBorder, JoyTheme.shapes.pill)
                            }
                            Box(
                                modifier = pillMod
                                    .glassClickable {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = JoyAccent.end,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Enable live frequency sync",
                                        style = JoyTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    if (state.bassSupported || state.virtualizerSupported) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (state.bassSupported) {
                                StrengthBlock("Bass", state.bass, state.enabled, onBass, Modifier.weight(1f))
                            }
                            if (state.virtualizerSupported) {
                                StrengthBlock("Surround", state.virtualizer, state.enabled, onVirtualizer, Modifier.weight(1f))
                            }
                        }
                    }

                    state.problem?.let { problem ->
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = problem,
                                style = JoyTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                            GlassButton(text = "Try again", onClick = eqViewModel::retry)
                        }
                    }

                    Box(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun SpectrumEqualizerGraph(
    bands: List<EqBand>,
    levelsMb: List<Int>,
    rawSpectrum: List<Float>,
    enabled: Boolean,
    graphHeight: Dp,
    onBandChange: (index: Int, levelMb: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (bands.isEmpty()) return
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val accentStart = JoyAccent.start
    val accentEnd = JoyAccent.end

    val currentBands by rememberUpdatedState(bands)
    val currentOnBandChange by rememberUpdatedState(onBandChange)
    var activeBandIndex by remember { mutableIntStateOf(-1) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    val smoothedSpectrum = rawSpectrum.mapIndexed { idx, value ->
        val anim by animateFloatAsState(
            targetValue = value,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 560f),
            label = "eq_spectrum_bar_$idx",
        )
        anim
    }

    val bandFractions = bands.mapIndexed { index, band ->
        val span = (band.maxMb - band.minMb).coerceAtLeast(1)
        val target = if (index == activeBandIndex && dragFraction != null) {
            dragFraction!!
        } else {
            val levelMb = levelsMb.getOrElse(index) { 0 }
            ((levelMb - band.minMb).toFloat() / span).coerceIn(0f, 1f)
        }
        val anim by animateFloatAsState(
            targetValue = target,
            animationSpec = if (index == activeBandIndex && dragFraction != null) {
                spring(stiffness = Spring.StiffnessHigh)
            } else {
                spring(dampingRatio = 0.78f, stiffness = 420f)
            },
            label = "eq_band_frac_$index",
        )
        anim
    }

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            bands.forEachIndexed { index, band ->
                val shownMb = if (index == activeBandIndex && dragFraction != null) {
                    snap(band, dragFraction!!)
                } else {
                    levelsMb.getOrElse(index) { 0 }
                }
                Text(
                    text = formatDb(shownMb),
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 10.sp),
                    color = if (enabled) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(graphHeight)
                .pointerInput(bands.size) {
                    val padPx = 14.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val slotW = size.width.toFloat() / currentBands.size.coerceAtLeast(1)
                        val pickedIdx = (down.position.x / slotW)
                            .toInt()
                            .coerceIn(0, currentBands.lastIndex)
                        activeBandIndex = pickedIdx
                        val startFrac = fractionAt(down.position.y, size.height, padPx)
                        dragFraction = startFrac
                        currentOnBandChange(pickedIdx, snap(currentBands[pickedIdx], startFrac))

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                val finalFrac = dragFraction ?: startFrac
                                currentOnBandChange(pickedIdx, snap(currentBands[pickedIdx], finalFrac))
                                activeBandIndex = -1
                                dragFraction = null
                                change.consume()
                                break
                            }
                            change.consume()
                            val nextFrac = fractionAt(change.position.y, size.height, padPx)
                            dragFraction = nextFrac
                            currentOnBandChange(pickedIdx, snap(currentBands[pickedIdx], nextFrac))
                        }
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padY = 14.dp.toPx()
                val topY = padY
                val bottomY = size.height - padY
                val graphSpanY = (bottomY - topY).coerceAtLeast(1f)
                val bandCount = bands.size
                val slotW = size.width / bandCount.toFloat()

                fun yForFraction(f: Float): Float = bottomY - graphSpanY * f.coerceIn(0f, 1f)

                val barCount = smoothedSpectrum.size
                if (barCount > 0) {
                    val stepW = size.width / barCount.toFloat()
                    val barW = (stepW * 0.56f).coerceAtLeast(2.dp.toPx())
                    val corner = CornerRadius(barW * 0.45f, barW * 0.45f)
                    val maxBarHeight = size.height - 6.dp.toPx()

                    for (i in 0 until barCount) {
                        val amp = smoothedSpectrum[i].coerceIn(0f, 1f)
                        val barH = (maxBarHeight * amp).coerceAtLeast(3.dp.toPx())
                        val barLeft = i * stepW + (stepW - barW) * 0.5f
                        val barTop = size.height - barH
                        val barAlpha = if (enabled) 0.88f else 0.42f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.00f to accentEnd.copy(alpha = (0.35f + 0.65f * amp) * barAlpha),
                                0.55f to accentStart.copy(alpha = 0.55f * barAlpha),
                                1.00f to accentStart.copy(alpha = 0.14f * barAlpha),
                                startY = barTop,
                                endY = size.height,
                            ),
                            topLeft = Offset(barLeft, barTop),
                            size = Size(barW, barH),
                            cornerRadius = corner,
                        )
                    }
                }

                val firstZeroBand = bands.first()
                val zeroSpan = (firstZeroBand.maxMb - firstZeroBand.minMb).coerceAtLeast(1)
                val zeroY = yForFraction((0 - firstZeroBand.minMb).toFloat() / zeroSpan)
                drawLine(
                    color = colors.textPrimary.copy(alpha = if (isLight) 0.12f else 0.10f),
                    start = Offset(0f, zeroY),
                    end = Offset(size.width, zeroY),
                    strokeWidth = 1.dp.toPx(),
                )

                val nodePoints = bands.indices.map { i ->
                    val cx = slotW * (i + 0.5f)
                    val cy = yForFraction(bandFractions[i])
                    drawLine(
                        color = colors.textPrimary.copy(alpha = if (isLight) 0.10f else 0.08f),
                        start = Offset(cx, topY * 0.4f),
                        end = Offset(cx, size.height),
                        strokeWidth = 0.9.dp.toPx(),
                    )
                    Offset(cx, cy)
                }

                if (nodePoints.size >= 2) {
                    val splinePath = Path().apply {
                        moveTo(0f, nodePoints.first().y)
                        lineTo(nodePoints.first().x, nodePoints.first().y)
                        for (i in 0 until nodePoints.lastIndex) {
                            val p0 = nodePoints[i]
                            val p1 = nodePoints[i + 1]
                            val midX = (p0.x + p1.x) * 0.5f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                        lineTo(size.width, nodePoints.last().y)
                    }

                    val fillPath = Path().apply {
                        addPath(splinePath)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            0.0f to accentEnd.copy(alpha = if (enabled) 0.28f else 0.10f),
                            1.0f to Color.Transparent,
                            startY = topY,
                            endY = size.height,
                        ),
                    )

                    val curveGlow = if (enabled && !isNothing) accentEnd.copy(alpha = 0.42f) else Color.Transparent
                    if (curveGlow.alpha > 0f) {
                        drawPath(
                            path = splinePath,
                            color = curveGlow,
                            style = Stroke(
                                width = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    val curveColor = when {
                        !enabled -> colors.textSecondary.copy(alpha = 0.55f)
                        isLight -> accentStart
                        else -> Color.White.copy(alpha = 0.92f)
                    }
                    drawPath(
                        path = splinePath,
                        color = curveColor,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                nodePoints.forEachIndexed { index, pt ->
                    val isDraggingThis = index == activeBandIndex
                    val nodeAccent = if (enabled) accentEnd else colors.textSecondary
                    val haloRadius = if (isDraggingThis) 11.dp.toPx() else 8.dp.toPx()
                    val dotRadius = if (isDraggingThis) 6.dp.toPx() else 4.8.dp.toPx()

                    drawCircle(
                        color = nodeAccent.copy(alpha = if (isDraggingThis) 0.45f else 0.25f),
                        radius = haloRadius,
                        center = pt,
                    )
                    drawCircle(
                        color = Color.White,
                        radius = dotRadius,
                        center = pt,
                    )
                    drawCircle(
                        color = nodeAccent,
                        radius = dotRadius,
                        center = pt,
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        ) {
            bands.forEach { band ->
                Text(
                    text = formatHz(band.centerHz),
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 10.sp),
                    color = colors.textSecondary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PresetChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val selectedInk = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val pillShape = JoyTheme.shapes.pill

    val chipMod = when {
        selected -> Modifier
            .height(32.dp)
            .then(
                if (isNothing) {
                    Modifier
                } else {
                    Modifier.accentGlowShadow(
                        glowColor = colors.accentGlow.copy(alpha = if (isNeumorph) 0.28f else 0.38f),
                        offsetY = 2.dp,
                        blur = 7.dp,
                        cornerRadius = 16.dp,
                    )
                },
            )
            .clip(pillShape)
            .background(JoyAccent.brush)
            .then(
                if (!isNeumorph && !isNothing) {
                    Modifier.border(0.8.dp, Color.White.copy(alpha = 0.45f), pillShape)
                } else {
                    Modifier
                },
            )
        isNothing -> Modifier
            .height(32.dp)
            .clip(pillShape)
            .background(colors.nothingCanvas)
            .border(1.dp, colors.nothingBorder, pillShape)
        isNeumorph -> {
            val raisedPill = lerp(
                colors.neuSurface,
                Color.White,
                if (colors.isLight) 0.58f else 0.12f,
            )
            Modifier
                .height(32.dp)
                .neumorphicShadow(
                    shape = pillShape,
                    surfaceColor = raisedPill,
                    offset = 2.5.dp,
                    blur = 5.5.dp,
                    cornerRadius = 16.dp,
                    floating = true,
                )
                .clip(pillShape)
                .border(
                    0.6.dp,
                    Color.White.copy(alpha = if (colors.isLight) 0.76f else 0.14f),
                    pillShape,
                )
        }
        else -> Modifier
            .height(32.dp)
            .clip(pillShape)
            .background(colors.iconGlassFill)
            .border(0.75.dp, colors.iconGlassBorder, pillShape)
    }

    Box(
        modifier = chipMod
            .glassClickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = JoyTheme.typography.bodyMedium,
            color = if (selected) selectedInk else colors.textPrimary,
            maxLines = 1,
        )
    }
}

private fun fractionAt(y: Float, height: Int, pad: Float): Float {
    val span = (height - 2f * pad).coerceAtLeast(1f)
    return (1f - (y - pad) / span).coerceIn(0f, 1f)
}

private fun snap(band: EqBand, fraction: Float): Int {
    val raw = band.minMb + fraction.coerceIn(0f, 1f) * (band.maxMb - band.minMb)
    return ((raw / 50f).roundToInt() * 50).coerceIn(band.minMb, band.maxMb)
}

@Composable
private fun StrengthBlock(
    label: String,
    value: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    var drag by remember { mutableStateOf<Float?>(null) }
    val fraction = drag ?: (value / 1000f).coerceIn(0f, 1f)
    val shown = ((drag ?: (value / 1000f)) * 100f).roundToInt()

    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = JoyTheme.typography.labelMedium,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$shown%",
                style = JoyTheme.typography.labelMedium,
                color = if (enabled) colors.textPrimary else colors.textSecondary,
            )
        }
        GlassSeekBar(
            progress = fraction,
            buffered = 0f,
            onSeekPreview = { f ->
                drag = f
                onChange((f * 1000f).roundToInt())
            },
            onSeekCommit = { f ->
                onChange((f * 1000f).roundToInt())
                drag = null
            },
            activeColor = JoyAccent.end,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}