package com.example.joyit.service.playback

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import android.util.Log
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow

private const val TAG = "JoyEqualizer"
private const val PREFS = "joyit_equalizer"
private const val KEY_ENABLED = "enabled"
private const val KEY_LEVELS = "levels"
private const val KEY_PRESET = "preset"
private const val KEY_BASS = "bass"
private const val KEY_VIRTUALIZER = "virtualizer"
private const val SPECTRUM_BAR_COUNT = 28

/** One slider of the equalizer. Levels are in millibels (100 = 1 dB). */
data class EqBand(
    val centerHz: Int,
    val minMb: Int,
    val maxMb: Int,
)

data class EqualizerState(
    /** False when the phone could not give an equalizer for the current sound. */
    val available: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqBand> = emptyList(),
    val levelsMb: List<Int> = emptyList(),
    val presets: List<String> = emptyList(),
    /** Index into [presets], or -1 when the sliders were moved by hand. */
    val preset: Int = -1,
    val bassSupported: Boolean = false,
    /** 0..1000 */
    val bass: Int = 0,
    val virtualizerSupported: Boolean = false,
    /** 0..1000 */
    val virtualizer: Int = 0,
    /** In plain words, why something is missing. Shown in the panel. null when everything works. */
    val problem: String? = null,
)

