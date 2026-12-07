package com.halaalradio.app.screens

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

import com.halaalradio.app.screens.home.RadioHeaderSection
import com.halaalradio.app.screens.home.ClockPrayerSection
import com.halaalradio.app.screens.home.PrayerTimesSection
import com.halaalradio.app.screens.home.CircularServicesSection
import com.halaalradio.app.screens.home.NewsSection
import com.halaalradio.app.screens.home.MosqueBannerSection
import com.halaalradio.app.screens.home.HomeFooterSection

class HomeScreen(private val context: Context) {

    private val green = Color.rgb(0, 43, 27)
    private val darkGreen = Color.rgb(0, 61, 38)
    private val midGreen = Color.rgb(0, 105, 61)
    private val gold = Color.rgb(255, 218, 55)
    private val cream = Color.rgb(255, 249, 224)
    private val white = Color.WHITE

    lateinit var root: FrameLayout
    lateinit var scrollView: ScrollView

    lateinit var btnMenu: ImageButton
    lateinit var animatedMenuContainer: LinearLayout

    lateinit var imgHeaderNewsBanner: ImageView
    lateinit var tvHeaderNewsTitle: TextView
    lateinit var tvHeaderNewsDesc: TextView

    lateinit var imgBanner: ImageView
    lateinit var onAirView: ImageView
    lateinit var tvRadioStatus: TextView
    lateinit var btnRadioToggle: TextView
    lateinit var tvRadioTitle: TextView

    lateinit var tvClock: TextView
    lateinit var tvDate: TextView
    lateinit var tvLocation: TextView

    lateinit var tvLiveIndicator: TextView
    lateinit var tvLatestNews: TextView

    lateinit var tvHeaderTitle: TextView
    lateinit var tvHeaderSubtitle: TextView

    lateinit var tvNextPrayer: TextView
    lateinit var tvNextPrayerLabel: TextView
    lateinit var tvPrayerTimesTitle: TextView

    lateinit var tvPrayerSubhii: TextView
    lateinit var tvPrayerZuhrii: TextView
    lateinit var tvPrayerAsrii: TextView
    lateinit var tvPrayerMaghrib: TextView
    lateinit var tvPrayerIshaa: TextView

    lateinit var tvPrayerSubhiiLabel: TextView
    lateinit var tvPrayerZuhriiLabel: TextView
    lateinit var tvPrayerAsriiLabel: TextView
    lateinit var tvPrayerMaghribLabel: TextView
    lateinit var tvPrayerIshaaLabel: TextView

    lateinit var tvFooterTitle: TextView
    lateinit var tvFooterSubtitle: TextView

    lateinit var cardCalendar: View
    lateinit var cardAllRadio: View
    lateinit var cardBooks: View
    lateinit var cardQibla: View

    lateinit var barnootaBarbaachisooTahan: BarnootaBarbaachisooTahan

