package org.qianqiu.xboxoverlay.data

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "xbox_overlay_prefs"

    private var sp: SharedPreferences? = null

    fun init(context: Context) {
        if (sp == null) {
            sp = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        }
    }

    private fun prefs(): SharedPreferences =
        sp ?: throw IllegalStateException("Prefs.init() 未被调用")

    var selectedDeviceId: Int
        get() = prefs().getInt("device_id", -1)
        set(value) = prefs().edit().putInt("device_id", value).apply()

    var overlayX: Int
        get() = prefs().getInt("overlay_x", 24)
        set(value) = prefs().edit().putInt("overlay_x", value).apply()

    var overlayY: Int
        get() = prefs().getInt("overlay_y", 160)
        set(value) = prefs().edit().putInt("overlay_y", value).apply()

    var overlayScale: Float
        get() = prefs().getFloat("overlay_scale", 1f).coerceIn(0.6f, 1.6f)
        set(value) = prefs().edit().putFloat("overlay_scale", value.coerceIn(0.6f, 1.6f)).apply()

    var overlayAlpha: Float
        get() = prefs().getFloat("overlay_alpha", 0.72f).coerceIn(0.15f, 0.8f)
        set(value) = prefs().edit().putFloat("overlay_alpha", value.coerceIn(0.15f, 0.8f)).apply()

    var compactMode: Boolean
        get() = prefs().getBoolean("compact_mode", false)
        set(value) = prefs().edit().putBoolean("compact_mode", value).apply()

    var touchPassthrough: Boolean
        get() = prefs().getBoolean("touch_passthrough", true)
        set(value) = prefs().edit().putBoolean("touch_passthrough", value).apply()

    var shizukuMode: Boolean
        get() = prefs().getBoolean("shizuku_mode", false)
        set(value) = prefs().edit().putBoolean("shizuku_mode", value).apply()
}
