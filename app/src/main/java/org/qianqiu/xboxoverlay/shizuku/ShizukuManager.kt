package org.qianqiu.xboxoverlay.shizuku

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.qianqiu.xboxoverlay.debug.DebugLog
import org.qianqiu.xboxoverlay.input.GamepadRepository
import org.qianqiu.xboxoverlay.input.GamepadState
import rikka.shizuku.Shizuku
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Shizuku 状态机 + 用户服务绑定。
 * 任何失败都只影响高级模式，不会影响普通模式。
 */
object ShizukuManager {

    enum class State { NOT_INSTALLED, NOT_RUNNING, NEED_AUTH, GRANTED, LEGACY, ERROR }

    interface Listener {
        fun onShizukuStateChanged(state: State, message: String)
    }

    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST_CODE = 2001

    private var appContext: Context? = null
    private val listeners = CopyOnWriteArrayList<Listener>()
    private val main = Handler(Looper.getMainLooper())
    private val mapper = EvdevMapper()

    @Volatile
    var state: State = State.NOT_RUNNING
        private set

    @Volatile
    var statusMessage: String = "尚未初始化"
        private set

    @Volatile
    var lastAxisInfo: String = ""
        private set

    @Volatile
    var streaming: Boolean = false
        private set

    private var service: IEvdevService? = null
    private var pendingDeviceName: String = ""
    private var bindInFlight = false

    private val binderReceived = Shizuku.OnBinderReceivedListener { refreshState() }
    private val binderDead = Shizuku.OnBinderDeadListener {
        postState(State.NOT_RUNNING, "Shizuku 服务已断开")
    }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == REQUEST_CODE) {
            if (grantResult == PackageManager.PERMISSION_GRANTED) refreshState()
            else postState(State.NEED_AUTH, "授权被拒绝，可重新点击授权按钮")
        }
    }

    private val callback = object : IEvdevCallback.Stub() {
        override fun onEvent(type: Int, code: Int, value: Int) {
            val next = mapper.apply(type, code, value) ?: return
            main.post { GamepadRepository.publishState(next) }
        }

        override fun onError(message: String?) {
            val msg = message ?: "底层读取失败"
            DebugLog.add("SHIZUKU", msg)
            main.post { postState(State.ERROR, msg) }
        }

        override fun onReady(deviceNode: String?, axisInfo: String?) {
            lastAxisInfo = axisInfo ?: ""
            val ranges = GeteventParser.parseAbs(lastAxisInfo)
            mapper.setRanges(ranges)
            DebugLog.add("SHIZUKU", "已连接 ${deviceNode ?: "?"}，解析 ${ranges.size} 个轴")
        }
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            bindInFlight = false
            service = binder?.let { IEvdevService.Stub.asInterface(it) }
            if (service == null) {
                postState(State.ERROR, "底层服务返回空 Binder")
                return
            }
            DebugLog.add("SHIZUKU", "底层服务已绑定")
            doStart()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bindInFlight = false
            service = null
            streaming = false
            postState(State.ERROR, "底层服务连接断开")
        }
    }

    fun init(context: Context) {
        if (appContext != null) {
            refreshState()
            return
        }
        appContext = context.applicationContext
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
            Shizuku.addRequestPermissionResultListener(permissionResult)
        }
        refreshState()
    }

    fun addListener(listener: Listener) {
        if (!listeners.contains(listener)) listeners.add(listener)
        listener.onShizukuStateChanged(state, statusMessage)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    fun refreshState() {
        val ctx = appContext ?: return
        val installed = runCatching {
            ctx.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        }.isSuccess
        val binderAlive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

        val next = when {
            !installed -> State.NOT_INSTALLED
            !binderAlive -> State.NOT_RUNNING
            runCatching { Shizuku.isPreV11() }.getOrDefault(false) -> State.LEGACY
            runCatching { Shizuku.checkSelfPermission() }.getOrDefault(-1) ==
                PackageManager.PERMISSION_GRANTED -> State.GRANTED
            else -> State.NEED_AUTH
        }
        postState(next, describe(next))
    }

    fun requestPermission(activity: Activity) {
        when (state) {
            State.NEED_AUTH -> runCatching { Shizuku.requestPermission(REQUEST_CODE) }
                .onFailure { postState(State.ERROR, "请求授权失败：${it.message}") }
            State.NOT_INSTALLED -> postState(state, "请先安装 Shizuku")
            State.NOT_RUNNING -> postState(state, "请先启动 Shizuku 服务")
            else -> refreshState()
        }
    }

    fun startStream(deviceName: String) {
        val ctx = appContext ?: return
        if (state != State.GRANTED) {
            postState(state, "需要 Shizuku 授权后才能启动底层监听")
            return
        }
        pendingDeviceName = deviceName
        if (service != null) {
            doStart()
            return
        }
        if (bindInFlight) return

        val args = Shizuku.UserServiceArgs(
            ComponentName(ctx.packageName, EvdevUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("evdev")
            .debuggable(false)
            .version(1)

        bindInFlight = true
        runCatching { Shizuku.bindUserService(args, connection) }.onFailure {
            postState(State.ERROR, "绑定底层服务失败：${it.message}")
            bindInFlight = false
        }
        if (bindInFlight) postState(State.GRANTED, "正在连接底层服务…")
    }

    fun stopStream() {
        runCatching { service?.stop() }
        streaming = false
        mapper.reset("")
        GamepadRepository.publishState(GamepadState.EMPTY)
        postState(state, if (state == State.GRANTED) "底层监听已停止" else statusMessage)
    }

    fun dumpDevices(onResult: (String) -> Unit) {
        val svc = service
        if (svc == null) {
            onResult("Shizuku 底层服务未连接")
            return
        }
        Thread {
            val text = runCatching { svc.listDevices() }
                .getOrElse { "读取失败：${it.message}" }
            main.post { onResult(text) }
        }.start()
    }

    private fun doStart() {
        val svc = service ?: return
        mapper.reset(pendingDeviceName)
        runCatching {
            svc.start(pendingDeviceName, callback)
            streaming = true
            postState(State.GRANTED, "底层监听已启动")
            DebugLog.add("SHIZUKU", "请求监听：${pendingDeviceName.ifBlank { "自动选择" }}")
        }.onFailure {
            streaming = false
            postState(State.ERROR, "启动监听失败：${it.message}")
        }
    }

    private fun postState(newState: State, message: String) {
        state = newState
        statusMessage = message
        main.post {
            for (l in listeners) l.onShizukuStateChanged(newState, message)
        }
    }

    private fun describe(s: State): String = when (s) {
        State.NOT_INSTALLED -> "未检测到 Shizuku，请先安装并启动 Shizuku"
        State.NOT_RUNNING -> "Shizuku 未运行，请通过无线调试或 root 启动 Shizuku"
        State.NEED_AUTH -> "已检测到 Shizuku，请点击「授权」"
        State.GRANTED -> if (streaming) "已授权，底层监听运行中" else "已授权，可开启高级模式"
        State.LEGACY -> "Shizuku 版本过低，需要 v11 及以上"
        State.ERROR -> statusMessage.ifEmpty { "Shizuku 异常" }
    }
}
