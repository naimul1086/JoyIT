package com.example.joyit.core.designsystem.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.joyit.core.designsystem.nothing.nothingDotMatrix
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.image.AudioArtwork
import com.example.joyit.data.local.TrackMetadataStore

private const val TAG = "JoyArtwork"

@Composable
fun AudioArtworkImage(
    audioUri: String,
    modifier: Modifier = Modifier,
    albumArtUri: String? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    fallbacks: List<Pair<String, String?>> = emptyList(),
    sizePx: Int = 256,
    styledFallback: Boolean = false,
) {
    val context = LocalContext.current
    val metadataRevision by TrackMetadataStore.revision.collectAsState()
    val hasSource = audioUri.isNotBlank() || fallbacks.isNotEmpty()

    Box(
        modifier = modifier
            .clip(shape)
            .background(JoyTheme.colors.backgroundTertiary),
    ) {
        if (!hasSource) {
            ArtworkFallback(styled = styledFallback)
        } else {
            val request = remember(audioUri, albumArtUri, fallbacks, sizePx, metadataRevision) {
                ImageRequest.Builder(context)
                    .data(AudioArtwork(audioUri, albumArtUri, fallbacks, revision = metadataRevision))
                    .size(sizePx)
                    .build()
            }
            SubcomposeAsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { SkeletonBox(Modifier.fillMaxSize(), RectangleShape) },
                error = { ArtworkFallback(styled = styledFallback) },
                // Songs without artwork are normal, so this is only a debug note.
                onError = { Log.d(TAG, "No artwork for $audioUri: ${it.result.throwable.message}") },
            )
        }
    }
}

@Composable
private fun ArtworkFallback(styled: Boolean) {
    val colors = JoyTheme.colors
    val accent = if (colors.isLight) colors.accentStart else colors.accentEnd
    if (!styled) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors.iconSecondary,
                modifier = Modifier.size(24.dp),
            )
        }
        return
    }
    val bgModifier = if (colors.isNothing) {
        Modifier
            .fillMaxSize()
            .background(colors.nothingSurface)
            .nothingDotMatrix(step = 10.dp, dotRadius = 0.85.dp, alpha = 0.24f)
    } else {
        Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        lerp(colors.backgroundTertiary, colors.accentStart, if (colors.isLight) 0.14f else 0.20f),
                        lerp(colors.backgroundSecondary, colors.accentEnd, if (colors.isLight) 0.08f else 0.14f),
                    ),
                ),
            )
    }
    Box(modifier = bgModifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .border(
                    width = 1.dp,
                    color = if (colors.isNothing) colors.nothingBorder else accent.copy(alpha = 0.24f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        if (colors.isNothing) colors.nothingCanvas else accent.copy(alpha = 0.14f),
                    )
                    .border(
                        width = 1.dp,
                        color = if (colors.isNothing) accent.copy(alpha = 0.70f) else accent.copy(alpha = 0.36f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}