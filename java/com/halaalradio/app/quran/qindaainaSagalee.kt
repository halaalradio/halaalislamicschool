package com.halaalradio.app.quran

import android.app.Activity
import android.app.AlertDialog
import android.app.ProgressDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

object qindaainaSagalee {

    const val SUDAIS_AUDIO_REPO_GIT_URL = "https://github.com/shittushittu0519-lab/sudais.git"
    const val SUDAIS_AUDIO_RAW_BASE_URL = "https://raw.githubusercontent.com/shittushittu0519-lab/sudais/main/"

    private const val TOTAL_PAGES = 604
    private const val TOTAL_SURAHS = 114
    private const val SUDAIS_OFFLINE_DIR = "sudais_audio"

    private val SURAHS = arrayOf(
        "Al-Fatihah", "Al-Baqarah", "Aal-Imran", "An-Nisa",
        "Al-Ma'idah", "Al-An'am", "Al-A'raf", "Al-Anfal",
        "At-Tawbah", "Yunus", "Hud", "Yusuf", "Ar-Ra'd",
        "Ibrahim", "Al-Hijr", "An-Nahl", "Al-Isra", "Al-Kahf",
        "Maryam", "Ta-Ha", "Al-Anbiya", "Al-Hajj",
        "Al-Mu'minun", "An-Nur", "Al-Furqan", "Ash-Shu'ara",
        "An-Naml", "Al-Qasas", "Al-Ankabut", "Ar-Rum",
        "Luqman", "As-Sajdah", "Al-Ahzab", "Saba", "Fatir",
        "Ya-Sin", "As-Saffat", "Sad", "Az-Zumar", "Ghafir",
        "Fussilat", "Ash-Shura", "Az-Zukhruf", "Ad-Dukhan",
        "Al-Jathiyah", "Al-Ahqaf", "Muhammad", "Al-Fath",
        "Al-Hujurat", "Qaf", "Adh-Dhariyat", "At-Tur",
        "An-Najm", "Al-Qamar", "Ar-Rahman", "Al-Waqi'ah",
        "Al-Hadid", "Al-Mujadilah", "Al-Hashr",
        "Al-Mumtahanah", "As-Saff", "Al-Jumu'ah",
        "Al-Munafiqun", "At-Taghabun", "At-Talaq",
        "At-Tahrim", "Al-Mulk", "Al-Qalam", "Al-Haqqah",
        "Al-Ma'arij", "Nuh", "Al-Jinn", "Al-Muzzammil",
        "Al-Muddaththir", "Al-Qiyamah", "Al-Insan",
        "Al-Mursalat", "An-Naba", "An-Nazi'at", "Abasa",
        "At-Takwir", "Al-Infitar", "Al-Mutaffifin",
        "Al-Inshiqaq", "Al-Buruj", "At-Tariq", "Al-A'la",
        "Al-Ghashiyah", "Al-Fajr", "Al-Balad", "Ash-Shams",
        "Al-Layl", "Ad-Duha", "Ash-Sharh", "At-Tin",
        "Al-Alaq", "Al-Qadr", "Al-Bayyinah",
        "Az-Zalzalah", "Al-Adiyat", "Al-Qari'ah",
        "At-Takathur", "Al-Asr", "Al-Humazah", "Al-Fil",
        "Quraysh", "Al-Ma'un", "Al-Kawthar", "Al-Kafirun",
        "An-Nasr", "Al-Masad", "Al-Ikhlas", "Al-Falaq", "An-Nas"
    )

    private val SURAH_SLUGS = arrayOf(
        "al-fatihah", "al-baqarah", "al-imran", "an-nisa",
        "al-maidah", "al-anam", "al-araf", "al-anfal",
        "at-tawbah", "yunus", "hud", "yusuf", "ar-rad",
        "ibrahim", "al-hijr", "an-nahl", "al-isra", "al-kahf",
        "maryam", "ta-ha", "al-anbiya", "al-hajj",
        "al-muminun", "an-nur", "al-furqan", "ash-shuara",
        "an-naml", "al-qasas", "al-ankabut", "ar-rum",
        "luqman", "as-sajdah", "al-ahzab", "saba", "fatir",
        "ya-sin", "as-saffat", "sad", "az-zumar", "ghafir",
        "fussilat", "ash-shura", "az-zukhruf", "ad-dukhan",
        "al-jathiyah", "al-ahqaf", "muhammad", "al-fath",
        "al-hujurat", "qaf", "adh-dhariyat", "at-tur",
        "an-najm", "al-qamar", "ar-rahman", "al-waqiah",
        "al-hadid", "al-mujadilah", "al-hashr",
        "al-mumtahanah", "as-saff", "al-jumuah",
        "al-munafiqun", "at-taghabun", "at-talaq",
        "at-tahrim", "al-mulk", "al-qalam", "al-haqqah",
        "al-maarij", "nuh", "al-jinn", "al-muzzammil",
        "al-muddaththir", "al-qiyamah", "al-insan",
        "al-mursalat", "an-naba", "an-naziat", "abasa",
        "at-takwir", "al-infitar", "al-mutaffifin",
        "al-inshiqaq", "al-buruj", "at-tariq", "al-ala",
        "al-ghashiyah", "al-fajr", "al-balad", "ash-shams",
        "al-layl", "ad-duha", "ash-sharh", "at-tin",
        "al-alaq", "al-qadr", "al-bayyinah",
        "az-zalzalah", "al-adiyat", "al-qariah",
        "at-takathur", "al-asr", "al-humazah", "al-fil",
        "quraysh", "al-maun", "al-kawthar", "al-kafirun",
        "an-nasr", "al-masad", "al-ikhlas", "al-falaq", "an-nas"
    )

