package com.solin.crosshair

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import java.io.File

class CrosshairView(c: Context) : View(c) {
    private val file = File(c.filesDir, "crosshair.png")
    private var stamp = 0L
    private var bmp: Bitmap? = null
    var color = 0xFFFF0000.toInt()
    var alphaPct = 100
    var gap = 6f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { strokeWidth = 4f }

    private fun sync() {
        val t = if (file.exists()) file.lastModified() else 0L
        if (t != stamp) {
            stamp = t
            bmp = if (t == 0L) null else try { BitmapFactory.decodeFile(file.path) } catch (e: Exception) { null }
        }
    }

    override fun onDraw(canvas: Canvas) {
        sync()
        val b = bmp
        if (b != null) {
            p.alpha = alphaPct * 255 / 100
            val s = minOf(width.toFloat() / b.width, height.toFloat() / b.height)
            val w = b.width * s
            val h = b.height * s
            val l = (width - w) / 2f
            val t = (height - h) / 2f
            canvas.drawBitmap(b, null, RectF(l, t, l + w, t + h), p)
        } else {
            p.color = color
            p.alpha = alphaPct * 255 / 100
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(cx, cy)
            canvas.drawLine(cx - r, cy, cx - gap, cy, p)
            canvas.drawLine(cx + gap, cy, cx + r, cy, p)
            canvas.drawLine(cx, cy - r, cx, cy - gap, p)
            canvas.drawLine(cx, cy + gap, cx, cy + r, p)
            canvas.drawCircle(cx, cy, 3f, p)
        }
    }
}
