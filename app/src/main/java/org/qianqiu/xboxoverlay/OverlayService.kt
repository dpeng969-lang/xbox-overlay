package org.qianqiu.xboxoverlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import org.qianqiu.xboxoverlay.data.Prefs
import org.qianqiu.xboxoverlay.input.GamepadDevice
import org.qianqiu.xboxoverlay.input.GamepadRepository
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.overlay.OverlayController

class OverlayService : Service(), GamepadRepository.Listener {

    private var controller: OverlayController? = null

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        startForeground(NOTIFICATION_ID, buildNotification())

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        controller = OverlayController(this).also { it.show() }
        GamepadRepository.addListener(this)
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_REFRESH -> controller?.applyPrefs()
            ACTION_TOGGLE_COMPACT -> {
                Prefs.compactMode = !Prefs.compactMode
                controller?.applyPrefs()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        GamepadRepository.removeListener(this)
        controller?.hide()
        controller = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStateChanged(state: GamepadState) {
        controller?.updateState(state)
    }

    override fun onDevicesChanged(devices: List<GamepadDevice>) = Unit

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Xbox Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(channel)
        }

        val openIntent = PendingIntent.getActivity(
            this, 1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 2,
            Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("Xbox Overlay 正在运行")
            .setContentText("手柄状态悬浮窗")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "关闭悬浮窗", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "xbox_overlay_status"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_STOP = "org.qianqiu.xboxoverlay.action.STOP"
        const val ACTION_REFRESH = "org.qianqiu.xboxoverlay.action.REFRESH"
        const val ACTION_TOGGLE_COMPACT = "org.qianqiu.xboxoverlay.action.TOGGLE_COMPACT"

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }

        fun refresh(context: Context) {
            if (!isRunning) return
            runCatching {
                context.startService(
                    Intent(context, OverlayService::class.java).setAction(ACTION_REFRESH)
                )
            }
        }
    }
}
