package com.example.joyit.service.playback

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

private const val PREFS_NAME = "joyit_hires_audio"
private const val KEY_BIT_PERFECT = "bit_perfect_mode"
private const val KEY_PREFER_FLOAT = "prefer_float_output"
private const val KEY_PREFER_FFMPEG = "prefer_ffmpeg_decoder"
private const val KEY_DITHER = "dither_enabled"
private const val KEY_LIMITER = "limiter_enabled"
private const val KEY_AUTO_HEADROOM = "auto_headroom"
private const val KEY_PREAMP_DB = "preamp_db"
private const val KEY_EQ_ENABLED = "eq_enabled"
private const val KEY_PRESET = "eq_preset"
private const val KEY_BANDS_GAIN = "eq_bands_gain"
private const val KEY_BANDS_Q = "eq_bands_q"
private const val KEY_TONE_BASS = "tone_bass_db"
private const val KEY_TONE_TREBLE = "tone_treble_db"
private const val KEY_CROSSFEED = "crossfeed_preset"
private const val KEY_STEREO_WIDTH = "stereo_width"
private const val KEY_BALANCE = "stereo_balance"
private const val KEY_USB_BIT_PERFECT = "usb_bit_perfect"
private const val KEY_LEGACY_PIPELINE_V1 = "legacy_pipeline_restored_v1"

/**
 * Owns JoyIT's 64-bit Hi-Res DSP state, persistence, [HiResAudioProcessor],
 * and the live signal-chain [AudioPathInfo] snapshot.
 */
