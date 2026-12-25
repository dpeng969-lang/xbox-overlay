package org.qianqiu.xboxoverlay.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import org.qianqiu.xboxoverlay.input.GamepadState
import org.qianqiu.xboxoverlay.input.XboxButton
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

class XboxControllerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var state: GamepadState = GamepadState.EMPTY

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val path = Path()
    private val rect = RectF()

    private val bodyColor = 0xFFF3F4F7.toInt()
    private val bodyEdge = 0xFFD5DAE3.toInt()
    private val muted = 0xFF8B93A2.toInt()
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
        val dx = (width - W * scale) / 2f
        val dy = (height - H * scale) / 2f
        canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(scale, scale)

        drawBody(canvas)
        drawTrigger(canvas, 120f, 30f, 290f, 88f, state.lt, "LT", state.lt > 0.01f)
        drawTrigger(canvas, 710f, 30f, 880f, 88f, state.rt, "RT", state.rt > 0.01f)
        drawBumper(canvas, 110f, 96f, 300f, 146f, "LB", state.isPressed(XboxButton.LB))
        drawBumper(canvas, 700f, 96f, 890f, 146f, "RB", state.isPressed(XboxButton.RB))

        drawStick(canvas, 300f, 300f, state.lx, state.ly, "L")
        drawStick(canvas, 700f, 452f, state.rx, state.ry, "R")
        drawDpad(canvas, 300f, 452f)

        drawFaceButton(canvas, 700f, 232f, XboxButton.Y, "Y")
        drawFaceButton(canvas, 642f, 290f, XboxButton.X, "X")
        drawFaceButton(canvas, 758f, 290f, XboxButton.B, "B")
        drawFaceButton(canvas, 700f, 348f, XboxButton.A, "A")

        drawSmallButton(canvas, 452f, 330f, XboxButton.VIEW, 0)
        drawSmallButton(canvas, 548f, 330f, XboxButton.MENU, 1)

        fill.color = 0xFF9BE3B4.toInt()
        canvas.drawCircle(500f, 232f, 26f, fill)
        text.color = Color.WHITE
        text.textSize = 26f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("X", 500f, 241f, text)

        text.typeface = Typeface.DEFAULT
        text.textSize = 22f
        text.color = muted
        canvas.drawText(state.deviceName.ifEmpty { "未连接手柄" }, W / 2f, 682f, text)

        fill.color = if (state.connected) 0xFF1F9D55.toInt() else 0xFFC3C9D4.toInt()
        canvas.drawCircle(352f, 675f, 7f, fill)

        canvas.restore()
    }

    private fun drawBody(canvas: Canvas) {
        path.reset()
        path.addRoundRect(RectF(50f, 140f, 950f, 480f), 150f, 150f, Path.Direction.CW)
        path.addCircle(215f, 515f, 145f, Path.Direction.CW)
        path.addCircle(785f, 515f, 145f, Path.Direction.CW)
        fill.color = bodyColor
        canvas.drawPath(path, fill)
        stroke.color = bodyEdge
        stroke.strokeWidth = 5f
        canvas.drawPath(path, stroke)
    }

    private fun drawTrigger(
        canvas: Canvas, l: Float, t: Float, r: Float, b: Float,
        level: Float, label: String, active: Boolean
    ) {
        rect.set(l, t, r, b)
        fill.color = track
        canvas.drawRoundRect(rect, 18f, 18f, fill)

        val clamped = level.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            canvas.save()
            canvas.clipRect(l, b - (b - t) * clamped, r, b)
            fill.color = accent
            canvas.drawRoundRect(rect, 18f, 18f, fill)
            canvas.restore()
        }

        stroke.color = if (active) accent else bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 18f, 18f, stroke)

        text.color = 0xFF3A3F4A.toInt()
        text.textSize = 24f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("$label ${(clamped * 100).toInt()}%", rect.centerX(), rect.centerY() + 8f, text)
    }

    private fun drawBumper(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, label: String, pressed: Boolean) {
        rect.set(l, t, r, b)
        fill.color = if (pressed) accent else 0xFFE1E5EC.toInt()
        canvas.drawRoundRect(rect, 20f, 20f, fill)
        stroke.color = if (pressed) accent else bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 20f, 20f, stroke)
        text.color = if (pressed) Color.WHITE else 0xFF4A505C.toInt()
        text.textSize = 26f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, rect.centerX(), rect.centerY() + 9f, text)
    }

    private fun drawStick(canvas: Canvas, cx: Float, cy: Float, x: Float, y: Float, label: String) {
        fill.color = 0xFF262A33.toInt()
        canvas.drawCircle(cx, cy, 78f, fill)
        stroke.color = 0xFFC6CCD6.toInt()
        stroke.strokeWidth = 5f
        canvas.drawCircle(cx, cy, 78f, stroke)

        val max = 38f
        val dx = x.coerceIn(-1f, 1f) * max
        val dy = y.coerceIn(-1f, 1f) * max
        fill.color = if (abs(x) > 0.04f || abs(y) > 0.04f) accent else Color.WHITE
        canvas.drawCircle(cx + dx, cy + dy, 30f, fill)

        text.color = muted
        text.textSize = 18f
        text.typeface = Typeface.DEFAULT
        canvas.drawText(
            String.format(Locale.US, "%s %+.2f,%+.2f", label, x, y),
            cx, cy + 116f, text
        )
    }

    private fun drawDpad(canvas: Canvas, cx: Float, cy: Float) {
        val arm = 62f
        val th = 22f
        path.reset()
        path.addRoundRect(RectF(cx - arm, cy - th, cx + arm, cy + th), 8f, 8f, Path.Direction.CW)
        path.addRoundRect(RectF(cx - th, cy - arm, cx + th, cy + arm), 8f, 8f, Path.Direction.CW)
        fill.color = 0xFF3A3F4A.toInt()
        canvas.drawPath(path, fill)

        fill.color = accent
        if (state.isPressed(XboxButton.DPAD_UP)) {
            canvas.drawRoundRect(RectF(cx - th, cy - arm, cx + th, cy - th + 8f), 8f, 8f, fill)
        }
        if (state.isPressed(XboxButton.DPAD_DOWN)) {
            canvas.drawRoundRect(RectF(cx - th, cy + th - 8f, cx + th, cy + arm), 8f, 8f, fill)
        }
        if (state.isPressed(XboxButton.DPAD_LEFT)) {
            canvas.drawRoundRect(RectF(cx - arm, cy - th, cx - th + 8f, cy + th), 8f, 8f, fill)
        }
        if (state.isPressed(XboxButton.DPAD_RIGHT)) {
            canvas.drawRoundRect(RectF(cx + th - 8f, cy - th, cx + arm, cy + th), 8f, 8f, fill)
        }
    }

    private fun drawFaceButton(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, label: String) {
        val pressed = state.isPressed(button)
        fill.color = when (button) {
            XboxButton.A -> 0xFF5CB85C.toInt()
            XboxButton.B -> 0xFFE5484D.toInt()
            XboxButton.X -> 0xFF3B82F6.toInt()
            XboxButton.Y -> 0xFFF2B824.toInt()
            else -> accent
        }
        canvas.drawCircle(cx, cy, 32f, fill)

        stroke.color = if (pressed) accent else 0x33000000
        stroke.strokeWidth = if (pressed) 8f else 3f
        canvas.drawCircle(cx, cy, if (pressed) 36f else 32f, stroke)

        text.color = Color.WHITE
        text.textSize = 34f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, cx, cy + 12f, text)
    }

    private fun drawSmallButton(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, icon: Int) {
        val pressed = state.isPressed(button)
        fill.color = if (pressed) accent else 0xFFDDE1E8.toInt()
        canvas.drawCircle(cx, cy, 18f, fill)
        stroke.color = 0xFFB7BEC9.toInt()
        stroke.strokeWidth = 2f
        canvas.drawCircle(cx, cy, 18f, stroke)

        fill.color = if (pressed) Color.WHITE else 0xFF5A6270.toInt()
        if (icon == 0) {
            canvas.drawRect(cx - 9f, cy - 7f, cx - 1f, cy + 1f, fill)
            canvas.drawRect(cx + 1f, cy - 1f, cx + 9f, cy + 7f, fill)
        } else {
            canvas.drawRect(cx - 8f, cy - 7f, cx + 8f, cy - 4f, fill)
            canvas.drawRect(cx - 8f, cy - 1.5f, cx + 8f, cy + 1.5f, fill)
            canvas.drawRect(cx - 8f, cy + 4f, cx + 8f, cy + 7f, fill)
        }
    }

    private companion object {
        const val W = 1000f
        const val H = 700f
    }
}
