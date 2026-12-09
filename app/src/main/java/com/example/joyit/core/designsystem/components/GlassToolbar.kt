package com.example.joyit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.joyit.core.designsystem.theme.JoyDimensions
import com.example.joyit.core.designsystem.theme.JoyTheme

/** Search behaviour of the toolbar. Pass null to [GlassToolbar] to hide the search icon. */
class ToolbarSearch(
    val active: Boolean,
    val query: String,
    val onQueryChange: (String) -> Unit,
    val onOpen: () -> Unit,
    val onClose: () -> Unit,
    val placeholder: String = "Search videos",
)

/**
 * Top bar. It has no background of its own: it sits on the screen's backdrop gradient.
 * It still covers the status bar area. [titleContent] replaces the plain [title] text when given.
 */
@Composable
fun GlassToolbar(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    titleContent: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    search: ToolbarSearch? = null,
    endSpacer: Dp = 0.dp,
) {
    val searchActive = search != null && search.active

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .height(56.dp)
                .fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = searchActive,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "toolbarMode",
            ) { active ->
                if (active && search != null) {
                    SearchRow(search)
                } else {
                    TitleRow(title, leading, titleContent, actions, search, endSpacer)
                }
            }
        }
    }
}

@Composable
private fun TitleRow(
    title: String,
    leading: (@Composable () -> Unit)?,
    titleContent: (@Composable () -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    search: ToolbarSearch?,
    endSpacer: Dp,
) {
    val colors = JoyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = JoyDimensions.ScreenHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(modifier = Modifier.width(10.dp))
        }
        if (titleContent != null) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                titleContent()
            }
        } else {
            Text(
                text = title,
                style = JoyTheme.typography.headlineLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        actions()
        if (search != null) {
            GlassIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search",
                onClick = search.onOpen,
                size = 40.dp,
                iconSize = 20.dp,
            )
        }
        if (endSpacer > 0.dp) {
            Spacer(modifier = Modifier.width(endSpacer))
        }
    }
}

@Composable
private fun SearchRow(search: ToolbarSearch) {
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = JoyDimensions.ScreenHorizontal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassSearchBar(
            query = search.query,
            onQueryChange = search.onQueryChange,
            placeholder = search.placeholder,
            height = 44.dp,
            focusRequester = focusRequester,
            onCloseClick = search.onClose,
            modifier = Modifier.weight(1f),
        )
    }
}