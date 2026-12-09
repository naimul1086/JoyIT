package com.example.joyit.service.convert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val CHANNEL_ID = "joyit_convert"
private const val PROGRESS_ID = 4101
private const val RESULT_ID = 4102
private const val ACTION_CANCEL = "com.example.joyit.action.CANCEL_CONVERT"
private const val WAKE_LOCK_MS = 3L * 60 * 60 * 1000

/** Keeps the app running, with a notification, while a video is converted to audio. */
@AndroidEntryPoint
class ConvertService : Service() {

    @Inject
    lateinit var converter: AudioConverter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var watcher: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            converter.cancel()
            stopSelf()
            return START_NOT_STICKY
        }

        createChannel()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, PROGRESS_ID, progressNotification("Starting…", "MP3", 0), type)
        acquireWakeLock()

        watcher?.cancel()
        watcher = scope.launch {
            converter.state.collect { state ->
                when (state) {
                    is ConvertState.Running -> notify(
                        PROGRESS_ID,
                        progressNotification("${state.title}.${state.extension}", state.extension, state.percent),
                    )
                    is ConvertState.Done -> finish(
                        "Audio saved",
                        "${state.title}.${state.extension} · ${state.folder}",
                    )
                    is ConvertState.Failed -> finish("Could not convert", state.message)
                    ConvertState.Idle -> finish(null, null)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun finish(title: String?, text: String?) {
        watcher?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (title != null) {
            val result = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(text.orEmpty())
                .setAutoCancel(true)
                .setContentIntent(openAppIntent())
                .build()
            notify(RESULT_ID, result)
        }
        stopSelf()
    }

    private fun progressNotification(title: String, extension: String, percent: Int): Notification {
        val cancel = PendingIntent.getService(
            this,
            0,
            Intent(this, ConvertService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Converting to ${extension.uppercase()}… $percent%")
            .setContentText(title)
            .setProgress(100, percent, percent <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent())
            .addAction(0, "Cancel", cancel)
            .build()
    }

    private fun openAppIntent(): PendingIntent? {
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        return PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun notify(id: Int, notification: Notification) {
        try {
            getSystemService(NotificationManager::class.java).notify(id, notification)
        } catch (e: Exception) {
            // Notifications are not allowed: the conversion still runs.
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Audio conversion", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val power = getSystemService(PowerManager::class.java)
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "JoyIT:convert").apply {
            acquire(WAKE_LOCK_MS)
        }
    }

    override fun onDestroy() {
        runCatching { wakeLock?.release() }
        wakeLock = null
        scope.cancel()
        super.onDestroy()
    }
}