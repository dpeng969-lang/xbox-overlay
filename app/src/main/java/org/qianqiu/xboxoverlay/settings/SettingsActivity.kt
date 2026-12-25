package org.qianqiu.xboxoverlay.settings

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import org.qianqiu.xboxoverlay.OverlayService
import org.qianqiu.xboxoverlay.data.Prefs
import kotlin.math.roundToInt

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)

        val scroll = ScrollView(this).apply { setBackgroundColor(0xFFF6F7F9.toInt()) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(24))
        }
        scroll.addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        root.addView(TextView(this).apply {
            text = "悬浮窗设置"
            textSize = 22f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(0xFF23262E.toInt())
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1), 0xFFE6E9EF.toInt())
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }

        card.addView(label("透明度（上限 80%，避免 Android 12 拦截游戏触摸）"))
        card.addView(SeekBar(this).apply {
            max = 65
            progress = ((Prefs.overlayAlpha * 100f).roundToInt() - 15).coerceIn(0, 65)
            setOnSeekBarChangeListener(simpleListener(
                onChange = { Prefs.overlayAlpha = (it + 15) / 100f },
                onStop = { OverlayService.refresh(this@SettingsActivity) }
            ))
        })

        card.addView(label("缩放"))
        card.addView(SeekBar(this).apply {
            max = 100
            progress = ((Prefs.overlayScale * 100f).roundToInt() - 60).coerceIn(0, 100)
            setOnSeekBarChangeListener(simpleListener(
                onChange = { Prefs.overlayScale = (it + 60) / 100f },
                onStop = { OverlayService.refresh(this@SettingsActivity) }
            ))
        })

        card.addView(Switch(this).apply {
            text = "精简模式"
            textSize = 14f
            isChecked = Prefs.compactMode
            setOnCheckedChangeListener { _, checked ->
                Prefs.compactMode = checked
                OverlayService.refresh(this@SettingsActivity)
            }
        })

        card.addView(Switch(this).apply {
            text = "触摸穿透（开启后无法拖动）"
            textSize = 14f
            isChecked = Prefs.touchPassthrough
            setOnCheckedChangeListener { _, checked ->
                Prefs.touchPassthrough = checked
                OverlayService.refresh(this@SettingsActivity)
            }
        })

        card.addView(Button(this).apply {
            text = "重置悬浮窗位置"
            setOnClickListener {
                Prefs.overlayX = 24
                Prefs.overlayY = 160
                OverlayService.refresh(this@SettingsActivity)
            }
        })

        card.addView(Button(this).apply {
            text = "关闭悬浮窗"
            setOnClickListener { OverlayService.stop(this@SettingsActivity) }
        })

        root.addView(card)

        root.addView(TextView(this).apply {
            text = "说明：Android 12 起，遮挡不透明度超过 0.8 的悬浮窗会拦截下层应用触摸；" +
                "穿透模式下窗口不接收触摸，因此不能拖动。请按需切换。"
            textSize = 12f
            setTextColor(0xFF8B93A2.toInt())
            setPadding(0, dp(12), 0, 0)
        })

        setContentView(scroll)
    }

    private fun simpleListener(
        onChange: (Int) -> Unit,
        onStop: () -> Unit
    ): SeekBar.OnSeekBarChangeListener = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (fromUser) onChange(progress)
        }

        override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
        override fun onStopTrackingTouch(seekBar: SeekBar?) = onStop()
    }

    private fun label(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 12f
        setTextColor(0xFF8B93A2.toInt())
        setPadding(0, dp(12), 0, 0)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()
}
