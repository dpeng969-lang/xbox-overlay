package org.qianqiu.xboxoverlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var panel: TextView

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        panel = TextView(this).apply {
            text = "XBOX  ·  WAITING"
            textSize = 13f
            setTextColor(Color.WHITE)
            setBackgroundColor(0xCC171717.toInt())
            setPadding(22, 16, 22, 16)
        }
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        val type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type, flags, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 24; y = 120 }
        wm.addView(panel, params)
    }

    override fun onDestroy() {
        if (::panel.isInitialized) wm.removeView(panel)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        @Volatile private var instance: OverlayService? = null
        fun update(value: String) { instance?.runOnUi(value) }
    }

    private fun runOnUi(value: String) {
        panel.post { panel.text = "XBOX INPUT\n$value" }
    }
}
