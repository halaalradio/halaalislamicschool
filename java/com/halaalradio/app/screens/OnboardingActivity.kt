
package com.halaalradio.app.screens

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class OnboardingViews(
    val rootView: View,
    val radioGroupLanguage: RadioGroup,
    val checkAgree: CheckBox,
    val tvPolicyLink: TextView,
    val btnNext: Button,
    val tvLocation: TextView,
    val getSelectedLanguageCode: () -> String,
    val getSelectedLocation: () -> String,
    private val locationPermissionResult: (Boolean) -> Unit
) {
    fun handleLocationPermissionResult(granted: Boolean) {
        locationPermissionResult(granted)
    }
}

object OnboardingActivity {

    private const val PREFS = "halaal_onboarding"
    private const val KEY_LANGUAGE = "selected_language"
    private const val KEY_LOCATION = "selected_location"
    private const val KEY_AGREED = "terms_accepted"
    private const val KEY_COMPLETED = "onboarding_completed"

    const val LOCATION_PERMISSION_CODE = 701

    data class LanguageOption(
        val code: String,
        val label: String,
        val isRtl: Boolean = false
    )

    // Afaan appii jijjiiruu
    fun applyLanguage(context: Context, languageCode: String): Context {
        val locale = when (languageCode) {
            "or" -> Locale("om")
            "ar" -> Locale("ar")
            else -> Locale.ENGLISH
        }

        Locale.setDefault(locale)

        val configuration = Configuration(
            context.resources.configuration
        )

        configuration.setLocale(locale)

        if (languageCode == "ar") {
            configuration.setLayoutDirection(locale)
        } else {
            configuration.setLayoutDirection(Locale("en"))
        }

        return ContextWrapper(
            context.createConfigurationContext(configuration)
        )
    }

