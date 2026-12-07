package com.halaalradio.app.qindaaina.components


import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import com.halaalradio.app.qindaaina.FuulaQindaainaa

object SettingsUiComponents {

    fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun roundedBox(
        color: Int,
        strokeColor: Int,
        radius: Float,
        density: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            setStroke(
                (1.5f * density).toInt().coerceAtLeast(1),
                strokeColor
            )
        }
    }

    fun fullWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    fun sectionLp(bottomMargin: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            this.bottomMargin = bottomMargin
        }
    }

    fun createGrid(
        context: Context,
        columnCount: Int
    ): GridLayout {
        return GridLayout(context).apply {
            this.columnCount = columnCount
            alignmentMode = GridLayout.ALIGN_BOUNDS
            useDefaultMargins = false
        }
    }

    fun gridLp(
        columnCount: Int,
        density: Float
    ): GridLayout.LayoutParams {
        val margin = (4 * density).toInt()

        return GridLayout.LayoutParams().apply {
            width = 0
            height = GridLayout.LayoutParams.WRAP_CONTENT
            columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED,
                1f
            )
            setMargins(
                margin,
                margin,
                margin,
                margin
            )
        }
    }

    fun createGridButton(
        context: Context,
        label: String,
        bgColor: Int,
        textColor: Int,
        selected: Boolean = false,
        borderColor: Int = Color.TRANSPARENT,
        density: Float = context.resources.displayMetrics.density
    ): Button {
        return Button(context).apply {
            text = label
            textSize = 12.5f
            isAllCaps = false
            gravity = Gravity.CENTER

            minWidth = 0
            minimumWidth = 0
            minHeight = (42 * density).toInt()

            setTextColor(textColor)

            typeface = if (selected) {
                Typeface.DEFAULT_BOLD
            } else {
                Typeface.DEFAULT
            }

            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 12f * density
                setStroke(
                    (1.5f * density).toInt().coerceAtLeast(1),
                    borderColor
                )
            }

            setPadding(
                (6 * density).toInt(),
                (8 * density).toInt(),
                (6 * density).toInt(),
                (8 * density).toInt()
            )

            elevation = 2f * density
        }
    }

    fun createSwitchRow(
        context: Context,
        palette: FuulaQindaainaa.Palette,
        label: String,
        checked: Boolean,
        density: Float
    ): SwitchCompat {
        return SwitchCompat(context).apply {
            text = label
            textSize = 13.5f
            isChecked = checked
            showText = false

            setTextColor(palette.text)

            thumbTintList = ColorStateList.valueOf(
                palette.accent
            )

            setPadding(
                (6 * density).toInt(),
                (6 * density).toInt(),
                (6 * density).toInt(),
                (6 * density).toInt()
            )
        }
    }

    fun createTimingRow(
        context: Context,
        palette: FuulaQindaainaa.Palette,
        label: String,
        value: String,
        density: Float
    ): Pair<LinearLayout, EditText> {

        fun dp(v: Int): Int = (v * density).toInt()

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(context).apply {
            text = label
            textSize = 13.5f
            setTextColor(palette.text)
        }

        val edit = EditText(context).apply {
            setText(value)
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            inputType = InputType.TYPE_CLASS_NUMBER

            background = roundedBox(
                Color.WHITE,
                palette.accent,
                dp(10).toFloat(),
                density
            )

            setPadding(
                dp(10),
                dp(6),
                dp(10),
                dp(6)
            )
        }

        row.addView(
            title,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        row.addView(
            edit,
            LinearLayout.LayoutParams(
                dp(72),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        return row to edit
    }

    fun subLabel(
        context: Context,
        palette: FuulaQindaainaa.Palette,
        text: String,
        density: Float
    ): TextView {
        return TextView(context).apply {
            this.text = text
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.secondary)

            setPadding(
                0,
                0,
                0,
                (6 * density).toInt()
            )
        }
    }
}