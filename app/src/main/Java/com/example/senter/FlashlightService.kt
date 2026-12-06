package com.example.senter

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service yang menjaga senter tetap menyala / berkedip
 * walau aplikasi ditutup. Berhenti sendiri saat state menjadi OFF.
 */
class FlashlightService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var torch: Torch
    private var job: Job? = null

    override fun onCreate() {
        super.onCreate()
        torch = Torch(this)
        FlashlightStore.init(this)
        val channel = NotificationChannel(CHANNEL_ID, "Senter", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
        if (intent?.action == ACTION_OFF) FlashlightStore.setOn(false)

        if (job == null) {
            job = scope.launch {
                FlashlightStore.state.collectLatest { apply(it) }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun apply(s: FlashState) {
        if (!s.isOn) {
            torch.off()
            stopSelf()
            return
        }
        if (s.blink == BlinkMode.OFF) {
            torch.on(s.brightness)
        } else {
            while (true) {
                torch.on(s.brightness)
                delay(s.blink.periodMs)
                torch.off()
                delay(s.blink.periodMs)
            }
        }
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val off = PendingIntent.getService(
            this, 1, Intent(this, FlashlightService::class.java).setAction(ACTION_OFF),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_flashlight)
            .setContentTitle("Senter menyala")
            .setContentIntent(open)
            .addAction(0, "Matikan", off)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        torch.off()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_OFF = "com.example.senter.OFF"
        private const val CHANNEL_ID = "flashlight"
        private const val NOTIF_ID = 1
    }
}
