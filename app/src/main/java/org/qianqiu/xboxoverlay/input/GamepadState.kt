package org.qianqiu.xboxoverlay.input

import android.view.KeyEvent

enum class XboxButton(val mask: Int) {
    A(1 shl 0),
    B(1 shl 1),
    X(1 shl 2),
    Y(1 shl 3),
    LB(1 shl 4),
    RB(1 shl 5),
    L3(1 shl 6),
    R3(1 shl 7),
    VIEW(1 shl 8),
    MENU(1 shl 9),
    DPAD_UP(1 shl 10),
    DPAD_DOWN(1 shl 11),
    DPAD_LEFT(1 shl 12),
    DPAD_RIGHT(1 shl 13);

    companion object {
        fun fromKeyCode(keyCode: Int): XboxButton? = when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> A
            KeyEvent.KEYCODE_BUTTON_B -> B
            KeyEvent.KEYCODE_BUTTON_X -> X
            KeyEvent.KEYCODE_BUTTON_Y -> Y
            KeyEvent.KEYCODE_BUTTON_L1 -> LB
            KeyEvent.KEYCODE_BUTTON_R1 -> RB
            KeyEvent.KEYCODE_BUTTON_THUMBL -> L3
            KeyEvent.KEYCODE_BUTTON_THUMBR -> R3
            KeyEvent.KEYCODE_BUTTON_SELECT -> VIEW
            KeyEvent.KEYCODE_BUTTON_START -> MENU
            KeyEvent.KEYCODE_DPAD_UP -> DPAD_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> DPAD_DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> DPAD_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> DPAD_RIGHT
            else -> null
        }
    }
}

data class GamepadState(
    val connected: Boolean = false,
    val deviceId: Int = -1,
    val deviceName: String = "",
    val buttons: Int = 0,
    val lx: Float = 0f,
    val ly: Float = 0f,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val lt: Float = 0f,
    val rt: Float = 0f,
    val dpadX: Int = 0,
    val dpadY: Int = 0,
    val lastEventAt: Long = 0L
) {
    fun isPressed(button: XboxButton): Boolean = buttons and button.mask != 0

    val ltPercent: Int get() = (lt * 100f).toInt().coerceIn(0, 100)
    val rtPercent: Int get() = (rt * 100f).toInt().coerceIn(0, 100)

    fun withButton(button: XboxButton, down: Boolean): GamepadState {
        val next = if (down) buttons or button.mask else buttons and button.mask.inv()
        if (next == buttons) return this
        return copy(buttons = next, lastEventAt = System.currentTimeMillis())
    }

    fun cleared(): GamepadState = copy(
        connected = connected,
        buttons = 0,
        lx = 0f, ly = 0f, rx = 0f, ry = 0f,
        lt = 0f, rt = 0f,
        dpadX = 0, dpadY = 0
    )

    companion object {
        val EMPTY = GamepadState()
    }
}
