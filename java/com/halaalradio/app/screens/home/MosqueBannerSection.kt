package com.halaalradio.app.screens.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

object MosqueBannerSection {

    fun create(context: Context): View {

        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                dp(context, 16),
                dp(context, 22),
                dp(context, 16),
                dp(context, 22)
            )

            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.rgb(0, 43, 27),
                    Color.rgb(0, 105, 61),
                    Color.rgb(0, 43, 27)
                )
            ).apply {
                cornerRadius = dp(context, 18).toFloat()
                setStroke(dp(context, 1), Color.rgb(255, 218, 55))
            }

            val icon = TextView(context).apply {
                text = "🕌"
                textSize = 42f
                gravity = Gravity.CENTER
            }

            val title = TextView(context).apply {
                text = "HALAAL RADIO FM"
                textSize = 18f
                setTextColor(Color.rgb(255, 218, 55))
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val subtitle = TextView(context).apply {
                text = "Sagalee Halaalaa • Sagalee Hawaasaa"
                textSize = 13f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            }

            addView(icon)
            addView(title)
            addView(subtitle)
        }
    }

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }
}