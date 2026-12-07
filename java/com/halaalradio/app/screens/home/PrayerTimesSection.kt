package com.halaalradio.app.screens.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

object PrayerTimesSection {

    data class Result(
        val view: View,
        val tvPrayerTimesTitle: TextView,
        val tvPrayerSubhii: TextView,
        val tvPrayerZuhrii: TextView,
        val tvPrayerAsrii: TextView,
        val tvPrayerMaghrib: TextView,
        val tvPrayerIshaa: TextView,
        val tvPrayerSubhiiLabel: TextView,
        val tvPrayerZuhriiLabel: TextView,
        val tvPrayerAsriiLabel: TextView,
        val tvPrayerMaghribLabel: TextView,
        val tvPrayerIshaaLabel: TextView
    )

    fun create(context: Context): Result {

        val green = Color.rgb(0, 61, 38)
        val gold = Color.rgb(255, 218, 55)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 12), dp(context, 12),
                dp(context, 12), dp(context, 12))
            background = GradientDrawable().apply {
                setColor(green)
                cornerRadius = dp(context, 20).toFloat()
                setStroke(dp(context, 1), gold)
            }
        }

        val title = TextView(context).apply {
            text = "🕋 YEROOWWAN SALAATAA"
            textSize = 18f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(4, 8, 4, 14)
        }

        root.addView(title)

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val names = listOf(
            "Subhii", "Zuhrii", "Asrii", "Maghrib", "Ishaa"
        )

        val labels = mutableListOf<TextView>()
        val times = mutableListOf<TextView>()

        names.forEach { name ->

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(
                    dp(context, 4), dp(context, 12),
                    dp(context, 4), dp(context, 12)
                )
                background = GradientDrawable().apply {
                    setColor(Color.rgb(0, 105, 61))
                    cornerRadius = dp(context, 14).toFloat()
                    setStroke(dp(context, 1), gold)
                }
            }

            val label = TextView(context).apply {
                text = name
                textSize = 11f
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val time = TextView(context).apply {
                text = "--:--"
                textSize = 13f
                setTextColor(gold)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(0, dp(context, 7), 0, 0)
            }

            card.addView(label)
            card.addView(time)

            row.addView(
                card,
                LinearLayout.LayoutParams(0, dp(context, 76), 1f).apply {
                    setMargins(dp(context, 2), 0, dp(context, 2), 0)
                }
            )

            labels.add(label)
            times.add(time)
        }

        root.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        return Result(
            view = root,
            tvPrayerTimesTitle = title,
            tvPrayerSubhii = times[0],
            tvPrayerZuhrii = times[1],
            tvPrayerAsrii = times[2],
            tvPrayerMaghrib = times[3],
            tvPrayerIshaa = times[4],
            tvPrayerSubhiiLabel = labels[0],
            tvPrayerZuhriiLabel = labels[1],
            tvPrayerAsriiLabel = labels[2],
            tvPrayerMaghribLabel = labels[3],
            tvPrayerIshaaLabel = labels[4]
        )
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}