    private val SURAH_PAGES = intArrayOf(
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208, 221, 235, 249,
        255, 262, 267, 282, 293, 305, 312, 322, 332, 342, 350,
        359, 367, 377, 385, 396, 404, 411, 415, 418, 428, 434,
        440, 446, 453, 458, 467, 477, 483, 489, 496, 499, 502,
        507, 511, 515, 518, 520, 523, 526, 528, 531, 534, 537,
        542, 545, 548, 551, 553, 556, 559, 562, 565, 568, 571,
        574, 577, 579, 581, 583, 585, 587, 589, 591, 593, 595,
        597, 599, 600, 601, 602, 603, 604, 604, 604, 604, 604,
        604, 604, 604, 604, 604, 604, 604, 604, 604, 604, 604,
        604, 604, 604, 604, 604, 604, 604, 604, 604, 604, 604,
        604, 604, 604, 604, 604, 604, 604, 604, 604, 604, 604
    )

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun getSurahForPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        var currentSurah = 1
        for (i in SURAH_PAGES.indices) {
            if (safePage >= SURAH_PAGES[i]) {
                currentSurah = i + 1
            } else {
                break
            }
        }
        return currentSurah.coerceIn(1, TOTAL_SURAHS)
    }

    fun getSurahNameSafe(context: Context, surah: Int): String {
        val s = surah.coerceIn(1, TOTAL_SURAHS)
        val fromManager = try {
            QuranDataManager.getSurahName(context, s)
        } catch (_: Exception) {
            ""
        }
        return if (fromManager.isNotBlank()) fromManager else SURAHS[s - 1]
    }

    private fun getSurahSlug(surah: Int): String {
        val s = surah.coerceIn(1, TOTAL_SURAHS)
        return SURAH_SLUGS.getOrElse(s - 1) {
            SURAHS[s - 1].lowercase(Locale.US)
                .replace("'", "")
                .replace(" ", "-")
        }
    }

    fun getSudaisSurahAudioUrl(surah: Int): String {
        val safeSurah = surah.coerceIn(1, TOTAL_SURAHS)
        val p4 = String.format(Locale.US, "%04d", safeSurah)
        val slug = getSurahSlug(safeSurah)
        return "${SUDAIS_AUDIO_RAW_BASE_URL}$p4-$slug.mp3"
    }

    fun getSudaisPageAudioUrl(page: Int): String {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        return getSudaisSurahAudioUrl(getSurahForPage(safePage))
    }

    fun getSudaisCandidateUrlsForSurah(surah: Int): List<String> {
        val s = surah.coerceIn(1, TOTAL_SURAHS)
        val p4 = String.format(Locale.US, "%04d", s)
        val p3 = String.format(Locale.US, "%03d", s)
        val p2 = String.format(Locale.US, "%02d", s)
        val slug = getSurahSlug(s)
        return listOf(
            "${SUDAIS_AUDIO_RAW_BASE_URL}$p4-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}$p3-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}$p2-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}$s-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}$p3.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}$p4.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}$s.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}audio/$p4-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}audio/$p3-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}mp3/$p4-$slug.mp3",
            "${SUDAIS_AUDIO_RAW_BASE_URL}mp3/$p3-$slug.mp3"
        ).distinct()
    }

    fun getSudaisCandidateUrlsForPage(page: Int): List<String> {
        val p = page.coerceIn(1, TOTAL_PAGES)
        val surah = getSurahForPage(p)
        return (
            getSudaisCandidateUrlsForSurah(surah) + listOf(
                "${SUDAIS_AUDIO_RAW_BASE_URL}$p.mp3",
                "${SUDAIS_AUDIO_RAW_BASE_URL}audio/$p.mp3",
                "${SUDAIS_AUDIO_RAW_BASE_URL}mp3/$p.mp3"
            )
        ).distinct()
    }

    private fun getSudaisOfflineDir(context: Context): File {
        return File(context.filesDir, SUDAIS_OFFLINE_DIR).apply {
            if (!exists()) mkdirs()
        }
    }

    fun getOfflineSudaisSurahFile(context: Context, surah: Int): File {
        val s = surah.coerceIn(1, TOTAL_SURAHS)
        val p4 = String.format(Locale.US, "%04d", s)
        val slug = getSurahSlug(s)
        return File(getSudaisOfflineDir(context), "$p4-$slug.mp3")
    }

    fun isSudaisSurahDownloaded(context: Context, surah: Int): Boolean {
        val f = getOfflineSudaisSurahFile(context, surah)
        return f.exists() && f.length() > 1024L
    }

    fun countDownloadedSudaisSurahs(context: Context): Int {
        var count = 0
        for (s in 1..TOTAL_SURAHS) {
            if (isSudaisSurahDownloaded(context, s)) count++
        }
        return count
    }

    fun deleteAllSudaisOfflineAudio(context: Context): Boolean {
        val dir = getSudaisOfflineDir(context)
        val files = dir.listFiles() ?: return true
        var allDeleted = true
        for (file in files) {
            if (!file.delete()) allDeleted = false
        }
        return allDeleted
    }

    private fun downloadFirstReachableMp3ToFile(
        candidateUrls: List<String>,
        outFile: File
    ): Boolean {
        val tempFile = File(outFile.parentFile, "${outFile.name}.tmp")
        for (urlStr in candidateUrls) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(urlStr)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 12000
                    readTimeout = 25000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "HalaalRadioQuranApp/1.0")
                }
                conn.connect()
                if (conn.responseCode in 200..299) {
                    var totalBytes = 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buf = ByteArray(8192)
                            while (true) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                totalBytes += read
                            }
                            output.flush()
                        }
                    }
                    if (totalBytes > 2048L) {
                        if (outFile.exists()) outFile.delete()
                        if (tempFile.renameTo(outFile)) {
                            return true
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    conn?.disconnect()
                } catch (_: Exception) {
                }
                if (tempFile.exists()) tempFile.delete()
            }
        }
        return false
    }

    fun downloadSudaisSurahBlocking(context: Context, surah: Int): Boolean {
        val s = surah.coerceIn(1, TOTAL_SURAHS)
        if (isSudaisSurahDownloaded(context, s)) return true
        val targetFile = getOfflineSudaisSurahFile(context, s)
        return downloadFirstReachableMp3ToFile(getSudaisCandidateUrlsForSurah(s), targetFile)
    }

    fun downloadSudaisPageSurahBlocking(context: Context, page: Int): Boolean {
        val p = page.coerceIn(1, TOTAL_PAGES)
        val surah = getSurahForPage(p)
        if (isSudaisSurahDownloaded(context, surah)) return true
        val targetFile = getOfflineSudaisSurahFile(context, surah)
        val combinedCandidates = (
            getSudaisCandidateUrlsForPage(p) + getSudaisCandidateUrlsForSurah(surah)
        ).distinct()
        return downloadFirstReachableMp3ToFile(combinedCandidates, targetFile)
    }

    fun downloadAllSudaisSurahsBlocking(
        context: Context,
        onProgress: ((done: Int, total: Int, currentSurah: Int) -> Unit)? = null
    ): Int {
        var successCount = 0
        for (s in 1..TOTAL_SURAHS) {
            if (downloadSudaisSurahBlocking(context, s)) {
                successCount++
            }
            onProgress?.invoke(s, TOTAL_SURAHS, s)
        }
        return successCount
    }

    fun showSudaisOfflineDialog(
        activity: Activity,
        surah: Int,
        page: Int? = null,
        onCompleted: (() -> Unit)? = null
    ) {
        val safeSurah = surah.coerceIn(1, TOTAL_SURAHS)
        val surahName = getSurahNameSafe(activity, safeSurah)
        val savedCount = countDownloadedSudaisSurahs(activity)
        val currentDownloaded = isSudaisSurahDownloaded(activity, safeSurah)

        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#FFFDF7"),
                    Color.parseColor("#F5ECD4"),
                    Color.parseColor("#EADCB8")
                )
            ).apply {
                cornerRadius = dp(activity, 20).toFloat()
                setStroke(dp(activity, 2), Color.parseColor("#D4AF37"))
            }
        }

        val banner = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.parseColor("#083D27"),
                    Color.parseColor("#146341"),
                    Color.parseColor("#1D7A50")
                )
            ).apply {
                cornerRadius = dp(activity, 14).toFloat()
                setStroke(dp(activity, 1), Color.parseColor("#F3DC8D"))
            }
            addView(TextView(activity).apply {
                text = "Sagalee Sudais • Offline"
                textSize = 16f
                setTextColor(Color.WHITE)
            })
            addView(TextView(activity).apply {
                text = "Suuraa ammaa: $safeSurah. $surahName • Kuufame: $savedCount/$TOTAL_SURAHS"
                textSize = 12f
                setTextColor(Color.parseColor("#F6E5A8"))
                setPadding(0, dp(activity, 3), 0, 0)
            })
        }
        card.addView(banner)

        val dialog = AlertDialog.Builder(activity)
            .setView(card)
            .setNegativeButton("Cufi", null)
            .create()

        fun addOptionButton(label: String, badge: String, onClick: () -> Unit) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(activity, 7)
                }
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#FAF2DC"))
                ).apply {
                    cornerRadius = dp(activity, 13).toFloat()
                    setStroke(dp(activity, 1), Color.parseColor("#D4AF37"))
                }
                setOnClickListener { onClick() }
            }
            row.addView(TextView(activity).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = label
                textSize = 13.5f
                setTextColor(Color.parseColor("#16261E"))
            })
            row.addView(TextView(activity).apply {
                text = badge
                textSize = 11.5f
                setTextColor(Color.parseColor("#0D472E"))
                setPadding(dp(activity, 9), dp(activity, 4), dp(activity, 9), dp(activity, 4))
                background = GradientDrawable().apply {
                    cornerRadius = dp(activity, 10).toFloat()
                    setColor(Color.parseColor("#FCE9AC"))
                    setStroke(dp(activity, 1), Color.parseColor("#C59B27"))
                }
            })
            card.addView(row)
        }

        addOptionButton(
            label = "Suuraa $safeSurah ($surahName) sagalee buufadhu",
            badge = if (currentDownloaded) "✓ Offline jira" else "⬇ Buufadhu"
        ) {
            dialog.dismiss()
            runDownloadTask(
                activity = activity,
                title = "Sagalee Sudais Buufamaa Jira",
                initialMessage = "Suuraa $safeSurah ($surahName) buufamaa jira…",
                task = { _, _ ->
                    val ok = if (page != null) {
                        downloadSudaisPageSurahBlocking(activity.applicationContext, page) ||
                            downloadSudaisSurahBlocking(activity.applicationContext, safeSurah)
                    } else {
                        downloadSudaisSurahBlocking(activity.applicationContext, safeSurah)
                    }
                    if (ok) "Suuraa $safeSurah ($surahName) sagaleen Sudais offline'f kuufameera!"
                    else "Suuraa $safeSurah buusuun hin danda'amne. Interneetii keessan ilaalaa."
                },
                onDone = onCompleted
            )
        }

        addOptionButton(
            label = "Sagalee Sudais guutuu (Suuraa 1–114) buufadhu",
            badge = "$savedCount / $TOTAL_SURAHS"
        ) {
            dialog.dismiss()
            runDownloadTask(
                activity = activity,
                title = "Sagalee Sudais Guutuu (1–114)",
                initialMessage = "Suuraawwan 1–114 offline'f buufamaa jiru…",
                task = { handler, pd ->
                    val okCount = downloadAllSudaisSurahsBlocking(activity.applicationContext) { done, total, curS ->
                        handler.post {
                            if (!activity.isFinishing && !activity.isDestroyed && pd.isShowing) {
                                val sName = getSurahNameSafe(activity.applicationContext, curS)
                                pd.setMessage("Buufamaa jira: $done/$total • Suuraa $curS ($sName)")
                            }
                        }
                    }
                    "Buufamni xumurameera: Suuraawwan $okCount / $TOTAL_SURAHS offline'f kuufamaniiru."
                },
                onDone = onCompleted
            )
        }

        addOptionButton(
            label = "Sagalee Sudais offline kuufame haqi",
            badge = "🗑 Haqi"
        ) {
            dialog.dismiss()
            val deleted = deleteAllSudaisOfflineAudio(activity.applicationContext)
            Toast.makeText(
                activity,
                if (deleted) "Sagaleen Sudais offline kuufame haqameera." else "Haquun hin danda'amne.",
                Toast.LENGTH_SHORT
            ).show()
            onCompleted?.invoke()
        }

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        }
        dialog.show()
    }

    private fun runDownloadTask(
        activity: Activity,
        title: String,
        initialMessage: String,
        task: (Handler, ProgressDialog) -> String,
        onDone: (() -> Unit)? = null
    ) {
        val executor = Executors.newSingleThreadExecutor()
        val handler = Handler(Looper.getMainLooper())
        val pd = ProgressDialog(activity).apply {
            setTitle(title)
            setMessage(initialMessage)
            setCancelable(false)
            show()
        }

        executor.execute {
            val msg = task(handler, pd)
            handler.post {
                if (!activity.isFinishing && !activity.isDestroyed) {
                    if (pd.isShowing) pd.dismiss()
                    AlertDialog.Builder(activity)
                        .setTitle("Abdurrahman As-Sudais")
                        .setMessage(msg)
                        .setPositiveButton("Tole", null)
                        .show()
                }
                onDone?.invoke()
            }
            executor.shutdown()
        }
    }

    class Controller(
        private val activity: Activity,
        private val onStateChanged: (Boolean) -> Unit
    ) {
        private var mediaPlayer: MediaPlayer? = null
        private var playingState: Boolean = false

        fun isPlaying(): Boolean = playingState

        fun toggleSurahAudio(surah: Int) {
            if (playingState) {
                stop()
                return
            }
            val safeSurah = surah.coerceIn(1, TOTAL_SURAHS)
            val offlineFile = getOfflineSudaisSurahFile(activity.applicationContext, safeSurah)
            if (isSudaisSurahDownloaded(activity.applicationContext, safeSurah)) {
                playSource(offlineFile.absolutePath, emptyList(), safeSurah, page = null)
            } else {
                val candidates = getSudaisCandidateUrlsForSurah(safeSurah)
                playSource(candidates.first(), candidates.drop(1), safeSurah, page = null)
            }
        }

        fun togglePageAudio(page: Int) {
            if (playingState) {
                stop()
                return
            }
            val safePage = page.coerceIn(1, TOTAL_PAGES)
            val surah = getSurahForPage(safePage)
            val offlineFile = getOfflineSudaisSurahFile(activity.applicationContext, surah)
            if (isSudaisSurahDownloaded(activity.applicationContext, surah)) {
                playSource(offlineFile.absolutePath, emptyList(), surah, page = safePage)
            } else {
                val candidates = getSudaisCandidateUrlsForPage(safePage)
                playSource(candidates.first(), candidates.drop(1), surah, page = safePage)
            }
        }

        private fun playSource(
            source: String,
            remainingCandidates: List<String>,
            surah: Int,
            page: Int?
        ) {
            stop(notify = false)
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(source)
                    setOnPreparedListener {
                        it.start()
                        playingState = true
                        onStateChanged(true)
                    }
                    setOnCompletionListener {
                        stop()
                    }
                    setOnErrorListener { _, _, _ ->
                        if (remainingCandidates.isNotEmpty()) {
                            playSource(remainingCandidates.first(), remainingCandidates.drop(1), surah, page)
                            true
                        } else {
                            stop()
                            showAudioErrorDialog(surah, page)
                            true
                        }
                    }
                    prepareAsync()
                }
                mediaPlayer = mp
            } catch (_: Exception) {
                if (remainingCandidates.isNotEmpty()) {
                    playSource(remainingCandidates.first(), remainingCandidates.drop(1), surah, page)
                } else {
                    stop()
                    showAudioErrorDialog(surah, page)
                }
            }
        }

        private fun showAudioErrorDialog(surah: Int, page: Int?) {
            if (activity.isFinishing || activity.isDestroyed) return
            val sName = getSurahNameSafe(activity, surah)
            val locText = if (page != null) "fuula $page ($sName)" else "Suuraa $surah ($sName)"
            AlertDialog.Builder(activity)
                .setTitle("Abdurrahman As-Sudais")
                .setMessage("Sagalee Sudais $locText taphachuun hin danda'amne. Interneetii keessan ilaalaa ykn sagalee offline buufadhaa.")
                .setPositiveButton("Offline Buufadhu") { _, _ ->
                    showSudaisOfflineDialog(activity, surah, page)
                }
                .setNegativeButton("Tole", null)
                .show()
        }

        fun stop(notify: Boolean = true) {
            try {
                mediaPlayer?.stop()
            } catch (_: Exception) {
            }
            try {
                mediaPlayer?.release()
            } catch (_: Exception) {
            }
            mediaPlayer = null
            playingState = false
            if (notify) {
                onStateChanged(false)
            }
        }
    }
}
