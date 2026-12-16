package com.example.joyit.core.designsystem.components

import android.util.Log
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.util.formatDuration

private const val TAG = "JoyThumbnail"

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(2.dp),
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.14f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "skeletonAlpha",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(JoyTheme.colors.textPrimary.copy(alpha = alpha)),
    )
}

@Composable
fun MediaThumbnail(
    model: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    durationMs: Long? = null,
    fallbackIcon: ImageVector = Icons.Rounded.Movie,
    fallbackModels: List<String> = emptyList(),
    allowAudioArtworkFallback: Boolean = false,
    styledFallback: Boolean = false,
) {
    val context = LocalContext.current
    val candidates = remember(model, fallbackModels) {
        (listOf(model) + fallbackModels).filter { it.isNotBlank() }.distinct()
    }
    var attempt by remember(candidates) { mutableIntStateOf(0) }
    val currentModel = candidates.getOrNull(attempt)
    val frameMs = if (durationMs != null && durationMs in 1L..999L) 0L else 1_000L

    Box(
        modifier = modifier
            .clip(shape)
            .background(JoyTheme.colors.backgroundTertiary),
    ) {
        when {
            currentModel != null -> {
                val request = remember(currentModel, frameMs) {
                    ImageRequest.Builder(context)
                        .data(currentModel)
                        .videoFrameMillis(frameMs)
                        .size(512)
                        .build()
                }
                SubcomposeAsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { SkeletonBox(Modifier.fillMaxSize(), RectangleShape) },
                    error = {
                        if (attempt < candidates.size) {
                            SkeletonBox(Modifier.fillMaxSize(), RectangleShape)
                        } else {
                            DefaultThumbnailFallback(fallbackIcon)
                        }
                    },
                    onError = {
                        Log.w(TAG, "Thumbnail failed for $currentModel", it.result.throwable)
                        attempt += 1
                    },
                )
            }
            allowAudioArtworkFallback && candidates.isNotEmpty() -> {
                val audioFallbacks = remember(candidates) {
                    candidates.drop(1).map { it to null }
                }
                AudioArtworkImage(
                    audioUri = candidates.first(),
                    fallbacks = audioFallbacks,
                    sizePx = 512,
                    styledFallback = styledFallback,
                    modifier = Modifier.fillMaxSize(),
                    shape = RectangleShape,
                )
            }
            else -> DefaultThumbnailFallback(fallbackIcon)
        }
        if (durationMs != null && durationMs > 0) {
            Text(
                text = formatDuration(durationMs),
                style = JoyTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun DefaultThumbnailFallback(icon: ImageVector) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = JoyTheme.colors.iconSecondary,
            modifier = Modifier.size(28.dp),
        )
    }
}