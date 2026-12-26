package org.qianqiu.xboxoverlay.debug

import android.app.Activity
import android.graphics.Typeface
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
import org.qianqiu.xboxoverlay.ui.MiuixStyle
import org.qianqiu.xboxoverlay.ui.miuixButton
import org.qianqiu.xboxoverlay.ui.miuixCard
import org.qianqiu.xboxoverlay.ui.miuixDp
import org.qianqiu.xboxoverlay.ui.miuixTitle
import java.util.Locale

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
        val scroll = ScrollView(this).apply { setBackgroundColor(MiuixStyle.BG) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(miuixDp(16), miuixDp(28), miuixDp(16), miuixDp(28))
        }
        scroll.addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        root.addView(TextView(this).apply {
            text = "调试面板"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(MiuixStyle.TEXT)
            setPadding(0, 0, 0, miuixDp(16))
        })

        val shizukuCard = miuixCard()
        shizukuCard.addView(miuixTitle("Shizuku 状态"))
        shizukuStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(MiuixStyle.SUB)
            setPadding(0, miuixDp(6), 0, miuixDp(8))
        }
        shizukuCard.addView(shizukuStatus)
        shizukuCard.addView(row(
            smallButton("刷新状态") { ShizukuManager.refreshState() },
            smallButton("请求授权") { ShizukuManager.requestPermission(this) }
        ))
        shizukuCard.addView(row(
            smallButton("启动监听") { ShizukuManager.startStream(GamepadRepository.state.deviceName) },
            smallButton("停止监听") { ShizukuManager.stopStream() }
        ))
        root.addView(shizukuCard)

        val deviceCard = miuixCard()
        deviceCard.addView(miuixTitle("输入设备"))
        devicesText = TextView(this).apply {
            textSize = 12f
            setTextColor(MiuixStyle.TEXT)
            setPadding(0, miuixDp(6), 0, miuixDp(6))
            setLineSpacing(0f, 1.2f)
        }
        deviceCard.addView(devicesText)
        deviceCard.addView(miuixButton("读取 /dev/input（需 Shizuku）", primary = false) {
            ShizukuManager.dumpDevices { text -> runOnUiThread { nodeText.text = text } }
        })
        nodeText = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(MiuixStyle.SUB)
            setPadding(0, miuixDp(8), 0, 0)
        }
        deviceCard.addView(nodeText)
        root.addView(deviceCard)

        val axisCard = miuixCard()
        axisCard.addView(miuixTitle("实时轴数据"))
        axesText = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setTextColor(MiuixStyle.TEXT)
            setPadding(0, miuixDp(6), 0, 0)
        }
        axisCard.addView(axesText)
        root.addView(axisCard)

        val logCard = miuixCard()
        logCard.addView(miuixTitle("事件日志"))
        logScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, miuixDp(260)
            ).apply { topMargin = miuixDp(6) }
        }
        logView = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(MiuixStyle.TEXT)
        }
        logScroll.addView(logView)
        logCard.addView(logScroll)
        logCard.addView(miuixButton("清空日志", primary = false) {
            DebugLog.clear()
            refresh()
        })
        root.addView(logCard)

        setContentView(scroll)
    }

    private fun row(a: Button, b: Button): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, miuixDp(8), 0, 0)
        a.layoutParams = LinearLayout.LayoutParams(0, miuixDp(44), 1f).apply { rightMargin = miuixDp(6) }
        b.layoutParams = LinearLayout.LayoutParams(0, miuixDp(44), 1f).apply { leftMargin = miuixDp(6) }
        addView(a)
        addView(b)
    }

    private fun smallButton(text: String, onClick: () -> Unit): Button =
        miuixButton(text, primary = false, onClick = onClick).apply { textSize = 13f }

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
}
