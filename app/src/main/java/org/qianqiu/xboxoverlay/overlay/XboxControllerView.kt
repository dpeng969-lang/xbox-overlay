package org.qianqiu.xboxoverlay.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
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
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val bodyPath = Path()
    private val path = Path()
    private val rect = RectF()

    private val accent = 0xFFEB4691.toInt()
    private val bodyTop = 0xFAFFFFFF.toInt()
    private val bodyBottom = 0xD9FFEAF3.toInt()
    private val bodyEdge = 0x66EB4691.toInt()
    private val graphite = 0xFF33373F.toInt()
    private val graphiteEdge = 0xFF565C68.toInt()
    private val labelColor = 0xFF6E6E7A.toInt()

    init {
        stroke.strokeWidth = 4f
    }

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

        drawTriggers(canvas)
        drawBumpers(canvas)
        drawBody(canvas)
        drawStick(canvas, 272f, 300f, state.lx, state.ly, state.isPressed(XboxButton.L3))
        drawStick(canvas, 728f, 442f, state.rx, state.ry, state.isPressed(XboxButton.R3))
        drawDpad(canvas, 272f, 470f)
        drawFace(canvas, 728f, 208f, XboxButton.Y, "Y")
        drawFace(canvas, 676f, 260f, XboxButton.X, "X")
        drawFace(canvas, 780f, 260f, XboxButton.B, "B")
        drawFace(canvas, 728f, 312f, XboxButton.A, "A")
        drawGuide(canvas)
        drawSmall(canvas, 456f, 306f, XboxButton.VIEW, 0)
        drawSmall(canvas, 544f, 306f, XboxButton.MENU, 1)
        drawShare(canvas)

        text.color = labelColor
        text.textSize = 20f
        text.typeface = Typeface.DEFAULT
        canvas.drawText(state.deviceName.ifEmpty { "未连接手柄" }, W / 2f, 692f, text)

        fill.color = if (state.connected) 0xFF3FB96B.toInt() else 0xFFA9A9B4.toInt()
        canvas.drawCircle(372f, 685f, 6f, fill)

        canvas.restore()
    }

    private fun drawBody(canvas: Canvas) {
        bodyPath.reset()
        bodyPath.moveTo(500f, 146f)
        bodyPath.cubicTo(430f, 146f, 365f, 152f, 315f, 168f)
        bodyPath.cubicTo(255f, 188f, 205f, 222f, 175f, 268f)
        bodyPath.cubicTo(135f, 330f, 108f, 405f, 104f, 468f)
        bodyPath.cubicTo(100f, 530f, 114f, 590f, 150f, 626f)
        bodyPath.cubicTo(184f, 660f, 236f, 658f, 264f, 624f)
        bodyPath.cubicTo(288f, 594f, 290f, 548f, 300f, 506f)
        bodyPath.cubicTo(312f, 448f, 360f, 412f, 430f, 404f)
        bodyPath.cubicTo(458f, 401f, 480f, 400f, 500f, 400f)
        bodyPath.cubicTo(520f, 400f, 542f, 401f, 570f, 404f)
        bodyPath.cubicTo(640f, 412f, 688f, 448f, 700f, 506f)
        bodyPath.cubicTo(710f, 548f, 712f, 594f, 736f, 624f)
        bodyPath.cubicTo(764f, 658f, 816f, 660f, 850f, 626f)
        bodyPath.cubicTo(886f, 590f, 900f, 530f, 896f, 468f)
        bodyPath.cubicTo(892f, 405f, 865f, 330f, 825f, 268f)
        bodyPath.cubicTo(795f, 222f, 745f, 188f, 685f, 168f)
        bodyPath.cubicTo(635f, 152f, 570f, 146f, 500f, 146f)
        bodyPath.close()

        fill.shader = LinearGradient(0f, 146f, 0f, 660f, bodyTop, bodyBottom, Shader.TileMode.CLAMP)
        canvas.drawPath(bodyPath, fill)
        fill.shader = null
        stroke.color = bodyEdge
        stroke.strokeWidth = 5f
        canvas.drawPath(bodyPath, stroke)
    }

    private fun drawTriggers(canvas: Canvas) {
        drawTrigger(canvas, 152f, 66f, 292f, 124f, state.lt, "LT")
        drawTrigger(canvas, 708f, 66f, 848f, 124f, state.rt, "RT")
    }

    private fun drawTrigger(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, level: Float, label: String) {
        rect.set(l, t, r, b)
        fill.color = 0xCCFFFFFF.toInt()
        canvas.drawRoundRect(rect, 20f, 20f, fill)
        val v = level.coerceIn(0f, 1f)
        if (v > 0.01f) {
            canvas.save()
            canvas.clipRect(l, b - (b - t) * v, r, b)
            fill.color = accent
            canvas.drawRoundRect(rect, 20f, 20f, fill)
            canvas.restore()
        }
        stroke.color = 0x88EB4691.toInt()
        stroke.strokeWidth = 3f
        canvas.drawRoundRect(rect, 20f, 20f, stroke)
        text.color = 0xFF33373F.toInt()
        text.textSize = 18f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("$label ${(v * 100).toInt()}%", rect.centerX(), rect.centerY() + 6f, text)
    }

    private fun drawBumpers(canvas: Canvas) {
        drawBumper(canvas, 180f, 118f, 352f, 166f, "LB", state.isPressed(XboxButton.LB))
        drawBumper(canvas, 648f, 118f, 820f, 166f, "RB", state.isPressed(XboxButton.RB))
    }

    private fun drawBumper(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, label: String, pressed: Boolean) {
        rect.set(l, t, r, b)
        fill.color = if (pressed) accent else 0xD9FFFFFF.toInt()
        canvas.drawRoundRect(rect, 22f, 22f, fill)
        stroke.color = if (pressed) accent else 0x88EB4691.toInt()
        stroke.strokeWidth = 3f
        canvas.drawRoundRect(rect, 22f, 22f, stroke)
        text.color = if (pressed) Color.WHITE else 0xFF33373F.toInt()
        text.textSize = 22f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, rect.centerX(), rect.centerY() + 8f, text)
    }

    private fun drawStick(canvas: Canvas, cx: Float, cy: Float, x: Float, y: Float, pressed: Boolean) {
        fill.color = 0x22EB4691
        canvas.drawCircle(cx, cy, 62f, fill)
        stroke.color = 0x55EB4691
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx, cy, 62f, stroke)

        val dx = x.coerceIn(-1f, 1f) * 16f
        val dy = y.coerceIn(-1f, 1f) * 16f

        fill.color = graphite
        canvas.drawCircle(cx + dx, cy + dy, 40f, fill)
        stroke.color = if (pressed) accent else graphiteEdge
        stroke.strokeWidth = if (pressed) 5f else 3f
        canvas.drawCircle(cx + dx, cy + dy, 40f, stroke)

        stroke.color = 0xFF23262C.toInt()
        stroke.strokeWidth = 2.5f
        canvas.drawCircle(cx + dx, cy + dy, 26f, stroke)

        fill.color = 0xFF7B8492.toInt()
        canvas.drawCircle(cx + dx, cy + dy, 5f, fill)
    }

    private fun drawDpad(canvas: Canvas, cx: Float, cy: Float) {
        fill.color = 0x22EB4691
        canvas.drawCircle(cx, cy, 52f, fill)
        stroke.color = 0x55EB4691
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx, cy, 52f, stroke)

        path.reset()
        path.addRoundRect(RectF(cx - 40f, cy - 15f, cx + 40f, cy + 15f), 7f, 7f, Path.Direction.CW)
        path.addRoundRect(RectF(cx - 15f, cy - 40f, cx + 15f, cy + 40f), 7f, 7f, Path.Direction.CW)
        fill.color = graphite
        canvas.drawPath(path, fill)

        fill.color = accent
        if (state.isPressed(XboxButton.DPAD_UP)) canvas.drawRoundRect(RectF(cx - 15f, cy - 40f, cx + 15f, cy - 4f), 7f, 7f, fill)
        if (state.isPressed(XboxButton.DPAD_DOWN)) canvas.drawRoundRect(RectF(cx - 15f, cy + 4f, cx + 15f, cy + 40f), 7f, 7f, fill)
        if (state.isPressed(XboxButton.DPAD_LEFT)) canvas.drawRoundRect(RectF(cx - 40f, cy - 15f, cx - 4f, cy + 15f), 7f, 7f, fill)
        if (state.isPressed(XboxButton.DPAD_RIGHT)) canvas.drawRoundRect(RectF(cx + 4f, cy - 15f, cx + 40f, cy + 15f), 7f, 7f, fill)
    }

    private fun drawFace(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, label: String) {
        val color = when (button) {
            XboxButton.A -> 0xFF3FAE5A.toInt()
            XboxButton.B -> 0xFFE04E52.toInt()
            XboxButton.X -> 0xFF3F8FE0.toInt()
            XboxButton.Y -> 0xFFD9A21B.toInt()
            else -> accent
        }
        val pressed = state.isPressed(button)

        fill.color = if (pressed) color else 0xF2FFFFFF.toInt()
        canvas.drawCircle(cx, cy, 22f, fill)
        stroke.color = if (pressed) Color.WHITE else 0x88EB4691.toInt()
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx, cy, 22f, stroke)

        text.color = if (pressed) Color.WHITE else color
        text.textSize = 24f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, cx, cy + 8f, text)
    }

    private fun drawGuide(canvas: Canvas) {
        fill.color = 0xF2FFFFFF.toInt()
        canvas.drawCircle(500f, 232f, 22f, fill)
        stroke.color = 0x88EB4691.toInt()
        stroke.strokeWidth = 3f
        canvas.drawCircle(500f, 232f, 22f, stroke)

        stroke.color = accent
        stroke.strokeWidth = 4.5f
        stroke.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(491f, 223f, 509f, 241f, stroke)
        canvas.drawLine(509f, 223f, 491f, 241f, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
    }

    private fun drawSmall(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, icon: Int) {
        val pressed = state.isPressed(button)
        fill.color = if (pressed) accent else 0xF2FFFFFF.toInt()
        canvas.drawCircle(cx, cy, 13f, fill)
        stroke.color = 0x66EB4691
        stroke.strokeWidth = 2f
        canvas.drawCircle(cx, cy, 13f, stroke)

        fill.color = if (pressed) Color.WHITE else 0xFF4A4A55.toInt()
        if (icon == 0) {
            canvas.drawRect(cx - 6f, cy - 4f, cx - 1f, cy + 2f, fill)
            canvas.drawRect(cx + 1f, cy - 2f, cx + 6f, cy + 4f, fill)
        } else {
            canvas.drawRect(cx - 6f, cy - 5f, cx + 6f, cy - 2.5f, fill)
            canvas.drawRect(cx - 6f, cy - 1f, cx + 6f, cy + 1.5f, fill)
            canvas.drawRect(cx - 6f, cy + 3.5f, cx + 6f, cy + 6f, fill)
        }
    }

    private fun drawShare(canvas: Canvas) {
        rect.set(488f, 330f, 512f, 340f)
        fill.color = 0xD9FFFFFF.toInt()
        canvas.drawRoundRect(rect, 5f, 5f, fill)
        stroke.color = 0x66EB4691
        stroke.strokeWidth = 2f
        canvas.drawRoundRect(rect, 5f, 5f, stroke)
    }

    private companion object {
        const val W = 1000f
        const val H = 720f
    }
}
