package com.halaalradio.app.screens.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.halaalradio.app.R

object NewsSection {

    data class Result(
        val view: View,
        val imgHeaderNewsBanner: ImageView,
        val tvHeaderNewsTitle: TextView,
        val tvHeaderNewsDesc: TextView,
        val tvLiveIndicator: TextView,
        val tvLatestNews: TextView
    )

    private val darkCardBg = Color.rgb(0, 52, 33)
    private val headerStripBg = Color.rgb(0, 74, 46)
    private val tickerBg = Color.rgb(0, 36, 23)
    private val liveRed = Color.rgb(210, 30, 30)
    private val gold = Color.rgb(255, 218, 55)
    private val cream = Color.rgb(255, 249, 224)
    private val mutedCream = Color.rgb(215, 228, 220)

    fun create(context: Context): Result {

        // 1. Kaardii Oduu Guddaa (Al-Jazeera Style Card)
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(darkCardBg, Color.rgb(0, 42, 27))
            ).apply {
                cornerRadius = dp(context, 18).toFloat()
                setStroke(dp(context, 1.5f), gold)
            }
            clipToOutline = true
        }

        // 2. Mata-duree Xiqqaa Gara Gubbaa (Channel Header)
        val topHeader = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(headerStripBg)
            setPadding(
                dp(context, 10),
                dp(context, 6),
                dp(context, 10),
                dp(context, 6)
            )
        }

        val channelBadge = TextView(context).apply {
            text = "HALAAL MEDIA"
            textSize = 10f
            setTextColor(darkCardBg)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(gold)
            setPadding(dp(context, 6), dp(context, 2), dp(context, 6), dp(context, 2))
        }

        val liveIndicator = TextView(context).apply {
            text = "● LIVE"
            textSize = 10.5f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(liveRed)
                cornerRadius = dp(context, 6).toFloat()
            }
            setPadding(dp(context, 7), dp(context, 2), dp(context, 7), dp(context, 2))
        }

        topHeader.addView(
            channelBadge,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        topHeader.addView(
            View(context),
            LinearLayout.LayoutParams(0, 1, 1f)
        )

        topHeader.addView(
            liveIndicator,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        // 3. Suuraa Baannarii Oduu
        val bannerFrame = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
        }

        val banner = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.halaal_media_breaking_logo)
        }

        bannerFrame.addView(
            banner,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(context, 130)
            )
        )

        // 4. Mata-duree Oduu fi Ibsa
        val textBlock = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(context, 12),
                dp(context, 8),
                dp(context, 12),
                dp(context, 6)
            )
        }

        val title = TextView(context).apply {
            text = "ODUU AMMEE HALAAL MEDIA"
            textSize = 14.5f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }

        val description = TextView(context).apply {
            text = "Oduu fi odeeffannoo hawaasa Islaamaa"
            textSize = 11.5f
            setTextColor(mutedCream)
            gravity = Gravity.START
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(context, 3), 0, 0)
        }

        textBlock.addView(title)
        textBlock.addView(description)

        // 5. Sarara Oduu Gadii (Breaking News Ticker Bar)
        val tickerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(tickerBg)
            setPadding(
                dp(context, 10),
                dp(context, 6),
                dp(context, 10),
                dp(context, 6)
            )
        }

        val breakingTag = TextView(context).apply {
            text = "ODUU"
            textSize = 9.5f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(liveRed)
            setPadding(dp(context, 6), dp(context, 2), dp(context, 6), dp(context, 2))
        }

        val ticker = TextView(context).apply {
            text = "ODUU AMMEE HALAAL MEDIA"
            textSize = 11f
            setTextColor(cream)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            setPadding(dp(context, 8), 0, 0, 0)
        }

        tickerRow.addView(breakingTag)
        tickerRow.addView(
            ticker,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        container.addView(topHeader)
        container.addView(bannerFrame)
        container.addView(textBlock)
        container.addView(tickerRow)

        return Result(
            view = container,
            imgHeaderNewsBanner = banner,
            tvHeaderNewsTitle = title,
            tvHeaderNewsDesc = description,
            tvLiveIndicator = liveIndicator,
            tvLatestNews = ticker
        )
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
