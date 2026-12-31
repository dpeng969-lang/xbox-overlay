package org.qianqiu.xboxoverlay.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

object Liquid {
    val BG_TOP = 0xFFFFF1F7.toInt()
    val BG_MID = 0xFFFFE9F2.toInt()
    val BG_BOTTOM = 0xFFEDE7FF.toInt()
    val TEXT = 0xFF1E1E24.toInt()
    val SUB = 0xFF83838F.toInt()
    val ACCENT = 0xFFEB4691.toInt()
    val ACCENT_LIGHT = 0xFFFF8FBE.toInt()
    val GLASS_EDGE = 0x66FFFFFF.toInt()
}

fun Context.gDp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.liqBackground(): GradientDrawable =
    GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Liquid.BG_TOP, Liquid.BG_MID, Liquid.BG_BOTTOM)
    )

fun Context.glassCard(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = gDp(30).toFloat()
        colors = intArrayOf(0xD9FFFFFF.toInt(), 0x99FFFFFF.toInt())
        gradientType = GradientDrawable.LINEAR_GRADIENT
        orientation = GradientDrawable.Orientation.TOP_BOTTOM
        setStroke(gDp(1), Liquid.GLASS_EDGE)
    }
    elevation = gDp(4).toFloat()
    setPadding(gDp(18), gDp(16), gDp(18), gDp(16))
    layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = gDp(14) }
}

fun Context.gTitle(text: String, size: Float = 15f): TextView = TextView(this).apply {
    this.text = text
    textSize = size
    setTypeface(typeface, Typeface.BOLD)
    setTextColor(Liquid.TEXT)
}

fun Context.gSub(text: String, size: Float = 12f): TextView = TextView(this).apply {
    this.text = text
    textSize = size
    setTextColor(Liquid.SUB)
    setLineSpacing(0f, 1.25f)
}

fun Context.gButton(text: String, primary: Boolean = true, onClick: () -> Unit): Button =
    Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 15f
        setTextColor(if (primary) Color.WHITE else Liquid.TEXT)
        background = GradientDrawable().apply {
            cornerRadius = gDp(24).toFloat()
            if (primary) {
                colors = intArrayOf(Liquid.ACCENT_LIGHT, Liquid.ACCENT)
                gradientType = GradientDrawable.LINEAR_GRADIENT
                orientation = GradientDrawable.Orientation.LEFT_RIGHT
            } else {
                setColor(0x80FFFFFF.toInt())
                setStroke(gDp(1), Liquid.GLASS_EDGE)
            }
        }
        stateListAnimator = null
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, gDp(50)
        ).apply { topMargin = gDp(10) }
    }

fun Context.bottomNavBar(current: Int, tabs: List<Pair<String, Class<*>>>): LinearLayout {
    val ctx = this
    val bar = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = GradientDrawable().apply {
            cornerRadius = gDp(30).toFloat()
            setColor(0xB3FFFFFF.toInt())
            setStroke(gDp(1), Liquid.GLASS_EDGE)
        }
        setPadding(gDp(6), gDp(6), gDp(6), gDp(6))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, gDp(60)
        ).apply {
            leftMargin = gDp(14)
            rightMargin = gDp(14)
            bottomMargin = gDp(6)
        }
    }
    tabs.forEachIndexed { index, pair ->
        val item = TextView(ctx).apply {
            text = pair.first
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(if (index == current) Color.WHITE else Liquid.SUB)
            if (index == current) {
                background = GradientDrawable().apply {
                    cornerRadius = gDp(24).toFloat()
                    colors = intArrayOf(Liquid.ACCENT_LIGHT, Liquid.ACCENT)
                }
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            setOnClickListener {
                if (index == current) return@setOnClickListener
                runCatching {
                    val intent = Intent(ctx, pair.second)
                    intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    ctx.startActivity(intent)
                }
            }
        }
        bar.addView(item)
    }
    return bar
}

fun Context.openUri(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}


fun Context.openTelegram(handle: String) {
    val tg = Uri.parse("tg://resolve?domain=$handle")
    val intent = Intent(Intent.ACTION_VIEW, tg)
    if (runCatching { startActivity(intent) }.isSuccess) return
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$handle"))) }
}

fun android.app.Activity.addWallpaper(root: android.widget.FrameLayout) {
    val iv = android.widget.ImageView(this)
    iv.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
    val name = if (resources.configuration.smallestScreenWidthDp >= 600) "wallpaper_tablet" else "wallpaper"
    val id = resources.getIdentifier(name, "drawable", packageName)
    if (id != 0) iv.setImageResource(id)
    root.addView(iv, android.widget.FrameLayout.LayoutParams(-1, -1))
    val scrim = android.view.View(this)
    scrim.setBackgroundColor(0x59FFFFFF)
    root.addView(scrim, android.widget.FrameLayout.LayoutParams(-1, -1))
}
