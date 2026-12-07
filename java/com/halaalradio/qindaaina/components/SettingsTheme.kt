
package com.halaalradio.app.qindaaina.components

import android.graphics.Color
import com.halaalradio.app.qindaaina.FuulaQindaainaa
import com.halaalradio.app.qindaaina.SettingsPreferences

object SettingsTheme {

    fun paletteFor(theme: String): FuulaQindaainaa.Palette {
        return when (theme) {

            SettingsPreferences.THEME_CLASSIC ->
                FuulaQindaainaa.Palette(
                    background = Color.rgb(3, 43, 29),
                    card = Color.rgb(8, 72, 48),
                    accent = Color.rgb(212, 175, 55),
                    text = Color.WHITE,
                    secondary = Color.rgb(190, 205, 194),
                    border = Color.rgb(70, 120, 90)
                )

            SettingsPreferences.THEME_MIDNIGHT ->
                FuulaQindaainaa.Palette(
                    background = Color.rgb(5, 17, 38),
                    card = Color.rgb(15, 31, 58),
                    accent = Color.rgb(100, 181, 246),
                    text = Color.WHITE,
                    secondary = Color.rgb(180, 195, 215),
                    border = Color.rgb(55, 83, 120)
                )

            SettingsPreferences.THEME_ROYAL ->
                FuulaQindaainaa.Palette(
                    background = Color.rgb(35, 4, 65),
                    card = Color.rgb(49, 13, 79),
                    accent = Color.rgb(212, 175, 55),
                    text = Color.WHITE,
                    secondary = Color.rgb(190, 170, 210),
                    border = Color.rgb(105, 67, 130)
                )

            SettingsPreferences.THEME_SLATE ->
                FuulaQindaainaa.Palette(
                    background = Color.rgb(32, 36, 42),
                    card = Color.rgb(46, 52, 60),
                    accent = Color.rgb(215, 180, 110),
                    text = Color.WHITE,
                    secondary = Color.rgb(190, 195, 200),
                    border = Color.rgb(85, 95, 105)
                )

            else ->
                FuulaQindaainaa.Palette(
                    background = Color.rgb(235, 244, 242),
                    card = Color.WHITE,
                    accent = Color.rgb(24, 116, 98),
                    text = Color.rgb(28, 35, 34),
                    secondary = Color.rgb(95, 108, 106),
                    border = Color.rgb(205, 220, 216)
                )
        }
    }

    fun themeColor(theme: String): Int {
        return when (theme) {
            SettingsPreferences.THEME_CLASSIC ->
                Color.rgb(8, 112, 65)

            SettingsPreferences.THEME_MIDNIGHT ->
                Color.rgb(15, 31, 58)

            SettingsPreferences.THEME_ROYAL ->
                Color.rgb(49, 13, 79)

            SettingsPreferences.THEME_SLATE ->
                Color.rgb(46, 52, 60)

            else ->
                Color.rgb(248, 247, 240)
        }
    }

    fun themeTextColor(theme: String): Int {
        return if (theme == SettingsPreferences.THEME_DAWN) {
            Color.BLACK
        } else {
            Color.WHITE
        }
    }
}
