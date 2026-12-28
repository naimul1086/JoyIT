package com.example.joyit.service.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.RequiresApi
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

private const val TAG = "JoyBitPerfect"

data class OutputRouteSnapshot(
    val routeType: OutputRouteType = OutputRouteType.UNKNOWN,
    val deviceName: String = "System Output",
    val usbBitPerfectActive: Boolean = false,
    val bitPerfectApiSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
    val negotiatedSampleRateHz: Int = 0,
    val negotiatedBitDepth: Int = 0,
    val statusNote: String? = null,
)

/**
 * Monitors active audio output routes and negotiates Android 14+ (API 34+)
 * native USB DAC bit-perfect mixer behavior (`MIXER_BEHAVIOR_BIT_PERFECT`)
 * with zero custom C++ libusb driver required.
 */
@Singleton
class BitPerfectOutputManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var registered = false
    private var wantUsbBitPerfect = true
    private var sourceSampleRateHz = 0
    private var sourceBitDepth = 0
    private var sourceFloat = false
    private var sourceChannels = 2

    private var activeUsbDevice: AudioDeviceInfo? = null
    private var activeAttributes: AudioAttributes? = null

    private val _routeState = MutableStateFlow(
        OutputRouteSnapshot(
            bitPerfectApiSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
        ),
    )
    val routeState: StateFlow<OutputRouteSnapshot> = _routeState.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            refreshAndApply()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            refreshAndApply()
        }
    }

    fun start() {
        if (registered) return
        registered = true
        audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
        refreshAndApply()
    }

    fun stop() {
        if (!registered) return
        registered = false
        clearPreferredMixer()
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
    }

    fun updateRequest(
        usbBitPerfectEnabled: Boolean,
        sampleRateHz: Int,
        bitDepth: Int,
        isFloat: Boolean,
        channels: Int,
    ) {
        val changed = wantUsbBitPerfect != usbBitPerfectEnabled ||
                sourceSampleRateHz != sampleRateHz ||
                sourceBitDepth != bitDepth ||
                sourceFloat != isFloat ||
                sourceChannels != channels
        wantUsbBitPerfect = usbBitPerfectEnabled
        sourceSampleRateHz = sampleRateHz
        sourceBitDepth = bitDepth
        sourceFloat = isFloat
        sourceChannels = channels.coerceAtLeast(1)
        if (changed) {
            refreshAndApply()
        }
    }

    private fun refreshAndApply() {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())

        val preferred = pickPrimaryOutput(outputs)
        val routeType = classifyDevice(preferred)
        val deviceName = preferred?.productName?.toString()?.takeIf { it.isNotBlank() }
            ?: routeType.label

        if (routeType == OutputRouteType.USB_DAC &&
            preferred != null &&
            wantUsbBitPerfect &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            applyUsbBitPerfectApi34(preferred, deviceName)
        } else {
            clearPreferredMixer()
            val note = when {
                routeType == OutputRouteType.USB_DAC && !wantUsbBitPerfect ->
                    "USB DAC detected · Bit-Perfect toggle is off"
                routeType == OutputRouteType.USB_DAC && Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                    "USB DAC detected · OS bit-perfect mixer requires Android 14+"
                routeType == OutputRouteType.BLUETOOTH ->
                    "Wireless codec active (device Bluetooth stack handles final resample)"
                else -> null
            }
            _routeState.value = OutputRouteSnapshot(
                routeType = routeType,
                deviceName = deviceName,
                usbBitPerfectActive = false,
                bitPerfectApiSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                negotiatedSampleRateHz = 0,
                negotiatedBitDepth = 0,
                statusNote = note,
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun applyUsbBitPerfectApi34(device: AudioDeviceInfo, deviceName: String) {
        val mediaAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val supported = runCatching {
            audioManager.getSupportedMixerAttributes(device)
        }.getOrDefault(emptyList())

        val bitPerfectOptions = supported.filter {
            it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT
        }

        if (bitPerfectOptions.isEmpty()) {
            clearPreferredMixer()
            _routeState.value = OutputRouteSnapshot(
                routeType = OutputRouteType.USB_DAC,
                deviceName = deviceName,
                usbBitPerfectActive = false,
                bitPerfectApiSupported = true,
                statusNote = "This USB DAC does not advertise bit-perfect mixer modes",
            )
            return
        }

        val targetRate = sourceSampleRateHz.takeIf { it > 0 } ?: 48_000
        val chosen = bitPerfectOptions.minByOrNull { option ->
            val fmt = option.format
            val ratePenalty = abs(fmt.sampleRate - targetRate) * 10
            val bitDepth = encodingToBitDepth(fmt.encoding)
            val wantedDepth = when {
                sourceFloat -> 32
                sourceBitDepth > 0 -> sourceBitDepth
                else -> 24
            }
            val depthPenalty = if (bitDepth >= wantedDepth) bitDepth - wantedDepth else (wantedDepth - bitDepth) * 4
            val chPenalty = abs(fmt.channelCount - sourceChannels) * 500
            ratePenalty + depthPenalty + chPenalty
        }

        if (chosen == null) {
            clearPreferredMixer()
            return
        }

        val ok = runCatching {
            audioManager.setPreferredMixerAttributes(mediaAttrs, device, chosen)
        }.onFailure { err ->
            Log.w(TAG, "setPreferredMixerAttributes failed", err)
        }.getOrDefault(false)

        if (ok) {
            activeUsbDevice = device
            activeAttributes = mediaAttrs
            val fmt = chosen.format
            val bitDepth = encodingToBitDepth(fmt.encoding)
            Log.i(TAG, "USB Bit-Perfect active on $deviceName: ${fmt.sampleRate} Hz / ${bitDepth}-bit")
            _routeState.value = OutputRouteSnapshot(
                routeType = OutputRouteType.USB_DAC,
                deviceName = deviceName,
                usbBitPerfectActive = true,
                bitPerfectApiSupported = true,
                negotiatedSampleRateHz = fmt.sampleRate,
                negotiatedBitDepth = bitDepth,
                statusNote = "OS mixer bypassed (Bit-Perfect USB)",
            )
        } else {
            clearPreferredMixer()
            _routeState.value = OutputRouteSnapshot(
                routeType = OutputRouteType.USB_DAC,
                deviceName = deviceName,
                usbBitPerfectActive = false,
                bitPerfectApiSupported = true,
                statusNote = "Android declined bit-perfect mixer request for this DAC",
            )
        }
    }

    private fun clearPreferredMixer() {
        val dev = activeUsbDevice
        val attrs = activeAttributes
        activeUsbDevice = null
        activeAttributes = null
        if (dev != null && attrs != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                audioManager.clearPreferredMixerAttributes(attrs, dev)
            }
        }
    }

    private fun pickPrimaryOutput(devices: Array<AudioDeviceInfo>): AudioDeviceInfo? {
        val usb = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
        if (usb != null) return usb
        val wired = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_LINE_ANALOG ||
                    it.type == AudioDeviceInfo.TYPE_LINE_DIGITAL
        }
        if (wired != null) return wired
        val bt = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
        if (bt != null) return bt
        return devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
            ?: devices.firstOrNull()
    }

    private fun classifyDevice(device: AudioDeviceInfo?): OutputRouteType = when (device?.type) {
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
            -> OutputRouteType.USB_DAC
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_LINE_DIGITAL,
            -> OutputRouteType.WIRED
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> OutputRouteType.BLUETOOTH
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> OutputRouteType.SPEAKER
        else -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (device?.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        device?.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
            ) {
                OutputRouteType.BLUETOOTH
            } else {
                OutputRouteType.UNKNOWN
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun encodingToBitDepth(encoding: Int): Int = when (encoding) {
        AudioFormat.ENCODING_PCM_16BIT -> 16
        AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
        AudioFormat.ENCODING_PCM_32BIT,
        AudioFormat.ENCODING_PCM_FLOAT,
            -> 32
        else -> 0
    }
}