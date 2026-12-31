package org.qianqiu.xboxoverlay

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import org.qianqiu.xboxoverlay.data.Prefs
import org.qianqiu.xboxoverlay.input.GamepadDevice
import org.qianqiu.xboxoverlay.input.GamepadInputManager
import org.qianqiu.xboxoverlay.input.GamepadRepository
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.overlay.XboxControllerView
import org.qianqiu.xboxoverlay.shizuku.ShizukuManager
import org.qianqiu.xboxoverlay.ui.Liquid
import org.qianqiu.xboxoverlay.ui.gButton
import org.qianqiu.xboxoverlay.ui.gDp
import org.qianqiu.xboxoverlay.ui.gSub
import org.qianqiu.xboxoverlay.ui.gTitle
import org.qianqiu.xboxoverlay.ui.glassCard
import org.qianqiu.xboxoverlay.ui.liqBackground
import org.qianqiu.xboxoverlay.ui.addWallpaper
import org.qianqiu.xboxoverlay.ui.openTelegram
import org.qianqiu.xboxoverlay.ui.openUri
import java.util.Locale

class MainActivity : Activity(), GamepadRepository.Listener, ShizukuManager.Listener {

    private lateinit var manager: GamepadInputManager
    private lateinit var host: FrameLayout

    private lateinit var pageHome: View
    private lateinit var pageOverlay: View
    private lateinit var pageDebug: View
    private lateinit var pageAbout: View
    private val navItems = ArrayList<TextView>()
    private var navGlass: View? = null

    private lateinit var statusText: TextView
    private lateinit var preview: XboxControllerView
    private lateinit var deviceSpinner: Spinner

    private lateinit var shizukuStatus: TextView
    private lateinit var devicesText: TextView
    private lateinit var axesText: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView

    private var uiScheduled = false
    private var spinnerUpdating = false
    private var currentTab = 0

    private val handler = Handler(Looper.getMainLooper())
    private val debugTick = object : Runnable {
        override fun run() {
            refreshDebug()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        ShizukuManager.init(this)
        manager = GamepadInputManager(this)

        pageHome = buildHome()
        pageOverlay = buildOverlay()
        pageDebug = buildDebug()
        pageAbout = buildAbout()

        val root = FrameLayout(this).apply {
            background = liqBackground()
            setPadding(0, gDp(24), 0, 0)
        }
        host = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        for (p in listOf(pageHome, pageOverlay, pageDebug, pageAbout)) {
            p.visibility = View.GONE
            host.addView(p)
        }
        addWallpaper(root)
        if (resources.configuration.smallestScreenWidthDp >= 600) {
            val split = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setPadding(gDp(12), 0, 0, gDp(12))
            }
            split.addView(buildSideNav())
            split.addView(
                host,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            )
            root.addView(split)
        } else {
            root.addView(host)
            root.addView(buildNav())
        }
        setContentView(root)

        switchTab(0)
        GamepadRepository.addListener(this)
        ShizukuManager.addListener(this)
    }

    override fun onResume() {
        super.onResume()
        manager.start()
        ShizukuManager.refreshState()
        if (Prefs.shizukuMode && ShizukuManager.state == ShizukuManager.State.GRANTED && !ShizukuManager.streaming) {
            ShizukuManager.startStream(GamepadRepository.state.deviceName)
        }
        scheduleUiUpdate()
        if (currentTab == 2) handler.post(debugTick)
    }

    override fun onPause() {
        handler.removeCallbacks(debugTick)
        if (!Prefs.shizukuMode) manager.reset()
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacks(debugTick)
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
        runOnUiThread { refreshDebug() }
    }

    private val tabNames = listOf("首页", "浮窗", "调试", "关于")


    private fun updateNav() {
        for (i in navItems.indices) {
            val item = navItems[i]
            if (i == currentTab) {
                item.setTextColor(0xFFFFFFFF.toInt())
                item.setTypeface(item.typeface, Typeface.BOLD)
                item.background = GradientDrawable().apply {
                    cornerRadius = gDp(24).toFloat()
                    colors = intArrayOf(Liquid.ACCENT_LIGHT, Liquid.ACCENT)
                    orientation = GradientDrawable.Orientation.LEFT_RIGHT
                    setStroke(gDp(1), 0x66FFFFFF)
                }
            } else {
                item.setTextColor(Liquid.SUB)
                item.setTypeface(item.typeface, Typeface.NORMAL)
                item.background = null
            }
        }
    }


