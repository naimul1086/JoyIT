package com.example.joyit.feature.equalizer

import androidx.lifecycle.ViewModel
import com.example.joyit.service.playback.EqualizerManager
import com.example.joyit.service.playback.EqualizerState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val manager: EqualizerManager,
) : ViewModel() {

    val state: StateFlow<EqualizerState> = manager.state
    val spectrum: StateFlow<List<Float>> = manager.spectrum
    val spectrumPermissionGranted: StateFlow<Boolean> = manager.spectrumPermissionGranted

    fun setEnabled(on: Boolean) = manager.setEnabled(on)

    fun setBand(index: Int, levelMb: Int) = manager.setBand(index, levelMb)

    fun selectPreset(index: Int) = manager.selectPreset(index)

    fun setBass(strength: Int) = manager.setBass(strength)

    fun setVirtualizer(strength: Int) = manager.setVirtualizer(strength)

    fun reset() = manager.reset()

    /** Tries again for any effect that did not start. */
    fun retry() = manager.retry()

    fun startSpectrum() = manager.startSpectrum()

    fun stopSpectrum() = manager.stopSpectrum()

    fun onSpectrumPermissionChanged() = manager.onSpectrumPermissionChanged()
}