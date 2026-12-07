package com.halaalradio.app.quran

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView

object MushafPageUi {

    val emeraldDark: Int = Color.parseColor("#0B3B2A")
    val emeraldMid: Int = Color.parseColor("#14533D")
    val goldAccent: Int = Color.parseColor("#C59B27")
    val parchmentBg: Int = Color.parseColor("#F7F4E8")
    val cardWhite: Int = Color.parseColor("#FFFDF7")
    val textDark: Int = Color.parseColor("#16241E")
    val textMuted: Int = Color.parseColor("#52635B")

    fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun roundedBg(
        fillColor: Int,
        radiusDp: Float = 10f,
        strokeColor: Int? = null,
        strokeWidthDp: Int = 1
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp
            setColor(fillColor)
            if (strokeColor != null) {
                setStroke(strokeWidthDp, strokeColor)
            }
        }
    }

    fun createTopBar(
        context: Context,
        titleText: String,
        modeText: String,
        onModeClick: () -> Unit,
        onJumpClick: () -> Unit
    ): Pair<LinearLayout, Button> {
        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(emeraldDark)
            setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10))
            elevation = dp(context, 4).toFloat()
        }

        val titleView = TextView(context).apply {
            text = titleText
            setTextColor(Color.WHITE)
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            maxLines = 1
        }
        bar.addView(titleView, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val modeButton = Button(context).apply {
            text = modeText
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundedBg(
                fillColor = emeraldMid,
                radiusDp = dp(context, 8).toFloat(),
                strokeColor = goldAccent,
                strokeWidthDp = dp(context, 1)
            )
            setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
            minHeight = 0
            minimumHeight = 0
            setOnClickListener { onModeClick() }
        }

        val modeParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(context, 36)
        ).apply {
            marginStart = dp(context, 6)
        }
        bar.addView(modeButton, modeParams)

        val jumpButton = Button(context).apply {
            text = "PAGE / SURAH"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(emeraldDark)
            background = roundedBg(
                fillColor = Color.parseColor("#F5E7B2"),
                radiusDp = dp(context, 8).toFloat()
            )
            setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
            minHeight = 0
            minimumHeight = 0
            setOnClickListener { onJumpClick() }
        }

        val jumpParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(context, 36)
        ).apply {
            marginStart = dp(context, 6)
        }
        bar.addView(jumpButton, jumpParams)

        return bar to modeButton
    }

    fun createMushafPageCard(
        context: Context,
        fullScreen: Boolean = false
    ): Pair<CardView, ImageView> {
        val card = CardView(context).apply {
            radius = if (fullScreen) 0f else dp(context, 10).toFloat()
            cardElevation = if (fullScreen) 0f else dp(context, 2).toFloat()
            setCardBackgroundColor(cardWhite)
            useCompatPadding = !fullScreen
        }

        val pad = if (fullScreen) 0 else dp(context, 3)
        val frame = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(cardWhite)
            setPadding(pad, pad, pad, pad)
        }

        val imageView = ImageView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            setBackgroundColor(cardWhite)
        }

        frame.addView(imageView)
        card.addView(frame)
        return card to imageView
    }

    fun createBottomDock(
        context: Context,
        onPrevPage: () -> Unit,
        onBookmark: () -> Unit,
        onNextPage: () -> Unit
    ): Pair<LinearLayout, TextView> {
        val dock = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(cardWhite)
            setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 10))
            elevation = dp(context, 4).toFloat()
        }

        val indicator = TextView(context).apply {
            setTextColor(emeraldDark)
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(context, 2), 0, dp(context, 8))
        }
        dock.addView(indicator)

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER
        }

        val prevBtn = Button(context).apply {
            text = "◀"
            textSize = 14f
            setTextColor(emeraldDark)
            background = roundedBg(
                fillColor = parchmentBg,
                radiusDp = dp(context, 8).toFloat(),
                strokeColor = emeraldMid,
                strokeWidthDp = dp(context, 1)
            )
            minHeight = 0
            minimumHeight = 0
            setOnClickListener { onPrevPage() }
        }
        row.addView(
            prevBtn,
            LinearLayout.LayoutParams(0, dp(context, 40), 1f).apply {
                marginEnd = dp(context, 8)
            }
        )

        val bookmarkBtn = Button(context).apply {
            text = "BOOKMARK"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = roundedBg(
                fillColor = emeraldMid,
                radiusDp = dp(context, 8).toFloat()
            )
            minHeight = 0
            minimumHeight = 0
            setOnClickListener { onBookmark() }
        }
        row.addView(
            bookmarkBtn,
            LinearLayout.LayoutParams(0, dp(context, 40), 1.6f)
        )

        val nextBtn = Button(context).apply {
            text = "▶"
            textSize = 14f
            setTextColor(emeraldDark)
            background = roundedBg(
                fillColor = parchmentBg,
                radiusDp = dp(context, 8).toFloat(),
                strokeColor = emeraldMid,
                strokeWidthDp = dp(context, 1)
            )
            minHeight = 0
            minimumHeight = 0
            setOnClickListener { onNextPage() }
        }
        row.addView(
            nextBtn,
            LinearLayout.LayoutParams(0, dp(context, 40), 1f).apply {
                marginStart = dp(context, 8)
            }
        )

        dock.addView(row)
        return dock to indicator
    }
}
