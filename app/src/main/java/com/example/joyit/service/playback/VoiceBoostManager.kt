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
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

private const val VOICE_BOOST_PREFS = "joyit_voice_boost"
private const val KEY_PRESET = "preset"
private const val KEY_VOICE_CLARITY = "voice_clarity"
private const val KEY_NIGHT_MODE = "night_mode"
private const val KEY_SOUND_CLARITY = "sound_clarity"
private const val KEY_STEREO_WIDTH = "stereo_width"
private const val KEY_BASS_BOOST = "bass_boost"
private const val KEY_SOUND_BOOST_PCT = "sound_boost_pct"

enum class VoiceBoostPreset(
    val title: String,
    val subtitle: String,
    val voiceClarity: Boolean,
    val nightMode: Boolean,
    val soundClarity: Float,
    val stereoWidth: Float,
    val bassBoost: Float,
    val soundBoostPercent: Int,
) {
    OFF("Off", "Original balanced mix", false, false, 0f, 0f, 0f, 0),
    CLEAR_VOICE("Clear Voice", "Crisp dialogue & vocal focus", true, false, 0.35f, 0.15f, 0f, 50),
    HD_STEREO("HD Stereo", "Wide stage & crystal detail", false, false, 0.70f, 0.72f, 0.25f, 30),
    CINEMA_WIDE("Cinema Wide", "Vocal punch + wide 3D sound", true, false, 0.45f, 0.85f, 0.55f, 60),
    NIGHT_MODE("Night", "Balanced whispers & soft peaks", true, true, 0.25f, 0.20f, 0f, 40),
    MAX_LOUD("Max Loud", "Maximum distortion-free boost", true, false, 0.50f, 0.45f, 0.20f, 200),
    CUSTOM("Custom", "Your custom audio enhancement", false, false, 0f, 0f, 0f, 0),
}

data class VoiceBoostState(
    val preset: VoiceBoostPreset = VoiceBoostPreset.OFF,
    val voiceClarity: Boolean = false,
    val nightMode: Boolean = false,
    val soundClarity: Float = 0f,
    val stereoWidth: Float = 0f,
    val bassBoost: Float = 0f,
    val soundBoostPercent: Int = 0,
) {
    val isActive: Boolean
        get() = voiceClarity ||
                nightMode ||
                soundClarity > 0.005f ||
                stereoWidth > 0.005f ||
                bassBoost > 0.005f ||
                soundBoostPercent > 0

    val boostMultiplier: Float
        get() = 1.0f + (soundBoostPercent.coerceIn(0, 200) / 100f) * 1.45f

    val badgeLabel: String?
        get() {
            if (!isActive) return null
            if (preset != VoiceBoostPreset.CUSTOM && preset != VoiceBoostPreset.OFF) {
                return preset.title
            }
            val tags = buildList {
                if (voiceClarity) add("Voice")
                if (stereoWidth >= 0.10f) add("Stereo")
                if (soundClarity >= 0.10f) add("Clarity")
                if (nightMode) add("Night")
                if (bassBoost >= 0.10f) add("Bass")
                if (soundBoostPercent > 0) add("+$soundBoostPercent%")
            }
            return when {
                tags.isEmpty() -> null
                tags.size <= 2 -> tags.joinToString(" · ")
                else -> "${tags.first()} +${tags.size - 1}"
            }
        }

    companion object {
        fun forPreset(preset: VoiceBoostPreset): VoiceBoostState = VoiceBoostState(
            preset = preset,
            voiceClarity = preset.voiceClarity,
            nightMode = preset.nightMode,
            soundClarity = preset.soundClarity,
            stereoWidth = preset.stereoWidth,
            bassBoost = preset.bassBoost,
            soundBoostPercent = preset.soundBoostPercent,
        )
    }
}

