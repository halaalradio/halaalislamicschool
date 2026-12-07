package com.halaalradio.app.qindaaina

import android.content.Context
import android.view.View
import android.widget.*
import androidx.appcompat.widget.SwitchCompat
import com.halaalradio.app.qindaaina.components.SettingsTheme
import com.halaalradio.app.qindaaina.components.SettingsScreenBuilder
import com.halaalradio.app.qindaaina.components.SettingsNavigation
import com.halaalradio.app.qindaaina.components.SettingsUiComponents

class FuulaQindaainaaViews(
    val rootView: View,
    val spinnerLanguage: Spinner,
    val switchReminder: SwitchCompat,
    val switchAdhan: SwitchCompat,
    val switchIqama: SwitchCompat,
    val switchMorningZikr: SwitchCompat,
    val switchEveningZikr: SwitchCompat,
    val switchSalawaata: SwitchCompat,
    val btnAzaana: Button,
    val btnSalawaata: Button,
    val editReminderMinutes: EditText,
    val editIqamaMinutes: EditText,
    val editZikrMinutes: EditText,
    val themeGrid: GridLayout,
    val soundGrid: GridLayout,
    val adhanGrid: GridLayout,
    val tvSoundHint: TextView,
    val btnSave: Button,
    val btnBack: Button,
    val btnCloseTop: Button
)

object FuulaQindaainaa {

    data class Palette(
        val background: Int,
        val card: Int,
        val accent: Int,
        val text: Int,
        val secondary: Int,
        val border: Int
    )

    fun paletteFor(theme: String) = SettingsTheme.paletteFor(theme)

    fun themeColor(theme: String) = SettingsTheme.themeColor(theme)

    fun themeTextColor(theme: String) = SettingsTheme.themeTextColor(theme)

    fun openScreen(
        context: Context,
        currentLang: String,
        setContentView: (View) -> Unit,
        onCloseToHome: () -> Unit,
        onLanguageChanged: (String) -> Unit,
        onOpenAzaana: ((Context) -> Unit)? = null,
        onOpenNearbyMosques: ((Context) -> Unit)? = null
    ) {
        val prefs = context.getSharedPreferences(
            SettingsPreferences.PREFS_APP_SETTINGS,
            Context.MODE_PRIVATE
        )

        val theme = prefs.getString(
            "theme",
            SettingsPreferences.THEME_CLASSIC
        ) ?: SettingsPreferences.THEME_CLASSIC

        val state = SettingsState(
            language = currentLang,
            reminderEnabled = prefs.getBoolean("reminder_enabled", true),
            adhanEnabled = prefs.getBoolean("adhan_enabled", true),
            iqamaEnabled = prefs.getBoolean("iqama_enabled", false),
            morningZikrEnabled = prefs.getBoolean("morning_zikr_enabled", true),
            eveningZikrEnabled = prefs.getBoolean("evening_zikr_enabled", true),
            reminderMinutes = prefs.getInt("reminder_minutes", 20),
            iqamaMinutes = prefs.getInt("iqama_minutes", 10),
            zikrMinutes = prefs.getInt("zikr_minutes", 60)
        )

        val views = SettingsScreenBuilder.build(
            context = context,
            palette = paletteFor(theme),
            state = state,
            onBackClick = onCloseToHome,
            onOpenAzaana = onOpenAzaana,
            onOpenNearbyMosques = onOpenNearbyMosques,
            onSaveClick = {}
        )

        val selectedLanguage = {
            when (views.spinnerLanguage.selectedItemPosition) {
                1 -> SettingsPreferences.LANG_ENGLISH
                2 -> SettingsPreferences.LANG_ARABIC
                else -> SettingsPreferences.LANG_OROMO
            }
        }

        views.btnSave.setOnClickListener {
            val lang = selectedLanguage()

            prefs.edit()
                .putString(SettingsPreferences.KEY_LANGUAGE, lang)
                .putBoolean("reminder_enabled", views.switchReminder.isChecked)
                .putBoolean("adhan_enabled", views.switchAdhan.isChecked)
                .putBoolean("iqama_enabled", views.switchIqama.isChecked)
                .putBoolean("morning_zikr_enabled", views.switchMorningZikr.isChecked)
                .putBoolean("evening_zikr_enabled", views.switchEveningZikr.isChecked)
                .putInt(
                    "reminder_minutes",
                    views.editReminderMinutes.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 20
                )
                .putInt(
                    "iqama_minutes",
                    views.editIqamaMinutes.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 10
                )
                .putInt(
                    "zikr_minutes",
                    views.editZikrMinutes.text.toString().toIntOrNull()?.coerceAtLeast(1) ?: 60
                )
                .apply()

            Toast.makeText(
                context,
                when (lang) {
                    SettingsPreferences.LANG_ENGLISH -> "Settings saved"
                    SettingsPreferences.LANG_ARABIC -> "تم حفظ الإعدادات"
                    else -> "Qindaa'inni kuufameera"
                },
                Toast.LENGTH_SHORT
            ).show()

            if (lang != currentLang) {
                onLanguageChanged(lang)
            } else {
                onCloseToHome()
            }
        }

        views.btnBack.setOnClickListener { onCloseToHome() }
        views.btnCloseTop.setOnClickListener { onCloseToHome() }

        setContentView(views.rootView)
    }

    fun build(
        context: Context,
        palette: Palette,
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
        return SettingsScreenBuilder.build(
            context = context,
            palette = palette,
            state = state,
            autoAnimateOpen = autoAnimateOpen,
            openDuration = openDuration,
            itemStepDelay = itemStepDelay,
            itemAnimDuration = itemAnimDuration,
            onBackClick = onBackClick,
            onOpenAzaana = onOpenAzaana,
            onOpenNearbyMosques = onOpenNearbyMosques,
            onSaveClick = onSaveClick
        )
    }

    fun createGridButton(
        context: Context,
        label: String,
        bgColor: Int,
        textColor: Int,
        selected: Boolean = false,
        borderColor: Int = android.graphics.Color.TRANSPARENT,
        density: Float = context.resources.displayMetrics.density
    ) = SettingsUiComponents.createGridButton(
        context, label, bgColor, textColor, selected, borderColor, density
    )

    fun gridLp(columnCount: Int, density: Float) =
        SettingsUiComponents.gridLp(columnCount, density)
}