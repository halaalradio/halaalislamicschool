package com.halaalradio.app.quran

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs

object BookPageManager {

    const val FULL_QURAN_REPO_GIT_URL = "https://github.com/halaalradio/Islamicschool.git"
    const val FULL_QURAN_RAW_BASE_URL = "https://raw.githubusercontent.com/halaalradio/Islamicschool/main/"

    const val TOTAL_PAGES = 604
    const val TOTAL_SURAHS = 114
    private const val PREFS_NAME = "arabic_mushaf"
    private const val PREF_LAST_PAGE = "last_page_reversed"
    private const val PNG_SUBDIR = "mushaf_pages_png"

    val JUZ_PAGES = intArrayOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        202, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    val SURAHS = arrayOf(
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

    val SURAH_PAGES = intArrayOf(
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
        604
    )

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    fun getLastPage(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(PREF_LAST_PAGE, 1)
            .coerceIn(1, TOTAL_PAGES)

    fun saveLastPage(context: Context, page: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(PREF_LAST_PAGE, page.coerceIn(1, TOTAL_PAGES))
            .apply()
    }

    fun surahForPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        var current = 1
        for (i in SURAH_PAGES.indices) {
            if (SURAH_PAGES[i] <= safePage) {
                current = i + 1
            } else {
                break
            }
        }
        return current.coerceIn(1, TOTAL_SURAHS)
    }

    fun juzForPage(page: Int): Int {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        var current = 1
        for (i in JUZ_PAGES.indices) {
            if (JUZ_PAGES[i] <= safePage) {
                current = i + 1
            } else {
                break
            }
        }
        return current.coerceIn(1, 30)
    }

    fun resolveSurahTitle(context: Context, surah: Int): String {
        val fromManager = QuranDataManager.getSurahName(context, surah)
        if (fromManager.isNotBlank() && !fromManager.startsWith("Suuraa ")) {
            return fromManager
        }
        return SURAHS.getOrNull(surah - 1) ?: fromManager
    }

    private fun getPngCacheDir(context: Context): File =
        File(context.filesDir, PNG_SUBDIR).apply { if (!exists()) mkdirs() }

    fun getLocalPngFile(context: Context, page: Int): File =
        File(getPngCacheDir(context), "${page.coerceIn(1, TOTAL_PAGES)}.png")

    fun decodeLocalOrAssetPng(context: Context, page: Int): Bitmap? {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        val localFile = getLocalPngFile(context, safePage)
        if (localFile.exists() && localFile.length() > 0L) {
            BitmapFactory.decodeFile(localFile.absolutePath)?.let { return it }
        }
        val assetCandidates = listOf(
            "$safePage.png",
            "mushaf/$safePage.png",
            "pages/$safePage.png"
        )
        for (assetName in assetCandidates) {
            try {
                context.assets.open(assetName).use { input ->
                    BitmapFactory.decodeStream(input)?.let { return it }
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun downloadPngPageBlocking(context: Context, page: Int): Bitmap? {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        decodeLocalOrAssetPng(context, safePage)?.let { return it }

        val urlsToTry = listOf(
            QuranDataManager.getPageImageUrl(safePage),
            "${FULL_QURAN_RAW_BASE_URL}pages/$safePage.png",
            "${FULL_QURAN_RAW_BASE_URL}mushaf/$safePage.png",
            "${FULL_QURAN_RAW_BASE_URL}$safePage.png"
        ).distinct()

        val target = getLocalPngFile(context, safePage)
        val temp = File(target.parentFile, "$safePage.png.tmp")

        for (urlStr in urlsToTry) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 25000
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "HalaalRadioFM-Android")
                }
                conn.connect()
                if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                    conn.inputStream.use { input ->
                        FileOutputStream(temp).use { out ->
                            val buf = ByteArray(8192)
                            while (true) {
                                val read = input.read(buf)
                                if (read == -1) break
                                out.write(buf, 0, read)
                            }
                            out.flush()
                        }
                    }
                    val bmp = BitmapFactory.decodeFile(temp.absolutePath)
                    if (bmp != null) {
                        temp.copyTo(target, overwrite = true)
                        temp.delete()
                        return bmp
                    }
                }
            } catch (_: Exception) {
            } finally {
                temp.delete()
                conn?.disconnect()
            }
        }
        return null
    }

