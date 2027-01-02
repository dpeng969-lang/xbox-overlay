package org.qianqiu.xboxoverlay.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.input.XboxButton
import kotlin.math.min

class XboxControllerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var state: GamepadState = GamepadState.EMPTY

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    private val accent = 0xFFEB4691.toInt()
    private val line = 0xFFBDD4EC.toInt()
    private val dark = 0xFF1B2430.toInt()

    fun setState(s: GamepadState) {
        if (s == state) return
        state = s
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(
            w,
            resolveSize((w * HwPadModel.VIEW_H / HwPadModel.VIEW_W).toInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = min(width / HwPadModel.VIEW_W, height / HwPadModel.VIEW_H)
        canvas.save()
        canvas.translate(
            (width - HwPadModel.VIEW_W * scale) / 2f,
            (height - HwPadModel.VIEW_H * scale) / 2f
        )
        canvas.scale(scale, scale)

        // 扳机
        drawTrigger(canvas, HwPadModel.l2, state.lt)
        drawTrigger(canvas, HwPadModel.r2, state.rt)

        // 机身
        fill.color = Color.WHITE
        canvas.drawPath(HwPadModel.outline, fill)
        stroke.color = line
        stroke.strokeWidth = 3f
        canvas.drawPath(HwPadModel.outline, stroke)

        // 肩键 L1 / R1
        drawBumper(canvas, 111.5f, 61.5f, 152.5f, 74.5f, state.isPressed(XboxButton.LB))
        drawBumper(canvas, 289.5f, 61.5f, 330.5f, 74.5f, state.isPressed(XboxButton.RB))

        // 摇杆 / 十字键 / 面键的外圈
        drawRing(canvas, 113f, 160f, 37.5f)
        drawRing(canvas, 278f, 238f, 37.5f)
        drawRing(canvas, 166f, 238f, 37.5f)
        drawRing(canvas, 329f, 160f, 37.5f)

        // 左右摇杆
        drawStick(canvas, 113f, 160f, state.lx, state.ly, state.isPressed(XboxButton.L3))
        drawStick(canvas, 278f, 238f, state.rx, state.ry, state.isPressed(XboxButton.R3))

        // 十字键
        drawPetal(canvas, HwPadModel.dpadUp, state.isPressed(XboxButton.DPAD_UP))
        drawPetal(canvas, HwPadModel.dpadRight, state.isPressed(XboxButton.DPAD_RIGHT))
        drawPetal(canvas, HwPadModel.dpadDown, state.isPressed(XboxButton.DPAD_DOWN))
        drawPetal(canvas, HwPadModel.dpadLeft, state.isPressed(XboxButton.DPAD_LEFT))

        // 面键：上=Y 右=B 下=A 左=X
        drawPetal(canvas, HwPadModel.faceTop, state.isPressed(XboxButton.Y))
        drawPetal(canvas, HwPadModel.faceRight, state.isPressed(XboxButton.B))
        drawPetal(canvas, HwPadModel.faceBottom, state.isPressed(XboxButton.A))
        drawPetal(canvas, HwPadModel.faceLeft, state.isPressed(XboxButton.X))

        // View / Menu
        drawMeta(canvas, 185f, 162f, state.isPressed(XboxButton.VIEW))
        drawMeta(canvas, 259f, 162f, state.isPressed(XboxButton.MENU))

        canvas.restore()
    }

    private fun drawTrigger(canvas: Canvas, path: Path, level: Float) {
        fill.color = Color.WHITE
        canvas.drawPath(path, fill)
        val v = level.coerceIn(0f, 1f)
        if (v > 0.02f) {
            fill.color = (accent and 0x00FFFFFF) or ((v * 190).toInt() shl 24)
            canvas.drawPath(path, fill)
        }
        stroke.color = line
        stroke.strokeWidth = 3f
        canvas.drawPath(path, stroke)
    }

    private fun drawBumper(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, pressed: Boolean) {
        val rect = RectF(l, t, r, b)
        fill.color = if (pressed) accent else Color.WHITE
        canvas.drawRoundRect(rect, 6.5f, 6.5f, fill)
        stroke.color = dark
        stroke.strokeWidth = 2.5f
        canvas.drawRoundRect(rect, 6.5f, 6.5f, stroke)
    }

    private fun drawRing(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        stroke.color = line
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx, cy, r, stroke)
    }

    private fun drawStick(canvas: Canvas, cx: Float, cy: Float, x: Float, y: Float, pressed: Boolean) {
        stroke.color = dark
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx, cy, 28f, stroke)

        val dx = x.coerceIn(-1f, 1f) * 12f
        val dy = -y.coerceIn(-1f, 1f) * 12f
        fill.color = accent
        canvas.drawCircle(cx + dx, cy + dy, 6f, fill)

        if (pressed) {
            stroke.color = accent
            stroke.strokeWidth = 4f
            canvas.drawCircle(cx, cy, 28f, stroke)
        }
    }

    private fun drawPetal(canvas: Canvas, path: Path, pressed: Boolean) {
        if (pressed) {
            fill.color = accent
            canvas.drawPath(path, fill)
        }
        stroke.color = dark
        stroke.strokeWidth = 4.5f
        canvas.drawPath(path, stroke)
    }

    private fun drawMeta(canvas: Canvas, cx: Float, cy: Float, pressed: Boolean) {
        fill.color = if (pressed) accent else Color.WHITE
        canvas.drawCircle(cx, cy, 10f, fill)
        stroke.color = dark
        stroke.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, 10f, stroke)
    }
}
