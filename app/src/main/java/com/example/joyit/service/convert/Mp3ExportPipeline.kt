@file:OptIn(UnstableApi::class)

package com.example.joyit.service.convert

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.joyit.service.playback.AudioVibeState
import com.example.joyit.service.playback.LofiReverbAudioProcessor
import kotlinx.coroutines.ensureActive
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Decodes source audio/video via [MediaExtractor] + [MediaCodec] to PCM,
 * applies optional [SonicAudioProcessor] + [LofiReverbAudioProcessor] vibe effects,
 * prepends an ID3v2.3 metadata & cover-art tag, and encodes true CBR MP3 frames via [Mp3PcmEncoder].
 */
object Mp3ExportPipeline {

    private const val CODEC_TIMEOUT_US = 10_000L

    suspend fun exportToMp3(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        bitrateKbps: Int,
        vibe: AudioVibeState,
        id3TagBytes: ByteArray,
        onProgress: (Int) -> Unit,
    ) {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: Mp3PcmEncoder? = null
        var outputStream: BufferedOutputStream? = null

        try {
            extractor.setDataSource(context, sourceUri, null)
            val audioTrackIndex = findAudioTrackIndex(extractor)
            if (audioTrackIndex < 0) {
                throw IOException("No audio track found in this file.")
            }
            extractor.selectTrack(audioTrackIndex)

            val trackFormat = extractor.getTrackFormat(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME)
                ?: throw IOException("Audio format could not be identified.")
            val durationUs = if (trackFormat.containsKey(MediaFormat.KEY_DURATION)) {
                trackFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(0L)
            } else {
                0L
            }

            var sampleRate = trackFormat.integerOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44100)
            var rawChannels = trackFormat.integerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 2)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            decoder = MediaCodec.createDecoderByType(mime).apply {
                configure(trackFormat, null, null, 0)
                start()
            }

            outputStream = BufferedOutputStream(FileOutputStream(outputFile), 64 * 1024)
            if (id3TagBytes.isNotEmpty()) {
                outputStream.write(id3TagBytes)
            }

            val processors = buildProcessors(vibe)
            var processorsConfigured = false
            var normChannels = normalizeChannels(rawChannels)

            fun ensureConfigured(rate: Int, ch: Int, encoding: Int) {
                val targetChannels = normalizeChannels(ch)
                if (encoder != null &&
                    sampleRate == rate &&
                    normChannels == targetChannels &&
                    pcmEncoding == encoding
                ) {
                    return
                }
                sampleRate = rate.coerceIn(8000, 192000)
                normChannels = targetChannels
                pcmEncoding = encoding

                if (processors.isNotEmpty() && !processorsConfigured) {
                    var format = AudioProcessor.AudioFormat(sampleRate, normChannels, C.ENCODING_PCM_16BIT)
                    for (processor in processors) {
                        format = processor.configure(format)
                        processor.flush()
                    }
                    processorsConfigured = true
                }
                if (encoder == null) {
                    encoder = Mp3PcmEncoder(sampleRate, normChannels, bitrateKbps)
                }
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var lastReportedPercent = -1

            while (!sawOutputEos) {
                coroutineContext.ensureActive()

                if (!sawInputEos) {
                    val inIndex = decoder.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIndex >= 0) {
                        val inputBuf = decoder.getInputBuffer(inIndex)
                        val sampleSize = if (inputBuf != null) extractor.readSampleData(inputBuf, 0) else -1
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            val pts = extractor.sampleTime.coerceAtLeast(0L)
                            decoder.queueInputBuffer(inIndex, 0, sampleSize, pts, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIndex = decoder.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = decoder.outputFormat
                        val outRate = outFormat.integerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        val outCh = outFormat.integerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, rawChannels)
                        val outEnc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            outFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            outFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        } else {
                            AudioFormat.ENCODING_PCM_16BIT
                        }
                        rawChannels = outCh
                        ensureConfigured(outRate, outCh, outEnc)
                    }

                    outIndex >= 0 -> {
                        val outBuf = decoder.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0 &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                        ) {
                            ensureConfigured(sampleRate, rawChannels, pcmEncoding)
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)

                            val pcm16 = toNormalizedPcm16(outBuf, rawChannels, pcmEncoding)
                            val activeEncoder = encoder
                            val stream = outputStream
                            if (activeEncoder != null && stream != null) {
                                if (processors.isEmpty()) {
                                    activeEncoder.encodePcm16(pcm16, pcm16.size, stream)
                                } else {
                                    feedProcessors(pcm16, processors, activeEncoder, stream)
                                }
                            }

                            if (durationUs > 0L) {
                                val pct = ((bufferInfo.presentationTimeUs * 98L) / durationUs).toInt().coerceIn(0, 98)
                                if (pct != lastReportedPercent) {
                                    lastReportedPercent = pct
                                    onProgress(pct)
                                }
                            }
                        }

