package com.example.joyit.feature.onboarding

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyTheme

object OnboardingPrefs {
    private const val PREF_NAME = "joyit_onboarding"
    private const val KEY_COMPLETED = "onboarding_completed"

    fun isCompleted(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETED, false)

    fun markCompleted(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun shouldShow(context: Context): Boolean = !isCompleted(context)

    fun markShown(context: Context) = markCompleted(context)

    fun isDone(context: Context): Boolean = isCompleted(context)

    fun markDone(context: Context) = markCompleted(context)
}

private data class OnboardingFeature(
    val icon: ImageVector,
    val title: String,
    val description: String,
)

private data class OnboardingPageData(
    val stepTag: String,
    val heroIcon: ImageVector,
    val badgeLeftIcon: ImageVector,
    val badgeRightIcon: ImageVector,
    val title: String,
    val subtitle: String,
    val features: List<OnboardingFeature>,
)

private val onboardingPages = listOf(
    OnboardingPageData(
        stepTag = "STEP 01 / 02",
        heroIcon = Icons.Rounded.MusicNote,
        badgeLeftIcon = Icons.Rounded.Equalizer,
        badgeRightIcon = Icons.Rounded.Lyrics,
        title = "Studio Sound & Gestures",
        subtitle = "100% offline music and video player built for effortless control.",
        features = listOf(
            OnboardingFeature(
                icon = Icons.Rounded.TouchApp,
                title = "Smart Video Gestures",
                description = "Swipe edges for brightness & volume, drag sideways to seek, hold for 2x.",
            ),
            OnboardingFeature(
                icon = Icons.Rounded.GraphicEq,
                title = "Voice Boost, EQ & Modes",
                description = "Customize clarity, bass boost, night mode & reverb right in Now Playing.",
            ),
            OnboardingFeature(
                icon = Icons.Rounded.Lyrics,
                title = "Auto & Phone Lyrics",
                description = "Auto-matches local .lrc files or browse any lyrics file from your device.",
            ),
        ),
    ),
    OnboardingPageData(
        stepTag = "STEP 02 / 02",
        heroIcon = Icons.Rounded.Palette,
        badgeLeftIcon = Icons.Rounded.Layers,
        badgeRightIcon = Icons.Rounded.Sort,
        title = "Tailored Neumorph Look",
        subtitle = "Switch UI styles, colors, surfaces & sorting anytime from Settings.",
        features = listOf(
            OnboardingFeature(
                icon = Icons.Rounded.AutoAwesome,
                title = "Neumorph & Liquid Glass",
                description = "Go to Settings → Appearance to toggle UI style, Light/Dark & accents.",
            ),
            OnboardingFeature(
                icon = Icons.Rounded.Layers,
                title = "25+ Custom Surfaces",
                description = "Pick independent card and background surfaces for Light and Dark modes.",
            ),
            OnboardingFeature(
                icon = Icons.Rounded.Sort,
                title = "Newest-First Sorting",
                description = "Folders, songs & videos start newest-first; adjust layout in Settings → Library.",
            ),
        ),
    ),
)

@Composable
fun OnboardingOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val surfaceColor = colors.neuSurface
    val accentStart = JoyAccent.start
    val accentEnd = JoyAccent.end
    val accent = if (isLight) accentStart else accentEnd
    val onAccentInk = if (accent.luminance() > 0.65f) Color(0xFF151518) else Color.White

    BackHandler(enabled = pageIndex > 0) {
        pageIndex = (pageIndex - 1).coerceAtLeast(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceColor)
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 500.dp)
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pageData = onboardingPages[pageIndex]
                Box(
                    modifier = Modifier
                        .neuInsetCard(
                            surface = surfaceColor,
                            isLight = isLight,
                            cornerRadius = 20.dp,
                            depth = 3.dp,
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = pageData.stepTag,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = accent,
                    )
                }