@Singleton
class VoiceBoostManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(VOICE_BOOST_PREFS, Context.MODE_PRIVATE)
    val processor: VoiceBoostAudioProcessor = VoiceBoostAudioProcessor()
    val videoProcessor: VoiceBoostAudioProcessor = VoiceBoostAudioProcessor()

    private val _state = MutableStateFlow(loadSaved())
    val state: StateFlow<VoiceBoostState> = _state.asStateFlow()

    init {
        syncProcessor(_state.value)
    }

    fun selectPreset(preset: VoiceBoostPreset) {
        if (preset == VoiceBoostPreset.CUSTOM) return
        update(VoiceBoostState.forPreset(preset))
    }

    fun setVoiceClarity(enabled: Boolean) {
        updateCustom(_state.value.copy(voiceClarity = enabled))
    }

    fun setNightMode(enabled: Boolean) {
        updateCustom(_state.value.copy(nightMode = enabled))
    }

    fun setSoundClarity(amount: Float) {
        updateCustom(_state.value.copy(soundClarity = amount.coerceIn(0f, 1f)))
    }

    fun setStereoWidth(amount: Float) {
        updateCustom(_state.value.copy(stereoWidth = amount.coerceIn(0f, 1f)))
    }

    fun setBassBoost(amount: Float) {
        updateCustom(_state.value.copy(bassBoost = amount.coerceIn(0f, 1f)))
    }

    fun setSoundBoostPercent(percent: Int) {
        updateCustom(_state.value.copy(soundBoostPercent = percent.coerceIn(0, 200)))
    }

    fun reset() {
        update(VoiceBoostState.forPreset(VoiceBoostPreset.OFF))
    }

    fun setBypassed(bypassed: Boolean) {
        processor.setBypassed(bypassed)
        videoProcessor.setBypassed(bypassed)
    }

    fun setBitPerfectBypass(bypassed: Boolean) {
        processor.setBitPerfectBypass(bypassed)
        videoProcessor.setBitPerfectBypass(bypassed)
    }

    private fun updateCustom(candidate: VoiceBoostState) {
        val normalized = if (!candidate.isActive) {
            VoiceBoostState.forPreset(VoiceBoostPreset.OFF)
        } else {
            val matchedPreset = VoiceBoostPreset.entries.firstOrNull { p ->
                p != VoiceBoostPreset.OFF &&
                        p != VoiceBoostPreset.CUSTOM &&
                        p.voiceClarity == candidate.voiceClarity &&
                        p.nightMode == candidate.nightMode &&
                        abs(p.soundClarity - candidate.soundClarity) < 0.02f &&
                        abs(p.stereoWidth - candidate.stereoWidth) < 0.02f &&
                        abs(p.bassBoost - candidate.bassBoost) < 0.02f &&
                        p.soundBoostPercent == candidate.soundBoostPercent
            } ?: VoiceBoostPreset.CUSTOM
            candidate.copy(preset = matchedPreset)
        }
        update(normalized)
    }

    private fun update(next: VoiceBoostState) {
        _state.value = next
        syncProcessor(next)
        prefs.edit()
            .putString(KEY_PRESET, next.preset.name)
            .putBoolean(KEY_VOICE_CLARITY, next.voiceClarity)
            .putBoolean(KEY_NIGHT_MODE, next.nightMode)
            .putFloat(KEY_SOUND_CLARITY, next.soundClarity)
            .putFloat(KEY_STEREO_WIDTH, next.stereoWidth)
            .putFloat(KEY_BASS_BOOST, next.bassBoost)
            .putInt(KEY_SOUND_BOOST_PCT, next.soundBoostPercent)
            .apply()
    }

    private fun syncProcessor(state: VoiceBoostState) {
        val voiceClarity = if (state.voiceClarity) 1.0f else 0.0f
        val nightMode = if (state.nightMode) 1.0f else 0.0f
        processor.updateTargets(
            voiceClarity = voiceClarity,
            nightMode = nightMode,
            soundClarity = state.soundClarity,
            stereoWidth = state.stereoWidth,
            bassBoost = state.bassBoost,
            boostGain = state.boostMultiplier,
        )
        videoProcessor.updateTargets(
            voiceClarity = voiceClarity,
            nightMode = nightMode,
            soundClarity = state.soundClarity,
            stereoWidth = state.stereoWidth,
            bassBoost = state.bassBoost,
            boostGain = state.boostMultiplier,
        )
    }

    private fun loadSaved(): VoiceBoostState {
        val presetName = prefs.getString(KEY_PRESET, VoiceBoostPreset.OFF.name)
        val preset = runCatching { VoiceBoostPreset.valueOf(presetName ?: "") }
            .getOrDefault(VoiceBoostPreset.OFF)
        return VoiceBoostState(
            preset = preset,
            voiceClarity = prefs.getBoolean(KEY_VOICE_CLARITY, false),
            nightMode = prefs.getBoolean(KEY_NIGHT_MODE, false),
            soundClarity = prefs.getFloat(KEY_SOUND_CLARITY, 0f).coerceIn(0f, 1f),
            stereoWidth = prefs.getFloat(KEY_STEREO_WIDTH, 0f).coerceIn(0f, 1f),
            bassBoost = prefs.getFloat(KEY_BASS_BOOST, 0f).coerceIn(0f, 1f),
            soundBoostPercent = prefs.getInt(KEY_SOUND_BOOST_PCT, 0).coerceIn(0, 200),
        )
    }
}

