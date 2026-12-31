package com.example.joyit.feature.nowplaying

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.joyit.core.designsystem.components.GlassSeekBar
import com.example.joyit.core.designsystem.components.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.image.AudioArtwork
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.joyit.data.local.TrackMetadataStore
import com.example.joyit.core.util.formatDuration
import com.example.joyit.data.local.PlayerControlsPrefs
import com.example.joyit.data.lyrics.LyricsDocument
import com.example.joyit.service.playback.AudioPathInfo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Turntable Now Playing stage:
 * - Half-cropped glossy vinyl platter extending off the left edge with concentric grooves & sheen
 * - Circular rotating album artwork center label (smoothly freezes on pause)
 * - Brushed-silver metallic tonearm that swings smoothly onto the record while playing
 * - Vertical right-side control dock (Shuffle, Repeat, Favorite, Previous, Play/Pause, Next)
 * - Bottom deck with marquee title/artist, live synced lyric preview, themed animated seekbar,
 *   audio format/quality pill, compact volume slider, and Lyrics / EQ / Queue footer.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TurntableStageLayout(
    state: NowPlayingUiState,
    audioPath: AudioPathInfo,
    lyricsDoc: LyricsDocument,
    lyricsOffsetMs: Long,
    accent: Color,
    isFavorite: Boolean,
    controlsPrefs: PlayerControlsPrefs,
    volume: Float,
    shownFraction: Float,
    bufferedFraction: Float,
    shownPosition: Long,
    remaining: Long,
    duration: Long,
    showRemainingTime: Boolean,
    lyricsOpen: Boolean,
    eqActive: Boolean,
    sleepActive: Boolean,
    onBack: () -> Unit,
    onSwitchLayout: () -> Unit,
    onMoreClick: () -> Unit,
    onToggleRemainingTime: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onSeekCommit: (Float) -> Unit,
    onVolumePreview: (Float) -> Unit,
    onVolumeCommit: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onLyricsToggle: () -> Unit,
    onEqClick: () -> Unit,
    onSleepClick: () -> Unit,
    onQueueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNothing = colors.isNothing
    val primaryInk = colors.textPrimary
    val secondaryInk = colors.textSecondary
    val mutedInk = colors.textTertiary
    val onAccent = if (accent.luminance() > 0.65f) Color(0xFF111111) else Color.White
    val context = LocalContext.current
    val density = LocalDensity.current

    // Smooth vinyl disc rotation that pauses in place (33.3 RPM ~ 20s per revolution)
    val rotationDeg = remember { Animatable(0f) }
    LaunchedEffect(state.isPlaying) {
        if (!state.isPlaying) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            rotationDeg.snapTo((rotationDeg.value + deltaSec * 18f) % 360f)
            lastNanos = frameNanos
        }
    }

    // Smooth tonearm engagement angle: swings onto vinyl when playing, parks outward when paused
    val tonearmEngagement by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0f,
        animationSpec = if (state.isPlaying) {
            spring(dampingRatio = 0.78f, stiffness = 90f)
        } else {
            tween(durationMillis = 520)
        },
        label = "turntableTonearm",
    )

    val activeLyric = remember(lyricsDoc, shownPosition, lyricsOffsetMs) {
        resolveActiveLyricText(lyricsDoc, shownPosition + lyricsOffsetMs)
    }

    val qualityLabel = remember(audioPath) {
        buildTurntableQualityLabel(audioPath)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Hero vinyl platter + tonearm drawn full-bleed across the top & middle stage
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val stageW = constraints.maxWidth.toFloat()
            val stageH = constraints.maxHeight.toFloat()

            // Crop vinyl platter off the left edge so its center sits near x = 2% of width
            val vinylRadiusPx = min(stageW * 0.70f, stageH * 0.34f).coerceAtLeast(180f)
            val vinylCenterPx = Offset(
                x = stageW * 0.03f,
                y = stageH * 0.345f,
            )
            val labelRadiusPx = vinylRadiusPx * 0.455f
            val labelDiameterDp: Dp = with(density) { (labelRadiusPx * 2f).toDp() }
            val labelOffsetX = (vinylCenterPx.x - labelRadiusPx).roundToInt()
            val labelOffsetY = (vinylCenterPx.y - labelRadiusPx).roundToInt()

            // Ambient soft glow under the vinyl edge
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isLight) 0.24f else 0.55f),
                            Color.Transparent,
                        ),
                        center = vinylCenterPx,
                        radius = vinylRadiusPx * 1.18f,
                    ),
                    radius = vinylRadiusPx * 1.18f,
                    center = vinylCenterPx,
                )

                // Deep obsidian vinyl platter disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF191B1E),
                            Color(0xFF0E1012),
                            Color(0xFF08090B),
                            Color(0xFF15171A),
                        ),
                        center = vinylCenterPx,
                        radius = vinylRadiusPx,
                    ),
                    radius = vinylRadiusPx,
                    center = vinylCenterPx,
                )

                // Outer bevel rim highlight
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.04f),
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.04f),
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.04f),
                        ),
                        center = vinylCenterPx,
                    ),
                    radius = vinylRadiusPx - 1.5f,
                    center = vinylCenterPx,
                    style = Stroke(width = 2.5f),
                )

                // Concentric micro-grooves
                val grooveStart = labelRadiusPx * 1.07f
                val grooveEnd = vinylRadiusPx * 0.965f
                val grooveCount = 30
                val step = (grooveEnd - grooveStart) / grooveCount
                for (i in 0..grooveCount) {
                    val r = grooveStart + i * step
                    val isMajor = i % 7 == 0
                    drawCircle(
                        color = if (isMajor) {
                            Color.White.copy(alpha = 0.075f)
                        } else {
                            Color.White.copy(alpha = if (i % 2 == 0) 0.032f else 0.016f)
                        },
                        radius = r,
                        center = vinylCenterPx,
                        style = Stroke(width = if (isMajor) 1.5f else 0.9f),
                    )
                }

                // Dual specular vinyl sheen wedges rotating subtly with the platter
                val sheenAngle = -32f + sin((rotationDeg.value * PI / 180.0).toFloat()) * 4f
                rotate(degrees = sheenAngle, pivot = vinylCenterPx) {
                    drawArc(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.11f),
                                Color.White.copy(alpha = 0.03f),
                                Color.Transparent,
                            ),
                            center = vinylCenterPx,
                            radius = vinylRadiusPx,
                        ),
                        startAngle = -24f,
                        sweepAngle = 42f,
                        useCenter = true,
                        topLeft = Offset(vinylCenterPx.x - vinylRadiusPx, vinylCenterPx.y - vinylRadiusPx),
                        size = Size(vinylRadiusPx * 2f, vinylRadiusPx * 2f),
                    )
                    drawArc(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = vinylCenterPx,
                            radius = vinylRadiusPx,
                        ),
                        startAngle = 152f,
                        sweepAngle = 36f,
                        useCenter = true,
                        topLeft = Offset(vinylCenterPx.x - vinylRadiusPx, vinylCenterPx.y - vinylRadiusPx),
                        size = Size(vinylRadiusPx * 2f, vinylRadiusPx * 2f),
                    )
                }
            }

            // Rotating circular album artwork label
            Box(
                modifier = Modifier
                    .offset { IntOffset(labelOffsetX, labelOffsetY) }
                    .size(labelDiameterDp)
                    .graphicsLayer { rotationZ = rotationDeg.value }
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF23252C),
                                accent.copy(alpha = 0.45f),
                            ),
                        ),
                    )
                    .border(2.5.dp, Color(0xFF0A0B0D), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (state.uri.isNotBlank()) {
                    val metadataRevision by TrackMetadataStore.revision.collectAsStateWithLifecycle()
                    val request = remember(context, state.uri, state.isVideo, metadataRevision) {
                        ImageRequest.Builder(context)
                            .data(if (state.isVideo) state.uri else AudioArtwork(state.uri, null, revision = metadataRevision))
                            .apply { if (state.isVideo) videoFrameMillis(1_000) }
                            .crossfade(280)
                            .build()
                    }
                    SubcomposeAsyncImage(
                        model = request,
                        contentDescription = state.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(accent.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = primaryInk.copy(alpha = 0.7f),
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                        },
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = primaryInk.copy(alpha = 0.65f),
                        modifier = Modifier.size(48.dp),
                    )
                }

                // Center spindle ring & hole
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B0C0E))
                        .border(1.5.dp, Color.White.copy(alpha = 0.50f), CircleShape),
                )
            }

            // Brushed-silver metallic tonearm anchored at upper right
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pivot = Offset(x = stageW * 0.805f, y = stageH * 0.19f)
                val armLength = min(stageW * 0.58f, stageH * 0.285f)
                // Parked angle ~ -24° (right edge), playing angle ~ +10° (resting on vinyl grooves)
                val armAngleDeg = 18f + (1f - tonearmEngagement) * -19f

                // Pivot pedestal shadow
                drawCircle(
                    color = Color.Black.copy(alpha = if (isLight) 0.22f else 0.52f),
                    radius = 28.dp.toPx(),
                    center = pivot + Offset(3.dp.toPx(), 6.dp.toPx()),
                )

                // Dark cylindrical base mount
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF282B30), Color(0xFF0F1114)),
                        center = pivot + Offset(-4.dp.toPx(), -4.dp.toPx()),
                        radius = 23.dp.toPx(),
                    ),
                    radius = 23.dp.toPx(),
                    center = pivot,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = 23.dp.toPx(),
                    center = pivot,
                    style = Stroke(width = 1.dp.toPx()),
                )

                rotate(degrees = armAngleDeg, pivot = pivot) {
                    val backEnd = Offset(pivot.x + 14.dp.toPx(), pivot.y - 22.dp.toPx())
                    val midBend = Offset(pivot.x - armLength * 0.50f, pivot.y + armLength * 0.44f)
                    val tip = Offset(pivot.x - armLength * 0.66f, pivot.y + armLength * 0.68f)
                    val shadowOff = Offset(6.dp.toPx(), 9.dp.toPx())

                    val armPath = Path().apply {
                        moveTo(backEnd.x, backEnd.y)
                        lineTo(pivot.x, pivot.y)
                        lineTo(midBend.x, midBend.y)
                        lineTo(tip.x, tip.y)
                    }
                    val shadowPath = Path().apply {
                        moveTo(backEnd.x + shadowOff.x, backEnd.y + shadowOff.y)
                        lineTo(pivot.x + shadowOff.x, pivot.y + shadowOff.y)
                        lineTo(midBend.x + shadowOff.x, midBend.y + shadowOff.y)
                        lineTo(tip.x + shadowOff.x, tip.y + shadowOff.y)
                    }

                    // Drop shadow under arm tube
                    drawPath(
                        path = shadowPath,
                        color = Color.Black.copy(alpha = if (isLight) 0.16f else 0.36f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Metallic silver arm tube body
                    drawPath(
                        path = armPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF9EA4AE), Color(0xFFF2F4F8), Color(0xFF7D838E)),
                            start = pivot,
                            end = tip,
                        ),
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Crisp specular highlight line along top of arm
                    drawPath(
                        path = armPath,
                        color = Color.White.copy(alpha = 0.85f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Cylindrical metallic counterweight at rear
                    drawCircle(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFE5E8EE), Color(0xFF757B86)),
                            start = backEnd + Offset(-8.dp.toPx(), -8.dp.toPx()),
                            end = backEnd + Offset(8.dp.toPx(), 8.dp.toPx()),
                        ),
                        radius = 11.dp.toPx(),
                        center = backEnd,
                    )

                    // Center brushed aluminum gimbal cap
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFF8F9FB), Color(0xFF9EA4AE), Color(0xFF4F545C)),
                            center = pivot + Offset(-3.dp.toPx(), -3.dp.toPx()),
                            radius = 14.dp.toPx(),
                        ),
                        radius = 12.dp.toPx(),
                        center = pivot,
                    )
                    drawCircle(
                        color = Color(0xFF202226),
                        radius = 2.8.dp.toPx(),
                        center = pivot + Offset(-3.dp.toPx(), -3.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0xFF202226),
                        radius = 2.8.dp.toPx(),
                        center = pivot + Offset(4.dp.toPx(), 4.dp.toPx()),
                    )

                    // Headshell & cartridge resting on the groove
                    val headAngle = atan2Deg(tip.y - midBend.y, tip.x - midBend.x)
                    rotate(degrees = headAngle - 90f, pivot = tip) {
                        drawRoundRect(
                            color = Color(0xFF14161A),
                            topLeft = Offset(tip.x - 6.dp.toPx(), tip.y - 3.dp.toPx()),
                            size = Size(12.dp.toPx(), 20.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        )
                        drawRoundRect(
                            color = Color(0xFFDDE1E8),
                            topLeft = Offset(tip.x - 6.dp.toPx(), tip.y - 3.dp.toPx()),
                            size = Size(12.dp.toPx(), 20.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        // Stylus cue wire
                        drawLine(
                            color = Color(0xFFC8CDD6),
                            start = Offset(tip.x + 6.dp.toPx(), tip.y + 4.dp.toPx()),
                            end = Offset(tip.x + 12.dp.toPx(), tip.y + 12.dp.toPx()),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // 2. Top bar + right-side vertical control dock + bottom deck layered cleanly
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            ) {
                // Sleek top header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TurntableTopButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close player",
                        tint = primaryInk,
                        onClick = onBack,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (state.isVideo) "AUDIO MODE" else "NOW PLAYING",
                            style = JoyTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                letterSpacing = 2.4.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = secondaryInk,
                            maxLines = 1,
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TurntableHeaderIcon(
                            icon = Icons.Rounded.Lyrics,
                            contentDescription = "Lyrics",
                            tint = if (lyricsOpen) accent else secondaryInk,
                            onClick = onLyricsToggle,
                        )
                        TurntableHeaderIcon(
                            icon = Icons.Rounded.Bedtime,
                            contentDescription = "Sleep timer",
                            tint = if (sleepActive) accent else secondaryInk,
                            onClick = onSleepClick,
                        )
                        TurntableHeaderIcon(
                            icon = Icons.Rounded.ViewCarousel,
                            contentDescription = "Switch layout",
                            tint = secondaryInk,
                            onClick = onSwitchLayout,
                        )
                        TurntableHeaderIcon(
                            icon = Icons.Rounded.MoreHoriz,
                            contentDescription = "More options",
                            tint = secondaryInk,
                            onClick = onMoreClick,
                        )
                    }
                }

                // Middle stage: pushes vertical dock to the right edge beside the vinyl platter
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (controlsPrefs.showShuffle) {
                            TurntableDockButton(
                                icon = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                active = state.shuffle,
                                accent = accent,
                                tint = if (state.shuffle) accent else primaryInk.copy(alpha = 0.85f),
                                onClick = onToggleShuffle,
                            )
                        }
                        if (controlsPrefs.showRepeat) {
                            val repeatActive = state.repeatMode != Player.REPEAT_MODE_OFF
                            TurntableDockButton(
                                icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = "Repeat",
                                active = repeatActive,
                                accent = accent,
                                tint = if (repeatActive) accent else primaryInk.copy(alpha = 0.85f),
                                onClick = onCycleRepeat,
                            )
                        }
                        if (controlsPrefs.showFavorite) {
                            TurntableDockButton(
                                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                active = isFavorite,
                                accent = accent,
                                tint = if (isFavorite) accent else primaryInk.copy(alpha = 0.85f),
                                onClick = onToggleFavorite,
                            )
                        }
                        TurntableDockButton(
                            icon = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            active = false,
                            accent = accent,
                            tint = primaryInk,
                            onClick = onPrevious,
                        )
                        // Accent-filled rounded squircle Play/Pause button
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .then(
                                    if (!isNothing) {
                                        Modifier.shadow(
                                            elevation = 12.dp,
                                            shape = RoundedCornerShape(16.dp),
                                            ambientColor = JoyAccent.glow.copy(alpha = 0.5f),
                                            spotColor = JoyAccent.glow.copy(alpha = 0.5f),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent)
                                .glassClickable(onClick = onPlayPause),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (state.wantsPlayback) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.wantsPlayback) "Pause" else "Play",
                                tint = onAccent,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        TurntableDockButton(
                            icon = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            active = false,
                            accent = accent,
                            tint = if (state.canSkipNext) primaryInk else mutedInk,
                            enabled = state.canSkipNext,
                            onClick = onNext,
                        )
                    }
                }

                // 3. Bottom metadata, live lyric preview, seekbar, quality pill, volume, utility dock
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp),
                ) {
                    Text(
                        text = state.title,
                        style = JoyTheme.typography.headlineLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = primaryInk,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .basicMarquee(iterations = Int.MAX_VALUE),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = state.subtitle,
                        style = JoyTheme.typography.bodyMedium,
                        color = secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(0.84f),
                    )

                    if (controlsPrefs.showLyricsLine && activeLyric != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onLyricsToggle,
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = activeLyric,
                                style = JoyTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = primaryInk.copy(alpha = 0.88f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open lyrics",
                                tint = secondaryInk,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Playback progress bar automatically respects user's chosen SeekBarStyle
                    GlassSeekBar(
                        progress = shownFraction,
                        buffered = bufferedFraction,
                        onSeekPreview = onSeekPreview,
                        onSeekCommit = onSeekCommit,
                        enabled = duration > 0,
                        activeColor = accent,
                        trackColor = if (isLight) {
                            colors.textPrimary.copy(alpha = 0.14f)
                        } else {
                            Color.White.copy(alpha = 0.18f)
                        },
                        bufferColor = if (isLight) {
                            colors.textPrimary.copy(alpha = 0.24f)
                        } else {
                            Color.White.copy(alpha = 0.30f)
                        },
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
                            style = JoyTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                            ),
                            color = secondaryInk,
                        )
                        Text(
                            text = if (showRemainingTime) "-${formatDuration(remaining)}" else formatDuration(duration),
                            style = JoyTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                            ),
                            color = secondaryInk,
                            modifier = Modifier
                                .clip(JoyTheme.shapes.small)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onToggleRemainingTime,
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }

                    if (qualityLabel != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = qualityLabel,
                                style = JoyTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = if (audioPath.isHiResSource) accent else secondaryInk,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isLight) {
                                            colors.textPrimary.copy(alpha = 0.06f)
                                        } else {
                                            Color.White.copy(alpha = 0.07f)
                                        },
                                    )
                                    .border(
                                        width = 0.6.dp,
                                        color = if (audioPath.isHiResSource) {
                                            accent.copy(alpha = 0.40f)
                                        } else if (isLight) {
                                            colors.textPrimary.copy(alpha = 0.12f)
                                        } else {
                                            Color.White.copy(alpha = 0.12f)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (controlsPrefs.showVolumeSlider) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (volume <= 0.01f) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeDown
                                },
                                contentDescription = "Mute volume",
                                tint = if (volume <= 0.01f) mutedInk else secondaryInk,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onToggleMute,
                                    ),
                            )
                            GlassSeekBar(
                                progress = volume,
                                buffered = 0f,
                                onSeekPreview = onVolumePreview,
                                onSeekCommit = onVolumeCommit,
                                activeColor = accent,
                                trackColor = if (isLight) {
                                    colors.textPrimary.copy(alpha = 0.12f)
                                } else {
                                    Color.White.copy(alpha = 0.14f)
                                },
                                bufferColor = accent.copy(alpha = 0.25f),
                                trackHeight = 14.dp,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = secondaryInk,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Bottom utility dock matching reference: Lyrics · EQ · Queue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TurntableUtilityAction(
                            icon = Icons.Rounded.Lyrics,
                            label = "Lyrics",
                            active = lyricsOpen,
                            accent = accent,
                            idleColor = secondaryInk,
                            onClick = onLyricsToggle,
                        )
                        TurntableUtilityAction(
                            icon = Icons.Rounded.GraphicEq,
                            label = "EQ",
                            active = eqActive,
                            accent = accent,
                            idleColor = secondaryInk,
                            onClick = onEqClick,
                        )
                        val queueText = if (state.queue.isNotEmpty()) {
                            "Queue (${state.queue.size})"
                        } else {
                            "Queue"
                        }
                        TurntableUtilityAction(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            label = queueText,
                            active = false,
                            accent = accent,
                            idleColor = secondaryInk,
                            onClick = onQueueClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TurntableTopButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isLight) {
                    Color.White.copy(alpha = 0.72f)
                } else {
                    Color(0xFF1D1F24).copy(alpha = 0.85f)
                },
            )
            .border(
                width = 0.8.dp,
                color = if (isLight) {
                    colors.textPrimary.copy(alpha = 0.14f)
                } else {
                    Color.White.copy(alpha = 0.16f)
                },
                shape = RoundedCornerShape(12.dp),
            )
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TurntableHeaderIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .glassClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun TurntableDockButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    accent: Color,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val bg = when {
        active -> accent.copy(alpha = if (isLight) 0.16f else 0.22f)
        isLight -> Color.White.copy(alpha = 0.72f)
        else -> Color(0xFF1C1E23).copy(alpha = 0.82f)
    }
    val stroke = when {
        active -> accent.copy(alpha = 0.55f)
        isLight -> colors.textPrimary.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.14f)
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bg)
            .border(0.8.dp, stroke, CircleShape)
            .then(
                if (enabled) Modifier.glassClickable(onClick = onClick) else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun TurntableUtilityAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    idleColor: Color,
    onClick: () -> Unit,
) {
    val tint = if (active) accent else idleColor
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = JoyTheme.typography.labelMedium.copy(
                fontSize = 10.5.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
        )
    }
}

