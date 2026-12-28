@file:OptIn(UnstableApi::class)

package com.example.joyit.service.playback

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToLong

/**
 * Lossless 64-bit Double PCM reader/writer for all Media3 little-endian linear PCM formats.
 * Supports 16-bit, 24-bit packed, 32-bit integer, and 32-bit IEEE-754 float with optional
 * TPDF (Triangular Probability Density Function) dithering on integer down-conversion.
 */
object PcmSampleCodec {

    private const val SCALE_16 = 32768.0
    private const val MAX_16 = 32767.0
    private const val MIN_16 = -32768.0

    private const val SCALE_24 = 8_388_608.0
    private const val MAX_24 = 8_388_607.0
    private const val MIN_24 = -8_388_608.0

    private const val SCALE_32 = 2_147_483_648.0
    private const val MAX_32 = 2_147_483_647.0
    private const val MIN_32 = -2_147_483_648.0

    fun isSupportedEncoding(encoding: Int): Boolean = when (encoding) {
        C.ENCODING_PCM_16BIT,
        C.ENCODING_PCM_24BIT,
        C.ENCODING_PCM_32BIT,
        C.ENCODING_PCM_FLOAT,
            -> true
        else -> false
    }

    fun bytesPerSample(encoding: Int): Int = when (encoding) {
        C.ENCODING_PCM_16BIT -> 2
        C.ENCODING_PCM_24BIT -> 3
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
        else -> 0
    }

    fun bitDepth(encoding: Int): Int = when (encoding) {
        C.ENCODING_PCM_16BIT -> 16
        C.ENCODING_PCM_24BIT -> 24
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 32
        else -> 0
    }

    fun isIntegerEncoding(encoding: Int): Boolean =
        encoding == C.ENCODING_PCM_16BIT ||
                encoding == C.ENCODING_PCM_24BIT ||
                encoding == C.ENCODING_PCM_32BIT

    fun readSampleDouble(buffer: ByteBuffer, encoding: Int): Double = when (encoding) {
        C.ENCODING_PCM_16BIT -> buffer.getShort().toDouble() / SCALE_16
        C.ENCODING_PCM_24BIT -> {
            val b0 = buffer.get().toInt() and 0xFF
            val b1 = buffer.get().toInt() and 0xFF
            val b2 = buffer.get().toInt() // sign-extended MSB
            val int24 = (b2 shl 16) or (b1 shl 8) or b0
            int24.toDouble() / SCALE_24
        }
        C.ENCODING_PCM_32BIT -> buffer.getInt().toDouble() / SCALE_32
        C.ENCODING_PCM_FLOAT -> {
            val v = buffer.getFloat().toDouble()
            if (v.isFinite()) v else 0.0
        }
        else -> 0.0
    }

    fun writeSampleDouble(
        buffer: ByteBuffer,
        encoding: Int,
        rawSample: Double,
        dither: TpdfDither?,
    ) {
        val sample = if (rawSample.isFinite()) rawSample else 0.0
        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val scaled = sample * SCALE_16 + (dither?.nextLsb() ?: 0.0)
                val clamped = scaled.roundToLong().coerceIn(MIN_16.toLong(), MAX_16.toLong())
                buffer.putShort(clamped.toShort())
            }
            C.ENCODING_PCM_24BIT -> {
                val scaled = sample * SCALE_24 + (dither?.nextLsb() ?: 0.0)
                val clamped = scaled.roundToLong().coerceIn(MIN_24.toLong(), MAX_24.toLong()).toInt()
                buffer.put((clamped and 0xFF).toByte())
                buffer.put(((clamped shr 8) and 0xFF).toByte())
                buffer.put(((clamped shr 16) and 0xFF).toByte())
            }
            C.ENCODING_PCM_32BIT -> {
                // 32-bit int has ~192 dB floor; dither not audible or needed.
                val clamped = (sample * SCALE_32).roundToLong().coerceIn(MIN_32.toLong(), MAX_32.toLong())
                buffer.putInt(clamped.toInt())
            }
            C.ENCODING_PCM_FLOAT -> {
                buffer.putFloat(sample.coerceIn(-1.0, 1.0).toFloat())
            }
        }
    }
}

/**
 * Fast, allocation-free TPDF (Triangular PDF) dither generator in [-1.0, +1.0] LSB.
 * Subtracting two independent uniform PRNG draws produces a triangular distribution
 * that eliminates harmonic quantization distortion during integer down-conversion.
 */
class TpdfDither(seed: Int = 0x5A3C_9E37) {
    private var state: Int = if (seed == 0) 0x6D2B_79F5 else seed

    private fun nextUnit(): Double {
        var x = state
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        state = x
        // Map signed 32-bit int uniformly into [0.0, 1.0)
        return (x.toLong() and 0xFFFF_FFFFL).toDouble() / 4_294_967_296.0
    }

    fun nextLsb(): Double = nextUnit() - nextUnit()
}