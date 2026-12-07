package com.halaalradio.app.qindaaina

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat

class SettingsUiViews(
    val rootView: View,
    val spinnerLanguage: Spinner,
    val switchReminder: SwitchCompat,
    val switchAdhan: SwitchCompat,
    val switchIqama: SwitchCompat,
    val switchMorningZikr: SwitchCompat,
    val switchEveningZikr: SwitchCompat,
    val editReminderMinutes: EditText,
    val editIqamaMinutes: EditText,
    val editZikrMinutes: EditText,
    val themeContainer: LinearLayout,
    val soundContainer: LinearLayout,
    val btnSave: Button,
    val btnBack: Button
)

object SettingsUiBuilder {

    data class Palette(
        val background: Int,
        val card: Int,
        val accent: Int,
        val text: Int,
        val secondary: Int,
        val border: Int
    )

    fun paletteFor(theme: String): Palette {
        return when (theme) {
            SettingsPreferences.THEME_CLASSIC -> Palette(
                Color.rgb(3, 43, 29),
                Color.rgb(8, 72, 48),
                Color.rgb(212, 175, 55),
                Color.WHITE,
                Color.rgb(190, 205, 194),
                Color.rgb(70, 120, 90)
            )
            SettingsPreferences.THEME_MIDNIGHT -> Palette(
                Color.rgb(5, 17, 38),
                Color.rgb(15, 31, 58),
                Color.rgb(100, 181, 246),
                Color.WHITE,
                Color.rgb(180, 195, 215),
                Color.rgb(55, 83, 120)
            )
            SettingsPreferences.THEME_ROYAL -> Palette(
                Color.rgb(35, 4, 65),
                Color.rgb(49, 13, 79),
                Color.rgb(212, 175, 55),
                Color.WHITE,
                Color.rgb(190, 170, 210),
                Color.rgb(105, 67, 130)
            )
            SettingsPreferences.THEME_SLATE -> Palette(
                Color.rgb(32, 36, 42),
                Color.rgb(46, 52, 60),
                Color.rgb(215, 180, 110),
                Color.WHITE,
                Color.rgb(190, 195, 200),
                Color.rgb(85, 95, 105)
            )
            else -> Palette(
                Color.rgb(248, 247, 240),
                Color.rgb(255, 255, 255),
                Color.rgb(8, 112, 65),
                Color.rgb(30, 30, 30),
                Color.rgb(100, 100, 100),
                Color.rgb(220, 220, 220)
            )
        }
    }

    fun themeColor(theme: String): Int {
        return when (theme) {
            SettingsPreferences.THEME_CLASSIC -> Color.rgb(8, 112, 65)
            SettingsPreferences.THEME_MIDNIGHT -> Color.rgb(15, 31, 58)
            SettingsPreferences.THEME_ROYAL -> Color.rgb(49, 13, 79)
            SettingsPreferences.THEME_SLATE -> Color.rgb(46, 52, 60)
            else -> Color.rgb(248, 247, 240)
        }
    }

    fun themeTextColor(theme: String): Int {
        return if (theme == SettingsPreferences.THEME_DAWN) Color.BLACK else Color.WHITE
    }

