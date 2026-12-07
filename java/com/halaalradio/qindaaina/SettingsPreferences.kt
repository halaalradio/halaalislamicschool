package com.halaalradio.app.qindaaina

import android.content.Context
import com.halaalradio.app.prayer.AdhanController
import com.halaalradio.app.prayer.DailyRescheduler

data class SettingsState(
    val language: String = SettingsPreferences.LANG_OROMO,
    val theme: String = SettingsPreferences.THEME_ROYAL,
    val notificationSound: String = "system",
    val customAdhanUri: String? = null,
    val reminderEnabled: Boolean = true,
    val adhanEnabled: Boolean = true,
    val iqamaEnabled: Boolean = true,
    val morningZikrEnabled: Boolean = true,
    val eveningZikrEnabled: Boolean = true,
    val reminderMinutes: Int = 10,
    val iqamaMinutes: Int = 15,
    val zikrMinutes: Int = 20
)

object SettingsPreferences {

    const val PREFS_APP_SETTINGS = "app_settings"
    const val PREFS_PRAYER_AUDIO = "prayer_audio_settings"

    const val KEY_LANGUAGE = "app_language"
    const val KEY_THEME = "app_theme"
    const val KEY_NOTIFICATION_SOUND = "notification_sound"
    const val KEY_CUSTOM_ADHAN_URI = "custom_adhan_uri"

    const val LANG_OROMO = "om"
    const val LANG_ENGLISH = "en"
    const val LANG_ARABIC = "ar"

    const val THEME_CLASSIC = "classic"
    const val THEME_MIDNIGHT = "midnight"
    const val THEME_ROYAL = "royal"
    const val THEME_SLATE = "slate"
    const val THEME_DAWN = "dawn"

    private val ALL_PRAYERS = listOf("subhii", "zuhrii", "asrii", "maghrib", "ishaa")

    fun load(context: Context): SettingsState {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_APP_SETTINGS, Context.MODE_PRIVATE)
        val prayerPrefs = appContext.getSharedPreferences(PREFS_PRAYER_AUDIO, Context.MODE_PRIVATE)

        return SettingsState(
            language = prefs.getString(KEY_LANGUAGE, LANG_OROMO) ?: LANG_OROMO,
            theme = prefs.getString(KEY_THEME, THEME_ROYAL) ?: THEME_ROYAL,
            notificationSound = prefs.getString(KEY_NOTIFICATION_SOUND, "system") ?: "system",
            customAdhanUri = prefs.getString(KEY_CUSTOM_ADHAN_URI, null),
            reminderEnabled = prefs.getBoolean(
                "reminder_enabled",
                prayerPrefs.getBoolean("reminder_subhii", true)
            ),
            adhanEnabled = AdhanController.isEnabled(appContext),
            iqamaEnabled = prefs.getBoolean(
                "iqama_enabled",
                prayerPrefs.getBoolean("iqama_subhii", true)
            ),
            morningZikrEnabled = prefs.getBoolean(
                "zikr_morning_enabled",
                prayerPrefs.getBoolean("zikr_morning", true)
            ),
            eveningZikrEnabled = prefs.getBoolean(
                "zikr_evening_enabled",
                prayerPrefs.getBoolean("zikr_evening", true)
            ),
            reminderMinutes = prefs.getInt(
                "reminder_minutes",
                prayerPrefs.getInt("reminder_minutes", 10)
            ).coerceIn(1, 120),
            iqamaMinutes = prefs.getInt(
                "iqama_minutes",
                prayerPrefs.getInt("iqama_minutes", 15)
            ).coerceIn(1, 120),
            zikrMinutes = prefs.getInt(
                "zikr_minutes",
                prayerPrefs.getInt("zikr_minutes", 20)
            ).coerceIn(1, 120)
        )
    }

    fun saveAndReschedule(context: Context, state: SettingsState) {
        val appContext = context.applicationContext
        val remMin = state.reminderMinutes.coerceIn(1, 120)
        val iqMin = state.iqamaMinutes.coerceIn(1, 120)
        val zikMin = state.zikrMinutes.coerceIn(1, 120)

        appContext.getSharedPreferences(PREFS_APP_SETTINGS, Context.MODE_PRIVATE).edit()
            .putString(KEY_LANGUAGE, state.language)
            .putString(KEY_THEME, state.theme)
            .putString(KEY_NOTIFICATION_SOUND, state.notificationSound)
            .putString(KEY_CUSTOM_ADHAN_URI, state.customAdhanUri)
            .putBoolean("reminder_enabled", state.reminderEnabled)
            .putBoolean("adhan_enabled", state.adhanEnabled)
            .putBoolean("iqama_enabled", state.iqamaEnabled)
            .putBoolean("zikr_morning_enabled", state.morningZikrEnabled)
            .putBoolean("zikr_evening_enabled", state.eveningZikrEnabled)
            .putInt("reminder_minutes", remMin)
            .putInt("iqama_minutes", iqMin)
            .putInt("zikr_minutes", zikMin)
            .apply()

        appContext.getSharedPreferences(PREFS_PRAYER_AUDIO, Context.MODE_PRIVATE).edit().apply {
            ALL_PRAYERS.forEach { prayer ->
                putBoolean("adhan_$prayer", state.adhanEnabled)
                putBoolean("reminder_$prayer", state.reminderEnabled)
                putBoolean("iqama_$prayer", state.iqamaEnabled)
            }
            putBoolean("zikr_morning", state.morningZikrEnabled)
            putBoolean("zikr_evening", state.eveningZikrEnabled)
            putInt("reminder_minutes", remMin)
            putInt("iqama_minutes", iqMin)
            putInt("zikr_minutes", zikMin)
            apply()
        }

        AdhanController.setEnabled(appContext, state.adhanEnabled)
        DailyRescheduler.request(appContext)
    }
}
