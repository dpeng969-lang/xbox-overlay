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
    private val bodyTop = 0xFF2C2F36.toInt()
    private val bodyBottom = 0xFF16181C.toInt()
    private val bodyEdge = 0xFF4C525D.toInt()
    private val recess = 0xFF101215.toInt()
    private val keyEdge = 0xFF4A505B.toInt()
    private val labelColor = 0xFFB8BFCC.toInt()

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
        drawStick(canvas, 286f, 306f, state.lx, state.ly, state.isPressed(XboxButton.L3))
        drawStick(canvas, 714f, 446f, state.rx, state.ry, state.isPressed(XboxButton.R3))
        drawDpad(canvas, 286f, 470f)
        drawFace(canvas, 716f, 214f, XboxButton.Y, "Y")
        drawFace(canvas, 662f, 268f, XboxButton.X, "X")
        drawFace(canvas, 770f, 268f, XboxButton.B, "B")
        drawFace(canvas, 716f, 322f, XboxButton.A, "A")
        drawGuide(canvas)
        drawSmall(canvas, 456f, 314f, XboxButton.VIEW, 0)
        drawSmall(canvas, 544f, 314f, XboxButton.MENU, 1)
        drawShare(canvas)

        text.color = labelColor
        text.textSize = 20f
        text.typeface = Typeface.DEFAULT
        canvas.drawText(state.deviceName.ifEmpty { "未连接手柄" }, W / 2f, 684f, text)

        fill.color = if (state.connected) 0xFF5BC47A.toInt() else 0xFF5A606B.toInt()
        canvas.drawCircle(358f, 677f, 6f, fill)

        canvas.restore()
    }

    private fun drawBody(canvas: Canvas) {
        bodyPath.reset()
        bodyPath.moveTo(500f, 132f)
        bodyPath.cubicTo(430f, 132f, 360f, 138f, 306f, 154f)
        bodyPath.cubicTo(250f, 170f, 196f, 200f, 164f, 248f)
        bodyPath.cubicTo(124f, 306f, 96f, 380f, 92f, 446f)
        bodyPath.cubicTo(88f, 510f, 104f, 574f, 142f, 612f)
        bodyPath.cubicTo(176f, 646f, 226f, 644f, 252f, 610f)
        bodyPath.cubicTo(274f, 580f, 276f, 530f, 288f, 486f)
        bodyPath.cubicTo(306f, 420f, 366f, 388f, 442f, 382f)
        bodyPath.cubicTo(466f, 380f, 484f, 380f, 500f, 380f)
        bodyPath.cubicTo(516f, 380f, 534f, 380f, 558f, 382f)
        bodyPath.cubicTo(634f, 388f, 694f, 420f, 712f, 486f)
        bodyPath.cubicTo(724f, 530f, 726f, 580f, 748f, 610f)
        bodyPath.cubicTo(774f, 644f, 824f, 646f, 858f, 612f)
        bodyPath.cubicTo(896f, 574f, 912f, 510f, 908f, 446f)
        bodyPath.cubicTo(904f, 380f, 876f, 306f, 836f, 248f)
        bodyPath.cubicTo(804f, 200f, 750f, 170f, 694f, 154f)
        bodyPath.cubicTo(640f, 138f, 570f, 132f, 500f, 132f)
        bodyPath.close()

        fill.shader = LinearGradient(0f, 132f, 0f, 650f, bodyTop, bodyBottom, Shader.TileMode.CLAMP)
        canvas.drawPath(bodyPath, fill)
        fill.shader = null
        stroke.color = bodyEdge
        stroke.strokeWidth = 5f
        canvas.drawPath(bodyPath, stroke)
    }

    private fun drawTriggers(canvas: Canvas) {
        drawTrigger(canvas, 150f, 40f, 298f, 104f, state.lt, "LT")
        drawTrigger(canvas, 702f, 40f, 850f, 104f, state.rt, "RT")
    }

    private fun drawTrigger(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, level: Float, label: String) {
        rect.set(l, t, r, b)
        fill.color = 0xFF23262C.toInt()
        canvas.drawRoundRect(rect, 22f, 22f, fill)
        val v = level.coerceIn(0f, 1f)
        if (v > 0.01f) {
            canvas.save()
            canvas.clipRect(l, b - (b - t) * v, r, b)
            fill.color = accent
            canvas.drawRoundRect(rect, 22f, 22f, fill)
            canvas.restore()
        }
        stroke.color = if (v > 0.01f) accent else keyEdge
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 22f, 22f, stroke)
        text.color = Color.WHITE
        text.textSize = 20f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("$label ${(v * 100).toInt()}%", rect.centerX(), rect.centerY() + 7f, text)
    }

    private fun drawBumpers(canvas: Canvas) {
        drawBumper(canvas, 176f, 92f, 356f, 144f, "LB", state.isPressed(XboxButton.LB))
        drawBumper(canvas, 644f, 92f, 824f, 144f, "RB", state.isPressed(XboxButton.RB))
    }

    private fun drawBumper(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, label: String, pressed: Boolean) {
        rect.set(l, t, r, b)
        fill.color = if (pressed) accent else 0xFF33373F.toInt()
        canvas.drawRoundRect(rect, 24f, 24f, fill)
        stroke.color = if (pressed) accent else bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 24f, 24f, stroke)
        text.color = if (pressed) Color.WHITE else labelColor
        text.textSize = 24f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, rect.centerX(), rect.centerY() + 8f, text)
    }

    private fun drawStick(canvas: Canvas, cx: Float, cy: Float, x: Float, y: Float, pressed: Boolean) {
        fill.color = recess
        canvas.drawCircle(cx, cy, 74f, fill)
        stroke.color = bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawCircle(cx, cy, 74f, stroke)

        val dx = x.coerceIn(-1f, 1f) * 18f
        val dy = y.coerceIn(-1f, 1f) * 18f

        fill.color = 0xFF30343B.toInt()
        canvas.drawCircle(cx + dx, cy + dy, 46f, fill)
        stroke.color = if (pressed) accent else keyEdge
        stroke.strokeWidth = 4f
        canvas.drawCircle(cx + dx, cy + dy, 46f, stroke)

        stroke.color = 0xFF1E2126.toInt()
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx + dx, cy + dy, 30f, stroke)

        fill.color = 0xFF454B55.toInt()
        canvas.drawCircle(cx + dx, cy + dy, 6f, fill)
    }

    private fun drawDpad(canvas: Canvas, cx: Float, cy: Float) {
        fill.color = recess
        canvas.drawCircle(cx, cy, 56f, fill)
        stroke.color = bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawCircle(cx, cy, 56f, stroke)

        path.reset()
        path.addRoundRect(RectF(cx - 44f, cy - 16f, cx + 44f, cy + 16f), 8f, 8f, Path.Direction.CW)
        path.addRoundRect(RectF(cx - 16f, cy - 44f, cx + 16f, cy + 44f), 8f, 8f, Path.Direction.CW)
        fill.color = 0xFF30343B.toInt()
        canvas.drawPath(path, fill)

        fill.color = accent
        if (state.isPressed(XboxButton.DPAD_UP)) canvas.drawRoundRect(RectF(cx - 16f, cy - 44f, cx + 16f, cy - 4f), 8f, 8f, fill)
        if (state.isPressed(XboxButton.DPAD_DOWN)) canvas.drawRoundRect(RectF(cx - 16f, cy + 4f, cx + 16f, cy + 44f), 8f, 8f, fill)
        if (state.isPressed(XboxButton.DPAD_LEFT)) canvas.drawRoundRect(RectF(cx - 44f, cy - 16f, cx - 4f, cy + 16f), 8f, 8f, fill)
        if (state.isPressed(XboxButton.DPAD_RIGHT)) canvas.drawRoundRect(RectF(cx + 4f, cy - 16f, cx + 44f, cy + 16f), 8f, 8f, fill)
    }

    private fun drawFace(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, label: String) {
        val color = when (button) {
            XboxButton.A -> 0xFF66B85B.toInt()
            XboxButton.B -> 0xFFE04E52.toInt()
            XboxButton.X -> 0xFF3F8FE0.toInt()
            XboxButton.Y -> 0xFFE8B93E.toInt()
            else -> accent
        }
        val pressed = state.isPressed(button)

        fill.color = if (pressed) color else 0xFF262930.toInt()
        canvas.drawCircle(cx, cy, 24f, fill)
        stroke.color = if (pressed) Color.WHITE else 0xFF474C56.toInt()
        stroke.strokeWidth = if (pressed) 3.5f else 3f
        canvas.drawCircle(cx, cy, 24f, stroke)

        text.color = if (pressed) Color.WHITE else color
        text.textSize = 26f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, cx, cy + 9f, text)
    }

    private fun drawGuide(canvas: Canvas) {
        fill.color = 0xFF1C1E23.toInt()
        canvas.drawCircle(500f, 236f, 24f, fill)
        stroke.color = 0xFF575D67.toInt()
        stroke.strokeWidth = 3f
        canvas.drawCircle(500f, 236f, 24f, stroke)

        stroke.color = Color.WHITE
        stroke.strokeWidth = 4.5f
        stroke.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(490f, 226f, 510f, 246f, stroke)
        canvas.drawLine(510f, 226f, 490f, 246f, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
    }

    private fun drawSmall(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, icon: Int) {
        val pressed = state.isPressed(button)
        fill.color = if (pressed) accent else 0xFF262930.toInt()
        canvas.drawCircle(cx, cy, 14f, fill)
        stroke.color = 0xFF474C56.toInt()
        stroke.strokeWidth = 2f
        canvas.drawCircle(cx, cy, 14f, stroke)

        fill.color = if (pressed) Color.WHITE else 0xFFB8BFCC.toInt()
        if (icon == 0) {
            canvas.drawRect(cx - 7f, cy - 4f, cx - 1f, cy + 2f, fill)
            canvas.drawRect(cx + 1f, cy - 2f, cx + 7f, cy + 4f, fill)
        } else {
            canvas.drawRect(cx - 6f, cy - 5f, cx + 6f, cy - 2.5f, fill)
            canvas.drawRect(cx - 6f, cy - 1f, cx + 6f, cy + 1.5f, fill)
            canvas.drawRect(cx - 6f, cy + 3.5f, cx + 6f, cy + 6f, fill)
        }
    }

    private fun drawShare(canvas: Canvas) {
        rect.set(487f, 346f, 513f, 356f)
        fill.color = 0xFF262930.toInt()
        canvas.drawRoundRect(rect, 5f, 5f, fill)
        stroke.color = 0xFF474C56.toInt()
        stroke.strokeWidth = 2f
        canvas.drawRoundRect(rect, 5f, 5f, stroke)
    }

    private companion object {
        const val W = 1000f
        const val H = 700f
    }
}
