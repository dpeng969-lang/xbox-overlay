package org.qianqiu.xboxoverlay.shizuku

import org.qianqiu.xboxoverlay.input.AxisRange

object GeteventParser {

    private val nameRegex = Regex(
        """ABS_([A-Z0-9_]+)\s*\([0-9a-fA-F]+\)\s*:\s*value\s*(-?\d+),\s*min\s*(-?\d+),\s*max\s*(-?\d+)"""
    )
    private val codeRegex = Regex(
        """([0-9a-fA-F]{1,4})\s*:\s*value\s*(-?\d+),\s*min\s*(-?\d+),\s*max\s*(-?\d+)"""
    )

    fun parseAbs(output: String): Map<Int, AxisRange> {
        val result = HashMap<Int, AxisRange>()
        for (line in output.lineSequence()) {
            val nm = nameRegex.find(line)
            if (nm != null) {
                val code = codeOf(nm.groupValues[1])
                if (code != null) {
                    val min = nm.groupValues[3].toFloatOrNull()
                    val max = nm.groupValues[4].toFloatOrNull()
                    if (min != null && max != null) {
                        result[code] = AxisRange(code, min, max, 0f)
                    }
                }
                continue
            }
            for (m in codeRegex.findAll(line)) {
                val code = m.groupValues[1].toIntOrNull(16) ?: continue
                val min = m.groupValues[3].toFloatOrNull() ?: continue
                val max = m.groupValues[4].toFloatOrNull() ?: continue
                result[code] = AxisRange(code, min, max, 0f)
            }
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
