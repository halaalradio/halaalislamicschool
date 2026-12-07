package com.halaalradio.yaadachiisa

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import kotlin.random.Random

data class SalawaataItem(
    val titleOromo: String,
    val arabicText: String,
    val transliteration: String,
    val meaningOromo: String
)

object YaadachiisaSalawaataa {

    private const val INTERVAL_MS = 20L * 60L * 1000L // Daqiiqaa 20
    private const val ALARM_REQUEST_CODE = 9020
    private const val SALAWAT_ASSET_PATH = "salawat/salawat.mp3"

    private val bgCream = Color.parseColor("#FAF6EE")
    private val emeraldDark = Color.parseColor("#083D27")
    private val emeraldMid = Color.parseColor("#146341")
    private val goldAccent = Color.parseColor("#D4AF37")
    private val goldLight = Color.parseColor("#F6E5A8")

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var ttsEngine: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingSpokenText: String? = null

    private val salawaataList: List<SalawaataItem> = listOf(
        SalawaataItem(
            titleOromo = "Salawaata Ibraahimiyyaa",
            arabicText = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ وَعَلَى آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَى إِبْرَاهِيمَ وَعَلَى آلِ إِبْرَاهِيمَ إِنَّكَ حَمِيدٌ مَجِيدٌ",
            transliteration = "Allaahumma salli 'alaa Muhammadin wa 'alaa aali Muhammad, kamaa sallayta 'alaa Ibraahiima wa 'alaa aali Ibraahiima, innaka Hamiidun Majiid.",
            meaningOromo = "Yaa Allaah! Akkuma Nabii Ibraahiimii fi maatii isaa irratti rahmata buufte, Nabii Muhammad fi maatii isaa irrattis rahmata buusi. Dhugumatti Ati Faarfamaa, Ulfaataadha."
        ),
        SalawaataItem(
            titleOromo = "Salawaata Gabaabaa & Eebbaa",
            arabicText = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
            transliteration = "Allaahumma salli wa sallim 'alaa Nabiyyinaa Muhammad.",
            meaningOromo = "Yaa Allaah! Nabii keenya Muhammad irratti rahmataafi nagaa buusi."
        ),
        SalawaataItem(
            titleOromo = "Salawaata Guyyaa Jimaataa",
            arabicText = "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ",
            transliteration = "Sallallaahu 'alayhi wa sallam.",
            meaningOromo = "Rahmannii fi nageenyi Allaah irra haa jiraatu."
        )
    )

    fun getRandomSalawaata(): SalawaataItem {
        return salawaataList[Random.nextInt(salawaataList.size)]
    }

    fun getAllSalawaata(): List<SalawaataItem> = salawaataList

    // ---------------------------------------------------------
    // SAGALEE SALAWAT.MP3 IRRAA TAPHACHIISUU
    // ---------------------------------------------------------

    fun playSalawatAudio(context: Context, fallbackItem: SalawaataItem = getRandomSalawaata()) {
        val appContext = context.applicationContext
        mainHandler.post {
            stopSalawatAudio()
            try {
                val afd = appContext.assets.openFd(SALAWAT_ASSET_PATH)
                val player = MediaPlayer().apply {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    setOnCompletionListener { mp ->
                        try {
                            mp.stop()
                        } catch (_: Exception) {
                        }
                        mp.release()
                        if (mediaPlayer === mp) {
                            mediaPlayer = null
                        }
                    }
                    setOnErrorListener { mp, _, _ ->
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                        if (mediaPlayer === mp) {
                            mediaPlayer = null
                        }
                        speakText(appContext, "Yaadachiisa salawaataa. ${fallbackItem.meaningOromo}")
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
            } catch (_: Exception) {
                speakText(appContext, "Yaadachiisa salawaataa. ${fallbackItem.meaningOromo}")
            }
        }
    }

    fun stopSalawatAudio() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    // ---------------------------------------------------------
    // FALLBACK TTS
    // ---------------------------------------------------------

    fun speakText(context: Context, text: String) {
        val appContext = context.applicationContext
        pendingSpokenText = text

        if (ttsEngine == null) {
            isTtsReady = false
            ttsEngine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    applyBestVoiceLocale(ttsEngine)
                    isTtsReady = true
                    val queued = pendingSpokenText
                    pendingSpokenText = null
                    if (!queued.isNullOrBlank()) {
                        flushSpeak(queued)
                    }
                }
            }
            return
        }

        if (isTtsReady) {
            pendingSpokenText = null
            flushSpeak(text)
        }
    }

