package org.qianqiu.xboxoverlay.input

import android.content.Context
import android.hardware.input.InputManager

class InputDeviceScanner(context: Context) {

    private val inputManager =
        context.applicationContext.getSystemService(Context.INPUT_SERVICE) as InputManager

    private var callback: ((List<GamepadDevice>) -> Unit)? = null
    private var started = false

    private val deviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) { refresh() }
        override fun onInputDeviceRemoved(deviceId: Int) { refresh() }
        override fun onInputDeviceChanged(deviceId: Int) { refresh() }
    }

    fun start(onChanged: (List<GamepadDevice>) -> Unit) {
        callback = onChanged
        if (!started) {
            inputManager.registerInputDeviceListener(deviceListener, null)
            started = true
        }
        refresh()
    }

    fun stop() {
        if (started) {
            inputManager.unregisterInputDeviceListener(deviceListener)
            started = false
        }
        callback = null
    }

    fun refresh(): List<GamepadDevice> {
        val result = ArrayList<GamepadDevice>()
        for (id in inputManager.inputDeviceIds) {
            val device = inputManager.getInputDevice(id) ?: continue
            GamepadDevice.from(device)?.let { result.add(it) }
        }
        result.sortBy { it.id }
        callback?.invoke(result)
        return result
    }
}
