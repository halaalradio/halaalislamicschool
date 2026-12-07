package com.halaalradio.app.screens

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View

class GlossyCircleButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val gold = Color.rgb(226, 190, 91)
    private val darkGreen = Color.rgb(3, 39, 27)
    private val lightGreen = Color.rgb(17, 111, 69)

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    var icon: String = "☪"
        set(value) {
            field = value
            invalidate()
        }

    var label: String = "Qur'aana"
        set(value) {
            field = value
            invalidate()
        }

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)

        shadowPaint.apply {
            color = Color.BLACK
            setShadowLayer(
                dp(8f),
                0f,
                dp(5f),
                Color.BLACK
            )
        }

        iconPaint.apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = dp(35f)
            typeface = Typeface.DEFAULT_BOLD
            setShadowLayer(5f, 1f, 3f, Color.BLACK)
        }

        labelPaint.apply {
            color = gold
            textAlign = Paint.Align.CENTER
            textSize = dp(12f)
            typeface = Typeface.create(
                "sans-serif-medium",
                Typeface.BOLD
            )
        }

        borderPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(2f)
            color = gold
        }

        innerPaint.apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(1f)
            color = Color.argb(150, 255, 224, 145)
        }
    }

    override fun onMeasure(
        widthMeasureSpec: Int,
        heightMeasureSpec: Int
    ) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = dp(112f).toInt()
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val radius = minOf(
            width * 0.34f,
            height * 0.34f
        )
        val centerY = radius + dp(8f)

        // Shadow
        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            shadowPaint
        )

        // 3D green gradient
        circlePaint.shader = LinearGradient(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius,
            intArrayOf(
                Color.rgb(32, 139, 91),
                lightGreen,
                darkGreen
            ),
            null,
            Shader.TileMode.CLAMP
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            circlePaint
        )
        circlePaint.shader = null

        // Gold outer border
        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            borderPaint
        )

        // Inner golden ring
        canvas.drawCircle(
            centerX,
            centerY,
            radius - dp(5f),
            innerPaint
        )

        // Glossy highlight
        shinePaint.shader = RadialGradient(
            centerX - radius * 0.32f,
            centerY - radius * 0.48f,
            radius * 1.1f,
            intArrayOf(
                Color.argb(150, 255, 255, 255),
                Color.argb(35, 255, 255, 255),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius - dp(2f),
            shinePaint
        )
        shinePaint.shader = null

        // Icon
        val iconY = centerY -
            (iconPaint.ascent() + iconPaint.descent()) / 2f

        canvas.drawText(
            icon,
            centerX,
            iconY,
            iconPaint
        )

        // Label
        canvas.drawText(
            label,
            centerX,
            height - dp(7f),
            labelPaint
        )
    }

    private fun dp(value: Float): Float =
        value * resources.displayMetrics.density
}
