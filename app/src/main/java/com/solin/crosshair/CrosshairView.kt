package com.solin.crosshair

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

class CrosshairView(c: Context) : View(c) {
    var color = 0xFFFF0000.toInt()
    var alphaPct = 100
    var gap = 6f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 4f }

    override fun onDraw(canvas: Canvas) {
        p.color = color
        p.alpha = alphaPct * 255 / 100
        val cx = width / 2f; val cy = height / 2f
        val r = minOf(cx, cy)
        canvas.drawLine(cx - r, cy, cx - gap, cy, p)
        canvas.drawLine(cx + gap, cy, cx + r, cy, p)
        canvas.drawLine(cx, cy - r, cx, cy - gap, p)
        canvas.drawLine(cx, cy + gap, cx, cy + r, p)
        canvas.drawCircle(cx, cy, 3f, p)
    }
}
