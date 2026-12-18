package org.qianqiu.xboxoverlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var panel: TextView? = null

    override fun onCreate() {
        super.onCreate()

        startForeground(1001, makeNotification())
        instance = this

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        windowManager =
            getSystemService(Context.WINDOW_SERVICE) as WindowManager

        panel = TextView(this).apply {
            text = "Xbox Overlay\n等待手柄输入…"
            textSize = 14f
            setTextColor(Color.WHITE)
            setBackgroundColor(0xCC24242A.toInt())
            setPadding(18, 14, 18, 14)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 160
        }

        windowManager?.addView(panel, params)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        instance = null

        panel?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }

        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun makeNotification(): Notification {
        val channelId = "xbox_overlay_status"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "Xbox Overlay",
                NotificationManager.IMPORTANCE_LOW
            )

            (getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager).createNotificationChannel(channel)
        }

        return if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
                .setContentTitle("Xbox Overlay 正在运行")
                .setContentText("手柄状态显示服务")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Xbox Overlay 正在运行")
                .setContentText("手柄状态显示服务")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        }
    }

    companion object {
        @Volatile
        private var instance: OverlayService? = null

        fun update(text: String) {
            instance?.panel?.post {
                instance?.panel?.text = text
            }
        }
    }
}
