package com.example.joyit.service.playback

import kotlin.math.abs

/** ISO 10-band octave center frequencies matching Poweramp / reference studio graphic EQs. */
val HIRES_EQ_FREQUENCIES_HZ: IntArray = intArrayOf(
    31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000,
)

enum class HiResEqFilterType {
    LOW_SHELF,
    PEAKING,
    HIGH_SHELF,
}

data class HiResEqBand(
    val frequencyHz: Int,
    val gainDb: Float = 0f,
    val q: Float = 1.41f,
    val filterType: HiResEqFilterType = HiResEqFilterType.PEAKING,
)

enum class CrossfeedPreset(
    val label: String,
    val subtitle: String,
    val cutoffHz: Double,
    val feedDb: Double,
) {
    OFF("Off", "Pure stereo separation", 0.0, 0.0),
    NATURAL("Natural", "700 Hz · 4.5 dB (Default BS2B)", 700.0, 4.5),
    CHU_MOY("Chu Moy", "700 Hz · 6.0 dB (Warm stage)", 700.0, 6.0),
    JAN_MEIER("Jan Meier", "650 Hz · 9.5 dB (Near-field speaker)", 650.0, 9.5),
}

enum class HiResPreset(
    val label: String,
    val bandsDb: FloatArray,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
) {
    FLAT("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    AUDIOPHILE_WARM("Warm Hi-Fi", floatArrayOf(2.0f, 1.8f, 1.0f, 0.2f, -0.3f, 0f, 0.4f, 0.8f, 1.2f, 1.0f), bassDb = 1.0f, trebleDb = 0.5f),
    BASSHEAD_CLEAN("Clean Bass", floatArrayOf(5.5f, 4.5f, 2.5f, 0.5f, -0.5f, -0.5f, 0.3f, 1.0f, 1.5f, 1.0f), bassDb = 1.5f),
    VOCAL_STUDIO("Vocal Studio", floatArrayOf(-1.0f, -0.5f, 0f, 0.8f, 2.0f, 3.0f, 2.8f, 1.5f, 0.5f, 0f)),
    ACOUSTIC_AIR("Acoustic Air", floatArrayOf(1.0f, 1.2f, 0.5f, 0f, 0.5f, 1.0f, 1.8f, 2.5f, 3.2f, 3.5f), trebleDb = 1.0f),
    ROCK_PUNCH("Rock Punch", floatArrayOf(4.0f, 3.0f, 1.5f, -0.5f, -1.5f, -0.5f, 1.5f, 3.0f, 3.5f, 2.5f)),
    V_SHAPE("V-Shape Hi-Fi", floatArrayOf(4.5f, 3.5f, 1.5f, -1.0f, -2.0f, -1.5f, 0.5f, 2.5f, 4.0f, 4.5f)),
    LATE_NIGHT("Late Night", floatArrayOf(3.0f, 2.5f, 1.0f, 0f, 0f, 0.5f, 0.5f, -0.5f, -1.5f, -2.5f)),
    CUSTOM("Custom", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
}

data class HiResAudioState(
    /** True bypass of all JoyIT DSP processors & legacy platform audiofx. */
    val bitPerfectMode: Boolean = false,
    /** Request 32-bit IEEE-754 float output from Media3 AudioSink (opt-in; 16-bit PCM keeps Sonic/AudioFX widest compatibility). */
    val preferFloatOutput: Boolean = false,
    /** Prefer Jellyfin FFmpeg software decoder over platform MediaCodec (opt-in; fallback stays active for ALAC/APE). */
    val preferFfmpegDecoder: Boolean = false,
    /** Apply TPDF dithering when outputting to 16-bit or 24-bit integer sinks. */
    val ditherEnabled: Boolean = true,
    /** Lookahead true-peak soft limiter (-0.3 dBFS ceiling). */
    val limiterEnabled: Boolean = true,
    /** Automatically attenuate preamp by peak EQ/Tone boost to guarantee zero clipping. */
    val autoHeadroom: Boolean = true,
    /** Manual preamp gain in dB (-15..+6). */
    val preampDb: Float = 0f,
    /** Master toggle for JoyIT's custom 64-bit 10-band parametric EQ. */
    val eqEnabled: Boolean = false,
    val preset: HiResPreset = HiResPreset.FLAT,
    val bands: List<HiResEqBand> = defaultHiResBands(),
    /** Dedicated Poweramp-style Low-Shelf tone knob at 90 Hz (-12..+12 dB). */
    val toneBassDb: Float = 0f,
    /** Dedicated Poweramp-style High-Shelf tone knob at 10 kHz (-12..+12 dB). */
    val toneTrebleDb: Float = 0f,
    /** Bauer BS2B headphone crossfeed preset. */
    val crossfeed: CrossfeedPreset = CrossfeedPreset.OFF,
    /** Stereo width multiplier: 0.0 (mono) .. 1.0 (normal) .. 1.6 (wide). */
    val stereoWidth: Float = 1.0f,
    /** L/R balance: -1.0 (full left) .. 0.0 (center) .. +1.0 (full right). */
    val balance: Float = 0f,
    /** Android 14+ (API 34+) MIXER_BEHAVIOR_BIT_PERFECT for connected USB DACs. */
    val usbBitPerfectEnabled: Boolean = true,
) {
    /** Effective preamp after auto-headroom subtraction. */
    val effectivePreampDb: Float
        get() {
            if (!autoHeadroom) return preampDb.coerceIn(-15f, 6f)
            val eqMax = if (eqEnabled) bands.maxOfOrNull { it.gainDb.coerceAtLeast(0f) } ?: 0f else 0f
            val toneMax = toneBassDb.coerceAtLeast(0f).coerceAtLeast(toneTrebleDb.coerceAtLeast(0f))
            val combinedPeak = (eqMax + toneMax * 0.65f).coerceAtMost(18f)
            return (preampDb - combinedPeak).coerceIn(-24f, 6f)
        }

    val hasActiveDsp: Boolean
        get() = eqEnabled && bands.any { abs(it.gainDb) > 0.05f } ||
                abs(toneBassDb) > 0.05f ||
                abs(toneTrebleDb) > 0.05f ||
                abs(preampDb) > 0.05f ||
                crossfeed != CrossfeedPreset.OFF ||
                abs(stereoWidth - 1f) > 0.01f ||
                abs(balance) > 0.01f
}

fun defaultHiResBands(): List<HiResEqBand> = HIRES_EQ_FREQUENCIES_HZ.mapIndexed { idx, freq ->
    val type = when (idx) {
        0 -> HiResEqFilterType.LOW_SHELF
        HIRES_EQ_FREQUENCIES_HZ.lastIndex -> HiResEqFilterType.HIGH_SHELF
        else -> HiResEqFilterType.PEAKING
    }
    val defaultQ = when (type) {
        HiResEqFilterType.LOW_SHELF, HiResEqFilterType.HIGH_SHELF -> 0.707f
        HiResEqFilterType.PEAKING -> 1.41f
    }
    HiResEqBand(frequencyHz = freq, gainDb = 0f, q = defaultQ, filterType = type)
}

enum class OutputRouteType(val label: String) {
    USB_DAC("USB DAC"),
    WIRED("Wired Headphones"),
    BLUETOOTH("Bluetooth"),
    SPEAKER("Phone Speaker"),
    UNKNOWN("Audio Output"),
}

/** Live signal-chain inspector snapshot (for Hi-Res badge / Audio Path sheet). */
data class AudioPathInfo(
    val sourceCodec: String = "—",
    val sourceSampleRateHz: Int = 0,
    val sourceBitDepth: Int = 0,
    val sourceChannels: Int = 0,
    val sourceBitrateKbps: Int = 0,
    val decoderName: String = "—",
    val dspSummary: String = "Direct",
    val outputRouteType: OutputRouteType = OutputRouteType.UNKNOWN,
    val outputDeviceName: String = "System Output",
    val outputSampleRateHz: Int = 0,
    val outputBitDepth: Int = 0,
    val outputFloat: Boolean = false,
    val usbBitPerfectActive: Boolean = false,
    val bitPerfectApiSupported: Boolean = false,
    val statusNote: String? = null,
) {
    val isHiResSource: Boolean
        get() = sourceSampleRateHz > 48_000 || sourceBitDepth > 16
}

/** Real-time lock-free output meter telemetry (polled only while UI is open). */
data class HiResMeterState(
    val peakLeftDb: Float = -60f,
    val peakRightDb: Float = -60f,
    val peakHoldDb: Float = -60f,
    val limiterGrDb: Float = 0f,
    val clipDetected: Boolean = false,
)