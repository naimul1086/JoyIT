package com.example.joyit.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyAccent
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun GlassDialog(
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
    val dialogFill = when {
        colors.isNeumorph -> colors.neuSurface
        colors.isLight -> lerp(Color.White, colors.backgroundTertiary, 0.12f).copy(alpha = 0.94f)
        else -> lerp(colors.backgroundSecondary, colors.accentStart, 0.08f).copy(alpha = 0.88f)
    }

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
            GlassSurface(
                modifier = Modifier
                    .padding(horizontal = 28.dp, vertical = 20.dp)
                    .widthIn(max = 316.dp)
                    .fillMaxWidth(),
                shape = JoyTheme.shapes.dialog,
                fill = dialogFill,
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
                            DialogButton(
                                text = dismissText,
                                primary = false,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        DialogButton(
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
private fun DialogButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = JoyTheme.colors
    val isLight = colors.isLight
    val pillShape = CircleShape
    val onAccent = if (JoyAccent.end.luminance() > 0.65f) Color(0xFF111111) else Color.White

    if (primary) {
        Box(
            modifier = modifier
                .height(42.dp)
                .accentGlowShadow(
                    glowColor = colors.accentGlow,
                    offsetY = 3.dp,
                    blur = 9.dp,
                    cornerRadius = 21.dp,
                )
                .glassClickable(onClick = onClick)
                .clip(pillShape)
                .background(JoyAccent.brush)
                .then(
                    if (!colors.isNeumorph) {
                        Modifier.border(
                            width = 0.85.dp,
                            color = Color.White.copy(alpha = if (isLight) 0.50f else 0.28f),
                            shape = pillShape,
                        )
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = JoyTheme.typography.titleMedium,
                color = onAccent,
            )
        }
        return
    }

    if (colors.isNeumorph) {
        Box(
            modifier = modifier
                .height(42.dp)
                .glassClickable(onClick = onClick)
                .neumorphicShadow(
                    shape = pillShape,
                    surfaceColor = colors.neuSurface,
                    offset = 3.5.dp,
                    blur = 7.dp,
                    cornerRadius = 21.dp,
                )
                .clip(pillShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = JoyTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
        }
        return
    }

    val secFill = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (isLight) 0.45f else 0.14f),
            colors.textPrimary.copy(alpha = if (isLight) 0.06f else 0.08f),
        ),
    )
    Box(
        modifier = modifier
            .height(42.dp)
            .glassClickable(onClick = onClick)
            .clip(pillShape)
            .background(secFill)
            .border(0.9.dp, liquidGlassRimBrush(colors), pillShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = JoyTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
    }
}