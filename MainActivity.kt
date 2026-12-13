package org.qianqiu.xboxoverlay

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var details: TextView
    private var overlayStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        status = TextView(this).apply { textSize = 20f; text = "Xbox Overlay · 手柄测试器" }
        details = TextView(this).apply { textSize = 15f; text = "请连接 Xbox 手柄，然后按下任意按键。" }
        val permission = Button(this).apply {
            text = "授予悬浮窗权限"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        }
        val start = Button(this).apply {
            text = "启动悬浮窗（测试模式）"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(Intent(this@MainActivity, OverlayService::class.java))
                    overlayStarted = true
                    status.text = "悬浮窗已启动；当前仅在本测试应用获得手柄输入时更新。"
                } else status.text = "请先授予悬浮窗权限。"
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            addView(status); addView(details); addView(permission); addView(start)
        }
        setContentView(layout)
        refreshDevices()
    }

    private fun refreshDevices() {
        val pads = InputDevice.getDeviceIds().mapNotNull { InputDevice.getDevice(it) }
            .filter { it.sources and InputDevice.SOURCE_GAMEPAD == InputDevice.SOURCE_GAMEPAD ||
                      it.sources and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK }
        details.text = if (pads.isEmpty()) "未发现游戏手柄。请通过蓝牙或 USB 连接 Xbox 手柄。"
            else pads.joinToString("\n") { "设备：${it.name}\nID：${it.id}\nSources：${it.sources}" }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP) {
            val label = KeyEvent.keyCodeToString(event.keyCode)
            details.text = "$label · ${if (event.action == KeyEvent.ACTION_DOWN) "按下" else "释放"}"
            OverlayService.update("key:$label:${event.action == KeyEvent.ACTION_DOWN}")
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (event.source and InputDevice.SOURCE_JOYSTICK == InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE) {
            val x = event.getAxisValue(MotionEvent.AXIS_X)
            val y = event.getAxisValue(MotionEvent.AXIS_Y)
            val rx = event.getAxisValue(MotionEvent.AXIS_Z)
            val ry = event.getAxisValue(MotionEvent.AXIS_RZ)
            val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
            val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)
            val line = "LX %.2f  LY %.2f\nRX %.2f  RY %.2f\nLT %.2f  RT %.2f"
                .format(x, y, rx, ry, lt, rt)
            details.text = line
            OverlayService.update(line)
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}
