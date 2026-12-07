package com.halaalradio.app.screens.home

import android.content.Context
import android.view.View
import android.widget.LinearLayout

object CircularServicesSection {

    fun create(
        context: Context
    ): View {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
    }
}