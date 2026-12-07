
package com.halaalradio.app.qindaaina.components

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.EditText
import android.widget.GridLayout
import com.halaalradio.app.qindaaina.FuulaQindaainaa
import com.halaalradio.app.qindaaina.FuulaQindaainaaViews
import com.halaalradio.app.qindaaina.SettingsState

object SettingsScreenBuilder {

    fun build(
        context: Context,
        palette: FuulaQindaainaa.Palette,
        state: SettingsState,
        autoAnimateOpen: Boolean = true,
        openDuration: Long = 320L,
        itemStepDelay: Long = 70L,
        itemAnimDuration: Long = 240L,
        onBackClick: () -> Unit = {},
        onOpenAzaana: ((Context) -> Unit)? = null,
        onOpenNearbyMosques: ((Context) -> Unit)? = null,
        onSaveClick: (() -> Unit)? = null
    ): FuulaQindaainaaViews {

        val density = context.resources.displayMetrics.density

        fun dp(value: Int): Int =
            (value * density).toInt()

        fun text(
            value: String,
            size: Float = 14f,
            color: Int = palette.text,
            bold: Boolean = false
        ) = TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
        }

        fun button(
            value: String,
            backgroundColor: Int = palette.accent,
            textColor: Int = Color.WHITE
        ) = Button(context).apply {
            text = value
            isAllCaps = false
            textSize = 13f
            setTextColor(textColor)
            background = SettingsUiComponents.roundedBox(
                backgroundColor,
                palette.border,
                dp(12).toFloat(),
                density
            )
            setPadding(dp(12), dp(8), dp(12), dp(8))
            minHeight = dp(44)
        }