    fun create(
        onTaharahClick: () -> Unit = {},
        onWuduClick: () -> Unit = {},
        onPrayerGuideClick: () -> Unit = {},
        onZikrClick: () -> Unit = {},
        onPrayerReminderClick: () -> Unit = {},
        onZakatClick: () -> Unit = {},
        onGaailaClick: () -> Unit = {},
        onCalendarClick: () -> Unit = {},
        onAllRadioClick: () -> Unit = {},
        onBooksClick: () -> Unit = {}
    ): View {

        // ROOT WITH SCROLL
        root = FrameLayout(context).apply {
            clipChildren = true
            clipToPadding = true

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    green,
                    darkGreen,
                    Color.rgb(0, 35, 23)
                )
            )
        }

        scrollView = ScrollView(context).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
            clipToPadding = false
            setPadding(0, dp(2), 0, dp(16))
        }

        val main = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(8),
                dp(4),
                dp(8),
                dp(12)
            )
        }

        scrollView.addView(
            main,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(
            scrollView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // 1. RADIO HEADER
        val radio = RadioHeaderSection.create(context)

        btnMenu = radio.btnMenu
        animatedMenuContainer = radio.animatedMenuContainer
        imgBanner = radio.imgBanner
        onAirView = radio.onAirView
        tvRadioStatus = radio.tvRadioStatus
        btnRadioToggle = radio.btnRadioToggle
        tvRadioTitle = radio.tvRadioTitle
        tvHeaderTitle = radio.tvHeaderTitle
        tvHeaderSubtitle = radio.tvHeaderSubtitle

        compactViewSpacing(radio.view, padV = dp(4), padH = dp(6))
        tvHeaderTitle.textSize = 14f
        tvHeaderSubtitle.textSize = 10f
        tvRadioTitle.textSize = 12f
        tvRadioStatus.textSize = 10f
        btnRadioToggle.textSize = 11f

        btnMenu.setOnClickListener {
            animatedMenuContainer.visibility =
                if (animatedMenuContainer.visibility == View.VISIBLE) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
        }

        main.addView(
            radio.view,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 2. CLOCK AND LOCATION
        val clock = ClockPrayerSection.create(context)

        tvClock = clock.tvClock
        tvDate = clock.tvDate
        tvLocation = clock.tvLocation

        compactViewSpacing(clock.view, padV = dp(4), padH = dp(6))
        tvClock.textSize = 18f
        tvDate.textSize = 10f
        tvLocation.textSize = 10f

        main.addView(
            clock.view,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 3. NEXT PRAYER
        val nextPrayerCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER

            setPadding(
                dp(8),
                dp(5),
                dp(8),
                dp(5)
            )

            background = rounded(
                gold,
                14,
                dp(1),
                gold
            )
        }

        tvNextPrayerLabel = TextView(context).apply {
            text = "🕌 SALAATA ITTI AANU"
            textSize = 10.5f
            setTextColor(green)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        tvNextPrayer = TextView(context).apply {
            text = "Subhii — 05:00 AM"
            textSize = 15.5f
            setTextColor(green)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(1), 0, 0)
        }

        nextPrayerCard.addView(tvNextPrayerLabel)
        nextPrayerCard.addView(tvNextPrayer)

        main.addView(
            nextPrayerCard,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 4. PRAYER TIMES
        val prayers = PrayerTimesSection.create(context)

        tvPrayerTimesTitle = prayers.tvPrayerTimesTitle

        tvPrayerSubhii = prayers.tvPrayerSubhii
        tvPrayerZuhrii = prayers.tvPrayerZuhrii
        tvPrayerAsrii = prayers.tvPrayerAsrii
        tvPrayerMaghrib = prayers.tvPrayerMaghrib
        tvPrayerIshaa = prayers.tvPrayerIshaa

        tvPrayerSubhiiLabel = prayers.tvPrayerSubhiiLabel
        tvPrayerZuhriiLabel = prayers.tvPrayerZuhriiLabel
        tvPrayerAsriiLabel = prayers.tvPrayerAsriiLabel
        tvPrayerMaghribLabel = prayers.tvPrayerMaghribLabel
        tvPrayerIshaaLabel = prayers.tvPrayerIshaaLabel

        compactViewSpacing(prayers.view, padV = dp(4), padH = dp(4))
        tvPrayerTimesTitle.textSize = 11f
        listOf(tvPrayerSubhiiLabel, tvPrayerZuhriiLabel, tvPrayerAsriiLabel, tvPrayerMaghribLabel, tvPrayerIshaaLabel).forEach {
            it.textSize = 9.5f
        }
        listOf(tvPrayerSubhii, tvPrayerZuhrii, tvPrayerAsrii, tvPrayerMaghrib, tvPrayerIshaa).forEach {
            it.textSize = 9.5f
        }

        main.addView(
            prayers.view,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 5. ISLAMIC SERVICES TITLE
        main.addView(
            sectionTitle("☪ TAJAAJILA ISLAAMAA"),
            matchParams().apply {
                bottomMargin = dp(3)
            }
        )

        // 6. IMPORTANT LESSONS FOLDER
        barnootaBarbaachisooTahan = BarnootaBarbaachisooTahan(context)

        val lessonFolder = barnootaBarbaachisooTahan.createFolderGrid(
            onTaharahClick = onTaharahClick,
            onWuduClick = onWuduClick,
            onPrayerGuideClick = onPrayerGuideClick,
            onZikrClick = onZikrClick,
            onPrayerReminderClick = onPrayerReminderClick,
            onZakatClick = onZakatClick,
            onGaailaClick = onGaailaClick
        )

        compactViewSpacing(lessonFolder, padV = dp(3), padH = dp(4))

        main.addView(
            lessonFolder,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 7. CIRCULAR SERVICES
        val circularRow =
            CircularServicesSection.create(context) as? LinearLayout
                ?: LinearLayout(context)

        circularRow.removeAllViews()
        circularRow.orientation = LinearLayout.HORIZONTAL
        circularRow.gravity = Gravity.CENTER

        circularRow.setPadding(
            0,
            dp(2),
            0,
            dp(2)
        )

        cardCalendar = createCircleCard("📅", "Calendar") { onCalendarClick() }
        cardAllRadio = createCircleCard("📻", "Radio") { onAllRadioClick() }
        cardBooks = createCircleCard("📚", "Books") { onBooksClick() }
        cardQibla = createCircleCard("🧭", "Qibla") {}

        circularRow.addView(cardCalendar, circleParams())
        circularRow.addView(cardAllRadio, circleParams())
        circularRow.addView(cardBooks, circleParams())
        circularRow.addView(cardQibla, circleParams())

        main.addView(
            circularRow,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 8. NEWS
        val news = NewsSection.create(context)

        imgHeaderNewsBanner = news.imgHeaderNewsBanner
        tvHeaderNewsTitle = news.tvHeaderNewsTitle
        tvHeaderNewsDesc = news.tvHeaderNewsDesc
        tvLiveIndicator = news.tvLiveIndicator
        tvLatestNews = news.tvLatestNews

        compactViewSpacing(news.view, padV = dp(4), padH = dp(6))
        imgHeaderNewsBanner.layoutParams = imgHeaderNewsBanner.layoutParams?.apply {
            height = dp(46)
        } ?: LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46))
        tvHeaderNewsTitle.textSize = 11f
        tvHeaderNewsDesc.textSize = 9.5f
        tvLiveIndicator.textSize = 9.5f
        tvLatestNews.textSize = 10f

        main.addView(
            news.view,
            matchParams().apply {
                bottomMargin = dp(6)
            }
        )

        // 9. MOSQUE BANNER
        val mosqueBanner = MosqueBannerSection.create(context)
        compactViewSpacing(mosqueBanner, padV = dp(3), padH = dp(6))
        if (mosqueBanner is ImageView) {
            mosqueBanner.layoutParams = mosqueBanner.layoutParams?.apply {
                height = dp(38)
            } ?: LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38))
        }

        main.addView(
            mosqueBanner,
            matchParams().apply {
                bottomMargin = dp(4)
            }
        )

        // 10. FOOTER
        val footer = HomeFooterSection.create(context) as LinearLayout
        compactViewSpacing(footer, padV = dp(2), padH = dp(4))

        if (footer.childCount > 0 && footer.getChildAt(0) is TextView) {
            tvFooterTitle = (footer.getChildAt(0) as TextView).apply {
                textSize = 10f
            }
        }

        if (footer.childCount > 1 && footer.getChildAt(1) is TextView) {
            tvFooterSubtitle = (footer.getChildAt(1) as TextView).apply {
                textSize = 9f
            }
        }

        main.addView(
            footer,
            matchParams()
        )

        return root
    }

    // ADJUST SPACING AND TEXT SIZES IN CHILD SECTIONS
    private fun compactViewSpacing(view: View, padV: Int, padH: Int) {
        view.setPadding(padH, padV, padH, padV)
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val child = view.getChildAt(i)
                val lp = child.layoutParams
                if (lp is ViewGroup.MarginLayoutParams) {
                    if (lp.topMargin > dp(3)) lp.topMargin = dp(3)
                    if (lp.bottomMargin > dp(3)) lp.bottomMargin = dp(3)
                    child.layoutParams = lp
                }
                if (child is TextView) {
                    val currentSp = child.textSize / context.resources.displayMetrics.scaledDensity
                    if (currentSp > 12f) {
                        child.textSize = currentSp * 0.85f
                    }
                    child.setPadding(
                        child.paddingLeft,
                        minOf(child.paddingTop, dp(2)),
                        child.paddingRight,
                        minOf(child.paddingBottom, dp(2))
                    )
                }
            }
        }
    }

    // SECTION TITLE
    private fun sectionTitle(value: String): TextView {
        return TextView(context).apply {
            text = value
            textSize = 13f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER

            setPadding(
                dp(4),
                dp(3),
                dp(4),
                dp(3)
            )
        }
    }

    // CIRCULAR CARD
    private fun createCircleCard(
        icon: String,
        title: String,
        action: () -> Unit
    ): View {

        return TextView(context).apply {

            text = "$icon\n$title"
            textSize = 9.5f
            setTextColor(cream)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER

            isClickable = true
            isFocusable = true

            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(midGreen)
                setStroke(dp(1.5f), gold)
            }

            elevation = dp(3).toFloat()

            setOnClickListener {
                action()
            }
        }
    }

    // CIRCLE LAYOUT PARAMS
    private fun circleParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            0,
            dp(48),
            1f
        ).apply {
            setMargins(
                dp(2),
                dp(1),
                dp(2),
                dp(1)
            )
        }
    }

    // MATCH PARENT PARAMS
    private fun matchParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    // ROUNDED BACKGROUND
    private fun rounded(
        color: Int,
        radius: Int,
        stroke: Int,
        strokeColor: Int
    ): GradientDrawable {

        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(stroke, strokeColor)
        }
    }

    // DP
    private fun dp(value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    private fun dp(value: Float): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }
}