    fun createPageSwipeListener(
        activity: Activity,
        getCurrentPage: () -> Int,
        onNavigatePage: (Int) -> Unit
    ): View.OnTouchListener {
        var touchStartX = 0f
        var touchStartY = 0f
        var isTrackingSwipe = false

        return View.OnTouchListener { v, event ->
            val current = getCurrentPage()
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    isTrackingSwipe = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (isTrackingSwipe) {
                        val dx = event.rawX - touchStartX
                        val dy = event.rawY - touchStartY
                        val threshold = dp(activity, 45).toFloat()
                        if (abs(dx) > threshold && abs(dx) > abs(dy) * 1.15f) {
                            isTrackingSwipe = false
                            if (dx > 0 && current < TOTAL_PAGES) {
                                onNavigatePage(current + 1)
                            } else if (dx < 0 && current > 1) {
                                onNavigatePage(current - 1)
                            }
                            true
                        } else {
                            true
                        }
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isTrackingSwipe) {
                        val dx = event.rawX - touchStartX
                        val dy = event.rawY - touchStartY
                        val threshold = dp(activity, 45).toFloat()
                        isTrackingSwipe = false
                        if (abs(dx) > threshold && abs(dx) > abs(dy) * 1.15f) {
                            if (dx > 0 && current < TOTAL_PAGES) {
                                onNavigatePage(current + 1)
                            } else if (dx < 0 && current > 1) {
                                onNavigatePage(current - 1)
                            }
                        } else if (abs(dx) < dp(activity, 12) && abs(dy) < dp(activity, 12)) {
                            v.performClick()
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    fun showBaafataDialog(
        activity: Activity,
        currentPage: Int,
        onSelectPage: (Int) -> Unit
    ) {
        AlertDialog.Builder(activity)
            .setTitle("Baafata Qur'aanaa")
            .setItems(arrayOf("Fuulatti ce'i (1–604)…", "Baafata Suuraa (1–114)…", "Baafata Juuzii (1–30)…")) { _, which ->
                when (which) {
                    0 -> showPageNumberDialog(activity, currentPage, onSelectPage)
                    1 -> showSurahIndexDialog(activity, onSelectPage)
                    2 -> showJuzIndexDialog(activity, onSelectPage)
                }
            }
            .show()
    }

    private fun showPageNumberDialog(
        activity: Activity,
        currentPage: Int,
        onSelectPage: (Int) -> Unit
    ) {
        val card = createCardContainer(activity)
        card.addView(createHeaderBanner(activity, "Lakkoofsa Fuulaa", "1–604 • Fuula ammaa: $currentPage"))
        val edit = EditText(activity).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "1–604"
            setBackgroundColor(Color.WHITE)
        }
        card.addView(edit)
        val dialog = AlertDialog.Builder(activity).setView(card)
            .setPositiveButton("Deemi") { _, _ ->
                val n = edit.text.toString().toIntOrNull()
                if (n != null && n in 1..TOTAL_PAGES) {
                    onSelectPage(n)
                }
            }
            .setNegativeButton("Haqi", null).create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            animateDialogCard(activity, card)
        }
        dialog.show()
    }

    private fun showSurahIndexDialog(
        activity: Activity,
        onSelectPage: (Int) -> Unit
    ) {
        val card = createCardContainer(activity)
        card.addView(createHeaderBanner(activity, "Baafata Suuraa", "Suuraa 1–114"))
        val scroll = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(activity, 360))
        }
        val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val dialog = AlertDialog.Builder(activity).setView(card).setNegativeButton("Cufi", null).create()
        SURAHS.forEachIndexed { idx, name ->
            val p = SURAH_PAGES[idx].coerceIn(1, TOTAL_PAGES)
            list.addView(createItemButton(activity, "${idx + 1}. $name", "Fuula $p") {
                dialog.dismiss()
                onSelectPage(p)
            })
        }
        scroll.addView(list)
        card.addView(scroll)
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            animateDialogCard(activity, card)
        }
        dialog.show()
    }

    private fun showJuzIndexDialog(
        activity: Activity,
        onSelectPage: (Int) -> Unit
    ) {
        val card = createCardContainer(activity)
        card.addView(createHeaderBanner(activity, "Baafata Juuzii", "Juuzii 1–30"))
        val scroll = ScrollView(activity).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(activity, 360))
        }
        val list = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        val dialog = AlertDialog.Builder(activity).setView(card).setNegativeButton("Cufi", null).create()
        JUZ_PAGES.forEachIndexed { idx, p ->
            list.addView(createItemButton(activity, "Juuzii ${idx + 1}", "Fuula $p") {
                dialog.dismiss()
                onSelectPage(p)
            })
        }
        scroll.addView(list)
        card.addView(scroll)
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
            animateDialogCard(activity, card)
        }
        dialog.show()
    }

    private fun createCardContainer(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 14))
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#FFFDF7"), Color.parseColor("#F5ECD4"), Color.parseColor("#EADCB8"))
        ).apply {
            cornerRadius = dp(context, 20).toFloat()
            setStroke(dp(context, 2), Color.parseColor("#D4AF37"))
        }
        elevation = dp(context, 12).toFloat()
    }

    private fun createHeaderBanner(context: Context, titleText: String, subtitleText: String): LinearLayout =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#083D27"), Color.parseColor("#146341"), Color.parseColor("#1D7A50"))
            ).apply {
                cornerRadius = dp(context, 14).toFloat()
                setStroke(dp(context, 1), Color.parseColor("#F3DC8D"))
            }
            addView(TextView(context).apply {
                text = titleText
                textSize = 16.5f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
            })
            if (subtitleText.isNotBlank()) {
                addView(TextView(context).apply {
                    text = subtitleText
                    textSize = 12f
                    setTextColor(Color.parseColor("#F6E5A8"))
                    setPadding(0, dp(context, 3), 0, 0)
                })
            }
        }

    private fun createItemButton(
        context: Context,
        label: String,
        badgeText: String,
        onClick: () -> Unit
    ): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isClickable = true
        isFocusable = true
        setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(context, 7) }
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#FAF2DC"))
        ).apply {
            cornerRadius = dp(context, 13).toFloat()
            setStroke(dp(context, 1), Color.parseColor("#D4AF37"))
        }
        addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = label
            textSize = 13.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#16261E"))
        })
        addView(TextView(context).apply {
            text = badgeText
            textSize = 11.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.parseColor("#0D472E"))
            setPadding(dp(context, 9), dp(context, 4), dp(context, 9), dp(context, 4))
            background = GradientDrawable().apply {
                cornerRadius = dp(context, 10).toFloat()
                setColor(Color.parseColor("#FCE9AC"))
                setStroke(dp(context, 1), Color.parseColor("#C59B27"))
            }
        })
        setOnClickListener { view ->
            view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(90).withEndAction { onClick() }.start()
            }.start()
        }
    }

    private fun animateDialogCard(context: Context, cardView: View) {
        cardView.alpha = 0f
        cardView.scaleX = 0.86f
        cardView.scaleY = 0.86f
        cardView.translationY = dp(context, 28).toFloat()
        cardView.animate()
            .alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setDuration(260)
            .setInterpolator(OvershootInterpolator(1.08f))
            .start()
    }
}
