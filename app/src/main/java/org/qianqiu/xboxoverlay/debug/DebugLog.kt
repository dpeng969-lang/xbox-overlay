package org.qianqiu.xboxoverlay.debug

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugLog {

    private const val MAX = 300

    private val items = ArrayDeque<String>()
    private val format = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    @Synchronized
    fun add(tag: String, message: String) {
        val line = "${format.format(Date())} [$tag] $message"
        items.addLast(line)
        while (items.size > MAX) items.removeFirst()
    }

    @Synchronized
    fun snapshot(): List<String> = items.toList()

    @Synchronized
    fun clear() = items.clear()
}
