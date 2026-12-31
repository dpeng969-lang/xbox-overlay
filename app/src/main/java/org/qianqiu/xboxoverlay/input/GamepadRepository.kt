package org.qianqiu.xboxoverlay.input

import java.util.concurrent.CopyOnWriteArrayList

object GamepadRepository {

    interface Listener {
        fun onStateChanged(state: GamepadState) {}
        fun onDevicesChanged(devices: List<GamepadDevice>) {}
    }

    private val listeners = CopyOnWriteArrayList<Listener>()

    @Volatile
    var state: GamepadState = GamepadState.EMPTY
        private set

    @Volatile
    var devices: List<GamepadDevice> = emptyList()
        private set

    fun addListener(listener: Listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener)
        }
        listener.onStateChanged(state)
        listener.onDevicesChanged(devices)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    fun publishState(newState: GamepadState) {
        if (newState == state) return
        state = newState
        for (l in listeners) l.onStateChanged(newState)
    }

    fun publishDevices(newDevices: List<GamepadDevice>) {
        if (newDevices == devices) return
        devices = newDevices
        for (l in listeners) l.onDevicesChanged(newDevices)
    }
}
