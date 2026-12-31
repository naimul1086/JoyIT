package com.example.joyit.feature.audio.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.components.neumorphicInset
import com.example.joyit.core.designsystem.components.neumorphicShadow
import com.example.joyit.core.designsystem.theme.JoyTheme

private val AlphabetSlots: List<Char> = listOf('#') + ('A'..'Z').toList()

fun leadingIndexChar(label: String): Char {
    val first = label.trim().firstOrNull()?.uppercaseChar() ?: return '#'
    return if (first in 'A'..'Z') first else '#'
}

@Composable
fun AlphabetFastScroller(
    letterIndices: Map<Char, Int>,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (letterIndices.isEmpty()) return
    val colors = JoyTheme.colors
    val isNothing = colors.isNothing
    val isNeumorph = colors.isNeumorph && !isNothing
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val haptic = LocalHapticFeedback.current

    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var railHeightPx by remember { mutableIntStateOf(1) }

    fun triggerAt(yPx: Float) {
        val fraction = (yPx / railHeightPx.coerceAtLeast(1)).coerceIn(0f, 0.9999f)
        val slotIdx = (fraction * AlphabetSlots.size).toInt().coerceIn(0, AlphabetSlots.lastIndex)
        val letter = AlphabetSlots[slotIdx]
        val resolved = resolveNearestIndex(letter, letterIndices) ?: return
        if (activeLetter != letter) {
            activeLetter = letter
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onSelectIndex(resolved)
    }

    Row(
        modifier = modifier.padding(end = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = isDragging && activeLetter != null,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
        ) {
            val bubbleMod = when {
                isNothing -> Modifier
                    .clip(CircleShape)
                    .background(colors.nothingSurfaceElevated)
                    .border(1.2.dp, accent, CircleShape)
                isNeumorph -> Modifier
                    .neumorphicShadow(
                        shape = CircleShape,
                        surfaceColor = colors.neuSurface,
                        offset = 3.5.dp,
                        blur = 8.dp,
                        isCircle = true,
                        floating = true,
                    )
                    .clip(CircleShape)
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
                else -> Modifier
                    .clip(CircleShape)
                    .background(colors.glassElevated)
                    .border(0.9.dp, accent.copy(alpha = 0.72f), CircleShape)
            }
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .then(bubbleMod),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeLetter?.toString().orEmpty(),
                    style = JoyTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accent,
                )
            }
        }

        val railShape = RoundedCornerShape(14.dp)
        val railMod = when {
            isNothing -> Modifier
                .clip(railShape)
                .background(colors.nothingSurface.copy(alpha = 0.90f))
                .border(0.9.dp, colors.nothingBorder, railShape)
            isNeumorph && isDragging -> Modifier
                .neumorphicInset(
                    shape = railShape,
                    insetColor = colors.neuInset,
                    offset = 1.6.dp,
                    blur = 3.8.dp,
                    cornerRadius = 14.dp,
                )
                .clip(railShape)
            isNeumorph -> Modifier
                .neumorphicShadow(
                    shape = railShape,
                    surfaceColor = colors.neuSurface.copy(alpha = 0.94f),
                    offset = 2.5.dp,
                    blur = 6.dp,
                    cornerRadius = 14.dp,
                    floating = true,
                )
                .clip(railShape)
            else -> Modifier
                .clip(railShape)
                .background(colors.glassPrimary.copy(alpha = if (colors.isLight) 0.80f else 0.72f))
                .border(0.65.dp, colors.glassBorder, railShape)
        }

        Column(
            modifier = Modifier
                .width(22.dp)
                .heightIn(max = 390.dp)
                .then(railMod)
                .onSizeChanged { railHeightPx = it.height }
                .pointerInput(letterIndices) {
                    detectTapGestures(
                        onPress = { offset ->
                            isDragging = true
                            triggerAt(offset.y)
                            tryAwaitRelease()
                            isDragging = false
                        },
                    )
                }
                .pointerInput(letterIndices) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            triggerAt(offset.y)
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            triggerAt(change.position.y)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                    )
                }
                .padding(vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            AlphabetSlots.forEach { letter ->
                val available = letter in letterIndices
                val highlighted = isDragging && activeLetter == letter
                Text(
                    text = letter.toString(),
                    style = JoyTheme.typography.labelMedium.copy(
                        fontSize = if (highlighted) 10.sp else 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = when {
                            highlighted -> FontWeight.ExtraBold
                            available -> FontWeight.SemiBold
                            else -> FontWeight.Normal
                        },
                    ),
                    color = when {
                        highlighted -> accent
                        available -> colors.textSecondary
                        else -> colors.textTertiary.copy(alpha = 0.36f)
                    },
                )
            }
        }
    }
}

private fun resolveNearestIndex(target: Char, letterIndices: Map<Char, Int>): Int? {
    letterIndices[target]?.let { return it }
    val targetSlot = AlphabetSlots.indexOf(target).coerceAtLeast(0)
    var bestIdx: Int? = null
    var bestDist = Int.MAX_VALUE
    for ((ch, gridIdx) in letterIndices) {
        val chSlot = AlphabetSlots.indexOf(ch)
        if (chSlot < 0) continue
        val dist = kotlin.math.abs(chSlot - targetSlot)
        if (dist < bestDist) {
            bestDist = dist
            bestIdx = gridIdx
        }
    }
    return bestIdx
}