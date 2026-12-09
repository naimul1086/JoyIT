package com.example.joyit.core.designsystem.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.joyit.core.designsystem.theme.JoyTheme
import com.example.joyit.core.image.AudioArtwork

private const val TAG = "JoyArtwork"

@Composable
fun AudioArtworkImage(
    audioUri: String,
    modifier: Modifier = Modifier,
    albumArtUri: String? = null,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    val context = LocalContext.current
    val request = remember(audioUri, albumArtUri) {
        ImageRequest.Builder(context)
            .data(AudioArtwork(audioUri, albumArtUri))
            .size(256)
            .build()
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(JoyTheme.colors.backgroundTertiary),
    ) {
        SubcomposeAsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = { SkeletonBox(Modifier.fillMaxSize(), RectangleShape) },
            error = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = JoyTheme.colors.iconSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            },
            // Songs without artwork are normal, so this is only a debug note.
            onError = { Log.d(TAG, "No artwork for $audioUri: ${it.result.throwable.message}") },
        )
    }
}