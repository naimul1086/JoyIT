@file:OptIn(UnstableApi::class)

package com.example.joyit.service.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Audiophile 64-bit Double AudioProcessor inspired by Poweramp's DVC/DSP engine.
 *
 * Signal chain (all computed in IEEE-754 Double precision):
 *   1. Preamp / Auto-Headroom (smoothed linear gain)
 *   2. 10-Band Parametric EQ (RBJ Transposed Direct Form II biquads, smoothed coefs)
 *   3. Tone Shelves (Bass 90 Hz Low-Shelf & Treble 10 kHz High-Shelf)
 *   4. Bauer BS2B Crossfeed (headphone natural speaker imaging)
 *   5. Mid-Side Stereo Width + Equal-Power L/R Balance
 *   6. Lookahead True-Peak Limiter (2.5 ms ring buffer, -0.3 dBFS ceiling)
 *   7. Optional TPDF Dither on 16-bit / 24-bit integer output
 *
 * When [bitPerfectMode] is true (or all DSP controls are neutral), performs a
 * zero-modification passthrough copy so every bit reaches the AudioSink untouched.
 */
class HiResAudioProcessor : BaseAudioProcessor() {

    private val configLock = Any()

    @Volatile private var pendingState: HiResAudioState = HiResAudioState()
    @Volatile private var configRevision: Int = 0
    @Volatile private var externalBypass: Boolean = false
    @Volatile private var onDecodedFormat: ((sampleRateHz: Int, bitDepth: Int, isFloat: Boolean, channels: Int) -> Unit)? = null

    private var appliedRevision: Int = -1
    private var configuredRate: Int = 0
    private var configuredChannels: Int = 0

    // Snapshot of active parameters on the audio thread
    private var activeState: HiResAudioState = HiResAudioState()

    // Smoothed linear preamp & balance/width
    private var currentPreampGain: Double = 1.0
    private var targetPreampGain: Double = 1.0
    private var currentWidth: Double = 1.0
    private var targetWidth: Double = 1.0
    private var currentGainL: Double = 1.0
    private var targetGainL: Double = 1.0
    private var currentGainR: Double = 1.0
    private var targetGainR: Double = 1.0

    // 10-band parametric EQ + 2 dedicated tone shelves (per channel)
    private var eqFilters: Array<Array<Biquad64>> = emptyArray()
    private var bassToneFilters: Array<Biquad64> = emptyArray()
    private var trebleToneFilters: Array<Biquad64> = emptyArray()

    // Bauer BS2B crossfeed state (stereo only)
    private var bs2bEnabled: Boolean = false
    private var bs2bLpCoef: Double = 0.0
    private var bs2bFeedGain: Double = 0.0
    private var bs2bDirectGain: Double = 1.0
    private var bs2bLpL: Double = 0.0
    private var bs2bLpR: Double = 0.0

    // Lookahead true-peak limiter ring buffer
    private var limiterDelayBuf: Array<DoubleArray> = emptyArray()
    private var limiterIndex: Int = 0
    private var limiterSize: Int = 0
    private var limiterEnv: Double = 0.0
    private var limiterGain: Double = 1.0
    private var limiterAttackCoef: Double = 0.0
    private var limiterReleaseCoef: Double = 0.0
    private val limiterCeiling: Double = 0.96605 // -0.3 dBFS

    // Independent TPDF dither generators per channel (decorrelated)
    private var ditherGenerators: Array<TpdfDither> = emptyArray()
    private var frameScratch: DoubleArray = DoubleArray(2)

    // Lock-free live peak/GR meter (written on audio thread, read on UI poll)
    @Volatile private var meterPeakLDb: Float = -60f
    @Volatile private var meterPeakRDb: Float = -60f
    @Volatile private var meterPeakHoldDb: Float = -60f
    @Volatile private var meterLimiterGrDb: Float = 0f
    @Volatile private var meterClipDetected: Boolean = false
    private var holdDecayPeakDb: Double = -60.0
    private var holdAgeSamples: Long = 0L

    fun updateState(state: HiResAudioState) {
        synchronized(configLock) {
            pendingState = state
            configRevision++
        }
    }

