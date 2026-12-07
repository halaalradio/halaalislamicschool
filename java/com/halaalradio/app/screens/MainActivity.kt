package com.halaalradio.app.screens

import android.Manifest
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.halaalradio.app.R
import com.halaalradio.app.all_radio.AllRadioStationsActivity
import com.halaalradio.app.kalaalndara_islaamaa.KalaandaraIslaamaaActivity
import com.halaalradio.app.marriage.MarriageActivity
import com.halaalradio.app.media.BloggerNewsHelper
import com.halaalradio.app.media.RadioService
import com.halaalradio.app.prayer.DailyRescheduler
import com.halaalradio.app.prayer.PrayerCalculator
import com.halaalradio.app.qiblaa.QiblaActivity
import com.halaalradio.app.qiblaa.location.HalaalRadioBackgroundLocation
import com.halaalradio.app.qindaaina.FuulaQindaainaa
import com.halaalradio.app.qindaaina.SettingsPreferences
import com.halaalradio.app.salaata.hordoffii.BarnootaSalaataa
import com.halaalradio.app.salaata.hordoffii.HordoffiiSalaataa
import com.halaalradio.app.salaata.wuduu.WuduActivity
import com.halaalradio.app.salaata.xahraa.TaharahActivity
import com.halaalradio.app.salaata.zakaa.ZakatActivity
import com.halaalradio.app.salaata.zikri.ZikrActivity
import com.halaalradio.qindaaina.argama_masjiidaa.NearbyMosquesScreen
import com.halaalradio.screens.PrayerLocationHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private enum class SubScreenMode {
        HOME,
        BOOKS,
        NEARBY_MOSQUES,
        IN_APP_MAP,
        FUULA_QINDAINAA
    }

    private lateinit var homeScreen: HomeScreen
    private lateinit var floatingNavController: FloatingNavigationBar.Controller
    private var animatedMenuController: MainMenuView.AnimatedMenuController? = null

    private val handler = Handler(Looper.getMainLooper())

    private var isPlayingRadio = false
    private var currentSubScreen: SubScreenMode = SubScreenMode.HOME
    private var hasCheckedFullScreenAlarm = false
    private var hasPromptedExactAlarm = false
    private var lastAlertedPrayerKey: String? = null
    private var currentLang: String = SettingsPreferences.LANG_OROMO
    private var lastLocationLabelText: String = ""
    private var lastCountryName: String = ""
    private var hasResolvedLiveLocation: Boolean = false
    private var isGpsOffNotice: Boolean = false
    private var isLocationPermissionDenied: Boolean = false

    private var prayerLatitude = 8.54
    private var prayerLongitude = 39.27

    private val locationMovedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != HalaalRadioBackgroundLocation.ACTION_LOCATION_MOVED) return
            val lat = intent.getDoubleExtra("latitude", Double.NaN)
            val lng = intent.getDoubleExtra("longitude", Double.NaN)
            if (lat.isNaN() || lng.isNaN()) return

            val movedLocation = Location("background_update").apply {
                latitude = lat
                longitude = lng
                time = intent.getLongExtra("timestamp", System.currentTimeMillis())
            }
            applyResolvedLocation(movedLocation, rescheduleAlarms = true)
        }
    }

    private val timeRunnable = object : Runnable {
        override fun run() {
            updateClockAndPrayers()
            handler.postDelayed(this, 1000L)
        }
    }

    private fun getSavedLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(
            SettingsPreferences.PREFS_APP_SETTINGS,
            Context.MODE_PRIVATE
        )
        return prefs.getString(
            SettingsPreferences.KEY_LANGUAGE,
            SettingsPreferences.LANG_OROMO
        ) ?: SettingsPreferences.LANG_OROMO
    }

    private fun buildLocale(lang: String): Locale {
        return when (lang) {
            SettingsPreferences.LANG_ARABIC -> Locale("ar")
            SettingsPreferences.LANG_ENGLISH -> Locale.ENGLISH
            else -> Locale("om", "ET")
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val lang = getSavedLanguage(newBase)
        val locale = buildLocale(lang)
        Locale.setDefault(locale)

        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)

        val localizedContext = newBase.createConfigurationContext(config)
        super.attachBaseContext(localizedContext)
    }

    private fun applyLanguageDirection() {
        val isArabic = currentLang == SettingsPreferences.LANG_ARABIC
        window.decorView.layoutDirection =
            if (isArabic) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
    }

    private fun tr(om: String, en: String, ar: String): String {
        return when (currentLang) {
            SettingsPreferences.LANG_ENGLISH -> en
            SettingsPreferences.LANG_ARABIC -> ar
            else -> om
        }
    }

    private fun localizePrayerName(prayerKey: String, isTomorrowSubhii: Boolean = false): String {
        if (isTomorrowSubhii) {
            return tr("Subhii Boruu", "Tomorrow's Fajr", "فجر الغد")
        }
        return when (prayerKey.lowercase(Locale.ROOT)) {
            "subhii", "fajr" -> tr("Subhii", "Fajr", "الفجر")
            "zuhrii", "dhuhr" -> tr("Zuhrii", "Dhuhr", "الظهر")
            "asrii", "asr" -> tr("Asrii", "Asr", "العصر")
            "maghrib" -> tr("Maghrib", "Maghrib", "المغرب")
            "ishaa", "isha" -> tr("Ishaa", "Isha", "العشاء")
            else -> prayerKey
        }
    }

    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
            val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fine || coarse) {
                isLocationPermissionDenied = false
                fetchUserLocation(forceFresh = true)
            } else {
                isLocationPermissionDenied = true
                isGpsOffNotice = false
                updateLocationLabel()
                scheduleTodayPrayerAlarms(promptExactAlarmIfNeeded = false)
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (!granted) {
                Toast.makeText(
                    this,
                    tr(
                        "Notification hayyamni hin kennamne",
                        "Notification permission was not granted",
                        "لم يتم منح إذن الإشعارات"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
            checkFullScreenAlarmSupport()
            ensureExactAlarmPermission(promptUser = false)
        }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        checkFullScreenAlarmSupport()
        ensureExactAlarmPermission(promptUser = false)
    }

    private fun checkFullScreenAlarmSupport() {
        if (hasCheckedFullScreenAlarm) return
        hasCheckedFullScreenAlarm = true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (!HalaalRadioFullScreenAlarm.canUse(this)) {
                Toast.makeText(
                    this,
                    tr(
                        "Azaanni guutummaa iskiriiniitti akka mul'atuuf hayyama kenni",
                        "Allow full-screen notifications for Adhan alarms",
                        "يرجى السماح بالإشعارات بملء الشاشة للتنبيهات"
                    ),
                    Toast.LENGTH_LONG
                ).show()
                HalaalRadioFullScreenAlarm.openSettings(this)
            }
        }
    }

    private fun ensureExactAlarmPermission(promptUser: Boolean = false): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                if (promptUser && !hasPromptedExactAlarm) {
                    hasPromptedExactAlarm = true
                    Toast.makeText(
                        this,
                        tr(
                            "Sagaleen azaanaa yeroo sirriitti akka sagaleessuuf Exact Alarm hayyami",
                            "Allow Exact Alarms so Adhan plays on time",
                            "اسمح بالمنبهات الدقيقة لتشغيل الأذان في وقته"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                    try {
                        startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:$packageName")
                            }
                        )
                    } catch (_: Exception) {
                    }
                }
                return false
            }
        }
        return true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        currentLang = getSavedLanguage(this)
        super.onCreate(savedInstanceState)

        applyLanguageDirection()

        val onboardingPrefs = getSharedPreferences("halaal_radio_onboarding", Context.MODE_PRIVATE)
        val onboardingDone = onboardingPrefs.getBoolean("onboarding_done", false)
        if (!onboardingDone) {
            startActivity(Intent(this, OnboardingScreenActivity::class.java))
            finish()
            return
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when (currentSubScreen) {
                    SubScreenMode.FUULA_QINDAINAA -> showHomeScreen()
                    SubScreenMode.IN_APP_MAP -> openNearbyMosquesScreen()
                    SubScreenMode.NEARBY_MOSQUES, SubScreenMode.BOOKS -> showHomeScreen()
                    SubScreenMode.HOME -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        showHomeScreen()
        setupAnimatedMenu()
        updateLocationLabel()
        updateRadioStatusText()
        setupClickListeners()
        loadBloggerNews()
        requestNotificationPermission()
        checkLocationPermissionAndFetch(forceFresh = true, requestIfMissing = true)
    }

    private fun showHomeScreen() {
        currentSubScreen = SubScreenMode.HOME
        if (!::homeScreen.isInitialized) {
            homeScreen = HomeScreen(this)
            homeScreen.create(
                onTaharahClick = { startActivity(Intent(this, TaharahActivity::class.java)) },
                onWuduClick = { startActivity(Intent(this, WuduActivity::class.java)) },
                onPrayerGuideClick = { startActivity(Intent(this, BarnootaSalaataa::class.java)) },
                onZikrClick = { startActivity(Intent(this, ZikrActivity::class.java)) },
                onPrayerReminderClick = { openPrayerTrackerDialog() },
                onZakatClick = { startActivity(Intent(this, ZakatActivity::class.java)) },
                onGaailaClick = { startActivity(Intent(this, MarriageActivity::class.java)) },
                onCalendarClick = { startActivity(Intent(this, KalaandaraIslaamaaActivity::class.java)) },
                onAllRadioClick = { openAllRadioStations() },
                onBooksClick = { openBooksScreen() }
            )
            setupClickListeners()
        }
        setContentView(homeScreen.root)
        setupFloatingNavigationBar(FloatingNavigationBar.NavTab.HOME)
    }

    private fun openPrayerTrackerDialog() {
        HordoffiiSalaataa.showDialog(
            context = this,
            currentLang = currentLang,
            localizePrayer = { key -> localizePrayerName(key) }
        )
    }

    private fun openFuulaQindainaa() {
        animatedMenuController?.close()
        currentSubScreen = SubScreenMode.FUULA_QINDAINAA

        FuulaQindaainaa.openScreen(
            context = this,
            currentLang = currentLang,
            setContentView = { view -> setContentView(view) },
            onCloseToHome = { showHomeScreen() },
            onLanguageChanged = { newLang ->
                currentLang = newLang
                recreate()
            }
        )

        setupFloatingNavigationBar(FloatingNavigationBar.NavTab.INFO)
    }

    private fun openAboutUsAndNews() {
        val aboutAndNewsText = """
            Halaal Radio FM — Sagalee barnootaa, oduu, fi tajaajila hawaasaa.

            Oduu & Barreeffama:
            https://halaalmedia.blogspot.com
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle(tr("Waa'ee Keenya", "About Us", "من نحن"))
            .setMessage(aboutAndNewsText)
            .setPositiveButton(
                tr("Oduu Bani (Blog)", "Open News Blog", "فتح المدونة")
            ) { _, _ ->
                BloggerNewsHelper.openMediaUrl(this, "https://halaalmedia.blogspot.com")
            }
            .setNegativeButton(tr("Cufi", "Close", "إغلاق"), null)
            .show()
    }

    private fun openNearbyMosquesScreen(initialRadiusKm: Int = 5) {
        animatedMenuController?.close()
        currentSubScreen = SubScreenMode.NEARBY_MOSQUES

        val listView = NearbyMosquesScreen.buildListView(
            context = this,
            currentLang = currentLang,
            userLatitude = prayerLatitude,
            userLongitude = prayerLongitude,
            initialRadiusKm = initialRadiusKm.toDouble(),
            onBackToHome = { showHomeScreen() },
            onOpenMapScreen = { mapView ->
                currentSubScreen = SubScreenMode.IN_APP_MAP
                setContentView(mapView)
                setupFloatingNavigationBar(FloatingNavigationBar.NavTab.MOSQUES)
            }
        )

        setContentView(listView)
        setupFloatingNavigationBar(FloatingNavigationBar.NavTab.MOSQUES)
    }

    private fun checkUpcomingPrayerAndPreviousCheck(
        now: Calendar,
        prayers: List<Pair<String, Calendar>>
    ) {
        val nowMillis = now.timeInMillis
        for (i in prayers.indices) {
            val (prayerKey, prayerCal) = prayers[i]
            val diffMinutes = (prayerCal.timeInMillis - nowMillis) / 60_000.0
            if (diffMinutes in 0.0..10.0) {
                val alertTag = "${prayerCal.get(Calendar.DAY_OF_YEAR)}_$prayerKey"
                if (lastAlertedPrayerKey != alertTag) {
                    lastAlertedPrayerKey = alertTag
                    val prevKey = if (i > 0) prayers[i - 1].first else null
                    val prevUnmarked = prevKey != null && !HordoffiiSalaataa.isPrayerCompleted(this, prevKey)

                    HordoffiiSalaataa.showUpcomingPrayerCheck(
                        context = this,
                        upcomingPrayerName = localizePrayerName(prayerKey),
                        upcomingPrayerTime = formatTime(prayerCal),
                        previousPrayerName = if (prevUnmarked && prevKey != null) {
                            localizePrayerName(prevKey)
                        } else {
                            null
                        }
                    )
                }
                break
            }
        }
    }

    private fun openBooksScreen() {
        animatedMenuController?.close()
        currentSubScreen = SubScreenMode.BOOKS
        FuulaKitaabotaa.openBooksScreen(
            activity = this,
            onBackClick = { showHomeScreen() }
        )
        setupFloatingNavigationBar(FloatingNavigationBar.NavTab.HOME)
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(HalaalRadioBackgroundLocation.ACTION_LOCATION_MOVED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(locationMovedReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(locationMovedReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        try {
            unregisterReceiver(locationMovedReceiver)
        } catch (_: IllegalArgumentException) {
        }
        PrayerLocationHelper.cancelPendingRequests()
    }

    override fun onResume() {
        super.onResume()

        val latestLang = getSavedLanguage(this)
        if (latestLang != currentLang) {
            currentLang = latestLang
            recreate()
            return
        }

        applyLanguageDirection()
        if (currentSubScreen == SubScreenMode.HOME && ::floatingNavController.isInitialized) {
            floatingNavController.setSelected(FloatingNavigationBar.NavTab.HOME, animate = false)
        }
        setupAnimatedMenu()
        updateLocationLabel()
        updateRadioStatusText()
        updateClockAndPrayers()
        checkLocationPermissionAndFetch(forceFresh = true, requestIfMissing = false)

        handler.removeCallbacks(timeRunnable)
        handler.postDelayed(timeRunnable, 1000L)

        BloggerNewsHelper.startAutoRefresh(
            homeScreen.tvLatestNews,
            currentLang
        ) {
            updateHeaderNews()
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(timeRunnable)
        BloggerNewsHelper.stopAutoRefresh()
    }

    private fun setupFloatingNavigationBar(
        selectedTab: FloatingNavigationBar.NavTab = FloatingNavigationBar.NavTab.HOME
    ) {
        val rootContent = window.decorView.findViewById<ViewGroup>(android.R.id.content)
        val density = resources.displayMetrics.density
        val navTag = "floating_nav_bar_tag"

        for (i in rootContent.childCount - 1 downTo 0) {
            if (rootContent.getChildAt(i).tag == navTag) {
                rootContent.removeViewAt(i)
            }
        }

        floatingNavController = FloatingNavigationBar.create(
            context = this,
            initialTab = selectedTab
        ) { tab ->
            when (tab) {
                FloatingNavigationBar.NavTab.HOME -> {
                    animatedMenuController?.close()
                    showHomeScreen()
                }
                FloatingNavigationBar.NavTab.REFRESH -> {
                    loadBloggerNews()
                    updateClockAndPrayers()
                    checkLocationPermissionAndFetch(forceFresh = true, requestIfMissing = true)
                    if (currentSubScreen == SubScreenMode.NEARBY_MOSQUES) {
                        openNearbyMosquesScreen()
                    }
                    Toast.makeText(
                        this,
                        tr("Odeeffannoon haaromsameera", "Refreshed", "تم التحديث"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                FloatingNavigationBar.NavTab.MOSQUES -> {
                    animatedMenuController?.close()
                    openNearbyMosquesScreen()
                }
                FloatingNavigationBar.NavTab.INFO -> {
                    animatedMenuController?.close()
                    openAboutUsAndNews()
                }
            }
        }

        floatingNavController.rootContainer.tag = navTag

        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            val sideMargin = (14 * density).toInt()
            val bottomMargin = (14 * density).toInt()
            setMargins(sideMargin, 0, sideMargin, bottomMargin)
        }

        rootContent.addView(floatingNavController.rootContainer, params)
    }

    private fun setupAnimatedMenu() {
        animatedMenuController = MainMenuView(this, currentLang).attachAnimatedMenu(
            container = homeScreen.animatedMenuContainer,
            onGpsClick = {
                checkLocationPermissionAndFetch(forceFresh = true, requestIfMissing = true)
            },
            onSettingsClick = {
                openFuulaQindainaa()
            }
        )
    }

    private fun openAllRadioStations() {
        startActivity(Intent(this, AllRadioStationsActivity::class.java))
    }

    private fun setupClickListeners() {
        homeScreen.btnMenu.setOnClickListener { animatedMenuController?.toggle() }
        homeScreen.cardCalendar.setOnClickListener {
            startActivity(Intent(this, KalaandaraIslaamaaActivity::class.java))
        }
        homeScreen.cardAllRadio.setOnClickListener { openAllRadioStations() }
        homeScreen.cardQibla.setOnClickListener {
            startActivity(Intent(this, QiblaActivity::class.java))
        }
        homeScreen.btnRadioToggle.setOnClickListener { toggleRadioPlayback() }
        homeScreen.tvNextPrayer.setOnClickListener { openPrayerTrackerDialog() }

        homeScreen.imgHeaderNewsBanner.setOnClickListener {
            val latest = BloggerNewsHelper.getLatestNews(this)
            if (latest != null) {
                BloggerNewsHelper.openMediaUrl(this, latest.link)
            } else {
                BloggerNewsHelper.showNewsDialog(this, currentLang)
            }
        }

        homeScreen.tvLatestNews.setOnClickListener {
            BloggerNewsHelper.showNewsDialog(this, currentLang)
        }
    }

    private fun loadBloggerNews() {
        BloggerNewsHelper.fetchNews(homeScreen.tvLatestNews, currentLang) {
            updateHeaderNews()
        }
    }

    private fun updateHeaderNews() {
        val latest = BloggerNewsHelper.getLatestNews(this)
        if (latest != null) {
            homeScreen.tvHeaderNewsTitle.text = latest.title
            homeScreen.tvHeaderNewsDesc.text =
                if (latest.date.isNotBlank()) {
                    val datePart = latest.date.take(10)
                    tr(
                        "Gadi fageenyaan dubbisuuf as cuqaasaa • $datePart",
                        "Tap to read in detail • $datePart",
                        "اضغط للقراءة بالتفصيل • $datePart"
                    )
                } else {
                    tr(
                        "Oduu guutuu dubbisuuf as cuqaasaa.",
                        "Tap to read the full news.",
                        "اضغط لقراءة الخبر كاملاً."
                    )
                }

            if (latest.imageUrl.isNotBlank()) {
                Glide.with(this)
                    .load(latest.imageUrl)
                    .placeholder(R.drawable.header_halaal_radio)
                    .error(R.drawable.header_halaal_radio)
                    .into(homeScreen.imgHeaderNewsBanner)
            }
        }
    }

    private fun currentTimezoneOffsetHours(date: Calendar): Double {
        return TimeZone.getDefault().getOffset(date.timeInMillis) / 3_600_000.0
    }

    private fun updateClockAndPrayers() {
        val now = Calendar.getInstance()
        val activeLocale = buildLocale(currentLang)

        val timeFormat = SimpleDateFormat("hh:mm:ss a", activeLocale)
        homeScreen.tvClock.text = timeFormat.format(now.time)

        val dateFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", activeLocale)
        homeScreen.tvDate.text = dateFormat.format(now.time)

        val prayerTimes = PrayerCalculator.calculate(
            prayerLatitude,
            prayerLongitude,
            currentTimezoneOffsetHours(now),
            now
        )

        homeScreen.tvPrayerSubhii.text = formatTime(prayerTimes.subhii)
        homeScreen.tvPrayerZuhrii.text = formatTime(prayerTimes.zuhrii)
        homeScreen.tvPrayerAsrii.text = formatTime(prayerTimes.asrii)
        homeScreen.tvPrayerMaghrib.text = formatTime(prayerTimes.maghrib)
        homeScreen.tvPrayerIshaa.text = formatTime(prayerTimes.ishaa)

        val currentMillis = now.timeInMillis
        val prayers = prayerTimes.all()

        var nextPrayerName = localizePrayerName("subhii", isTomorrowSubhii = true)
        var nextPrayerTime = "—"

        for (pair in prayers) {
            if (pair.second.timeInMillis > currentMillis) {
                nextPrayerName = localizePrayerName(pair.first)
                nextPrayerTime = formatTime(pair.second)
                break
            }
        }

        if (nextPrayerTime == "—") {
            val tomorrow = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val tomorrowPrayers = PrayerCalculator.calculate(
                prayerLatitude,
                prayerLongitude,
                currentTimezoneOffsetHours(tomorrow),
                tomorrow
            )
            nextPrayerName = localizePrayerName("subhii", isTomorrowSubhii = true)
            nextPrayerTime = formatTime(tomorrowPrayers.subhii)
        }

        homeScreen.tvNextPrayer.text = "$nextPrayerName — $nextPrayerTime"
        checkUpcomingPrayerAndPreviousCheck(now, prayers)
    }

    private fun formatTime(calendar: Calendar): String {
        val formatter = SimpleDateFormat("hh:mm a", buildLocale(currentLang))
        return formatter.format(calendar.time)
    }

    private fun formattedPlaceDisplay(): String {
        if (lastLocationLabelText.isBlank()) {
            return PrayerLocationHelper.formatCoordinatesFallback(prayerLatitude, prayerLongitude)
        }
        return if (lastCountryName.isNotBlank() && !lastLocationLabelText.contains(lastCountryName, ignoreCase = true)) {
            "$lastLocationLabelText, $lastCountryName"
        } else {
            lastLocationLabelText
        }
    }

    private fun updateLocationLabel() {
        val placeText = formattedPlaceDisplay()
        homeScreen.tvLocation.text = when {
            isLocationPermissionDenied -> tr(
                "📍 Bakkajireenyaa (Hayyamni hin kennamne)",
                "📍 Location (Permission denied)",
                "📍 الموقع (لم يُمنح الإذن)"
            )
            isGpsOffNotice && !hasResolvedLiveLocation -> tr(
                "📍 $placeText (GPS cufaa dha)",
                "📍 $placeText (GPS is off)",
                "📍 $placeText (GPS متوقف)"
            )
            isGpsOffNotice -> tr(
                "📍 $placeText (GPS cufaa)",
                "📍 $placeText (GPS off)",
                "📍 $placeText (GPS متوقف)"
            )
            !hasResolvedLiveLocation -> tr(
                "📍 $placeText (Bakka barbaadaa jira...)",
                "📍 $placeText (Finding current location...)",
                "📍 $placeText (جارٍ تحديد الموقع...)"
            )
            else -> "📍 $placeText"
        }
    }

    private fun updateRadioStatusText(errorState: Boolean = false) {
        homeScreen.tvRadioStatus.text = when {
            errorState -> tr(
                "🔴 Walqunnamtiin hin milkoofne",
                "🔴 Connection failed",
                "🔴 فشل الاتصال"
            )
            isPlayingRadio -> tr(
                "🟢 Raadiyoon Tamsaasa Irra Jira",
                "🟢 Radio is Live",
                "🟢 الراديو يبث الآن"
            )
            else -> tr(
                "🔴 Raadiyoon Cufaa jira",
                "🔴 Radio is Off",
                "🔴 الراديو متوقف"
            )
        }
        homeScreen.btnRadioToggle.text = if (isPlayingRadio) "⏸" else "▶"
    }

    private fun checkLocationPermissionAndFetch(
        forceFresh: Boolean = false,
        requestIfMissing: Boolean = false
    ) {
        if (PrayerLocationHelper.hasLocationPermission(this)) {
            isLocationPermissionDenied = false
            fetchUserLocation(forceFresh = forceFresh)
        } else {
            isLocationPermissionDenied = true
            isGpsOffNotice = false
            updateLocationLabel()
            if (requestIfMissing) {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } else {
                scheduleTodayPrayerAlarms(promptExactAlarmIfNeeded = false)
            }
        }
    }

    private fun fetchUserLocation(forceFresh: Boolean = false) {
        if (!PrayerLocationHelper.hasLocationPermission(this)) {
            isLocationPermissionDenied = true
            updateLocationLabel()
            return
        }

        try {
            val bestLastKnown = PrayerLocationHelper.bestAvailableLocation(this)
            if (bestLastKnown != null) {
                applyResolvedLocation(
                    location = bestLastKnown,
                    rescheduleAlarms = !hasResolvedLiveLocation
                )
            }

            val provider = PrayerLocationHelper.preferredActiveProvider(this)
            if (provider == null) {
                isGpsOffNotice = true
                updateLocationLabel()
                if (bestLastKnown == null) {
                    scheduleTodayPrayerAlarms(promptExactAlarmIfNeeded = false)
                }
                return
            }

            isGpsOffNotice = false
            updateLocationLabel()

            if (forceFresh || bestLastKnown == null) {
                PrayerLocationHelper.requestLiveLocation(
                    context = this,
                    provider = provider,
                    onLocationResult = { liveLoc ->
                        if (liveLoc != null) {
                            isGpsOffNotice = false
                            applyResolvedLocation(liveLoc, rescheduleAlarms = true)
                        } else {
                            updateLocationLabel()
                        }
                    },
                    onProviderStateChanged = { gpsOff ->
                        isGpsOffNotice = gpsOff
                        updateLocationLabel()
                    }
                )
            }
        } catch (_: SecurityException) {
            isLocationPermissionDenied = true
            updateLocationLabel()
        } catch (_: Exception) {
            updateLocationLabel()
        }
    }

    private fun applyResolvedLocation(location: Location, rescheduleAlarms: Boolean) {
        val latChanged = abs(location.latitude - prayerLatitude) > 0.00001
        val lngChanged = abs(location.longitude - prayerLongitude) > 0.00001

        prayerLatitude = location.latitude
        prayerLongitude = location.longitude
        hasResolvedLiveLocation = true

        DailyRescheduler.saveLocation(this, prayerLatitude, prayerLongitude)
        HalaalRadioBackgroundLocation.setPlace(applicationContext, prayerLatitude, prayerLongitude)
        HalaalRadioBackgroundLocation.confirmPlace(applicationContext)

        updateClockAndPrayers()
        if (latChanged || lngChanged || lastLocationLabelText.isBlank()) {
            updateLocationName(location)
        } else {
            updateLocationLabel()
        }

        if (rescheduleAlarms || latChanged || lngChanged) {
            scheduleTodayPrayerAlarms(promptExactAlarmIfNeeded = false)
        }
    }

    private fun updateLocationName(location: Location) {
        PrayerLocationHelper.resolvePlaceName(
            context = this,
            location = location,
            locale = buildLocale(currentLang)
        ) { resolved ->
            lastLocationLabelText = resolved.placeLabel
            lastCountryName = resolved.countryName
            updateLocationLabel()
        }
    }

    private fun toggleRadioPlayback() {
        if (!isPlayingRadio) {
            val radioIntent = Intent(this, RadioService::class.java).apply {
                action = RadioService.ACTION_PLAY
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(radioIntent)
                } else {
                    startService(radioIntent)
                }
                isPlayingRadio = true
                updateRadioStatusText()
            } catch (_: Exception) {
                isPlayingRadio = false
                updateRadioStatusText(errorState = true)
                Toast.makeText(
                    this,
                    tr(
                        "Raadiyoo jalqabuu hin dandeenye.",
                        "Unable to start radio.",
                        "تعذر تشغيل الراديو."
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
        } else {
            stopService(Intent(this, RadioService::class.java))
            isPlayingRadio = false
            updateRadioStatusText()
        }
    }

    private fun scheduleTodayPrayerAlarms(promptExactAlarmIfNeeded: Boolean = true) {
        DailyRescheduler.saveLocation(this, prayerLatitude, prayerLongitude)
        ensureExactAlarmPermission(promptUser = promptExactAlarmIfNeeded)
        DailyRescheduler.request(this)
    }
}
