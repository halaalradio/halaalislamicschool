package com.halaalradio.app.screens.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.halaalradio.app.R

object RadioHeaderSection {

    data class Result(
        val view: View,
        val btnMenu: ImageButton,
        val animatedMenuContainer: LinearLayout,
        val imgBanner: ImageView,
        val onAirView: ImageView,
        val tvRadioStatus: TextView,
        val btnRadioToggle: TextView,
        val tvRadioTitle: TextView,
        val tvHeaderTitle: TextView,
        val tvHeaderSubtitle: TextView
    )

    fun create(context: Context): Result {

        val gold = Color.rgb(255, 218, 55)
        val green = Color.rgb(0, 43, 27)
        val darkGreen = Color.rgb(0, 61, 38)
        val midGreen = Color.rgb(0, 105, 61)
        val brightGreen = Color.rgb(0, 145, 78)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(context, 8),
                dp(context, 6),
                dp(context, 8),
                dp(context, 6)
            )
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(green, darkGreen, green)
            ).apply {
                cornerRadius = dp(context, 24).toFloat()
                setStroke(dp(context, 1), gold)
            }
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val menu = ImageButton(context).apply {
            setImageResource(android.R.drawable.ic_menu_sort_by_size)
            setColorFilter(gold)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(midGreen)
                setStroke(dp(context, 1), gold)
            }
            contentDescription = "Baafata"
            setPadding(dp(context, 8), dp(context, 8), dp(context, 8), dp(context, 8))
        }

        val badgeFrame = FrameLayout(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
                setStroke(dp(context, 2), gold)
            }
            clipToOutline = true
        }

        val banner = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.live_animation)
        }

        badgeFrame.addView(
            banner,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val centerColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(context, 6), 0, dp(context, 6), 0)
        }

        val headerTitle = TextView(context).apply {
            text = "🇪🇹 HALAAL RADIO FM"
            textSize = 15f
            setTextColor(Color.rgb(255, 249, 224))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
        }

        val status = TextView(context).apply {
            text = "🔴 Raadiyoon Cufaa jira"
            textSize = 11.5f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            maxLines = 1
        }

        val headerSubtitle = TextView(context).apply {
            text = "Sagalee Halaalaa • Sagalee Hawaasaa"
            visibility = View.GONE
        }

        val radioTitle = TextView(context).apply {
            text = "HALAAL RADIO FM LIVE"
            visibility = View.GONE
        }

        centerColumn.addView(headerTitle)
        centerColumn.addView(status)
        centerColumn.addView(headerSubtitle)
        centerColumn.addView(radioTitle)

        val toggle = TextView(context).apply {
            text = "▶"
            textSize = 16f
            setTextColor(gold)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(brightGreen)
                setStroke(dp(context, 1), gold)
            }
            isClickable = true
            isFocusable = true
        }

        topRow.addView(
            menu,
            LinearLayout.LayoutParams(
                dp(context, 40),
                dp(context, 40)
            )
        )

        topRow.addView(
            badgeFrame,
            LinearLayout.LayoutParams(
                dp(context, 40),
                dp(context, 40)
            ).apply {
                marginStart = dp(context, 6)
            }
        )

        topRow.addView(
            centerColumn,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        topRow.addView(
            toggle,
            LinearLayout.LayoutParams(
                dp(context, 40),
                dp(context, 40)
            )
        )

        root.addView(topRow)

        val menuContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        root.addView(menuContainer)

        return Result(
            view = root,
            btnMenu = menu,
            animatedMenuContainer = menuContainer,
            imgBanner = banner,
            onAirView = banner,
            tvRadioStatus = status,
            btnRadioToggle = toggle,
            tvRadioTitle = radioTitle,
            tvHeaderTitle = headerTitle,
            tvHeaderSubtitle = headerSubtitle
        )
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
