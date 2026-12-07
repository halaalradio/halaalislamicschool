package com.halaalradio.app.quran

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.media.MediaPlayer
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class ArabicMushafActivity : Activity() {

    private enum class AppLang(val code: String) {
        OM("OM"),
        AR("AR"),
        EN("EN");

        fun next(): AppLang = when (this) {
            OM -> AR
            AR -> EN
            EN -> OM
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val totalPages = QuranDataManager.getTotalPages()
    private val bgColor = Color.parseColor("#FAF6EE")
    private val prefsName = "mushaf_prefs"
    private val keyLastPage = "last_page"
    private val keyBookmark = "bookmark_page"
    private val keyLang = "mushaf_lang"

    private lateinit var rootFrame: FrameLayout
    private lateinit var titleText: TextView
    private lateinit var langBtn: Button
    private lateinit var topBar: LinearLayout
    private lateinit var indexBtn: Button
    private lateinit var offlineBtn: Button
    private lateinit var viewPager: ViewPager2
    private lateinit var pageIndicator: TextView
    private lateinit var bottomBar: LinearLayout
    private lateinit var prevBtn: Button
    private lateinit var audioBtn: Button
    private lateinit var bookmarkBtn: Button
    private lateinit var nextBtn: Button
    private lateinit var fullBtn: Button
    private lateinit var exitFullBtn: Button

    private var currentLang = AppLang.OM
    private var currentPage = 604
    private var isFullScreen = false
    private var mediaPlayer: MediaPlayer? = null
    private var isPlayingAudio = false
    private var bulkDownloadJob: Job? = null

    private val juzPages = intArrayOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        202, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    private val surahsEn = arrayOf(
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

    private val surahsOm = arrayOf(
        "Al-Faatihah", "Al-Baqarah", "Aal-Imraan", "An-Nisaa",
        "Al-Maa'idah", "Al-An'aam", "Al-A'raaf", "Al-Anfaal",
        "At-Tawbah", "Yuunus", "Huud", "Yuusuf", "Ar-Ra'd",
        "Ibraahiim", "Al-Hijr", "An-Nahl", "Al-Israa", "Al-Kahf",
        "Maryam", "Xaahaa", "Al-Anbiyaa", "Al-Hajj",
        "Al-Mu'minuun", "An-Nuur", "Al-Furqaan", "Ash-Shu'araa",
        "An-Naml", "Al-Qasas", "Al-'Ankabuut", "Ar-Ruum",
        "Luqmaan", "As-Sajdah", "Al-Ahzaab", "Saba'", "Faaxir",
        "Yaasiin", "As-Saaffaat", "Saad", "Az-Zumar", "Ghaafir",
        "Fussilat", "Ash-Shuuraa", "Az-Zukhruf", "Ad-Dukhaan",
        "Al-Jaasiyah", "Al-Ahqaaf", "Muhammad", "Al-Fat'h",
        "Al-Hujuraat", "Qaaf", "Adh-Dhaariyaat", "Ax-Xuur",
        "An-Najm", "Al-Qamar", "Ar-Rahmaan", "Al-Waaqi'ah",
        "Al-Hadiid", "Al-Mujaadilah", "Al-Hashr",
        "Al-Mumtahanah", "As-Saff", "Al-Jumu'ah",
        "Al-Munaafiquun", "At-Taghaabun", "Ax-Xalaaq",
        "At-Tahriim", "Al-Mulk", "Al-Qalam", "Al-Haaqqah",
        "Al-Ma'aarij", "Nuuh", "Al-Jin", "Al-Muzzammil",
        "Al-Muddaththir", "Al-Qiyaamah", "Al-Insaan",
        "Al-Mursalaat", "An-Naba'", "An-Naazi'aat", "'Abasa",
        "At-Takwiir", "Al-Infixaar", "Al-Muxaffifiin",
        "Al-Inshiqaaq", "Al-Buruuj", "Ax-Xaariq", "Al-A'laa",
        "Al-Ghaashiyah", "Al-Fajr", "Al-Balad", "Ash-Shams",
        "Al-Layl", "Ad-Duhaa", "Ash-Sharh", "Ax-Xiin",
        "Al-'Alaq", "Al-Qadr", "Al-Bayyinah",
        "Az-Zalzalah", "Al-'Aadiyaat", "Al-Qaari'ah",
        "At-Takaasur", "Al-'Asr", "Al-Humazah", "Al-Fiil",
        "Quraysh", "Al-Maa'uun", "Al-Kawthar", "Al-Kaafiruun",
        "An-Nasr", "Al-Masad", "Al-Ikhlaas", "Al-Falaq", "An-Naas"
    )

    private val surahsAr = arrayOf(
        "الفاتحة", "البقرة", "آل عمران", "النساء",
        "المائدة", "الأنعام", "الأعراف", "الأنفال",
        "التوبة", "يونس", "هود", "يوسف", "الرعد",
        "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف",
        "مريم", "طه", "الأنبياء", "الحج",
        "المؤمنون", "النور", "الفرقان", "الشعراء",
        "النمل", "القصص", "العنكبوت", "الروم",
        "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر",
        "يس", "الصافات", "ص", "الزمر", "غافر",
        "فصلت", "الشورى", "الزخرف", "الدخان",
        "الجاثية", "الأحقاف", "محمد", "الفتح",
        "الحجرات", "ق", "الذاريات", "الطور",
        "النجم", "القمر", "الرحمن", "الواقعة",
        "الحديد", "المجادلة", "الحشر",
        "الممتحنة", "الصف", "الجمعة",
        "المنافقون", "التغابن", "الطلاق",
        "التحريم", "الملك", "القلم", "الحاقة",
        "المعارج", "نوح", "الجن", "المزمل",
        "المدثر", "القيامة", "الإنسان",
        "المرسلات", "النبأ", "النازعات", "عبس",
        "التكوير", "الإنفطار", "المطففين",
        "الإنشقاق", "البروج", "الطارق", "الأعلى",
        "الغاشية", "الفجر", "البلد", "الشمس",
        "الليل", "الضحى", "الشرح", "التين",
        "العلق", "القدر", "البينة",
        "الزلزلة", "العاديات", "القارعة",
        "التكاثر", "العصر", "الهمزة", "الفيل",
        "قريش", "الماعون", "الكوثر", "الكافرون",
        "النصر", "المسد", "الإخلاص", "الفلق", "الناس"
    )

    private val surahSlugs = arrayOf(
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

    private val surahPages = intArrayOf(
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

    private fun tr(om: String, ar: String, en: String): String = when (currentLang) {
        AppLang.OM -> om
        AppLang.AR -> ar
        AppLang.EN -> en
    }

    private fun pageToPosition(page: Int): Int {
        val safe = page.coerceIn(1, totalPages)
        return (totalPages - safe).coerceIn(0, totalPages - 1)
    }

    private fun positionToPage(position: Int): Int {
        val safePos = position.coerceIn(0, totalPages - 1)
        return (totalPages - safePos).coerceIn(1, totalPages)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL

        val prefs = getSharedPreferences(prefsName, MODE_PRIVATE)
        currentLang = when (prefs.getString(keyLang, AppLang.OM.code)) {
            AppLang.AR.code -> AppLang.AR
            AppLang.EN.code -> AppLang.EN
            else -> AppLang.OM
        }

        val savedLast = prefs.getInt(keyLastPage, totalPages)
        currentPage = if (intent.hasExtra("page")) {
            intent.getIntExtra("page", totalPages).coerceIn(1, totalPages)
        } else {
            savedLast.coerceIn(1, totalPages)
        }

        rootFrame = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(bgColor)
        }

        val mainColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(bgColor)
        }

        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 10, 12, 8)
            setBackgroundColor(Color.parseColor("#0C472C"))
        }

        titleText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        langBtn = Button(this).apply {
            textSize = 11f
            setOnClickListener {
                currentLang = currentLang.next()
                prefs.edit().putString(keyLang, currentLang.code).apply()
                applyLanguageTexts()
                updateControls(currentPage)
            }
        }

        offlineBtn = Button(this).apply {
            textSize = 11f
            setOnClickListener { showOfflineMenuDialog() }
        }

        indexBtn = Button(this).apply {
            textSize = 11f
            setOnClickListener { showIndexDialog() }
        }

        topBar.addView(titleText)
        topBar.addView(langBtn)
        topBar.addView(offlineBtn)
        topBar.addView(indexBtn)

        pageIndicator = TextView(this).apply {
            textSize = 13.5f
            setTextColor(Color.parseColor("#1B4332"))
            gravity = Gravity.CENTER
            setPadding(12, 8, 12, 6)
        }

        viewPager = ViewPager2(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            offscreenPageLimit = 1
            adapter = MushafPagesAdapter()
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    val pageNum = positionToPage(position)
                    if (pageNum != currentPage && isPlayingAudio) {
                        stopAudio()
                    }
                    currentPage = pageNum
                    prefs.edit().putInt(keyLastPage, currentPage).apply()
                    updateControls(currentPage)
                }
            })
        }

        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(8, 8, 8, 14)
        }

        prevBtn = Button(this).apply {
            text = "◀ -1"
            textSize = 11f
            setOnClickListener {
                if (currentPage > 1) {
                    goToPage(currentPage - 1)
                }
            }
        }

        audioBtn = Button(this).apply {
            textSize = 11f
            setOnClickListener { toggleAudioForCurrentPage() }
        }

        bookmarkBtn = Button(this).apply {
            textSize = 11f
            setOnClickListener { saveBookmark() }
        }

        nextBtn = Button(this).apply {
            text = "+1 ▶"
            textSize = 11f
            setOnClickListener {
                if (currentPage < totalPages) {
                    goToPage(currentPage + 1)
                }
            }
        }

        fullBtn = Button(this).apply {
            textSize = 11f
            setOnClickListener { setFullScreenMode(true) }
        }

        bottomBar.addView(prevBtn)
        bottomBar.addView(audioBtn)
        bottomBar.addView(bookmarkBtn)
        bottomBar.addView(nextBtn)
        bottomBar.addView(fullBtn)

        mainColumn.addView(topBar)
        mainColumn.addView(pageIndicator)
        mainColumn.addView(viewPager)
        mainColumn.addView(bottomBar)

        exitFullBtn = Button(this).apply {
            textSize = 12f
            visibility = View.GONE
            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            )
            lp.setMargins(16, 24, 16, 16)
            layoutParams = lp
            setOnClickListener { setFullScreenMode(false) }
        }

        rootFrame.addView(mainColumn)
        rootFrame.addView(exitFullBtn)

        ViewCompat.setOnApplyWindowInsetsListener(rootFrame) { v, insets ->
            if (isFullScreen) {
                v.setPadding(0, 0, 0, 0)
            } else {
                val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            }
            insets
        }

        setContentView(rootFrame)

        applyLanguageTexts()
        viewPager.setCurrentItem(pageToPosition(currentPage), false)
        updateControls(currentPage)
    }

    private fun applyLanguageTexts() {
        titleText.text = tr(
            "المصحف • Qur'aana",
            "المصحف الشريف",
            "Mushaf • Holy Quran"
        )
        langBtn.text = currentLang.code
        offlineBtn.text = tr("⬇ Offline", "⬇ أوفلاين", "⬇ Offline")
        indexBtn.text = tr("Baafata", "الفهرس", "Index")
        bookmarkBtn.text = tr("🔖 Kuusi", "🔖 حفظ", "🔖 Save")
        fullBtn.text = tr("⛶ Guutuu", "⛶ ملء الشاشة", "⛶ Full")
        exitFullBtn.text = tr("✕ Ba'i", "✕ خروج", "✕ Exit")
    }

    override fun onResume() {
        super.onResume()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (isFullScreen) {
            setFullScreenMode(true)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (currentPage > 1) {
                        goToPage(currentPage - 1)
                    }
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (currentPage < totalPages) {
                        goToPage(currentPage + 1)
                    }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun setFullScreenMode(enable: Boolean) {
        isFullScreen = enable
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        topBar.visibility = if (enable) View.GONE else View.VISIBLE
        pageIndicator.visibility = if (enable) View.GONE else View.VISIBLE
        bottomBar.visibility = if (enable) View.GONE else View.VISIBLE
        exitFullBtn.visibility = if (enable) View.VISIBLE else View.GONE

        if (enable) {
            rootFrame.setPadding(0, 0, 0, 0)
            window.decorView.systemUiVisibility =
                (View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
        ViewCompat.requestApplyInsets(rootFrame)
    }

    private fun getJuzForPage(page: Int): Int {
        var juz = 1
        for (p in juzPages) {
            if (page >= p) juz++ else break
        }
        return (juz - 1).coerceIn(1, 30)
    }

    private fun getSurahIndexForPage(page: Int): Int {
        var idx = 0
        for (i in surahPages.indices) {
            if (page >= surahPages[i]) idx = i else break
        }
        return idx + 1
    }

    private fun getSurahNameByIndex(surahIndexOneBased: Int): String {
        val idx = (surahIndexOneBased - 1).coerceIn(0, surahsEn.lastIndex)
        return when (currentLang) {
            AppLang.OM -> surahsOm[idx]
            AppLang.AR -> surahsAr[idx]
            AppLang.EN -> surahsEn[idx]
        }
    }

    private fun getSurahNameForPage(page: Int): String {
        return getSurahNameByIndex(getSurahIndexForPage(page))
    }

    private fun updateControls(page: Int) {
        val offline = QuranDownloadManager.isPageDownloaded(this, page)
        val statusText = if (offline) {
            tr("✓ Offline", "✓ أوفلاين", "✓ Offline")
        } else {
            tr("Online / Buufadhu", "متصل / تحميل", "Online / Download")
        }
        val surahName = getSurahNameForPage(page)
        val juz = getJuzForPage(page)
        val pageWord = tr("Fuula", "صفحة", "Page")
        val juzWord = tr("Juuzii", "جزء", "Juz")
        pageIndicator.text = "$pageWord $page / $totalPages • $surahName • $juzWord $juz • $statusText"
        prevBtn.isEnabled = page > 1
        nextBtn.isEnabled = page < totalPages
        audioBtn.text = if (isPlayingAudio) {
            tr("⏹ Dhaabi", "⏹ إيقاف", "⏹ Stop")
        } else {
            tr("🔊 Sudais", "🔊 السديس", "🔊 Sudais")
        }
    }

    private fun goToPage(targetPage: Int) {
        val safe = targetPage.coerceIn(1, totalPages)
        if (safe != currentPage && isPlayingAudio) {
            stopAudio()
        }
        currentPage = safe
        getSharedPreferences(prefsName, MODE_PRIVATE).edit().putInt(keyLastPage, currentPage).apply()
        viewPager.setCurrentItem(pageToPosition(currentPage), true)
        updateControls(currentPage)
    }

    private fun saveBookmark() {
        getSharedPreferences(prefsName, MODE_PRIVATE).edit().putInt(keyBookmark, currentPage).apply()
        Toast.makeText(
            this,
            tr(
                "Mallattoo (Bookmark) fuula $currentPage irratti kuufameera.",
                "تم حفظ العلامة في الصفحة $currentPage.",
                "Bookmark saved on page $currentPage."
            ),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun showIndexDialog() {
        val options = arrayOf(
            tr("Baafata Suuraa (1–114)", "فهرس السور (1–114)", "Surah Index (1–114)"),
            tr("Lakkoofsa Fuulaatti Ce'i (1–604)", "الانتقال إلى رقم الصفحة (1–604)", "Go to Page (1–604)"),
            tr("Baafata Juuzii (1–30)", "فهرس الأجزاء (1–30)", "Juz Index (1–30)"),
            tr("Mallattoo (Bookmark) Kuufametti Deebi'i", "العودة إلى العلامة المحفوظة", "Go to Saved Bookmark")
        )
        AlertDialog.Builder(this)
            .setTitle(tr("Baafata Mus'hafaa", "فهرس المصحف", "Mushaf Index"))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showSurahPickerDialog()
                    1 -> showPageNumberDialog()
                    2 -> showJuzPickerDialog()
                    3 -> {
                        val bm = getSharedPreferences(prefsName, MODE_PRIVATE).getInt(keyBookmark, totalPages)
                        goToPage(bm)
                    }
                }
            }
            .setNegativeButton(tr("Cufi", "إغلاق", "Close"), null)
            .show()
    }

    private fun showPageNumberDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = tr("1–604 (Amma: $currentPage)", "1–604 (الحالية: $currentPage)", "1–604 (Current: $currentPage)")
            setPadding(36, 24, 36, 24)
        }
        AlertDialog.Builder(this)
            .setTitle(tr("Lakkoofsa Fuulaa (1–604)", "رقم الصفحة (1–604)", "Page Number (1–604)"))
            .setView(input)
            .setPositiveButton(tr("Deemi", "انتقال", "Go")) { _, _ ->
                val num = input.text.toString().trim().toIntOrNull()
                if (num != null && num in 1..totalPages) {
                    goToPage(num)
                } else {
                    Toast.makeText(
                        this,
                        tr(
                            "Lakkoofsa 1 hanga 604 gidduu galchi",
                            "أدخل رقماً بين 1 و 604",
                            "Enter a number between 1 and 604"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(tr("Haqi", "إلغاء", "Cancel"), null)
            .show()
    }

    private fun showJuzPickerDialog() {
        val labels = Array(juzPages.size) { idx ->
            tr(
                "Juuzii ${idx + 1} — Fuula ${juzPages[idx]}",
                "الجزء ${idx + 1} — صفحة ${juzPages[idx]}",
                "Juz ${idx + 1} — Page ${juzPages[idx]}"
            )
        }
        AlertDialog.Builder(this)
            .setTitle(tr("Baafata Juuzii (1–30)", "فهرس الأجزاء (1–30)", "Juz Index (1–30)"))
            .setItems(labels) { _, which ->
                goToPage(juzPages[which])
            }
            .setNegativeButton(tr("Cufi", "إغلاق", "Close"), null)
            .show()
    }

    private fun showSurahPickerDialog() {
        val allLabels = ArrayList<String>(surahsEn.size)
        for (i in surahsEn.indices) {
            val sName = getSurahNameByIndex(i + 1)
            allLabels.add(
                tr(
                    "${i + 1}. $sName — Fuula ${surahPages[i]}",
                    "${i + 1}. $sName — صفحة ${surahPages[i]}",
                    "${i + 1}. $sName — Page ${surahPages[i]}"
                )
            )
        }
        val filteredIndices = ArrayList<Int>(surahsEn.size)
        for (i in surahsEn.indices) filteredIndices.add(i)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 16, 24, 12)
        }

        val searchBox = EditText(this).apply {
            hint = tr("Suuraa ykn lakkoofsa barbaadi...", "ابحث عن سورة أو رقم...", "Search surah or number...")
            inputType = InputType.TYPE_CLASS_TEXT
        }

        val listView = ListView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                650
            )
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, allLabels.toMutableList())
        listView.adapter = adapter

        val dialog = AlertDialog.Builder(this)
            .setTitle(tr("Baafata Suuraa (1–114)", "فهرس السور (1–114)", "Surah Index (1–114)"))
            .setView(container)
            .setNegativeButton(tr("Cufi", "إغلاق", "Close"), null)
            .create()

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
                filteredIndices.clear()
                val shown = mutableListOf<String>()
                for (idx in surahsEn.indices) {
                    val nameEn = surahsEn[idx].lowercase(Locale.ROOT)
                    val nameOm = surahsOm[idx].lowercase(Locale.ROOT)
                    val nameAr = surahsAr[idx]
                    val numStr = (idx + 1).toString()
                    if (q.isEmpty() || nameEn.contains(q) || nameOm.contains(q) || nameAr.contains(q) || numStr.contains(q)) {
                        filteredIndices.add(idx)
                        shown.add(allLabels[idx])
                    }
                }
                adapter.clear()
                adapter.addAll(shown)
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        listView.setOnItemClickListener { _, _, position, _ ->
            val surahIdx = filteredIndices.getOrNull(position) ?: return@setOnItemClickListener
            dialog.dismiss()
            goToPage(surahPages[surahIdx])
        }

        container.addView(searchBox)
        container.addView(listView)
        dialog.show()
    }

    private fun showOfflineMenuDialog() {
        val downloadedCount = QuranDownloadManager.getDownloadedCount(this)
        val options = arrayOf(
            tr(
                "⚡ Quraana Guutuu (1–604) Buufadhu ($downloadedCount / $totalPages)",
                "⚡ تحميل المصحف كاملاً (1–604) ($downloadedCount / $totalPages)",
                "⚡ Download Full Quran (1–604) ($downloadedCount / $totalPages)"
            ),
            tr(
                "⬇ Fuula $currentPage Qofa Buufadhu",
                "⬇ تحميل الصفحة $currentPage فقط",
                "⬇ Download Page $currentPage Only"
            ),
            tr(
                "🗑 Fuulota Offline Kuufaman Haqi",
                "🗑 حذف الصفحات المحفوظة أوفلاين",
                "🗑 Delete Offline Pages"
            )
        )

        AlertDialog.Builder(this)
            .setTitle(tr("Offline Manager", "إدارة التحميل دون إنترنت", "Offline Manager"))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> startDownloadAllPages()
                    1 -> downloadSinglePageNow(currentPage)
                    2 -> {
                        bulkDownloadJob?.cancel()
                        QuranDownloadManager.deleteAllDownloaded(this)
                        viewPager.adapter?.notifyDataSetChanged()
                        updateControls(currentPage)
                        Toast.makeText(
                            this,
                            tr(
                                "Fuulonni offline kuufaman haqamaniiru.",
                                "تم حذف الصفحات المحفوظة.",
                                "Downloaded offline pages deleted."
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNegativeButton(tr("Cufi", "إغلاق", "Close"), null)
            .show()
    }

    private fun downloadSinglePageNow(page: Int) {
        scope.launch {
            val ok = QuranDownloadManager.downloadPage(this@ArabicMushafActivity, page, forceOverwrite = true)
            if (ok) {
                viewPager.adapter?.notifyItemChanged(pageToPosition(page))
                updateControls(currentPage)
                Toast.makeText(
                    this@ArabicMushafActivity,
                    tr(
                        "Fuula $page buufameera.",
                        "تم تحميل الصفحة $page.",
                        "Page $page downloaded."
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val err = QuranDownloadManager.lastError ?: tr(
                    "Buusuun hin danda'amne",
                    "تعذر التحميل",
                    "Download failed"
                )
                Toast.makeText(this@ArabicMushafActivity, err, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startDownloadAllPages() {
        if (bulkDownloadJob?.isActive == true) {
            Toast.makeText(
                this,
                tr("Buufamni duraan deemaa jira...", "التحميل قيد التنفيذ بالفعل...", "Download is already running..."),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(14))
            background = MushafPageUi.roundedBg(
                fillColor = MushafPageUi.cardWhite,
                radiusDp = dp(14).toFloat(),
                strokeColor = MushafPageUi.emeraldMid,
                strokeWidthDp = dp(1)
            )
        }

        val mbText = TextView(this).apply {
            text = tr("0.0 MB buufame • 0%", "0.0 ميجابايت • 0%", "0.0 MB downloaded • 0%")
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(MushafPageUi.emeraldDark)
        }

        val pageDetailText = TextView(this).apply {
            text = tr(
                "Qophii buufannaa fuulota 1–$totalPages...",
                "جاري تجهيز تحميل الصفحات 1–$totalPages...",
                "Preparing download for pages 1–$totalPages..."
            )
            textSize = 12.5f
            setTextColor(MushafPageUi.textMuted)
            setPadding(0, dp(4), 0, dp(12))
        }

        val trackHeight = dp(18)
        val barTrack = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                trackHeight
            )
            background = MushafPageUi.roundedBg(
                fillColor = Color.parseColor("#DCECE3"),
                radiusDp = (trackHeight / 2).toFloat()
            )
            clipChildren = true
            clipToPadding = true
        }

        val greenFill = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT)
            background = MushafPageUi.roundedBg(
                fillColor = Color.parseColor("#16A34A"),
                radiusDp = (trackHeight / 2).toFloat()
            )
        }

        val glowSweep = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(64), ViewGroup.LayoutParams.MATCH_PARENT)
            background = MushafPageUi.roundedBg(
                fillColor = Color.parseColor("#88BBF7D0"),
                radiusDp = (trackHeight / 2).toFloat()
            )
            alpha = 0.75f
        }

        barTrack.addView(greenFill)
        barTrack.addView(glowSweep)

        val statsText = TextView(this).apply {
            text = tr("Buufame: 0 | Kufe: 0", "تم: 0 | فشل: 0", "Done: 0 | Failed: 0")
            textSize = 12f
            setTextColor(MushafPageUi.textDark)
            setPadding(0, dp(10), 0, 0)
        }

        card.addView(mbText)
        card.addView(pageDetailText)
        card.addView(barTrack)
        card.addView(statsText)

        val glowAnimator = ValueAnimator.ofFloat(-1f, 1f).apply {
            duration = 1100L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val frac = anim.animatedValue as Float
                val trackW = barTrack.width
                if (trackW > 0) {
                    val fillW = greenFill.layoutParams.width.coerceAtLeast(dp(24))
                    val travel = (fillW + glowSweep.width).coerceAtLeast(dp(64))
                    glowSweep.translationX = (frac * 0.5f + 0.5f) * travel - glowSweep.width
                }
            }
        }

        val progressDialog = AlertDialog.Builder(this)
            .setTitle(tr("Quraana Guutuu Buufadhu", "تحميل المصحف كاملاً", "Download Full Quran"))
            .setView(card)
            .setCancelable(false)
            .setNegativeButton(tr("Dhaabi", "إيقاف", "Stop")) { _, _ ->
                bulkDownloadJob?.cancel()
            }
            .create()

        progressDialog.setOnShowListener { glowAnimator.start() }
        progressDialog.setOnDismissListener { glowAnimator.cancel() }
        progressDialog.show()

        bulkDownloadJob = scope.launch {
            val (downloaded, failed) = QuranDownloadManager.downloadAllPages(
                context = this@ArabicMushafActivity,
                startPage = 1,
                endPage = totalPages
            ) { prog ->
                val doneTotal = (prog.downloadedCount + prog.failedCount).coerceAtMost(prog.totalPages)
                val pct = if (prog.totalPages > 0) {
                    ((doneTotal * 100f) / prog.totalPages).toInt().coerceIn(0, 100)
                } else 0
                val mb = prog.downloadedBytes / (1024.0 * 1024.0)

                mbText.text = tr(
                    String.format(Locale.US, "%.1f MB buufame • %d%%", mb, pct),
                    String.format(Locale.US, "%.1f ميجابايت • %d%%", mb, pct),
                    String.format(Locale.US, "%.1f MB downloaded • %d%%", mb, pct)
                )
                pageDetailText.text = tr(
                    "Fuula ${prog.currentPage} • $doneTotal / ${prog.totalPages}",
                    "صفحة ${prog.currentPage} • $doneTotal / ${prog.totalPages}",
                    "Page ${prog.currentPage} • $doneTotal / ${prog.totalPages}"
                )
                statsText.text = tr(
                    "Buufame: ${prog.downloadedCount} | Kufe: ${prog.failedCount}",
                    "تم: ${prog.downloadedCount} | فشل: ${prog.failedCount}",
                    "Done: ${prog.downloadedCount} | Failed: ${prog.failedCount}"
                )

                val trackW = barTrack.width
                if (trackW > 0) {
                    val targetW = ((trackW * pct) / 100f).toInt().coerceIn(if (pct > 0) dp(16) else 0, trackW)
                    greenFill.layoutParams = FrameLayout.LayoutParams(
                        targetW,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    greenFill.requestLayout()
                }
            }

            glowAnimator.cancel()
            if (progressDialog.isShowing) {
                progressDialog.dismiss()
            }
            updateControls(currentPage)
            val totalMb = QuranDownloadManager.getDownloadedBytes(this@ArabicMushafActivity) / (1024.0 * 1024.0)
            Toast.makeText(
                this@ArabicMushafActivity,
                tr(
                    String.format(Locale.US, "Xumurame: %d buufame (%.1f MB), %d kufe.", downloaded, totalMb, failed),
                    String.format(Locale.US, "اكتمل: %d تم (%.1f ميجابايت)، %d فشل.", downloaded, totalMb, failed),
                    String.format(Locale.US, "Completed: %d done (%.1f MB), %d failed.", downloaded, totalMb, failed)
                ),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun getAudioCandidates(page: Int): List<String> {
        val base = "https://raw.githubusercontent.com/shittushittu0519-lab/sudais/main"
        val surahNum = getSurahIndexForPage(page)
        val p4 = surahNum.toString().padStart(4, '0')
        val p3 = surahNum.toString().padStart(3, '0')
        val p2 = surahNum.toString().padStart(2, '0')
        val slug = surahSlugs.getOrNull(surahNum - 1).orEmpty()
        val list = ArrayList<String>(8)
        if (slug.isNotBlank()) {
            list.add("$base/$p4-$slug.mp3")
            list.add("$base/$p3-$slug.mp3")
            list.add("$base/$p2-$slug.mp3")
            list.add("$base/$surahNum-$slug.mp3")
        }
        list.add("$base/$p3.mp3")
        list.add("$base/$p4.mp3")
        list.add("$base/$surahNum.mp3")
        list.add("$base/$page.mp3")
        return list.distinct()
    }

    private fun toggleAudioForCurrentPage() {
        if (isPlayingAudio) {
            stopAudio()
            return
        }
        val candidates = getAudioCandidates(currentPage)
        tryNextAudioCandidate(candidates, 0)
    }

    private fun tryNextAudioCandidate(candidates: List<String>, index: Int) {
        if (index >= candidates.size) {
            stopAudio()
            Toast.makeText(
                this,
                tr(
                    "Sagalee Sudais fuula $currentPage taphachuun hin danda'amne.",
                    "تعذر تشغيل تلاوة السديس للصفحة $currentPage.",
                    "Unable to play Sudais audio for page $currentPage."
                ),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(candidates[index])
                setOnPreparedListener {
                    isPlayingAudio = true
                    updateControls(currentPage)
                    start()
                }
                setOnCompletionListener {
                    stopAudio()
                }
                setOnErrorListener { _, _, _ ->
                    tryNextAudioCandidate(candidates, index + 1)
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            tryNextAudioCandidate(candidates, index + 1)
        }
    }

    private fun stopAudio() {
        isPlayingAudio = false
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        updateControls(currentPage)
    }

    override fun onDestroy() {
        stopAudio()
        bulkDownloadJob?.cancel()
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        scope.cancel()
        super.onDestroy()
    }

    private inner class MushafPagesAdapter : RecyclerView.Adapter<PageViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
            val frame = FrameLayout(parent.context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(bgColor)
            }

            val imageView = ImageView(parent.context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
            }

            val progressBar = ProgressBar(parent.context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            }

            val errorContainer = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                visibility = View.GONE
                setPadding(24, 16, 24, 16)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            }

            val retryBtn = Button(parent.context).apply {
                text = tr("Irra deebi'ii yaali", "إعادة المحاولة", "Retry")
            }

            val errorText = TextView(parent.context).apply {
                textSize = 12f
                setTextColor(Color.parseColor("#842029"))
                gravity = Gravity.CENTER
                setPadding(12, 10, 12, 0)
            }

            errorContainer.addView(retryBtn)
            errorContainer.addView(errorText)

            frame.addView(imageView)
            frame.addView(progressBar)
            frame.addView(errorContainer)

            return PageViewHolder(frame, imageView, progressBar, errorContainer, retryBtn, errorText)
        }

        override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
            val pageNumber = positionToPage(position)
            holder.bind(pageNumber)
        }

        override fun getItemCount(): Int = totalPages

        override fun onViewRecycled(holder: PageViewHolder) {
            holder.loadJob?.cancel()
            holder.imageView.setImageBitmap(null)
            super.onViewRecycled(holder)
        }
    }

    private inner class PageViewHolder(
        root: FrameLayout,
        val imageView: ImageView,
        val progressBar: ProgressBar,
        val errorContainer: LinearLayout,
        val retryBtn: Button,
        val errorText: TextView
    ) : RecyclerView.ViewHolder(root) {

        var loadJob: Job? = null

        fun bind(pageNumber: Int) {
            loadJob?.cancel()
            imageView.setImageBitmap(null)
            errorContainer.visibility = View.GONE
            errorText.text = ""
            progressBar.visibility = View.VISIBLE

            retryBtn.text = tr("Irra deebi'ii yaali", "إعادة المحاولة", "Retry")
            retryBtn.setOnClickListener {
                loadPage(pageNumber, forceDownload = true)
            }

            if (itemView.width > 0 && itemView.height > 0) {
                loadPage(pageNumber, forceDownload = false)
            } else {
                itemView.post {
                    @Suppress("DEPRECATION")
                    if (adapterPosition != RecyclerView.NO_POSITION) {
                        loadPage(pageNumber, forceDownload = false)
                    }
                }
            }
        }

        private fun loadPage(pageNumber: Int, forceDownload: Boolean) {
            loadJob?.cancel()
            errorContainer.visibility = View.GONE
            errorText.text = ""
            progressBar.visibility = View.VISIBLE

            val reqWidth = itemView.width.coerceAtLeast(1080)
            val reqHeight = itemView.height.coerceAtLeast(1920)

            loadJob = scope.launch {
                val context = itemView.context.applicationContext
                var failureReason: String? = null

                val bitmap = withContext(Dispatchers.IO) {
                    var file: File? = QuranDownloadManager.getPageFile(context, pageNumber)
                    val existsValid = file != null && file.exists() && file.length() > 0L

                    if (forceDownload || !existsValid) {
                        val downloaded = QuranDownloadManager.downloadPage(
                            context = context,
                            page = pageNumber,
                            forceOverwrite = forceDownload
                        )
                        if (!downloaded && !existsValid) {
                            failureReason = QuranDownloadManager.lastError
                                ?: "Download failed (page $pageNumber)"
                            return@withContext null
                        }
                        file = QuranDownloadManager.getPageFile(context, pageNumber)
                    }

                    if (file != null && file.exists() && file.length() > 0L) {
                        val decoded = decodeSampledBitmap(
                            file,
                            reqWidth = reqWidth,
                            reqHeight = reqHeight
                        )
                        if (decoded == null) {
                            failureReason = "Invalid image / decode failed: ${QuranDataManager.getPageImageUrl(pageNumber)}"
                        }
                        decoded
                    } else {
                        failureReason = QuranDownloadManager.lastError
                            ?: "File missing (page $pageNumber)"
                        null
                    }
                }

                progressBar.visibility = View.GONE

                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                    errorContainer.visibility = View.GONE
                    errorText.text = ""
                    if (viewPager.currentItem == pageToPosition(pageNumber)) {
                        updateControls(pageNumber)
                    }
                } else {
                    imageView.setImageBitmap(null)
                    errorText.text = failureReason ?: tr(
                        "Dogoggora hin beekamne",
                        "خطأ غير معروف",
                        "Unknown error"
                    )
                    errorContainer.visibility = View.VISIBLE
                }
            }
        }

        private fun decodeSampledBitmap(
            file: File,
            reqWidth: Int,
            reqHeight: Int
        ): Bitmap? {
            return try {
                val bounds = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }

                BitmapFactory.decodeFile(file.absolutePath, bounds)

                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    return null
                }

                val options = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(
                        bounds,
                        reqWidth.coerceAtLeast(1080),
                        reqHeight.coerceAtLeast(1920)
                    )
                    inJustDecodeBounds = false
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }

                BitmapFactory.decodeFile(file.absolutePath, options)
            } catch (e: Exception) {
                null
            }
        }

        private fun calculateInSampleSize(
            options: BitmapFactory.Options,
            reqWidth: Int,
            reqHeight: Int
        ): Int {
            val width = options.outWidth
            val height = options.outHeight

            var sample = 1

            while (
                width / (sample * 2) >= reqWidth &&
                height / (sample * 2) >= reqHeight
            ) {
                sample *= 2
            }

            return sample
        }
    }
}
