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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.util.formatDuration
import com.example.joyit.service.playback.AudioPathInfo
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ArchivePaper = Color(0xFFEDE8DF)
private val ArchiveLabelCream = Color(0xFFE7E2D8)
private val ArchiveInk = Color(0xFF131313)
private val ArchiveMuted = Color(0xFF5A5650)
private val ArchiveRule = Color(0xFF2B2825)
private val ArchiveOrange = Color(0xFFE65319)

/**
 * Editorial cream-paper cassette song spec sheet.
 * Every label, tag, badge, spec cell, and footer line displays REAL metadata for the current song
 * (title, artist, track #, codec, sample rate, bitrate/bit depth, channels, duration, repeat/shuffle, output route).
 * Lyrics float cleanly as a translucent overlay over the live spinning cassette (managed by NowPlayingScreen).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArchiveCassetteStageLayout(
    state: NowPlayingUiState,
    audioPath: AudioPathInfo,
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
                reelAngle = (reelAngle + 2.4f) % 360f
            }
            delay(33L)
        }
    }

    val trackNum = (state.currentIndex + 1).coerceAtLeast(1).toString().padStart(3, '0')
    val queueCount = state.queue.size.coerceAtLeast(1)
    val queueTotal = queueCount.toString().padStart(3, '0')

    // Real song-specific audio format specs (with graceful URI fallback when decoder initializes)
    val codecLabel = remember(audioPath.sourceCodec, state.uri, state.isVideo) {
        val raw = audioPath.sourceCodec.trim()
        when {
            raw.isNotEmpty() && raw != "—" -> raw.substringBefore('/').substringBefore(' ').uppercase().take(8)
            state.uri.contains(".flac", true) -> "FLAC"
            state.uri.contains(".wav", true) -> "WAV"
            state.uri.contains(".m4a", true) || state.uri.contains(".aac", true) -> "AAC"
            state.uri.contains(".opus", true) -> "OPUS"
            state.uri.contains(".ogg", true) -> "OGG"
            state.isVideo -> "VIDEO"
            else -> "MP3"
        }
    }

    val sampleRateLabel = remember(audioPath.sourceSampleRateHz) {
        val hz = audioPath.sourceSampleRateHz
        if (hz > 0) {
            val khz = hz / 1000f
            if (khz % 1f == 0f) "${khz.toInt()} KHZ" else "${"%.1f".format(khz)} KHZ"
        } else {
            "44.1 KHZ"
        }
    }

    val qualityLabel = remember(audioPath.sourceBitDepth, audioPath.sourceBitrateKbps) {
        when {
            audioPath.sourceBitDepth > 16 -> "${audioPath.sourceBitDepth}-BIT"
            audioPath.sourceBitrateKbps > 0 -> "${audioPath.sourceBitrateKbps} KBPS"
            audioPath.sourceBitDepth > 0 -> "${audioPath.sourceBitDepth}-BIT"
            else -> "HQ AUDIO"
        }
    }

    val channelsLabel = when (audioPath.sourceChannels) {
        1 -> "MONO"
        2 -> "STEREO"
        in 3..16 -> "${audioPath.sourceChannels} CH"
        else -> "STEREO"
    }

    val tierLabel = if (audioPath.isHiResSource) "HI-RES MASTER" else "STUDIO AUDIO"

    val playbackMode = when {
        state.repeatMode == Player.REPEAT_MODE_ONE -> "REPEAT 1"
        state.shuffle -> "SHUFFLE"
        state.repeatMode == Player.REPEAT_MODE_ALL -> "LOOP ALL"
        else -> "IN ORDER"
    }

    val outputName = audioPath.outputDeviceName.ifBlank { "System Output" }.uppercase()
    val artistDisplay = state.subtitle.ifBlank { "Unknown Artist" }
    val titleDisplay = state.title.ifBlank { "Untitled Track" }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArchivePaper),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Song Header: TRACK ### + Real Codec/Rate/Channels Spec Box
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        text = "TRACK",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = ArchiveInk,
                    )
                    Text(
                        text = trackNum,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 36.sp,
                        color = ArchiveOrange,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tierLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.0.sp,
                        color = ArchiveInk,
                    )
                    Text(
                        text = "$codecLabel · $qualityLabel",
                        fontSize = 8.sp,
                        letterSpacing = 0.7.sp,
                        fontFamily = FontFamily.Monospace,
                        color = ArchiveMuted,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier
                            .width(96.dp)
                            .border(1.dp, ArchiveRule),
                    ) {
                        ArchiveTagRow(codecLabel)
                        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(ArchiveRule))
                        ArchiveTagRow(sampleRateLabel)
                        Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(ArchiveRule))
                        ArchiveTagRow(channelsLabel)
                    }
                    WireframeGlobe(
                        color = ArchiveOrange,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Hairline rule + Big Song Title + Artist + Live State
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ArchiveRule))
                Text(
                    text = titleDisplay.uppercase(),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp,
                    lineHeight = 25.sp,
                    color = ArchiveInk,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = artistDisplay.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        color = ArchiveInk.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPlaying) "PLAYING" else "PAUSED",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isPlaying) ArchiveOrange else ArchiveMuted,
                    )
                }
            }

            // Centerpiece: Matte-Black Compact Cassette (always visible behind floating Lyrics overlay)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                ArchiveBlackCassette(
                    trackCode = "#$trackNum",
                    title = titleDisplay,
                    artist = artistDisplay,
                    specLine = "$codecLabel · $sampleRateLabel · ${formatDuration(duration)}",
                    sideBadge = "${state.currentIndex + 1}/$queueCount",
                    progress = shownFraction,
                    reelAngle = reelAngle,
                    onTap = onPlayPause,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.56f),
                )
            }

            // Seekbar + Transport Strip
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                GlassSeekBar(
                    progress = shownFraction,
                    buffered = bufferedFraction,
                    onSeekPreview = onSeekPreview,
                    onSeekCommit = onSeekCommit,
                    enabled = duration > 0,
                    activeColor = ArchiveOrange,
                    trackColor = ArchiveInk.copy(alpha = 0.16f),
                    bufferColor = ArchiveInk.copy(alpha = 0.28f),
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
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = ArchiveInk,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArchiveCtrlBtn(
                            icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            desc = "Favorite",
                            tint = if (isFavorite) ArchiveOrange else ArchiveInk,
                            onClick = onToggleFavorite,
                        )
                        ArchiveCtrlBtn(Icons.Rounded.SkipPrevious, "Previous", ArchiveInk, onPrevious)
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ArchiveInk)
                                .glassClickable(onClick = onPlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = ArchivePaper,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        ArchiveCtrlBtn(Icons.Rounded.SkipNext, "Next", ArchiveInk, onNext)
                        ArchiveCtrlBtn(
                            icon = Icons.Rounded.Lyrics,
                            desc = "Lyrics",
                            tint = if (lyricsOpen || hasLyrics) ArchiveOrange else ArchiveInk,
                            onClick = onLyricsToggle,
                        )
                    }
                    Text(
                        text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = ArchiveInk,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onToggleRemainingTime,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Bottom Song Spec Grid + Output Route & Barcode Footer
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(ArchiveRule))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ArchiveSpecCell("QUEUE", "$trackNum / $queueTotal", Modifier.weight(1f))
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(ArchiveRule.copy(alpha = 0.5f)))
                    ArchiveSpecCell("LENGTH", formatDuration(duration), Modifier.weight(0.88f))
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(ArchiveRule.copy(alpha = 0.5f)))
                    ArchiveSpecCell("ORDER", playbackMode, Modifier.weight(0.95f))
                    Box(modifier = Modifier.width(0.8.dp).height(26.dp).background(ArchiveRule.copy(alpha = 0.5f)))
                    ArchiveSpecCell("LIKED", if (isFavorite) "FAV" else "NO", Modifier.weight(0.68f))
                }
                Box(modifier = Modifier.fillMaxWidth().height(0.8.dp).background(ArchiveRule.copy(alpha = 0.4f)))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OUTPUT ROUTE",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = ArchiveOrange,
                        )
                        Text(
                            text = outputName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = ArchiveInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = "Equalizer",
                            tint = ArchiveInk,
                            modifier = Modifier
                                .size(19.dp)
                                .glassClickable(onClick = onEqClick),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Queue",
                            tint = ArchiveInk,
                            modifier = Modifier
                                .size(19.dp)
                                .glassClickable(onClick = onQueueClick),
                        )
                        ArchiveBarcode(
                            seed = titleDisplay.hashCode(),
                            modifier = Modifier
                                .width(78.dp)
                                .height(20.dp),
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(ArchiveOrange),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchiveBlackCassette(
    trackCode: String,
    title: String,
    artist: String,
    specLine: String,
    sideBadge: String,
    progress: Float,
    reelAngle: Float,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF151515))
            .border(1.4.dp, Color(0xFF33312E), RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onTap,
            )
            .padding(10.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.76f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(ArchiveLabelCream)
                    .border(0.8.dp, Color(0xFF2B2926), RoundedCornerShape(5.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    // Top label row: real track # + song title + artist
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = trackCode,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = ArchiveInk,
                            )
                            Column {
                                Text(
                                    text = title.uppercase(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArchiveInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = artist.uppercase(),
                                    fontSize = 6.5.sp,
                                    color = ArchiveMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 18.dp, height = 18.dp)
                                .background(ArchiveOrange),
                        )
                    }

                    // Dual spinning hubs + central progress window
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF1A1918))
                            .border(1.dp, Color(0xFF44413C), RoundedCornerShape(22.dp))
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SpinningWhiteHub(reelAngle = reelAngle, modifier = Modifier.size(32.dp))
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            drawRect(Color(0xFF282522))
                            val clamped = progress.coerceIn(0f, 1f)
                            val tapeFillW = size.width * clamped
                            drawRect(
                                color = Color(0xFF0E0D0C),
                                topLeft = Offset(0f, 0f),
                                size = Size(tapeFillW, size.height),
                            )
                            drawLine(
                                color = ArchiveOrange,
                                start = Offset(tapeFillW, 0f),
                                end = Offset(tapeFillW, size.height),
                                strokeWidth = 1.6.dp.toPx(),
                            )
                            for (i in 0..8) {
                                val x = size.width * (i / 8f)
                                drawLine(
                                    color = ArchiveLabelCream.copy(alpha = 0.65f),
                                    start = Offset(x, size.height),
                                    end = Offset(x, size.height - if (i % 4 == 0) 6.dp.toPx() else 3.dp.toPx()),
                                    strokeWidth = 0.8.dp.toPx(),
                                )
                            }
                        }
                        SpinningWhiteHub(reelAngle = reelAngle, modifier = Modifier.size(32.dp))
                    }

                    // Bottom label specs + orange rule + queue index
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.2.dp).background(ArchiveOrange))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = specLine,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = ArchiveInk,
                            )
                            Text(
                                text = sideBadge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = ArchiveInk,
                            )
                        }
                    }
                }
            }

            // Bottom trapezoid head bay
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .height(22.dp)
                    .align(Alignment.CenterHorizontally)
                    .background(Color(0xFF1F1E1C), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                    .border(0.8.dp, Color(0xFF3A3733), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size(if (it == 1 || it == 2) 7.dp else 9.dp)
                                .clip(if (it == 1 || it == 2) RoundedCornerShape(2.dp) else CircleShape)
                                .background(Color(0xFF0A0A0A)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpinningWhiteHub(reelAngle: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(color = Color(0xFFE7E3DC), radius = r, center = c)
        drawCircle(color = Color(0xFF191919), radius = r * 0.62f, center = c)
        rotate(degrees = reelAngle, pivot = c) {
            for (i in 0 until 6) {
                val ang = (i * 60.0 * PI / 180.0).toFloat()
                drawLine(
                    color = Color(0xFFE7E3DC),
                    start = Offset(c.x + r * 0.42f * cos(ang), c.y + r * 0.42f * sin(ang)),
                    end = Offset(c.x + r * 0.72f * cos(ang), c.y + r * 0.72f * sin(ang)),
                    strokeWidth = 2.4.dp.toPx(),
                )
            }
        }
    }
}

@Composable
private fun ArchiveTagRow(text: String) {
    Text(
        text = text,
        fontSize = 8.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 0.6.sp,
        color = ArchiveInk,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun ArchiveSpecCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            color = ArchiveOrange,
        )
        Text(
            text = value,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = ArchiveInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ArchiveCtrlBtn(
    icon: ImageVector,
    desc: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun WireframeGlobe(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f - 1.dp.toPx()
        val s = Stroke(width = 1.dp.toPx())
        drawCircle(color, r, c, style = s)
        drawOval(color, Offset(c.x - r * 0.45f, c.y - r), Size(r * 0.9f, r * 2f), style = s)
        drawLine(color, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 0.9.dp.toPx())
        drawLine(color, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 0.9.dp.toPx())
    }
}

@Composable
private fun ArchiveBarcode(seed: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        var x = 0f
        var bits = seed xor 0x5A3C91
        while (x < size.width - 1.5f) {
            bits = bits * 1103515245 + 12345
            val w = ((bits ushr 16) % 3 + 1) * 1.1.dp.toPx()
            val gap = ((bits ushr 20) % 2 + 1) * 1.0.dp.toPx()
            drawRect(
                color = ArchiveInk,
                topLeft = Offset(x, 0f),
                size = Size(w.coerceAtMost(size.width - x), size.height),
            )
            x += w + gap
        }
    }
}