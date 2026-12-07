
package com.halaalradio.app.qindaaina.components

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.Toast
import com.halaalradio.app.prayer.AzaanHomeScreen
import com.halaalradio.app.qindaaina.FuulaQindaainaa

object SettingsNavigation {

    fun openFullScreenAzaana(
        context: Context,
        currentLang: String,
        setContentView: (View) -> Unit,
        onCloseToHome: () -> Unit,
        onLanguageChanged: (String) -> Unit,
        onOpenAzaana: ((Context) -> Unit)? = null
    ) {
        if (onOpenAzaana != null) {
            onOpenAzaana(context)
            return
        }

        if (context !is Activity) {
            Toast.makeText(
                context,
                "Azaana banuun hin danda'amne",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        try {
            AzaanHomeScreen.openFullScreen(
                activity = context,
                onBackClick = {
                    FuulaQindaainaa.openScreen(
                        context = context,
                        currentLang = currentLang,
                        setContentView = setContentView,
                        onCloseToHome = onCloseToHome,
                        onLanguageChanged = onLanguageChanged,
                        onOpenAzaana = null
                    )
                }
            )
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Fuula Azaanaa banachuun hin danda'amne: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openAzaanaScreen(
        context: Context,
        currentLang: String,
        setContentView: (View) -> Unit,
        onCloseToHome: () -> Unit,
        onLanguageChanged: (String) -> Unit,
        onOpenAzaana: ((Context) -> Unit)? = null
    ) {
        openFullScreenAzaana(
            context = context,
            currentLang = currentLang,
            setContentView = setContentView,
            onCloseToHome = onCloseToHome,
            onLanguageChanged = onLanguageChanged,
            onOpenAzaana = onOpenAzaana
        )
    }
}
