package org.qianqiu.xboxoverlay.settings

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import org.qianqiu.xboxoverlay.OverlayService
import org.qianqiu.xboxoverlay.data.Prefs
import org.qianqiu.xboxoverlay.ui.MiuixStyle
import org.qianqiu.xboxoverlay.ui.miuixButton
import org.qianqiu.xboxoverlay.ui.miuixCard
import org.qianqiu.xboxoverlay.ui.miuixDp
import org.qianqiu.xboxoverlay.ui.miuixSub
import org.qianqiu.xboxoverlay.ui.miuixTitle
import kotlin.math.roundToInt

class SettingsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.init(this)

        val scroll = ScrollView(this).apply { setBackgroundColor(MiuixStyle.BG) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(miuixDp(16), miuixDp(28), miuixDp(16), miuixDp(28))
        }
        scroll.addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        root.addView(TextView(this).apply {
            text = "悬浮窗设置"
            textSize = 30f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(MiuixStyle.TEXT)
            setPadding(0, 0, 0, miuixDp(16))
        })

        val card = miuixCard()
        card.addView(miuixTitle("透明度（上限 80%，避免 Android 12 拦截游戏触摸）"))
        card.addView(SeekBar(this).apply {
            max = 65
            progress = ((Prefs.overlayAlpha * 100f).roundToInt() - 15).coerceIn(0, 65)
            setOnSeekBarChangeListener(simpleListener(
                onChange = { Prefs.overlayAlpha = (it + 15) / 100f },
                onStop = { OverlayService.refresh(this@SettingsActivity) }
            ))
        })

        card.addView(miuixTitle("缩放").apply { setPadding(0, miuixDp(8), 0, 0) })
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
            setPadding(0, miuixDp(8), 0, 0)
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
        root.addView(card)

        root.addView(miuixButton("重置悬浮窗位置") {
            Prefs.overlayX = 24
            Prefs.overlayY = 160
            OverlayService.refresh(this)
        })
        root.addView(miuixButton("关闭悬浮窗", primary = false) {
            OverlayService.stop(this)
        })

        root.addView(miuixSub("Android 12 起，遮挡不透明度超过 0.8 的悬浮窗会拦截下层应用触摸；穿透模式下窗口不接收触摸，因此不能拖动。").apply {
            setPadding(0, miuixDp(14), 0, 0)
        })

        setContentView(scroll)
    }

    private fun simpleListener(onChange: (Int) -> Unit, onStop: () -> Unit): SeekBar.OnSeekBarChangeListener =
        object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) onChange(progress)
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = onStop()
        }
}
