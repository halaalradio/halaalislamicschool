package com.halaal.nuuraaniyyah

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class UiHelper(private val activity: Activity) {

    fun dp(value: Int): Int {
        return (value * activity.resources.displayMetrics.density).toInt()
    }

    fun rounded(
        color: Int,
        radius: Int,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidth: Int = 0
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeWidth > 0) {
                setStroke(dp(strokeWidth), strokeColor)
            }
        }
    }

    fun pageBorderDrawable(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                Color.rgb(252, 249, 238),
                Color.rgb(245, 239, 218)
            )
        ).apply {
            cornerRadius = dp(16).toFloat()
            setStroke(dp(3), Color.rgb(212, 165, 28))
        }
    }

    fun baseLayout(): LinearLayout {
        return LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = pageBorderDrawable()
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
    }

    fun arabicText(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            typeface = Typeface.create("serif", Typeface.BOLD)
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
    }

    fun normalText(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(activity).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_LTR
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }
    }

    fun makeButton(
        label: String,
        backgroundColor: Int,
        textColor: Int
    ): Button {
        return Button(activity).apply {
            text = label
            textSize = 14f
            setTextColor(textColor)
            background = rounded(backgroundColor, 14)
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
        }
    }
}
