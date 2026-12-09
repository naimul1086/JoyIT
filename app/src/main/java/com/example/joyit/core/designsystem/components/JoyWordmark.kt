package com.example.joyit.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.joyit.core.designsystem.theme.JoyTheme
import kotlinx.coroutines.delay

private val TaglineWords = listOf("Play", "Watch", "Enjoy")

private val BigLetter = SpanStyle(fontSize = 30.sp, fontWeight = FontWeight.Black)
private val SmallLetters = SpanStyle(fontSize = 19.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)

/**
 * The toolbar title: the JoyIT name, then Play, Watch and Enjoy slide through the same spot one by one.
 * Big first letters and small caps give it a wordmark look.
 */
@Composable
fun JoyWordmark(modifier: Modifier = Modifier) {
    val colors = JoyTheme.colors
    // 0 = the name, 1..3 = the tagline words
    var step by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(if (step == 0) 3_400L else 1_500L)
            step = (step + 1) % (TaglineWords.size + 1)
        }
    }

    AnimatedContent(
        targetState = step,
        modifier = modifier.height(34.dp),
        contentAlignment = Alignment.CenterStart,
        transitionSpec = {
            (slideInVertically(tween(420)) { fullHeight -> fullHeight } + fadeIn(tween(420))) togetherWith
                    (slideOutVertically(tween(320)) { fullHeight -> -fullHeight } + fadeOut(tween(240)))
        },
        label = "wordmark",
    ) { current ->
        Box(
            modifier = Modifier.fillMaxHeight(),
            contentAlignment = Alignment.CenterStart,
        ) {
            val style = JoyTheme.typography.titleLarge.copy(lineHeight = 34.sp)
            if (current == 0) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(BigLetter) { append("J") }
                        withStyle(SmallLetters) { append("OY") }
                        withStyle(BigLetter) { append("IT") }
                    },
                    style = style,
                    color = colors.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            } else {
                val word = TaglineWords[current - 1]
                Text(
                    text = buildAnnotatedString {
                        withStyle(BigLetter) { append(word.first().uppercase()) }
                        withStyle(SmallLetters.copy(letterSpacing = 3.sp)) { append(word.drop(1).uppercase()) }
                    },
                    style = style,
                    color = colors.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}