class VoiceBoostAudioProcessor : BaseAudioProcessor() {

    @Volatile private var targetClarity: Float = 0f
    @Volatile private var targetNight: Float = 0f
    @Volatile private var targetSoundClarity: Float = 0f
    @Volatile private var targetStereo: Float = 0f
    @Volatile private var targetBass: Float = 0f
    @Volatile private var targetGain: Float = 1f
    @Volatile private var bypassed: Boolean = false
    @Volatile private var bitPerfectBypass: Boolean = false

    private var currentClarity: Float = 0f
    private var currentNight: Float = 0f
    private var currentSoundClarity: Float = 0f
    private var currentStereo: Float = 0f
    private var currentBass: Float = 0f
    private var currentGain: Float = 1f

    private var envelope: Float = 0f
    private var configuredRate: Int = 0
    private var configuredChannels: Int = 0

    private var hpfFilters: Array<Biquad> = emptyArray()
    private var vocalFilters: Array<Biquad> = emptyArray()
    private var airFilters: Array<Biquad> = emptyArray()
    private var deMudFilters: Array<Biquad> = emptyArray()
    private var crispFilters: Array<Biquad> = emptyArray()
    private var bassFilters: Array<Biquad> = emptyArray()

    fun updateTargets(
        voiceClarity: Float,
        nightMode: Float,
        soundClarity: Float,
        stereoWidth: Float,
        bassBoost: Float,
        boostGain: Float,
    ) {
        targetClarity = voiceClarity.coerceIn(0f, 1f)
        targetNight = nightMode.coerceIn(0f, 1f)
        targetSoundClarity = soundClarity.coerceIn(0f, 1f)
        targetStereo = stereoWidth.coerceIn(0f, 1f)
        targetBass = bassBoost.coerceIn(0f, 1f)
        targetGain = boostGain.coerceIn(1f, 2.6f)
    }

    fun setBypassed(bypass: Boolean) {
        bypassed = bypass
    }

    fun setBitPerfectBypass(bypass: Boolean) {
        bitPerfectBypass = bypass
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (!PcmSampleCodec.isSupportedEncoding(inputAudioFormat.encoding)) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.sampleRate <= 0 || inputAudioFormat.channelCount <= 0) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        configureFilters(inputAudioFormat.sampleRate, inputAudioFormat.channelCount)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val skip = bypassed || bitPerfectBypass
        val goalClarity = if (skip) 0f else targetClarity
        val goalNight = if (skip) 0f else targetNight
        val goalSoundClarity = if (skip) 0f else targetSoundClarity
        val goalStereo = if (skip) 0f else targetStereo
        val goalBass = if (skip) 0f else targetBass
        val goalGain = if (skip) 1f else targetGain

        val isInactive = goalClarity < 0.001f && currentClarity < 0.001f &&
                goalNight < 0.001f && currentNight < 0.001f &&
                goalSoundClarity < 0.001f && currentSoundClarity < 0.001f &&
                goalStereo < 0.001f && currentStereo < 0.001f &&
                goalBass < 0.001f && currentBass < 0.001f &&
                abs(goalGain - 1f) < 0.001f && abs(currentGain - 1f) < 0.001f

        val out = replaceOutputBuffer(remaining)
        if (isInactive) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val format = inputAudioFormat
        val channels = format.channelCount.coerceAtLeast(1)
        val rate = format.sampleRate.coerceAtLeast(8000)

