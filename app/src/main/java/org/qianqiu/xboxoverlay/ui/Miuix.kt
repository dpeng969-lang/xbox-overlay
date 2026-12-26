package org.qianqiu.xboxoverlay.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

object MiuixStyle {
    val BG = 0xFFF5F5F7.toInt()
    val CARD = Color.WHITE
    val TEXT = 0xFF1B1B1F.toInt()
    val SUB = 0xFF8A8A8E.toInt()
    val ACCENT = 0xFFEB4691.toInt()
    val DIVIDER = 0xFFEDEDF0.toInt()
    val SECONDARY = 0xFFF0F0F3.toInt()
}

fun Context.miuixDp(v: Int): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

fun Context.miuixCard(): LinearLayout = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    background = GradientDrawable().apply {
        cornerRadius = miuixDp(24).toFloat()
        setColor(MiuixStyle.CARD)
    }
    setPadding(miuixDp(16), miuixDp(14), miuixDp(16), miuixDp(14))
    layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = miuixDp(12) }
}

fun Context.miuixTitle(text: String): TextView = TextView(this).apply {
    this.text = text
    textSize = 16f
    setTypeface(typeface, Typeface.BOLD)
    setTextColor(MiuixStyle.TEXT)
}

fun Context.miuixSub(text: String): TextView = TextView(this).apply {
    this.text = text
    textSize = 12f
    setTextColor(MiuixStyle.SUB)
    setLineSpacing(0f, 1.25f)
}

fun Context.miuixButton(text: String, primary: Boolean = true, onClick: () -> Unit): Button =
    Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 15f
        setTextColor(if (primary) Color.WHITE else MiuixStyle.TEXT)
        background = GradientDrawable().apply {
            cornerRadius = miuixDp(16).toFloat()
            setColor(if (primary) MiuixStyle.ACCENT else MiuixStyle.SECONDARY)
        }
        stateListAnimator = null
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            miuixDp(46)
        ).apply { topMargin = miuixDp(10) }
    }

fun Context.miuixDivider(): View = View(this).apply {
    setBackgroundColor(MiuixStyle.DIVIDER)
    layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, miuixDp(1)
    ).apply { topMargin = miuixDp(12); bottomMargin = miuixDp(12) }
}

