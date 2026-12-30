package com.example.joyit.feature.nowplaying

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.example.joyit.R
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration
import com.example.joyit.service.playback.HiResMeterState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

object CharacterVibeManifest {
    const val ASSET_DIR = "character_vibe"
    const val FRAME_COUNT = 75

    // Frames 40..68 (3.9s..6.7s): hands 100% lowered, closed-eyes blissful smile & sway
    const val PUT_ON_END_FRAME = 40
    const val VIBE_LOOP_START = 40
    const val VIBE_LOOP_END = 68

    const val PUT_ON_STEP_MS = 60L
    const val TAKE_OFF_STEP_MS = 48L
    const val VIBE_STEP_MS = 112L

    fun assetPath(frameIndex1Based: Int): String {
        val clamped = frameIndex1Based.coerceIn(1, FRAME_COUNT)
        return "$ASSET_DIR/frame_${clamped.toString().padStart(3, '0')}.webp"
    }
}

private val HoodieOrange = Color(0xFFFF6A00)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CharacterStageLayout(
    state: NowPlayingUiState,
    accent: Color,
    secondaryInk: Color,
    heroIconTint: Color,
    isFavorite: Boolean,
    favoritePulseTick: Int,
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
    voiceBoostBadge: String?,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onLyricsToggle: () -> Unit,
    onVoiceBoostClick: () -> Unit,
    onEqClick: () -> Unit,
    onModeClick: () -> Unit,
    onSleepClick: () -> Unit,
    onQueueClick: () -> Unit,
    lyricsContent: @Composable (Modifier) -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val inactiveInk = if (isLight) colors.textSecondary else Color.White.copy(alpha = 0.72f)
    val dockShape = RoundedCornerShape(26.dp)
    val dockFill = when {
        isNothing -> colors.nothingSurface
        isNeumorph -> colors.neuSurface
        isLight -> Color.White.copy(alpha = 0.88f)
        else -> lerp(colors.backgroundSecondary, Color.Black, 0.28f).copy(alpha = 0.76f)
    }
    val dockBorder = when {
        isNothing -> colors.nothingBorder
        isNeumorph -> if (isLight) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.08f)
        isLight -> Color.White.copy(alpha = 0.96f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 1) Centered 1:1 Square Studio Hero Card (full hair + headphones + hands, zero crop)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = lyricsOpen,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "charStageContent",
                modifier = Modifier.fillMaxSize(),
            ) { showingLyrics ->
                if (showingLyrics) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        lyricsContent(
                            Modifier
                                .widthIn(max = 420.dp)
                                .fillMaxSize(),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        NowPlayingCharacterStage(
                            isPlaying = state.isPlaying || state.wantsPlayback,
                            spectrum = spectrum,
                            readMeter = readMeter,
                            favoritePulseTick = favoritePulseTick,
                            onTogglePlayPause = onPlayPause,
                            isLight = isLight,
                            modifier = Modifier.padding(4.dp),
                        )
                    }
                }
            }
        }

        // 2) Airy floating Track Title + Favorite & Lyrics pills (clean breathing room)
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.title.ifBlank { "No track selected" },
                        style = JoyTheme.typography.titleLarge.copy(
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = state.subtitle.ifBlank { "JoyIT Studio" },
                        style = JoyTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FloatingActionOrb(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    active = isFavorite,
                    accent = accent,
                    inactiveTint = inactiveInk,
                    isLight = isLight,
                    onClick = onToggleFavorite,
                )
                FloatingActionOrb(
                    icon = Icons.Rounded.Lyrics,
                    contentDescription = "Lyrics",
                    active = lyricsOpen || hasLyrics,
                    accent = accent,
                    inactiveTint = inactiveInk,
                    isLight = isLight,
                    onClick = onLyricsToggle,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3) Clean slim Seekbar + timestamps
            GlassSeekBar(
                progress = shownFraction,
                buffered = bufferedFraction,
                onSeekPreview = onSeekPreview,
                onSeekCommit = onSeekCommit,
                enabled = duration > 0,
                activeColor = accent,
                trackColor = if (isLight) colors.textPrimary.copy(alpha = 0.13f) else Color.White.copy(alpha = 0.20f),
                bufferColor = if (isLight) colors.textPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.34f),
                isPlaybackProgress = true,
                isPlaying = state.isPlaying,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(shownPosition),
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = secondaryInk,
                )
                Text(
                    text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                    style = JoyTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = secondaryInk,
                    modifier = Modifier
                        .clip(JoyTheme.shapes.small)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onToggleRemainingTime,
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 4) Frosted Studio Control Dock (Transport + Utility strip)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isNothing && isLight) {
                            Modifier.shadow(
                                elevation = 12.dp,
                                shape = dockShape,
                                clip = false,
                                ambientColor = accent.copy(alpha = 0.12f),
                                spotColor = Color.Black.copy(alpha = 0.08f),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(dockShape)
                    .background(dockFill)
                    .border(1.dp, dockBorder, dockShape)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactDeckIcon(
                        icon = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        active = state.shuffle,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = onToggleShuffle,
                    )
                    CompactDeckIcon(
                        icon = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        active = true,
                        accent = colors.textPrimary,
                        inactiveTint = inactiveInk,
                        size = 46.dp,
                        iconSize = 29.dp,
                        showActiveBg = false,
                        onClick = onPrevious,
                    )
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .then(
                                if (!isNothing) {
                                    Modifier.shadow(
                                        elevation = 14.dp,
                                        shape = CircleShape,
                                        clip = false,
                                        ambientColor = JoyAccent.glow,
                                        spotColor = JoyAccent.glow,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clip(CircleShape)
                            .then(
                                if (isNothing) Modifier.background(accent)
                                else Modifier.background(JoyAccent.brush),
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (isNothing) accent else Color.White.copy(alpha = 0.50f),
                                shape = CircleShape,
                            )
                            .glassClickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (state.wantsPlayback) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.wantsPlayback) "Pause" else "Play",
                            tint = heroIconTint,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    CompactDeckIcon(
                        icon = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        active = true,
                        accent = colors.textPrimary,
                        inactiveTint = inactiveInk,
                        size = 46.dp,
                        iconSize = 29.dp,
                        showActiveBg = false,
                        enabled = state.canSkipNext,
                        onClick = onNext,
                    )
                    CompactDeckIcon(
                        icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        active = state.repeatMode != Player.REPEAT_MODE_OFF,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = onCycleRepeat,
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(0.8.dp)
                        .background(
                            if (isLight) colors.textPrimary.copy(alpha = 0.07f)
                            else Color.White.copy(alpha = 0.09f),
                        ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioToolButton(
                        icon = Icons.Rounded.GraphicEq,
                        label = "EQ",
                        active = eqActive,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        onClick = onEqClick,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolButton(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Vibe",
                        active = modeActive,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        onClick = onModeClick,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolButton(
                        icon = Icons.Rounded.RecordVoiceOver,
                        label = voiceBoostBadge ?: "Voice",
                        active = voiceBoostBadge != null,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        onClick = onVoiceBoostClick,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolButton(
                        icon = Icons.Rounded.Timer,
                        label = "Sleep",
                        active = sleepActive,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        onClick = onSleepClick,
                        modifier = Modifier.weight(1f),
                    )
                    StudioToolButton(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        label = "Queue",
                        active = false,
                        accent = accent,
                        inactiveTint = inactiveInk,
                        onClick = onQueueClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
@Composable
private fun FloatingActionOrb(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    inactiveTint: Color,
    isLight: Boolean,
    onClick: () -> Unit,
) {
    val bg = when {
        active -> accent.copy(alpha = if (isLight) 0.14f else 0.22f)
        isLight -> Color.White.copy(alpha = 0.80f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val stroke = when {
        active -> accent.copy(alpha = 0.45f)
        isLight -> Color.Black.copy(alpha = 0.06f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.9.dp, stroke, CircleShape)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) accent else inactiveTint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun CompactDeckIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    size: Dp = 38.dp,
    iconSize: Dp = 20.dp,
    showActiveBg: Boolean = true,
    enabled: Boolean = true,
) {
    val bgColor = if (active && showActiveBg) accent.copy(alpha = 0.14f) else Color.Transparent
    val tint = when {
        !enabled -> inactiveTint.copy(alpha = 0.35f)
        active -> accent
        else -> inactiveTint
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .then(if (enabled) Modifier.glassClickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun StudioToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) accent else inactiveTint
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) accent.copy(alpha = 0.13f) else Color.Transparent)
            .glassClickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NowPlayingCharacterStage(
    isPlaying: Boolean,
    spectrum: List<Float>,
    readMeter: () -> HiResMeterState,
    favoritePulseTick: Int,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
    cardCornerRadius: Dp = 32.dp,
    isLight: Boolean = false,
) {
    val context = LocalContext.current
    val currentPlaying by rememberUpdatedState(isPlaying)
    val currentSpectrum by rememberUpdatedState(spectrum)
    val currentReadMeter by rememberUpdatedState(readMeter)

    val framePool = remember(context) { CharacterFramePool(context) }
    var poolReady by remember { mutableStateOf(false) }
    var currentFrame by remember { mutableIntStateOf(if (isPlaying) CharacterVibeManifest.VIBE_LOOP_START else 1) }
    var displayedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var beatEnergy by remember { mutableFloatStateOf(0f) }

    DisposableEffect(framePool) {
        onDispose { framePool.clear() }
    }

    LaunchedEffect(framePool) {
        withContext(Dispatchers.IO) {
            framePool.preloadEncodedBytes()
        }
        val initial = withContext(Dispatchers.Default) {
            framePool.decode(currentFrame)
        }
        displayedBitmap = initial
        poolReady = true
    }

    LaunchedEffect(poolReady) {
        if (!poolReady) return@LaunchedEffect
        var pingPongDirection = 1
        while (true) {
            val targetFrame: Int
            val stepDelayMs: Long
            if (currentPlaying) {
                if (currentFrame < CharacterVibeManifest.PUT_ON_END_FRAME) {
                    targetFrame = currentFrame + 1
                    stepDelayMs = CharacterVibeManifest.PUT_ON_STEP_MS
                    pingPongDirection = 1
                } else {
                    var next = currentFrame + pingPongDirection
                    if (next > CharacterVibeManifest.VIBE_LOOP_END) {
                        pingPongDirection = -1
                        next = CharacterVibeManifest.VIBE_LOOP_END - 1
                    } else if (next < CharacterVibeManifest.VIBE_LOOP_START) {
                        pingPongDirection = 1
                        next = CharacterVibeManifest.VIBE_LOOP_START + 1
                    }
                    targetFrame = next
                    val speedBoostMs = (beatEnergy * 42f).toLong().coerceIn(0L, 42L)
                    stepDelayMs = (CharacterVibeManifest.VIBE_STEP_MS - speedBoostMs).coerceAtLeast(66L)
                }
            } else {
                if (currentFrame > 1) {
                    targetFrame = currentFrame - 1
                    stepDelayMs = CharacterVibeManifest.TAKE_OFF_STEP_MS
                    pingPongDirection = 1
                } else {
                    targetFrame = 1
                    stepDelayMs = 120L
                }
            }

            if (targetFrame != currentFrame) {
                val decoded = withContext(Dispatchers.Default) {
                    framePool.decode(targetFrame)
                }
                if (decoded != null) {
                    currentFrame = targetFrame
                    displayedBitmap = decoded
                }
            }
            delay(stepDelayMs)
        }
    }
    var beatPhase by remember { mutableFloatStateOf(0f) }
    var grooveBarLevels by remember { mutableStateOf(FloatArray(16)) }

    LaunchedEffect(Unit) {
        var smoothBeat = 0f
        var phaseRad = 0.0
        var lastSilentFallback = 0.0
        while (true) {
            val playing = currentPlaying
            if (playing) {
                val spec = currentSpectrum
                val meter = currentReadMeter()
                val bassEnergy = if (spec.isNotEmpty()) {
                    val bassCount = max(2, spec.size / 4)
                    var weightedSum = 0f
                    var weightTotal = 0f
                    for (i in 0 until bassCount.coerceAtMost(spec.size)) {
                        val w = 1.6f - (i.toFloat() / bassCount) * 0.8f
                        weightedSum += spec[i].coerceIn(0f, 1f) * w
                        weightTotal += w
                    }
                    if (weightTotal > 0f) (weightedSum / weightTotal).coerceIn(0f, 1f) else 0f
                } else {
                    0f
                }
                val peakDb = max(meter.peakLeftDb, meter.peakRightDb)
                val meterNorm = ((peakDb + 48f) / 48f).coerceIn(0f, 1f)
                val rawSignal = max(bassEnergy * 1.15f, meterNorm * 0.92f).coerceIn(0f, 1f)
                phaseRad += 0.19
                val targetBeat = if (rawSignal > 0.03f) {
                    lastSilentFallback = 0.0
                    rawSignal
                } else {
                    lastSilentFallback += 0.14
                    (0.28f + 0.24f * abs(sin(lastSilentFallback)).toFloat())
                }
                val coeff = if (targetBeat > smoothBeat) 0.52f else 0.18f
                smoothBeat += (targetBeat - smoothBeat) * coeff

                val nextBars = FloatArray(16)
                val hasLiveSpec = spec.any { it > 0.03f }
                for (i in nextBars.indices) {
                    val centerWeight = 1f - abs((i - 7.5f) / 8.5f) * 0.50f
                    val level = if (hasLiveSpec && spec.isNotEmpty()) {
                        val pos = (i.toFloat() / (nextBars.size - 1)) * (spec.size - 1)
                        val idx = pos.toInt().coerceIn(0, spec.lastIndex)
                        val nextIdx = (idx + 1).coerceAtMost(spec.lastIndex)
                        val frac = pos - idx
                        val raw = spec[idx] * (1f - frac) + spec[nextIdx] * frac
                        (raw * 0.95f + smoothBeat * 0.22f) * centerWeight
                    } else {
                        val wave = abs(sin(phaseRad * 1.15 + i * 0.58)).toFloat()
                        (0.16f + smoothBeat * 0.62f * wave) * centerWeight
                    }
                    nextBars[i] = level.coerceIn(0.08f, 1f)
                }
                grooveBarLevels = nextBars
            } else {
                smoothBeat *= 0.82f
                if (smoothBeat < 0.005f) smoothBeat = 0f
                val faded = FloatArray(16)
                for (i in faded.indices) {
                    faded[i] = (grooveBarLevels[i] * 0.82f).coerceAtLeast(0.05f)
                }
                grooveBarLevels = faded
            }
            beatEnergy = smoothBeat
            beatPhase = phaseRad.toFloat()
            delay(33L)
        }
    }

    var showPeaceFlash by remember { mutableStateOf(false) }
    LaunchedEffect(favoritePulseTick) {
        if (favoritePulseTick > 0) {
            showPeaceFlash = true
            delay(1_550L)
            showPeaceFlash = false
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.968f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
        label = "charPressScale",
    )

    val wearingHeadphones = currentFrame >= CharacterVibeManifest.PUT_ON_END_FRAME
    val vibeMotionScale by animateFloatAsState(
        targetValue = if (isPlaying && wearingHeadphones) 1f else 0f,
        animationSpec = tween(420),
        label = "vibeMotionScale",
    )
    val bounceY = beatEnergy * 4.0f * vibeMotionScale
    val headSwayDeg = sin(beatPhase * 0.72f) * (0.85f + beatEnergy * 0.85f) * vibeMotionScale
    val charZoom = 1.00f + beatEnergy * 0.025f * vibeMotionScale

    val cardShape = RoundedCornerShape(cardCornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .drawBehind {
                if (isPlaying && beatEnergy > 0.08f) {
                    val ringPad = 6.dp.toPx() + beatEnergy * 11.dp.toPx()
                    val cr = cardCornerRadius.toPx() + ringPad * 0.55f
                    drawRoundRect(
                        color = HoodieOrange.copy(alpha = 0.22f + beatEnergy * 0.26f),
                        topLeft = Offset(-ringPad, -ringPad),
                        size = Size(size.width + ringPad * 2f, size.height + ringPad * 2f),
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = 1.8.dp.toPx()),
                    )
                }
            }
            // Perfect 1:1 SQUARE card (height == width)
            .aspectRatio(1f, matchHeightConstraintsFirst = true)
            .clip(cardShape)
            .background(HoodieOrange)
            .border(
                width = 2.dp,
                color = Color.White,
                shape = cardShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onTogglePlayPause,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = displayedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = if (isPlaying) "Headphone companion vibing to music" else "Headphone companion resting",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0.28f)
                        scaleX = charZoom
                        scaleY = charZoom
                        translationY = bounceY.dp.toPx()
                        rotationZ = headSwayDeg
                    },
            )
        }

        // Left & right stereo mini equalizer pillars decorating the 1:1 studio margins
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            val sideCount = 7
            val centerY = size.height * 0.48f
            val stepY = 12.dp.toPx()
            val startY = centerY - ((sideCount - 1) * stepY) / 2f
            val maxBarLen = 22.dp.toPx()
            val barH = 3.5.dp.toPx()
            for (i in 0 until sideCount) {
                val lvl = grooveBarLevels.getOrElse(i * 2 % grooveBarLevels.size) { 0.15f }
                val len = (maxBarLen * lvl).coerceAtLeast(4.dp.toPx())
                val y = startY + i * stepY
                val alpha = 0.36f + lvl * 0.56f
                // Left pillar
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = Offset(0f, y - barH / 2f),
                    size = Size(len, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                )
                // Right pillar (mirrored)
                drawRoundRect(
                    color = Color.White.copy(alpha = alpha),
                    topLeft = Offset(size.width - len, y - barH / 2f),
                    size = Size(len, barH),
                    cornerRadius = CornerRadius(barH / 2f, barH / 2f),
                )
            }
        }

        // Minimal bottom beat-reactive waveform strip
        Canvas(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 36.dp, vertical = 10.dp)
                .height(16.dp),
        ) {
            val count = grooveBarLevels.size
            val gap = 4.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
            val maxBarH = size.height
            for (i in 0 until count) {
                val lvl = grooveBarLevels[i]
                val h = (maxBarH * lvl).coerceAtLeast(3.dp.toPx())
                val x = i * (barWidth + gap)
                val y = size.height - h
                drawRoundRect(
                    color = if (i % 3 == 0) Color.White.copy(alpha = 0.94f) else Color.White.copy(alpha = 0.66f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                )
            }
        }

        // Peace-sign celebration portrait flash when the user favorites/likes a track
        AnimatedVisibility(
            visible = showPeaceFlash,
            enter = fadeIn(tween(220)) + scaleIn(tween(260), initialScale = 0.94f),
            exit = fadeOut(tween(340)) + scaleOut(tween(320), targetScale = 1.03f),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.character_peace),
                    contentDescription = "Favorite vibe",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                0.0f to Color.Transparent,
                                0.65f to Color.Transparent,
                                1.0f to HoodieOrange.copy(alpha = 0.36f),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .border(1.dp, HoodieOrange.copy(alpha = 0.65f), CircleShape)
                        .padding(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = HoodieOrange,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

private class CharacterFramePool(private val context: Context) {
    private val encodedBytes = Array<ByteArray?>(CharacterVibeManifest.FRAME_COUNT + 1) { null }
    private val bitmapCache = LruCache<Int, Bitmap>(4)
    private val decodeOptions = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    @Synchronized
    fun preloadEncodedBytes() {
        for (index in 1..CharacterVibeManifest.FRAME_COUNT) {
            if (encodedBytes[index] != null) continue
            runCatching {
                context.assets.open(CharacterVibeManifest.assetPath(index)).use { input ->
                    encodedBytes[index] = input.readBytes()
                }
            }
        }
    }

    @Synchronized
    fun decode(frameIndex1Based: Int): Bitmap? {
        val idx = frameIndex1Based.coerceIn(1, CharacterVibeManifest.FRAME_COUNT)
        bitmapCache.get(idx)?.let { return it }
        val bytes = encodedBytes[idx] ?: runCatching {
            context.assets.open(CharacterVibeManifest.assetPath(idx)).use { it.readBytes() }.also {
                encodedBytes[idx] = it
            }
        }.getOrNull() ?: return null
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return null
        bitmapCache.put(idx, bmp)
        return bmp
    }

    @Synchronized
    fun clear() {
        bitmapCache.evictAll()
    }
}