                        decoder.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            val finalEncoder = encoder
            val finalStream = outputStream
            if (finalEncoder != null && finalStream != null) {
                if (processorsConfigured && processors.isNotEmpty()) {
                    drainEndOfStreamProcessors(processors, finalEncoder, finalStream)
                }
                finalEncoder.finish(finalStream)
            }
            onProgress(100)
        } finally {
            runCatching { encoder?.close() }
            runCatching { outputStream?.close() }
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun buildProcessors(vibe: AudioVibeState): List<AudioProcessor> = buildList {
        if (abs(vibe.effectiveSpeed - 1f) > 0.005f || abs(vibe.effectivePitch - 1f) > 0.005f) {
            add(
                SonicAudioProcessor().apply {
                    setSpeed(vibe.effectiveSpeed)
                    setPitch(vibe.effectivePitch)
                },
            )
        }
        if (vibe.reverb > 0.005f || vibe.warmth > 0.005f) {
            add(
                LofiReverbAudioProcessor().apply {
                    setImmediateSmoothing(true)
                    updateTargets(reverb = vibe.reverb, warmth = vibe.warmth)
                },
            )
        }
    }

    private fun feedProcessors(
        pcm16Bytes: ByteArray,
        processors: List<AudioProcessor>,
        encoder: Mp3PcmEncoder,
        stream: BufferedOutputStream,
    ) {
        val inputBuffer = ByteBuffer.wrap(pcm16Bytes).order(ByteOrder.LITTLE_ENDIAN)
        processChain(inputBuffer, processors, index = 0, encoder = encoder, stream = stream)
    }

    private fun drainEndOfStreamProcessors(
        processors: List<AudioProcessor>,
        encoder: Mp3PcmEncoder,
        stream: BufferedOutputStream,
    ) {
        for (i in processors.indices) {
            processors[i].queueEndOfStream()
            drainProcessorFrom(processors, i, encoder, stream)
        }
    }

    private fun processChain(
        input: ByteBuffer,
        processors: List<AudioProcessor>,
        index: Int,
        encoder: Mp3PcmEncoder,
        stream: BufferedOutputStream,
    ) {
        if (index >= processors.size) {
            writeBufferToEncoder(input, encoder, stream)
            return
        }
        val current = processors[index]
        while (input.hasRemaining()) {
            current.queueInput(input)
            drainProcessorFrom(processors, index, encoder, stream)
        }
    }

    private fun drainProcessorFrom(
        processors: List<AudioProcessor>,
        index: Int,
        encoder: Mp3PcmEncoder,
        stream: BufferedOutputStream,
    ) {
        val current = processors[index]
        while (true) {
            val out = current.output
            if (!out.hasRemaining()) break
            if (index + 1 < processors.size) {
                processChain(out, processors, index + 1, encoder, stream)
            } else {
                writeBufferToEncoder(out, encoder, stream)
            }
        }
    }

    private fun writeBufferToEncoder(
        buffer: ByteBuffer,
        encoder: Mp3PcmEncoder,
        stream: BufferedOutputStream,
    ) {
        val remaining = buffer.remaining()
        if (remaining <= 0) return
        val bytes = ByteArray(remaining)
        buffer.get(bytes)
        encoder.encodePcm16(bytes, bytes.size, stream)
    }

    private fun toNormalizedPcm16(
        src: ByteBuffer,
        rawChannels: Int,
        pcmEncoding: Int,
    ): ByteArray {
        val ordered = src.slice().order(ByteOrder.LITTLE_ENDIAN)
        val ch = rawChannels.coerceAtLeast(1)

        if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
            val totalFloats = ordered.remaining() / 4
            val frames = totalFloats / ch
            val outCh = normalizeChannels(ch)
            val out = ByteArray(frames * outCh * 2)
            var outPos = 0

            for (f in 0 until frames) {
                if (ch == 1) {
                    val s = floatToShort(ordered.getFloat())
                    writeShortLe(out, outPos, s)
                    outPos += 2
                } else {
                    val c0 = ordered.getFloat()
                    val c1 = ordered.getFloat()
                    var l = c0
                    var r = c1
                    if (ch >= 3) {
                        val center = ordered.getFloat() * 0.707f
                        l += center
                        r += center
                    }
                    for (extra in 3 until ch) {
                        val surround = ordered.getFloat() * 0.5f
                        if (extra % 2 == 1) l += surround else r += surround
                    }
                    writeShortLe(out, outPos, floatToShort(l))
                    writeShortLe(out, outPos + 2, floatToShort(r))
                    outPos += 4
                }
            }
            return out
        }

        // Fast path: 16-bit mono or stereo already matches encoder format
        if (ch <= 2) {
            val bytes = ByteArray(ordered.remaining())
            ordered.get(bytes)
            return bytes
        }

        // Downmix >2 channels 16-bit PCM to stereo
        val totalShorts = ordered.remaining() / 2
        val frames = totalShorts / ch
        val out = ByteArray(frames * 4)
        var outPos = 0
        for (f in 0 until frames) {
            var l = ordered.getShort() / 32768f
            var r = ordered.getShort() / 32768f
            if (ch >= 3) {
                val center = (ordered.getShort() / 32768f) * 0.707f
                l += center
                r += center
            }
            for (extra in 3 until ch) {
                val surround = (ordered.getShort() / 32768f) * 0.5f
                if (extra % 2 == 1) l += surround else r += surround
            }
            writeShortLe(out, outPos, floatToShort(l))
            writeShortLe(out, outPos + 2, floatToShort(r))
            outPos += 4
        }
        return out
    }

    private fun normalizeChannels(channels: Int): Int =
        if (channels <= 1) 1 else 2

    private fun floatToShort(sample: Float): Short =
        (sample.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()

    private fun writeShortLe(dst: ByteArray, index: Int, value: Short) {
        val v = value.toInt()
        dst[index] = (v and 0xFF).toByte()
        dst[index + 1] = ((v ushr 8) and 0xFF).toByte()
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith("audio/")) return i
        }
        return -1
    }

    private fun MediaFormat.integerOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default
}