package com.halaalradio.app.screens.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

object HomeFooterSection {

    fun create(context: Context): View {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(16, 24, 16, 24)

            val title = TextView(context).apply {
                text = "HALAAL RADIO FM"
                textSize = 16f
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

            addView(title)
            addView(subtitle)
        }
    }
}