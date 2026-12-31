package org.qianqiu.xboxoverlay.shizuku

import android.os.Process
import java.io.File
import java.io.FileInputStream
import java.io.InterruptedIOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

class EvdevUserService : IEvdevService.Stub() {

    @Volatile
    private var running = false
    private var worker: Thread? = null
    private var currentStream: FileInputStream? = null

    override fun destroy() {
        stopInternal()
        System.exit(0)
    }

    override fun start(deviceName: String?, callback: IEvdevCallback?) {
        stopInternal()
        if (callback == null) return

        running = true
        val wanted = deviceName ?: ""

        worker = Thread({
            try {
                val node = findNode(wanted)
                if (node == null) {
                    runCatching { callback.onError("未找到可读的输入设备节点，可能被 SELinux 限制") }
                    return@Thread
                }

                val info = readDeviceInfo(node)
                runCatching { callback.onReady(node, info) }
                readLoop(File(node), callback)
            } catch (t: Throwable) {
                if (t !is InterruptedIOException && running) {
                    runCatching { callback.onError("读取失败：${t.message}") }
                }
            }
        }, "evdev-reader").apply { start() }
    }

    override fun stop() {
        stopInternal()
    }

    override fun listDevices(): String = buildString {
        appendLine("== /proc/bus/input/devices ==")
        append(
            runCatching { File("/proc/bus/input/devices").readText() }
                .getOrElse { "读取失败：${it.message}" }
        )
        appendLine()
        appendLine("== getevent -p ==")
        append(
            runCatching { exec("/system/bin/getevent", "-p") }
                .getOrElse { "执行失败：${it.message}" }
        )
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
        if (deviceName.isNotBlank()) {
            findNodeFromGetevent(deviceName)?.let { return it }
        }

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

    private fun findNodeFromProc(deviceName: String): String? {
        val text = runCatching { File("/proc/bus/input/devices").readText() }.getOrNull() ?: return null
        for (block in text.split("\n\n")) {
            val lines = block.lines()
            val nameLine = lines.firstOrNull { it.startsWith("N:") } ?: continue
            if (!nameLine.contains(deviceName, ignoreCase = true)) continue
            val handlerLine = lines.firstOrNull { it.startsWith("H:") } ?: continue
            val eventName = Regex("""event\d+""").find(handlerLine)?.value ?: continue
            val node = File("/dev/input/$eventName")
            if (node.exists()) return node.absolutePath
        }
        return null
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

    private fun findNodeFromGetevent(deviceName: String): String? {
        val out = runCatching { exec("/system/bin/getevent", "-p") }.getOrNull() ?: return null
        var current: String? = null
        for (line in out.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("add device")) {
                val idx = trimmed.indexOf("/dev/input/")
                current = if (idx >= 0) trimmed.substring(idx).trim() else null
                continue
            }
            if (trimmed.startsWith("name:") && current != null) {
                if (trimmed.contains(deviceName, ignoreCase = true)) {
                    return current
                }
            }
        }
        return null
    }
}
