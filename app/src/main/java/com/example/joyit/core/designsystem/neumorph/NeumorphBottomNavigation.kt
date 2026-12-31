package com.example.joyit.core.designsystem.neumorph

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF as AndroidRectF
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.GlassNavHeight
import com.example.joyit.core.designsystem.components.GlassNavItem
import com.example.joyit.core.designsystem.components.GlassNavShape
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Calibrated Solid Neumorph Floating Bottom Bar:
 * Outer capsule floats cleanly with balanced dual elevation shadows while the sliding
 * active tab presses inward via an EVEN_ODD clipped inner-shadow well + accent ink.
 */
@Composable
fun NeumorphBottomNavigation(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val activeAccent = if (isLight) colors.accentStart else colors.accentEnd

    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val currentSelectedIndex by rememberUpdatedState(safeSelectedIndex)
    val currentOnItemClick by rememberUpdatedState(onItemClick)

    var barSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var lastHapticIndex by remember { mutableIntStateOf(safeSelectedIndex) }

    val indicatorAnimatable = remember { Animatable(safeSelectedIndex.toFloat()) }
    LaunchedEffect(safeSelectedIndex, isDragging) {
        if (!isDragging) {
            indicatorAnimatable.animateTo(
                targetValue = safeSelectedIndex.toFloat(),
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            )
        }
    }

    val animatedFraction = indicatorAnimatable.value.coerceIn(0f, items.lastIndex.toFloat())
    val innerPadPx = with(density) { 4.dp.toPx() }
    val outerShadowOffset = with(density) { 4.5.dp.toPx() }
    val outerBlurLight = with(density) { 8.dp.toPx() }
    val outerBlurDark = with(density) { 11.dp.toPx() }
    val outerLightColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.44f else 0.22f).toArgb()
    val outerDarkColor = colors.neuShadowDark.copy(alpha = if (isLight) 0.34f else 0.68f).toArgb()
    val outerLightPaint = remember(outerLightColor, outerBlurLight) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerLightColor
            maskFilter = BlurMaskFilter(outerBlurLight, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val outerDarkPaint = remember(outerDarkColor, outerBlurDark) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerDarkColor
            maskFilter = BlurMaskFilter(outerBlurDark, BlurMaskFilter.Blur.NORMAL)
        }
    }

    val insetOffsetPx = with(density) { 2.dp.toPx() }
    val insetBlurPx = with(density) { 4.5.dp.toPx() }
    val insetDarkColor = if (isLight) {
        colors.neuShadowDark.copy(alpha = 0.36f).toArgb()
    } else {
        Color.Black.copy(alpha = 0.62f).toArgb()
    }
    val insetLightColor = colors.neuShadowLight.copy(alpha = if (isLight) 0.64f else 0.28f).toArgb()
    val insetDarkPaint = remember(insetDarkColor, insetBlurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = insetDarkColor
            maskFilter = BlurMaskFilter(insetBlurPx, BlurMaskFilter.Blur.NORMAL)
        }
    }
    val insetLightPaint = remember(insetLightColor, insetBlurPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = insetLightColor
            maskFilter = BlurMaskFilter(insetBlurPx * 0.85f, BlurMaskFilter.Blur.NORMAL)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GlassNavHeight)
            .onGloballyPositioned { coords -> barSize = coords.size }
            .pointerInput(items.size, innerPadPx) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val downX = down.position.x
                    var dragged = false
                    lastHapticIndex = currentSelectedIndex
                    val innerW = (size.width - innerPadPx * 2f).coerceAtLeast(1f)
                    val slotW = innerW / items.size

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break

                        if (!change.pressed) {
                            if (dragged) {
                                val snapped = indicatorAnimatable.value.roundToInt().coerceIn(0, items.lastIndex)
                                isDragging = false
                                currentOnItemClick(snapped)
                                coroutineScope.launch {
                                    indicatorAnimatable.animateTo(
                                        targetValue = snapped.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
                                    )
                                }
                            } else {
                                val tappedIdx = ((downX - innerPadPx) / slotW).toInt().coerceIn(0, items.lastIndex)
                                isDragging = false
                                if (tappedIdx != currentSelectedIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                currentOnItemClick(tappedIdx)
                            }
                            change.consume()
                            break
                        }

                        val currentX = change.position.x
                        if (!dragged && abs(currentX - downX) > touchSlop) {
                            dragged = true
                            isDragging = true
                        }
                        if (dragged) {
                            change.consume()
                            val targetFrac = ((currentX - innerPadPx - slotW * 0.5f) / slotW)
                                .coerceIn(0f, items.lastIndex.toFloat())
                            val hoveredIdx = targetFrac.roundToInt().coerceIn(0, items.lastIndex)
                            if (hoveredIdx != lastHapticIndex) {
                                lastHapticIndex = hoveredIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            coroutineScope.launch { indicatorAnimatable.snapTo(targetFrac) }
                        }
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val r = size.height * 0.5f
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        native.drawRoundRect(
                            outerShadowOffset,
                            outerShadowOffset,
                            size.width + outerShadowOffset,
                            size.height + outerShadowOffset,
                            r,
                            r,
                            outerDarkPaint,
                        )
                        native.drawRoundRect(
                            -outerShadowOffset * 0.65f,
                            -outerShadowOffset * 0.65f,
                            size.width - outerShadowOffset * 0.65f,
                            size.height - outerShadowOffset * 0.65f,
                            r,
                            r,
                            outerLightPaint,
                        )
                    }
                }
                .clip(GlassNavShape)
                .background(colors.neuSurface),
        )

        val barW = barSize.width.toFloat()
        val barH = barSize.height.toFloat()
        val innerW = (barW - innerPadPx * 2f).coerceAtLeast(1f)
        val slotW = innerW / items.size
        val pillH = (barH - innerPadPx * 2f).coerceAtLeast(1f)
        val slotCenterX = innerPadPx + (animatedFraction + 0.5f) * slotW
        val pillLeft = slotCenterX - slotW * 0.5f
        val pillTop = innerPadPx
        val pillRadius = pillH * 0.5f

        Canvas(modifier = Modifier.matchParentSize()) {
            if (size.width <= 0f || size.height <= 0f || barSize.width <= 0) return@Canvas
            val corner = CornerRadius(pillRadius, pillRadius)
            val pillRect = Rect(pillLeft, pillTop, pillLeft + slotW, pillTop + pillH)
            val pillPath = Path().apply {
                addRoundRect(RoundRect(rect = pillRect, cornerRadius = corner))
            }

            drawRoundRect(
                color = colors.neuInset,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(slotW, pillH),
                cornerRadius = corner,
            )

            val margin = insetBlurPx * 3f + insetOffsetPx * 2f + 12f
            clipPath(pillPath) {
                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    val darkHole = AndroidPath().apply {
                        fillType = AndroidPath.FillType.EVEN_ODD
                        addRect(pillLeft - margin, pillTop - margin, pillLeft + slotW + margin, pillTop + pillH + margin, AndroidPath.Direction.CW)
                        addRoundRect(
                            AndroidRectF(
                                pillLeft + insetOffsetPx,
                                pillTop + insetOffsetPx,
                                pillLeft + slotW + insetOffsetPx,
                                pillTop + pillH + insetOffsetPx,
                            ),
                            pillRadius,
                            pillRadius,
                            AndroidPath.Direction.CCW,
                        )
                    }
                    nc.drawPath(darkHole, insetDarkPaint)

                    val lightHole = AndroidPath().apply {
                        fillType = AndroidPath.FillType.EVEN_ODD
                        addRect(pillLeft - margin, pillTop - margin, pillLeft + slotW + margin, pillTop + pillH + margin, AndroidPath.Direction.CW)
                        addRoundRect(
                            AndroidRectF(
                                pillLeft - insetOffsetPx * 0.85f,
                                pillTop - insetOffsetPx * 0.85f,
                                pillLeft + slotW - insetOffsetPx * 0.85f,
                                pillTop + pillH - insetOffsetPx * 0.85f,
                            ),
                            pillRadius,
                            pillRadius,
                            AndroidPath.Direction.CCW,
                        )
                    }
                    nc.drawPath(lightHole, insetLightPaint)
                }
            }

            drawRoundRect(
                color = activeAccent.copy(alpha = 0.42f),
                topLeft = Offset(pillLeft, pillTop),
                size = Size(slotW, pillH),
                cornerRadius = corner,
                style = Stroke(width = 0.85.dp.toPx()),
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 4.dp),
        ) {
            val clipLeftLocal = pillLeft - innerPadPx
            val hasLayout = barSize.width > 0 && barSize.height > 0

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        if (hasLayout) {
                            val pillPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(clipLeftLocal, pillTop, clipLeftLocal + slotW, pillTop + pillH),
                                        cornerRadius = CornerRadius(pillRadius, pillRadius),
                                    ),
                                )
                            }
                            clipPath(pillPath, clipOp = ClipOp.Difference) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            drawContent()
                        }
                    },
            ) {
                NeuNavItemsRow(
                    items = items,
                    selectedIndex = safeSelectedIndex,
                    contentColor = colors.textSecondary,
                    onItemClick = onItemClick,
                    includeSemantics = true,
                )
            }

            if (hasLayout) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithContent {
                            val pillPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        rect = Rect(clipLeftLocal, pillTop, clipLeftLocal + slotW, pillTop + pillH),
                                        cornerRadius = CornerRadius(pillRadius, pillRadius),
                                    ),
                                )
                            }
                            clipPath(pillPath, clipOp = ClipOp.Intersect) {
                                this@drawWithContent.drawContent()
                            }
                        },
                ) {
                    NeuNavItemsRow(
                        items = items,
                        selectedIndex = safeSelectedIndex,
                        contentColor = activeAccent,
                        onItemClick = onItemClick,
                        includeSemantics = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun NeuNavItemsRow(
    items: List<GlassNavItem>,
    selectedIndex: Int,
    contentColor: Color,
    onItemClick: (Int) -> Unit,
    includeSemantics: Boolean,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selectedIndex
            val itemModifier = if (includeSemantics) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .semantics {
                        this.selected = isSelected
                        role = Role.Tab
                        onClick {
                            onItemClick(index)
                            true
                        }
                    }
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            }
            Box(
                modifier = itemModifier,
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = item.label,
                        style = JoyTheme.typography.labelMedium.copy(
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}