@Singleton
class EqualizerManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var audioVisualizer: Visualizer? = null
    private var sessionId = 0
    private var spectrumActiveCount = 0
    private var externalBypass = false

    // Remembered from when the equalizer was created.
    private var bands: List<EqBand> = emptyList()
    private var presets: List<String> = emptyList()

    private var equalizerProblem: String? = null
    private var bassProblem: String? = null
    private var virtualizerProblem: String? = null

    private var effectsQueried = false
    private var deviceEffectTypes: Set<UUID>? = null

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private val _spectrum = MutableStateFlow(List(SPECTRUM_BAR_COUNT) { 0f })
    val spectrum: StateFlow<List<Float>> = _spectrum.asStateFlow()

    private val _spectrumPermissionGranted = MutableStateFlow(hasAudioPermission())
    val spectrumPermissionGranted: StateFlow<Boolean> = _spectrumPermissionGranted.asStateFlow()

    /** Connects the effects to the player's sound. Safe to call again and again. */
    @Synchronized
    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (audioSessionId != sessionId) {
            releaseEffects()
            sessionId = audioSessionId
        }
        buildMissing()
        if (spectrumActiveCount > 0) {
            createVisualizerIfPermitted()
        }
    }

    /** Tries again for anything that is missing. */
    @Synchronized
    fun retry() {
        if (sessionId > 0) {
            buildMissing()
            if (spectrumActiveCount > 0) {
                createVisualizerIfPermitted()
            }
        }
    }

    /** Called when a service goes away. Does nothing when a newer player already took over. */
    @Synchronized
    fun release(audioSessionId: Int) {
        if (audioSessionId != sessionId) return
        releaseEffects()
        sessionId = 0
        _state.value = EqualizerState()
        _spectrum.value = List(SPECTRUM_BAR_COUNT) { 0f }
    }

    // ---- Live Frequency Spectrum ----

    @Synchronized
    fun startSpectrum() {
        spectrumActiveCount++
        _spectrumPermissionGranted.value = hasAudioPermission()
        if (sessionId > 0 && audioVisualizer == null) {
            createVisualizerIfPermitted()
        }
    }

    @Synchronized
    fun stopSpectrum() {
        spectrumActiveCount = (spectrumActiveCount - 1).coerceAtLeast(0)
        if (spectrumActiveCount == 0) {
            releaseVisualizer()
            _spectrum.value = List(SPECTRUM_BAR_COUNT) { 0f }
        }
    }

    @Synchronized
    fun onSpectrumPermissionChanged() {
        val granted = hasAudioPermission()
        _spectrumPermissionGranted.value = granted
        if (granted && spectrumActiveCount > 0 && sessionId > 0 && audioVisualizer == null) {
            createVisualizerIfPermitted()
        }
    }

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED

    private fun createVisualizerIfPermitted() {
        if (audioVisualizer != null || sessionId <= 0) return
        val granted = hasAudioPermission()
        _spectrumPermissionGranted.value = granted
        if (!granted) return

        val viz = try {
            Visualizer(sessionId)
        } catch (e: Exception) {
            Log.w(TAG, "Visualizer could not start", e)
            return
        }

        try {
            val sizeRange = Visualizer.getCaptureSizeRange()
            val captureSize = 1024.coerceIn(sizeRange[0], sizeRange[1])
            viz.enabled = false
            viz.captureSize = captureSize
            viz.scalingMode = Visualizer.SCALING_MODE_NORMALIZED
            val captureRate = (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(1000)

            viz.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (fft != null && fft.size >= 4) {
                            _spectrum.value = computeSpectrumBars(
                                fft = fft,
                                samplingRateMilliHz = samplingRate,
                                barCount = SPECTRUM_BAR_COUNT,
                            )
                        }
                    }
                },
                captureRate,
                false,
                true,
            )
            viz.enabled = true
            audioVisualizer = viz
        } catch (e: Exception) {
            Log.w(TAG, "Visualizer configuration failed", e)
            runCatching { viz.release() }
        }
    }

    private fun releaseVisualizer() {
        audioVisualizer?.let { viz ->
            runCatching { viz.enabled = false }
            runCatching { viz.setDataCaptureListener(null, 0, false, false) }
            runCatching { viz.release() }
        }
        audioVisualizer = null
    }

    private fun computeSpectrumBars(
        fft: ByteArray,
        samplingRateMilliHz: Int,
        barCount: Int,
    ): List<Float> {
        val n = fft.size
        val half = n / 2
        if (half <= 1) return List(barCount) { 0f }

        val sampleRateHz = (samplingRateMilliHz / 1000.0).coerceAtLeast(8000.0)
        val hzPerBin = sampleRateHz / n.toDouble()
        val minFreq = 50.0
        val maxFreq = 15000.0.coerceAtMost(sampleRateHz * 0.45)
        val ratio = maxFreq / minFreq

        return List(barCount) { barIndex ->
            val fLow = minFreq * ratio.pow(barIndex.toDouble() / barCount)
            val fHigh = minFreq * ratio.pow((barIndex + 1).toDouble() / barCount)
            val startBin = (fLow / hzPerBin).toInt().coerceIn(1, half - 1)
            val endBin = (fHigh / hzPerBin).toInt().coerceIn(startBin, half - 1)

            var peak = 0f
            for (k in startBin..endBin) {
                val re = fft[2 * k].toFloat()
                val im = fft[2 * k + 1].toFloat()
                val mag = hypot(re, im)
                if (mag > peak) peak = mag
            }

            // Perceptual log scaling for crisp, lively bars across bass, mids, and highs
            val normalized = (ln(1f + peak * 1.35f) / ln(175f)).coerceIn(0f, 1f)
            normalized
        }
    }

    // ---- Settings ----

    /**
     * Suppresses legacy platform audiofx without erasing the user's saved EQ state
     * (used when JoyIT's 64-bit Hi-Res EQ or Bit-Perfect bypass is active).
     */
    @Synchronized
    fun setExternalBypass(bypass: Boolean) {
        if (externalBypass == bypass) return
        externalBypass = bypass
        val effectiveOn = !bypass && prefs.getBoolean(KEY_ENABLED, false)
        guarded("Equalizer") { equalizer?.setEnabled(effectiveOn) }
        guarded("Bass boost") { bassBoost?.setEnabled(effectiveOn) }
        guarded("Surround") { virtualizer?.setEnabled(effectiveOn) }
        publish()
    }

    @Synchronized
    fun setEnabled(on: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, on).apply()
        val effectiveOn = on && !externalBypass
        guarded("Equalizer") { equalizer?.setEnabled(effectiveOn) }
        guarded("Bass boost") { bassBoost?.setEnabled(effectiveOn) }
        guarded("Surround") { virtualizer?.setEnabled(effectiveOn) }
        publish()
    }

    /** Moves one slider. [levelMb] is in millibels. */
    @Synchronized
    fun setBand(index: Int, levelMb: Int) {
        val eq = equalizer ?: return
        val band = bands.getOrNull(index) ?: return
        val level = levelMb.coerceIn(band.minMb, band.maxMb)
        ensureOn()
        guarded("Equalizer") { eq.setBandLevel(index.toShort(), level.toShort()) }
        prefs.edit().putInt(KEY_PRESET, -1).apply()
        persistLevels(eq)
        publish()
    }

    @Synchronized
    fun selectPreset(index: Int) {
        val eq = equalizer ?: return
        if (index !in presets.indices) return
        ensureOn()
        guarded("Equalizer") { eq.usePreset(index.toShort()) }
        prefs.edit().putInt(KEY_PRESET, index).apply()
        persistLevels(eq)
        publish()
    }

    @Synchronized
    fun setBass(strength: Int) {
        val effect = bassBoost ?: return
        val value = strength.coerceIn(0, 1000)
        if (value > 0) ensureOn()
        guarded("Bass boost") { effect.setStrength(value.toShort()) }
        prefs.edit().putInt(KEY_BASS, value).apply()
        publish()
    }

    @Synchronized
    fun setVirtualizer(strength: Int) {
        val effect = virtualizer ?: return
        val value = strength.coerceIn(0, 1000)
        if (value > 0) ensureOn()
        guarded("Surround") { effect.setStrength(value.toShort()) }
        prefs.edit().putInt(KEY_VIRTUALIZER, value).apply()
        publish()
    }

    /** Flat sound: every slider in the middle, no bass boost, no surround. */
    @Synchronized
    fun reset() {
        val eq = equalizer
        if (eq != null) {
            bands.forEachIndexed { index, _ ->
                guarded("Equalizer") { eq.setBandLevel(index.toShort(), 0) }
            }
            persistLevels(eq)
        }
        guarded("Bass boost") { bassBoost?.setStrength(0) }
        guarded("Surround") { virtualizer?.setStrength(0) }
        prefs.edit()
            .putInt(KEY_PRESET, -1)
            .putInt(KEY_BASS, 0)
            .putInt(KEY_VIRTUALIZER, 0)
            .apply()
        publish()
    }

    // ---- Creating the effects ----

    private fun buildMissing() {
        queryDeviceEffects()
        dropLostEffects()
        val on = !externalBypass && prefs.getBoolean(KEY_ENABLED, false)
        if (equalizer == null) createEqualizer(on)
        if (bassBoost == null) createBassBoost(on)
        if (virtualizer == null) createVirtualizer(on)
        publish()
    }

    private fun createEqualizer(on: Boolean) {
        val eq = try {
            Equalizer(0, sessionId)
        } catch (e: Exception) {
            equalizerProblem = fail("Equalizer", e)
            return
        }
        try {
            val count = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val newBands = List(count) { EqBand(eq.getCenterFreq(it.toShort()) / 1000, minMb, maxMb) }
            val newPresets = List(eq.numberOfPresets.toInt()) { eq.getPresetName(it.toShort()) }

            val preset = prefs.getInt(KEY_PRESET, -1)
            val saved = prefs.getString(KEY_LEVELS, null)
                ?.split(',')
                ?.mapNotNull { it.toIntOrNull() }
                .orEmpty()
            if (preset in newPresets.indices) {
                eq.usePreset(preset.toShort())
            } else if (saved.size == count) {
                saved.forEachIndexed { index, mb ->
                    eq.setBandLevel(index.toShort(), mb.coerceIn(minMb, maxMb).toShort())
                }
            }
            eq.setEnabled(on)
            eq.setControlStatusListener { _, granted ->
                Log.i(TAG, "Equalizer control granted=$granted")
            }
            bands = newBands
            presets = newPresets
        } catch (e: Exception) {
            runCatching { eq.release() }
            equalizerProblem = fail("Equalizer", e)
            return
        }
        equalizer = eq
        equalizerProblem = null
    }

    private fun createBassBoost(on: Boolean) {
        if (!deviceHas(AudioEffect.EFFECT_TYPE_BASS_BOOST)) {
            bassProblem = "This phone has no bass boost effect."
            return
        }
        val effect = try {
            BassBoost(0, sessionId)
        } catch (e: Exception) {
            bassProblem = fail("Bass boost", e)
            return
        }
        try {
            if (!effect.strengthSupported) {
                runCatching { effect.release() }
                bassProblem = "Bass boost strength is not supported on this phone."
                return
            }
            effect.setStrength(prefs.getInt(KEY_BASS, 0).coerceIn(0, 1000).toShort())
            effect.setEnabled(on)
        } catch (e: Exception) {
            runCatching { effect.release() }
            bassProblem = fail("Bass boost", e)
            return
        }
        bassBoost = effect
        bassProblem = null
    }

    private fun createVirtualizer(on: Boolean) {
        if (!deviceHas(AudioEffect.EFFECT_TYPE_VIRTUALIZER)) {
            virtualizerProblem = "This phone has no surround (virtualizer) effect."
            return
        }
        val effect = try {
            Virtualizer(0, sessionId)
        } catch (e: Exception) {
            virtualizerProblem = fail("Surround", e)
            return
        }
        try {
            if (!effect.strengthSupported) {
                runCatching { effect.release() }
                virtualizerProblem = "Surround strength is not supported on this phone."
                return
            }
            effect.setStrength(prefs.getInt(KEY_VIRTUALIZER, 0).coerceIn(0, 1000).toShort())
            effect.setEnabled(on)
        } catch (e: Exception) {
            runCatching { effect.release() }
            virtualizerProblem = fail("Surround", e)
            return
        }
        virtualizer = effect
        virtualizerProblem = null
    }

    /** An effect that lost its control (another app took it) is dropped so it can be created again. */
    private fun dropLostEffects() {
        equalizer?.let {
            if (!hasControl(it)) {
                Log.w(TAG, "Equalizer lost its control, creating it again")
                runCatching { it.release() }
                equalizer = null
            }
        }
        bassBoost?.let {
            if (!hasControl(it)) {
                Log.w(TAG, "Bass boost lost its control, creating it again")
                runCatching { it.release() }
                bassBoost = null
            }
        }
        virtualizer?.let {
            if (!hasControl(it)) {
                Log.w(TAG, "Surround lost its control, creating it again")
                runCatching { it.release() }
                virtualizer = null
            }
        }
    }

    private fun hasControl(effect: AudioEffect): Boolean =
        try {
            effect.hasControl()
        } catch (e: Exception) {
            false
        }

    private fun releaseEffects() {
        releaseVisualizer()
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
    }

    // ---- State ----

    private fun publish() {
        val eq = equalizer
        if (eq == null) {
            _state.value = EqualizerState(
                problem = equalizerProblem ?: "The player's sound is not ready yet. Start playing something.",
            )
            return
        }
        val problem = listOfNotNull(
            bassProblem.takeIf { bassBoost == null },
            virtualizerProblem.takeIf { virtualizer == null },
        ).joinToString("\n").ifBlank { null }

        _state.value = EqualizerState(
            available = true,
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            bands = bands,
            levelsMb = readLevels(eq),
            presets = presets,
            preset = prefs.getInt(KEY_PRESET, -1).takeIf { it in presets.indices } ?: -1,
            bassSupported = bassBoost != null,
            bass = prefs.getInt(KEY_BASS, 0).coerceIn(0, 1000),
            virtualizerSupported = virtualizer != null,
            virtualizer = prefs.getInt(KEY_VIRTUALIZER, 0).coerceIn(0, 1000),
            problem = problem,
        )
    }

    private fun readLevels(eq: Equalizer): List<Int> =
        List(bands.size) { index ->
            guarded("Equalizer") { eq.getBandLevel(index.toShort()).toInt() } ?: 0
        }

    private fun persistLevels(eq: Equalizer) {
        prefs.edit().putString(KEY_LEVELS, readLevels(eq).joinToString(",")).apply()
    }

    private fun ensureOn() {
        if (!prefs.getBoolean(KEY_ENABLED, false)) setEnabled(true)
    }

    // ---- Helpers ----

    private fun <T> guarded(what: String, block: () -> T): T? =
        try {
            block()
        } catch (e: Exception) {
            Log.w(TAG, "$what call failed", e)
            null
        }

    private fun fail(what: String, e: Exception): String {
        val reason = e.message?.let { ": $it" }.orEmpty()
        val message = "$what could not start (${e.javaClass.simpleName}$reason)"
        Log.w(TAG, message, e)
        return message
    }

    private fun queryDeviceEffects() {
        if (effectsQueried) return
        effectsQueried = true
        try {
            val list = AudioEffect.queryEffects()
            if (list != null) {
                deviceEffectTypes = list.map { it.type }.toSet()
                Log.i(TAG, "Effects on this phone: " + list.joinToString { "${it.name} (${it.implementor})" })
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not list the effects of this phone", e)
        }
    }

    private fun deviceHas(type: UUID): Boolean = deviceEffectTypes?.contains(type) ?: true
}