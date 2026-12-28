@file:OptIn(UnstableApi::class)

package com.example.joyit.service.playback

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.tanh

private const val VIBE_PREFS = "joyit_audio_vibe"
private const val KEY_PRESET = "preset"
private const val KEY_SPEED = "speed"
private const val KEY_PITCH_LOCK = "pitch_lock"
private const val KEY_REVERB = "reverb"
private const val KEY_WARMTH = "warmth"

enum class AudioVibePreset(
    val title: String,
    val subtitle: String,
    val fileTag: String,
    val speed: Float,
    val pitchLock: Boolean,
    val reverb: Float,
    val warmth: Float,
) {
    NORMAL("Normal", "Original studio sound", "JoyIT", 1.00f, true, 0.00f, 0.00f),
    SLOWED_REVERB("Slowed + Reverb", "Dreamy slowed & hall", "JoyITSlowed", 0.85f, true, 0.62f, 0.24f),
    LOFI_CHILL("Lo-fi Chill", "Warm vinyl & cozy room", "JoyITLofi", 0.88f, true, 0.42f, 0.72f),
    DEEP_SLOWED("Deep Slowed", "Late-night deep echo", "JoyITDeepSlowed", 0.77f, true, 0.78f, 0.40f),
    HALL_REVERB("Hall Reverb", "1.0x with lush space", "JoyITReverb", 1.00f, true, 0.66f, 0.16f),
    SPED_UP("Sped Up", "Nightcore / Reels vibe", "JoyITSpedUp", 1.16f, true, 0.14f, 0.00f),
    CUSTOM("Custom", "Your fine-tuned mix", "JoyITCustom", 0.85f, true, 0.50f, 0.30f),
}

data class AudioVibeState(
    val preset: AudioVibePreset = AudioVibePreset.NORMAL,
    val speed: Float = 1.0f,
    val pitchLock: Boolean = true,
    val reverb: Float = 0f,
    val warmth: Float = 0f,
) {
    val effectiveSpeed: Float get() = speed.coerceIn(0.60f, 1.40f)
    val effectivePitch: Float get() = if (pitchLock) effectiveSpeed else 1.0f
    val isActive: Boolean
        get() = preset != AudioVibePreset.NORMAL ||
                abs(effectiveSpeed - 1.0f) > 0.005f ||
                reverb > 0.005f ||
                warmth > 0.005f

    companion object {
        fun forPreset(preset: AudioVibePreset): AudioVibeState = AudioVibeState(
            preset = preset,
            speed = preset.speed,
            pitchLock = preset.pitchLock,
            reverb = preset.reverb,
            warmth = preset.warmth,
        )
    }
}

