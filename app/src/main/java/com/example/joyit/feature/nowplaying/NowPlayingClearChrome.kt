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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.util.formatDuration
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ChromeOledBlack = Color(0xFF060709)
private val ChromeAcrylicLight = Color(0xFFD5DBE2)
private val ChromeLabelPaper = Color(0xFFF3F4F6)
private val ChromeInk = Color(0xFF14181E)

/**
 * Horizontal transparent smoked-acrylic cassette on pure OLED black.
 * Dual side-by-side spinning reel hubs and corner rollers dynamically follow the app's active theme [accent],
 * and dark magnetic tape physically transfers from left spool to right spool as playback progresses.
 * Lyrics float cleanly as a translucent overlay over the live spinning cassette (managed by NowPlayingScreen).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClearChromeStageLayout(
    state: NowPlayingUiState,
    accent: Color,
    isFavorite: Boolean,
    shownFraction: Float,
    bufferedFraction: Float,
    shownPosition: Long,
    remaining: Long,
    duration: Long,
    showRemainingTime: Boolean,
    lyricsOpen: Boolean,
    hasLyrics: Boolean,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLyricsToggle: () -> Unit,
    onEqClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    val isPlaying = state.isPlaying || state.wantsPlayback
    val currentPlaying by rememberUpdatedState(isPlaying)
    var reelAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            if (currentPlaying) {
                reelAngle = (reelAngle + 2.8f) % 360f
            }
            delay(33L)
        }
    }

    val trackNum = (state.currentIndex + 1).coerceAtLeast(1).toString().padStart(2, '0')
    val queueSize = state.queue.size.coerceAtLeast(1).toString().padStart(2, '0')

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ChromeOledBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Subtle OLED studio header above the horizontal cassette
            Row(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title.ifBlank { "No track selected" },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Text(
                        text = state.subtitle.ifBlank { "Clear Chrome Deck" },
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.62f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isPlaying) "● PLAY" else "■ HOLD",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.8.sp,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }

            // Centerpiece: Horizontal Transparent Smoked-Acrylic Cassette
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                ClearChromeHorizontalCassette(
                    title = state.title.ifBlank { "REAL DEAL" },
                    artist = state.subtitle.ifBlank { "VINTAGE CHROME" },
                    trackLabel = "TRK $trackNum/$queueSize",
                    durationLabel = formatDuration(duration),
                    isPlaying = isPlaying,
                    progress = shownFraction,
                    reelAngle = reelAngle,
                    accent = accent,
                    onTap = onPlayPause,
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .fillMaxWidth()
                        .aspectRatio(1.56f),
                )
            }

            // OLED Seekbar + Transport Dock
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                GlassSeekBar(
                    progress = shownFraction,
                    buffered = bufferedFraction,
                    onSeekPreview = onSeekPreview,
                    onSeekCommit = onSeekCommit,
                    enabled = duration > 0,
                    activeColor = accent,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    bufferColor = accent.copy(alpha = 0.34f),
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
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Text(
                        text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onToggleRemainingTime,
                        ),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.9.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChromeIconBtn(Icons.Rounded.GraphicEq, "Equalizer", Color.White.copy(alpha = 0.78f), onEqClick)
                    ChromeIconBtn(
                        icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        desc = "Favorite",
                        tint = if (isFavorite) accent else Color.White.copy(alpha = 0.78f),
                        onClick = onToggleFavorite,
                    )
                    ChromeIconBtn(Icons.Rounded.SkipPrevious, "Previous", Color.White, onPrevious, iconSize = 27.dp)
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .border(1.2.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            .glassClickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    ChromeIconBtn(Icons.Rounded.SkipNext, "Next", Color.White, onNext, iconSize = 27.dp)
                    ChromeIconBtn(
                        icon = Icons.Rounded.Lyrics,
                        desc = "Lyrics",
                        tint = if (lyricsOpen || hasLyrics) accent else Color.White.copy(alpha = 0.78f),
                        onClick = onLyricsToggle,
                    )
                    ChromeIconBtn(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", Color.White.copy(alpha = 0.78f), onQueueClick)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClearChromeHorizontalCassette(
    title: String,
    artist: String,
    trackLabel: String,
    durationLabel: String,
    isPlaying: Boolean,
    progress: Float,
    reelAngle: Float,
    accent: Color,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = progress.coerceIn(0f, 1f)
    val shellShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .clip(shellShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF20242B),
                        Color(0xFF0D0F13),
                        Color(0xFF1A1E25),
                    ),
                ),
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.80f),
                        ChromeAcrylicLight.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.60f),
                    ),
                ),
                shape = shellShape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onTap,
            ),
    ) {
        // Horizontal smoked-acrylic interior: dual side-by-side spools, tape transfer L->R, rollers, screws
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val pad = 10.dp.toPx()

            // Molded inner chamber frame
            drawRoundRect(
                color = ChromeAcrylicLight.copy(alpha = 0.22f),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2f, h - pad * 2f),
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 1.3.dp.toPx()),
            )

            // Side-by-side dual spools in the middle-lower clear window
            val spoolY = h * 0.56f
            val leftX = w * 0.29f
            val rightX = w * 0.71f
            val hubR = minOf(w * 0.088f, h * 0.145f)
            val minTapeR = hubR * 1.18f
            val maxTapeR = minOf(hubR * 2.08f, w * 0.185f)

            // Physical magnetic tape transfer left -> right with playback progress
            val leftTapeR = maxTapeR - (maxTapeR - minTapeR) * p
            val rightTapeR = minTapeR + (maxTapeR - minTapeR) * p

            // Draw magnetic tape ribbon stretched across bottom rollers
            drawLine(
                color = Color(0xFF433228),
                start = Offset(w * 0.11f, h * 0.87f),
                end = Offset(w * 0.89f, h * 0.87f),
                strokeWidth = 2.dp.toPx(),
            )

            listOf(
                Triple(Offset(leftX, spoolY), leftTapeR, reelAngle),
                Triple(Offset(rightX, spoolY), rightTapeR, reelAngle),
            ).forEach { (center, tapeR, angle) ->
                // Dark tape pack
                drawCircle(color = Color(0xFF0A0A0B), radius = tapeR, center = center)
                // Fine concentric winding texture
                var rr = hubR * 1.08f
                while (rr < tapeR) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.045f),
                        radius = rr,
                        center = center,
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                    rr += 3.dp.toPx()
                }
                drawCircle(
                    color = Color(0xFF424752).copy(alpha = 0.55f),
                    radius = tapeR,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Theme-accent translucent hub
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.96f), accent.copy(alpha = 0.78f)),
                        center = center,
                        radius = hubR,
                    ),
                    radius = hubR,
                    center = center,
                )
                drawCircle(color = ChromeOledBlack, radius = hubR * 0.55f, center = center)

                // Rotating teeth & white speed dot
                rotate(degrees = angle, pivot = center) {
                    for (i in 0 until 6) {
                        val rad = (i * 60.0 * PI / 180.0).toFloat()
                        drawLine(
                            color = Color.White.copy(alpha = 0.88f),
                            start = Offset(center.x + hubR * 0.34f * cos(rad), center.y + hubR * 0.34f * sin(rad)),
                            end = Offset(center.x + hubR * 0.62f * cos(rad), center.y + hubR * 0.62f * sin(rad)),
                            strokeWidth = 2.8.dp.toPx(),
                        )
                    }
                    drawCircle(
                        color = Color.White,
                        radius = 2.2.dp.toPx(),
                        center = Offset(center.x + hubR * 0.78f, center.y),
                    )
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f),
                    radius = hubR * 0.94f,
                    center = center,
                    style = Stroke(width = 1.1.dp.toPx()),
                )
            }

            // Diagonal clear-acrylic specular reflections
            drawLine(
                color = Color.White.copy(alpha = 0.13f),
                start = Offset(w * 0.14f, h * 0.36f),
                end = Offset(w * 0.36f, h * 0.82f),
                strokeWidth = 7.dp.toPx(),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(w * 0.62f, h * 0.36f),
                end = Offset(w * 0.82f, h * 0.82f),
                strokeWidth = 4.5.dp.toPx(),
            )

            // Theme-accent bottom guide rollers
            listOf(Offset(w * 0.10f, h * 0.84f), Offset(w * 0.90f, h * 0.84f)).forEach { rc ->
                drawCircle(accent.copy(alpha = 0.94f), radius = 9.5.dp.toPx(), center = rc)
                drawCircle(Color.White.copy(alpha = 0.55f), radius = 6.dp.toPx(), center = rc, style = Stroke(width = 1.1.dp.toPx()))
                drawCircle(ChromeOledBlack, radius = 2.8.dp.toPx(), center = rc)
            }

            // Bottom center trapezoid head bay cutouts
            val bayW = w * 0.56f
            val bayH = h * 0.16f
            val bayX = (w - bayW) / 2f
            val bayY = h - bayH - 4.dp.toPx()
            drawRoundRect(
                color = Color(0xFF101318).copy(alpha = 0.82f),
                topLeft = Offset(bayX, bayY),
                size = Size(bayW, bayH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            drawRoundRect(
                color = ChromeAcrylicLight.copy(alpha = 0.25f),
                topLeft = Offset(bayX, bayY),
                size = Size(bayW, bayH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )

            // 4 head/capstan guide holes
            val holeY = bayY + bayH * 0.54f
            listOf(0.18f, 0.39f, 0.61f, 0.82f).forEachIndexed { idx, frac ->
                val hx = bayX + bayW * frac
                drawCircle(
                    color = ChromeOledBlack,
                    radius = if (idx == 0 || idx == 3) 4.8.dp.toPx() else 3.8.dp.toPx(),
                    center = Offset(hx, holeY),
                )
            }

            // 4 metallic corner Phillips screws
            val sOff = 12.dp.toPx()
            listOf(
                Offset(sOff, sOff),
                Offset(w - sOff, sOff),
                Offset(sOff, h - sOff),
                Offset(w - sOff, h - sOff),
            ).forEach { sc ->
                drawCircle(ChromeAcrylicLight.copy(alpha = 0.86f), radius = 4.6.dp.toPx(), center = sc)
                drawLine(ChromeOledBlack.copy(alpha = 0.78f), Offset(sc.x - 2.6.dp.toPx(), sc.y), Offset(sc.x + 2.6.dp.toPx(), sc.y), 1.1.dp.toPx())
                drawLine(ChromeOledBlack.copy(alpha = 0.78f), Offset(sc.x, sc.y - 2.6.dp.toPx()), Offset(sc.x, sc.y + 2.6.dp.toPx()), 1.1.dp.toPx())
            }
        }

        // Top Horizontal Paper Label Strip (100% readable song title, artist, play badge)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ChromeLabelPaper)
                .border(1.dp, Color.Black.copy(alpha = 0.22f), RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left accent stripe
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accent),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title.uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.4.sp,
                    color = Color(0xFF0E4A8F),
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                )
                Text(
                    text = "${artist.uppercase()}  ·  $durationLabel",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = ChromeInk.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(
                modifier = Modifier.padding(end = 10.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (isPlaying) "▶ PLAY" else "■ HOLD",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = accent,
                    maxLines = 1,
                )
                Text(
                    text = trackLabel,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = ChromeInk.copy(alpha = 0.62f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ChromeIconBtn(
    icon: ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit,
    iconSize: Dp = 20.dp,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(iconSize))
    }
}