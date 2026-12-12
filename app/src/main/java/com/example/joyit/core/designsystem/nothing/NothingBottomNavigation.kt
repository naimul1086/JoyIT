package com.example.joyit.core.designsystem.nothing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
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
 * Nothing UI Floating Bottom Bar:
 * Monochrome 1.dp framed dock with subtle glyph-dot background texture + vibrant active accent pill.
 */
@Composable
fun NothingBottomNavigation(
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
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (activeAccent.luminance() > 0.65f) Color(0xFF111114) else Color.White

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
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
            )
        }
    }

    val animatedFraction = indicatorAnimatable.value
    val innerPadPx = with(density) { 4.dp.toPx() }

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
                    val barW = size.width.toFloat()
                    val innerW = (barW - innerPadPx * 2f).coerceAtLeast(1f)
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
                                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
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
                .clip(GlassNavShape)
                .background(colors.nothingSurface)
                .nothingDotMatrix(dotColor = colors.nothingDot, step = 8.dp, dotRadius = 0.7.dp, alpha = 0.22f)
                .border(1.dp, colors.nothingBorder, GlassNavShape),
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
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            drawRoundRect(
                color = activeAccent,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(slotW, pillH),
                cornerRadius = CornerRadius(pillRadius, pillRadius),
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
                NothingNavItemsRow(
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
                    NothingNavItemsRow(
                        items = items,
                        selectedIndex = safeSelectedIndex,
                        contentColor = onAccent,
                        onItemClick = onItemClick,
                        includeSemantics = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun NothingNavItemsRow(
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
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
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