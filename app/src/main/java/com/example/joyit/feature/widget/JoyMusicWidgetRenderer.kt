package com.example.joyit.feature.widget

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.min

/**
 * Renders crisp theme-synced bitmaps for the JoyIT home screen widget across
 * Nothing Dot-Matrix, Liquid Glass, and Solid Neumorph styles.
 */
object JoyMusicWidgetRenderer {

    fun renderCardBackground(
        styleName: String,
        isLight: Boolean,
        accentArgb: Int,
        surfaceArgb: Int,
        borderArgb: Int,
    ): Bitmap {
        val w = 880
        val h = 360
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val inset = 10f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val isNothing = styleName == "NOTHING"
        val isNeumorph = styleName == "NEUMORPH"
        val radius = if (isNothing) 40f else 56f

        when {
            isNothing -> {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = surfaceArgb
                }
                canvas.drawRoundRect(rect, radius, radius, fill)

                // Subtle Nothing dot-matrix micro-grid inside card
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isLight) 0x1E000000 else 0x22FFFFFF
                }
                val step = 28f
                var y = inset + 24f
                while (y < h - inset - 16f) {
                    var x = inset + 24f
                    while (x < w - inset - 16f) {
                        canvas.drawCircle(x, y, 2.0f, dotPaint)
                        x += step
                    }
                    y += step
                }