    fun hasCompleted(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_COMPLETED, false)
    }

    fun savedLanguageCode(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, "or") ?: "or"
    }

    fun savedLocation(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LOCATION, "") ?: ""
    }

    fun resetOnboarding(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_COMPLETED, false)
            .apply()
    }

    fun build(
        context: Context,
        initialLanguageCode: String = savedLanguageCode(context),
        initialTermsAccepted: Boolean = context.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE
        ).getBoolean(KEY_AGREED, false),

        languages: List<LanguageOption> = listOf(
            LanguageOption("or", "Afaan Oromoo"),
            LanguageOption("en", "English"),
            LanguageOption("ar", "العربية", true)
        ),

        privacyPolicyText: String? = null,
        termsText: String? = null,

        onPolicyClick: () -> Unit = {},
        onLocationSelected: (String) -> Unit = {},
        onLanguageSelected: (String) -> Unit = {},
        onNextClick: (selectedLanguageCode: String, agreed: Boolean) -> Unit = { _, _ -> }

    ): OnboardingViews {

        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val bgColor = Color.rgb(235, 242, 240)
        val cardColor = Color.WHITE
        val accentColor = Color.rgb(8, 112, 65)
        val goldColor = Color.rgb(212, 175, 55)
        val textDark = Color.rgb(25, 25, 25)
        val borderColor = Color.rgb(200, 210, 205)

        var currentLangCode = initialLanguageCode
        var currentLocation = savedLocation(context)
        var pendingLocationPermission = false

        // Resource dubbisuu; key yoo hin jirre fallback fayyadama.
        fun s(name: String, fallback: String): String {
            val id = context.resources.getIdentifier(
                name,
                "string",
                context.packageName
            )

            return if (id != 0) context.getString(id) else fallback
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutDirection = if (initialLanguageCode == "ar") {
                View.LAYOUT_DIRECTION_RTL
            } else {
                View.LAYOUT_DIRECTION_LTR
            }
        }

        val scroll = ScrollView(context).apply {
            isFillViewport = true
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        // HEADER

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(22), dp(16), dp(22))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(4, 48, 32),
                    Color.rgb(10, 88, 58)
                )
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(2), goldColor)
            }
        }

        val tvTitle = TextView(context).apply {
            text = s("onboarding_title", "HALAAL RADIO FM")
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val tvSubtitle = TextView(context).apply {
            text = s(
                "onboarding_subtitle",
                "Raadiyoo Islaamaa • Qur'aana • Barnoota"
            )
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(goldColor)
            setPadding(0, dp(6), 0, 0)
        }

        header.addView(tvTitle)
        header.addView(tvSubtitle)
        content.addView(header)

        // LANGUAGE TITLE

        val tvLangBar = TextView(context).apply {
            text = s("language_title", "Afaan Filadhu")
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(textDark)
            setPadding(0, dp(12), 0, dp(12))
            background = GradientDrawable().apply {
                setColor(goldColor)
                cornerRadius = dp(10).toFloat()
            }
        }

        content.addView(
            tvLangBar,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(12)
            }
        )

        // LANGUAGE CARD

        val langCard = createCard(
            context, cardColor, borderColor, dp(12), dp(14), density
        )

        val radioGroup = RadioGroup(context).apply {
            orientation = RadioGroup.VERTICAL
        }

        val codeByRadioId = mutableMapOf<Int, String>()

        languages.forEachIndexed { index, option ->

            val label = when (option.code) {
                "or" -> s("language_or", option.label)
                "en" -> s("language_en", option.label)
                "ar" -> s("language_ar", option.label)
                else -> option.label
            }

            val rb = RadioButton(context).apply {
                id = View.generateViewId()
                text = label
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(textDark)

                layoutDirection = if (option.isRtl) {
                    View.LAYOUT_DIRECTION_RTL
                } else {
                    View.LAYOUT_DIRECTION_LTR
                }

                textDirection = if (option.isRtl) {
                    View.TEXT_DIRECTION_RTL
                } else {
                    View.TEXT_DIRECTION_LTR
                }

                buttonTintList =
                    android.content.res.ColorStateList.valueOf(accentColor)

                setPadding(dp(8), dp(12), dp(8), dp(12))

                isChecked = option.code == initialLanguageCode ||
                    (
                        index == 0 &&
                        languages.none { it.code == initialLanguageCode }
                    )
            }

            if (rb.isChecked) {
                currentLangCode = option.code
            }

            codeByRadioId[rb.id] = option.code
            radioGroup.addView(rb)
        }

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            codeByRadioId[checkedId]?.let {
                currentLangCode = it
                onLanguageSelected(it)
            }
        }

        langCard.addView(radioGroup)

        content.addView(
            langCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(10)
            }
        )

        // LOCATION CARD

        val locationCard = createCard(
            context, cardColor, borderColor, dp(14), dp(14), density
        )

        val tvLocationTitle = TextView(context).apply {
            text = s("location_title", "📍 Bakka Jiru Filadhu")
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
        }

        val tvLocationDescription = TextView(context).apply {
            text = s(
                "location_description",
                "Bakka kee harkaan galchi ykn GPS fayyadami."
            )
            textSize = 13f
            setTextColor(textDark)
            setPadding(0, dp(6), 0, dp(12))
        }

        val tvLocation = TextView(context).apply {
            text = if (currentLocation.isBlank()) {
                s("location_empty", "Bakka hin filatamne")
            } else {
                currentLocation
            }
            textSize = 14f
            setTextColor(textDark)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundedBackground(
                Color.rgb(242, 246, 243),
                borderColor,
                dp(10)
            )
        }

        val etManualLocation = EditText(context).apply {
            hint = s(
                "location_hint",
                "Magaalaa ykn bakka kee galchi"
            )
            textSize = 14f
            setSingleLine(true)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = roundedBackground(
                Color.WHITE,
                borderColor,
                dp(10)
            )
        }

        val btnManualLocation = makeButton(
            context,
            s("location_select", "Bakka kana filadhu"),
            accentColor,
            Color.WHITE,
            dp(12)
        )

        val btnGps = makeButton(
            context,
            s(
                "location_gps",
                "📍 GPS fayyadamuun bakka koo barbaadi"
            ),
            Color.rgb(15, 105, 165),
            Color.WHITE,
            dp(12)
        )

        val btnSkipLocation = makeButton(
            context,
            s("location_skip", "Amma dhiisi"),
            Color.rgb(90, 90, 90),
            Color.WHITE,
            dp(12)
        )

        val tvRecentTitle = TextView(context).apply {
            text = s(
                "location_recent",
                "Bakka yeroo darbe filataman"
            )
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            setPadding(0, dp(14), 0, dp(6))
        }

        val recentContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun refreshRecentLocations() {
            recentContainer.removeAllViews()

            val recent = prefs.getString("recent_locations", "")
                .orEmpty()
                .split("|||")
                .filter { it.isNotBlank() }
                .distinct()
                .take(5)

            if (recent.isEmpty()) {
                val empty = TextView(context).apply {
                    text = s(
                        "location_none",
                        "Ammaaf bakka duraan filatame hin jiru."
                    )
                    textSize = 12f
                    setTextColor(Color.GRAY)
                }
                recentContainer.addView(empty)
            } else {
                recent.forEach { place ->
                    val item = TextView(context).apply {
                        text = "◉  $place"
                        textSize = 14f
                        setTextColor(textDark)
                        setPadding(dp(10), dp(10), dp(10), dp(10))
                        background = roundedBackground(
                            Color.rgb(245, 247, 245),
                            borderColor,
                            dp(8)
                        )

                        setOnClickListener {
                            currentLocation = place
                            tvLocation.text = place
                            prefs.edit()
                                .putString(KEY_LOCATION, place)
                                .apply()
                            onLocationSelected(place)
                        }
                    }

                    recentContainer.addView(
                        item,
                        LinearLayout.LayoutParams(-1, -2).apply {
                            bottomMargin = dp(6)
                        }
                    )
                }
            }
        }

        fun saveLocation(place: String) {
            currentLocation = place.trim()
            tvLocation.text = currentLocation

            val old = prefs.getString("recent_locations", "")
                .orEmpty()
                .split("|||")
                .filter { it.isNotBlank() }

            val updated = (listOf(currentLocation) + old)
                .distinct()
                .take(5)

            prefs.edit()
                .putString(KEY_LOCATION, currentLocation)
                .putString(
                    "recent_locations",
                    updated.joinToString("|||")
                )
                .apply()

            refreshRecentLocations()
            onLocationSelected(currentLocation)
        }

        btnManualLocation.setOnClickListener {
            val place = etManualLocation.text.toString().trim()

            if (place.length < 2) {
                etManualLocation.error =
                    s("location_invalid", "Maqaa bakka sirrii galchi")
                return@setOnClickListener
            }

            saveLocation(place)

            Toast.makeText(
                context,
                s("location_selected", "Bakka filatame: %1\$s")
                    .replace("%1\$s", place),
                Toast.LENGTH_SHORT
            ).show()
        }

        btnSkipLocation.setOnClickListener {
            currentLocation = ""
            tvLocation.text = s(
                "location_empty",
                "Bakka hin filatamne"
            )

            prefs.edit().remove(KEY_LOCATION).apply()
            onLocationSelected("")
        }

        // GPS

        fun getLocationName(location: Location): String {
            return try {
                val geocoder = Geocoder(context, Locale.getDefault())

                if (Build.VERSION.SDK_INT >= 33) {
                    "${location.latitude}, ${location.longitude}"
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(
                        location.latitude,
                        location.longitude,
                        1
                    )

                    addresses?.firstOrNull()?.getAddressLine(0)
                        ?: "${location.latitude}, ${location.longitude}"
                }
            } catch (_: Exception) {
                "${location.latitude}, ${location.longitude}"
            }
        }

        fun startGps() {
            val manager = context.getSystemService(
                Context.LOCATION_SERVICE
            ) as LocationManager

            try {
                val providers = manager.getProviders(true)
                var lastLocation: Location? = null

                for (provider in providers) {
                    val candidate = manager.getLastKnownLocation(provider)

                    if (candidate != null &&
                        (
                            lastLocation == null ||
                            candidate.time > lastLocation.time
                        )
                    ) {
                        lastLocation = candidate
                    }
                }

                if (lastLocation != null) {
                    saveLocation(getLocationName(lastLocation!!))
                    Toast.makeText(
                        context,
                        s("location_found", "Bakka kee argame"),
                        Toast.LENGTH_SHORT
                    ).show()
                    return
                }

                Toast.makeText(
                    context,
                    s(
                        "location_gps_searching",
                        "GPS bakka barbaadaa jira..."
                    ),
                    Toast.LENGTH_LONG
                ).show()

                val provider = when {
                    manager.isProviderEnabled(
                        LocationManager.NETWORK_PROVIDER
                    ) -> LocationManager.NETWORK_PROVIDER

                    manager.isProviderEnabled(
                        LocationManager.GPS_PROVIDER
                    ) -> LocationManager.GPS_PROVIDER

                    else -> null
                }

                if (provider == null) {
                    Toast.makeText(
                        context,
                        "GPS bilbila kee irratti banamuu qaba.",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }

                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        try {
                            manager.removeUpdates(this)
                        } catch (_: Exception) {
                        }

                        saveLocation(getLocationName(location))

                        Toast.makeText(
                            context,
                            s("location_found", "Bakka kee argame"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    @Deprecated("Deprecated by Android")
                    override fun onStatusChanged(
                        provider: String?,
                        status: Int,
                        extras: Bundle?
                    ) {}

                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }

                manager.requestLocationUpdates(
                    provider,
                    1000L,
                    1f,
                    listener,
                    Looper.getMainLooper()
                )

            } catch (_: SecurityException) {
                Toast.makeText(
                    context,
                    s(
                        "location_permission_denied",
                        "Hayyama GPS hin arganne."
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    s("location_error", "GPS fayyadamuun hin danda'amne."),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        fun requestGpsPermission() {
            val fine = context.checkSelfPermission(
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            val coarse = context.checkSelfPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (fine || coarse) {
                startGps()
                return
            }

            if (context is Activity) {
                pendingLocationPermission = true

                context.requestPermissions(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    LOCATION_PERMISSION_CODE
                )
            } else {
                Toast.makeText(
                    context,
                    "Hayyama GPS kennuun barbaachisa.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        btnGps.setOnClickListener {
            requestGpsPermission()
        }

        locationCard.addView(tvLocationTitle)
        locationCard.addView(tvLocationDescription)
        locationCard.addView(tvLocation)
        locationCard.addView(etManualLocation)

        locationCard.addView(
            btnManualLocation,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(8)
            }
        )

        locationCard.addView(
            btnGps,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(8)
            }
        )

        locationCard.addView(
            btnSkipLocation,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(8)
            }
        )

        locationCard.addView(tvRecentTitle)
        locationCard.addView(recentContainer)
        refreshRecentLocations()

        content.addView(
            locationCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(12)
            }
        )

        // PRIVACY AND TERMS

        val policyCard = createCard(
            context, cardColor, borderColor, dp(14), dp(14), density
        )

        val tvPolicyNotice = TextView(context).apply {
            text = s(
                "policy_notice",
                "Appii kana fayyadamuuf Privacy Policy fi Terms irratti walii galuu qabda."
            )
            textSize = 13.5f
            setTextColor(textDark)
        }

        val agreeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
        }

        val checkAgree = CheckBox(context).apply {
            text = s("agree", "Waliin gala")
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textDark)
            buttonTintList =
                android.content.res.ColorStateList.valueOf(accentColor)
            isChecked = initialTermsAccepted
        }

        val tvPolicyLink = TextView(context).apply {
            text = s("privacy_policy", "Privacy Policy")
            textSize = 13.5f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
            setPadding(dp(16), dp(8), 0, dp(8))

            setOnClickListener {
                val policy = privacyPolicyText ?: s(
                    "policy_text",
                    "HALAAL RADIO FM - PRIVACY POLICY\n\n" +
                        "Appiin kun odeeffannoo filannoo afaanii fi bakka filatame " +
                        "bilbila kee keessatti kuusuu danda'a.\n\n" +
                        "GPS fayyadamuuf hayyama kee gaafanna."
                )

                val terms = termsText ?: s(
                    "terms_text",
                    "HALAAL RADIO FM - TERMS AND CONDITIONS\n\n" +
                        "App kana seera kabajuun fayyadami."
                )

                AlertDialog.Builder(context)
                    .setTitle(s("policy_title", "Privacy Policy"))
                    .setMessage(policy)
                    .setPositiveButton(s("close", "Cufi"), null)
                    .setNeutralButton(s("terms_title", "Terms")) { _, _ ->
                        AlertDialog.Builder(context)
                            .setTitle(s("terms_title", "Terms and Conditions"))
                            .setMessage(terms)
                            .setPositiveButton(s("close", "Cufi"), null)
                            .show()
                    }
                    .show()

                onPolicyClick()
            }
        }

        agreeRow.addView(checkAgree)
        agreeRow.addView(tvPolicyLink)

        policyCard.addView(tvPolicyNotice)
        policyCard.addView(agreeRow)

        content.addView(
            policyCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(12)
            }
        )

        // NEXT BUTTON

        val btnNext = makeButton(
            context,
            s("next", "Next • Itti Fufi • التالي"),
            accentColor,
            Color.WHITE,
            dp(24)
        )

        btnNext.textSize = 15f

        btnNext.setOnClickListener {
            if (!checkAgree.isChecked) {
                Toast.makeText(
                    context,
                    s(
                        "agree_required",
                        "Itti fufuuf dura waliigaltee fudhadhu."
                    ),
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            prefs.edit()
                .putString(KEY_LANGUAGE, currentLangCode)
                .putString(KEY_LOCATION, currentLocation)
                .putBoolean(KEY_AGREED, true)
                .putBoolean(KEY_COMPLETED, true)
                .apply()

            onNextClick(currentLangCode, true)
        }

        content.addView(
            btnNext,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(18)
                bottomMargin = dp(20)
            }
        )

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, -1))

        return OnboardingViews(
            rootView = root,
            radioGroupLanguage = radioGroup,
            checkAgree = checkAgree,
            tvPolicyLink = tvPolicyLink,
            btnNext = btnNext,
            tvLocation = tvLocation,
            getSelectedLanguageCode = { currentLangCode },
            getSelectedLocation = { currentLocation },
            locationPermissionResult = { granted ->
                if (granted && pendingLocationPermission) {
                    pendingLocationPermission = false
                    startGps()
                } else {
                    pendingLocationPermission = false

                    Toast.makeText(
                        context,
                        s(
                            "location_permission_denied",
                            "Hayyama GPS hin kennamne. Bakka harkaan galchuu dandeessa."
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    private fun createCard(
        context: Context,
        bgColor: Int,
        strokeColor: Int,
        pad: Int,
        radius: Int,
        density: Float
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)

            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = radius.toFloat()
                setStroke(
                    (1.5f * density).toInt().coerceAtLeast(1),
                    strokeColor
                )
            }

            elevation = 4f * density
        }
    }

    private fun roundedBackground(
        color: Int,
        stroke: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            setStroke(1, stroke)
        }
    }

    private fun makeButton(
        context: Context,
        label: String,
        backgroundColor: Int,
        textColor: Int,
        radius: Int
    ): Button {
        val density = context.resources.displayMetrics.density

        return Button(context).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)

            setPadding(
                (14 * density).toInt(),
                (10 * density).toInt(),
                (14 * density).toInt(),
                (10 * density).toInt()
            )

            background = GradientDrawable().apply {
                setColor(backgroundColor)
                cornerRadius = radius.toFloat()
            }
        }
    }
}