    private fun applyBestVoiceLocale(engine: TextToSpeech?) {
        engine ?: return
        val candidates = listOf(
            Locale("om", "ET"),
            Locale("om"),
            Locale.ENGLISH,
            Locale.getDefault()
        )
        for (locale in candidates) {
            val res = engine.isLanguageAvailable(locale)
            if (res == TextToSpeech.LANG_AVAILABLE ||
                res == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                res == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
            ) {
                engine.language = locale
                return
            }
        }
    }

    private fun flushSpeak(text: String) {
        mainHandler.post {
            val engine = ttsEngine ?: return@post
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "salawaata_reminder_id")
            } else {
                @Suppress("DEPRECATION")
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null)
            }
        }
    }

    fun releaseAudio() {
        mainHandler.post {
            stopSalawatAudio()
            try {
                ttsEngine?.stop()
                ttsEngine?.shutdown()
            } catch (_: Exception) {
            }
            ttsEngine = null
            isTtsReady = false
        }
    }

    // ---------------------------------------------------------
    // DAQIIQAA 20 IRRAA YAAADACHIISUU (ALARM MANAGER)
    // ---------------------------------------------------------

    fun scheduleEvery20Minutes(context: Context, showToast: Boolean = true) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = System.currentTimeMillis() + INTERVAL_MS
        val pendingIntent = buildAlarmPendingIntent(appContext)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                @Suppress("DEPRECATION")
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }

            if (showToast) {
                Toast.makeText(
                    appContext,
                    "Yaadachiisni salawaataa daqiiqaa 20tti al takka sagaleedhaan ni yaadachiisa",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun stopPeriodicReminder(context: Context, showToast: Boolean = true) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(appContext))
        stopSalawatAudio()
        if (showToast) {
            Toast.makeText(
                appContext,
                "Yaadachiisni daqiiqaa 20 dhaabbateera",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SalawaataAlarmReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent, flags)
    }

    // ---------------------------------------------------------
    // UI VIEW & DIALOG
    // ---------------------------------------------------------

    fun createView(
        context: Context,
        onBackClick: (() -> Unit)? = null
    ): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgCream)
            setPadding(
                dp(context, 14),
                dp(context, 16),
                dp(context, 14),
                dp(context, 16)
            )
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = true
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        content.addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 12)
            }
            setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(emeraldDark, emeraldMid)
            ).apply {
                cornerRadius = dp(context, 18).toFloat()
                setStroke(dp(context, 2), goldAccent)
            }

            addView(TextView(context).apply {
                text = "🕌 YAADACHIISA SALAWAAATAA"
                textSize = 18f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })

            addView(TextView(context).apply {
                text = "“Dhugumatti Allaahii fi malaa'ikonni isaa Nabii irratti salawaata buusu. Yaa warra amantan! Isin irratti salawaataafi nagaa guutuu buusaa.”"
                textSize = 12.5f
                setTextColor(goldLight)
                gravity = Gravity.CENTER
                setLineSpacing(dp(context, 3).toFloat(), 1.15f)
                setPadding(0, dp(context, 8), 0, dp(context, 10))
            })

            val timerRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }

            timerRow.addView(Button(context).apply {
                text = "🔊 Daq. 20 Sagaleedhaan"
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(emeraldDark)
                background = GradientDrawable().apply {
                    setColor(goldLight)
                    cornerRadius = dp(context, 10).toFloat()
                }
                setPadding(dp(context, 10), dp(context, 6), dp(context, 10), dp(context, 6))
                setOnClickListener {
                    scheduleEvery20Minutes(context, showToast = true)
                    playSalawatAudio(context)
                }
            })

            timerRow.addView(Button(context).apply {
                text = "⏹ Dhaabi"
                textSize = 11.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#7F1D1D"))
                    cornerRadius = dp(context, 10).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = dp(context, 8)
                }
                setPadding(dp(context, 10), dp(context, 6), dp(context, 10), dp(context, 6))
                setOnClickListener {
                    stopPeriodicReminder(context, showToast = true)
                }
            })

            addView(timerRow)
        })

        salawaataList.forEach { item ->
            content.addView(createSalawaataCard(context, item))
        }

        if (onBackClick != null || context is Activity) {
            content.addView(Button(context).apply {
                text = "◀ Deebi'i"
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(emeraldDark)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#FFFDF9"))
                    cornerRadius = dp(context, 12).toFloat()
                    setStroke(dp(context, 1), goldAccent)
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(context, 46)
                ).apply {
                    topMargin = dp(context, 8)
                }
                setOnClickListener {
                    if (onBackClick != null) {
                        onBackClick()
                    } else if (context is Activity) {
                        context.finish()
                    }
                }
            })
        }

        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )
        return root
    }

    private fun createSalawaataCard(context: Context, item: SalawaataItem): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 12)
            }
            setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFDF9"))
                cornerRadius = dp(context, 14).toFloat()
                setStroke(dp(context, 1), goldAccent)
            }
            elevation = dp(context, 3).toFloat()

            addView(TextView(context).apply {
                text = item.titleOromo
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(emeraldDark)
            })

            addView(TextView(context).apply {
                text = item.arabicText
                textSize = 18f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.parseColor("#111827"))
                gravity = Gravity.END
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                setPadding(0, dp(context, 8), 0, dp(context, 6))
            })

            addView(TextView(context).apply {
                text = item.transliteration
                textSize = 12f
                setTypeface(typeface, Typeface.ITALIC)
                setTextColor(emeraldMid)
                setPadding(0, 0, 0, dp(context, 6))
            })

            addView(TextView(context).apply {
                text = item.meaningOromo
                textSize = 12.5f
                setTextColor(Color.parseColor("#374151"))
                setLineSpacing(dp(context, 2).toFloat(), 1.15f)
            })

            val actionsRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(context, 10)
                }
            }

            val fullShareText = "${item.titleOromo}\n\n${item.arabicText}\n\n${item.meaningOromo}"

            actionsRow.addView(Button(context).apply {
                text = "🔊 Dhageessi"
                textSize = 11.5f
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(emeraldMid)
                    cornerRadius = dp(context, 8).toFloat()
                }
                setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
                setOnClickListener {
                    playSalawatAudio(context, item)
                }
            })

            actionsRow.addView(Button(context).apply {
                text = "Copy"
                textSize = 11.5f
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    setColor(emeraldDark)
                    cornerRadius = dp(context, 8).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = dp(context, 6)
                }
                setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
                setOnClickListener {
                    copyToClipboard(context, item.titleOromo, fullShareText)
                }
            })

            actionsRow.addView(Button(context).apply {
                text = "Share"
                textSize = 11.5f
                setTextColor(emeraldDark)
                background = GradientDrawable().apply {
                    setColor(goldLight)
                    cornerRadius = dp(context, 8).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = dp(context, 6)
                }
                setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4))
                setOnClickListener {
                    shareText(context, fullShareText)
                }
            })

            addView(actionsRow)
        }
    }

    fun showReminderDialog(context: Context, autoPlay: Boolean = true) {
        val item = getRandomSalawaata()
        val message = "${item.arabicText}\n\n${item.meaningOromo}"

        if (autoPlay) {
            playSalawatAudio(context, item)
        }

        AlertDialog.Builder(context)
            .setTitle("🕌 ${item.titleOromo}")
            .setMessage(message)
            .setPositiveButton("Copy") { _, _ ->
                copyToClipboard(context, item.titleOromo, "${item.titleOromo}\n\n$message")
            }
            .setNeutralButton("Share") { _, _ ->
                shareText(context, "${item.titleOromo}\n\n$message")
            }
            .setNegativeButton("Cufi", null)
            .show()
    }

    private fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copy ta'eera", Toast.LENGTH_SHORT).show()
    }

    private fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Salawaataa Qoodi"))
    }

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }
}
;