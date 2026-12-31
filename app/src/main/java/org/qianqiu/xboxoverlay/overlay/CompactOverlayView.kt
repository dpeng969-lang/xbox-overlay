package org.qianqiu.xboxoverlay.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.input.XboxButton
import kotlin.math.abs
import kotlin.math.min

class CompactOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var state: GamepadState = GamepadState.EMPTY
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val rect = RectF()

    private val accent = 0xFFEB4691.toInt()
    private val track = 0xFFE4E8EF.toInt()

    fun setState(s: GamepadState) {
        if (s == state) return
        state = s
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = (w * H / W).toInt()
        setMeasuredDimension(w, resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = min(width / W, height / H)
        canvas.save()
        canvas.translate((width - W * scale) / 2f, (height - H * scale) / 2f)
        canvas.scale(scale, scale)

        rect.set(4f, 4f, 996f, 256f)
        fill.color = 0xFFF7F8FA.toInt()
        canvas.drawRoundRect(rect, 44f, 44f, fill)
        stroke.color = 0xFFE2E6ED.toInt()
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 44f, 44f, stroke)

        drawBar(canvas, 60f, 34f, 300f, 66f, state.lt, "LT")
        drawBar(canvas, 700f, 34f, 940f, 66f, state.rt, "RT")

        drawStick(canvas, 170f, 168f, state.lx, state.ly)
        drawStick(canvas, 830f, 168f, state.rx, state.ry)

        drawFace(canvas, 500f, 206f, XboxButton.A, "A")
        drawFace(canvas, 546f, 168f, XboxButton.B, "B")
        drawFace(canvas, 454f, 168f, XboxButton.X, "X")
        drawFace(canvas, 500f, 130f, XboxButton.Y, "Y")

        drawDot(canvas, 410f, 62f, XboxButton.VIEW)
        drawDot(canvas, 590f, 62f, XboxButton.MENU)

        canvas.restore()
    }

    private fun drawBar(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, level: Float, label: String) {
        rect.set(l, t, r, b)
        fill.color = track
        canvas.drawRoundRect(rect, 16f, 16f, fill)
        val v = level.coerceIn(0f, 1f)
        if (v > 0.01f) {
            canvas.save()
            canvas.clipRect(l, t, l + (r - l) * v, b)
            fill.color = accent
            canvas.drawRoundRect(rect, 16f, 16f, fill)
            canvas.restore()
        }
        text.color = 0xFF3A3F4A.toInt()
        text.textSize = 24f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("$label ${(v * 100).toInt()}%", rect.centerX(), rect.centerY() + 9f, text)
    }

    private fun drawStick(canvas: Canvas, cx: Float, cy: Float, x: Float, y: Float) {
        fill.color = 0xFF262A33.toInt()
        canvas.drawCircle(cx, cy, 62f, fill)
        stroke.color = 0xFFC6CCD6.toInt()
        stroke.strokeWidth = 4f
        canvas.drawCircle(cx, cy, 62f, stroke)
        val max = 28f
        fill.color = if (abs(x) > 0.04f || abs(y) > 0.04f) accent else Color.WHITE
        canvas.drawCircle(cx + x.coerceIn(-1f, 1f) * max, cy + y.coerceIn(-1f, 1f) * max, 24f, fill)
    }

    private fun drawFace(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, label: String) {
        val pressed = state.isPressed(button)
        fill.color = when (button) {
            XboxButton.A -> 0xFF5CB85C.toInt()
            XboxButton.B -> 0xFFE5484D.toInt()
            XboxButton.X -> 0xFF3B82F6.toInt()
            XboxButton.Y -> 0xFFF2B824.toInt()
            else -> accent
        }
        canvas.drawCircle(cx, cy, 22f, fill)
        if (pressed) {
            stroke.color = accent
            stroke.strokeWidth = 6f
            canvas.drawCircle(cx, cy, 25f, stroke)
        }
        text.color = Color.WHITE
        text.textSize = 24f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, cx, cy + 8f, text)
    }

    private fun drawDot(canvas: Canvas, cx: Float, cy: Float, button: XboxButton) {
        val pressed = state.isPressed(button)
        fill.color = if (pressed) accent else 0xFFDDE1E8.toInt()
        canvas.drawCircle(cx, cy, 14f, fill)
        if (pressed) {
            stroke.color = accent
            stroke.strokeWidth = 4f
            canvas.drawCircle(cx, cy, 17f, stroke)
        }
    }

    private companion object {
        const val W = 1000f
        const val H = 260f
    }
}