        when (format.encoding) {
            C.ENCODING_PCM_16BIT -> process16Bit(
                inputBuffer, out, remaining, channels, rate,
                goalClarity, goalNight, goalSoundClarity, goalStereo, goalBass, goalGain,
            )
            C.ENCODING_PCM_FLOAT -> processFloat(
                inputBuffer, out, remaining, channels, rate,
                goalClarity, goalNight, goalSoundClarity, goalStereo, goalBass, goalGain,
            )
            C.ENCODING_PCM_24BIT, C.ENCODING_PCM_32BIT -> processHiResInt(
                inputBuffer, out, remaining, channels, rate, format.encoding,
                goalClarity, goalNight, goalSoundClarity, goalStereo, goalBass, goalGain,
            )
        }
        out.flip()
    }

    override fun onFlush() {
        resetFilters()
    }

    override fun onReset() {
        resetFilters()
        currentClarity = 0f
        currentNight = 0f
        currentSoundClarity = 0f
        currentStereo = 0f
        currentBass = 0f
        currentGain = 1f
        envelope = 0f
    }

    private fun process16Bit(
        input: ByteBuffer,
        out: ByteBuffer,
        remaining: Int,
        channels: Int,
        rate: Int,
        goalClarity: Float,
        goalNight: Float,
        goalSoundClarity: Float,
        goalStereo: Float,
        goalBass: Float,
        goalGain: Float,
    ) {
        val bytesPerFrame = channels * 2
        val frames = remaining / bytesPerFrame
        val buf = FloatArray(channels)
        val attackCoeff = 1f - exp(-1f / (0.010f * rate))
        val releaseCoeff = 1f - exp(-1f / (0.220f * rate))

        for (f in 0 until frames) {
            stepSmooth(goalClarity, goalNight, goalSoundClarity, goalStereo, goalBass, goalGain)
            var framePeak = 0f
            for (ch in 0 until channels) {
                val sample = processChannelEq(ch, input.getShort() / 32768f)
                buf[ch] = sample
                framePeak = max(framePeak, abs(sample))
            }
            if (channels >= 2 && currentStereo > 0.002f) {
                val l = buf[0]
                val r = buf[1]
                val mid = (l + r) * 0.5f
                val side = (l - r) * 0.5f
                val wSide = side * (1f + currentStereo * 1.15f)
                val centerGain = 1f - currentStereo * 0.10f
                buf[0] = mid * centerGain + wSide
                buf[1] = mid * centerGain - wSide
            }
            val totalGain = currentGain * stepNightDrc(framePeak, attackCoeff, releaseCoeff)
            for (ch in 0 until channels) {
                out.putShort(toShortPcm(softLimit(buf[ch] * totalGain)))
            }
        }
        val leftover = remaining - frames * bytesPerFrame
        for (i in 0 until leftover) out.put(input.get())
    }

    private fun processFloat(
        input: ByteBuffer,
        out: ByteBuffer,
        remaining: Int,
        channels: Int,
        rate: Int,
        goalClarity: Float,
        goalNight: Float,
        goalSoundClarity: Float,
        goalStereo: Float,
        goalBass: Float,
        goalGain: Float,
    ) {
        val bytesPerFrame = channels * 4
        val frames = remaining / bytesPerFrame
        val buf = FloatArray(channels)
        val attackCoeff = 1f - exp(-1f / (0.010f * rate))
        val releaseCoeff = 1f - exp(-1f / (0.220f * rate))

        for (f in 0 until frames) {
            stepSmooth(goalClarity, goalNight, goalSoundClarity, goalStereo, goalBass, goalGain)
            var framePeak = 0f
            for (ch in 0 until channels) {
                val sample = processChannelEq(ch, input.getFloat())
                buf[ch] = sample
                framePeak = max(framePeak, abs(sample))
            }
            if (channels >= 2 && currentStereo > 0.002f) {
                val l = buf[0]
                val r = buf[1]
                val mid = (l + r) * 0.5f
                val side = (l - r) * 0.5f
                val wSide = side * (1f + currentStereo * 1.15f)
                val centerGain = 1f - currentStereo * 0.10f
                buf[0] = mid * centerGain + wSide
                buf[1] = mid * centerGain - wSide
            }
            val totalGain = currentGain * stepNightDrc(framePeak, attackCoeff, releaseCoeff)
            for (ch in 0 until channels) {
                out.putFloat(softLimit(buf[ch] * totalGain).coerceIn(-0.999f, 0.999f))
            }
        }
        val leftover = remaining - frames * bytesPerFrame
        for (i in 0 until leftover) out.put(input.get())
    }

    private fun processHiResInt(
        input: ByteBuffer,
        out: ByteBuffer,
        remaining: Int,
        channels: Int,
        rate: Int,
        encoding: Int,
        goalClarity: Float,
        goalNight: Float,
        goalSoundClarity: Float,
        goalStereo: Float,
        goalBass: Float,
        goalGain: Float,
    ) {
        val bps = PcmSampleCodec.bytesPerSample(encoding)
        val bytesPerFrame = channels * bps
        val frames = remaining / bytesPerFrame
        val buf = FloatArray(channels)
        val attackCoeff = 1f - exp(-1f / (0.010f * rate))
        val releaseCoeff = 1f - exp(-1f / (0.220f * rate))

        for (f in 0 until frames) {
            stepSmooth(goalClarity, goalNight, goalSoundClarity, goalStereo, goalBass, goalGain)
            var framePeak = 0f
            for (ch in 0 until channels) {
                val sample = processChannelEq(ch, PcmSampleCodec.readSampleDouble(input, encoding).toFloat())
                buf[ch] = sample
                framePeak = max(framePeak, abs(sample))
            }
            if (channels >= 2 && currentStereo > 0.002f) {
                val l = buf[0]
                val r = buf[1]
                val mid = (l + r) * 0.5f
                val side = (l - r) * 0.5f
                val wSide = side * (1f + currentStereo * 1.15f)
                val centerGain = 1f - currentStereo * 0.10f
                buf[0] = mid * centerGain + wSide
                buf[1] = mid * centerGain - wSide
            }
            val totalGain = currentGain * stepNightDrc(framePeak, attackCoeff, releaseCoeff)
            for (ch in 0 until channels) {
                PcmSampleCodec.writeSampleDouble(out, encoding, softLimit(buf[ch] * totalGain).toDouble(), null)
            }
        }
        val leftover = remaining - frames * bytesPerFrame
        for (i in 0 until leftover) out.put(input.get())
    }

    private fun processChannelEq(ch: Int, raw: Float): Float {
        var s = raw
        if (currentBass > 0.002f && ch < bassFilters.size) {
            val warmed = bassFilters[ch].process(s)
            s += (warmed - s) * currentBass
        }
        if (currentSoundClarity > 0.002f && ch < deMudFilters.size && ch < crispFilters.size) {
            val cleaned = crispFilters[ch].process(deMudFilters[ch].process(s))
            s += (cleaned - s) * currentSoundClarity
        }
        if (currentClarity > 0.002f && ch < hpfFilters.size) {
            val voiced = airFilters[ch].process(vocalFilters[ch].process(hpfFilters[ch].process(s)))
            s = s * (1f - currentClarity) + voiced * currentClarity
        }
        return s
    }

    private fun stepNightDrc(framePeak: Float, attackCoeff: Float, releaseCoeff: Float): Float {
        val coeff = if (framePeak > envelope) attackCoeff else releaseCoeff
        envelope += (framePeak - envelope) * coeff
        if (currentNight <= 0.002f) return 1f
        val safeEnv = envelope.coerceAtLeast(0.015f)
        val desiredGain = (0.34f / safeEnv).pow(0.48f).coerceIn(0.65f, 2.35f)
        return 1f + (desiredGain - 1f) * currentNight
    }

    private fun stepSmooth(
        goalClarity: Float,
        goalNight: Float,
        goalSoundClarity: Float,
        goalStereo: Float,
        goalBass: Float,
        goalGain: Float,
    ) {
        val k = 0.002f
        currentClarity += (goalClarity - currentClarity) * k
        currentNight += (goalNight - currentNight) * k
        currentSoundClarity += (goalSoundClarity - currentSoundClarity) * k
        currentStereo += (goalStereo - currentStereo) * k
        currentBass += (goalBass - currentBass) * k
        currentGain += (goalGain - currentGain) * k
    }

    private fun softLimit(x: Float): Float {
        val absX = abs(x)
        if (absX <= 0.70f) return x
        val sign = if (x >= 0f) 1f else -1f
        val over = (absX - 0.70f) / 0.30f
        return sign * (0.70f + 0.295f * tanh(over))
    }

    private fun toShortPcm(sample: Float): Short =
        (sample.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()

    private fun configureFilters(sampleRate: Int, channels: Int) {
        if (configuredRate == sampleRate && configuredChannels == channels) return
        configuredRate = sampleRate
        configuredChannels = channels
        val count = channels.coerceAtLeast(1)
        hpfFilters = Array(count) { Biquad.highPass(sampleRate, 110f, 0.707f) }
        vocalFilters = Array(count) { Biquad.peaking(sampleRate, 2600f, 1.05f, 5.2f) }
        airFilters = Array(count) { Biquad.highShelf(sampleRate, 5800f, 0.707f, 2.2f) }
        deMudFilters = Array(count) { Biquad.peaking(sampleRate, 270f, 1.1f, -2.8f) }
        crispFilters = Array(count) { Biquad.highShelf(sampleRate, 6500f, 0.707f, 4.5f) }
        bassFilters = Array(count) { Biquad.lowShelf(sampleRate, 85f, 0.75f, 5.5f) }
    }

    private fun resetFilters() {
        hpfFilters.forEach { it.reset() }
        vocalFilters.forEach { it.reset() }
        airFilters.forEach { it.reset() }
        deMudFilters.forEach { it.reset() }
        crispFilters.forEach { it.reset() }
        bassFilters.forEach { it.reset() }
        envelope = 0f
    }

    private class Biquad(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float,
    ) {
        private var x1 = 0f
        private var x2 = 0f
        private var y1 = 0f
        private var y2 = 0f

        fun process(x: Float): Float {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x
            y2 = y1
            y1 = if (y.isFinite()) y else 0f
            return y1
        }

        fun reset() {
            x1 = 0f; x2 = 0f; y1 = 0f; y2 = 0f
        }

        companion object {
            fun highPass(rate: Int, freq: Float, q: Float): Biquad {
                val safeFreq = freq.coerceIn(20f, rate * 0.42f)
                val w0 = (2.0 * PI * safeFreq / rate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val a0 = 1f + alpha
                val b0 = (1f + cosW0) / 2f
                return Biquad(b0 / a0, -(1f + cosW0) / a0, b0 / a0, (-2f * cosW0) / a0, (1f - alpha) / a0)
            }

            fun peaking(rate: Int, freq: Float, q: Float, gainDb: Float): Biquad {
                val safeFreq = freq.coerceIn(20f, rate * 0.42f)
                val a = 10.0.pow(gainDb / 40.0).toFloat()
                val w0 = (2.0 * PI * safeFreq / rate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val a0 = 1f + alpha / a
                return Biquad(
                    (1f + alpha * a) / a0, (-2f * cosW0) / a0, (1f - alpha * a) / a0,
                    (-2f * cosW0) / a0, (1f - alpha / a) / a0,
                )
            }

            fun highShelf(rate: Int, freq: Float, q: Float, gainDb: Float): Biquad {
                val safeFreq = freq.coerceIn(20f, rate * 0.42f)
                val a = 10.0.pow(gainDb / 40.0).toFloat()
                val w0 = (2.0 * PI * safeFreq / rate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val beta = 2f * sqrt(a) * alpha
                val a0 = (a + 1f) - (a - 1f) * cosW0 + beta
                return Biquad(
                    (a * ((a + 1f) + (a - 1f) * cosW0 + beta)) / a0,
                    (-2f * a * ((a - 1f) + (a + 1f) * cosW0)) / a0,
                    (a * ((a + 1f) + (a - 1f) * cosW0 - beta)) / a0,
                    (2f * ((a - 1f) - (a + 1f) * cosW0)) / a0,
                    ((a + 1f) - (a - 1f) * cosW0 - beta) / a0,
                )
            }

            fun lowShelf(rate: Int, freq: Float, q: Float, gainDb: Float): Biquad {
                val safeFreq = freq.coerceIn(20f, rate * 0.42f)
                val a = 10.0.pow(gainDb / 40.0).toFloat()
                val w0 = (2.0 * PI * safeFreq / rate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val beta = 2f * sqrt(a) * alpha
                val a0 = (a + 1f) + (a - 1f) * cosW0 + beta
                return Biquad(
                    (a * ((a + 1f) - (a - 1f) * cosW0 + beta)) / a0,
                    (2f * a * ((a - 1f) - (a + 1f) * cosW0)) / a0,
                    (a * ((a + 1f) - (a - 1f) * cosW0 - beta)) / a0,
                    (-2f * ((a - 1f) + (a + 1f) * cosW0)) / a0,
                    ((a + 1f) + (a - 1f) * cosW0 - beta) / a0,
                )
            }
        }
    }
}