package com.example.joyit.feature.nowplaying

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.service.playback.HiResMeterState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private val DeckCharcoal = Color(0xFF171819)
private val DeckWallMid = Color(0xFF1F2022)
private val DeckSunsetOrange = Color(0xFFE56414)
private val DeckSunsetGold = Color(0xFFF39C38)
private val DeckCream = Color(0xFFF1DAB1)
private val DeckTeal = Color(0xFF0E7B7A)
private val DeckTealLight = Color(0xFF39A39F)
private val DeckSilverTop = Color(0xFFD6C8B3)
private val DeckSilverMid = Color(0xFFB5A58E)
private val DeckSilverDark = Color(0xFF7D715E)
private val DeckCopper = Color(0xFFD96418)
private val DeckCopperLight = Color(0xFFF39B43)
private val DeckRedKey = Color(0xFFE6301C)

/**
 * Vintage cassette deck paired with a warm sunset half-sun and live orange-cream-teal spectrum.
 * All piano keys (Stop/Pause, RW/Prev, Play/Pause, FF/Next, Red-dot Favorite) are fully interactive.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RetroDeckStageLayout(
    state: NowPlayingUiState,
    accent: Color,
    isFavorite: Boolean,
    spectrum: List<Float>,
    readMeter: () -> HiResMeterState,
    shownFraction: Float,
    bufferedFraction: Float,
    shownPosition: Long,
    remaining: Long,
    duration: Long,
    showRemainingTime: Boolean,
    lyricsOpen: Boolean,
    hasLyrics: Boolean,
    eqActive: Boolean,
    modeActive: Boolean,
    sleepActive: Boolean,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLyricsToggle: () -> Unit,
    onEqClick: () -> Unit,
    onModeClick: () -> Unit,
    onSleepClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    val isPlaying = state.isPlaying || state.wantsPlayback
    val currentPlaying by rememberUpdatedState(isPlaying)
    val currentSpectrum by rememberUpdatedState(spectrum)
    val currentReadMeter by rememberUpdatedState(readMeter)

    var reelAngle by remember { mutableFloatStateOf(0f) }
    var barLevels by remember { mutableStateOf(FloatArray(25)) }
    var beatEnergy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var smoothBeat = 0f
        var phase = 0.0
        while (true) {
            if (currentPlaying) {
                reelAngle = (reelAngle + 2.6f) % 360f
                val spec = currentSpectrum
                val meter = currentReadMeter()
                val peakDb = max(meter.peakLeftDb, meter.peakRightDb)
                val meterNorm = ((peakDb + 48f) / 48f).coerceIn(0f, 1f)
                val hasSpec = spec.any { it > 0.03f }
                phase += 0.14
                val nextBars = FloatArray(25)
                var energySum = 0f
                for (i in nextBars.indices) {
                    val distCenter = abs(i - 12f) / 12f
                    val envelope = (1f - distCenter * 0.52f).coerceIn(0.28f, 1f)
                    val raw = if (hasSpec && spec.isNotEmpty()) {
                        val pos = (i.toFloat() / (nextBars.size - 1)) * (spec.size - 1)
                        val idx = pos.toInt().coerceIn(0, spec.lastIndex)
                        val nextIdx = (idx + 1).coerceAtMost(spec.lastIndex)
                        val frac = pos - idx
                        spec[idx] * (1f - frac) + spec[nextIdx] * frac
                    } else {
                        val w1 = abs(sin(phase + i * 0.42)).toFloat()
                        val w2 = abs(cos(phase * 0.7 - i * 0.28)).toFloat()
                        (0.22f + (w1 * 0.55f + w2 * 0.45f) * max(0.38f, meterNorm))
                    }
                    val target = (raw * 0.96f * envelope + meterNorm * 0.14f).coerceIn(0.10f, 1f)
                    val prev = barLevels[i]
                    val coeff = if (target > prev) 0.52f else 0.18f
                    nextBars[i] = prev + (target - prev) * coeff
                    energySum += nextBars[i]
                }
                barLevels = nextBars
                val targetBeat = (energySum / nextBars.size).coerceIn(0f, 1f)
                smoothBeat += (targetBeat - smoothBeat) * 0.28f
            } else {
                val decayed = FloatArray(25)
                for (i in decayed.indices) {
                    decayed[i] = (barLevels[i] * 0.85f).coerceAtLeast(0.06f)
                }
                barLevels = decayed
                smoothBeat *= 0.84f
            }
            beatEnergy = smoothBeat
            delay(33L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.00f to DeckCharcoal,
                    0.62f to DeckWallMid,
                    0.69f to Color(0xFFB56624),
                    0.76f to Color(0xFF422714),
                    1.00f to Color(0xFF0E0E0F),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Track Title header inside the matte charcoal stage
            Row(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title.ifBlank { "No track selected" },
                        style = JoyTheme.typography.titleMedium.copy(
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = DeckCream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Text(
                        text = state.subtitle.ifBlank { "Retro Deck" },
                        style = JoyTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = DeckCream.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (lyricsOpen || hasLyrics) DeckSunsetOrange.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                        .border(0.8.dp, if (lyricsOpen) DeckSunsetOrange else Color.White.copy(alpha = 0.16f), CircleShape)
                        .glassClickable(onClick = onLyricsToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (lyricsOpen || hasLyrics) DeckSunsetGold else DeckCream.copy(alpha = 0.72f),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            // Main Hero Stage: Lifted Sunset Half-Sun Waveform + Vintage Hardware Deck
            // (Lyrics float cleanly as a translucent overlay above the live scene.)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 10.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                // Sunset Half-Sun + Orange->Cream->Teal live vertical spectrum bars
                Canvas(
                    modifier = Modifier
                        .widthIn(max = 430.dp)
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 160.dp, max = 240.dp)
                        .padding(horizontal = 4.dp),
                ) {
                    val sunR = minOf(size.width * 0.42f, size.height * 0.88f)
                    val sunCenter = Offset(size.width / 2f, size.height * 0.99f)

                    // Orange half-sun behind the waveform
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFFF37D22).copy(alpha = 0.96f),
                            0.72f to DeckSunsetOrange.copy(alpha = 0.92f),
                            1.0f to Color(0xFFB3440A).copy(alpha = 0.85f),
                            center = sunCenter,
                            radius = sunR,
                        ),
                        radius = sunR,
                        center = sunCenter,
                    )

                    // 25 tall retro spectrum bars sweeping orange -> cream -> teal
                    val count = barLevels.size
                    val totalW = size.width * 0.96f
                    val startX = (size.width - totalW) / 2f
                    val slot = totalW / count
                    val barW = (slot * 0.56f).coerceAtLeast(3.dp.toPx())
                    val maxBarH = size.height * 0.95f

                    for (i in 0 until count) {
                        val t = i.toFloat() / (count - 1).coerceAtLeast(1)
                        val color = when {
                            t < 0.36f -> lerp(Color(0xFFD94F0C), DeckSunsetGold, t / 0.36f)
                            t < 0.50f -> lerp(DeckSunsetGold, DeckCream, (t - 0.36f) / 0.14f)
                            t < 0.62f -> lerp(DeckCream, DeckTealLight, (t - 0.50f) / 0.12f)
                            else -> lerp(DeckTealLight, DeckTeal, (t - 0.62f) / 0.38f)
                        }
                        val h = (maxBarH * barLevels[i]).coerceAtLeast(10.dp.toPx())
                        val x = startX + i * slot + (slot - barW) / 2f
                        val y = size.height - h
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to color.copy(alpha = 0.25f),
                                0.22f to color.copy(alpha = 0.95f),
                                1.0f to color.copy(alpha = 0.98f),
                            ),
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                        )
                    }
                }

                // Brushed silver & matte-black cassette deck body
                RetroDeckHardwareBody(
                    isPlaying = isPlaying,
                    isFavorite = isFavorite,
                    progress = shownFraction,
                    reelAngle = reelAngle,
                    beatEnergy = beatEnergy,
                    onStopPause = onPlayPause,
                    onPrev = onPrevious,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onFavorite = onToggleFavorite,
                    modifier = Modifier
                        .widthIn(max = 430.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.78f),
                )

                // Soft tabletop reflection under the deck
                Box(
                    modifier = Modifier
                        .widthIn(max = 430.dp)
                        .fillMaxWidth()
                        .height(16.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFDF8C35).copy(alpha = 0.38f + beatEnergy * 0.10f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )

                // Bottom lift spacer so the sunset deck floats cleanly in the upper-middle sweet spot
                Spacer(modifier = Modifier.weight(0.28f))
            }

            // Compact Seekbar + Micro Utility Bar
            Column(
                modifier = Modifier
                    .widthIn(max = 430.dp)
                    .fillMaxWidth()
                    .padding(bottom = 12.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                GlassSeekBar(
                    progress = shownFraction,
                    buffered = bufferedFraction,
                    onSeekPreview = onSeekPreview,
                    onSeekCommit = onSeekCommit,
                    enabled = duration > 0,
                    activeColor = DeckSunsetOrange,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    bufferColor = DeckTealLight.copy(alpha = 0.36f),
                    isPlaybackProgress = true,
                    isPlaying = state.isPlaying,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = formatDuration(shownPosition),
                        style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = DeckCream.copy(alpha = 0.72f),
                    )
                    Text(
                        text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                        style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        color = DeckCream.copy(alpha = 0.72f),
                        modifier = Modifier
                            .clip(JoyTheme.shapes.small)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onToggleRemainingTime,
                            )
                            .padding(horizontal = 4.dp),
                    )
                }
                // Voice Boost / Vibe / EQ / Sleep / Queue now sit in the unified QuickAudioMixStrip below.
            }
        }
    }
}

@Composable
private fun RetroDeckHardwareBody(
    isPlaying: Boolean,
    isFavorite: Boolean,
    progress: Float,
    reelAngle: Float,
    beatEnergy: Float,
    onStopPause: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // Top hardware knobs / micro-switches protruding above chassis
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left brushed rotary tuning knob
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(DeckSilverDark, DeckSilverTop, DeckSilverMid, DeckSilverDark),
                        ),
                    )
                    .border(0.6.dp, Color.Black.copy(alpha = 0.4f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
            )
            // Right micro switches
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(DeckSilverMid),
                )
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(8.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(if (isPlaying) DeckRedKey else Color(0xFF7A261C)),
                )
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(DeckSilverTop),
                )
            }
        }

        // Main two-tone hardware chassis
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF141516))
                .border(1.5.dp, DeckSilverDark.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Left matte-black slatted speaker grille
            Canvas(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0D0D0E))
                    .border(1.dp, Color(0xFF3A3631), RoundedCornerShape(6.dp)),
            ) {
                val slats = 19
                val padV = 8.dp.toPx()
                val step = (size.height - padV * 2f) / slats
                for (i in 0 until slats) {
                    val y = padV + i * step
                    drawLine(
                        color = Color(0xFF282726),
                        start = Offset(6.dp.toPx(), y),
                        end = Offset(size.width - 6.dp.toPx(), y),
                        strokeWidth = 2.2.dp.toPx(),
                    )
                }
                // Subtle orange pulse behind grille on bass hits
                if (beatEnergy > 0.08f) {
                    drawCircle(
                        color = DeckSunsetOrange.copy(alpha = beatEnergy * 0.14f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                    )
                }
            }

            // Right brushed silver cassette bay + interactive piano keys
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(DeckSilverTop, DeckSilverMid, Color(0xFF9F9079)),
                        ),
                    )
                    .border(1.dp, Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Recessed cassette tape window with dual spinning copper reels
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF141312))
                        .border(1.2.dp, Color(0xFF3E3831), RoundedCornerShape(5.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onPlayPause,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp)) {
                        val cy = size.height / 2f
                        val leftX = size.width * 0.28f
                        val rightX = size.width * 0.72f
                        val baseR = minOf(size.height * 0.37f, size.width * 0.16f)
                        val leftTapeR = baseR * (1.16f - progress.coerceIn(0f, 1f) * 0.26f)
                        val rightTapeR = baseR * (0.90f + progress.coerceIn(0f, 1f) * 0.26f)

                        // Dark tape spools behind copper hubs
                        drawCircle(Color(0xFF0A0909), radius = leftTapeR * 1.18f, center = Offset(leftX, cy))
                        drawCircle(Color(0xFF0A0909), radius = rightTapeR * 1.18f, center = Offset(rightX, cy))

                        // Spinning copper-orange aluminum reels
                        listOf(Offset(leftX, cy), Offset(rightX, cy)).forEach { center ->
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(DeckCopperLight, DeckCopper, Color(0xFF8C3507)),
                                    center = center,
                                    radius = baseR,
                                ),
                                radius = baseR,
                                center = center,
                            )
                            drawCircle(
                                color = Color(0xFF141414),
                                radius = baseR * 0.42f,
                                center = center,
                            )
                            rotate(degrees = reelAngle, pivot = center) {
                                for (k in 0 until 6) {
                                    val ang = (k * 60.0 * PI / 180.0).toFloat()
                                    val inner = baseR * 0.22f
                                    val outer = baseR * 0.46f
                                    drawLine(
                                        color = DeckSilverTop,
                                        start = Offset(center.x + inner * cos(ang), center.y + inner * sin(ang)),
                                        end = Offset(center.x + outer * cos(ang), center.y + outer * sin(ang)),
                                        strokeWidth = 2.dp.toPx(),
                                    )
                                }
                            }
                            drawCircle(
                                color = DeckSilverTop.copy(alpha = 0.5f),
                                radius = baseR * 0.92f,
                                center = center,
                                style = Stroke(width = 0.9.dp.toPx()),
                            )
                        }
                    }
                }

                // 5 real clickable piano-key hardware transport buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    DeckPianoKey(Icons.Rounded.Stop, "Pause", onClick = onStopPause, modifier = Modifier.weight(1f))
                    DeckPianoKey(Icons.Rounded.FastRewind, "Previous", onClick = onPrev, modifier = Modifier.weight(1f))
                    DeckPianoKey(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        active = isPlaying,
                        onClick = onPlayPause,
                        modifier = Modifier.weight(1f),
                    )
                    DeckPianoKey(Icons.Rounded.FastForward, "Next", onClick = onNext, modifier = Modifier.weight(1f))
                    // Signature Red-Dot Favorite Record Key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFFC8A682), Color(0xFF9F7E62))),
                            )
                            .border(0.9.dp, Color.Black.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                                onClick = onFavorite,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isFavorite) 12.dp else 10.dp)
                                .clip(CircleShape)
                                .background(if (isFavorite) DeckRedKey else Color(0xFF9E2C22))
                                .border(
                                    width = if (isFavorite) 1.dp else 0.dp,
                                    color = if (isFavorite) Color.White.copy(alpha = 0.8f) else Color.Transparent,
                                    shape = CircleShape,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckPianoKey(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    if (active) listOf(Color(0xFFB5A48B), Color(0xFF8C7D68))
                    else listOf(Color(0xFFE0D4C1), Color(0xFFB8A993)),
                ),
            )
            .border(0.9.dp, Color.Black.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFF1F1D1B),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun DeckToolChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (active) DeckSunsetGold else DeckCream.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) DeckSunsetOrange.copy(alpha = 0.22f) else Color.Transparent)
            .glassClickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
        )
    }
}