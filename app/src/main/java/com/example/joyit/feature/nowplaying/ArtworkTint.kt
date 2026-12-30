package com.example.joyit.feature.nowplaying

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.request.videoFrameMillis
import com.example.joyit.core.image.AudioArtwork
import com.example.joyit.data.local.TrackMetadataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The main color of the picture of the song (or of the video frame), or null when the picture has no
 * real color (black and white). The old value stays until the new one is ready.
 */
@Composable
fun rememberArtworkTint(uri: String, isVideo: Boolean): State<Color?> {
    val context = LocalContext.current
    val metadataRevision by TrackMetadataStore.revision.collectAsState()
    return produceState<Color?>(initialValue = null, uri, isVideo, metadataRevision) {
        value = withContext(Dispatchers.Default) {
            val request = ImageRequest.Builder(context)
                .data(if (isVideo) uri else AudioArtwork(uri, null, revision = metadataRevision))
                .apply { if (isVideo) videoFrameMillis(1_000) }
                .size(96)
                .allowHardware(false)
                .build()
            val result = context.imageLoader.execute(request)
            val bitmap = (result as? SuccessResult)?.drawable?.toBitmap()
            bitmap?.let { dominantTint(it) }
        }
    }
}

/** Averages the colorful pixels of a small copy of the picture, then makes the result not too dark or too pale. */
/** Finds the color that covers most of the picture (not the average of all colors). */
private fun dominantTint(source: Bitmap): Color? {
    val size = 48
    val small = Bitmap.createScaledBitmap(source, size, size, true)
    val pixels = IntArray(size * size)
    small.getPixels(pixels, 0, size, 0, 0, size, size)

    val bins = 24
    val weight = FloatArray(bins)
    val red = FloatArray(bins)
    val green = FloatArray(bins)
    val blue = FloatArray(bins)
    val hsv = FloatArray(3)
    var colorful = 0f

    for (pixel in pixels) {
        android.graphics.Color.colorToHSV(pixel, hsv)
        val saturation = hsv[1]
        val value = hsv[2]
        // Near black, near white and gray pixels have no color to give.
        if (value < 0.15f || saturation < 0.15f || (value > 0.95f && saturation < 0.25f)) continue
        val w = saturation * (0.4f + value)
        val bin = ((hsv[0] / 360f) * bins).toInt().coerceIn(0, bins - 1)
        weight[bin] += w
        red[bin] += android.graphics.Color.red(pixel) * w
        green[bin] += android.graphics.Color.green(pixel) * w
        blue[bin] += android.graphics.Color.blue(pixel) * w
        colorful += w
    }
    // Hardly any color in the picture (black and white): leave the background alone.
    if (colorful < size * size * 0.04f) return null

    // The strongest hue. A bin counts together with its neighbors, so one color is not split in two.
    var best = 0
    var bestScore = -1f
    for (i in 0 until bins) {
        val score = weight[i] + 0.5f * (weight[(i + 1) % bins] + weight[(i + bins - 1) % bins])
        if (score > bestScore) {
            bestScore = score
            best = i
        }
    }

    var r = 0f
    var g = 0f
    var b = 0f
    var total = 0f
    for (offset in -1..1) {
        val i = (best + offset + bins) % bins
        r += red[i]
        g += green[i]
        b += blue[i]
        total += weight[i]
    }
    if (total <= 0f) return null

    val average = android.graphics.Color.rgb(
        (r / total).toInt().coerceIn(0, 255),
        (g / total).toInt().coerceIn(0, 255),
        (b / total).toInt().coerceIn(0, 255),
    )
    android.graphics.Color.colorToHSV(average, hsv)
    hsv[1] = hsv[1].coerceIn(0.40f, 0.90f)
    hsv[2] = hsv[2].coerceIn(0.50f, 0.85f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}