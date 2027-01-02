package org.qianqiu.xboxoverlay.overlay

import android.graphics.Matrix
import android.graphics.Path

object HwPadModel {

    const val VIEW_W = 441f
    const val VIEW_H = 403f

    private const val P_OUTLINE = "M220.5 92.0001C200.5 92.0001 154 92.0001 128 92.0001C95.5 92.0001 66.5 109.5 55 137.5C43.5 165.5 4 271.1 4 317.5C4 363.9 17.5 378.5 49.5 378.5C81.5 378.5 105 294.5 150 294.5C195 294.5 220.5 294.5 220.5 294.5C220.5 294.5 245.5 294.5 290.5 294.5C335.5 294.5 359 378.5 391 378.5C423 378.5 436.5 363.9 436.5 317.5C436.5 271.1 397 165.5 385.5 137.5C374 109.5 345 92.0001 312.5 92.0001C286.5 92.0001 240 92.0001 220.5 92.0001Z"

    private const val P_D_UP = "M177.669 222.335C180.793 219.21 180.816 213.997 176.868 212.014C176.327 211.743 175.776 211.491 175.215 211.258C172.182 210.002 168.931 209.355 165.648 209.355C162.365 209.355 159.114 210.002 156.081 211.258C155.521 211.491 154.969 211.743 154.429 212.014C150.48 213.997 150.503 219.21 153.627 222.335L159.991 228.698C163.116 231.823 168.181 231.823 171.305 228.698L177.669 222.335Z"

    private const val P_B_TOP = "M340.669 144.335C343.793 141.21 343.816 135.997 339.868 134.014C339.327 133.743 338.776 133.491 338.215 133.258C335.182 132.002 331.931 131.355 328.648 131.355C325.365 131.355 322.114 132.002 319.081 133.258C318.521 133.491 317.969 133.743 317.429 134.014C313.48 135.997 313.503 141.21 316.627 144.335L322.991 150.698C326.116 153.823 331.181 153.823 334.305 150.698L340.669 144.335Z"

    private const val P_L2 = "M152.5 37C152.5 41.1421 149.142 44.5 145 44.5H132C127.858 44.5 124.5 41.1421 124.5 37V16.5C124.5 8.76801 130.768 2.5 138.5 2.5C146.232 2.5 152.5 8.76801 152.5 16.5V37Z"

    private const val P_R2 = "M317.5 37C317.5 41.1421 314.142 44.5 310 44.5H297C292.858 44.5 289.5 41.1421 289.5 37V16.5C289.5 8.76801 295.768 2.5 303.5 2.5C311.232 2.5 317.5 8.76801 317.5 16.5V37Z"

    val outline: Path by lazy { parse(P_OUTLINE) }
    val dpadUp: Path by lazy { parse(P_D_UP) }
    val dpadRight: Path by lazy { rotated(dpadUp, 166f, 238f, 90f) }
    val dpadDown: Path by lazy { rotated(dpadUp, 166f, 238f, 180f) }
    val dpadLeft: Path by lazy { rotated(dpadUp, 166f, 238f, 270f) }
    val faceTop: Path by lazy { parse(P_B_TOP) }
    val faceRight: Path by lazy { rotated(faceTop, 329f, 160f, 90f) }
    val faceBottom: Path by lazy { rotated(faceTop, 329f, 160f, 180f) }
    val faceLeft: Path by lazy { rotated(faceTop, 329f, 160f, 270f) }
    val l2: Path by lazy { parse(P_L2) }
    val r2: Path by lazy { parse(P_R2) }

    private fun rotated(src: Path, cx: Float, cy: Float, deg: Float): Path {
        val p = Path()
        val m = Matrix()
        m.setRotate(deg, cx, cy)
        src.transform(m, p)
        return p
    }

    private fun parse(d: String): Path {
        val p = Path()
        var i = 0
        val n = d.length
        var cmd = ' '
        var cx = 0f
        var cy = 0f

        fun skip() {
            while (i < n && (d[i] == ' ' || d[i] == ',' || d[i] == '\n' || d[i] == '\r' || d[i] == '\t')) i++
        }

        fun num(): Float {
            skip()
            val s = i
            if (i < n && (d[i] == '-' || d[i] == '+')) i++
            while (i < n && (d[i].isDigit() || d[i] == '.')) i++
            return d.substring(s, i).toFloat()
        }

        skip()
        while (i < n) {
            skip()
            if (i >= n) break
            if (d[i].isLetter()) {
                cmd = d[i]
                i++
            }
            when (cmd) {
                'M' -> { cx = num(); cy = num(); p.moveTo(cx, cy); cmd = 'L' }
                'm' -> { cx += num(); cy += num(); p.moveTo(cx, cy); cmd = 'l' }
                'L' -> { cx = num(); cy = num(); p.lineTo(cx, cy) }
                'l' -> { cx += num(); cy += num(); p.lineTo(cx, cy) }
                'H' -> { cx = num(); p.lineTo(cx, cy) }
                'h' -> { cx += num(); p.lineTo(cx, cy) }
                'V' -> { cy = num(); p.lineTo(cx, cy) }
                'v' -> { cy += num(); p.lineTo(cx, cy) }
                'C' -> {
                    val x1 = num(); val y1 = num()
                    val x2 = num(); val y2 = num()
                    val x3 = num(); val y3 = num()
                    p.cubicTo(x1, y1, x2, y2, x3, y3)
                    cx = x3; cy = y3
                }
                'c' -> {
                    val x1 = cx + num(); val y1 = cy + num()
                    val x2 = cx + num(); val y2 = cy + num()
                    val x3 = cx + num(); val y3 = cy + num()
                    p.cubicTo(x1, y1, x2, y2, x3, y3)
                    cx = x3; cy = y3
                }
                'Z', 'z' -> p.close()
                else -> num()
            }
        }
        return p
    }
}