                // Accent indicator dot at top-right
                val accentDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
                canvas.drawCircle(w - inset - 36f, inset + 34f, 7f, accentDot)

                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = borderArgb
                }
                canvas.drawRoundRect(rect, radius, radius, stroke)
            }

            isNeumorph -> {
                // Soft raised matte card with subtle top-left highlight and bottom-right drop shadow
                val darkShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isLight) 0x309AA5B8 else 0x8006080D.toInt()
                    setShadowLayer(16f, 6f, 8f, if (isLight) 0x389AA5B8 else 0x8806080D.toInt())
                }
                canvas.drawRoundRect(rect, radius, radius, darkShadow)

                val lightTop = blendArgb(surfaceArgb, Color.WHITE, if (isLight) 0.35f else 0.08f)
                val darkBottom = blendArgb(surfaceArgb, Color.BLACK, if (isLight) 0.05f else 0.16f)
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), lightTop, darkBottom, Shader.TileMode.CLAMP)
                }
                canvas.drawRoundRect(rect, radius, radius, bodyPaint)

                val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = if (isLight) 0xCCFFFFFF.toInt() else 0x26FFFFFF
                }
                canvas.drawRoundRect(rect, radius, radius, bevelPaint)
            }

            else -> {
                // Liquid Glass frosted multi-stop card with accent ambient bloom
                val baseTop = blendArgb(
                    if (isLight) 0xF0FFFFFF.toInt() else 0xE2161A26.toInt(),
                    accentArgb,
                    if (isLight) 0.12f else 0.22f,
                )
                val baseBot = blendArgb(
                    if (isLight) 0xE8EEF3FC.toInt() else 0xE80D1018.toInt(),
                    accentArgb,
                    if (isLight) 0.06f else 0.10f,
                )
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), baseTop, baseBot, Shader.TileMode.CLAMP)
                }
                canvas.drawRoundRect(rect, radius, radius, gradPaint)

                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        w * 0.16f,
                        h * 0.45f,
                        280f,
                        withAlpha(accentArgb, if (isLight) 70 else 95),
                        0x00000000,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(rect, radius, radius, glowPaint)

                val glassRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.8f
                    color = if (isLight) 0xDDFFFFFF.toInt() else 0x44FFFFFF
                }
                canvas.drawRoundRect(rect, radius, radius, glassRim)
            }
        }
        return out
    }

    fun renderArtworkBitmap(
        src: Bitmap?,
        styleName: String,
        accentArgb: Int,
        surfaceArgb: Int,
        isLight: Boolean,
    ): Bitmap {
        val size = 240
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val corner = if (styleName == "NOTHING") 26f else 40f
        val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())

        if (src != null) {
            val cropped = centerCropSquare(src, size)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(cropped, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(rect, corner, corner, paint)
            if (cropped !== src) cropped.recycle()
        } else {
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = blendArgb(surfaceArgb, accentArgb, if (isLight) 0.18f else 0.26f)
            }
            canvas.drawRoundRect(rect, corner, corner, bg)

            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentArgb
                style = Paint.Style.STROKE
                strokeWidth = 7f
            }
            canvas.drawCircle(size / 2f, size / 2f, size * 0.26f, ring)

            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
            canvas.drawCircle(size / 2f, size / 2f, 10f, dot)
        }
        return out
    }

    fun renderPlayPillBackground(
        accentArgb: Int,
        styleName: String,
        isLight: Boolean,
    ): Bitmap {
        val size = 128
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = size / 2f
        val r = size / 2f - 4f

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
        }
        canvas.drawCircle(cx, cx, r, fill)

        if (styleName != "NOTHING") {
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = if (isLight) 0x66FFFFFF else 0x44FFFFFF
            }
            canvas.drawCircle(cx, cx, r - 1f, rim)
        }
        return out
    }

    private fun centerCropSquare(src: Bitmap, targetSize: Int): Bitmap {
        val side = min(src.width, src.height).coerceAtLeast(1)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val sq = Bitmap.createBitmap(src, x, y, side, side)
        return if (sq.width != targetSize) {
            val scaled = Bitmap.createScaledBitmap(sq, targetSize, targetSize, true)
            if (scaled !== sq) sq.recycle()
            scaled
        } else {
            sq
        }
    }

    private fun withAlpha(argb: Int, alpha: Int): Int {
        val a = alpha.coerceIn(0, 255)
        return (argb and 0x00FFFFFF) or (a shl 24)
    }

    /**
     * Extracts a balanced vibrant accent color directly from album artwork without external deps.
     * Returns null when the cover is mostly monochrome or transparent.
     */
    fun extractAccentColor(src: Bitmap, isLight: Boolean): Int? {
        val sampleSize = 18
        val scaled = Bitmap.createScaledBitmap(src, sampleSize, sampleSize, true)
        val hsv = FloatArray(3)
        var bestScore = -1f
        var bestColor: Int? = null
        var rSum = 0f
        var gSum = 0f
        var bSum = 0f
        var count = 0

        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val pixel = scaled.getPixel(x, y)
                if (Color.alpha(pixel) < 200) continue
                Color.colorToHSV(pixel, hsv)
                val sat = hsv[1]
                val value = hsv[2]
                rSum += Color.red(pixel)
                gSum += Color.green(pixel)
                bSum += Color.blue(pixel)
                count++

                if (sat >= 0.22f && value in 0.20f..0.96f) {
                    val valuePreference = 1f - kotlin.math.abs(value - 0.65f)
                    val score = sat * 1.4f + valuePreference * 0.6f
                    if (score > bestScore) {
                        bestScore = score
                        bestColor = pixel
                    }
                }
            }
        }
        if (scaled !== src) scaled.recycle()

        val chosen = bestColor ?: if (count > 0) {
            Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        } else {
            return null
        }

        Color.colorToHSV(chosen, hsv)
        if (hsv[1] < 0.14f) return null
        hsv[1] = hsv[1].coerceIn(0.42f, 0.85f)
        hsv[2] = if (isLight) hsv[2].coerceIn(0.42f, 0.72f) else hsv[2].coerceIn(0.68f, 0.94f)
        return Color.HSVToColor(hsv)
    }

    fun readableOnColor(bgArgb: Int): Int {
        val luminance = (
                0.299f * Color.red(bgArgb) +
                        0.587f * Color.green(bgArgb) +
                        0.114f * Color.blue(bgArgb)
                ) / 255f
        return if (luminance > 0.62f) 0xFF111111.toInt() else Color.WHITE
    }

    private fun blendArgb(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        val inv = 1f - r
        val a = ((Color.alpha(c1) * inv) + (Color.alpha(c2) * r)).toInt()
        val red = ((Color.red(c1) * inv) + (Color.red(c2) * r)).toInt()
        val green = ((Color.green(c1) * inv) + (Color.green(c2) * r)).toInt()
        val blue = ((Color.blue(c1) * inv) + (Color.blue(c2) * r)).toInt()
        return Color.argb(a, red, green, blue)
    }
}