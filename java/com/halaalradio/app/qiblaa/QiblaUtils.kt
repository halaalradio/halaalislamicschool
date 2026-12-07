package com.halaalradio.app.qiblaa

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object QiblaUtils {
    const val LOCATION_REQUEST = 2001
    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206

    const val GREEN = "#006B3C"
    const val DARK_GREEN = "#003D24"
    const val GOLD = "#D4AF37"
    const val LIGHT_GOLD = "#F4E5A1"
    const val BG = "#F4F8F5"
    const val TEXT = "#173B2B"
    const val MUTED = "#6B7D73"
    const val RED = "#C62828"

    fun getLanguage(context: Context): String =
        context.getSharedPreferences("menu_prefs", Context.MODE_PRIVATE)
            .getString("app_language", "om") ?: "om"

    fun isArabic(context: Context): Boolean = getLanguage(context) == "ar"

    fun tr(context: Context, om: String, en: String, ar: String): String =
        when (getLanguage(context)) {
            "en" -> en
            "ar" -> ar
            else -> om
        }

    fun calculateBearing(lat: Double, lon: Double): Float {
        val lat1 = Math.toRadians(lat)
        val lat2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    fun directionName(context: Context, degree: Float): String {
        val d = ((degree % 360f) + 360f) % 360f
        return when {
            d < 22.5f || d >= 337.5f -> tr(context, "Kaabaa", "North", "الشمال")
            d < 67.5f -> tr(context, "Kaaba Bahaa • NE", "Northeast", "الشمال الشرقي")
            d < 112.5f -> tr(context, "Bahaa • East", "East", "الشرق")
            d < 157.5f -> tr(context, "Kibbaa Bahaa • SE", "Southeast", "الجنوب الشرقي")
            d < 202.5f -> tr(context, "Kibbaa • South", "South", "الجنوب")
            d < 247.5f -> tr(context, "Kibbaa Lixaa • SW", "Southwest", "الجنوب الغربي")
            d < 292.5f -> tr(context, "Lixaa • West", "West", "الغرب")
            else -> tr(context, "Kaaba Lixaa • NW", "Northwest", "الشمال الغربي")
        }
    }

    fun normalize180(angle: Float): Float {
        var r = angle
        while (r > 180f) r -= 360f
        while (r < -180f) r += 360f
        return r
    }

    fun smoothAngle(oldVal: Float, newVal: Float, factor: Float): Float =
        (oldVal + normalize180(newVal - oldVal) * factor + 360f) % 360f

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).roundToInt()

    fun rounded(color: Int, radius: Int, bordered: Boolean = false): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            if (bordered) setStroke(1, Color.parseColor("#D8E4DC"))
        }

    fun textView(context: Context, value: String, size: Float, color: Int, bold: Boolean): TextView {
        val rtl = isArabic(context)
        return TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            textDirection = if (rtl) View.TEXT_DIRECTION_ANY_RTL else View.TEXT_DIRECTION_LTR
            if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    fun cardView(context: Context): LinearLayout {
        val rtl = isArabic(context)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16))
            background = rounded(context, Color.WHITE, dp(context, 18), true)
            elevation = dp(context, 3).toFloat()
            layoutDirection = if (rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }
    }

    private fun rounded(context: Context, color: Int, radius: Int, bordered: Boolean): GradientDrawable =
        rounded(color, radius, bordered)

    fun matchWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )

    fun wrapWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )
}
