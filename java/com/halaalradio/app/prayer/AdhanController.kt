package com.halaalradio.app.prayer

import android.content.Context

object AdhanController {

    private const val PREFS = "adhan_settings"
    private const val KEY_ENABLED = "adhan_enabled"

    fun isEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()

        if (!enabled) {
            stopNow(context)
        }
    }

    fun stopNow(context: Context) {
        PrayerAlarmReceiver.stopAdhanService(context)
    }
}
