package com.example.joyit.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyTheme

/**
 * Search capsule: carved tactile Neumorph inset well in Neumorph mode,
 * crystalline refractive glass capsule in Liquid Glass mode.
 */
@Composable
fun GlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search videos",
    height: Dp = 52.dp,
    focusRequester: FocusRequester? = null,
    onCloseClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    val pillShape = JoyTheme.shapes.pill

    val container: @Composable (@Composable BoxScope.() -> Unit) -> Unit = { inner ->
        if (colors.isNeumorph) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(height)
                    .neumorphicInset(shape = pillShape, insetColor = colors.neuInset)
                    .clip(pillShape),
                content = inner,
            )
        } else {
            GlassSurface(
                modifier = modifier
                    .fillMaxWidth()
                    .height(height),
                shape = pillShape,
                fill = colors.glassPrimary,
                elevation = 6.dp,
                floating = false,
                content = inner,
            )
        }
    }

    container {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.CenterStart)
                .padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = colors.iconSecondary,
                modifier = Modifier.size(22.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = JoyTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(if (colors.isLight) colors.accentStart else colors.accentEnd),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .weight(1f)
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = JoyTheme.typography.bodyLarge,
                                color = colors.textTertiary,
                            )
                        }
                        inner()
                    }
                },
            )
            if (onCloseClick != null || query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(pillShape)
                        .background(
                            if (colors.isNeumorph) colors.neuSurface else colors.iconGlassFill,
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (colors.isNeumorph) colors.dividerPrimary else colors.iconGlassBorder.copy(alpha = 0.55f),
                            shape = pillShape,
                        )
                        .glassClickable(
                            onClick = {
                                if (onCloseClick != null) onCloseClick() else onQueryChange("")
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (onCloseClick != null) "Close search" else "Clear search",
                        tint = colors.iconSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}