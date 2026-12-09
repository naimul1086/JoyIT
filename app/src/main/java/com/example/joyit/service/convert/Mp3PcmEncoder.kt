package com.example.joyit.service.convert

import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.LameGlobalFlags
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.VbrMode
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import java.io.Closeable
import java.io.OutputStream
import kotlin.math.ceil

/**
 * Android-safe PCM-to-MP3 encoder backed directly by pure-Java jump3r (LAME),
 * bypassing `de.sciss.jump3r.lowlevel.LameEncoder` which depends on desktop `javax.sound.sampled`.
 */
class Mp3PcmEncoder(
    sampleRate: Int,
    private val channels: Int,
    bitrateKbps: Int,
) : Closeable {

    private val lame = Lame()
    private val gfp: LameGlobalFlags
    private var leftChunk = IntArray(CHUNK_SAMPLES)
    private var rightChunk = IntArray(CHUNK_SAMPLES)
    private var mp3Buffer = ByteArray(maxMp3BufferSize(CHUNK_SAMPLES))
    private var closed = false

    init {
        require(channels == 1 || channels == 2) { "MP3 encoder supports 1 or 2 channels, got $channels" }

        val ga = GainAnalysis()
        val bs = BitStream()
        val presets = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()

        lame.setModules(ga, bs, presets, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        presets.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, lame.enc.psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        mpg.setModules(intf, common)
        intf.setModules(vbr, common)

        gfp = lame.lame_init().apply {
            in_samplerate = sampleRate
            out_samplerate = nearestMp3SampleRate(sampleRate)
            num_channels = channels
            brate = bitrateKbps
            quality = 2
            VBR = VbrMode.vbr_off
            mode = if (channels == 1) MPEGMode.MONO else MPEGMode.JOINT_STEREO
            write_id3tag_automatic = false
            bWriteVbrTag = false
        }

        val initResult = lame.lame_init_params(gfp)
        check(initResult >= 0) { "LAME initialization failed with code $initResult (rate=$sampleRate, ch=$channels)" }
    }

    /** Encodes little-endian signed 16-bit PCM bytes and writes MP3 frames to [output]. */
    fun encodePcm16(pcmBytes: ByteArray, byteCount: Int, output: OutputStream) {
        if (closed || byteCount <= 0) return
        val bytesPerFrame = channels * 2
        val totalFrames = byteCount / bytesPerFrame
        var frameOffset = 0

        while (frameOffset < totalFrames) {
            val chunk = minOf(CHUNK_SAMPLES, totalFrames - frameOffset)
            var byteIndex = frameOffset * bytesPerFrame

            if (channels == 1) {
                for (i in 0 until chunk) {
                    val sample = readShortLe(pcmBytes, byteIndex)
                    // jump3r's lame_encode_buffer_int multiplies samples by 1/65536 (1.5258789E-5f).
                    val scaled = sample.toInt() shl 16
                    leftChunk[i] = scaled
                    rightChunk[i] = scaled
                    byteIndex += 2
                }
            } else {
                for (i in 0 until chunk) {
                    val left = readShortLe(pcmBytes, byteIndex)
                    val right = readShortLe(pcmBytes, byteIndex + 2)
                    leftChunk[i] = left.toInt() shl 16
                    rightChunk[i] = right.toInt() shl 16
                    byteIndex += 4
                }
            }

            val encoded = lame.lame_encode_buffer_int(
                gfp,
                leftChunk,
                rightChunk,
                chunk,
                mp3Buffer,
                0,
                mp3Buffer.size,
            )
            check(encoded >= 0) { "MP3 frame encoding failed with code $encoded" }
            if (encoded > 0) {
                output.write(mp3Buffer, 0, encoded)
            }
            frameOffset += chunk
        }
    }

    /** Flushes remaining buffered MP3 frames and writes them to [output]. */
    fun finish(output: OutputStream) {
        if (closed) return
        val flushed = lame.lame_encode_flush(gfp, mp3Buffer, 0, mp3Buffer.size)
        if (flushed > 0) {
            output.write(mp3Buffer, 0, flushed)
        }
        output.flush()
    }

    override fun close() {
        if (closed) return
        closed = true
        runCatching { lame.lame_close(gfp) }
    }

    private fun readShortLe(data: ByteArray, index: Int): Short {
        val lo = data[index].toInt() and 0xFF
        val hi = data[index + 1].toInt()
        return ((hi shl 8) or lo).toShort()
    }

    companion object {
        private const val CHUNK_SAMPLES = 4096
        private val VALID_MP3_RATES = intArrayOf(8000, 11025, 12000, 16000, 22050, 24000, 32000, 44100, 48000)

        private fun maxMp3BufferSize(samples: Int): Int =
            ceil(1.25 * samples + 7200.0).toInt()

        fun nearestMp3SampleRate(sampleRate: Int): Int =
            VALID_MP3_RATES.minByOrNull { kotlin.math.abs(it - sampleRate) } ?: 44100
    }
}