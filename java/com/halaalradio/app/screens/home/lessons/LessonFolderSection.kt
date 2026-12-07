
package com.halaalradio.app.screens.home.lessons

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView

object LessonFolderSection {

    data class Result(
        val folderBox: LinearLayout,
        val circle3DButton: LinearLayout,
        val folderGrid: GridLayout,
        val cardTaharah: View,
        val cardWudu: View,
        val cardPrayerGuide: View,
        val cardZikr: View,
        val cardPrayerReminder: View,
        val cardZakat: View,
        val cardGaailaIslaamaa: View
    )

    private val darkGreen = Color.rgb(0, 61, 38)
    private val midGreen = Color.rgb(0, 105, 61)
    private val lightGreen = Color.rgb(0, 145, 78)
    private val deepGreen = Color.rgb(0, 35, 23)
    private val brightGreen = Color.rgb(0, 164, 91)

    private val gold = Color.rgb(255, 218, 55)
    private val goldDark = Color.rgb(196, 139, 10)
    private val white = Color.WHITE

    fun create(
        context: Context,
        onTaharahClick: () -> Unit,
        onWuduClick: () -> Unit,
        onPrayerGuideClick: () -> Unit,
        onZikrClick: () -> Unit,
        onPrayerReminderClick: () -> Unit,
        onZakatClick: () -> Unit,
        onGaailaClick: () -> Unit
    ): Result {

        // 1. CREATE CARDS

        val cardTaharah = createTile(
            context, "💧", "Tahaarah",
            "Qulqullina", onTaharahClick
        )

        val cardWudu = createTile(
            context, "🚿", "Wuduu",
            "Akkaataa Wuduu", onWuduClick
        )

        val cardPrayerGuide = createTile(
            context, "🤲", "Salaata",
            "Qajeelfama", onPrayerGuideClick
        )

        val cardZikr = createTile(
            context, "📿", "Zikrii",
            "Yaadannoo Rabbii", onZikrClick
        )

        val cardPrayerReminder = createTile(
            context, "⏰", "Yaadachiisa",
            "Salaataa", onPrayerReminderClick
        )

        val cardZakat = createTile(
            context, "💰", "Zakaa",
            "Herrega Zakaa", onZakatClick
        )

        val cardGaailaIslaamaa = createTile(
            context, "💍", "Gaa'ila",
            "Barnoota Gaa'ila", onGaailaClick
        )

        // 2. MAIN FOLDER

        val folderBox = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(context, 4),
                dp(context, 4),
                dp(context, 4),
                dp(context, 4)
            )
        }

        // 3. 3D CIRCLE BUTTON

        val circle3DButton = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER

            background = create3DCircleDrawable(context)

            elevation = dp(context, 6).toFloat()
            translationZ = dp(context, 3).toFloat()

            isClickable = true
            isFocusable = true

            contentDescription = "Barnoota Barbaachisoo Bani"

            setPadding(
                dp(context, 4),
                dp(context, 4),
                dp(context, 4),
                dp(context, 4)
            )
        }

        circle3DButton.addView(
            labelText(context, "📁", 18f, gold, true)
        )

        circle3DButton.addView(
            labelText(context, "Barnoota", 8f, gold, true)
        )

        circle3DButton.addView(
            labelText(context, "Barbaachisoo", 7f, white, true)
        )

        // IMPORTANT:
        // Circle button is added ONLY to folderBox.

        folderBox.addView(
            circle3DButton,
            LinearLayout.LayoutParams(
                dp(context, 68),
                dp(context, 68)
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL

                setMargins(
                    0,
                    dp(context, 2),
                    0,
                    dp(context, 4)
                )
            }
        )

        // 4. FOLDER GRID

        val folderGrid = GridLayout(context).apply {

            columnCount = 4
            rowCount = 2

            visibility = View.GONE

            background = gradient(
                context,
                intArrayOf(
                    darkGreen,
                    deepGreen,
                    darkGreen
                ),
                18,
                gold,
                2
            )

            setPadding(
                dp(context, 6),
                dp(context, 6),
                dp(context, 6),
                dp(context, 6)
            )

            elevation = dp(context, 4).toFloat()

            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val items = listOf(
            cardTaharah,
            cardWudu,
            cardPrayerGuide,
            cardZikr,
            cardPrayerReminder,
            cardZakat,
            cardGaailaIslaamaa
        )

        items.forEachIndexed { index, tileView ->

            val row = index / 4
            val column = index % 4

            val params = GridLayout.LayoutParams().apply {

                width = 0
                height = dp(context, 68)

                rowSpec = GridLayout.spec(row, 1f)
                columnSpec = GridLayout.spec(column, 1f)

                setMargins(
                    dp(context, 2),
                    dp(context, 2),
                    dp(context, 2),
                    dp(context, 2)
                )
            }

            folderGrid.addView(tileView, params)
        }

        // IMPORTANT:
        // Grid is added ONLY to folderBox.

        folderBox.addView(folderGrid)

        // 5. RETURN RESULT

        return Result(
            folderBox = folderBox,
            circle3DButton = circle3DButton,
            folderGrid = folderGrid,
            cardTaharah = cardTaharah,
            cardWudu = cardWudu,
            cardPrayerGuide = cardPrayerGuide,
            cardZikr = cardZikr,
            cardPrayerReminder = cardPrayerReminder,
            cardZakat = cardZakat,
            cardGaailaIslaamaa = cardGaailaIslaamaa
        )
    }

    // 6. TILE DESIGN

    private fun createTile(
        context: Context,
        icon: String,
        title: String,
        subtitle: String,
        onClick: () -> Unit
    ): View {

        return LinearLayout(context).apply {

            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER

            background = gradient(
                context,
                intArrayOf(
                    brightGreen,
                    lightGreen,
                    darkGreen
                ),
                14,
                gold,
                1
            )

            setPadding(
                dp(context, 2),
                dp(context, 4),
                dp(context, 2),
                dp(context, 4)
            )

            isClickable = true
            isFocusable = true

            elevation = dp(context, 3).toFloat()

            contentDescription = title

            addView(
                labelText(context, icon, 21f, white, true)
            )

            addView(
                labelText(context, title, 10f, gold, true).apply {
                    setPadding(0, dp(context, 2), 0, 0)
                }
            )

            addView(
                labelText(context, subtitle, 7.5f, white, false)
            )

            setOnClickListener {
                onClick()
            }
        }
    }

    // 7. 3D CIRCLE DRAWABLE

    private fun create3DCircleDrawable(
        context: Context
    ): LayerDrawable {

        val outerRing = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                gold,
                goldDark,
                Color.rgb(120, 82, 4)
            )
        ).apply {
            shape = GradientDrawable.OVAL
        }

        val innerDome = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(
                brightGreen,
                lightGreen,
                darkGreen,
                deepGreen
            )
        ).apply {
            shape = GradientDrawable.OVAL

            setStroke(
                dp(context, 2),
                gold
            )
        }

        return LayerDrawable(
            arrayOf(
                outerRing,
                innerDome
            )
        ).apply {

            val inset = dp(context, 3)

            setLayerInset(
                1,
                inset,
                inset,
                inset,
                inset
            )
        }
    }

    // 8. TEXT

    private fun labelText(
        context: Context,
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {

        return TextView(context).apply {

            text = value
            textSize = size
            setTextColor(color)

            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 2

            if (bold) {
                setTypeface(null, Typeface.BOLD)
            }
        }
    }

    // 9. GRADIENT

    private fun gradient(
        context: Context,
        colors: IntArray,
        radius: Int,
        strokeColor: Int? = null,
        strokeWidth: Int = 0
    ): GradientDrawable {

        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            colors
        ).apply {

            cornerRadius = dp(context, radius).toFloat()

            if (strokeColor != null) {
                setStroke(
                    dp(context, strokeWidth),
                    strokeColor
                )
            }
        }
    }

    // 10. DP

    private fun dp(
        context: Context,
        value: Int
    ): Int {

        return (
            value *
            context.resources.displayMetrics.density
        ).toInt()
    }
}