    fun build(context: Context, palette: Palette, state: SettingsState): SettingsUiViews {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 10)
            setBackgroundColor(palette.background)
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = true
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(context).apply {
            text = "⚙ SETTINGS"
            textSize = 26f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.accent)
            setPadding(12, 22, 12, 22)
        }
        content.addView(title)

        val subtitle = TextView(context).apply {
            text = "HALAAL RADIO FM"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(palette.secondary)
            setPadding(0, 0, 0, 20)
        }
        content.addView(subtitle)

        // Language
        val languageCard = createCard(context, palette)
        languageCard.addView(createSectionHeader(context, palette, "🌐  Language / Afaan"))

        val spinnerLanguage = Spinner(context).apply {
            background = roundedBackground(Color.WHITE, palette.accent, 14f)
            setPadding(12, 8, 12, 8)
        }
        val languages = arrayOf("Afaan Oromoo", "English", "العربية")
        val languageAdapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, languages).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerLanguage.adapter = languageAdapter
        spinnerLanguage.setSelection(
            when (state.language) {
                SettingsPreferences.LANG_ENGLISH -> 1
                SettingsPreferences.LANG_ARABIC -> 2
                else -> 0
            }
        )
        languageCard.addView(spinnerLanguage, lp())
        content.addView(languageCard)

        // Theme
        val themeCard = createCard(context, palette)
        themeCard.addView(createSectionHeader(context, palette, "🎨  Theme"))
        val themeContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        themeCard.addView(themeContainer)
        content.addView(themeCard)

        // Sound
        val soundCard = createCard(context, palette)
        soundCard.addView(createSectionHeader(context, palette, "🔊  Notification Sound"))
        val soundContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        soundCard.addView(soundContainer)
        content.addView(soundCard)

        // Reminders & Adhan
        val reminderCard = createCard(context, palette)
        reminderCard.addView(createSectionHeader(context, palette, "🔔  Yaadachiisa & Azaana"))
        val switchReminder = createSwitch(context, palette, "Yaadachiisa Salaataa", state.reminderEnabled)
        val switchAdhan = createSwitch(context, palette, "Azaana", state.adhanEnabled)
        val switchIqama = createSwitch(context, palette, "Iqama", state.iqamaEnabled)
        reminderCard.addView(switchReminder, lp())
        reminderCard.addView(switchAdhan, lp())
        reminderCard.addView(switchIqama, lp())
        content.addView(reminderCard)

        // Zikr
        val zikrCard = createCard(context, palette)
        zikrCard.addView(createSectionHeader(context, palette, "🤲  Zikrii"))
        val switchMorningZikr = createSwitch(context, palette, "Zikrii Ganamaa", state.morningZikrEnabled)
        val switchEveningZikr = createSwitch(context, palette, "Zikrii Galgalaa", state.eveningZikrEnabled)
        zikrCard.addView(switchMorningZikr, lp())
        zikrCard.addView(switchEveningZikr, lp())
        content.addView(zikrCard)

        // Timing
        val timingCard = createCard(context, palette)
        timingCard.addView(createSectionHeader(context, palette, "⏱️  Timing"))
        timingCard.addView(createLabel(context, palette, "Daqiiqaa yaadachiisa dura:"))
        val editReminderMinutes = createEditText(context, palette, state.reminderMinutes.toString())
        timingCard.addView(editReminderMinutes, lp())

        timingCard.addView(createLabel(context, palette, "Daqiiqaa Iqamaa:"))
        val editIqamaMinutes = createEditText(context, palette, state.iqamaMinutes.toString())
        timingCard.addView(editIqamaMinutes, lp())

        timingCard.addView(createLabel(context, palette, "Daqiiqaa Zikrii:"))
        val editZikrMinutes = createEditText(context, palette, state.zikrMinutes.toString())
        timingCard.addView(editZikrMinutes, lp())
        content.addView(timingCard)

        // About
        val aboutCard = createCard(context, palette)
        aboutCard.addView(createSectionHeader(context, palette, "ℹ️  About"))
        val aboutText = TextView(context).apply {
            text = "Halaal Radio FM\n" +
                "Raadiyoo Islaamaa • Qur'aana • Barnoota Islaamaa\n\n" +
                "Dhaggeeffadhu, baradhu, Islaamaan jiraadhu."
            textSize = 14f
            setTextColor(palette.text)
            setPadding(8, 8, 8, 8)
        }
        aboutCard.addView(aboutText)
        content.addView(aboutCard)

        // Actions
        val btnSave = createButton(context, "💾  Save Settings", palette.accent, palette.background)
        content.addView(btnSave, lp().apply {
            topMargin = 16
            bottomMargin = 12
        })

        val btnBack = createButton(context, "⬅  Back", palette.card, palette.text)
        content.addView(btnBack, lp())

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        return SettingsUiViews(
            rootView = root,
            spinnerLanguage = spinnerLanguage,
            switchReminder = switchReminder,
            switchAdhan = switchAdhan,
            switchIqama = switchIqama,
            switchMorningZikr = switchMorningZikr,
            switchEveningZikr = switchEveningZikr,
            editReminderMinutes = editReminderMinutes,
            editIqamaMinutes = editIqamaMinutes,
            editZikrMinutes = editZikrMinutes,
            themeContainer = themeContainer,
            soundContainer = soundContainer,
            btnSave = btnSave,
            btnBack = btnBack
        )
    }

    fun createButton(context: Context, label: String, color: Int, textColor: Int): Button {
        return Button(context).apply {
            text = label
            textSize = 14f
            isAllCaps = false
            setTextColor(textColor)
            backgroundTintList = ColorStateList.valueOf(color)
            setPadding(12, 12, 12, 12)
        }
    }

    fun createSectionHeader(context: Context, palette: Palette, header: String): TextView {
        return TextView(context).apply {
            text = header
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.accent)
            setPadding(4, 8, 4, 16)
        }
    }

    fun lp(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = 10
        }
    }

    private fun createCard(context: Context, palette: Palette): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            background = roundedBackground(palette.card, palette.border, 26f)
            elevation = 5f
            layoutParams = lp().apply { bottomMargin = 18 }
        }
    }

    private fun createSwitch(context: Context, palette: Palette, label: String, checked: Boolean): SwitchCompat {
        return SwitchCompat(context).apply {
            text = label
            textSize = 15f
            isChecked = checked
            setTextColor(palette.text)
            setPadding(8, 12, 8, 12)
            buttonTintList = ColorStateList.valueOf(palette.accent)
        }
    }

    private fun createLabel(context: Context, palette: Palette, label: String): TextView {
        return TextView(context).apply {
            text = label
            textSize = 14f
            setTextColor(palette.secondary)
            setPadding(4, 8, 4, 6)
        }
    }

    private fun createEditText(context: Context, palette: Palette, value: String): EditText {
        return EditText(context).apply {
            setText(value)
            textSize = 16f
            setTextColor(Color.BLACK)
            setPadding(16, 12, 16, 12)
            inputType = InputType.TYPE_CLASS_NUMBER
            background = roundedBackground(Color.WHITE, palette.accent, 14f)
        }
    }

    private fun roundedBackground(color: Int, strokeColor: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            setStroke(1, strokeColor)
        }
    }
}
