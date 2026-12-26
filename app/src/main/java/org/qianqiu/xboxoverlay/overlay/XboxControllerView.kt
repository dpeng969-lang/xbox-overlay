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
import java.util.Locale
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
    private val bodyTop = 0xFF2E3138.toInt()
    private val bodyBottom = 0xFF1B1D21.toInt()
    private val bodyEdge = 0xFF474C56.toInt()
    private val recess = 0xFF14161A.toInt()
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
        drawStick(canvas, 292f, 312f, state.lx, state.ly, state.isPressed(XboxButton.L3), "L")
        drawStick(canvas, 708f, 452f, state.rx, state.ry, state.isPressed(XboxButton.R3), "R")
        drawDpad(canvas, 292f, 462f)
        drawFace(canvas, 710f, 208f, XboxButton.Y, "Y")
        drawFace(canvas, 646f, 268f, XboxButton.X, "X")
        drawFace(canvas, 774f, 268f, XboxButton.B, "B")
        drawFace(canvas, 710f, 328f, XboxButton.A, "A")
        drawGuide(canvas)
        drawSmall(canvas, 452f, 302f, XboxButton.VIEW, 0)
        drawSmall(canvas, 548f, 302f, XboxButton.MENU, 1)
        drawShare(canvas)

        text.color = labelColor
        text.textSize = 22f
        text.typeface = Typeface.DEFAULT
        canvas.drawText(state.deviceName.ifEmpty { "未连接手柄" }, W / 2f, 700f, text)

        fill.color = if (state.connected) 0xFF5BC47A.toInt() else 0xFF5A606B.toInt()
        canvas.drawCircle(360f, 692f, 7f, fill)

        canvas.restore()
    }

    private fun drawBody(canvas: Canvas) {
        bodyPath.reset()
        bodyPath.moveTo(500f, 120f)
        bodyPath.cubicTo(430f, 118f, 362f, 124f, 310f, 142f)
        bodyPath.cubicTo(256f, 160f, 202f, 192f, 168f, 240f)
        bodyPath.cubicTo(122f, 300f, 88f, 380f, 82f, 452f)
        bodyPath.cubicTo(76f, 522f, 96f, 592f, 138f, 626f)
        bodyPath.cubicTo(176f, 656f, 228f, 644f, 252f, 600f)
        bodyPath.cubicTo(272f, 562f, 272f, 500f, 292f, 462f)
        bodyPath.cubicTo(318f, 414f, 370f, 392f, 430f, 386f)
        bodyPath.cubicTo(455f, 383f, 478f, 382f, 500f, 382f)
        bodyPath.cubicTo(522f, 382f, 545f, 383f, 570f, 386f)
        bodyPath.cubicTo(630f, 392f, 682f, 414f, 708f, 462f)
        bodyPath.cubicTo(728f, 500f, 728f, 562f, 748f, 600f)
        bodyPath.cubicTo(772f, 644f, 824f, 656f, 862f, 626f)
        bodyPath.cubicTo(904f, 592f, 924f, 522f, 918f, 452f)
        bodyPath.cubicTo(912f, 380f, 878f, 300f, 832f, 240f)
        bodyPath.cubicTo(798f, 192f, 744f, 160f, 690f, 142f)
        bodyPath.cubicTo(638f, 124f, 570f, 118f, 500f, 120f)
        bodyPath.close()

        fill.shader = LinearGradient(0f, 120f, 0f, 660f, bodyTop, bodyBottom, Shader.TileMode.CLAMP)
        canvas.drawPath(bodyPath, fill)
        fill.shader = null
        stroke.color = bodyEdge
        stroke.strokeWidth = 5f
        canvas.drawPath(bodyPath, stroke)
    }

    private fun drawTriggers(canvas: Canvas) {
        drawTrigger(canvas, 152f, 44f, 306f, 116f, state.lt, "LT")
        drawTrigger(canvas, 694f, 44f, 848f, 116f, state.rt, "RT")
    }

    private fun drawTrigger(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, level: Float, label: String) {
        rect.set(l, t, r, b)
        fill.color = 0xFF26292F.toInt()
        canvas.drawRoundRect(rect, 24f, 24f, fill)
        val v = level.coerceIn(0f, 1f)
        if (v > 0.01f) {
            canvas.save()
            canvas.clipRect(l, b - (b - t) * v, r, b)
            fill.color = accent
            canvas.drawRoundRect(rect, 24f, 24f, fill)
            canvas.restore()
        }
        stroke.color = if (v > 0.01f) accent else keyEdge
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 24f, 24f, stroke)
        text.color = Color.WHITE
        text.textSize = 22f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText("$label ${(v * 100).toInt()}%", rect.centerX(), rect.centerY() + 8f, text)
    }

    private fun drawBumpers(canvas: Canvas) {
        drawBumper(canvas, 186f, 96f, 366f, 158f, "LB", state.isPressed(XboxButton.LB))
        drawBumper(canvas, 634f, 96f, 814f, 158f, "RB", state.isPressed(XboxButton.RB))
    }

    private fun drawBumper(canvas: Canvas, l: Float, t: Float, r: Float, b: Float, label: String, pressed: Boolean) {
        rect.set(l, t, r, b)
        fill.color = if (pressed) accent else 0xFF3A3E46.toInt()
        canvas.drawRoundRect(rect, 26f, 26f, fill)
        stroke.color = if (pressed) accent else bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawRoundRect(rect, 26f, 26f, stroke)
        text.color = if (pressed) Color.WHITE else labelColor
        text.textSize = 26f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, rect.centerX(), rect.centerY() + 9f, text)
    }

    private fun drawStick(canvas: Canvas, cx: Float, cy: Float, x: Float, y: Float, pressed: Boolean, label: String) {
        fill.color = recess
        canvas.drawCircle(cx, cy, 92f, fill)
        stroke.color = bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawCircle(cx, cy, 92f, stroke)

        val dx = x.coerceIn(-1f, 1f) * 22f
        val dy = y.coerceIn(-1f, 1f) * 22f

        fill.color = 0xFF34383F.toInt()
        canvas.drawCircle(cx + dx, cy + dy, 62f, fill)
        stroke.color = if (pressed) accent else keyEdge
        stroke.strokeWidth = 5f
        canvas.drawCircle(cx + dx, cy + dy, 62f, stroke)

        stroke.color = 0xFF23262B.toInt()
        stroke.strokeWidth = 3f
        canvas.drawCircle(cx + dx, cy + dy, 42f, stroke)

        fill.color = 0xFF4A505A.toInt()
        canvas.drawCircle(cx + dx, cy + dy, 8f, fill)

        text.color = labelColor
        text.textSize = 18f
        text.typeface = Typeface.DEFAULT
        canvas.drawText(
            String.format(Locale.US, "%s %+.2f,%+.2f", label, x, y),
            cx, cy + 126f, text
        )
    }

    private fun drawDpad(canvas: Canvas, cx: Float, cy: Float) {
        fill.color = recess
        canvas.drawCircle(cx, cy, 66f, fill)
        stroke.color = bodyEdge
        stroke.strokeWidth = 4f
        canvas.drawCircle(cx, cy, 66f, stroke)

        path.reset()
        path.addRoundRect(RectF(cx - 52f, cy - 19f, cx + 52f, cy + 19f), 10f, 10f, Path.Direction.CW)
        path.addRoundRect(RectF(cx - 19f, cy - 52f, cx + 19f, cy + 52f), 10f, 10f, Path.Direction.CW)
        fill.color = 0xFF363A42.toInt()
        canvas.drawPath(path, fill)

        fill.color = accent
        if (state.isPressed(XboxButton.DPAD_UP)) canvas.drawRoundRect(RectF(cx - 19f, cy - 52f, cx + 19f, cy - 6f), 10f, 10f, fill)
        if (state.isPressed(XboxButton.DPAD_DOWN)) canvas.drawRoundRect(RectF(cx - 19f, cy + 6f, cx + 19f, cy + 52f), 10f, 10f, fill)
        if (state.isPressed(XboxButton.DPAD_LEFT)) canvas.drawRoundRect(RectF(cx - 52f, cy - 19f, cx - 6f, cy + 19f), 10f, 10f, fill)
        if (state.isPressed(XboxButton.DPAD_RIGHT)) canvas.drawRoundRect(RectF(cx + 6f, cy - 19f, cx + 52f, cy + 19f), 10f, 10f, fill)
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

        fill.color = if (pressed) color else 0xFF2A2D33.toInt()
        canvas.drawCircle(cx, cy, 29f, fill)
        stroke.color = if (pressed) Color.WHITE else 0xFF474C56.toInt()
        stroke.strokeWidth = if (pressed) 4f else 3f
        canvas.drawCircle(cx, cy, 29f, stroke)

        text.color = if (pressed) Color.WHITE else color
        text.textSize = 30f
        text.typeface = Typeface.DEFAULT_BOLD
        canvas.drawText(label, cx, cy + 11f, text)
    }

    private fun drawGuide(canvas: Canvas) {
        fill.color = 0xFF1F2126.toInt()
        canvas.drawCircle(500f, 216f, 27f, fill)
        stroke.color = 0xFF5A6069.toInt()
        stroke.strokeWidth = 3f
        canvas.drawCircle(500f, 216f, 27f, stroke)

        stroke.color = Color.WHITE
        stroke.strokeWidth = 5f
        stroke.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(489f, 205f, 511f, 227f, stroke)
        canvas.drawLine(511f, 205f, 489f, 227f, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
    }

    private fun drawSmall(canvas: Canvas, cx: Float, cy: Float, button: XboxButton, icon: Int) {
        val pressed = state.isPressed(button)
        fill.color = if (pressed) accent else 0xFF2A2D33.toInt()
        canvas.drawCircle(cx, cy, 16f, fill)
        stroke.color = 0xFF474C56.toInt()
        stroke.strokeWidth = 2f
        canvas.drawCircle(cx, cy, 16f, stroke)

        fill.color = if (pressed) Color.WHITE else 0xFFB8BFCC.toInt()
        if (icon == 0) {
            canvas.drawRect(cx - 8f, cy - 5f, cx - 1f, cy + 2f, fill)
            canvas.drawRect(cx + 1f, cy - 2f, cx + 8f, cy + 5f, fill)
        } else {
            canvas.drawRect(cx - 7f, cy - 6f, cx + 7f, cy - 3f, fill)
            canvas.drawRect(cx - 7f, cy - 1f, cx + 7f, cy + 2f, fill)
            canvas.drawRect(cx - 7f, cy + 4f, cx + 7f, cy + 7f, fill)
        }
    }

    private fun drawShare(canvas: Canvas) {
        rect.set(486f, 334f, 514f, 346f)
        fill.color = 0xFF2A2D33.toInt()
        canvas.drawRoundRect(rect, 6f, 6f, fill)
        stroke.color = 0xFF474C56.toInt()
        stroke.strokeWidth = 2f
        canvas.drawRoundRect(rect, 6f, 6f, stroke)
    }

    private companion object {
        const val W = 1000f
        const val H = 720f
    }
}
