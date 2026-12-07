package com.halaalradio.app.prayer

import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

data class PrayerTimes(
    val subhii: Calendar,
    val sunrise: Calendar,
    val zuhrii: Calendar,
    val asrii: Calendar,
    val maghrib: Calendar,
    val ishaa: Calendar
) {
    fun all(): List<Pair<String, Calendar>> = listOf(
        "Subhii" to subhii,
        "Zuhrii" to zuhrii,
        "Asrii" to asrii,
        "Maghrib" to maghrib,
        "Ishaa" to ishaa
    )
}

object PrayerCalculator {

    private const val FAJR_ANGLE = 18.0
    private const val ISHA_ANGLE = 18.0
    private const val SUN_ALTITUDE = -0.833
    private const val ASR_SHADOW_FACTOR = 1.0

    fun calculate(
        latitude: Double,
        longitude: Double,
        timezone: Double,
        date: Calendar = Calendar.getInstance()
    ): PrayerTimes {

        val lat = latitude.coerceIn(-89.0, 89.0)
        val lon = longitude.coerceIn(-180.0, 180.0)

        val year = date.get(Calendar.YEAR)
        val day = date.get(Calendar.DAY_OF_YEAR)

        val solar = solarPosition(day, year)
        val noon = normalizeMinutes(
            720.0 - 4.0 * lon - solar.equationOfTime + timezone * 60.0
        )

        val sunrise = timeForAltitude(
            SUN_ALTITUDE, true, lat, solar.declination, noon
        )

        val sunset = timeForAltitude(
            SUN_ALTITUDE, false, lat, solar.declination, noon
        )

        val fajr = angleTimeWithHighLatitudeFallback(
            FAJR_ANGLE,
            true,
            lat,
            solar.declination,
            noon,
            sunrise,
            sunset
        )

        val isha = angleTimeWithHighLatitudeFallback(
            ISHA_ANGLE,
            false,
            lat,
            solar.declination,
            noon,
            sunrise,
            sunset
        )

        val asr = asrTime(
            lat,
            solar.declination,
            noon
        )

        val zuhrWithSafety = noon + 1.0

        return PrayerTimes(
            subhii = calendarAtMinutes(date, fajr),
            sunrise = calendarAtMinutes(date, sunrise),
            zuhrii = calendarAtMinutes(date, zuhrWithSafety),
            asrii = calendarAtMinutes(date, asr),
            maghrib = calendarAtMinutes(date, sunset),
            ishaa = calendarAtMinutes(date, isha)
        )
    }

    private data class SolarData(
        val declination: Double,
        val equationOfTime: Double
    )

    private fun solarPosition(
        dayOfYear: Int,
        year: Int
    ): SolarData {
        val daysInYear = if (isLeapYear(year)) 366.0 else 365.0

        val gamma = 2.0 * PI / daysInYear * (dayOfYear - 1)

        val equationOfTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        val declination = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.00148 * sin(3.0 * gamma)

        return SolarData(
            declination = Math.toDegrees(declination),
            equationOfTime = equationOfTime
        )
    }

    private fun isLeapYear(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    private fun timeForAltitude(
        altitude: Double,
        morning: Boolean,
        latitude: Double,
        declination: Double,
        noon: Double
    ): Double {
        val latRad = Math.toRadians(latitude)
        val decRad = Math.toRadians(declination)
        val altRad = Math.toRadians(altitude)

        val denominator = cos(latRad) * cos(decRad)

        if (abs(denominator) < 1e-10) {
            return noon
        }

        val cosHour = (
            sin(altRad) - sin(latRad) * sin(decRad)
            ) / denominator

        if (cosHour.isNaN() || cosHour.isInfinite()) {
            return noon
        }

        val safeCosHour = cosHour.coerceIn(-1.0, 1.0)
        val hourAngle = Math.toDegrees(acos(safeCosHour))

        val result = if (morning) {
            noon - 4.0 * hourAngle
        } else {
            noon + 4.0 * hourAngle
        }

        return normalizeMinutes(result)
    }

    private fun angleTimeWithHighLatitudeFallback(
        angle: Double,
        morning: Boolean,
        latitude: Double,
        declination: Double,
        noon: Double,
        sunrise: Double,
        sunset: Double
    ): Double {

        val altitude = -angle

        val latRad = Math.toRadians(latitude)
        val decRad = Math.toRadians(declination)
        val altRad = Math.toRadians(altitude)

        val denominator = cos(latRad) * cos(decRad)

        val cosHour = if (abs(denominator) < 1e-10) {
            Double.NaN
        } else {
            (sin(altRad) - sin(latRad) * sin(decRad)) / denominator
        }

        if (!cosHour.isNaN() &&
            !cosHour.isInfinite() &&
            cosHour in -1.0..1.0
        ) {
            val hourAngle = Math.toDegrees(acos(cosHour))
            return normalizeMinutes(
                if (morning) noon - 4.0 * hourAngle
                else noon + 4.0 * hourAngle
            )
        }

        val nightLength = normalizeMinutes(sunrise - sunset)
        val portion = nightLength * (angle / 60.0)

        return normalizeMinutes(
            if (morning) sunrise - portion
            else sunset + portion
        )
    }

    private fun asrTime(
        latitude: Double,
        declination: Double,
        noon: Double
    ): Double {
        val latRad = Math.toRadians(latitude)
        val decRad = Math.toRadians(declination)

        val angle = atan(
            1.0 / (
                ASR_SHADOW_FACTOR + tan(abs(latRad - decRad))
                )
        )

        val altitude = Math.toDegrees(angle)

        return timeForAltitude(
            altitude = altitude,
            morning = false,
            latitude = latitude,
            declination = declination,
            noon = noon
        )
    }

    private fun normalizeMinutes(minutes: Double): Double {
        if (minutes.isNaN() || minutes.isInfinite()) {
            return 0.0
        }

        var value = minutes % 1440.0
        if (value < 0.0) value += 1440.0
        return value
    }

    private fun calendarAtMinutes(
        source: Calendar,
        minutes: Double
    ): Calendar {
        val result = source.clone() as Calendar

        result.set(Calendar.HOUR_OF_DAY, 0)
        result.set(Calendar.MINUTE, 0)
        result.set(Calendar.SECOND, 0)
        result.set(Calendar.MILLISECOND, 0)

        val safeMinutes = normalizeMinutes(minutes)
        val totalSeconds = (safeMinutes * 60.0).roundToLong().toInt().coerceAtLeast(0)

        result.add(Calendar.SECOND, totalSeconds)

        return result
    }
}
