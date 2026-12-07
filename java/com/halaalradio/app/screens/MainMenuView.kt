package com.halaalradio.app.screens

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainMenuView(private val context: Context, private val language: String) {

    private data class AnimatedAction(
        val iconEmoji: String,
        val label: String,
        val onClick: () -> Unit
    )

    class AnimatedMenuController(
        private val container: LinearLayout,
        private val items: List<View>
    ) {
        private var isOpen = false

        fun isMenuOpen(): Boolean = isOpen

        fun toggle() {
            if (isOpen) close() else open()
        }

        fun open() {
            isOpen = true
            container.visibility = View.VISIBLE
            container.scaleX = 0.85f
            container.scaleY = 0.85f
            container.alpha = 0f

            container.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(220L)
                .start()

            items.forEachIndexed { index, view ->
                view.scaleX = 0f
                view.scaleY = 0f
                view.alpha = 0f
                view.animate()
                    .setStartDelay(80L + (index * 55L))
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(180L)
                    .start()
            }
        }

        fun close() {
            if (!isOpen) return
            isOpen = false
            container.animate()
                .scaleX(0.85f)
                .scaleY(0.85f)
                .alpha(0f)
                .setDuration(160L)
                .withEndAction {
                    if (!isOpen) container.visibility = View.GONE
                }
                .start()
        }
    }

    fun attachAnimatedMenu(
        container: LinearLayout,
        onGpsClick: () -> Unit,
        onSettingsClick: () -> Unit
    ): AnimatedMenuController {
        container.removeAllViews()
        val animatedItems = mutableListOf<View>()

        val actions = listOf(
            AnimatedAction("📍", tr("GPS", "GPS", "الموقع"), onGpsClick),
            AnimatedAction("⚙", tr("Qindaa'ina", "Settings", "الإعدادات"), onSettingsClick)
        )

        val density = context.resources.displayMetrics.density
        val padH = (8 * density).toInt()
        val padV = (4 * density).toInt()
        val margin = (4 * density).toInt()

        val controllerHolder = arrayOfNulls<AnimatedMenuController>(1)

        actions.forEach { actionItem ->
            val pill = TextView(context).apply {
                text = "${actionItem.iconEmoji} ${actionItem.label}"
                textSize = 11f
                setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(padH, padV, padH, padV)
                background = GradientDrawable().apply {
                    setColor(Color.rgb(0, 35, 23))
                    cornerRadius = 18 * density
                    setStroke((1.5f * density).toInt(), Color.rgb(255, 218, 55))
                }
                scaleX = 0f
                scaleY = 0f
                alpha = 0f
                setOnClickListener {
                    controllerHolder[0]?.close()
                    actionItem.onClick()
                }
            }

            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(margin, 0, margin, 0)
            }

            container.addView(pill, lp)
            animatedItems.add(pill)
        }

        return AnimatedMenuController(container, animatedItems).also {
            controllerHolder[0] = it
        }
    }

    private fun tr(om: String, en: String, ar: String): String {
        return when (language) {
            "en" -> en
            "ar" -> ar
            else -> om
        }
    }

    fun createMenuView(
        onMenuItemClick: (String) -> Unit,
        onExpandClick: (String) -> Unit,
        expandedMenu: String?
    ): View {
        val scroll = ScrollView(context).apply {
            setBackgroundColor(Color.rgb(245, 248, 246))
            isFillViewport = true
        }

        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = if (language == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setPadding(0, 10, 0, 20)
        }

        val homeTitle = when (language) {
            "ar" -> "🏠 الرئيسية"
            "en" -> "🏠 Home"
            else -> "🏠 Fuula Duraa (Home)"
        }
        addMenuItem(body, homeTitle) { onMenuItemClick("Home") }

        val quranTitle = when (language) {
            "ar" -> "📖 القرآن الكريم"
            "en" -> "📖 Quran"
            else -> "📖 Qur'aana"
        }
        addMenuItem(body, quranTitle) { onMenuItemClick("Quran") }

        val prayerTitle = when (language) {
            "ar" -> "🕌 مواقيت الصلاة"
            "en" -> "🕌 Prayer Times & Guide"
            else -> "🕌 Barnoota & Yeroo Salaataa"
        }
        addMenuItem(body, prayerTitle) { onMenuItemClick("Prayer") }

        val zikrTitle = when (language) {
            "ar" -> "📿 الأذكار والأدعية"
            "en" -> "📿 Zikr & Du'aa"
            else -> "📿 Zikrii fi Du'aa"
        }
        addMenuItem(body, zikrTitle) { onMenuItemClick("Zikr") }

        val zakatTitle = when (language) {
            "ar" -> "💰 حاسبة الزكاة"
            "en" -> "💰 Zakat Calculator"
            else -> "💰 Kalkulaatara Zakaa"
        }
        addMenuItem(body, zakatTitle) { onMenuItemClick("Zakat") }

        val taharahTitle = when (language) {
            "ar" -> "💧 الطهارة والوضوء"
            "en" -> "💧 Taharah & Wudu"
            else -> "💧 Taharah fi Wuduu'"
        }
        addMenuItem(body, taharahTitle) { onMenuItemClick("Taharah") }

        val marriageTitle = when (language) {
            "ar" -> "💍 الأسرة المسلمة"
            "en" -> "💍 Islamic Family"
            else -> "💍 Gaa'ila fi Maatii Islaamaa"
        }
        addMenuItem(body, marriageTitle) { onMenuItemClick("Marriage") }

        val qiblaTitle = when (language) {
            "ar" -> "🧭 القبلة"
            "en" -> "🧭 Qibla Finder"
            else -> "🧭 Qiblaa (Ka'abaa)"
        }
        addMenuItem(body, qiblaTitle) { onMenuItemClick("Qibla") }

        val settingsTitle = when (language) {
            "ar" -> "⚙️ الإعدادات"
            "en" -> "⚙️ Settings"
            else -> "⚙️ Qindaa'ina (Settings)"
        }
        addMenuItem(body, settingsTitle) { onMenuItemClick("Settings") }

        scroll.addView(body, ViewGroup.LayoutParams(-1, -2))
        return scroll
    }

    private fun addMenuItem(parent: LinearLayout, title: String, action: () -> Unit) {
        val item = TextView(context).apply {
            text = title
            textSize = 16f
            setTextColor(Color.rgb(10, 84, 56))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 0, 30, 0)
            minHeight = 140
            setBackgroundColor(Color.WHITE)
            setOnClickListener { action() }
        }

        parent.addView(
            item,
            LinearLayout.LayoutParams(-1, 140).apply {
                bottomMargin = 4
            }
        )
    }
}
