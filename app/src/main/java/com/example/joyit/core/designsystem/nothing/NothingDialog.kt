package com.example.joyit.core.designsystem.nothing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.glass.glassClickable
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun NothingDialog(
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
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.96f, animationSpec = tween(170)),
        exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.96f, animationSpec = tween(110)),
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.scrim)
                .pointerInput(Unit) { detectTapGestures(onTap = { }) }
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            NothingSurface(
                modifier = Modifier
                    .padding(horizontal = 28.dp, vertical = 20.dp)
                    .widthIn(max = 316.dp)
                    .fillMaxWidth(),
                shape = JoyTheme.shapes.dialog,
                fill = colors.nothingSurface,
                borderWidth = 1.dp,
                floating = true,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = title,
                            style = JoyTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        // Subtle Nothing OS 3-dot glyph mark
                        Canvas(modifier = Modifier.padding(start = 8.dp).height(6.dp).widthIn(min = 24.dp)) {
                            val r = 2.dp.toPx()
                            drawCircle(activeAccent, radius = r, center = Offset(r, size.height / 2f))
                            drawCircle(colors.nothingDot, radius = r, center = Offset(size.width * 0.5f, size.height / 2f))
                            drawCircle(colors.nothingDot, radius = r, center = Offset(size.width - r, size.height / 2f))
                        }
                    }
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
                            NothingDialogButton(
                                text = dismissText,
                                primary = false,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        NothingDialogButton(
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
private fun NothingDialogButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val activeAccent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val onAccent = if (activeAccent.luminance() > 0.65f) Color(0xFF111111) else Color.White

    Box(
        modifier = modifier
            .height(42.dp)
            .glassClickable(onClick = onClick)
            .clip(CircleShape)
            .background(if (primary) activeAccent else colors.nothingSurfaceElevated)
            .then(
                if (!primary) Modifier.border(1.dp, colors.nothingBorder, CircleShape)
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = JoyTheme.typography.titleMedium,
            color = if (primary) onAccent else colors.textPrimary,
        )
    }
}