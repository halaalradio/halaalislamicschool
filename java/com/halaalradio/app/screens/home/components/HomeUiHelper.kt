package com.halaalradio.app.screens.home.components

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

object HomeUiHelper {

    // Halaal Radio FM colors
    val GREEN = Color.rgb(0, 43, 27)
    val DARK_GREEN = Color.rgb(0, 61, 38)
    val MID_GREEN = Color.rgb(0, 105, 61)
    val LIGHT_GREEN = Color.rgb(0, 145, 78)
    val DEEP_GREEN = Color.rgb(0, 35, 23)
    val BRIGHT_GREEN = Color.rgb(0, 164, 91)
    val GOLD = Color.rgb(255, 218, 55)
    val GOLD_DARK = Color.rgb(196, 139, 10)
    val CREAM = Color.rgb(255, 249, 224)
    val WHITE = Color.WHITE

    fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun dp(context: Context, value: Float): Float {
        return value * context.resources.displayMetrics.density
    }

    fun text(
        context: Context,
        value: String,
        size: Float = 14f,
        color: Int = WHITE,
        bold: Boolean = false,
        gravity: Int = Gravity.CENTER
    ): TextView {
        return TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            this.gravity = gravity

            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    fun gradient(
        colors: IntArray,
        radius: Float,
        orientation: GradientDrawable.Orientation =
            GradientDrawable.Orientation.TL_BR
    ): GradientDrawable {
        return GradientDrawable(orientation, colors).apply {
            cornerRadius = radius
        }
    }

    fun rounded(
        color: Int,
        radius: Float,
        strokeWidth: Int = 0,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius

            if (strokeWidth > 0) {
                setStroke(strokeWidth, strokeColor)
            }
        }
    }

    fun margins(
        left: Int = 0,
        top: Int = 0,
        right: Int = 0,
        bottom: Int = 0
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(left, top, right, bottom)
        }
    }

    fun horizontalParams(
        width: Int = 0,
        height: Int = ViewGroup.LayoutParams.WRAP_CONTENT,
        weight: Float = 1f
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(width, height, weight)
    }

    fun verticalSpace(context: Context, height: Int): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(context, height)
            )
        }
    }
}