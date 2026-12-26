package org.qianqiu.xboxoverlay.input

import android.view.InputDevice
import android.view.MotionEvent
import kotlin.math.abs

data class AxisRange(
    val axis: Int,
    val min: Float,
    val max: Float,
    val flat: Float
) {
    val span: Float get() = (max - min).takeIf { it > 0f } ?: 1f

    fun toUnit(value: Float): Float = ((value - min) / span).coerceIn(0f, 1f)

    fun toSigned(value: Float): Float {
        val signed = toUnit(value) * 2f - 1f
        val dead = (flat / span).coerceIn(0f, 0.5f)
        return if (abs(signed) <= dead) 0f else signed
    }
}

data class StickAxes(val x: AxisRange, val y: AxisRange)

data class GamepadDevice(
    val id: Int,
    val name: String,
    val sources: Int,
    val vendorId: Int,
    val productId: Int,
    val leftStick: StickAxes?,
    val rightStick: StickAxes?,
    val leftTrigger: AxisRange?,
    val rightTrigger: AxisRange?,
    val hatX: AxisRange?,
    val hatY: AxisRange?
) {
    val isGamepad: Boolean
        get() = (sources and InputDevice.SOURCE_CLASS_JOYSTICK) != 0 || (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

    val hasAnalog: Boolean
        get() = leftStick != null || rightStick != null || leftTrigger != null || rightTrigger != null

    companion object {
        fun from(device: InputDevice): GamepadDevice? {
            if (!isGamepadSource(device.sources)) return null

            val ranges = HashMap<Int, AxisRange>(16)
            for (r in device.motionRanges) {
                ranges[r.axis] = AxisRange(r.axis, r.min, r.max, r.flat)
            }

            fun axis(a: Int): AxisRange? = ranges[a]

            val lx = axis(MotionEvent.AXIS_X)
            val ly = axis(MotionEvent.AXIS_Y)
            val rx = axis(MotionEvent.AXIS_RX)
            val ry = axis(MotionEvent.AXIS_RY)
            val z = axis(MotionEvent.AXIS_Z)
            val rz = axis(MotionEvent.AXIS_RZ)

            val lt = axis(MotionEvent.AXIS_LTRIGGER) ?: axis(MotionEvent.AXIS_BRAKE)
            val rt = axis(MotionEvent.AXIS_RTRIGGER) ?: axis(MotionEvent.AXIS_GAS)

            val right = when {
                rx != null && ry != null -> StickAxes(rx, ry)
                z != null && rz != null -> StickAxes(z, rz)
                else -> null
            }

            return GamepadDevice(
                id = device.id,
                name = device.name ?: "未知设备",
                sources = device.sources,
                vendorId = device.vendorId,
                productId = device.productId,
                leftStick = if (lx != null && ly != null) StickAxes(lx, ly) else null,
                rightStick = right,
                leftTrigger = lt,
                rightTrigger = rt,
                hatX = axis(MotionEvent.AXIS_HAT_X),
                hatY = axis(MotionEvent.AXIS_HAT_Y)
            )
        }

        fun isGamepadSource(sources: Int): Boolean =
            (sources and InputDevice.SOURCE_CLASS_JOYSTICK) != 0 || (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
    }
}
