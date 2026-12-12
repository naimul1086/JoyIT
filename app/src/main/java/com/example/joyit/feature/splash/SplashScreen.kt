package com.example.joyit.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.R
import com.example.joyit.core.designsystem.nothing.nothingDotMatrix
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.joyBackdropBrush
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private const val LOAD_MS = 2850
private val SplashEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val isNeumorph = colors.isNeumorph
    val isNothing = colors.isNothing
    val accentStart = JoyAccent.start
    val accentEnd = JoyAccent.end
    val accentGlow = JoyAccent.glow
    val accentBrush = JoyAccent.brush
    val density = LocalDensity.current
    val logoAlpha = remember { Animatable(1f) }
    val logoScale = remember { Animatable(0.90f) }
    val titleProgress = remember { Animatable(0f) }
    val taglineProgress = remember { Animatable(0f) }
    val footerAlpha = remember { Animatable(1f) }
    val progress = remember { Animatable(0f) }

    val infinite = rememberInfiniteTransition(label = "JoySplashMotion")

    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "OrbitAngle",
    )

    val rippleA by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "RippleA",
    )

    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "FloatPhase",
    )

    val glowBreath by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "GlowBreath",
    )

    val eqPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "EqPhase",
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch {
                logoAlpha.animateTo(1f, tween(durationMillis = 520, easing = SplashEase))
            }
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                )
            }
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = LOAD_MS, easing = FastOutSlowInEasing),
                )
            }
            launch {
                delay(160)
                footerAlpha.animateTo(1f, tween(durationMillis = 500, easing = SplashEase))
            }
            launch {
                delay(240)
                titleProgress.animateTo(1f, tween(durationMillis = 620, easing = SplashEase))
            }
            launch {
                delay(520)
                taglineProgress.animateTo(1f, tween(durationMillis = 680, easing = SplashEase))
            }
        }
        onFinished()
    }

    val floatOffsetPx = with(density) { (sin(floatPhase) * (if (isNothing) 2f else 3.5f)).dp.toPx() }
    val titleSlidePx = with(density) { ((1f - titleProgress.value) * 18f).dp.toPx() }
    val taglineSlidePx = with(density) { ((1f - taglineProgress.value) * 12f).dp.toPx() }

    val backdropMod = if (isNothing) {
        Modifier
            .background(joyBackdropBrush())
            .nothingDotMatrix(step = 14.dp, dotRadius = 0.9.dp, alpha = if (isLight) 0.16f else 0.22f)
    } else {
        Modifier
            .background(joyBackdropBrush())
            .drawBehind {
                val topOrbAlpha = (if (isNeumorph) 0.08f else if (isLight) 0.16f else 0.25f) * glowBreath
                val bottomOrbAlpha = (if (isNeumorph) 0.07f else if (isLight) 0.14f else 0.22f) * glowBreath
                val drift = sin(floatPhase) * size.minDimension * 0.03f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentStart.copy(alpha = topOrbAlpha),
                            accentGlow.copy(alpha = topOrbAlpha * 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.18f + drift, size.height * 0.16f),
                        radius = size.maxDimension * 0.45f,
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.18f + drift, size.height * 0.16f),
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentEnd.copy(alpha = bottomOrbAlpha),
                            accentGlow.copy(alpha = bottomOrbAlpha * 0.3f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.85f - drift, size.height * 0.84f),
                        radius = size.maxDimension * 0.48f,
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.85f - drift, size.height * 0.84f),
                )
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backdropMod),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val logoSize = minOf(maxWidth * 0.42f, maxHeight * 0.23f, 168.dp)
            val haloSize = logoSize * 1.48f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(haloSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = logoAlpha.value },
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val logoRadius = size.minDimension / (2f * 1.48f)

                        if (!isNothing) {
                            val auraAlpha = (if (isNeumorph) 0.18f else if (isLight) 0.28f else 0.46f) * glowBreath
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentGlow.copy(alpha = auraAlpha),
                                        accentEnd.copy(alpha = auraAlpha * 0.32f),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.56f,
                                ),
                                radius = size.minDimension * 0.56f,
                                center = center,
                            )
                        }

                        // Expanding soundwave rings around the circular medallion
                        val rippleB = (rippleA + 0.5f) % 1f
                        listOf(rippleA, rippleB).forEach { wave ->
                            val r = logoRadius * (1.08f + wave * 0.42f)
                            val waveAlpha = (1f - wave) * (if (isNothing) 0.24f else if (isLight) 0.26f else 0.36f)
                            drawCircle(
                                color = accentEnd.copy(alpha = waveAlpha),
                                radius = r,
                                center = center,
                                style = Stroke(width = if (isNothing) 1.dp.toPx() else 1.4.dp.toPx()),
                            )
                        }

                        // Orbiting subtle accent arc
                        rotate(degrees = orbitAngle, pivot = center) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    0.0f to Color.Transparent,
                                    0.22f to accentStart.copy(alpha = 0.52f),
                                    0.45f to accentEnd.copy(alpha = 0.85f),
                                    0.65f to Color.Transparent,
                                    1.0f to Color.Transparent,
                                    center = center,
                                ),
                                radius = logoRadius * 1.22f,
                                center = center,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                ),
                            )
                        }
                    }

                    val logoRes = if (isLight) R.drawable.app_logo_light else R.drawable.app_logo_night
                    val logoShadow = when {
                        isNothing -> Color.Transparent
                        isNeumorph -> colors.neuShadowDark.copy(alpha = if (isLight) 0.30f else 0.55f)
                        else -> accentGlow
                    }
                    val logoRingBrush = if (isNothing) {
                        Brush.linearGradient(listOf(colors.nothingBorder, colors.nothingBorder))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = if (isLight) 0.85f else 0.30f),
                                accentStart.copy(alpha = 0.40f),
                                accentEnd.copy(alpha = 0.55f),
                            ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(logoSize)
                            .graphicsLayer {
                                alpha = logoAlpha.value
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                                translationY = floatOffsetPx
                            }
                            .then(
                                if (isNothing) {
                                    Modifier
                                } else {
                                    Modifier.shadow(
                                        elevation = 12.dp,
                                        shape = CircleShape,
                                        clip = false,
                                        ambientColor = logoShadow,
                                        spotColor = logoShadow,
                                    )
                                },
                            )
                            .clip(CircleShape)
                            .border(1.dp, logoRingBrush, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = logoRes),
                            contentDescription = "JoyIT Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // Crop outer squircle & center the inner circular medallion
                                    scaleX = 1.58f
                                    scaleY = 1.58f
                                    translationX = if (isLight) -size.width * 0.008f else 0f
                                    translationY = size.height * 0.025f
                                },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                        ) {
                            append("Joy")
                        }
                        withStyle(
                            SpanStyle(
                                brush = accentBrush,
                                fontWeight = FontWeight.Black,
                            ),
                        ) {
                            append("IT")
                        }
                    },
                    fontFamily = if (isNothing) FontFamily.Monospace else null,
                    fontSize = 34.sp,
                    letterSpacing = if (isNothing) 2.4.sp else 1.6.sp,
                    modifier = Modifier.graphicsLayer {
                        alpha = titleProgress.value
                        translationY = titleSlidePx
                        val s = 0.94f + 0.06f * titleProgress.value
                        scaleX = s
                        scaleY = s
                    },
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isNothing) "PLAY  //  WATCH  //  ENJOY" else "PLAY  •  WATCH  •  ENJOY",
                    color = colors.textSecondary,
                    fontFamily = if (isNothing) FontFamily.Monospace else null,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (0.6f + 2.2f * taglineProgress.value).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = taglineProgress.value
                            translationY = taglineSlidePx
                        },
                )

                Spacer(modifier = Modifier.height(18.dp))

                SplashEqualizerWave(
                    phase = eqPhase,
                    brush = accentBrush,
                    isNothing = isNothing,
                    modifier = Modifier.graphicsLayer {
                        alpha = taglineProgress.value
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 24.dp, end = 24.dp, bottom = 18.dp)
                .graphicsLayer { alpha = footerAlpha.value },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SplashThemeLoader(
                progress = progress.value,
                accentBrush = accentBrush,
                accentColor = if (isLight) accentStart else accentEnd,
                glowColor = accentGlow,
                isNothing = isNothing,
                trackFill = when {
                    isNothing -> colors.nothingSurface
                    isNeumorph -> if (isLight) lerp(colors.neuSurface, colors.dividerPrimary, 0.45f) else colors.neuSurface
                    else -> colors.glassPrimary
                },
                trackBorder = when {
                    isNothing -> colors.nothingBorder
                    isNeumorph -> if (isLight) colors.neuShadowDark.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f)
                    else -> colors.glassBorder
                },
                modifier = Modifier
                    .fillMaxWidth(0.54f)
                    .widthIn(max = 260.dp),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isNothing) "CREATED BY NAIMUL" else "Created by Naimul",
                color = colors.textSecondary.copy(alpha = 0.88f),
                fontFamily = if (isNothing) FontFamily.Monospace else null,
                fontSize = if (isNothing) 12.sp else 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (isNothing) 1.6.sp else 1.2.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SplashEqualizerWave(
    phase: Float,
    brush: Brush,
    isNothing: Boolean,
    modifier: Modifier = Modifier,
) {
    val barCount = if (isNothing) 7 else 5
    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isNothing) 4.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(barCount) { index ->
            val wave = 0.35f + 0.65f * ((sin(phase + index * 0.95f) + 1f) * 0.5f)
            Box(
                modifier = Modifier
                    .width(if (isNothing) 3.dp else 3.5.dp)
                    .fillMaxHeight(wave)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(brush),
            )
        }
    }
}

