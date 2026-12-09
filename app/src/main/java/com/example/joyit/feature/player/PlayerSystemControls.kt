package com.example.joyit.feature.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import kotlin.math.roundToInt

/** Brightness of this window only. [reset] hands control back to the system when the player closes. */
class BrightnessController(private val activity: Activity?) {

    fun current(): Float {
        val act = activity ?: return 0.5f
        val set = act.window.attributes.screenBrightness
        if (set >= 0f) return set.coerceIn(0f, 1f)
        return try {
            Settings.System.getInt(act.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
        } catch (e: Settings.SettingNotFoundException) {
            0.5f
        }
    }

    fun set(value: Float) {
        val window = activity?.window ?: return
        val attrs = window.attributes
        attrs.screenBrightness = value.coerceIn(0f, 1f)
        window.attributes = attrs
    }

    fun reset() {
        val window = activity?.window ?: return
        val attrs = window.attributes
        attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = attrs
    }
}

/** The phone's media volume (the same one the volume keys change). */
class VolumeController(context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    fun current(): Float =
        audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume

    fun set(fraction: Float) {
        val level = (fraction.coerceIn(0f, 1f) * maxVolume).roundToInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
    }
}