private fun resolveActiveLyricText(doc: LyricsDocument, adjustedPosMs: Long): String? {
    if (doc.isEmpty) return null
    if (!doc.isSynced) {
        return doc.lines.firstOrNull { it.text.isNotBlank() }?.text?.trim()
    }
    var best: String? = null
    for (line in doc.lines) {
        val ts = line.timestampMs ?: continue
        if (ts <= adjustedPosMs) {
            if (line.text.isNotBlank()) best = line.text.trim()
        } else {
            break
        }
    }
    return best ?: doc.lines.firstOrNull { it.text.isNotBlank() }?.text?.trim()
}

private fun buildTurntableQualityLabel(info: AudioPathInfo): String? {
    val parts = mutableListOf<String>()
    if (info.sourceCodec.isNotBlank() && info.sourceCodec != "—") {
        parts += info.sourceCodec
    }
    if (info.sourceBitDepth > 0) {
        parts += "${info.sourceBitDepth}-bit"
    }
    if (info.sourceSampleRateHz > 0) {
        val khz = info.sourceSampleRateHz / 1000f
        parts += if (info.sourceSampleRateHz % 1000 == 0) {
            "${info.sourceSampleRateHz / 1000} kHz"
        } else {
            String.format(java.util.Locale.US, "%.1f kHz", khz)
        }
    }
    if (info.sourceBitrateKbps > 0) {
        parts += "${info.sourceBitrateKbps} kbps"
    }
    return if (parts.isEmpty()) null else parts.joinToString(" • ")
}

private fun atan2Deg(y: Float, x: Float): Float =
    (kotlin.math.atan2(y.toDouble(), x.toDouble()) * 180.0 / PI).toFloat()