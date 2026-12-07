
package com.halaalradio.app.screens.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

object ClockPrayerSection {

    data class Result(
        val view: View,
        val tvClock: TextView,
        val tvDate: TextView,
        val tvLocation: TextView
    )

    fun create(context: Context): Result {

        val gold = Color.rgb(255, 218, 55)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(context, 16), dp(context, 20),
                dp(context, 16), dp(context, 20))

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(0, 61, 38),
                    Color.rgb(0, 35, 23)
                )
            ).apply {
                cornerRadius = dp(context, 20).toFloat()
                setStroke(dp(context, 1), gold)
            }
        }

        val clock = TextView(context).apply {
            text = "00:00:00"
            textSize = 36f
            setTextColor(gold)
            typeface = Typeface.create(
                Typeface.MONOSPACE,
                Typeface.BOLD
            )
            gravity = Gravity.CENTER
        }

        val date = TextView(context).apply {
            text = "Guyyaa"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        val location = TextView(context).apply {
            text = "📍 Bakka Jireenyaa"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        root.addView(clock)
        root.addView(date)
        root.addView(location)

        return Result(
            view = root,
            tvClock = clock,
            tvDate = date,
            tvLocation = location
        )
    }

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }
}
