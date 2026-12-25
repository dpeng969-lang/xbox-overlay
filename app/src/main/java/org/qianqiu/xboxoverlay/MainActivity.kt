package org.qianqiu.xboxoverlay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import org.qianqiu.xboxoverlay.data.Prefs
import org.qianqiu.xboxoverlay.debug.DebugActivity
import org.qianqiu.xboxoverlay.input.GamepadDevice
import org.qianqiu.xboxoverlay.input.GamepadInputManager
import org.qianqiu.xboxoverlay.input.GamepadRepository
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.overlay.XboxControllerView
import org.qianqiu.xboxoverlay.settings.SettingsActivity
import org.qianqiu.xboxoverlay.shizuku.ShizukuManager
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : Activity(), GamepadRepository.Listener, ShizukuManager.Listener {

    private lateinit var manager: GamepadInputManager
    private lateinit var statusText: TextView
    private lateinit var axisText: TextView
    private lateinit var preview: XboxControllerView
    private lateinit var deviceSpinner: Spinner
    private lateinit var overlayButton: Button
    private lateinit var shizukuStatus: TextView
    private lateinit var shizukuSwitch: Switch
    private lateinit var authButton: Button

    private var uiScheduled = false
    private var spinnerUpdating = false
    private var shizukuUpdating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        ShizukuManager.init(this)
        manager = GamepadInputManager(this)
        buildUi()
        GamepadRepository.addListener(this)
        ShizukuManager.addListener(this)
    }

    override fun onResume() {
        super.onResume()
        manager.start()
        ShizukuManager.refreshState()
        scheduleUiUpdate()
    }

    override fun onPause() {
        if (!Prefs.shizukuMode) manager.reset()
        super.onPause()
    }

    override fun onDestroy() {
        GamepadRepository.removeListener(this)
        ShizukuManager.removeListener(this)
        manager.stop()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (manager.handleKeyEvent(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: android.view.MotionEvent): Boolean {
        if (manager.handleGenericMotion(event)) return true
        return super.dispatchGenericMotionEvent(event)
    }

    override fun onStateChanged(state: GamepadState) = scheduleUiUpdate()

    override fun onDevicesChanged(devices: List<GamepadDevice>) = scheduleUiUpdate()

    override fun onShizukuStateChanged(state: ShizukuManager.State, message: String) {
        runOnUiThread { renderShizuku() }
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(0xFFF6F7F9.toInt()) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(28))
        }
        scroll.addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        root.addView(TextView(this).apply {
            text = "Xbox Overlay"
            textSize = 26f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFFEB4691.toInt())
        })
        root.addView(TextView(this).apply {
            text = "手柄输入可视化 · v${versionName()}"
            textSize = 13f
            setTextColor(0xFF8B93A2.toInt())
            setPadding(0, dp(2), 0, dp(18))
        })

        val statusCard = card()
        statusCard.addView(title("手柄状态"))
        statusText = TextView(this).apply {
            text = "正在扫描…"
            textSize = 15f
            setPadding(0, dp(8), 0, dp(10))
        }
        statusCard.addView(statusText)
        deviceSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                ArrayList<String>()
            )
        }
        statusCard.addView(deviceSpinner)
        root.addView(statusCard)

        val previewCard = card()
        previewCard.addView(title("实时预览"))
        preview = XboxControllerView(this)
        previewCard.addView(
            preview,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )
        axisText = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF5A6270.toInt())
            setPadding(0, dp(8), 0, 0)
        }
        previewCard.addView(axisText)
        root.addView(previewCard)

        val overlayCard = card()
        overlayCard.addView(title("悬浮窗"))
        overlayButton = Button(this).apply {
            text = "开启悬浮窗"
            setOnClickListener { toggleOverlay() }
        }
        overlayCard.addView(
            overlayButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )
        overlayCard.addView(Button(this).apply {
            text = "悬浮窗外观设置"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        })
        overlayCard.addView(TextView(this).apply {
            text = "提示：悬浮窗不透明度上限为 80%，避免 Android 12 拦截游戏触摸；" +
                "穿透模式下无法拖动，可在设置中切换。"
            textSize = 12f
            setTextColor(0xFF8B93A2.toInt())
            setPadding(0, dp(8), 0, 0)
        })
        root.addView(overlayCard)

        val modeCard = card()
        modeCard.addView(title("运行模式"))
        shizukuStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF5A6270.toInt())
            setPadding(0, dp(6), 0, dp(8))
        }
        modeCard.addView(shizukuStatus)

        shizukuSwitch = Switch(this).apply {
            text = "Shizuku 高级调试模式"
            textSize = 14f
            isChecked = Prefs.shizukuMode
            setOnCheckedChangeListener { _, checked ->
                if (shizukuUpdating) return@setOnCheckedChangeListener
                Prefs.shizukuMode = checked
                if (checked) {
                    ShizukuManager.startStream(GamepadRepository.state.deviceName)
                } else {
                    ShizukuManager.stopStream()
                }
                scheduleUiUpdate()
            }
        }
        modeCard.addView(shizukuSwitch)

        authButton = Button(this).apply {
            text = "请求 Shizuku 授权"
            setOnClickListener { ShizukuManager.requestPermission(this@MainActivity) }
        }
        modeCard.addView(authButton)

        modeCard.addView(Button(this).apply {
            text = "打开调试面板"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, DebugActivity::class.java))
            }
        })

        modeCard.addView(TextView(this).apply {
            text = "普通模式只能在本应用获得焦点时读取手柄；" +
                "高级模式通过 Shizuku 以 shell 身份只读 /dev/input，可在其他应用前台时继续显示。" +
                "若设备限制 shell 读取输入节点，高级模式会失败并回退，普通模式不受影响。"
            textSize = 12f
            setTextColor(0xFF8B93A2.toInt())
            setPadding(0, dp(8), 0, 0)
        })
        root.addView(modeCard)

        setContentView(scroll)
        renderShizuku()
    }

    private fun toggleOverlay() {
        if (OverlayService.isRunning) {
            OverlayService.stop(this)
            scheduleUiUpdate()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "请先授予悬浮窗权限", Toast.LENGTH_SHORT).show()
            runCatching {
                startActivityForResult(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    ),
                    REQ_OVERLAY
                )
            }
            return
        }
        OverlayService.start(this)
        preview.postDelayed({ scheduleUiUpdate() }, 300)
    }

    @Deprecated("兼容原生 Activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OVERLAY && Settings.canDrawOverlays(this)) {
            OverlayService.start(this)
        }
        scheduleUiUpdate()
    }

    private fun scheduleUiUpdate() {
        if (uiScheduled) return
        uiScheduled = true
        preview.post {
            uiScheduled = false
            render()
        }
    }

    private fun render() {
        val s = GamepadRepository.state
        val advanced = Prefs.shizukuMode && ShizukuManager.streaming
        statusText.text = when {
            s.connected && advanced -> "已连接（高级模式）：${s.deviceName}"
            s.connected -> "已连接：${s.deviceName}"
            else -> "未检测到手柄，连接后按任意键"
        }
        statusText.setTextColor(if (s.connected) 0xFF1F9D55.toInt() else 0xFF8B93A2.toInt())

        preview.setState(s)
        axisText.text = String.format(
            Locale.US,
            "LX %+.2f   LY %+.2f\nRX %+.2f   RY %+.2f\nLT %d%%   RT %d%%",
            s.lx, s.ly, s.rx, s.ry, s.ltPercent, s.rtPercent
        )
        syncSpinner(GamepadRepository.devices, s.deviceId)
        overlayButton.text = if (OverlayService.isRunning) "关闭悬浮窗" else "开启悬浮窗"
    }

    private fun renderShizuku() {
        val st = ShizukuManager.state
        val label = when (st) {
            ShizukuManager.State.NOT_INSTALLED -> "未安装 Shizuku"
            ShizukuManager.State.NOT_RUNNING -> "Shizuku 服务未运行"
            ShizukuManager.State.NEED_AUTH -> "已连接，等待授权"
            ShizukuManager.State.GRANTED -> "已授权"
            ShizukuManager.State.LEGACY -> "Shizuku 版本过旧"
            ShizukuManager.State.ERROR -> "Shizuku 异常"
        }
        shizukuStatus.text = "$label\n${ShizukuManager.statusMessage}"
        authButton.visibility = if (st == ShizukuManager.State.NEED_AUTH) View.VISIBLE else View.GONE

        val canUse = st == ShizukuManager.State.GRANTED
        shizukuSwitch.isEnabled = canUse
        if (!canUse && shizukuSwitch.isChecked) {
            shizukuUpdating = true
            shizukuSwitch.isChecked = false
            shizukuUpdating = false
            Prefs.shizukuMode = false
        }
    }

    private fun syncSpinner(devices: List<GamepadDevice>, selectedId: Int) {
        val names = devices.map { "#${it.id} ${it.name}" }
        val adapter = deviceSpinner.adapter as? ArrayAdapter<String>
        if (adapter == null || adapter.count != names.size) {
            val newAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, names)
            newAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerUpdating = true
            deviceSpinner.adapter = newAdapter
            deviceSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (spinnerUpdating) return
                    val list = GamepadRepository.devices
                    if (position in list.indices) manager.selectDevice(list[position].id)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
            spinnerUpdating = false
        }

        val index = devices.indexOfFirst { it.id == selectedId }
        if (index >= 0 && deviceSpinner.selectedItemPosition != index) {
            spinnerUpdating = true
            deviceSpinner.setSelection(index)
            spinnerUpdating = false
        }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.WHITE)
            setStroke(dp(1), 0xFFE6E9EF.toInt())
        }
        setPadding(dp(16), dp(14), dp(16), dp(14))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) }
    }

    private fun title(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 17f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(0xFF23262E.toInt())
    }

    private fun versionName(): String = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
    }.getOrDefault("1.0")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val REQ_OVERLAY = 1001
    }
}
