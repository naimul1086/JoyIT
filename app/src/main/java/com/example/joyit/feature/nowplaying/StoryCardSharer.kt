package com.example.joyit.feature.nowplaying

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.joyit.core.image.AudioArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.min

private const val TAG = "JoyStoryCard"

/**
 * Generates a 1080x1920 shareable story card PNG from the current track's artwork,
 * metadata, and active JoyIT theme colors, then launches the system share sheet.
 * Converts hardware bitmaps to software ARGB_8888 so Android 10-15 devices never crash.
 */
suspend fun shareNowPlayingStoryCard(
    context: Context,
    title: String,
    subtitle: String,
    audioUri: String,
    accentColor: Int,
    bgTopColor: Int,
    bgBottomColor: Int,
    isLight: Boolean,
    isNothing: Boolean,
): Boolean {
    val result: Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val w = 1080
            val h = 1920
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // 1. Background gradient
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    bgTopColor,
                    bgBottomColor,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

            // 2. Subtle Nothing dot-matrix or Liquid ambient glow
            if (isNothing) {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isLight) 0x16000000 else 0x1CFFFFFF
                }
                val step = 36f
                var y = 18f
                while (y < h) {
                    var x = 18f
                    while (x < w) {
                        canvas.drawCircle(x, y, 2.2f, dotPaint)
                        x += step
                    }
                    y += step
                }
            } else {
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(
                        if (isLight) 42 else 60,
                        Color.red(accentColor),
                        Color.green(accentColor),
                        Color.blue(accentColor),
                    )
                }
                canvas.drawCircle(w * 0.5f, h * 0.36f, 440f, glowPaint)
            }

            // 3. Center glass/solid card frame
            val cardRect = RectF(96f, 260f, w - 96f, h - 290f)
            val cardRadius = if (isNothing) 40f else 64f
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    isNothing && isLight -> 0xFFF2F3F7.toInt()
                    isNothing -> 0xFF14161C.toInt()
                    isLight -> 0xD8FFFFFF.toInt()
                    else -> 0xC410141F.toInt()
                }
            }
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, cardBgPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = if (isNothing) 3f else 2.5f
                color = when {
                    isNothing -> accentColor
                    isLight -> 0x66FFFFFF
                    else -> 0x38FFFFFF
                }
            }
            canvas.drawRoundRect(cardRect, cardRadius, cardRadius, borderPaint)

            // 4. Artwork square — safely convert HARDWARE bitmaps to ARGB_8888 for software Canvas!
            val artSize = 720f
            val artLeft = (w - artSize) / 2f
            val artTop = 340f
            val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
            val artRadius = if (isNothing) 28f else 48f

            val loadedArt = if (audioUri.isNotBlank()) {
                runCatching {
                    AudioArtworkLoader.load(context, audioUri.toUri(), null, 720)
                }.getOrNull()
            } else {
                null
            }

            val softArt = loadedArt?.let { src ->
                val needsCopy = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) ||
                        src.config != Bitmap.Config.ARGB_8888
                if (needsCopy) {
                    runCatching { src.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
                } else {
                    src
                }
            }

            canvas.save()
            val clipPath = Path().apply {
                addRoundRect(artRect, artRadius, artRadius, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            if (softArt != null) {
                val side = min(softArt.width, softArt.height).coerceAtLeast(1)
                val sx = (softArt.width - side) / 2
                val sy = (softArt.height - side) / 2
                val srcRect = Rect(sx, sy, sx + side, sy + side)
                canvas.drawBitmap(
                    softArt,
                    srcRect,
                    artRect,
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
                )
            } else {
                val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        artLeft, artTop, artLeft + artSize, artTop + artSize,
                        accentColor,
                        bgBottomColor,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(artRect, fallbackPaint)
                val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xDDFFFFFF.toInt()
                    textSize = 180f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("♪", w / 2f, artTop + artSize * 0.57f, notePaint)
            }
            canvas.restore()

            if (softArt != null && softArt !== loadedArt) {
                softArt.recycle()
            }

            val primaryTextColor = if (isLight) 0xFF141821.toInt() else 0xFFF5F7FB.toInt()
            val secondaryTextColor = if (isLight) 0xFF535D70.toInt() else 0xFFB0B8C9.toInt()

            // 5. Title & Subtitle
            val textWidth = (cardRect.width() - 120f).toInt().coerceAtLeast(200)
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryTextColor
                textSize = 58f
                typeface = if (isNothing) {
                    Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                } else {
                    Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }
            val safeTitle = title.ifBlank { "Now Playing" }
            val titleLayout = StaticLayout.Builder
                .obtain(safeTitle, 0, safeTitle.length, titlePaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()

            val titleTop = artRect.bottom + 72f
            canvas.save()
            canvas.translate(cardRect.left + 60f, titleTop)
            titleLayout.draw(canvas)
            canvas.restore()

            val subTop = titleTop + titleLayout.height + 24f
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryTextColor
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val safeSub = subtitle.ifBlank { "JoyIT Music" }
            val subLayout = StaticLayout.Builder
                .obtain(safeSub, 0, safeSub.length, subPaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(1)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.translate(cardRect.left + 60f, subTop)
            subLayout.draw(canvas)
            canvas.restore()

            // 6. Stylized waveform bars (deterministic from title)
            val waveCenterY = (subTop + subLayout.height + 115f).coerceAtMost(cardRect.bottom - 140f)
            val barCount = 26
            val barW = 14f
            val barGap = 12f
            val totalWaveW = barCount * barW + (barCount - 1) * barGap
            val startX = (w - totalWaveW) / 2f
            val seed = abs(safeTitle.hashCode())
            val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val idlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isLight) 0x33141821 else 0x38FFFFFF
            }
            for (i in 0 until barCount) {
                val factor = ((seed + i * 37) % 100) / 100f
                val envelope = 1f - abs(i - barCount / 2f) / (barCount / 2f)
                val barH = (22f + 78f * (0.35f + 0.65f * factor) * (0.4f + 0.6f * envelope))
                val x = startX + i * (barW + barGap)
                val rect = RectF(x, waveCenterY - barH / 2f, x + barW, waveCenterY + barH / 2f)
                canvas.drawRoundRect(rect, barW / 2f, barW / 2f, if (i < 16) activePaint else idlePaint)
            }

            // 7. Brand footer badge
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 30f
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.22f
                typeface = if (isNothing) {
                    Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                } else {
                    Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }
            canvas.drawText("JOYIT", w / 2f, cardRect.bottom - 52f, badgePaint)

            // 8. Save PNG in cacheDir/story_cards
            val dir = File(context.cacheDir, "story_cards").apply { mkdirs() }
            dir.listFiles()?.forEach { old -> runCatching { old.delete() } }
            val outFile = File(dir, "joyit_story_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
            outFile
        }
    }

    val file = result.getOrElse { err ->
        Log.e(TAG, "Failed to render story card", err)
        Toast.makeText(
            context,
            "Could not create story card: ${err.message ?: "unknown error"}",
            Toast.LENGTH_SHORT,
        ).show()
        return false
    }

    val shareResult = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareText = listOf(title, subtitle).filter { it.isNotBlank() }.joinToString(" — ")
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            clipData = ClipData.newRawUri("JoyIT Story Card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val activity = context.findActivity()
        val chooser = Intent.createChooser(sendIntent, "Share story card").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (activity == null) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        (activity ?: context).startActivity(chooser)
    }

    shareResult.onFailure { err ->
        Log.e(TAG, "Failed to open share sheet for story card", err)
        Toast.makeText(
            context,
            "Share failed: ${err.message ?: "check file_paths.xml"}",
            Toast.LENGTH_LONG,
        ).show()
    }
    return shareResult.isSuccess
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}