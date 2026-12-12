package com.example.joyit.core.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.joyit.core.designsystem.glass.LiquidGlassDialog
import com.example.joyit.core.designsystem.neumorph.NeumorphDialog
import com.example.joyit.core.designsystem.nothing.NothingDialog
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.designsystem.theme.JoyUiStyle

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
    when (JoyTheme.uiStyle) {
        JoyUiStyle.GLASS -> LiquidGlassDialog(visible, title, message, confirmText, onConfirm, modifier, dismissText, onDismiss, content)
        JoyUiStyle.NEUMORPH -> NeumorphDialog(visible, title, message, confirmText, onConfirm, modifier, dismissText, onDismiss, content)
        JoyUiStyle.NOTHING -> NothingDialog(visible, title, message, confirmText, onConfirm, modifier, dismissText, onDismiss, content)
    }
}