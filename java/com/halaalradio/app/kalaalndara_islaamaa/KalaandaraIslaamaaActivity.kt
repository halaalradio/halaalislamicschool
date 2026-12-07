package com.halaalradio.app.kalaalndara_islaamaa

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.halaalradio.app.qindaaina.SettingsPreferences
import java.time.LocalDate
import java.time.YearMonth

class KalaandaraIslaamaaActivity : AppCompatActivity() {

    private val green = Color.rgb(0, 35, 23)
    private val cardGreen = Color.rgb(16, 58, 42)
    private val gold = Color.rgb(212, 175, 55)
    private val white = Color.WHITE

    private lateinit var root: LinearLayout
    private lateinit var monthTitle: TextView
    private lateinit var calendarGrid: GridLayout
    private lateinit var todayInfo: TextView

    private val dateCards =
        mutableListOf<Pair<TextView, TextView>>()

    private var selectedDate = LocalDate.now()
    private var displayedMonth = YearMonth.now()

    private var language = SettingsPreferences.LANG_OROMO

    private val minimumDate = LocalDate.of(1900, 1, 1)
    private val maximumDate = LocalDate.of(2060, 12, 31)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        readLanguage()

        selectedDate = LocalDate.now().coerceIn(
            minimumDate,
            maximumDate
        )

        displayedMonth = YearMonth.from(selectedDate)