        fun verticalLayout() = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun addFull(
            parent: LinearLayout,
            view: View,
            bottom: Int = 8
        ) {
            parent.addView(
                view,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(bottom)
                }
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = text(
            "⚙ QINDAAINA",
            21f,
            palette.accent,
            true
        )

        header.addView(
            title,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        val closeButton = button("✕", palette.card, palette.text)

        header.addView(
            closeButton,
            LinearLayout.LayoutParams(dp(48), dp(44))
        )

        closeButton.setOnClickListener {
            onBackClick()
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            clipToPadding = false
        }

        val content = verticalLayout().apply {
            setPadding(0, dp(4), 0, dp(12))
        }

        scroll.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        // LANGUAGE
        val languageContent = verticalLayout()

        addFull(
            languageContent,
            text("Afaan appii filadhu", 13f, palette.secondary, true)
        )

        val spinnerLanguage = android.widget.Spinner(context)

        val languages = listOf(
            "Afaan Oromoo",
            "English",
            "العربية"
        )

        spinnerLanguage.adapter = android.widget.ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            languages
        )

        spinnerLanguage.setSelection(
            when (state.language) {
                "en" -> 1
                "ar" -> 2
                else -> 0
            }
        )

        addFull(languageContent, spinnerLanguage)

        content.addView(
            SettingsAccordionSection.createAccordionSection(
                context,
                palette,
                "🌐 Afaan / Language",
                density,
                true,
                languageContent
            )
        )

        // PRAYER SETTINGS
        val prayerContent = verticalLayout()

        val switchReminder = SettingsUiComponents.createSwitchRow(
            context,
            palette,
            "Yaadachiisa salaataa",
            state.reminderEnabled,
            density
        )

        val switchAdhan = SettingsUiComponents.createSwitchRow(
            context,
            palette,
            "Sagalee Adhaanaa",
            state.adhanEnabled,
            density
        )

        val switchIqama = SettingsUiComponents.createSwitchRow(
            context,
            palette,
            "Yaadachiisa Iqaamaa",
            state.iqamaEnabled,
            density
        )

        addFull(prayerContent, switchReminder)
        addFull(prayerContent, switchAdhan)
        addFull(prayerContent, switchIqama)

        val reminderTiming = SettingsUiComponents.createTimingRow(
            context,
            palette,
            "Daqiiqaa yaadachiisa dura",
            state.reminderMinutes.toString(),
            density
        )

        val iqamaTiming = SettingsUiComponents.createTimingRow(
            context,
            palette,
            "Daqiiqaa Iqaamaa",
            state.iqamaMinutes.toString(),
            density
        )

        addFull(prayerContent, reminderTiming.first)
        addFull(prayerContent, iqamaTiming.first)

        content.addView(
            SettingsAccordionSection.createAccordionSection(
                context,
                palette,
                "🕌 Salaataa fi Yaadachiisa",
                density,
                true,
                prayerContent
            )
        )

        // ZIKR SETTINGS
        val zikrContent = verticalLayout()

        val switchMorningZikr = SettingsUiComponents.createSwitchRow(
            context,
            palette,
            "Zikrii ganamaa",
            state.morningZikrEnabled,
            density
        )

        val switchEveningZikr = SettingsUiComponents.createSwitchRow(
            context,
            palette,
            "Zikrii galgalaa",
            state.eveningZikrEnabled,
            density
        )

        val switchSalawaata = SettingsUiComponents.createSwitchRow(
            context,
            palette,
            "Salawaata",
            true,
            density
        )

        val zikrTiming = SettingsUiComponents.createTimingRow(
            context,
            palette,
            "Yeroo zikrii (daqiiqaa)",
            state.zikrMinutes.toString(),
            density
        )

        addFull(zikrContent, switchMorningZikr)
        addFull(zikrContent, switchEveningZikr)
        addFull(zikrContent, switchSalawaata)
        addFull(zikrContent, zikrTiming.first)

        content.addView(
            SettingsAccordionSection.createAccordionSection(
                context,
                palette,
                "📿 Zikrii fi Salawaata",
                density,
                false,
                zikrContent
            )
        )

        // THEME SETTINGS
        val themeContent = verticalLayout()

        val themeGrid = SettingsUiComponents.createGrid(context, 2)
        themeGrid.tag = state.theme

        val themes = listOf(
            "classic" to "🟢 Classic",
            "midnight" to "🌌 Midnight",
            "royal" to "👑 Royal",
            "slate" to "🌑 Slate",
            "dawn" to "☀ Dawn"
        )

        fun refreshThemeGrid() {
            themeGrid.removeAllViews()

            themes.forEach { item ->
                val selected = themeGrid.tag == item.first

                val themeButton = SettingsUiComponents.createGridButton(
                    context,
                    item.second,
                    if (selected) palette.accent else palette.card,
                    if (selected) Color.WHITE else palette.text,
                    selected,
                    if (selected) palette.accent else palette.border,
                    density
                )

                themeButton.setOnClickListener {
                    themeGrid.tag = item.first
                    refreshThemeGrid()
                }

                themeGrid.addView(
                    themeButton,
                    SettingsUiComponents.gridLp(2, density)
                )
            }
        }

        refreshThemeGrid()
        addFull(themeContent, themeGrid)

        content.addView(
            SettingsAccordionSection.createAccordionSection(
                context,
                palette,
                "🎨 Halluu / Theme",
                density,
                false,
                themeContent
            )
        )

        // NOTIFICATION SOUND
        val soundContent = verticalLayout()

        val soundGrid = SettingsUiComponents.createGrid(context, 2)
        soundGrid.tag = state.notificationSound

        val sounds = listOf(
            "system" to "🔔 System",
            "silent" to "🔕 Silent",
            "adhan" to "🕌 Adhaan"
        )

        fun refreshSoundGrid() {
            soundGrid.removeAllViews()

            sounds.forEach { item ->
                val selected = soundGrid.tag == item.first

                val soundButton = SettingsUiComponents.createGridButton(
                    context,
                    item.second,
                    if (selected) palette.accent else palette.card,
                    if (selected) Color.WHITE else palette.text,
                    selected,
                    if (selected) palette.accent else palette.border,
                    density
                )

                soundButton.setOnClickListener {
                    soundGrid.tag = item.first
                    refreshSoundGrid()
                }

                soundGrid.addView(
                    soundButton,
                    SettingsUiComponents.gridLp(2, density)
                )
            }
        }

        refreshSoundGrid()

        addFull(soundContent, soundGrid)

        val tvSoundHint = text(
            "Sagalee beeksisaa filadhu.",
            12f,
            palette.secondary
        )

        addFull(soundContent, tvSoundHint)

        val btnAzaana = button("🎵 Sagalee Adhaanaa filadhu")

        btnAzaana.setOnClickListener {
            if (onOpenAzaana != null) {
                onOpenAzaana(context)
            } else {
                Toast.makeText(
                    context,
                    "Filannoon sagalee Adhaanaa hin qindaa'in.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        addFull(soundContent, btnAzaana)

        content.addView(
            SettingsAccordionSection.createAccordionSection(
                context,
                palette,
                "🔊 Sagalee / Sound",
                density,
                false,
                soundContent
            )
        )

        // ADHAN OPTIONS
        val adhanContent = verticalLayout()

        val adhanGrid = SettingsUiComponents.createGrid(context, 2)
        adhanGrid.tag = "default"

        val adhanOptions = listOf(
            "default" to "🕌 Default",
            "system" to "🔔 System"
        )

        fun refreshAdhanGrid() {
            adhanGrid.removeAllViews()

            adhanOptions.forEach { item ->
                val selected = adhanGrid.tag == item.first

                val optionButton = SettingsUiComponents.createGridButton(
                    context,
                    item.second,
                    if (selected) palette.accent else palette.card,
                    if (selected) Color.WHITE else palette.text,
                    selected,
                    if (selected) palette.accent else palette.border,
                    density
                )

                optionButton.setOnClickListener {
                    adhanGrid.tag = item.first
                    refreshAdhanGrid()
                }

                adhanGrid.addView(
                    optionButton,
                    SettingsUiComponents.gridLp(2, density)
                )
            }
        }

        refreshAdhanGrid()

        addFull(adhanContent, adhanGrid)

        val btnSalawaata = button("📿 Odeeffannoo Salawaataa")

        btnSalawaata.setOnClickListener {
            Toast.makeText(
                context,
                "Salawaanni qindaa'ina keessatti jira.",
                Toast.LENGTH_SHORT
            ).show()
        }

        addFull(adhanContent, btnSalawaata)

        if (onOpenNearbyMosques != null) {
            val nearbyButton = button("📍 Masjiida naannoo koo")

            nearbyButton.setOnClickListener {
                onOpenNearbyMosques(context)
            }

            addFull(adhanContent, nearbyButton)
        }

        content.addView(
            SettingsAccordionSection.createAccordionSection(
                context,
                palette,
                "🎧 Filannoo Adhaanaa",
                density,
                false,
                adhanContent
            )
        )

        // SAVE BUTTON
        val btnSave = button(
            "💾 QINDAA'INA KUUFI",
            palette.accent,
            Color.WHITE
        )

        addFull(content, btnSave, 10)

        val btnBack = button(
            "↩ GARA DUUBA DEEBI",
            palette.card,
            palette.text
        )

        addFull(content, btnBack)

        btnBack.setOnClickListener {
            onBackClick()
        }

        btnSave.setOnClickListener {
            onSaveClick?.invoke()
        }

        // ROOT SCREEN
        val screen = verticalLayout().apply {
            setBackgroundColor(palette.background)
            setPadding(dp(14), dp(12), dp(14), dp(16))

            addView(
                header,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            addView(
                scroll,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )
        }

        if (autoAnimateOpen) {
            screen.alpha = 0f
            screen.translationY = dp(18).toFloat()

            screen.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(openDuration)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }

        return FuulaQindaainaaViews(
            rootView = screen,
            spinnerLanguage = spinnerLanguage,
            switchReminder = switchReminder,
            switchAdhan = switchAdhan,
            switchIqama = switchIqama,
            switchMorningZikr = switchMorningZikr,
            switchEveningZikr = switchEveningZikr,
            switchSalawaata = switchSalawaata,
            btnAzaana = btnAzaana,
            btnSalawaata = btnSalawaata,
            editReminderMinutes = reminderTiming.second,
            editIqamaMinutes = iqamaTiming.second,
            editZikrMinutes = zikrTiming.second,
            themeGrid = themeGrid,
            soundGrid = soundGrid,
            adhanGrid = adhanGrid,
            tvSoundHint = tvSoundHint,
            btnSave = btnSave,
            btnBack = btnBack,
            btnCloseTop = closeButton
        )
    }
}
