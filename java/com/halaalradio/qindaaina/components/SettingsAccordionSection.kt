
package com.halaalradio.app.qindaaina.components

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.halaalradio.app.qindaaina.FuulaQindaainaa

object SettingsAccordionSection {

    fun createAccordionSection(
        context: Context,
        palette: FuulaQindaainaa.Palette,
        title: String,
        density: Float,
        initiallyExpanded: Boolean = false,
        content: View
    ): LinearLayout {

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = SettingsUiComponents.roundedBox(
                palette.card,
                palette.border,
                18f,
                density
            )
            layoutParams = SettingsUiComponents.sectionLp(
                (12 * density).toInt()
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                (16 * density).toInt(),
                (15 * density).toInt(),
                (16 * density).toInt(),
                (15 * density).toInt()
            )
            isClickable = true
            isFocusable = true
        }

        val titleView = TextView(context).apply {
            text = title
            textSize = 16f
            setTextColor(palette.text)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val arrow = TextView(context).apply {
            text = if (initiallyExpanded) "⌃" else "⌄"
            textSize = 22f
            setTextColor(palette.accent)
            gravity = Gravity.CENTER
        }

        header.addView(titleView)
        header.addView(arrow)

        val contentContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (initiallyExpanded) {
                View.VISIBLE
            } else {
                View.GONE
            }
            setPadding(
                (14 * density).toInt(),
                0,
                (14 * density).toInt(),
                (14 * density).toInt()
            )
        }

        contentContainer.addView(
            content,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        header.setOnClickListener {
            val expanded =
                contentContainer.visibility == View.VISIBLE

            contentContainer.visibility =
                if (expanded) View.GONE else View.VISIBLE

            arrow.text = if (expanded) "⌄" else "⌃"
        }

        container.addView(
            header,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        container.addView(
            contentContainer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        return container
    }
}
