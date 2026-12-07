package com.halaalradio.app.kalaalndara_islaamaa

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.TextView
import java.util.Calendar

object CalendarAdapter {

    private const val GREEN = "#103A2A"
    private const val GOLD = "#D4AF37"
    private const val WHITE = "#FFFFFF"

    fun create(
        context: Context,
        year: Int,
        month: Int,
        selectedDay: Int = -1,
        onDayClick: (Int) -> Unit
    ): GridLayout {

        val grid = GridLayout(context).apply {
            columnCount = 7
            rowCount = 6
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = false
        }

        val days = listOf(
            "Dil", "San", "Bal", "Arb",
            "Kam", "Jim", "San"
        )

        days.forEach { day ->
            grid.addView(
                createCell(
                    context,
                    day,
                    true
                )
            )
        }

        val calendar = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }

        val firstDay = calendar.get(Calendar.DAY_OF_WEEK)
        val offset = (firstDay + 5) % 7
        val totalDays = calendar.getActualMaximum(
            Calendar.DAY_OF_MONTH
        )

        repeat(offset) {
            grid.addView(createCell(context, "", false))
        }

        for (day in 1..totalDays) {

            val cell = createCell(
                context,
                day.toString(),
                false,
                day == selectedDay
            )

            cell.setOnClickListener {
                onDayClick(day)
            }

            grid.addView(cell)
        }

        return grid
    }

    private fun createCell(
        context: Context,
        text: String,
        header: Boolean,
        selected: Boolean = false
    ): TextView {

        val cell = TextView(context).apply {

            this.text = text

            gravity = Gravity.CENTER

            textSize = if (header) 12f else 15f

            setTextColor(
                Color.parseColor(
                    if (header || selected) GOLD else WHITE
                )
            )

            typeface = Typeface.create(
                "sans-serif",
                if (header || selected)
                    Typeface.BOLD
                else
                    Typeface.NORMAL
            )

            background = GradientDrawable().apply {

                cornerRadius = 12f

                setColor(
                    Color.parseColor(
                        if (selected) GREEN else "#002317"
                    )
                )

                if (selected) {
                    setStroke(
                        2,
                        Color.parseColor(GOLD)
                    )
                }
            }

            layoutParams = GridLayout.LayoutParams().apply {
                width = 0
                height = 48.dp(context)
                columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED,
                    1f
                )
                setMargins(2.dp(context), 2.dp(context),
                    2.dp(context), 2.dp(context))
            }
        }

        return cell
    }

    private fun Int.dp(context: Context): Int {
        return (this * context.resources.displayMetrics.density).toInt()
    }
}