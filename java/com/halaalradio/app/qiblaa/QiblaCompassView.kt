package com.halaalradio.app.qiblaa

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class QiblaCompassView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var qiblaAngle = 0f

    fun setQiblaAngle(angle: Float) {
        qiblaAngle = angle
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) * 0.39f
        if (r <= 0f) return

        val isAligned = abs(QiblaUtils.normalize180(qiblaAngle)) <= 5f
        val arrowFillColor = if (isAligned) Color.parseColor("#16A34A") else Color.parseColor(QiblaUtils.GOLD)
        val arrowStrokeColor = if (isAligned) Color.parseColor("#064E26") else Color.parseColor(QiblaUtils.GREEN)

        // Soft circular dial backdrop
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, r * 1.2f,
            Color.argb(245, 255, 255, 255),
            Color.argb(215, 233, 242, 236),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 1.12f, paint)
        paint.shader = null

        // Outer gold ring & inner green ring
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = QiblaUtils.dp(context, 5).toFloat()
        paint.color = Color.parseColor(QiblaUtils.GOLD)
        canvas.drawCircle(cx, cy, r, paint)

        paint.strokeWidth = QiblaUtils.dp(context, 2).toFloat()
        paint.color = Color.parseColor(QiblaUtils.GREEN)
        canvas.drawCircle(cx, cy, r * 0.91f, paint)

        // Degree ticks
        paint.color = Color.parseColor("#789A88")
        for (i in 0 until 72) {
            val rad = Math.toRadians(i * 5.0 - 90.0)
            val outer = r * 0.87f
            val inner = if (i % 9 == 0) r * 0.76f else r * 0.82f
            canvas.drawLine(
                cx + cos(rad).toFloat() * inner, cy + sin(rad).toFloat() * inner,
                cx + cos(rad).toFloat() * outer, cy + sin(rad).toFloat() * outer, paint
            )
        }

        // Cardinal letters: N, E, S, W
        paint.style = Paint.Style.FILL
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = QiblaUtils.dp(context, 16).toFloat()
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.parseColor(QiblaUtils.GREEN)
        val offset = QiblaUtils.dp(context, 6).toFloat()
        canvas.drawText("N", cx, cy - r * 0.65f, paint)
        canvas.drawText("E", cx + r * 0.67f, cy + offset, paint)
        canvas.drawText("S", cx, cy + r * 0.74f, paint)
        canvas.drawText("W", cx - r * 0.67f, cy + offset, paint)

        // Qibla arrow + "QIBLAA" label along the arrow
        canvas.save()
        canvas.rotate(qiblaAngle, cx, cy)

        val path = Path().apply {
            moveTo(cx, cy - r * 0.68f)
            lineTo(cx - r * 0.13f, cy - r * 0.22f)
            lineTo(cx, cy - r * 0.33f)
            lineTo(cx + r * 0.13f, cy - r * 0.22f)
            close()
        }
        paint.style = Paint.Style.FILL
        paint.color = arrowFillColor
        canvas.drawPath(path, paint)

        paint.style = Paint.Style.STROKE
        paint.color = arrowStrokeColor
        canvas.drawPath(path, paint)

        // Barreeffama "QIBLAA" xiyyaa irratti (keessa/bira)
        paint.style = Paint.Style.FILL
        paint.textSize = QiblaUtils.dp(context, 9).toFloat()
        paint.color = Color.parseColor(QiblaUtils.DARK_GREEN)
        canvas.drawText(
            if (QiblaUtils.isArabic(context)) "القبلة" else "QIBLAA",
            cx,
            cy - r * 0.42f,
            paint
        )

        canvas.restore()

        // Center hub
        paint.style = Paint.Style.FILL
        paint.color = Color.parseColor(QiblaUtils.DARK_GREEN)
        canvas.drawCircle(cx, cy, r * 0.15f, paint)

        paint.color = Color.WHITE
        paint.textSize = QiblaUtils.dp(context, 20).toFloat()
        val midY = cy - (paint.ascent() + paint.descent()) / 2f
        canvas.drawText("Q", cx, midY, paint)

        paint.textAlign = Paint.Align.LEFT
    }
}
