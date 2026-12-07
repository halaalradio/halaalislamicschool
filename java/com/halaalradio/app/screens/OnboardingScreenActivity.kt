package com.halaalradio.app.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.halaalradio.app.qindaaina.SettingsPreferences

class OnboardingScreenActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appPrefs = getSharedPreferences(
            SettingsPreferences.PREFS_APP_SETTINGS,
            Context.MODE_PRIVATE
        )
        val onboardingPrefs = getSharedPreferences(
            "halaal_radio_onboarding",
            Context.MODE_PRIVATE
        )

        val initialLang = appPrefs.getString(
            SettingsPreferences.KEY_LANGUAGE,
            SettingsPreferences.LANG_OROMO
        ) ?: SettingsPreferences.LANG_OROMO

        val initialAgreed = onboardingPrefs.getBoolean("terms_accepted", false)

        val languages = listOf(
            OnboardingActivity.LanguageOption(
                code = SettingsPreferences.LANG_OROMO,
                label = "Afaan Oromoo",
                isRtl = false
            ),
            OnboardingActivity.LanguageOption(
                code = SettingsPreferences.LANG_ENGLISH,
                label = "English",
                isRtl = false
            ),
            OnboardingActivity.LanguageOption(
                code = SettingsPreferences.LANG_ARABIC,
                label = "العربية",
                isRtl = true
            )
        )

        val views = OnboardingActivity.build(
            context = this,
            initialLanguageCode = initialLang,
            initialTermsAccepted = initialAgreed,
            languages = languages,
            onPolicyClick = {
                AlertDialog.Builder(this)
                    .setTitle("Privacy Policy & Terms")
                    .setMessage(
                        "Halaal Radio FM fayyadamuun keessaniif galatoomaa.\n\n" +
                        "• Filannoon afaanii fi qindaa'inni keessan bilbila keessan irratti qofa kuufama.\n" +
                        "• Tajaajila raadiyoo, yeroo salaataa fi yaadachiisaaf qofa fayyadama."
                    )
                    .setPositiveButton("Tole", null)
                    .show()
            },
            onNextClick = { selectedLang, agreed ->
                if (!agreed) {
                    Toast.makeText(
                        this,
                        "Mee dura 'Agree' cuqaasuun waliigalaa.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@build
                }

                appPrefs.edit()
                    .putString(SettingsPreferences.KEY_LANGUAGE, selectedLang)
                    .apply()

                onboardingPrefs.edit()
                    .putBoolean("terms_accepted", true)
                    .putBoolean("onboarding_done", true)
                    .apply()

                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
                finish()
            }
        )

        setContentView(views.rootView)
    }
}
