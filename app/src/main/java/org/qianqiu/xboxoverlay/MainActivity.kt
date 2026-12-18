package org.qianqiu.xboxoverlay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.net.Uri
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val pressed = linkedSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.rgb(248, 248, 250))
        }

        val title = TextView(this).apply {
            text = "Xbox Overlay"
            textSize = 28f
            setTextColor(Color.rgb(235, 70, 145))
        }

        status = TextView(this).apply {
            text = "连接 Xbox 手柄后，按下按键查看输入状态。\n\n提示：当前版本只在本应用处于前台时读取输入。"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(0, 24, 0, 24)
        }

        val overlay = Button(this).apply {
            text = "开启悬浮窗"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    startForegroundService(
                        Intent(this@MainActivity, OverlayService::class.java)
                    )
                    status.text = "悬浮窗已请求开启。手柄输入读取仍受 Android 系统焦点限制。"
                }
            }
        }

        root.addView(title)
        root.addView(status)
        root.addView(overlay)
        setContentView(root)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val name = KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        pressed.add(name)
        showInput()
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        pressed.remove(
            KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        )
        showInput()
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (
            event.source and InputDevice.SOURCE_JOYSTICK ==
            InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val lx = event.getAxisValue(MotionEvent.AXIS_X)
            val ly = event.getAxisValue(MotionEvent.AXIS_Y)
            val rx = event.getAxisValue(MotionEvent.AXIS_Z)
            val ry = event.getAxisValue(MotionEvent.AXIS_RZ)
            val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
            val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)

            status.text = """
                手柄输入
                左摇杆：${fmt(lx)}, ${fmt(ly)}
                右摇杆：${fmt(rx)}, ${fmt(ry)}
                LT：${fmt(lt)}  RT：${fmt(rt)}
                按键：${pressed.joinToString().ifEmpty { "无" }}
            """.trimIndent()

            OverlayService.update(status.text.toString())
            return true
        }

        return super.onGenericMotionEvent(event)
    }

    private fun showInput() {
        status.text = "按键：${pressed.joinToString().ifEmpty { "无" }}"
        OverlayService.update(status.text.toString())
    }

    private fun fmt(value: Float) = "%.2f".format(value)
}
