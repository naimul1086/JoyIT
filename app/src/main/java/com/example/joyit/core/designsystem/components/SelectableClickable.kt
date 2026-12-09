package com.example.joyit.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Tap and long-press, with the same small press effect as the other glass items. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.selectableClickable(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "selectablePress")
    val haptics = LocalHapticFeedback.current
    Modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            onClick = onClick,
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            },
        )
}

/** The round tick shown on every item while selecting. [onDark] is for marks drawn over a video thumbnail. */
@Composable
fun SelectionMark(
    selected: Boolean,
    modifier: Modifier = Modifier,
    onDark: Boolean = false,
) {
    val colors = JoyTheme.colors
    Icon(
        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        contentDescription = if (selected) "Selected" else "Not selected",
        tint = when {
            onDark -> colors.onVideo
            selected -> colors.textPrimary
            else -> colors.iconSecondary
        },
        modifier = modifier.size(24.dp),
    )
}