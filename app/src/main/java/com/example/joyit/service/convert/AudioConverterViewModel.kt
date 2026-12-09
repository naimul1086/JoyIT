package com.example.joyit.feature.convert

import androidx.lifecycle.ViewModel
import com.example.joyit.domain.model.MediaTarget
import com.example.joyit.service.convert.AudioConverter
import com.example.joyit.service.convert.AudioExportOptions
import com.example.joyit.service.convert.ConvertState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AudioConvertViewModel @Inject constructor(
    private val converter: AudioConverter,
) : ViewModel() {

    val state: StateFlow<ConvertState> = converter.state

    fun convert(
        target: MediaTarget,
        options: AudioExportOptions = AudioExportOptions(),
    ): Boolean = converter.convert(target, options)

    fun cancel() = converter.cancel()

    fun dismiss() = converter.dismiss()

    suspend fun isConverted(target: MediaTarget): Boolean = converter.isConverted(target)
}