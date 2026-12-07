package com.halaalradio.app.screens.home.components

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

object CirclePrayerCard {

    data class Result(
        val view: View,
        val label: TextView,
        val time: TextView
    )

    fun create(
        context: Context,
        icon: String,
        prayerName: String,
        prayerTime: String = "--:--"
    ): Result {

        val gold = Color.rgb(255, 218, 55)
        val green = Color.rgb(0, 105, 61)

        val card = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(green)
                setStroke(dp(context, 2), gold)
            }
            elevation = dp(context, 7).toFloat()
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val iconView = TextView(context).apply {
            text = icon
            textSize = 21f
            gravity = Gravity.CENTER
        }

        val label = TextView(context).apply {
            text = prayerName
            textSize = 11f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val time = TextView(context).apply {
            text = prayerTime
            textSize = 12f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(context, 3), 0, 0)
        }

        content.addView(iconView)
        content.addView(label)
        content.addView(time)

        card.addView(
            content,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        return Result(
            view = card,
            label = label,
            time = time
        )
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}