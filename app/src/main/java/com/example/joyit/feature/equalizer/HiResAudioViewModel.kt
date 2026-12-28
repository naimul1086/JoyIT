package com.example.joyit.feature.equalizer

import androidx.lifecycle.ViewModel
import com.example.joyit.service.playback.AudioPathInfo
import com.example.joyit.service.playback.CrossfeedPreset
import com.example.joyit.service.playback.HiResAudioManager
import com.example.joyit.service.playback.HiResAudioState
import com.example.joyit.service.playback.HiResMeterState
import com.example.joyit.service.playback.HiResPreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * ViewModel bridging JoyIT's 64-bit Hi-Res DSP engine ([HiResAudioManager])
 * and live signal-chain telemetry ([AudioPathInfo]) into Compose UI.
 */
@HiltViewModel
class HiResAudioViewModel @Inject constructor(
    private val manager: HiResAudioManager,
) : ViewModel() {

    val state: StateFlow<HiResAudioState> = manager.state
    val audioPath: StateFlow<AudioPathInfo> = manager.audioPath

    fun setBitPerfectMode(enabled: Boolean) = manager.setBitPerfectMode(enabled)

    fun setUsbBitPerfectEnabled(enabled: Boolean) = manager.setUsbBitPerfectEnabled(enabled)

    fun setPreferFloatOutput(enabled: Boolean) = manager.setPreferFloatOutput(enabled)

    fun setPreferFfmpegDecoder(enabled: Boolean) = manager.setPreferFfmpegDecoder(enabled)

    fun setDitherEnabled(enabled: Boolean) = manager.setDitherEnabled(enabled)

    fun setLimiterEnabled(enabled: Boolean) = manager.setLimiterEnabled(enabled)

    fun setAutoHeadroom(enabled: Boolean) = manager.setAutoHeadroom(enabled)

    fun setPreampDb(db: Float) = manager.setPreampDb(db)

    fun setEqEnabled(enabled: Boolean) = manager.setEqEnabled(enabled)

    fun selectPreset(preset: HiResPreset) = manager.selectPreset(preset)

    fun setBandGain(index: Int, gainDb: Float) = manager.setBandGain(index, gainDb)

    fun setBandQ(index: Int, q: Float) = manager.setBandQ(index, q)

    fun setToneBassDb(db: Float) = manager.setToneBassDb(db)

    fun setToneTrebleDb(db: Float) = manager.setToneTrebleDb(db)

    fun setCrossfeed(preset: CrossfeedPreset) = manager.setCrossfeed(preset)

    fun setStereoWidth(width: Float) = manager.setStereoWidth(width)

    fun setBalance(balance: Float) = manager.setBalance(balance)

    fun resetDsp() = manager.resetDsp()

    fun readMeter(): HiResMeterState = manager.readMeter()

    fun resetPeakHold() = manager.resetPeakHold()
}