@Singleton
class HiResAudioManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val processor: HiResAudioProcessor = HiResAudioProcessor()

    private val _state = MutableStateFlow(loadSaved())
    val state: StateFlow<HiResAudioState> = _state.asStateFlow()

    private val _audioPath = MutableStateFlow(AudioPathInfo())
    val audioPath: StateFlow<AudioPathInfo> = _audioPath.asStateFlow()

    init {
        processor.updateState(_state.value)
        processor.setDecodedFormatListener { rate, bitDepth, isFloat, channels ->
            _audioPath.value = _audioPath.value.copy(
                outputSampleRateHz = if (_audioPath.value.usbBitPerfectActive && _audioPath.value.outputSampleRateHz > 0) {
                    _audioPath.value.outputSampleRateHz
                } else {
                    rate
                },
                outputBitDepth = if (_audioPath.value.usbBitPerfectActive && _audioPath.value.outputBitDepth > 0) {
                    _audioPath.value.outputBitDepth
                } else {
                    bitDepth
                },
                outputFloat = isFloat && !_audioPath.value.usbBitPerfectActive,
                sourceSampleRateHz = if (_audioPath.value.sourceSampleRateHz <= 0) rate else _audioPath.value.sourceSampleRateHz,
                sourceBitDepth = if (_audioPath.value.sourceBitDepth <= 0) bitDepth else _audioPath.value.sourceBitDepth,
                sourceChannels = if (_audioPath.value.sourceChannels <= 0) channels else _audioPath.value.sourceChannels,
            )
        }
        refreshDspSummary()
    }

    // ---- Master / Hi-Res Output Controls ----

    fun setBitPerfectMode(enabled: Boolean) {
        update(_state.value.copy(bitPerfectMode = enabled))
    }

    fun setPreferFloatOutput(enabled: Boolean) {
        update(_state.value.copy(preferFloatOutput = enabled))
    }

    fun setPreferFfmpegDecoder(enabled: Boolean) {
        update(_state.value.copy(preferFfmpegDecoder = enabled))
    }

    fun setDitherEnabled(enabled: Boolean) {
        update(_state.value.copy(ditherEnabled = enabled))
    }

    fun setLimiterEnabled(enabled: Boolean) {
        update(_state.value.copy(limiterEnabled = enabled))
    }

    fun setAutoHeadroom(enabled: Boolean) {
        update(_state.value.copy(autoHeadroom = enabled))
    }

    fun setUsbBitPerfectEnabled(enabled: Boolean) {
        update(_state.value.copy(usbBitPerfectEnabled = enabled))
    }

    fun setPreampDb(db: Float) {
        update(_state.value.copy(preampDb = db.coerceIn(-15f, 6f)))
    }

    // ---- 10-Band 64-bit Parametric EQ ----

    fun setEqEnabled(enabled: Boolean) {
        update(_state.value.copy(eqEnabled = enabled))
    }

    fun selectPreset(preset: HiResPreset) {
        if (preset == HiResPreset.CUSTOM) return
        val nextBands = _state.value.bands.mapIndexed { idx, band ->
            band.copy(gainDb = preset.bandsDb.getOrElse(idx) { 0f })
        }
        update(
            _state.value.copy(
                eqEnabled = preset != HiResPreset.FLAT || _state.value.eqEnabled,
                preset = preset,
                bands = nextBands,
                toneBassDb = preset.bassDb,
                toneTrebleDb = preset.trebleDb,
            ),
        )
    }

    fun setBandGain(index: Int, gainDb: Float) {
        val current = _state.value
        if (index !in current.bands.indices) return
        val nextBands = current.bands.toMutableList()
        nextBands[index] = nextBands[index].copy(gainDb = gainDb.coerceIn(-15f, 15f))
        update(current.copy(eqEnabled = true, preset = HiResPreset.CUSTOM, bands = nextBands))
    }

    fun setBandQ(index: Int, q: Float) {
        val current = _state.value
        if (index !in current.bands.indices) return
        val nextBands = current.bands.toMutableList()
        nextBands[index] = nextBands[index].copy(q = q.coerceIn(0.3f, 8.0f))
        update(current.copy(eqEnabled = true, preset = HiResPreset.CUSTOM, bands = nextBands))
    }

    // ---- Tone, Crossfeed & Stereo ----

    fun setToneBassDb(db: Float) {
        update(_state.value.copy(toneBassDb = db.coerceIn(-12f, 12f)))
    }

    fun setToneTrebleDb(db: Float) {
        update(_state.value.copy(toneTrebleDb = db.coerceIn(-12f, 12f)))
    }

    fun setCrossfeed(preset: CrossfeedPreset) {
        update(_state.value.copy(crossfeed = preset))
    }

    fun setStereoWidth(width: Float) {
        update(_state.value.copy(stereoWidth = width.coerceIn(0f, 1.6f)))
    }

    fun setBalance(balance: Float) {
        update(_state.value.copy(balance = balance.coerceIn(-1f, 1f)))
    }

    fun resetDsp() {
        update(
            _state.value.copy(
                eqEnabled = false,
                preset = HiResPreset.FLAT,
                bands = defaultHiResBands(),
                preampDb = 0f,
                toneBassDb = 0f,
                toneTrebleDb = 0f,
                crossfeed = CrossfeedPreset.OFF,
                stereoWidth = 1.0f,
                balance = 0f,
            ),
        )
    }

    fun setVideoPictureBypass(bypass: Boolean) {
        processor.setExternalBypass(bypass)
    }

    // ---- Live Audio Path Telemetry ----

    fun updateSourceFormat(
        codec: String,
        sampleRateHz: Int,
        bitDepth: Int,
        channels: Int,
        bitrateKbps: Int,
    ) {
        _audioPath.value = _audioPath.value.copy(
            sourceCodec = codec,
            sourceSampleRateHz = sampleRateHz,
            sourceBitDepth = bitDepth,
            sourceChannels = channels,
            sourceBitrateKbps = bitrateKbps,
        )
    }

    fun updateDecoderName(decoderName: String) {
        _audioPath.value = _audioPath.value.copy(decoderName = decoderName)
    }

    fun updateOutputRoute(route: OutputRouteSnapshot, floatOutputEnabled: Boolean) {
        _audioPath.value = _audioPath.value.copy(
            outputRouteType = route.routeType,
            outputDeviceName = route.deviceName,
            outputSampleRateHz = if (route.negotiatedSampleRateHz > 0) route.negotiatedSampleRateHz else _audioPath.value.sourceSampleRateHz,
            outputBitDepth = if (route.negotiatedBitDepth > 0) route.negotiatedBitDepth else if (floatOutputEnabled) 32 else 16,
            outputFloat = floatOutputEnabled && !route.usbBitPerfectActive,
            usbBitPerfectActive = route.usbBitPerfectActive,
            bitPerfectApiSupported = route.bitPerfectApiSupported,
            statusNote = route.statusNote,
        )
        refreshDspSummary()
    }

    private fun update(next: HiResAudioState) {
        _state.value = next
        processor.updateState(next)
        persist(next)
        refreshDspSummary()
    }

    private fun refreshDspSummary() {
        val s = _state.value
        val summary = when {
            s.bitPerfectMode -> "Bit-Perfect Bypass"
            !s.hasActiveDsp -> if (s.ditherEnabled) "Clean 64-bit Path" else "Direct Passthrough"
            else -> buildList {
                add("64-bit DSP")
                if (s.eqEnabled) add("10-Band EQ")
                if (abs(s.toneBassDb) > 0.05f || abs(s.toneTrebleDb) > 0.05f) add("Tone")
                if (s.crossfeed != CrossfeedPreset.OFF) add("BS2B ${s.crossfeed.label}")
                if (s.autoHeadroom && s.effectivePreampDb < -0.1f) {
                    add("Headroom ${"%.1f".format(s.effectivePreampDb)} dB")
                }
                if (s.limiterEnabled) add("Limiter")
            }.joinToString(" · ")
        }
        _audioPath.value = _audioPath.value.copy(dspSummary = summary)
    }

    private fun persist(state: HiResAudioState) {
        prefs.edit()
            .putBoolean(KEY_BIT_PERFECT, state.bitPerfectMode)
            .putBoolean(KEY_PREFER_FLOAT, state.preferFloatOutput)
            .putBoolean(KEY_PREFER_FFMPEG, state.preferFfmpegDecoder)
            .putBoolean(KEY_DITHER, state.ditherEnabled)
            .putBoolean(KEY_LIMITER, state.limiterEnabled)
            .putBoolean(KEY_AUTO_HEADROOM, state.autoHeadroom)
            .putFloat(KEY_PREAMP_DB, state.preampDb)
            .putBoolean(KEY_EQ_ENABLED, state.eqEnabled)
            .putString(KEY_PRESET, state.preset.name)
            .putString(KEY_BANDS_GAIN, state.bands.joinToString(",") { it.gainDb.toString() })
            .putString(KEY_BANDS_Q, state.bands.joinToString(",") { it.q.toString() })
            .putFloat(KEY_TONE_BASS, state.toneBassDb)
            .putFloat(KEY_TONE_TREBLE, state.toneTrebleDb)
            .putString(KEY_CROSSFEED, state.crossfeed.name)
            .putFloat(KEY_STEREO_WIDTH, state.stereoWidth)
            .putFloat(KEY_BALANCE, state.balance)
            .putBoolean(KEY_USB_BIT_PERFECT, state.usbBitPerfectEnabled)
            .apply()
    }

    private fun loadSaved(): HiResAudioState {
        if (!prefs.getBoolean(KEY_LEGACY_PIPELINE_V1, false)) {
            prefs.edit()
                .putBoolean(KEY_PREFER_FLOAT, false)
                .putBoolean(KEY_PREFER_FFMPEG, false)
                .putBoolean(KEY_LEGACY_PIPELINE_V1, true)
                .apply()
        }
        val baseBands = defaultHiResBands()
        val gains = prefs.getString(KEY_BANDS_GAIN, null)?.split(',')?.mapNotNull { it.toFloatOrNull() }.orEmpty()
        val qs = prefs.getString(KEY_BANDS_Q, null)?.split(',')?.mapNotNull { it.toFloatOrNull() }.orEmpty()
        val loadedBands = baseBands.mapIndexed { idx, band ->
            band.copy(
                gainDb = gains.getOrElse(idx) { 0f }.coerceIn(-15f, 15f),
                q = qs.getOrElse(idx) { band.q }.coerceIn(0.3f, 8.0f),
            )
        }
        val preset = runCatching {
            HiResPreset.valueOf(prefs.getString(KEY_PRESET, HiResPreset.FLAT.name) ?: HiResPreset.FLAT.name)
        }.getOrDefault(HiResPreset.FLAT)
        val crossfeed = runCatching {
            CrossfeedPreset.valueOf(prefs.getString(KEY_CROSSFEED, CrossfeedPreset.OFF.name) ?: CrossfeedPreset.OFF.name)
        }.getOrDefault(CrossfeedPreset.OFF)

        return HiResAudioState(
            bitPerfectMode = prefs.getBoolean(KEY_BIT_PERFECT, false),
            preferFloatOutput = prefs.getBoolean(KEY_PREFER_FLOAT, false),
            preferFfmpegDecoder = prefs.getBoolean(KEY_PREFER_FFMPEG, false),
            ditherEnabled = prefs.getBoolean(KEY_DITHER, true),
            limiterEnabled = prefs.getBoolean(KEY_LIMITER, true),
            autoHeadroom = prefs.getBoolean(KEY_AUTO_HEADROOM, true),
            preampDb = prefs.getFloat(KEY_PREAMP_DB, 0f).coerceIn(-15f, 6f),
            eqEnabled = prefs.getBoolean(KEY_EQ_ENABLED, false),
            preset = preset,
            bands = loadedBands,
            toneBassDb = prefs.getFloat(KEY_TONE_BASS, 0f).coerceIn(-12f, 12f),
            toneTrebleDb = prefs.getFloat(KEY_TONE_TREBLE, 0f).coerceIn(-12f, 12f),
            crossfeed = crossfeed,
            stereoWidth = prefs.getFloat(KEY_STEREO_WIDTH, 1.0f).coerceIn(0f, 1.6f),
            balance = prefs.getFloat(KEY_BALANCE, 0f).coerceIn(-1f, 1f),
            usbBitPerfectEnabled = prefs.getBoolean(KEY_USB_BIT_PERFECT, true),
        )
    }

    fun readMeter(): HiResMeterState = processor.readMeterSnapshot()

    fun resetPeakHold() = processor.resetPeakHold()
}