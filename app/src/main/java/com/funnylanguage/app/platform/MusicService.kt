package com.funnylanguage.app.platform

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.funnylanguage.app.FunnyLanguageApp
import com.funnylanguage.app.R
import kotlinx.coroutines.launch

/**
 * Dịch vụ chạy trước trong lúc đồng hồ đếm và có nhạc nền, để hệ thống không tắt app khi tắt màn hình.
 * Việc phát nhạc vẫn do [MusicController] điều khiển.
 */
class MusicService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Đã gọi startForegroundService thì bắt buộc gọi startForeground, kể cả khi sắp dừng.
        showForeground()
        running = this
        if (intent?.action == TURN_OFF) {
            val app = application as FunnyLanguageApp
            app.scope.launch { app.container.music.setEnabled(false) }
        }
        if (!wanted) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        if (running === this) running = null
        super.onDestroy()
    }

    private fun showForeground() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Nhạc nền", NotificationManager.IMPORTANCE_LOW)
        )
        val turnOff = PendingIntent.getService(
            this,
            0,
            Intent(this, MusicService::class.java).setAction(TURN_OFF),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Kotori đang phát nhạc nền")
            .setContentText("Nhạc chạy cùng đồng hồ học.")
            .setContentIntent(openApp(this))
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Tắt nhạc", turnOff).build())
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL = "background_music"
        private const val NOTIFICATION_ID = 30
        private const val TURN_OFF = "turn_off"

        // Chỉ đụng đến từ luồng giao diện.
        private var wanted = false
        private var running: MusicService? = null

        fun start(context: Context) {
            wanted = true
            try {
                context.startForegroundService(Intent(context, MusicService::class.java))
            } catch (e: IllegalStateException) {
                // Hệ thống không cho bật từ nền; nhạc vẫn phát chừng nào app còn sống.
                wanted = false
            }
        }

        fun stop() {
            wanted = false
            // Dịch vụ chưa kịp chạy thì nó tự dừng trong onStartCommand.
            running?.stopSelf()
        }
    }
}