    /** Temporarily bypasses processing (e.g., when playing video with active picture). */
    fun setExternalBypass(bypass: Boolean) {
        externalBypass = bypass
    }

    fun setDecodedFormatListener(
        listener: ((sampleRateHz: Int, bitDepth: Int, isFloat: Boolean, channels: Int) -> Unit)?,
    ) {
        onDecodedFormat = listener
    }

    fun readMeterSnapshot(): HiResMeterState = HiResMeterState(
        peakLeftDb = meterPeakLDb,
        peakRightDb = meterPeakRDb,
        peakHoldDb = meterPeakHoldDb,
        limiterGrDb = meterLimiterGrDb,
        clipDetected = meterClipDetected,
    )

    fun resetPeakHold() {
        holdDecayPeakDb = -60.0
        holdAgeSamples = 0L
        meterPeakHoldDb = -60f
        meterClipDetected = false
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!PcmSampleCodec.isSupportedEncoding(inputAudioFormat.encoding)) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.sampleRate <= 0 || inputAudioFormat.channelCount <= 0) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        allocateForFormat(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        syncConfigIfNeeded(forceSnap = true)
        onDecodedFormat?.invoke(
            inputAudioFormat.sampleRate,
            PcmSampleCodec.bitDepth(inputAudioFormat.encoding),
            inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT,
            inputAudioFormat.channelCount,
        )
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        syncConfigIfNeeded(forceSnap = false)

        val state = activeState
        val isBitPerfect = externalBypass || state.bitPerfectMode
        val dspNeeded = !isBitPerfect && (
                state.hasActiveDsp ||
                        abs(currentPreampGain - 1.0) > 1e-4 ||
                        abs(currentWidth - 1.0) > 1e-3 ||
                        abs(currentGainL - 1.0) > 1e-3 ||
                        abs(currentGainR - 1.0) > 1e-3
                )

        val format = inputAudioFormat
        val encoding = format.encoding
        val applyDither = !isBitPerfect &&
                state.ditherEnabled &&
                (encoding == C.ENCODING_PCM_16BIT || encoding == C.ENCODING_PCM_24BIT) &&
                dspNeeded

        val out = replaceOutputBuffer(remaining)
        out.order(ByteOrder.LITTLE_ENDIAN)

        if (!dspNeeded) {
            // Pure bit-exact passthrough (zero math, zero rounding, zero dithering)
            val peekPos = inputBuffer.position()
            val prevOrd = inputBuffer.order()
            if (prevOrd != ByteOrder.LITTLE_ENDIAN) inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
            peekPassthroughLevels(inputBuffer, encoding, format.channelCount.coerceAtLeast(1), remaining)
            inputBuffer.order(prevOrd)
            inputBuffer.position(peekPos)
            out.put(inputBuffer)
            out.flip()
            return
        }

        val inputLe = inputBuffer.order() == ByteOrder.LITTLE_ENDIAN
        val prevOrder = inputBuffer.order()
        if (!inputLe) inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val channels = format.channelCount.coerceAtLeast(1)
        val bps = PcmSampleCodec.bytesPerSample(encoding)
        val frameBytes = channels * bps
        val frames = remaining / frameBytes
        val buf = if (frameScratch.size >= channels) frameScratch else DoubleArray(channels).also { frameScratch = it }
        val useLimiter = state.limiterEnabled && limiterSize > 0
        val useEq = state.eqEnabled
        val useBass = abs(state.toneBassDb) > 0.05f
        val useTreble = abs(state.toneTrebleDb) > 0.05f
        val useCrossfeed = bs2bEnabled && channels >= 2
        val coefSmooth = 0.0025
        var blockMaxL = 0.0
        var blockMaxR = 0.0
        var blockMinLimGain = 1.0
        var blockClipped = false

        for (f in 0 until frames) {
            currentPreampGain += (targetPreampGain - currentPreampGain) * 0.004
            currentWidth += (targetWidth - currentWidth) * 0.004
            currentGainL += (targetGainL - currentGainL) * 0.004
            currentGainR += (targetGainR - currentGainR) * 0.004

            for (ch in 0 until channels) {
                var s = PcmSampleCodec.readSampleDouble(inputBuffer, encoding) * currentPreampGain

                if (useEq && ch < eqFilters.size) {
                    val chain = eqFilters[ch]
                    for (b in chain.indices) {
                        val filter = chain[b]
                        filter.smoothTowardTarget(coefSmooth)
                        s = filter.process(s)
                    }
                }
                if (useBass && ch < bassToneFilters.size) {
                    val fBass = bassToneFilters[ch]
                    fBass.smoothTowardTarget(coefSmooth)
                    s = fBass.process(s)
                }
                if (useTreble && ch < trebleToneFilters.size) {
                    val fTreb = trebleToneFilters[ch]
                    fTreb.smoothTowardTarget(coefSmooth)
                    s = fTreb.process(s)
                }
                buf[ch] = s
            }

            if (useCrossfeed) {
                val l = buf[0]
                val r = buf[1]
                // Low-pass filtered cross-channel feed (Bauer BS2B topology)
                bs2bLpL = bs2bLpL * bs2bLpCoef + l * (1.0 - bs2bLpCoef)
                bs2bLpR = bs2bLpR * bs2bLpCoef + r * (1.0 - bs2bLpCoef)
                buf[0] = l * bs2bDirectGain + bs2bLpR * bs2bFeedGain
                buf[1] = r * bs2bDirectGain + bs2bLpL * bs2bFeedGain
            }

            if (channels >= 2 && (abs(currentWidth - 1.0) > 1e-4 || abs(currentGainL - 1.0) > 1e-4 || abs(currentGainR - 1.0) > 1e-4)) {
                val mid = (buf[0] + buf[1]) * 0.5
                val side = (buf[0] - buf[1]) * 0.5 * currentWidth
                buf[0] = (mid + side) * currentGainL
                buf[1] = (mid - side) * currentGainR
            }

            if (useLimiter) {
                var peak = 0.0
                for (ch in 0 until channels) {
                    val a = abs(buf[ch])
                    if (a > peak) peak = a
                }
                val envCoef = if (peak > limiterEnv) limiterAttackCoef else limiterReleaseCoef
                limiterEnv += (peak - limiterEnv) * envCoef

                val desiredGain = if (limiterEnv > limiterCeiling) {
                    limiterCeiling / limiterEnv
                } else {
                    1.0
                }
                val gainCoef = if (desiredGain < limiterGain) limiterAttackCoef else limiterReleaseCoef
                limiterGain += (desiredGain - limiterGain) * gainCoef

                val idx = limiterIndex
                for (ch in 0 until channels) {
                    val delayLine = limiterDelayBuf[ch]
                    val delayed = delayLine[idx]
                    delayLine[idx] = buf[ch]
                    // Final safety ceiling against any inter-sample overshoot
                    val rawOut = delayed * limiterGain
                    if (abs(rawOut) >= 0.999) blockClipped = true
                    val outSample = rawOut.coerceIn(-0.9999, 0.9999)
                    val absOut = abs(outSample)
                    if (ch == 0 && absOut > blockMaxL) blockMaxL = absOut
                    if ((ch == 1 || channels == 1) && absOut > blockMaxR) blockMaxR = absOut
                    val dither = if (applyDither && ch < ditherGenerators.size) ditherGenerators[ch] else null
                    PcmSampleCodec.writeSampleDouble(out, encoding, outSample, dither)
                }
                if (limiterGain < blockMinLimGain) blockMinLimGain = limiterGain
                limiterIndex = if (idx + 1 >= limiterSize) 0 else idx + 1
            } else {
                for (ch in 0 until channels) {
                    val rawOut = buf[ch]
                    if (abs(rawOut) >= 0.999) blockClipped = true
                    val outSample = rawOut.coerceIn(-0.9999, 0.9999)
                    val absOut = abs(outSample)
                    if (ch == 0 && absOut > blockMaxL) blockMaxL = absOut
                    if ((ch == 1 || channels == 1) && absOut > blockMaxR) blockMaxR = absOut
                    val dither = if (applyDither && ch < ditherGenerators.size) ditherGenerators[ch] else null
                    PcmSampleCodec.writeSampleDouble(out, encoding, outSample, dither)
                }
            }
        }

        val leftover = remaining - frames * frameBytes
        for (i in 0 until leftover) {
            out.put(inputBuffer.get())
        }
        if (!inputLe) inputBuffer.order(prevOrder)
        publishMeter(blockMaxL, blockMaxR, blockMinLimGain, blockClipped, frames)
        out.flip()
    }

    override fun onFlush() {
        resetDspState()
    }

    override fun onReset() {
        resetDspState()
        appliedRevision = -1
    }

    private fun syncConfigIfNeeded(forceSnap: Boolean) {
        val rev = configRevision
        if (rev == appliedRevision && !forceSnap) return
        val next = synchronized(configLock) {
            appliedRevision = configRevision
            pendingState
        }
        activeState = next

        val rate = configuredRate
        if (rate <= 0 || configuredChannels <= 0) return

        // Preamp gain (with auto-headroom)
        targetPreampGain = dbToLinear(next.effectivePreampDb.toDouble()).coerceIn(0.05, 2.0)

        // Stereo width & equal-power balance
        targetWidth = next.stereoWidth.toDouble().coerceIn(0.0, 1.6)
        val bal = next.balance.toDouble().coerceIn(-1.0, 1.0)
        // Pan law preserving constant loudness at center (0.0 -> 1.0 / 1.0)
        val angle = (bal + 1.0) * (PI / 4.0)
        targetGainL = (cos(angle) * sqrt(2.0)).coerceAtMost(1.0)
        targetGainR = (sin(angle) * sqrt(2.0)).coerceAtMost(1.0)

        if (forceSnap) {
            currentPreampGain = targetPreampGain
            currentWidth = targetWidth
            currentGainL = targetGainL
            currentGainR = targetGainR
        }

        // Update 10-band parametric EQ target coefficients
        val bands = next.bands
        for (ch in eqFilters.indices) {
            val chain = eqFilters[ch]
            for (b in chain.indices) {
                val band = bands.getOrNull(b) ?: continue
                val gainDb = if (next.eqEnabled) band.gainDb.toDouble().coerceIn(-15.0, 15.0) else 0.0
                val coefs = Biquad64.compute(
                    sampleRate = rate,
                    type = band.filterType,
                    freqHz = band.frequencyHz.toDouble(),
                    q = band.q.toDouble().coerceIn(0.3, 8.0),
                    gainDb = gainDb,
                )
                chain[b].setTarget(coefs, snap = forceSnap)
            }
        }

        // Dedicated tone shelves (Poweramp-style bass 90 Hz / treble 10 kHz)
        val bassCoefs = Biquad64.compute(rate, HiResEqFilterType.LOW_SHELF, 90.0, 0.707, next.toneBassDb.toDouble().coerceIn(-12.0, 12.0))
        val trebleCoefs = Biquad64.compute(rate, HiResEqFilterType.HIGH_SHELF, 10000.0, 0.707, next.toneTrebleDb.toDouble().coerceIn(-12.0, 12.0))
        for (ch in bassToneFilters.indices) {
            bassToneFilters[ch].setTarget(bassCoefs, snap = forceSnap)
            trebleToneFilters[ch].setTarget(trebleCoefs, snap = forceSnap)
        }

        // Bauer BS2B crossfeed coefficients
        val cf = next.crossfeed
        if (cf == CrossfeedPreset.OFF) {
            bs2bEnabled = false
            bs2bLpCoef = 0.0
            bs2bFeedGain = 0.0
            bs2bDirectGain = 1.0
        } else {
            bs2bEnabled = true
            val fc = cf.cutoffHz.coerceIn(200.0, rate * 0.25)
            bs2bLpCoef = exp(-2.0 * PI * fc / rate)
            val feedLin = dbToLinear(-cf.feedDb)
            // Normalize sum so center mono energy stays consistent
            val norm = 1.0 / (1.0 + feedLin * 0.55)
            bs2bDirectGain = norm
            bs2bFeedGain = feedLin * norm
        }
    }

    private fun allocateForFormat(sampleRate: Int, channels: Int) {
        if (configuredRate == sampleRate && configuredChannels == channels) return
        configuredRate = sampleRate
        configuredChannels = channels

        val bandCount = HIRES_EQ_FREQUENCIES_HZ.size
        eqFilters = Array(channels) { Array(bandCount) { Biquad64() } }
        bassToneFilters = Array(channels) { Biquad64() }
        trebleToneFilters = Array(channels) { Biquad64() }

        // 2.5 ms lookahead ring buffer scaled to actual sample rate (supports 8 kHz -> 384 kHz)
        limiterSize = (sampleRate * 0.0025).roundToInt().coerceIn(32, 2048)
        limiterDelayBuf = Array(channels) { DoubleArray(limiterSize) }
        limiterIndex = 0
        limiterEnv = 0.0
        limiterGain = 1.0
        limiterAttackCoef = 1.0 - exp(-1.0 / (0.0002 * sampleRate))
        limiterReleaseCoef = 1.0 - exp(-1.0 / (0.085 * sampleRate))

        ditherGenerators = Array(channels) { ch -> TpdfDither(seed = 0x5A3C_9E37 + ch * 0x1F12_3BB5) }
        frameScratch = DoubleArray(channels)
        resetDspState()
    }

    private fun resetDspState() {
        eqFilters.forEach { chain -> chain.forEach { it.resetState() } }
        bassToneFilters.forEach { it.resetState() }
        trebleToneFilters.forEach { it.resetState() }
        bs2bLpL = 0.0
        bs2bLpR = 0.0
        limiterDelayBuf.forEach { it.fill(0.0) }
        limiterIndex = 0
        limiterEnv = 0.0
        limiterGain = 1.0
    }

    private fun peekPassthroughLevels(
        buf: ByteBuffer,
        encoding: Int,
        channels: Int,
        remaining: Int,
    ) {
        val bps = PcmSampleCodec.bytesPerSample(encoding)
        val frameBytes = channels * bps
        if (frameBytes <= 0) return
        val frames = remaining / frameBytes
        if (frames <= 0) return
        var maxL = 0.0
        var maxR = 0.0
        var clipped = false
        for (f in 0 until frames) {
            for (ch in 0 until channels) {
                val a = abs(PcmSampleCodec.readSampleDouble(buf, encoding))
                if (a >= 0.999) clipped = true
                if (ch == 0 && a > maxL) maxL = a
                if ((ch == 1 || channels == 1) && a > maxR) maxR = a
            }
        }
        publishMeter(maxL, maxR, 1.0, clipped, frames)
    }

    private fun publishMeter(
        maxL: Double,
        maxR: Double,
        minLimGain: Double,
        clipped: Boolean,
        frames: Int,
    ) {
        val lDb = linearToDb(maxL)
        val rDb = linearToDb(maxR)
        val blockPeakDb = if (lDb > rDb) lDb else rDb
        val rate = configuredRate.coerceAtLeast(44100)
        if (blockPeakDb >= holdDecayPeakDb) {
            holdDecayPeakDb = blockPeakDb
            holdAgeSamples = 0L
        } else {
            holdAgeSamples += frames.toLong()
            // Hold peak for 1.2s, then decay smoothly (~16 dB/s)
            if (holdAgeSamples > (rate * 1.2).toLong()) {
                val decayDb = (frames.toDouble() / rate.toDouble()) * 16.0
                holdDecayPeakDb = (holdDecayPeakDb - decayDb).coerceAtLeast(blockPeakDb)
            }
        }
        meterPeakLDb = lDb.toFloat()
        meterPeakRDb = rDb.toFloat()
        meterPeakHoldDb = holdDecayPeakDb.toFloat()
        meterLimiterGrDb = if (minLimGain < 0.999) linearToDb(minLimGain).coerceIn(-24.0, 0.0).toFloat() else 0f
        if (clipped) meterClipDetected = true
    }

    private fun linearToDb(lin: Double): Double =
        if (lin <= 1e-4) -60.0 else (20.0 * log10(lin)).coerceIn(-60.0, 6.0)

    private fun dbToLinear(db: Double): Double = 10.0.pow(db / 20.0)

    private data class BiquadCoefs(
        val b0: Double = 1.0,
        val b1: Double = 0.0,
        val b2: Double = 0.0,
        val a1: Double = 0.0,
        val a2: Double = 0.0,
    )

    /**
     * 64-bit IEEE-754 Double Transposed Direct Form II Biquad filter.
     * Superior numeric stability at sub-bass frequencies (31 Hz / 62 Hz) at 96-384 kHz.
     */
    private class Biquad64 {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0

        private var tb0 = 1.0
        private var tb1 = 0.0
        private var tb2 = 0.0
        private var ta1 = 0.0
        private var ta2 = 0.0

        private var s1 = 0.0
        private var s2 = 0.0

        fun setTarget(coefs: BiquadCoefs, snap: Boolean) {
            tb0 = coefs.b0
            tb1 = coefs.b1
            tb2 = coefs.b2
            ta1 = coefs.a1
            ta2 = coefs.a2
            if (snap) {
                b0 = tb0; b1 = tb1; b2 = tb2; a1 = ta1; a2 = ta2
            }
        }

        fun smoothTowardTarget(k: Double) {
            if (abs(tb0 - b0) < 1e-8 && abs(tb1 - b1) < 1e-8 && abs(ta1 - a1) < 1e-8 && abs(ta2 - a2) < 1e-8) {
                b0 = tb0; b1 = tb1; b2 = tb2; a1 = ta1; a2 = ta2
                return
            }
            b0 += (tb0 - b0) * k
            b1 += (tb1 - b1) * k
            b2 += (tb2 - b2) * k
            a1 += (ta1 - a1) * k
            a2 += (ta2 - a2) * k
        }

        fun process(x: Double): Double {
            val y = b0 * x + s1
            val ns1 = b1 * x - a1 * y + s2
            val ns2 = b2 * x - a2 * y
            // Denormal / NaN guard
            s1 = if (ns1.isFinite() && abs(ns1) > 1e-30) ns1 else 0.0
            s2 = if (ns2.isFinite() && abs(ns2) > 1e-30) ns2 else 0.0
            return if (y.isFinite()) y else x
        }

        fun resetState() {
            s1 = 0.0
            s2 = 0.0
        }

        companion object {
            fun compute(
                sampleRate: Int,
                type: HiResEqFilterType,
                freqHz: Double,
                q: Double,
                gainDb: Double,
            ): BiquadCoefs {
                if (abs(gainDb) < 0.01) return BiquadCoefs()
                val safeFreq = freqHz.coerceIn(16.0, sampleRate * 0.44)
                val w0 = 2.0 * PI * safeFreq / sampleRate.toDouble()
                val cosW0 = cos(w0)
                val sinW0 = sin(w0)
                val alpha = sinW0 / (2.0 * q.coerceIn(0.25, 12.0))
                val a = 10.0.pow(gainDb / 40.0)

                return when (type) {
                    HiResEqFilterType.PEAKING -> {
                        val a0 = 1.0 + alpha / a
                        BiquadCoefs(
                            b0 = (1.0 + alpha * a) / a0,
                            b1 = (-2.0 * cosW0) / a0,
                            b2 = (1.0 - alpha * a) / a0,
                            a1 = (-2.0 * cosW0) / a0,
                            a2 = (1.0 - alpha / a) / a0,
                        )
                    }
                    HiResEqFilterType.LOW_SHELF -> {
                        val beta = 2.0 * sqrt(a) * alpha
                        val a0 = (a + 1.0) + (a - 1.0) * cosW0 + beta
                        BiquadCoefs(
                            b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + beta)) / a0,
                            b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
                            b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - beta)) / a0,
                            a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
                            a2 = ((a + 1.0) + (a - 1.0) * cosW0 - beta) / a0,
                        )
                    }
                    HiResEqFilterType.HIGH_SHELF -> {
                        val beta = 2.0 * sqrt(a) * alpha
                        val a0 = (a + 1.0) - (a - 1.0) * cosW0 + beta
                        BiquadCoefs(
                            b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + beta)) / a0,
                            b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
                            b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - beta)) / a0,
                            a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
                            a2 = ((a + 1.0) - (a - 1.0) * cosW0 - beta) / a0,
                        )
                    }
                }
            }
        }
    }
}