        buildScreen()
        updateCalendar()
    }

    override fun onResume() {
        super.onResume()

        val prefs = getSharedPreferences(
            SettingsPreferences.PREFS_APP_SETTINGS,
            MODE_PRIVATE
        )

        val latestLanguage = prefs.getString(
            SettingsPreferences.KEY_LANGUAGE,
            SettingsPreferences.LANG_OROMO
        ) ?: SettingsPreferences.LANG_OROMO

        if (latestLanguage != language) {
            recreate()
        }
    }

    private fun readLanguage() {
        val prefs = getSharedPreferences(
            SettingsPreferences.PREFS_APP_SETTINGS,
            MODE_PRIVATE
        )

        language = prefs.getString(
            SettingsPreferences.KEY_LANGUAGE,
            SettingsPreferences.LANG_OROMO
        ) ?: SettingsPreferences.LANG_OROMO
    }

    private fun isArabic(): Boolean {
        return language == SettingsPreferences.LANG_ARABIC
    }

    private fun tr(
        om: String,
        en: String,
        ar: String
    ): String {
        return when (language) {
            SettingsPreferences.LANG_ENGLISH -> en
            SettingsPreferences.LANG_ARABIC -> ar
            else -> om
        }
    }

    private fun buildScreen() {

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(green)

            setPadding(
                dp(14),
                dp(12),
                dp(14),
                dp(20)
            )

            layoutDirection =
                if (isArabic()) {
                    View.LAYOUT_DIRECTION_RTL
                } else {
                    View.LAYOUT_DIRECTION_LTR
                }
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false

            addView(
                root,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        setContentView(scroll)

        buildHeader()

        addSpace(12)

        val brand = makeText(
            "🌙 HALAAL RADIO FM",
            17f,
            white,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        root.addView(
            brand,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(35)
            )
        )

        addSpace(10)

        buildTodayCard()

        addSpace(16)

        buildGregorianCalendar()

        addSpace(14)

        addDateCard(
            tr(
                "GUYYAA HIJRII",
                "HIJRI DATE",
                "التاريخ الهجري"
            ),
            "🌙"
        )

        addDateCard(
            tr(
                "GUYYAA ITOOPHIYAA",
                "ETHIOPIAN DATE",
                "التاريخ الإثيوبي"
            ),
            "🇪🇹"
        )

        addDateCard(
            tr(
                "GUYYAA MIILAADII",
                "GREGORIAN DATE",
                "التاريخ الميلادي"
            ),
            "📅"
        )

        addSpace(12)

        buildTodayButton()
    }

    private fun buildHeader() {

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val back = makeText(
            if (isArabic()) "›" else "‹",
            34f,
            gold,
            true
        ).apply {
            gravity = Gravity.CENTER

            setOnClickListener {
                finish()
            }
        }

        header.addView(
            back,
            LinearLayout.LayoutParams(
                dp(48),
                dp(50)
            )
        )

        val title = makeText(
            tr(
                "KALAANDARA ISLAAMAA",
                "ISLAMIC CALENDAR",
                "التقويم الإسلامي"
            ),
            18f,
            gold,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(
                0,
                dp(50),
                1f
            )
        )

        root.addView(header)
    }

    private fun buildTodayCard() {

        val todayCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER

            setPadding(
                dp(14),
                dp(18),
                dp(14),
                dp(18)
            )

            background = rounded(
                cardGreen,
                20,
                gold,
                1
            )
        }

        val heading = makeText(
            tr(
                "GUYYAA FILATAME",
                "SELECTED DATE",
                "التاريخ المحدد"
            ),
            13f,
            gold,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        todayInfo = makeText(
            "",
            16f,
            white,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        todayCard.addView(heading)
        todayCard.addView(todayInfo)

        root.addView(
            todayCard,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun buildGregorianCalendar() {

        val heading = makeText(
            tr(
                "KALAANDARA MIILAADII",
                "GREGORIAN CALENDAR",
                "التقويم الميلادي"
            ),
            14f,
            gold,
            true
        )

        root.addView(heading)

        addSpace(6)

        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val previous = makeText(
            "❮",
            20f,
            gold,
            true
        ).apply {
            gravity = Gravity.CENTER

            setOnClickListener {
                changeMonth(-1)
            }
        }

        val next = makeText(
            "❯",
            20f,
            gold,
            true
        ).apply {
            gravity = Gravity.CENTER

            setOnClickListener {
                changeMonth(1)
            }
        }

        monthTitle = makeText(
            "",
            18f,
            white,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        navigation.addView(
            previous,
            LinearLayout.LayoutParams(
                dp(45),
                dp(48)
            )
        )

        navigation.addView(
            monthTitle,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            )
        )

        navigation.addView(
            next,
            LinearLayout.LayoutParams(
                dp(45),
                dp(48)
            )
        )

        root.addView(navigation)

        calendarGrid = GridLayout(this).apply {
            columnCount = 7
            useDefaultMargins = false

            // Guyyoota Wiixata irraa eegaluun
            // tartiiba tokkoon akka mul'atan.
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }

        root.addView(
            calendarGrid,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun changeMonth(amount: Long) {

        val newMonth = displayedMonth.plusMonths(amount)

        val firstDate = newMonth.atDay(1)
        val lastDate = newMonth.atEndOfMonth()

        if (lastDate.isBefore(minimumDate)) return
        if (firstDate.isAfter(maximumDate)) return

        displayedMonth = newMonth

        updateCalendar()
    }

    private fun addDateCard(
        title: String,
        icon: String
    ) {

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(12),
                dp(12),
                dp(12),
                dp(12)
            )

            background = rounded(
                cardGreen,
                15,
                gold,
                1
            )
        }

        val heading = makeText(
            "$icon $title",
            13f,
            gold,
            true
        )

        val value = makeText(
            "—",
            17f,
            white,
            true
        )

        box.addView(heading)
        box.addView(value)

        root.addView(
            box,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addSpace(8)

        dateCards.add(heading to value)
    }

    private fun buildTodayButton() {

        val button = makeText(
            tr(
                "GUYYAA HAR'AA DEEBI'I",
                "GO TO TODAY",
                "العودة إلى اليوم"
            ),
            14f,
            gold,
            true
        ).apply {
            gravity = Gravity.CENTER

            background = rounded(
                cardGreen,
                14,
                gold,
                1
            )

            setPadding(
                dp(12),
                dp(14),
                dp(12),
                dp(14)
            )

            setOnClickListener {
                selectedDate = LocalDate.now().coerceIn(
                    minimumDate,
                    maximumDate
                )

                displayedMonth = YearMonth.from(selectedDate)

                updateCalendar()
            }
        }

        root.addView(
            button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun getWeekdays(): List<String> {

        return when (language) {

            SettingsPreferences.LANG_ARABIC -> listOf(
                "اثن",
                "ثلا",
                "أرب",
                "خمي",
                "جمع",
                "سبت",
                "أحد"
            )

            SettingsPreferences.LANG_ENGLISH -> listOf(
                "Mon",
                "Tue",
                "Wed",
                "Thu",
                "Fri",
                "Sat",
                "Sun"
            )

            else -> listOf(
                "Wiix",
                "Kib",
                "Rob",
                "Kam",
                "Jim",
                "San",
                "Dil"
            )
        }
    }

    private fun updateCalendar() {

        val monthName =
            CalendarMonths.getGregorianMonth(
                displayedMonth.monthValue,
                language
            )

        monthTitle.text =
            "$monthName ${displayedMonth.year}"

        calendarGrid.removeAllViews()

        getWeekdays().forEach { day ->

            val view = makeText(
                day,
                11f,
                gold,
                true
            ).apply {
                gravity = Gravity.CENTER
            }

            calendarGrid.addView(
                view,
                gridParams()
            )
        }

        // Gregorian calendar: Monday = 0
        val firstDay =
            displayedMonth.atDay(1).dayOfWeek.value - 1

        repeat(firstDay) {

            calendarGrid.addView(
                makeText("", 12f, white, false),
                gridParams()
            )
        }

        for (day in 1..displayedMonth.lengthOfMonth()) {

            val date = displayedMonth.atDay(day)

            val isToday = date == LocalDate.now()
            val isSelected = date == selectedDate

            val isAllowed =
                !date.isBefore(minimumDate) &&
                !date.isAfter(maximumDate)

            val cell = makeText(
                day.toString(),
                15f,
                if (isSelected || isToday) gold else white,
                isSelected || isToday
            ).apply {

                gravity = Gravity.CENTER

                background = rounded(
                    if (isSelected) cardGreen else green,
                    12,
                    if (isToday || isSelected) gold else green,
                    if (isToday || isSelected) 2 else 0
                )

                alpha = if (isAllowed) 1f else 0.35f

                setOnClickListener {

                    if (!isAllowed) return@setOnClickListener

                    selectedDate = date

                    updateCalendar()
                }
            }

            calendarGrid.addView(
                cell,
                gridParams()
            )
        }

        updateSelectedDate()
    }

    private fun updateSelectedDate() {

        val calendars = CalendarConverter.convert(
            selectedDate,
            language
        )

        val gregorian = calendars.gregorian
        val hijri = calendars.hijri
        val ethiopian = calendars.ethiopian

        todayInfo.text = when (language) {

            SettingsPreferences.LANG_ENGLISH ->
                "${gregorian.monthName} ${gregorian.day}, ${gregorian.year}"

            SettingsPreferences.LANG_ARABIC ->
                "${gregorian.day} ${gregorian.monthName} ${gregorian.year}"

            else ->
                "${gregorian.day} ${gregorian.monthName} ${gregorian.year}"
        }

        dateCards.getOrNull(0)?.second?.text =
            CalendarConverter.format(hijri)

        dateCards.getOrNull(1)?.second?.text =
            CalendarConverter.format(ethiopian)

        dateCards.getOrNull(2)?.second?.text =
            CalendarConverter.format(gregorian)
    }

    private fun gridParams(): GridLayout.LayoutParams {

        return GridLayout.LayoutParams().apply {

            width = 0
            height = dp(47)

            columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED,
                1f
            )

            setMargins(
                dp(2),
                dp(2),
                dp(2),
                dp(2)
            )
        }
    }

    private fun makeText(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView {

        return TextView(this).apply {

            text = value
            textSize = size
            setTextColor(color)

            typeface = Typeface.create(
                "sans-serif",
                if (bold) Typeface.BOLD
                else Typeface.NORMAL
            )

            if (isArabic()) {
                textDirection = View.TEXT_DIRECTION_RTL
            }
        }
    }

    private fun rounded(
        color: Int,
        radius: Int,
        strokeColor: Int,
        strokeWidth: Int
    ): GradientDrawable {

        return GradientDrawable().apply {

            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeWidth > 0) {
                setStroke(
                    dp(strokeWidth),
                    strokeColor
                )
            }
        }
    }

    private fun addSpace(height: Int) {

        root.addView(
            View(this),
            LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        )
    }

    private fun dp(value: Int): Int {

        return (
            value * resources.displayMetrics.density
        ).toInt()
    }
}
