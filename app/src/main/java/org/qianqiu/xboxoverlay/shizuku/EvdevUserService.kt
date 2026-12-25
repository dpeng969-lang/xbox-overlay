package org.qianqiu.xboxoverlay.shizuku

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * 由 Shizuku 以 shell 身份启动的用户服务。
 * 只做只读操作：枚举 /dev/input、执行 getevent -p、读取事件节点。
 */
class EvdevUserService : Service() {

    @Volatile
    private var running = false
    private var worker: Thread? = null
    private var currentStream: FileInputStream? = null

    private val binder = object : IEvdevService.Stub() {

        override fun start(deviceName: String?, callback: IEvdevCallback?) {
            stopInternal()
            if (callback == null) return

            running = true
            val wanted = deviceName ?: ""

            worker = Thread({
                try {
                    val node = findNode(wanted)
                    if (node == null) {
                        runCatching {
                            callback.onError("未找到可读的输入设备节点，可能被 SELinux 限制")
                        }
                        return@Thread
                    }

                    val info = readDeviceInfo(node)
                    runCatching { callback.onReady(node, info) }
                    readLoop(File(node), callback)
                } catch (t: Throwable) {
                    if (running) {
                        runCatching { callback.onError("读取失败：${t.message}") }
                    }
                }
            }, "evdev-reader").apply { start() }
        }

        override fun stop() {
            stopInternal()
        }

        override fun listDevices(): String = buildString {
            appendLine("== /dev/input ==")
            File("/dev/input").listFiles()?.sortedBy { it.name }?.forEach { f ->
                val name = runCatching {
                    File("/sys/class/input/${f.name}/device/name").readText().trim()
                }.getOrDefault("?")
                appendLine("${f.name}  ${if (f.canRead()) "可读" else "不可读"}  $name")
            }
            appendLine()
            appendLine("== getevent -p ==")
            append(
                runCatching { exec("/system/bin/getevent", "-p") }
                    .getOrElse { "执行失败：${it.message}" }
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        stopInternal()
        super.onDestroy()
    }

    private fun stopInternal() {
        running = false
        runCatching { currentStream?.close() }
        currentStream = null
        worker?.interrupt()
        worker = null
    }

    private fun readLoop(file: File, callback: IEvdevCallback) {
        val is64 = Process.is64Bit()
        val size = if (is64) 24 else 16
        val typeOffset = if (is64) 16 else 8

        FileInputStream(file).use { input ->
            currentStream = input
            val buffer = ByteArray(size)

            while (running && !Thread.currentThread().isInterrupted) {
                var read = 0
                while (read < size) {
                    val n = input.read(buffer, read, size - read)
                    if (n <= 0) throw IllegalStateException("设备节点读取结束")
                    read += n
                }

                val bb = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN)
                val type = bb.getShort(typeOffset).toInt() and 0xFFFF
                val code = bb.getShort(typeOffset + 2).toInt() and 0xFFFF
                val value = bb.getInt(typeOffset + 4)
                runCatching { callback.onEvent(type, code, value) }
            }
        }
    }

    private fun findNode(deviceName: String): String? {
        val files = File("/dev/input").listFiles { f -> f.name.startsWith("event") } ?: return null
        val readable = files.filter { it.canRead() }.sortedBy { it.name }
        if (readable.isEmpty()) return null

        if (deviceName.isNotBlank()) {
            readable.firstOrNull { nodeName(it) == deviceName }?.let { return it.absolutePath }
            readable.firstOrNull {
                nodeName(it).contains(deviceName, ignoreCase = true)
            }?.let { return it.absolutePath }
        }

        readable.firstOrNull {
            val n = nodeName(it).lowercase()
            n.contains("xbox") || n.contains("controller") ||
                n.contains("gamepad") || n.contains("joystick")
        }?.let { return it.absolutePath }

        return readable.first().absolutePath
    }

    private fun nodeName(file: File): String = runCatching {
        File("/sys/class/input/${file.name}/device/name").readText().trim()
    }.getOrDefault("")

    private fun readDeviceInfo(node: String): String = runCatching {
        exec("/system/bin/getevent", "-p", node)
    }.getOrDefault("")

    private fun exec(vararg cmd: String): String {
        val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        process.waitFor()
        return output
    }
}
