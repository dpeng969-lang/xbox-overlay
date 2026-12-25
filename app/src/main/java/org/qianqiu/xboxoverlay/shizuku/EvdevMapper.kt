package org.qianqiu.xboxoverlay.shizuku

import org.qianqiu.xboxoverlay.input.AxisRange
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.input.XboxButton

/** 把原始 evdev 事件翻译成 GamepadState。 */
class EvdevMapper {

    private val ranges = HashMap<Int, AxisRange>()
    private var state = GamepadState(connected = true)
    private var deviceName = ""

    private var rightXAxis = ABS_RX
    private var rightYAxis = ABS_RY
    private var ltAxis = ABS_Z
    private var rtAxis = ABS_RZ

    fun reset(name: String) {
        deviceName = name
        state = GamepadState(connected = true, deviceName = name)
    }

    fun setRanges(map: Map<Int, AxisRange>) {
        ranges.clear()
        ranges.putAll(map)
        resolveAxes()
        state = state.copy(deviceName = deviceName, connected = true)
    }

    fun apply(type: Int, code: Int, value: Int): GamepadState? = when (type) {
        EV_KEY -> applyKey(code, value)
        EV_ABS -> applyAbs(code, value)
        else -> null
    }

    private fun applyKey(code: Int, value: Int): GamepadState? {
        val down = value != 0
        val button = when (code) {
            BTN_SOUTH -> XboxButton.A
            BTN_EAST -> XboxButton.B
            BTN_NORTH -> XboxButton.Y
            BTN_WEST -> XboxButton.X
            BTN_TL -> XboxButton.LB
            BTN_TR -> XboxButton.RB
            BTN_SELECT -> XboxButton.VIEW
            BTN_START -> XboxButton.MENU
            BTN_THUMBL -> XboxButton.L3
            BTN_THUMBR -> XboxButton.R3
            BTN_DPAD_UP -> XboxButton.DPAD_UP
            BTN_DPAD_DOWN -> XboxButton.DPAD_DOWN
            BTN_DPAD_LEFT -> XboxButton.DPAD_LEFT
            BTN_DPAD_RIGHT -> XboxButton.DPAD_RIGHT
            else -> null
        }

        if (button != null) {
            state = state.copy(deviceName = deviceName, connected = true).withButton(button, down)
            return state
        }

        return when (code) {
            BTN_TL2 -> {
                state = state.copy(deviceName = deviceName, connected = true, lt = if (down) 1f else 0f)
                state
            }
            BTN_TR2 -> {
                state = state.copy(deviceName = deviceName, connected = true, rt = if (down) 1f else 0f)
                state
            }
            else -> null
        }
    }

    private fun applyAbs(code: Int, value: Int): GamepadState? {
        val next = when (code) {
            ABS_X -> state.copy(lx = signed(code, value))
            ABS_Y -> state.copy(ly = signed(code, value))
            ABS_HAT0X -> hat(code, value, horizontal = true)
            ABS_HAT0Y -> hat(code, value, horizontal = false)
            else -> when (code) {
                rightXAxis -> state.copy(rx = signed(code, value))
                rightYAxis -> state.copy(ry = signed(code, value))
                ltAxis -> state.copy(lt = unit(code, value))
                rtAxis -> state.copy(rt = unit(code, value))
                else -> null
            }
        } ?: return null

        state = next.copy(deviceName = deviceName, connected = true)
        return state
    }

    private fun hat(code: Int, value: Int, horizontal: Boolean): GamepadState {
        val pressed = if (horizontal) {
            when {
                value < 0 -> XboxButton.DPAD_LEFT.mask
                value > 0 -> XboxButton.DPAD_RIGHT.mask
                else -> 0
            }
        } else {
            when {
                value < 0 -> XboxButton.DPAD_UP.mask
                value > 0 -> XboxButton.DPAD_DOWN.mask
                else -> 0
            }
        }
        val clear = if (horizontal) {
            XboxButton.DPAD_LEFT.mask or XboxButton.DPAD_RIGHT.mask
        } else {
            XboxButton.DPAD_UP.mask or XboxButton.DPAD_DOWN.mask
        }
        return state.copy(
            buttons = (state.buttons and clear.inv()) or pressed,
            dpadX = if (horizontal) value else state.dpadX,
            dpadY = if (horizontal) state.dpadY else value
        )
    }

    private fun signed(code: Int, value: Int): Float {
        val r = ranges[code]
        return if (r != null) r.toSigned(value.toFloat()) else (value / 32767f).coerceIn(-1f, 1f)
    }

    private fun unit(code: Int, value: Int): Float {
        val r = ranges[code]
        return if (r != null) r.toUnit(value.toFloat()) else (value / 255f).coerceIn(0f, 1f)
    }

    private fun resolveAxes() {
        val hasRx = ranges.containsKey(ABS_RX)
        val hasRy = ranges.containsKey(ABS_RY)
        val hasZ = ranges.containsKey(ABS_Z)
        val hasRz = ranges.containsKey(ABS_RZ)
        val hasGas = ranges.containsKey(ABS_GAS)
        val hasBrake = ranges.containsKey(ABS_BRAKE)

        when {
            hasRx && hasRy -> {
                rightXAxis = ABS_RX
                rightYAxis = ABS_RY
                ltAxis = if (hasBrake) ABS_BRAKE else ABS_Z
                rtAxis = if (hasGas) ABS_GAS else ABS_RZ
            }
            hasZ && hasRz -> {
                rightXAxis = ABS_Z
                rightYAxis = ABS_RZ
                ltAxis = if (hasBrake) ABS_BRAKE else -1
                rtAxis = if (hasGas) ABS_GAS else -1
            }
            else -> {
                rightXAxis = -1
                rightYAxis = -1
                ltAxis = if (hasBrake) ABS_BRAKE else -1
                rtAxis = if (hasGas) ABS_GAS else -1
            }
        }
    }

    private companion object {
        const val EV_KEY = 1
        const val EV_ABS = 3

        const val ABS_X = 0x00
        const val ABS_Y = 0x01
        const val ABS_Z = 0x02
        const val ABS_RX = 0x03
        const val ABS_RY = 0x04
        const val ABS_RZ = 0x05
        const val ABS_GAS = 0x09
        const val ABS_BRAKE = 0x0a
        const val ABS_HAT0X = 0x10
        const val ABS_HAT0Y = 0x11

        const val BTN_SOUTH = 0x130
        const val BTN_EAST = 0x131
        const val BTN_NORTH = 0x133
        const val BTN_WEST = 0x134
        const val BTN_TL = 0x136
        const val BTN_TR = 0x137
        const val BTN_TL2 = 0x138
        const val BTN_TR2 = 0x139
        const val BTN_SELECT = 0x13a
        const val BTN_START = 0x13b
        const val BTN_THUMBL = 0x13d
        const val BTN_THUMBR = 0x13e

        const val BTN_DPAD_UP = 0x220
        const val BTN_DPAD_DOWN = 0x221
        const val BTN_DPAD_LEFT = 0x222
        const val BTN_DPAD_RIGHT = 0x223
    }
}
