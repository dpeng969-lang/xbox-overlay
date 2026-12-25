package org.qianqiu.xboxoverlay.shizuku

import org.qianqiu.xboxoverlay.input.AxisRange

/** 解析 `getevent -p` 输出里的 ABS 轴范围，避免硬编码 min/max。 */
object GeteventParser {

    private val regex = Regex(
        """ABS_([A-Z0-9_]+)\s*\([0-9a-fA-F]+\):\s*value\s*(-?\d+),\s*min\s*(-?\d+),\s*max\s*(-?\d+)"""
    )

    fun parseAbs(output: String): Map<Int, AxisRange> {
        val result = HashMap<Int, AxisRange>()
        for (line in output.lineSequence()) {
            val m = regex.find(line) ?: continue
            val code = codeOf(m.groupValues[1]) ?: continue
            val min = m.groupValues[3].toFloatOrNull() ?: continue
            val max = m.groupValues[4].toFloatOrNull() ?: continue
            val flat = 0f
            result[code] = AxisRange(code, min, max, flat)
        }
        return result
    }

    private fun codeOf(name: String): Int? = when (name) {
        "X" -> 0x00
        "Y" -> 0x01
        "Z" -> 0x02
        "RX" -> 0x03
        "RY" -> 0x04
        "RZ" -> 0x05
        "GAS" -> 0x09
        "BRAKE" -> 0x0a
        "HAT0X" -> 0x10
        "HAT0Y" -> 0x11
        else -> null
    }
}
