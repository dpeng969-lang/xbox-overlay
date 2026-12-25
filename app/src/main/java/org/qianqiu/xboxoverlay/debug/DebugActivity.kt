package org.qianqiu.xboxoverlay.debug

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.qianqiu.xboxoverlay.data.Prefs
import org.qianqiu.xboxoverlay.input.GamepadRepository
import org.qianqiu.xboxoverlay.shizuku.ShizukuManager
import java.util.Locale
import kotlin.math.roundToInt

class DebugActivity : Activity(), ShizukuManager.Listener {

    private lateinit var shizukuStatus: TextView
    private lateinit var devicesText: TextView
    private lateinit var axesText: TextView
    private lateinit var nodeText: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        ShizukuManager.init(this)
        buildUi()
        ShizukuManager.addListener(this)
    }

    override fun onResume() {
        super.onResume()
        handler.post(tick)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onDestroy() {
        ShizukuManager.removeListener(this)
        super.onDestroy()
    }

    override fun onShizukuStateChanged(state: ShizukuManager.State, message: String) {
        runOnUiThread { refresh() }
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(0xFFF6F7F9.toInt()) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(20), dp(16), dp(24))
        }
        scroll.addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        root.addView(TextView(this).apply {
            text = "调试面板"
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF23262E.toInt())
        })

        val shizukuCard = card()
        shizukuCard.addView(title("Shizuku 状态"))
        shizukuStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF5A6270.toInt())
            setPadding(0, dp(6), 0, dp(8))
        }
        shizukuCard.addView(shizukuStatus)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(button("刷新") { ShizukuManager.refreshState() })
        row.addView(button("授权") { ShizukuManager.requestPermission(this) })
        shizukuCard.addView(row)

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(button("启动监听") {
            ShizukuManager.startStream(GamepadRepository.state.deviceName)
        })
        row2.addView(button("停止") { ShizukuManager.stopStream() })
        shizukuCard.addView(row2)
        root.addView(shizukuCard)

        val deviceCard = card()
        deviceCard.addView(title("输入设备"))
        devicesText = TextView(this).apply {
            textSize = 12f
            setTextColor(0xFF3A3F4A.toInt())
            setPadding(0, dp(6), 0, dp(6))
        }
        deviceCard.addView(devicesText)
        deviceCard.addView(button("读取 /dev/input（需 Shizuku）") {
            ShizukuManager.dumpDevices { text -> runOnUiThread { nodeText.text = text } }
        })
        nodeText = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(0xFF5A6270.toInt())
            setPadding(0, dp(6), 0, 0)
        }
        deviceCard.addView(nodeText)
        root.addView(deviceCard)

        val axisCard = card()
        axisCard.addView(title("实时轴数据"))
        axesText = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(0xFF3A3F4A.toInt())
            setPadding(0, dp(6), 0, 0)
        }
        axisCard.addView(axesText)
        root.addView(axisCard)

        val logCard = card()
        logCard.addView(title("事件日志"))
        logScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(260)
            )
        }
        logView = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(0xFF3A3F4A.toInt())
        }
        logScroll.addView(logView)
        logCard.addView(logScroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(260)
        ).apply { topMargin = dp(6) })
        logCard.addView(button("清空日志") {
            DebugLog.clear()
            refresh()
        })
        root.addView(logCard)

        setContentView(scroll)
    }

    private fun refresh() {
        val st = ShizukuManager.state
        shizukuStatus.text = "${labelOf(st)}\n${ShizukuManager.statusMessage}"

        val devices = GamepadRepository.devices
        devicesText.text = if (devices.isEmpty()) {
            "未发现手柄设备"
        } else {
            devices.joinToString("\n") { d ->
                String.format(
                    Locale.US,
                    "#%d  %s\n    sources=0x%x  vendor=0x%04x  product=0x%04x  轴=%d",
                    d.id, d.name, d.sources, d.vendorId, d.productId,
                    if (d.hasAnalog) 1 else 0
                )
            }
        }

        val s = GamepadRepository.state
        axesText.text = String.format(
            Locale.US,
            "设备：%s\nLX %+.3f  LY %+.3f\nRX %+.3f  RY %+.3f\nLT %d%%  RT %d%%\nDPAD %d,%d\n按键位图 0x%04x",
            s.deviceName.ifEmpty { "无" }, s.lx, s.ly, s.rx, s.ry,
            s.ltPercent, s.rtPercent, s.dpadX, s.dpadY, s.buttons
        )

        logView.text = DebugLog.snapshot().joinToString("\n")
        logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun labelOf(s: ShizukuManager.State): String = when (s) {
        ShizukuManager.State.NOT_INSTALLED -> "未安装"
        ShizukuManager.State.NOT_RUNNING -> "未运行"
        ShizukuManager.State.NEED_AUTH -> "等待授权"
        ShizukuManager.State.GRANTED -> "已授权"
        ShizukuManager.State.LEGACY -> "版本过旧"
        ShizukuManager.State.ERROR -> "异常"
    }

    private fun button(text: String, onClick: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 12f
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setColor(Color.WHITE)
            setStroke(dp(1), 0xFFE6E9EF.toInt())
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) }
    }

    private fun title(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 16f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(0xFF23262E.toInt())
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()
}
