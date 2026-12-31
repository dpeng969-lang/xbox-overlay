package org.qianqiu.xboxoverlay.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import org.qianqiu.xboxoverlay.data.Prefs
import org.qianqiu.xboxoverlay.input.GamepadRepository
import org.qianqiu.xboxoverlay.input.GamepadState
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

class OverlayController(private val context: Context) {

    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var params: WindowManager.LayoutParams? = null
    private var root: View? = null
    private var fullView: XboxControllerView? = null
    private var compactView: CompactOverlayView? = null

    fun show() {
        if (root != null) return
        rebuild()
    }

    fun hide() {
        root?.let { v -> runCatching { wm.removeView(v) } }
        root = null
        fullView = null
        compactView = null
        params = null
    }

    fun updateState(state: GamepadState) {
        fullView?.setState(state)
        compactView?.setState(state)
    }

    fun rebuild() {
        hide()

        val compact = Prefs.compactMode
        val scale = Prefs.overlayScale
        val baseW = dp(if (compact) 330 else 400)
        val aspect = if (compact) 0.26f else 0.70f
        val width = (baseW * scale).roundToInt()
        val height = (width * aspect).roundToInt()

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            if (Prefs.touchPassthrough) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0

        val lp = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = Prefs.overlayX
            y = Prefs.overlayY
            alpha = Prefs.overlayAlpha
        }

        val view: View = if (compact) {
            CompactOverlayView(context).also {
                compactView = it
                it.setState(GamepadRepository.state)
            }
        } else {
            XboxControllerView(context).also {
                fullView = it
                it.setState(GamepadRepository.state)
            }
        }

        if (!Prefs.touchPassthrough) {
            attachTouch(view, lp)
        }

        try {
            wm.addView(view, lp)
        } catch (t: Throwable) {
            root = null
            fullView = null
            compactView = null
            params = null
            return
        }

        root = view
        params = lp
    }

    fun applyPrefs() = rebuild()

    private fun attachTouch(view: View, lp: WindowManager.LayoutParams) {
        var startX = 0
        var startY = 0
        var downRawX = 0f
        var downRawY = 0f
        var moved = false
        var baseW = 0
        var baseAspect = 1f
        var startDist = 0f
        var pinching = false

        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = lp.x
                    startY = lp.y
                    downRawX = e.rawX
                    downRawY = e.rawY
                    moved = false
                    baseW = lp.width
                    baseAspect = lp.height.toFloat() / lp.width.toFloat()
                }

                MotionEvent.ACTION_POINTER_DOWN -> {
                    if (e.pointerCount >= 2) {
                        startDist = distance(e)
                        baseW = lp.width
                        baseAspect = lp.height.toFloat() / lp.width.toFloat()
                        pinching = true
                    }
                }

                MotionEvent.ACTION_MOVE -> {
                    if (pinching && e.pointerCount >= 2 && startDist > 1f) {
                        val ratio = distance(e) / startDist
                        val newW = (baseW * ratio).roundToInt().coerceIn(dp(200), dp(900))
                        lp.width = newW
                        lp.height = (newW * baseAspect).roundToInt()
                        runCatching { wm.updateViewLayout(v, lp) }
                    } else {
                        val dx = (e.rawX - downRawX).roundToInt()
                        val dy = (e.rawY - downRawY).roundToInt()
                        lp.x = startX + dx
                        lp.y = startY + dy
                        runCatching { wm.updateViewLayout(v, lp) }
                        if (abs(dx) + abs(dy) > dp(10)) moved = true
                    }
                }

                MotionEvent.ACTION_UP -> {
                    Prefs.overlayX = lp.x
                    Prefs.overlayY = lp.y
                    if (!pinching && !moved) {
                        v.post {
                            Prefs.compactMode = !Prefs.compactMode
                            rebuild()
                        }
                    }
                    startDist = 0f
                    pinching = false
                }

                MotionEvent.ACTION_POINTER_UP -> {
                    if (e.pointerCount <= 2) {
                        startDist = 0f
                        pinching = false
                        Prefs.overlayX = lp.x
                        Prefs.overlayY = lp.y
                    }
                }

                MotionEvent.ACTION_CANCEL -> {
                    startDist = 0f
                    pinching = false
                }
            }
            true
        }
    }

    private fun distance(e: MotionEvent): Float =
        hypot(e.getX(0) - e.getX(1), e.getY(0) - e.getY(1))

    private fun dp(v: Int): Int = (v * context.resources.displayMetrics.density).roundToInt()
}