@Composable
private fun SplashThemeLoader(
    progress: Float,
    accentBrush: Brush,
    accentColor: Color,
    glowColor: Color,
    isNothing: Boolean,
    trackFill: Color,
    trackBorder: Color,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    if (isNothing) {
        val segments = 18
        val activeSegments = (clamped * segments).toInt().coerceIn(0, segments)
        Canvas(
            modifier = modifier
                .height(8.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(trackFill)
                .border(1.dp, trackBorder, RoundedCornerShape(percent = 50))
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            val step = size.width / segments
            val r = (step * 0.28f).coerceAtMost(size.height * 0.45f)
            for (i in 0 until segments) {
                val cx = step * (i + 0.5f)
                val cy = size.height * 0.5f
                drawCircle(
                    color = if (i < activeSegments) accentColor else trackBorder,
                    radius = r,
                    center = Offset(cx, cy),
                )
            }
        }
        return
    }

    Canvas(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(trackFill)
            .border(0.75.dp, trackBorder, RoundedCornerShape(percent = 50)),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        val activeWidth = size.width * clamped
        if (activeWidth > 0f) {
            drawRoundRect(
                brush = accentBrush,
                topLeft = Offset.Zero,
                size = Size(activeWidth, size.height),
                cornerRadius = radius,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.75f),
                        glowColor.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                    center = Offset(activeWidth, size.height / 2f),
                    radius = size.height * 2.4f,
                ),
                radius = size.height * 2.4f,
                center = Offset(activeWidth, size.height / 2f),
            )
        }
    }
}