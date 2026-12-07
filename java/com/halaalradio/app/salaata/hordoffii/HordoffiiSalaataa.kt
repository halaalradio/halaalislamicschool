
package com.halaalradio.app.salaata.hordoffii

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.app.NotificationCompat
import com.halaalradio.app.R
import com.halaalradio.app.screens.MainActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HordoffiiSalaataa {

    private const val PREFS_NAME = "halaal_radio_hordoffii_salaataa"

    private const val CHANNEL_ID_TRACKER =
        "halaal_radio_salaata_tracker_channel"

    private const val CHANNEL_ID_UPCOMING =
        "halaal_radio_salaata_upcoming_channel"

    private const val NOTIFICATION_ID_TRACKER = 4001
    private const val NOTIFICATION_ID_UPCOMING = 4002

    val PRAYER_ORDER = listOf(
        "subhii",
        "zuhrii",
        "asrii",
        "maghrib",
        "ishaa"
    )

    private fun todayKey(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
        ).format(Date())
    }

    private fun keyFor(
        prayerKey: String,
        dateKey: String = todayKey()
    ): String {
        return "${dateKey}_${prayerKey.lowercase(Locale.US)}"
    }

    // Salaata raawwatame kuusuu
    fun setPrayerCompleted(
        context: Context,
        prayerKey: String,
        completed: Boolean,
        dateKey: String = todayKey()
    ) {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        prefs.edit()
            .putBoolean(
                keyFor(prayerKey, dateKey),
                completed
            )
            .apply()
    }

    // Salaata raawwatame mirkaneessuu
    fun isPrayerCompleted(
        context: Context,
        prayerKey: String,
        dateKey: String = todayKey()
    ): Boolean {

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return prefs.getBoolean(
            keyFor(prayerKey, dateKey),
            false
        )
    }

    // Haala salaata guyyaa
    fun getTodayStatuses(
        context: Context
    ): Map<String, Boolean> {

        val dateKey = todayKey()

        return PRAYER_ORDER.associateWith { key ->
            isPrayerCompleted(context, key, dateKey)
        }
    }

    // Salaata hin mallatteeffamne argachuu
    fun getUnmarkedPrayersToday(
        context: Context
    ): List<String> {

        val dateKey = todayKey()

        return PRAYER_ORDER.filter { key ->
            !isPrayerCompleted(context, key, dateKey)
        }
    }

    // ==========================================
    // FULL SCREEN PRAYER TRACKER
    // ==========================================

    fun showDialog(
        context: Context,
        currentLang: String = "om",
        localizePrayer: (String) -> String = { it }
    ) {

        val density = context.resources.displayMetrics.density

        fun dp(v: Int): Int {
            return (v * density).toInt()
        }

        fun tr(
            om: String,
            en: String,
            ar: String
        ): String {
            return when (currentLang) {
                "en" -> en
                "ar" -> ar
                else -> om
            }
        }

        // Fuula guddaa
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                dp(22),
                dp(25),
                dp(22),
                dp(16)
            )

            setBackgroundColor(Color.WHITE)
        }

        val checkBoxes = mutableMapOf<String, CheckBox>()

        // Mallattoo masjiidaa
        val icon = TextView(context).apply {
            text = "🕌"
            textSize = 48f
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
        }

        container.addView(
            icon,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(85)
            )
        )

        // Mata duree
        val title = TextView(context).apply {

            text = tr(
                "Hordoffii Salaataa Guyyaa",
                "Daily Prayer Tracker",
                "متابعة الصلوات اليومية"
            )

            textSize = 24f

            setTextColor(
                Color.rgb(0, 77, 37)
            )

            setTypeface(
                null,
                Typeface.BOLD
            )

            gravity = Gravity.CENTER

            setPadding(
                dp(5),
                dp(10),
                dp(5),
                dp(20)
            )
        }

        container.addView(title)

        // Sarara warqee
        val divider = View(context).apply {
            setBackgroundColor(
                Color.rgb(190, 155, 48)
            )
        }

        container.addView(
            divider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(2)
            )
        )

        // Ergaa
        val message = TextView(context).apply {

            text = tr(
                "Salaata salaatte mallatteessi (fkn Subhii salaattee?):",
                "Check the prayers you have completed today:",
                "حدد الصلوات التي أديتها اليوم:"
            )

            textSize = 18f

            setTextColor(
                Color.rgb(45, 45, 45)
            )

            setPadding(
                dp(5),
                dp(25),
                dp(5),
                dp(20)
            )
        }

        container.addView(message)

        // Salaata shanan
        PRAYER_ORDER.forEach { prayerKey ->

            val cb = CheckBox(context).apply {

                text = localizePrayer(prayerKey)

                textSize = 19f

                setTextColor(
                    Color.rgb(0, 65, 35)
                )

                isChecked = isPrayerCompleted(
                    context,
                    prayerKey
                )

                setPadding(
                    dp(8),
                    dp(10),
                    dp(8),
                    dp(10)
                )

                buttonTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.rgb(0, 110, 60)
                    )
            }

            checkBoxes[prayerKey] = cb

            container.addView(
                cb,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(65)
                )
            )
        }

        // Iddoo duwwaa
        val spacer = View(context)

        container.addView(
            spacer,
            LinearLayout.LayoutParams(
                1,
                0,
                1f
            )
        )

        // Sarara jalaa
        val bottomDivider = View(context).apply {
            setBackgroundColor(
                Color.rgb(190, 155, 48)
            )
        }

        container.addView(
            bottomDivider,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(2)
            )
        )

        // Qabduuwwan
        val buttons = LinearLayout(context).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.END

            setPadding(
                0,
                dp(15),
                0,
                dp(5)
            )
        }

        val closeButton = Button(context).apply {
            text = tr(
                "Cufi",
                "Close",
                "إغلاق"
            )
        }

        val saveButton = Button(context).apply {
            text = tr(
                "Kuusi",
                "Save",
                "حفظ"
            )
        }

        buttons.addView(closeButton)

        buttons.addView(saveButton)

        container.addView(buttons)

        // Dialog ijaaruu
        val dialog = AlertDialog.Builder(context)
            .setView(container, 0, 0, 0, 0)
            .create()

        // Cufi
        closeButton.setOnClickListener {
            dialog.dismiss()
        }

        // Kuusi
        saveButton.setOnClickListener {

            checkBoxes.forEach { (key, cb) ->

                setPrayerCompleted(
                    context,
                    key,
                    cb.isChecked
                )
            }

            Toast.makeText(
                context,
                tr(
                    "Hordoffiin salaataa kuufameera",
                    "Prayer tracker saved",
                    "تم حفظ متابعة الصلاة"
                ),
                Toast.LENGTH_SHORT
            ).show()

            dialog.dismiss()
        }

        // Fuula banuu
        dialog.show()

        // Screen guutuu
        dialog.window?.apply {

            setBackgroundDrawable(
                ColorDrawable(Color.WHITE)
            )

            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )

            addFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND
            )

            attributes = attributes.apply {
                dimAmount = 0.55f
            }
        }
    }

    // ==========================================
    // NOTIFICATION CHANNELS
    // ==========================================

    fun ensureChannels(context: Context) {

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as? NotificationManager ?: return

        val trackerChannel = NotificationChannel(
            CHANNEL_ID_TRACKER,
            "Hordoffii Salaataa",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {

            description =
                "Gaaffii fi hordoffii salaata guyyaa"

            enableVibration(true)
        }

        val upcomingChannel = NotificationChannel(
            CHANNEL_ID_UPCOMING,
            "Yaadachiisa Salaata Dhihaate",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {

            description =
                "Yaadachiisa yeroo salaanni dhihaatu fi salaata darbe"

            val soundUri = RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_NOTIFICATION
            )

            val attrs = AudioAttributes.Builder()
                .setUsage(
                    AudioAttributes.USAGE_NOTIFICATION
                )
                .setContentType(
                    AudioAttributes.CONTENT_TYPE_SONIFICATION
                )
                .build()

            setSound(soundUri, attrs)

            enableVibration(true)
        }

        manager.createNotificationChannel(trackerChannel)

        manager.createNotificationChannel(upcomingChannel)
    }

    // ==========================================
    // UPCOMING PRAYER NOTIFICATION
    // ==========================================

    fun showUpcomingPrayerCheck(
        context: Context,
        upcomingPrayerName: String,
        upcomingPrayerTime: String,
        previousPrayerName: String? = null
    ) {

        ensureChannels(context)

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as? NotificationManager ?: return

        val openIntent = Intent(
            context,
            MainActivity::class.java
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_UPCOMING,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val title =
            "Yaadachiisa: $upcomingPrayerName ($upcomingPrayerTime)"

        val body = if (!previousPrayerName.isNullOrBlank()) {

            "Yeroon salaata $upcomingPrayerName dhihaateera. " +
                "Salaata $previousPrayerName salaattee jirta moo irraanfatte?"

        } else {

            "Yeroon salaata $upcomingPrayerName " +
                "($upcomingPrayerTime) dhihaateera. Qophaa'aa."
        }

        val builder = NotificationCompat.Builder(
            context,
            CHANNEL_ID_UPCOMING
        )
            .setSmallIcon(R.drawable.halaal_radio_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(
                NotificationCompat.PRIORITY_HIGH
            )

        manager.notify(
            NOTIFICATION_ID_UPCOMING,
            builder.build()
        )
    }

    // ==========================================
    // PRAYER TRACKER PROMPT NOTIFICATION
    // ==========================================

    fun showPrayerTrackerPrompt(
        context: Context,
        prayerName: String
    ) {

        ensureChannels(context)

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as? NotificationManager ?: return

        val openIntent = Intent(
            context,
            MainActivity::class.java
        ).apply {

            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_TRACKER,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val title =
            "Hordoffii Salaataa: $prayerName"

        val body =
            "Salaata $prayerName salaattee jirta moo? Appii keessatti galmeessi."

        val builder = NotificationCompat.Builder(
            context,
            CHANNEL_ID_TRACKER
        )
            .setSmallIcon(R.drawable.halaal_radio_logo)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(body)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(
                NotificationCompat.PRIORITY_DEFAULT
            )

        manager.notify(
            NOTIFICATION_ID_TRACKER,
            builder.build()
        )
    }
}
