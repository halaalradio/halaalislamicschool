package com.halaalradio.app.prayer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

// ============================================================
// BOOT / TIME / TIMEZONE RECEIVER
// ============================================================

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isRelevant = when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED -> true
            else -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
                } else {
                    false
                }
            }
        }

        if (isRelevant) {
            DailyRescheduler.request(context.applicationContext)
        }
    }
}

// ============================================================
// DAILY PRAYER ALARM RESCHEDULER
// ============================================================

class DailyRescheduler : BroadcastReceiver() {

    companion object {

        const val REQUEST_REMINDER_BASE = 1000
        const val REQUEST_ADHAN_BASE = 2000
        const val REQUEST_IQAMA_BASE = 3000
        const val REQUEST_ZIKR_BASE = 4000
        const val REQUEST_LEYLI_ADHAN = 5001
        const val DAILY_RESCHEDULE_REQUEST = 9001

        private val LEGACY_MAIN_ADHAN_REQUEST_CODES = intArrayOf(8001, 8002, 8003, 8004, 8005)

        const val ACTION_ADHAN = PrayerAlarmReceiver.ACTION_ADHAN
        const val ACTION_REMINDER = PrayerAlarmReceiver.ACTION_REMINDER
        const val ACTION_IQAMA = PrayerAlarmReceiver.ACTION_IQAMA
        const val ACTION_ZIKR = PrayerAlarmReceiver.ACTION_ZIKR

        const val ACTION_RESCHEDULE_NOW = "com.halaalradio.app.RESCHEDULE_NOW"
        private const val ACTION_RESCHEDULE_PRAYER_ALARMS = "com.halaalradio.app.RESCHEDULE_PRAYER_ALARMS"

        private const val PREFS_NAME = "prayer_audio_settings"
        private const val LOCATION_PREFS = "location"

        private const val KEY_LAT = "lat"
        private const val KEY_LON = "lon"

        private const val KEY_REMINDER_PREFIX = "reminder_"
        private const val KEY_ADHAN_PREFIX = "adhan_"
        private const val KEY_IQAMA_PREFIX = "iqama_"

        private const val KEY_ZIKR_MORNING = "zikr_morning"
        private const val KEY_ZIKR_EVENING = "zikr_evening"
        private const val KEY_LEYLI_ADHAN = "leyli_adhan"

        private const val KEY_REMINDER_MINUTES = "reminder_minutes"
        private const val KEY_IQAMA_MINUTES = "iqama_minutes"
        private const val KEY_ZIKR_MINUTES = "zikr_minutes"

        private const val DEFAULT_REMINDER_MINUTES = 10
        private const val DEFAULT_IQAMA_MINUTES = 15
        private const val DEFAULT_ZIKR_MINUTES = 20

        private const val DEFAULT_LATITUDE = 8.54
        private const val DEFAULT_LONGITUDE = 39.27

        private const val ASSET_FAJR_ADHAN = "azaan_sound/fajr_adhan.mp3"
        private const val ASSET_DHUHR_ADHAN = "azaan_sound/dhuhr_adhan.mp3"
        private const val ASSET_ASR_ADHAN = "azaan_sound/asr_adhan.mp3"
        private const val ASSET_MAGHRIB_ADHAN = "azaan_sound/maghrib_adhan.mp3"
        private const val ASSET_ISHA_ADHAN = "azaan_sound/isha_adhan.mp3"
        private const val ASSET_LEYLI_ADHAN = "azaan_sound/leylii_adhan.mp3"
        private const val ASSET_IQAMA = "azaan_sound/iqaamatussalaat.mp3"
        private const val ASSET_ZIKR_MORNING = "azaan_sound/zikrii_ganamaa.mp3"
        private const val ASSET_ZIKR_EVENING = "azaan_sound/zikrii_galgalaa.mp3"
        private const val ASSET_REMINDER_SUBHII = "azaan_sound/yaadachiisa_subhii.mp3"
        private const val ASSET_REMINDER_ZUHRII = "azaan_sound/yaadachiisa_zuhrii.mp3"
        private const val ASSET_REMINDER_ASRII = "azaan_sound/asr_reminder.mp3"
        private const val ASSET_REMINDER_MAGHRIB = "azaan_sound/yaadachiisa_maghriibaa.mp3"
        private const val ASSET_REMINDER_ISHAA = "azaan_sound/yaadachiisa_ishaa.mp3"

        fun request(context: Context) {
            val appContext = context.applicationContext
            try {
                DailyRescheduler().schedulePrayerAlarmsInternal(appContext)
            } catch (_: Exception) {
            }
        }

        fun saveLocation(context: Context, latitude: Double, longitude: Double) {
            if (!latitude.isFinite() || !longitude.isFinite()) return
            context.applicationContext
                .getSharedPreferences(LOCATION_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAT, latitude.toString())
                .putString(KEY_LON, longitude.toString())
                .apply()
            request(context)
        }

        private fun readCoordinate(
            prefs: SharedPreferences,
            key: String,
            defaultValue: Double
        ): Double {
            val value: Any? = try {
                prefs.all[key]
            } catch (_: Exception) {
                null
            }
            val number = when (value) {
                is String -> value.toDoubleOrNull()
                is Number -> value.toDouble()
                else -> null
            }
            return number?.takeIf { it.isFinite() } ?: defaultValue
        }

        fun setAdhanEnabled(context: Context, prayer: String, enabled: Boolean) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ADHAN_PREFIX + normalizePrayer(prayer), enabled).apply()
            request(context)
        }

        fun setReminderEnabled(context: Context, prayer: String, enabled: Boolean) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_REMINDER_PREFIX + normalizePrayer(prayer), enabled).apply()
            request(context)
        }

        fun setIqamaEnabled(context: Context, prayer: String, enabled: Boolean) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_IQAMA_PREFIX + normalizePrayer(prayer), enabled).apply()
            request(context)
        }

        fun setMorningZikrEnabled(context: Context, enabled: Boolean) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ZIKR_MORNING, enabled).apply()
            request(context)
        }

        fun setEveningZikrEnabled(context: Context, enabled: Boolean) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_ZIKR_EVENING, enabled).apply()
            request(context)
        }

        fun setLeyliAdhanEnabled(context: Context, enabled: Boolean) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_LEYLI_ADHAN, enabled).apply()
            request(context)
        }

        fun setReminderMinutes(context: Context, minutes: Int) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_REMINDER_MINUTES, minutes.coerceAtLeast(0)).apply()
            request(context)
        }

        fun setIqamaMinutes(context: Context, minutes: Int) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_IQAMA_MINUTES, minutes.coerceAtLeast(0)).apply()
            request(context)
        }

        fun setZikrMinutes(context: Context, minutes: Int) {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_ZIKR_MINUTES, minutes.coerceAtLeast(0)).apply()
            request(context)
        }

        fun getReminderMinutes(context: Context): Int =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_REMINDER_MINUTES, DEFAULT_REMINDER_MINUTES).coerceAtLeast(0)

        fun getIqamaMinutes(context: Context): Int =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_IQAMA_MINUTES, DEFAULT_IQAMA_MINUTES).coerceAtLeast(0)

        fun getZikrMinutes(context: Context): Int =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_ZIKR_MINUTES, DEFAULT_ZIKR_MINUTES).coerceAtLeast(0)

        fun normalizePrayer(prayer: String): String {
            return prayer.trim().lowercase(Locale.ROOT)
                .replace(" ", "").replace("'", "").replace("’", "")
        }

        fun isEnabled(context: Context, action: String, prayer: String): Boolean {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val name = normalizePrayer(prayer)
            return when (action) {
                ACTION_ADHAN -> AdhanController.isEnabled(context) && prefs.getBoolean(KEY_ADHAN_PREFIX + name, true)
                ACTION_REMINDER -> prefs.getBoolean(KEY_REMINDER_PREFIX + name, true)
                ACTION_IQAMA -> prefs.getBoolean(KEY_IQAMA_PREFIX + name, true)
                else -> false
            }
        }

        fun setEnabled(context: Context, action: String, prayer: String, enabled: Boolean) {
            when (action) {
                ACTION_ADHAN -> setAdhanEnabled(context, prayer, enabled)
                ACTION_REMINDER -> setReminderEnabled(context, prayer, enabled)
                ACTION_IQAMA -> setIqamaEnabled(context, prayer, enabled)
            }
        }

        private fun isMorningZikrEnabled(context: Context): Boolean =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ZIKR_MORNING, true)

        private fun isEveningZikrEnabled(context: Context): Boolean =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_ZIKR_EVENING, true)

        fun isLeyliAdhanEnabled(context: Context): Boolean =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_LEYLI_ADHAN, true)
    }

    override fun onReceive(context: Context, intent: Intent?) {
        schedulePrayerAlarmsInternal(context.applicationContext)
    }

    private data class PrayerAudioItem(
        val prayer: String,
        val time: Calendar,
        val adhanAsset: String,
        val index: Int
    )

    private fun clearLegacyMainAlarms(context: Context) {
        LEGACY_MAIN_ADHAN_REQUEST_CODES.forEach { legacyCode ->
            PrayerAlarmScheduler.cancelAlarm(context, legacyCode)
        }
    }

    private fun schedulePrayerAlarmsInternal(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        clearLegacyMainAlarms(context)

        val locationPrefs = context.getSharedPreferences(LOCATION_PREFS, Context.MODE_PRIVATE)
        val latitude = readCoordinate(locationPrefs, KEY_LAT, DEFAULT_LATITUDE)
        val longitude = readCoordinate(locationPrefs, KEY_LON, DEFAULT_LONGITUDE)

        val now = Calendar.getInstance()

        val today = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val tomorrowDate = (today.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }

        fun timezoneFor(date: Calendar): Double {
            return TimeZone.getDefault().getOffset(date.timeInMillis) / 3_600_000.0
        }

        val todayTimes = PrayerCalculator.calculate(
            latitude = latitude,
            longitude = longitude,
            timezone = timezoneFor(today),
            date = today
        )

        val tomorrowPrayerTimes = PrayerCalculator.calculate(
            latitude = latitude,
            longitude = longitude,
            timezone = timezoneFor(tomorrowDate),
            date = tomorrowDate
        )

        val tomorrowPrayerMap: Map<String, Calendar> = mapOf(
            "subhii" to tomorrowPrayerTimes.subhii,
            "zuhrii" to tomorrowPrayerTimes.zuhrii,
            "asrii" to tomorrowPrayerTimes.asrii,
            "maghrib" to tomorrowPrayerTimes.maghrib,
            "ishaa" to tomorrowPrayerTimes.ishaa
        )

        val todayPrayers = listOf(
            PrayerAudioItem("subhii", todayTimes.subhii, ASSET_FAJR_ADHAN, 0),
            PrayerAudioItem("zuhrii", todayTimes.zuhrii, ASSET_DHUHR_ADHAN, 1),
            PrayerAudioItem("asrii", todayTimes.asrii, ASSET_ASR_ADHAN, 2),
            PrayerAudioItem("maghrib", todayTimes.maghrib, ASSET_MAGHRIB_ADHAN, 3),
            PrayerAudioItem("ishaa", todayTimes.ishaa, ASSET_ISHA_ADHAN, 4)
        )

        todayPrayers.forEach { item ->
            val targetTime = if (item.time.timeInMillis > now.timeInMillis) {
                item.time
            } else {
                tomorrowPrayerMap[item.prayer] ?: item.time
            }

            schedulePrayer(
                context = context,
                alarmManager = alarmManager,
                prayer = item.prayer,
                prayerTime = targetTime,
                adhanAsset = item.adhanAsset,
                index = item.index
            )
        }

        // Morning Zikr
        val morningPrayer = if (todayTimes.subhii.timeInMillis > now.timeInMillis) {
            todayTimes.subhii
        } else {
            tomorrowPrayerMap["subhii"] ?: tomorrowPrayerTimes.subhii
        }

        if (isMorningZikrEnabled(context)) {
            scheduleZikr(context, alarmManager, morningPrayer, "ganamaa", ASSET_ZIKR_MORNING, REQUEST_ZIKR_BASE)
        } else {
            cancelAlarm(context, alarmManager, REQUEST_ZIKR_BASE)
        }

        // Evening Zikr
        val eveningPrayer = if (todayTimes.asrii.timeInMillis > now.timeInMillis) {
            todayTimes.asrii
        } else {
            tomorrowPrayerMap["asrii"] ?: tomorrowPrayerTimes.asrii
        }

        if (isEveningZikrEnabled(context)) {
            scheduleZikr(context, alarmManager, eveningPrayer, "galgalaa", ASSET_ZIKR_EVENING, REQUEST_ZIKR_BASE + 1)
        } else {
            cancelAlarm(context, alarmManager, REQUEST_ZIKR_BASE + 1)
        }

        // Leylii Adhan (Last third of night: 1/3 before next Subhii)
        val todayLeylii = calculateLeyliiTime(todayTimes.maghrib, tomorrowPrayerTimes.subhii)
        val yesterdayDate = (today.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val yesterdayTimes = PrayerCalculator.calculate(
            latitude = latitude,
            longitude = longitude,
            timezone = timezoneFor(yesterdayDate),
            date = yesterdayDate
        )
        val currentNightLeylii = calculateLeyliiTime(yesterdayTimes.maghrib, todayTimes.subhii)
        val leyliiTarget = when {
            currentNightLeylii.timeInMillis > now.timeInMillis -> currentNightLeylii
            todayLeylii.timeInMillis > now.timeInMillis -> todayLeylii
            else -> currentNightLeylii
        }

        if (AdhanController.isEnabled(context) && isLeyliAdhanEnabled(context)) {
            scheduleAlarm(
                context = context,
                alarmManager = alarmManager,
                triggerAtMillis = leyliiTarget.timeInMillis,
                requestCode = REQUEST_LEYLI_ADHAN,
                action = ACTION_ADHAN,
                prayer = "leylii",
                assetPath = ASSET_LEYLI_ADHAN
            )
        } else {
            cancelAlarm(context, alarmManager, REQUEST_LEYLI_ADHAN)
        }

        scheduleDailyReschedule(context, alarmManager, tomorrowDate)
    }

    private fun calculateLeyliiTime(maghrib: Calendar, nextSubhii: Calendar): Calendar {
        val fajrTarget = (nextSubhii.clone() as Calendar).apply {
            while (timeInMillis <= maghrib.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val nightMillis = (fajrTarget.timeInMillis - maghrib.timeInMillis).coerceAtLeast(0L)
        val lastThirdMillis = fajrTarget.timeInMillis - (nightMillis / 3L)
        return Calendar.getInstance().apply {
            timeInMillis = lastThirdMillis
        }
    }

    private fun schedulePrayer(
        context: Context,
        alarmManager: AlarmManager,
        prayer: String,
        prayerTime: Calendar,
        adhanAsset: String,
        index: Int
    ) {
        val reminderMinutes = getReminderMinutes(context)
        val iqamaMinutes = getIqamaMinutes(context)

        if (isEnabled(context, ACTION_ADHAN, prayer)) {
            scheduleAlarm(
                context,
                alarmManager,
                prayerTime.timeInMillis,
                REQUEST_ADHAN_BASE + index,
                ACTION_ADHAN,
                prayer,
                adhanAsset
            )
        } else {
            cancelAlarm(context, alarmManager, REQUEST_ADHAN_BASE + index)
        }

        if (isEnabled(context, ACTION_REMINDER, prayer)) {
            val reminderTime = (prayerTime.clone() as Calendar).apply {
                add(Calendar.MINUTE, -reminderMinutes)
            }
            scheduleAlarm(
                context,
                alarmManager,
                reminderTime.timeInMillis,
                REQUEST_REMINDER_BASE + index,
                ACTION_REMINDER,
                prayer,
                reminderAsset(prayer)
            )
        } else {
            cancelAlarm(context, alarmManager, REQUEST_REMINDER_BASE + index)
        }

        if (isEnabled(context, ACTION_IQAMA, prayer)) {
            val iqamaTime = (prayerTime.clone() as Calendar).apply {
                add(Calendar.MINUTE, iqamaMinutes)
            }
            scheduleAlarm(
                context,
                alarmManager,
                iqamaTime.timeInMillis,
                REQUEST_IQAMA_BASE + index,
                ACTION_IQAMA,
                prayer,
                ASSET_IQAMA
            )
        } else {
            cancelAlarm(context, alarmManager, REQUEST_IQAMA_BASE + index)
        }
    }

    private fun reminderAsset(prayer: String): String {
        return when (normalizePrayer(prayer)) {
            "subhii" -> ASSET_REMINDER_SUBHII
            "zuhrii" -> ASSET_REMINDER_ZUHRII
            "asrii" -> ASSET_REMINDER_ASRII
            "maghrib" -> ASSET_REMINDER_MAGHRIB
            "ishaa" -> ASSET_REMINDER_ISHAA
            else -> ASSET_REMINDER_ASRII
        }
    }

    private fun scheduleZikr(
        context: Context,
        alarmManager: AlarmManager,
        prayerTime: Calendar,
        prayer: String,
        assetPath: String,
        requestCode: Int
    ) {
        val zikrTime = (prayerTime.clone() as Calendar).apply {
            add(Calendar.MINUTE, getZikrMinutes(context))
        }
        scheduleAlarm(context, alarmManager, zikrTime.timeInMillis, requestCode, ACTION_ZIKR, prayer, assetPath)
    }

    private fun scheduleAlarm(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        requestCode: Int,
        action: String,
        prayer: String,
        assetPath: String
    ) {
        if (triggerAtMillis <= System.currentTimeMillis()) {
            cancelAlarm(context, alarmManager, requestCode)
            return
        }

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_ACTION, action)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER, prayer)
            putExtra(PrayerAlarmReceiver.EXTRA_ASSET, assetPath)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setAlarmSafely(alarmManager, triggerAtMillis, pendingIntent)
    }

    private fun cancelAlarm(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun scheduleDailyReschedule(
        context: Context,
        alarmManager: AlarmManager,
        tomorrow: Calendar
    ) {
        val trigger = (tomorrow.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val intent = Intent(context, DailyRescheduler::class.java).apply {
            action = ACTION_RESCHEDULE_PRAYER_ALARMS
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_RESCHEDULE_REQUEST,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setAlarmSafely(alarmManager, trigger.timeInMillis, pendingIntent)
    }

    private fun setAlarmSafely(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, pendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: Exception) {
            }
        } catch (_: Exception) {
        }
    }
}