    private fun buildHome(): View {
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(gDp(16), gDp(4), gDp(16), gDp(40))
        }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "Xbox Overlay"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Liquid.TEXT)
        })
        content.addView(TextView(this).apply {
            text = "手柄输入可视化 · v1.2"
            textSize = 13f
            setTextColor(Liquid.SUB)
            setPadding(0, gDp(2), 0, gDp(14))
        })

        val card = glassCard()
        card.addView(gTitle("手柄"))

        statusText = TextView(this).apply {
            text = "正在扫描…"
            textSize = 14f
            setPadding(0, gDp(8), 0, gDp(6))
        }
        card.addView(statusText)

        deviceSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, ArrayList<String>())
            setPadding(0, gDp(2), 0, gDp(4))
        }
        card.addView(deviceSpinner)

        preview = XboxControllerView(this)
        card.addView(
            preview,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = gDp(8) }
        )
        content.addView(card)

        return scroll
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
            s.connected && advanced -> "● 已连接（高级模式）：${s.deviceName}"
            s.connected -> "● 已连接：${s.deviceName}"
            else -> "○ 未检测到手柄，连接后按任意键"
        }
        statusText.setTextColor(if (s.connected) 0xFF1F9D55.toInt() else Liquid.SUB)
        preview.setState(s)
        syncSpinner(GamepadRepository.devices, s.deviceId)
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


    private fun buildOverlay(): View {
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(gDp(16), gDp(4), gDp(16), gDp(40))
        }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "浮窗"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Liquid.TEXT)
        })
        content.addView(TextView(this).apply {
            text = "悬浮窗设置"
            textSize = 13f
            setTextColor(Liquid.SUB)
            setPadding(0, gDp(2), 0, gDp(14))
        })

        val card = glassCard()
        card.addView(gTitle("外观"))
        card.addView(gSub("透明度（上限 80%）").apply { setPadding(0, gDp(8), 0, 0) })
        card.addView(SeekBar(this).apply {
            max = 65
            progress = ((Prefs.overlayAlpha * 100f).toInt() - 15).coerceIn(0, 65)
            setOnSeekBarChangeListener(simpleListener(
                onChange = { Prefs.overlayAlpha = (it + 15) / 100f },
                onStop = { OverlayService.refresh(this@MainActivity) }
            ))
        })

        card.addView(gSub("缩放").apply { setPadding(0, gDp(8), 0, 0) })
        card.addView(SeekBar(this).apply {
            max = 100
            progress = ((Prefs.overlayScale * 100f).toInt() - 60).coerceIn(0, 100)
            setOnSeekBarChangeListener(simpleListener(
                onChange = { Prefs.overlayScale = (it + 60) / 100f },
                onStop = { OverlayService.refresh(this@MainActivity) }
            ))
        })

        card.addView(Switch(this).apply {
            text = "精简模式"
            textSize = 14f
            setTextColor(Liquid.TEXT)
            isChecked = Prefs.compactMode
            setPadding(0, gDp(10), 0, 0)
            setOnCheckedChangeListener { _, checked ->
                Prefs.compactMode = checked
                OverlayService.refresh(this@MainActivity)
            }
        })

        card.addView(Switch(this).apply {
            text = "触摸穿透（开启后无法拖动）"
            textSize = 14f
            setTextColor(Liquid.TEXT)
            isChecked = Prefs.touchPassthrough
            setPadding(0, gDp(4), 0, 0)
            setOnCheckedChangeListener { _, checked ->
                Prefs.touchPassthrough = checked
                OverlayService.refresh(this@MainActivity)
            }
        })
        content.addView(card)

        val card2 = glassCard()
        card2.addView(gTitle("操作"))
        card2.addView(gButton("开启 / 关闭悬浮窗") {
            if (OverlayService.isRunning) {
                OverlayService.stop(this@MainActivity)
            } else if (!android.provider.Settings.canDrawOverlays(this@MainActivity)) {
                runCatching {
                    startActivityForResult(
                        android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:$packageName")
                        ),
                        REQ_OVERLAY
                    )
                }
            } else {
                OverlayService.start(this@MainActivity)
            }
        })
        card2.addView(gButton("重置悬浮窗位置", primary = false) {
            Prefs.overlayX = 24
            Prefs.overlayY = 160
            OverlayService.refresh(this@MainActivity)
        })
        card2.addView(gButton("关闭悬浮窗", primary = false) {
            OverlayService.stop(this@MainActivity)
        })
        card2.addView(gSub("Android 12 起，遮挡不透明度超过 0.8 的悬浮窗会拦截下层应用触摸；穿透模式下窗口不接收触摸，因此不能拖动。")
            .apply { setPadding(0, gDp(10), 0, 0) })
        content.addView(card2)

        return scroll
    }

    private fun simpleListener(onChange: (Int) -> Unit, onStop: () -> Unit): SeekBar.OnSeekBarChangeListener =
        object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) onChange(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = onStop()
        }

    private fun buildDebug(): View {
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(gDp(16), gDp(4), gDp(16), gDp(40))
        }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "调试"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Liquid.TEXT)
        })
        content.addView(TextView(this).apply {
            text = "Shizuku 高级调试"
            textSize = 13f
            setTextColor(Liquid.SUB)
            setPadding(0, gDp(2), 0, gDp(14))
        })

        val sCard = glassCard()
        sCard.addView(gTitle("Shizuku 状态"))
        shizukuStatus = TextView(this).apply {
            textSize = 13f
            setTextColor(Liquid.SUB)
            setPadding(0, gDp(6), 0, gDp(4))
        }
        sCard.addView(shizukuStatus)
        sCard.addView(gButton("请求 Shizuku 授权") {
            ShizukuManager.requestPermission(this@MainActivity)
        })
        sCard.addView(gButton("开启 / 关闭高级监听", primary = false) {
            if (ShizukuManager.streaming) {
                Prefs.shizukuMode = false
                ShizukuManager.stopStream()
            } else {
                Prefs.shizukuMode = true
                ShizukuManager.startStream(GamepadRepository.state.deviceName)
            }
            refreshDebug()
        })
        sCard.addView(gButton("刷新状态", primary = false) {
            ShizukuManager.refreshState()
            refreshDebug()
        })
        content.addView(sCard)

        val dCard = glassCard()
        dCard.addView(gTitle("输入设备"))
        devicesText = TextView(this).apply {
            textSize = 12f
            setTextColor(Liquid.TEXT)
            setPadding(0, gDp(6), 0, gDp(4))
            setLineSpacing(0f, 1.2f)
        }
        dCard.addView(devicesText)
        dCard.addView(gButton("读取 /dev/input（需 Shizuku）", primary = false) {
            ShizukuManager.dumpDevices { text ->
                org.qianqiu.xboxoverlay.debug.DebugLog.add("GETEVENT", text)
                runOnUiThread { refreshDebug() }
            }
        })
        content.addView(dCard)

        val aCard = glassCard()
        aCard.addView(gTitle("实时轴数据"))
        axesText = TextView(this).apply {
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Liquid.TEXT)
            setPadding(0, gDp(6), 0, 0)
        }
        aCard.addView(axesText)
        content.addView(aCard)

        val lCard = glassCard()
        lCard.addView(gTitle("事件日志"))
        logScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, gDp(220)
            ).apply { topMargin = gDp(6) }
        }
        logView = TextView(this).apply {
            textSize = 10f
            typeface = Typeface.MONOSPACE
            setTextColor(Liquid.TEXT)
        }
        logScroll.addView(logView)
        lCard.addView(logScroll)
        lCard.addView(gButton("清空日志", primary = false) {
            org.qianqiu.xboxoverlay.debug.DebugLog.clear()
            refreshDebug()
        })
        content.addView(lCard)

        return scroll
    }

    private fun refreshDebug() {
        if (!::shizukuStatus.isInitialized) return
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

        logView.text = org.qianqiu.xboxoverlay.debug.DebugLog.snapshot().joinToString("\n")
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

    private fun buildAbout(): View {
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(gDp(16), gDp(4), gDp(16), gDp(40))
        }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "关于"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Liquid.TEXT)
        })
        content.addView(TextView(this).apply {
            text = "关于我们"
            textSize = 13f
            setTextColor(Liquid.SUB)
            setPadding(0, gDp(2), 0, gDp(14))
        })

        val appCard = glassCard()
        appCard.addView(gTitle("Xbox Overlay"))
        appCard.addView(gSub("手柄输入可视化 · v" + versionName()).apply { setPadding(0, gDp(6), 0, 0) })
        appCard.addView(gSub("由 qianqiu 开发的 Android 手柄可视化与调试工具。").apply { setPadding(0, gDp(6), 0, 0) })
        content.addView(appCard)

        val linkCard = glassCard()
        linkCard.addView(gTitle("社区与联系"))
        linkCard.addView(linkRow("官网", "qianqiu.org") { openUri("https://qianqiu.org") })
        linkCard.addView(linkRow("Telegram 频道", "@QQJHFX") { openTelegram("QQJHFX") })
        linkCard.addView(linkRow("Telegram 频道", "@YIHUANMOD") { openTelegram("yihuanmod") })
        linkCard.addView(linkRow("Telegram 频道", "@XQ123NB") { openTelegram("XQ123NB") })
        linkCard.addView(linkRow("反馈", "dpeng969@gmail.com") { openUri("mailto:dpeng969@gmail.com") })
        linkCard.addView(linkRow("项目地址", "github.com/dpeng969-lang/xbox-overlay") { openUri("https://github.com/dpeng969-lang/xbox-overlay") })
        content.addView(linkCard)

        return scroll
    }

    private fun linkRow(title: String, value: String, onClick: () -> Unit): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = gDp(18).toFloat()
                setColor(0x66FFFFFF)
                setStroke(gDp(1), 0x55FFFFFF)
            }
            setPadding(gDp(14), gDp(12), gDp(14), gDp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = gDp(10) }
            setOnClickListener { onClick() }

            val left = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            left.addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 14f
                setTextColor(Liquid.TEXT)
                setTypeface(typeface, Typeface.BOLD)
            })
            left.addView(TextView(this@MainActivity).apply {
                text = value
                textSize = 12f
                setTextColor(Liquid.ACCENT)
                setPadding(0, gDp(2), 0, 0)
            })
            addView(left)

            addView(TextView(this@MainActivity).apply {
                text = "›"
                textSize = 22f
                setTextColor(Liquid.SUB)
            })
        }

    private fun versionName(): String = runCatching {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
    }.getOrDefault("1.0")

    @Deprecated("兼容原生 Activity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_OVERLAY && android.provider.Settings.canDrawOverlays(this)) {
            OverlayService.start(this)
        }
    }

    private companion object {
        const val REQ_OVERLAY = 1001
    }

    private fun buildNav(): View {
        val glass = com.example.liquidglass.LiquidGlassView(this)
        navGlass = glass
        glass.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, gDp(62)
        ).apply {
            gravity = Gravity.BOTTOM
            leftMargin = gDp(14)
            rightMargin = gDp(14)
            bottomMargin = gDp(12)
        }
        glass.cornerRadius = gDp(31).toFloat()
        glass.glassTint = 0x2EFFFFFF
        glass.enableDynamicBackground = true
        glass.blurAmount = 0.10f
        glass.saturation = 150f
        glass.aberrationIntensity = 2f

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(gDp(6), gDp(6), gDp(6), gDp(6))
        }
        for (i in 0 until 4) {
            val item = TextView(this).apply {
                text = tabNames[i]
                textSize = 13f
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                    leftMargin = gDp(3)
                    rightMargin = gDp(3)
                }
                setOnClickListener { switchTab(i) }
            }
            navItems.add(item)
            bar.addView(item)
        }
        glass.addView(bar)
        return glass
    }

    private fun switchTab(index: Int) {
        val old = when (currentTab) { 0 -> pageHome; 1 -> pageOverlay; 2 -> pageDebug; else -> pageAbout }
        val target = when (index) { 0 -> pageHome; 1 -> pageOverlay; 2 -> pageDebug; else -> pageAbout }
        currentTab = index
        updateNav()
        handler.removeCallbacks(debugTick)
        if (index == 2) handler.post(debugTick)
        if (index == 0) scheduleUiUpdate()
        if (old === target) {
            target.visibility = View.VISIBLE
            return
        }
        old.animate()
            .alpha(0f).scaleX(0.97f).scaleY(0.97f).translationY(-gDp(14).toFloat())
            .setDuration(180)
            .withEndAction {
                old.visibility = View.GONE
                old.alpha = 1f
                old.scaleX = 1f
                old.scaleY = 1f
                old.translationY = 0f
            }
            .start()
        target.visibility = View.VISIBLE
        target.alpha = 0f
        target.scaleX = 0.96f
        target.scaleY = 0.96f
        target.translationY = gDp(26).toFloat()
        target.animate()
            .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(260)
            .setInterpolator(DecelerateInterpolator())
            .start()
        navGlass?.let { g ->
            g.animate().scaleX(1.05f).scaleY(1.05f).setDuration(110).withEndAction {
                g.animate().scaleX(1f).scaleY(1f).setDuration(180).start()
            }.start()
        }
    }

    private fun buildSideNav(): View {
        val glass = com.example.liquidglass.LiquidGlassView(this)
        glass.layoutParams = LinearLayout.LayoutParams(
            gDp(190), ViewGroup.LayoutParams.MATCH_PARENT
        ).apply { rightMargin = gDp(12) }
        glass.cornerRadius = gDp(26).toFloat()
        glass.glassTint = 0x33FFFFFF
        glass.enableDynamicBackground = true
        glass.blurAmount = 0.10f

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(gDp(10), gDp(16), gDp(10), gDp(14))
        }
        col.addView(TextView(this).apply {
            text = "Xbox Overlay"
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Liquid.TEXT)
            setPadding(gDp(8), 0, 0, gDp(14))
        })
        for (i in 0 until 4) {
            val item = TextView(this).apply {
                text = tabNames[i]
                textSize = 14f
                gravity = Gravity.CENTER_VERTICAL
                setPadding(gDp(12), 0, 0, 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, gDp(46)
                ).apply { bottomMargin = gDp(6) }
                setOnClickListener { switchTab(i) }
            }
            navItems.add(item)
            col.addView(item)
        }
        glass.addView(col)
        return glass
    }
}
