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

class AnimatedPrayerBorder(context: Context) : View(context) {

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
            HomeUiHelper.dp(context, 8f),
            BlurMaskFilter.Blur.NORMAL
        )
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = HomeUiHelper.dp(context, 3f)
    }

    private val borderRect = RectF()

    private var rotationAngle = 0f

    private var animator: ValueAnimator? = null

    private var rainbowShader: SweepGradient? = null

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    private fun createAnimator() {
        animator?.cancel()

        animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 3500L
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

        val centerX = w / 2f
        val centerY = h / 2f

        rainbowShader = SweepGradient(
            centerX,
            centerY,
            rainbowColors,
            null
        )

        glowPaint.shader = rainbowShader
        borderPaint.shader = rainbowShader

        val inset = HomeUiHelper.dp(context, 7f)

        borderRect.set(
            inset,
            inset,
            w - inset,
            h - inset
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (borderRect.width() <= 0f ||
            borderRect.height() <= 0f
        ) {
            return
        }

        val centerX = width / 2f
        val centerY = height / 2f

        val save = canvas.save()

        canvas.rotate(
            rotationAngle,
            centerX,
            centerY
        )

        val radius = HomeUiHelper.dp(context, 24f)

        canvas.drawRoundRect(
            borderRect,
            radius,
            radius,
            glowPaint
        )

        canvas.drawRoundRect(
            borderRect,
            radius,
            radius,
            borderPaint
        )

        canvas.restoreToCount(save)
    }
}