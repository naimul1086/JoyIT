package com.example.joyit.core.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class MediaAccessState(
    val videoGranted: Boolean,
    val audioGranted: Boolean,
    /** Android 14+: user allowed only selected photos/videos. */
    val videoPartial: Boolean,
) {
    val canReadVideo: Boolean get() = videoGranted || videoPartial
    val canReadAudio: Boolean get() = audioGranted
    val canReadAnything: Boolean get() = canReadVideo || canReadAudio
    val isFull: Boolean get() = videoGranted && audioGranted
}

object MediaPermissions {

    fun required(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        )
    }

    fun check(context: Context): MediaAccessState {
        fun granted(permission: String) =
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            MediaAccessState(
                videoGranted = granted(Manifest.permission.READ_MEDIA_VIDEO),
                audioGranted = granted(Manifest.permission.READ_MEDIA_AUDIO),
                videoPartial = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                        granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED),
            )
        } else {
            val g = granted(Manifest.permission.READ_EXTERNAL_STORAGE)
            MediaAccessState(videoGranted = g, audioGranted = g, videoPartial = false)
        }
    }
}