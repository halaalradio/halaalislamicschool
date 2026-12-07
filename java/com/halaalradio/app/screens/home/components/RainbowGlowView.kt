package com.halaalradio.app.screens.home.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.view.View
import android.view.animation.LinearInterpolator

class RainbowGlowView(context: Context) : View(context) {

    private val rainbowColors = intArrayOf(
        Color.RED,
        Color.MAGENTA,
        Color.BLUE,
        Color.CYAN,
        Color.GREEN,
        Color.YELLOW,
        Color.RED
    )

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = HomeUiHelper.dp(context, 7f)
        maskFilter = BlurMaskFilter(
            HomeUiHelper.dp(context, 7f),
            BlurMaskFilter.Blur.NORMAL
        )
    }

    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = HomeUiHelper.dp(context, 2.5f)
    }

    private var rotationAngle = 0f

    private var animator: ValueAnimator? = null

    private var rainbowShader: SweepGradient? = null

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    private fun createAnimator() {
        animator?.cancel()

        animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 4200L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener {
                rotationAngle = it.animatedValue as Float
                invalidate()
            }

            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        createAnimator()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(
        w: Int,
        h: Int,
        oldw: Int,
        oldh: Int
    ) {
        super.onSizeChanged(w, h, oldw, oldh)

        rainbowShader = SweepGradient(
            w / 2f,
            h / 2f,
            rainbowColors,
            null
        )

        glowPaint.shader = rainbowShader
        edgePaint.shader = rainbowShader
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f

        val radius = minOf(
            width,
            height
        ) / 2f - HomeUiHelper.dp(context, 7f)

        if (radius <= 0f) return

        val save = canvas.save()

        canvas.rotate(
            rotationAngle,
            centerX,
            centerY
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            glowPaint
        )

        canvas.drawCircle(
            centerX,
            centerY,
            radius,
            edgePaint
        )

        canvas.restoreToCount(save)
    }
}