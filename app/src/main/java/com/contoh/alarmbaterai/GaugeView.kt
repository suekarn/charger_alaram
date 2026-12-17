package com.contoh.alarmbaterai

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

class GaugeView(context: Context) : View(context) {
    var level = 0
        set(v) { field = v; invalidate() }
    var target = 100
        set(v) { field = v; invalidate() }
    var charging = false
        set(v) { field = v; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        val stroke = size * 0.08f
        val cx = width / 2f
        val cy = height / 2f
        val r = size / 2f - stroke
        val box = RectF(cx - r, cy - r, cx + r, cy + r)

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = stroke
        paint.color = Color.parseColor("#243352")
        canvas.drawArc(box, 0f, 360f, false, paint)
        paint.color = Color.parseColor(if (level <= 20) "#FF5C6C" else "#2EE59D")
        canvas.drawArc(box, -90f, level * 3.6f, false, paint)

        // titik kuning penanda target
        val a = Math.toRadians(target * 3.6 - 90)
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor("#FFC83D")
        canvas.drawCircle(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat(), stroke * 0.65f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = size * 0.22f
        canvas.drawText("$level%", cx, cy + size * 0.05f, paint)
        paint.typeface = Typeface.DEFAULT
        paint.textSize = size * 0.065f
        paint.color = Color.parseColor("#9FB0D0")
        canvas.drawText(if (charging) "⚡ Mengisi daya" else "Tidak mengisi", cx, cy + size * 0.18f, paint)
    }
}
