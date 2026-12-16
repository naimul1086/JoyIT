package com.example.joyit.core.designsystem.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.theme.JoyTheme

@Composable
fun LiquidGlassSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search videos",
    height: Dp = 48.dp,
    focusRequester: FocusRequester? = null,
    onCloseClick: (() -> Unit)? = null,
) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    val keyboard = LocalSoftwareKeyboardController.current
    val pillShape = JoyTheme.shapes.pill
    var focused by remember { mutableStateOf(false) }
    val showTrailing = onCloseClick != null || query.isNotEmpty()
    val buttonSize = (height - 14.dp).coerceIn(30.dp, 34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(pillShape)
            .background(
                liquidGlassBodyBrush(
                    colors = colors,
                    baseFill = if (focused) colors.glassElevated else colors.glassPrimary,
                ),
            )
            .background(liquidGlassSheenBrush(colors = colors))
            .border(
                width = if (focused) 1.2.dp else 0.9.dp,
                brush = if (focused) {
                    SolidColor(accent.copy(alpha = 0.78f))
                } else {
                    liquidGlassRimBrush(colors = colors)
                },
                shape = pillShape,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 15.dp, end = if (showTrailing) 7.dp else 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = if (focused || query.isNotEmpty()) accent else colors.iconSecondary,
                modifier = Modifier.size(20.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = JoyTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    color = colors.textPrimary,
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = JoyTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                                color = colors.textTertiary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
            if (showTrailing) {
                Box(
                    modifier = Modifier
                        .size(buttonSize)
                        .clip(pillShape)
                        .background(colors.iconGlassFill)
                        .border(
                            width = 0.75.dp,
                            color = colors.iconGlassBorder.copy(alpha = 0.55f),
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
                        tint = accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}