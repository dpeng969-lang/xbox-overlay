package org.qianqiu.xboxoverlay.input

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import org.qianqiu.xboxoverlay.data.Prefs

class GamepadInputManager(context: Context) {

    private val scanner = InputDeviceScanner(context)

    private var devices: List<GamepadDevice> = emptyList()
    private var selectedId: Int = Prefs.selectedDeviceId
    private var state: GamepadState = GamepadState.EMPTY
    private var started = false

    private val dpadMask: Int =
        XboxButton.DPAD_UP.mask or XboxButton.DPAD_DOWN.mask or
            XboxButton.DPAD_LEFT.mask or XboxButton.DPAD_RIGHT.mask

    fun start() {
        if (started) return
        started = true

        scanner.start { list ->
            devices = list
            GamepadRepository.publishDevices(list)

            val target = resolveSelected(list)
            selectedId = target?.id ?: -1
            Prefs.selectedDeviceId = selectedId

            state = state.copy(
                connected = target != null,
                deviceId = target?.id ?: -1,
                deviceName = target?.name ?: ""
            ).cleared()
            publish()
        }
    }

    fun stop() {
        if (!started) return
        started = false
        scanner.stop()
        state = GamepadState.EMPTY
        publish()
    }

    fun selectDevice(deviceId: Int) {
        selectedId = deviceId
        Prefs.selectedDeviceId = deviceId
        val target = devices.firstOrNull { it.id == deviceId }
        state = state.copy(
            connected = target != null,
            deviceId = target?.id ?: -1,
            deviceName = target?.name ?: ""
        ).cleared()
        publish()
    }

    fun reset() {
        if (!started) return
        state = state.cleared()
        publish()
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        if (!started) return false
        if (event.action != KeyEvent.ACTION_DOWN && event.action != KeyEvent.ACTION_UP) return false
        if (!GamepadDevice.isGamepadSource(event.source)) return false

        val dev = devices.firstOrNull { it.id == event.deviceId } ?: return false
        if (!acceptDevice(dev)) return false

        val down = event.action == KeyEvent.ACTION_DOWN

        when (event.keyCode) {
            KeyEvent.KEYCODE_BUTTON_L2 -> {
                state = state.copy(lt = if (down) 1f else 0f)
                publish()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_R2 -> {
                state = state.copy(rt = if (down) 1f else 0f)
                publish()
                return true
            }
        }

        val button = XboxButton.fromKeyCode(event.keyCode) ?: return false
        state = state.withButton(button, down)
        publish()
        return true
    }

    fun handleGenericMotion(event: MotionEvent): Boolean {
        if (!started) return false
        if (event.action != MotionEvent.ACTION_MOVE) return false
        if (!GamepadDevice.isGamepadSource(event.source)) return false

        val dev = devices.firstOrNull { it.id == event.deviceId } ?: return false
        if (!acceptDevice(dev)) return false

        val lx = dev.leftStick?.let { it.x.toSigned(event.getAxisValue(it.x.axis)) } ?: state.lx
        val ly = dev.leftStick?.let { it.y.toSigned(event.getAxisValue(it.y.axis)) } ?: state.ly
        val rx = dev.rightStick?.let { it.x.toSigned(event.getAxisValue(it.x.axis)) } ?: state.rx
        val ry = dev.rightStick?.let { it.y.toSigned(event.getAxisValue(it.y.axis)) } ?: state.ry
        val lt = dev.leftTrigger?.toUnit(event.getAxisValue(dev.leftTrigger.axis)) ?: state.lt
        val rt = dev.rightTrigger?.toUnit(event.getAxisValue(dev.rightTrigger.axis)) ?: state.rt

        var buttons = state.buttons
        val hatX = dev.hatX?.let { hatValue(event, it) }
        val hatY = dev.hatY?.let { hatValue(event, it) }
        if (hatX != null || hatY != null) {
            buttons = buttons and dpadMask.inv()
            val hx = hatX ?: 0f
            val hy = hatY ?: 0f
            if (hx <= -0.5f) buttons = buttons or XboxButton.DPAD_LEFT.mask
            if (hx >= 0.5f) buttons = buttons or XboxButton.DPAD_RIGHT.mask
            if (hy <= -0.5f) buttons = buttons or XboxButton.DPAD_UP.mask
            if (hy >= 0.5f) buttons = buttons or XboxButton.DPAD_DOWN.mask
        }

        state = state.copy(
            connected = true,
            deviceId = dev.id,
            deviceName = dev.name,
            buttons = buttons,
            lx = lx, ly = ly, rx = rx, ry = ry, lt = lt, rt = rt,
            lastEventAt = System.currentTimeMillis()
        )
        publish()
        return true
    }

    fun currentDevices(): List<GamepadDevice> = devices

    private fun acceptDevice(dev: GamepadDevice): Boolean {
        if (selectedId == -1) {
            selectedId = dev.id
            Prefs.selectedDeviceId = dev.id
        }
        return dev.id == selectedId
    }

    private fun hatValue(event: MotionEvent, range: AxisRange): Float =
        range.toUnit(event.getAxisValue(range.axis)) * 2f - 1f

    private fun resolveSelected(list: List<GamepadDevice>): GamepadDevice? {
        list.firstOrNull { it.id == selectedId }?.let { return it }
        return list.firstOrNull()
    }

    private fun publish() {
        GamepadRepository.publishState(state)
    }
}