                if (pageIndex < onboardingPages.lastIndex) {
                    Box(
                        modifier = Modifier
                            .neuRaisedCard(
                                surface = surfaceColor,
                                isLight = isLight,
                                cornerRadius = 20.dp,
                                elevation = 5.dp,
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onFinished,
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "Skip",
                            style = JoyTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(34.dp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = pageIndex,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(300)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(260))) togetherWith
                                (slideOutHorizontally(tween(240)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(200)))
                    },
                    label = "onboardingPage",
                ) { index ->
                    val page = onboardingPages[index]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        NeumorphHeroDial(
                            heroIcon = page.heroIcon,
                            leftBadgeIcon = page.badgeLeftIcon,
                            rightBadgeIcon = page.badgeRightIcon,
                            surfaceColor = surfaceColor,
                            isLight = isLight,
                            accentStart = accentStart,
                            accentEnd = accentEnd,
                            onAccentInk = onAccentInk,
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = page.title,
                            style = JoyTheme.typography.headlineLarge.copy(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = page.subtitle,
                            style = JoyTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            page.features.forEach { item ->
                                NeumorphFeatureCard(
                                    feature = item,
                                    surfaceColor = surfaceColor,
                                    isLight = isLight,
                                    accent = accent,
                                    titleColor = colors.textPrimary,
                                    bodyColor = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .neuInsetCard(
                        surface = surfaceColor,
                        isLight = isLight,
                        cornerRadius = 50.dp,
                        depth = 3.dp,
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                onboardingPages.indices.forEach { idx ->
                    val selected = idx == pageIndex
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 26.dp else 9.dp,
                        animationSpec = tween(260),
                        label = "onboardDotWidth",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) accent else colors.textSecondary.copy(alpha = 0.35f),
                        animationSpec = tween(240),
                        label = "onboardDotColor",
                    )
                    Box(
                        modifier = Modifier
                            .height(9.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { pageIndex = idx },
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pageIndex > 0) {
                    Row(
                        modifier = Modifier
                            .height(54.dp)
                            .neuRaisedCard(
                                surface = surfaceColor,
                                isLight = isLight,
                                cornerRadius = 27.dp,
                                elevation = 7.dp,
                            )
                            .clip(RoundedCornerShape(27.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                            )
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.iconPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "Back",
                            style = JoyTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                    }
                }

                val isLast = pageIndex == onboardingPages.lastIndex
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .neuAccentButton(
                            accentStart = accentStart,
                            accentEnd = accentEnd,
                            isLight = isLight,
                            cornerRadius = 27.dp,
                        )
                        .clip(RoundedCornerShape(27.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (isLast) onFinished() else pageIndex++
                            },
                        )
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (isLast) "Get Started" else "Continue",
                        style = JoyTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                        ),
                        color = onAccentInk,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = onAccentInk,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NeumorphHeroDial(
    heroIcon: ImageVector,
    leftBadgeIcon: ImageVector,
    rightBadgeIcon: ImageVector,
    surfaceColor: Color,
    isLight: Boolean,
    accentStart: Color,
    accentEnd: Color,
    onAccentInk: Color,
) {
    val infinite = rememberInfiniteTransition(label = "onboardHeroMotion")
    val floatY by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "heroFloat",
    )

    val accent = if (isLight) accentStart else accentEnd

    Box(
        modifier = Modifier.size(width = 216.dp, height = 166.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(144.dp)
                .neuCircleRaised(
                    surface = surfaceColor,
                    isLight = isLight,
                    elevation = 10.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .neuCircleInset(
                        surface = surfaceColor,
                        isLight = isLight,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .drawBehind {
                            drawIntoCanvas { canvas ->
                                val paint = Paint().apply {
                                    isAntiAlias = true
                                    color = accent.copy(alpha = if (isLight) 0.42f else 0.55f).toArgb()
                                    maskFilter = BlurMaskFilter(18.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                                }
                                canvas.nativeCanvas.drawCircle(
                                    size.width / 2f,
                                    size.height / 2f,
                                    size.minDimension / 2f,
                                    paint,
                                )
                            }
                        }
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(accentStart, accentEnd)))
                        .border(1.dp, Color.White.copy(alpha = if (isLight) 0.55f else 0.25f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = heroIcon,
                        contentDescription = null,
                        tint = onAccentInk,
                        modifier = Modifier.size(38.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 8.dp, y = 16.dp)
                .graphicsLayer { translationY = floatY }
                .size(46.dp)
                .neuCircleRaised(
                    surface = surfaceColor,
                    isLight = isLight,
                    elevation = 6.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = leftBadgeIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-8).dp, y = (-14).dp)
                .graphicsLayer { translationY = -floatY }
                .size(46.dp)
                .neuCircleRaised(
                    surface = surfaceColor,
                    isLight = isLight,
                    elevation = 6.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = rightBadgeIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun NeumorphFeatureCard(
    feature: OnboardingFeature,
    surfaceColor: Color,
    isLight: Boolean,
    accent: Color,
    titleColor: Color,
    bodyColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neuRaisedCard(
                surface = surfaceColor,
                isLight = isLight,
                cornerRadius = 22.dp,
                elevation = 7.dp,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .neuCircleInset(
                    surface = surfaceColor,
                    isLight = isLight,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isLight) 0.14f else 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = feature.icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = feature.title,
                style = JoyTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
                color = titleColor,
            )
            Text(
                text = feature.description,
                style = JoyTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                color = bodyColor,
            )
        }
    }
}

private fun Modifier.neuRaisedCard(
    surface: Color,
    isLight: Boolean,
    cornerRadius: Dp,
    elevation: Dp = 7.dp,
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()
        val offsetPx = (elevation * 0.72f).toPx()
        val blurPx = (elevation * 1.6f).toPx()
        val lightColor = if (isLight) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.06f)
        val darkColor = if (isLight) Color(0xFFB3BCCB).copy(alpha = 0.54f) else Color.Black.copy(alpha = 0.68f)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val lightPaint = Paint().apply {
                isAntiAlias = true
                color = lightColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            native.drawRoundRect(
                -offsetPx,
                -offsetPx,
                size.width - offsetPx,
                size.height - offsetPx,
                radiusPx,
                radiusPx,
                lightPaint,
            )

            val darkPaint = Paint().apply {
                isAntiAlias = true
                color = darkColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            native.drawRoundRect(
                offsetPx,
                offsetPx,
                size.width + offsetPx,
                size.height + offsetPx,
                radiusPx,
                radiusPx,
                darkPaint,
            )
        }
    }
    .clip(RoundedCornerShape(cornerRadius))
    .background(surface)
    .border(
        width = 0.8.dp,
        color = if (isLight) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(cornerRadius),
    )

private fun Modifier.neuInsetCard(
    surface: Color,
    isLight: Boolean,
    cornerRadius: Dp,
    depth: Dp = 4.dp,
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(if (isLight) lerp(surface, Color.Black, 0.03f) else lerp(surface, Color.Black, 0.16f))
    .drawWithContent {
        drawContent()
        val radiusPx = cornerRadius.toPx()
        val dPx = depth.toPx()
        val darkEdge = if (isLight) Color(0xFFAAB4C4).copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.60f)
        val lightEdge = if (isLight) Color.White.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.06f)

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(darkEdge, Color.Transparent)),
            topLeft = Offset.Zero,
            size = Size(size.width, dPx * 1.6f),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, lightEdge)),
            topLeft = Offset(0f, (size.height - dPx * 1.4f).coerceAtLeast(0f)),
            size = Size(size.width, dPx * 1.4f),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
        )
    }

private fun Modifier.neuCircleRaised(
    surface: Color,
    isLight: Boolean,
    elevation: Dp = 8.dp,
): Modifier = this
    .drawBehind {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val offsetPx = (elevation * 0.70f).toPx()
        val blurPx = (elevation * 1.6f).toPx()
        val lightColor = if (isLight) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.06f)
        val darkColor = if (isLight) Color(0xFFB3BCCB).copy(alpha = 0.56f) else Color.Black.copy(alpha = 0.68f)

        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val lightPaint = Paint().apply {
                isAntiAlias = true
                color = lightColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            native.drawCircle(center.x - offsetPx, center.y - offsetPx, radius, lightPaint)

            val darkPaint = Paint().apply {
                isAntiAlias = true
                color = darkColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            native.drawCircle(center.x + offsetPx, center.y + offsetPx, radius, darkPaint)
        }
    }
    .clip(CircleShape)
    .background(surface)
    .border(
        width = 0.8.dp,
        color = if (isLight) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.07f),
        shape = CircleShape,
    )

private fun Modifier.neuCircleInset(
    surface: Color,
    isLight: Boolean,
): Modifier = this
    .clip(CircleShape)
    .background(if (isLight) lerp(surface, Color.Black, 0.035f) else lerp(surface, Color.Black, 0.18f))
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            listOf(
                if (isLight) Color(0xFFAAB4C4).copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.60f),
                if (isLight) Color.White.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.08f),
            ),
        ),
        shape = CircleShape,
    )

private fun Modifier.neuAccentButton(
    accentStart: Color,
    accentEnd: Color,
    isLight: Boolean,
    cornerRadius: Dp,
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()
        val glowColor = accentEnd.copy(alpha = if (isLight) 0.40f else 0.48f)
        val blurPx = 16.dp.toPx()
        val offsetY = 5.dp.toPx()
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                isAntiAlias = true
                color = glowColor.toArgb()
                maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(
                0f,
                offsetY,
                size.width,
                size.height + offsetY,
                radiusPx,
                radiusPx,
                paint,
            )
        }
    }
    .clip(RoundedCornerShape(cornerRadius))
    .background(Brush.linearGradient(listOf(accentStart, accentEnd)))
    .border(
        width = 0.9.dp,
        color = Color.White.copy(alpha = if (isLight) 0.48f else 0.22f),
        shape = RoundedCornerShape(cornerRadius),
    )