package com.example.joyit.core.designsystem.neumorph

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.accentGlowShadow
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun NeumorphDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val colors = JoyTheme.colors

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)),
        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.scrim)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) }
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            NeumorphSurface(
                modifier = Modifier
                    .padding(horizontal = 28.dp, vertical = 20.dp)
                    .widthIn(max = 316.dp)
                    .fillMaxWidth(),
                shape = JoyTheme.shapes.dialog,
                fill = colors.neuSurface,
                elevation = JoyDimensions.ElevationFloating,
                floating = true,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = title,
                        style = JoyTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    if (message.isNotBlank()) {
                        Text(
                            text = message,
                            style = JoyTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    if (content != null) {
                        Box(modifier = Modifier.padding(top = 12.dp)) { content() }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (dismissText != null && onDismiss != null) {
                            NeuDialogButton(
                                text = dismissText,
                                primary = false,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        NeuDialogButton(
                            text = confirmText,
                            primary = true,
                            onClick = onConfirm,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeuDialogButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val pillShape = CircleShape
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White

    if (primary) {
        Box(
            modifier = modifier
                .height(40.dp)
                .accentGlowShadow(
                    glowColor = colors.accentGlow.copy(alpha = 0.24f),
                    offsetY = 2.5.dp,
                    blur = 8.dp,
                    cornerRadius = 20.dp,
                )
                .glassClickable(onClick = onClick)
                .clip(pillShape)
                .background(JoyAccent.brush)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = JoyTheme.typography.titleMedium,
                color = onAccent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    Box(
        modifier = modifier
            .height(40.dp)
            .glassClickable(onClick = onClick)
            .neumorphicShadow(
                shape = pillShape,
                surfaceColor = colors.neuSurface,
                offset = 3.dp,
                blur = 6.5.dp,
                cornerRadius = 20.dp,
            )
            .clip(pillShape)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = JoyTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}