@Singleton
class AudioVibeManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(VIBE_PREFS, Context.MODE_PRIVATE)
    val processor: LofiReverbAudioProcessor = LofiReverbAudioProcessor()

    private val _state = MutableStateFlow(loadSaved())
    val state: StateFlow<AudioVibeState> = _state.asStateFlow()

    init {
        syncProcessor(_state.value)
    }

    fun selectPreset(preset: AudioVibePreset) {
        if (preset == AudioVibePreset.CUSTOM) return
        update(AudioVibeState.forPreset(preset))
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.65f, 1.35f)
        updateCustom(_state.value.copy(speed = clamped))
    }

    fun setPitchLock(locked: Boolean) {
        updateCustom(_state.value.copy(pitchLock = locked))
    }

    fun setReverb(reverb: Float) {
        updateCustom(_state.value.copy(reverb = reverb.coerceIn(0f, 1f)))
    }

    fun setWarmth(warmth: Float) {
        updateCustom(_state.value.copy(warmth = warmth.coerceIn(0f, 1f)))
    }

    fun reset() {
        selectPreset(AudioVibePreset.NORMAL)
    }

    fun setBypassed(bypassed: Boolean) {
        processor.setBypassed(bypassed)
    }

    fun setBitPerfectBypass(bypassed: Boolean) {
        processor.setBitPerfectBypass(bypassed)
    }

    fun clearTail() {
        processor.requestClearTail()
    }

    private fun updateCustom(candidate: AudioVibeState) {
        val isFlat = abs(candidate.speed - 1.0f) <= 0.005f &&
                candidate.reverb <= 0.005f &&
                candidate.warmth <= 0.005f
        val next = if (isFlat) {
            AudioVibeState(
                preset = AudioVibePreset.NORMAL,
                speed = 1.0f,
                pitchLock = candidate.pitchLock,
                reverb = 0f,
                warmth = 0f,
            )
        } else {
            candidate.copy(preset = AudioVibePreset.CUSTOM)
        }
        update(next)
    }

    private fun update(next: AudioVibeState) {
        _state.value = next
        syncProcessor(next)
        prefs.edit()
            .putString(KEY_PRESET, next.preset.name)
            .putFloat(KEY_SPEED, next.speed)
            .putBoolean(KEY_PITCH_LOCK, next.pitchLock)
            .putFloat(KEY_REVERB, next.reverb)
            .putFloat(KEY_WARMTH, next.warmth)
            .apply()
    }

    private fun syncProcessor(state: AudioVibeState) {
        processor.updateTargets(reverb = state.reverb, warmth = state.warmth)
    }

    private fun loadSaved(): AudioVibeState {
        val presetName = prefs.getString(KEY_PRESET, AudioVibePreset.NORMAL.name)
        val preset = runCatching { AudioVibePreset.valueOf(presetName ?: "") }
            .getOrDefault(AudioVibePreset.NORMAL)
        val speed = prefs.getFloat(KEY_SPEED, preset.speed).coerceIn(0.65f, 1.35f)
        val pitchLock = prefs.getBoolean(KEY_PITCH_LOCK, preset.pitchLock)
        val reverb = prefs.getFloat(KEY_REVERB, preset.reverb).coerceIn(0f, 1f)
        val warmth = prefs.getFloat(KEY_WARMTH, preset.warmth).coerceIn(0f, 1f)
        return AudioVibeState(
            preset = preset,
            speed = speed,
            pitchLock = pitchLock,
            reverb = reverb,
            warmth = warmth,
        )
    }
}

/**
 * Pure-Kotlin real-time & offline PCM processor:
 * - Warm 2-stage low-pass + soft saturation for authentic Lo-fi tape/vinyl tone
 * - 6 parallel lowpass-damped comb filters + 2 series all-pass diffusers for lush stereo Reverb
 */
class LofiReverbAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var targetReverb: Float = 0f

    @Volatile
    private var targetWarmth: Float = 0f

    @Volatile
    private var bypassed: Boolean = false

    @Volatile
    private var bitPerfectBypass: Boolean = false

    @Volatile
    private var immediateSmoothing: Boolean = false

    @Volatile
    private var clearRequested: Boolean = false

    private var currentReverb: Float = 0f
    private var currentWarmth: Float = 0f
    private var configuredRate: Int = 0

    private val baseCombDelaysL = intArrayOf(1116, 1237, 1356, 1471, 1557, 1647)
    private val baseCombDelaysR = intArrayOf(1139, 1260, 1379, 1494, 1580, 1670)
    private val baseApDelaysL = intArrayOf(556, 441)
    private val baseApDelaysR = intArrayOf(579, 464)

    private var combBufL = Array(6) { FloatArray(1116) }
    private var combBufR = Array(6) { FloatArray(1139) }
    private var combIdxL = IntArray(6)
    private var combIdxR = IntArray(6)
    private var combFiltL = FloatArray(6)
    private var combFiltR = FloatArray(6)

    private var apBufL = Array(2) { FloatArray(556) }
    private var apBufR = Array(2) { FloatArray(579) }
    private var apIdxL = IntArray(2)
    private var apIdxR = IntArray(2)

    private var lp1L = 0f
    private var lp2L = 0f
    private var lp1R = 0f
    private var lp2R = 0f

    fun updateTargets(reverb: Float, warmth: Float) {
        targetReverb = reverb.coerceIn(0f, 1f)
        targetWarmth = warmth.coerceIn(0f, 1f)
        if (immediateSmoothing) {
            currentReverb = targetReverb
            currentWarmth = targetWarmth
        }
    }

    /** Offline export sets this true so effects apply cleanly from the very first sample. */
    fun setImmediateSmoothing(immediate: Boolean) {
        immediateSmoothing = immediate
        if (immediate) {
            currentReverb = targetReverb
            currentWarmth = targetWarmth
        }
    }

    fun setBypassed(bypass: Boolean) {
        bypassed = bypass
    }

    fun setBitPerfectBypass(bypass: Boolean) {
        bitPerfectBypass = bypass
    }

    fun requestClearTail() {
        clearRequested = true
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!PcmSampleCodec.isSupportedEncoding(inputAudioFormat.encoding)) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.sampleRate <= 0 || inputAudioFormat.channelCount <= 0) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        ensureBuffers(inputAudioFormat.sampleRate)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        if (clearRequested) {
            clearRequested = false
            zeroBuffers()
        }

        val skip = bypassed || bitPerfectBypass
        val effTargetReverb = if (skip) 0f else targetReverb
        val effTargetWarmth = if (skip) 0f else targetWarmth
        if (immediateSmoothing) {
            currentReverb = effTargetReverb
            currentWarmth = effTargetWarmth
        }

        val isSilent = effTargetReverb < 0.0005f &&
                effTargetWarmth < 0.0005f &&
                currentReverb < 0.0005f &&
                currentWarmth < 0.0005f

        val out = replaceOutputBuffer(remaining)
        if (isSilent) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val format = inputAudioFormat
        val channels = format.channelCount
        val rate = format.sampleRate.coerceAtLeast(8000)

        when (format.encoding) {
            C.ENCODING_PCM_16BIT -> process16Bit(inputBuffer, out, remaining, channels, rate, effTargetReverb, effTargetWarmth)
            C.ENCODING_PCM_FLOAT -> processFloat(inputBuffer, out, remaining, channels, rate, effTargetReverb, effTargetWarmth)
            C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT -> processHiResInt(
                inputBuffer, out, remaining, channels, rate, format.encoding, effTargetReverb, effTargetWarmth,
            )
        }
        out.flip()
    }

    override fun onReset() {
        zeroBuffers()
        if (!immediateSmoothing) {
            currentReverb = 0f
            currentWarmth = 0f
        }
    }

    private fun process16Bit(
        input: ByteBuffer,
        out: ByteBuffer,
        remaining: Int,
        channels: Int,
        rate: Int,
        goalReverb: Float,
        goalWarmth: Float,
    ) {
        val bytesPerFrame = channels * 2
        val frames = remaining / bytesPerFrame
        val dt = 1.0f / rate.toFloat()

        for (f in 0 until frames) {
            stepSmoothing(goalReverb, goalWarmth)
            val lpAlpha = computeLowPassAlpha(currentWarmth, dt)

            if (channels == 1) {
                val sample = input.getShort() / 32768f
                val processed = processStereoPair(sample, sample, lpAlpha, monoMix = true)
                out.putShort(toShortPcm(processed))
            } else {
                val inL = input.getShort() / 32768f
                val inR = input.getShort() / 32768f
                val (outL, outR) = processStereoPairResult(inL, inR, lpAlpha)
                out.putShort(toShortPcm(outL))
                out.putShort(toShortPcm(outR))
                for (ch in 2 until channels) {
                    val extra = input.getShort() / 32768f
                    out.putShort(toShortPcm(extra * (1f - currentReverb * 0.25f)))
                }
            }
        }

        val leftover = remaining - frames * bytesPerFrame
        for (i in 0 until leftover) {
            out.put(input.get())
        }
    }

    private fun processFloat(
        input: ByteBuffer,
        out: ByteBuffer,
        remaining: Int,
        channels: Int,
        rate: Int,
        goalReverb: Float,
        goalWarmth: Float,
    ) {
        val bytesPerFrame = channels * 4
        val frames = remaining / bytesPerFrame
        val dt = 1.0f / rate.toFloat()

        for (f in 0 until frames) {
            stepSmoothing(goalReverb, goalWarmth)
            val lpAlpha = computeLowPassAlpha(currentWarmth, dt)

            if (channels == 1) {
                val sample = input.getFloat()
                val processed = processStereoPair(sample, sample, lpAlpha, monoMix = true)
                out.putFloat(processed.coerceIn(-0.999f, 0.999f))
            } else {
                val inL = input.getFloat()
                val inR = input.getFloat()
                val (outL, outR) = processStereoPairResult(inL, inR, lpAlpha)
                out.putFloat(outL.coerceIn(-0.999f, 0.999f))
                out.putFloat(outR.coerceIn(-0.999f, 0.999f))
                for (ch in 2 until channels) {
                    val extra = input.getFloat()
                    out.putFloat((extra * (1f - currentReverb * 0.25f)).coerceIn(-0.999f, 0.999f))
                }
            }
        }

        val leftover = remaining - frames * bytesPerFrame
        for (i in 0 until leftover) {
            out.put(input.get())
        }
    }

    private fun processHiResInt(
        input: ByteBuffer,
        out: ByteBuffer,
        remaining: Int,
        channels: Int,
        rate: Int,
        encoding: Int,
        goalReverb: Float,
        goalWarmth: Float,
    ) {
        val bps = PcmSampleCodec.bytesPerSample(encoding)
        val bytesPerFrame = channels * bps
        val frames = remaining / bytesPerFrame
        val dt = 1.0f / rate.toFloat()

        for (f in 0 until frames) {
            stepSmoothing(goalReverb, goalWarmth)
            val lpAlpha = computeLowPassAlpha(currentWarmth, dt)

            if (channels == 1) {
                val sample = PcmSampleCodec.readSampleDouble(input, encoding).toFloat()
                val processed = processStereoPair(sample, sample, lpAlpha, monoMix = true)
                PcmSampleCodec.writeSampleDouble(out, encoding, processed.toDouble(), null)
            } else {
                val inL = PcmSampleCodec.readSampleDouble(input, encoding).toFloat()
                val inR = PcmSampleCodec.readSampleDouble(input, encoding).toFloat()
                val (outL, outR) = processStereoPairResult(inL, inR, lpAlpha)
                PcmSampleCodec.writeSampleDouble(out, encoding, outL.toDouble(), null)
                PcmSampleCodec.writeSampleDouble(out, encoding, outR.toDouble(), null)
                for (ch in 2 until channels) {
                    val extra = PcmSampleCodec.readSampleDouble(input, encoding).toFloat()
                    PcmSampleCodec.writeSampleDouble(out, encoding, (extra * (1f - currentReverb * 0.25f)).toDouble(), null)
                }
            }
        }

        val leftover = remaining - frames * bytesPerFrame
        for (i in 0 until leftover) {
            out.put(input.get())
        }
    }

    private fun stepSmoothing(goalReverb: Float, goalWarmth: Float) {
        if (immediateSmoothing) {
            currentReverb = goalReverb
            currentWarmth = goalWarmth
        } else {
            currentReverb += (goalReverb - currentReverb) * 0.0025f
            currentWarmth += (goalWarmth - currentWarmth) * 0.0025f
        }
    }

    private fun computeLowPassAlpha(warmth: Float, dt: Float): Float {
        if (warmth <= 0.005f) return 1.0f
        val cutoffHz = 17500f * exp(-2.02f * warmth)
        val rc = 1.0f / (2.0f * PI.toFloat() * cutoffHz)
        return (dt / (rc + dt)).coerceIn(0.02f, 1.0f)
    }

    private fun processStereoPair(inL: Float, inR: Float, lpAlpha: Float, monoMix: Boolean): Float {
        val (l, r) = processStereoPairResult(inL, inR, lpAlpha)
        return if (monoMix) (l + r) * 0.5f else l
    }

    private fun processStereoPairResult(rawL: Float, rawR: Float, lpAlpha: Float): Pair<Float, Float> {
        var dryL = rawL
        var dryR = rawR

        if (currentWarmth > 0.005f) {
            lp1L += lpAlpha * (dryL - lp1L)
            lp2L += lpAlpha * (lp1L - lp2L)
            lp1R += lpAlpha * (dryR - lp1R)
            lp2R += lpAlpha * (lp1R - lp2R)

            val blend = (currentWarmth * 1.15f).coerceIn(0f, 1f)
            val drive = 1f + currentWarmth * 0.35f
            val satL = tanh(lp2L * drive) / drive
            val satR = tanh(lp2R * drive) / drive
            dryL = dryL * (1f - blend) + satL * blend
            dryR = dryR * (1f - blend) + satR * blend
        } else {
            lp1L = dryL
            lp2L = dryL
            lp1R = dryR
            lp2R = dryR
        }

        if (currentReverb <= 0.002f) {
            return dryL to dryR
        }

        val monoIn = (dryL + dryR) * 0.5f * 0.16f
        val feedback = 0.72f + currentReverb * 0.16f
        val damp = 0.28f + currentWarmth * 0.36f
        val dampInv = 1f - damp

        var wetL = 0f
        var wetR = 0f

        for (c in 0 until 6) {
            val bufL = combBufL[c]
            val idxL = combIdxL[c]
            val outL = bufL[idxL]
            combFiltL[c] = outL * dampInv + combFiltL[c] * damp
            bufL[idxL] = monoIn + combFiltL[c] * feedback
            combIdxL[c] = if (idxL + 1 >= bufL.size) 0 else idxL + 1
            wetL += outL

            val bufR = combBufR[c]
            val idxR = combIdxR[c]
            val outR = bufR[idxR]
            combFiltR[c] = outR * dampInv + combFiltR[c] * damp
            bufR[idxR] = monoIn + combFiltR[c] * feedback
            combIdxR[c] = if (idxR + 1 >= bufR.size) 0 else idxR + 1
            wetR += outR
        }

        for (a in 0 until 2) {
            val bufL = apBufL[a]
            val idxL = apIdxL[a]
            val delayedL = bufL[idxL]
            val nextL = -wetL + delayedL
            bufL[idxL] = wetL + delayedL * 0.5f
            apIdxL[a] = if (idxL + 1 >= bufL.size) 0 else idxL + 1
            wetL = nextL

            val bufR = apBufR[a]
            val idxR = apIdxR[a]
            val delayedR = bufR[idxR]
            val nextR = -wetR + delayedR
            bufR[idxR] = wetR + delayedR * 0.5f
            apIdxR[a] = if (idxR + 1 >= bufR.size) 0 else idxR + 1
            wetR = nextR
        }

        val wetGain = currentReverb * 0.85f
        val dryGain = 1f - currentReverb * 0.22f
        return softLimit(dryL * dryGain + wetL * wetGain) to softLimit(dryR * dryGain + wetR * wetGain)
    }

    private fun softLimit(x: Float): Float =
        if (abs(x) <= 0.88f) x else tanh(x * 0.95f)

    private fun toShortPcm(sample: Float): Short =
        (sample.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()

    private fun ensureBuffers(sampleRate: Int) {
        if (configuredRate == sampleRate) return
        configuredRate = sampleRate
        val scale = sampleRate / 44100f

        for (i in 0 until 6) {
            combBufL[i] = FloatArray((baseCombDelaysL[i] * scale).roundToInt().coerceAtLeast(64))
            combBufR[i] = FloatArray((baseCombDelaysR[i] * scale).roundToInt().coerceAtLeast(64))
        }
        for (i in 0 until 2) {
            apBufL[i] = FloatArray((baseApDelaysL[i] * scale).roundToInt().coerceAtLeast(32))
            apBufR[i] = FloatArray((baseApDelaysR[i] * scale).roundToInt().coerceAtLeast(32))
        }
        zeroBuffers()
    }

    private fun zeroBuffers() {
        for (i in 0 until 6) {
            combBufL[i].fill(0f)
            combBufR[i].fill(0f)
            combIdxL[i] = 0
            combIdxR[i] = 0
            combFiltL[i] = 0f
            combFiltR[i] = 0f
        }
        for (i in 0 until 2) {
            apBufL[i].fill(0f)
            apBufR[i].fill(0f)
            apIdxL[i] = 0
            apIdxR[i] = 0
        }
        lp1L = 0f
        lp2L = 0f
        lp1R = 0f
        lp2R = 0f
    }
}