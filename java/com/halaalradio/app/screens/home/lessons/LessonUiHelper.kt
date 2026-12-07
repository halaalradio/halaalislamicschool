
package com.halaalradio.app.screens.home.lessons

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.widget.TextView

object LessonUiHelper {

    // =============================================
    // COLORS
    // =============================================

    val darkGreen = Color.rgb(0, 61, 38)
    val midGreen = Color.rgb(0, 105, 61)
    val lightGreen = Color.rgb(0, 145, 78)
    val deepGreen = Color.rgb(0, 35, 23)
    val brightGreen = Color.rgb(0, 164, 91)

    val gold = Color.rgb(255, 218, 55)
    val goldDark = Color.rgb(196, 139, 10)
    val white = Color.WHITE
    val cream = Color.rgb(255, 249, 224)

    // =============================================
    // DP CONVERTER
    // =============================================

    fun dp(context: Context, value: Int): Int {
        return (
            value *
            context.resources.displayMetrics.density
        ).toInt()
    }

    // =============================================
    // GRADIENT BACKGROUND
    // =============================================

    fun gradient(
        context: Context,
        colors: IntArray,
        radius: Int,
        strokeColor: Int? = null,
        strokeWidth: Int = 0
    ): GradientDrawable {

        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            colors
        ).apply {

            cornerRadius = dp(context, radius).toFloat()

            if (strokeColor != null) {
                setStroke(
                    dp(context, strokeWidth),
                    strokeColor
                )
            }
        }
    }

    // =============================================
    // TEXT VIEW
    // =============================================

    fun labelText(
        context: Context,
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView {

        return TextView(context).apply {

            text = value
            textSize = size
            setTextColor(color)

            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 2

            if (bold) {
                setTypeface(
                    null,
                    Typeface.BOLD
                )
            }
        }
    }

    // =============================================
    // 3D CIRCLE DRAWABLE
    // =============================================

    fun create3DCircleDrawable(
        context: Context
    ): LayerDrawable {

        val outerRing = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                gold,
                goldDark,
                Color.rgb(120, 82, 4)
            )
        ).apply {
            shape = GradientDrawable.OVAL
        }

        val innerDome = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                brightGreen,
                lightGreen,
                darkGreen,
                deepGreen
            )
        ).apply {

            shape = GradientDrawable.OVAL

            setStroke(
                dp(context, 2),
                gold
            )
        }

        return LayerDrawable(
            arrayOf(
                outerRing,
                innerDome
            )
        ).apply {

            val inset = dp(context, 3)

            setLayerInset(
                1,
                inset,
                inset,
                inset,
                inset
            )
        }
    }
}
