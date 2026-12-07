package com.halaalradio.app.qiblaa

import android.content.Context
import android.hardware.SensorEvent
import android.location.Location
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class QiblaPrecisionReport(
    val bearingDeg: Float,
    val distanceKm: Double,
    val magneticFieldMicroTesla: Float,
    val hasMagneticInterference: Boolean,
    val alignmentDeltaDeg: Float,
    val isLockedOnQibla: Boolean
)

object QiblaPrecisionEngine {

    private const val EARTH_RADIUS_KM = 6371.0088
    private const val MIN_NORMAL_FIELD_UT = 22f
    private const val MAX_NORMAL_FIELD_UT = 68f
    private const val LOCK_THRESHOLD_DEG = 4.0f

    private var lastMagneticFieldUt: Float = 0f
    private var magneticInterference: Boolean = false
    private var filteredAzimuth: Float? = null

    /**
     * Geodesic initial bearing (0..360) from user coordinates to Kaaba.
     */
    fun geodesicBearing(latDeg: Double, lonDeg: Double): Float {
        val lat1 = Math.toRadians(latDeg)
        val lat2 = Math.toRadians(QiblaUtils.KAABA_LAT)
        val dLon = Math.toRadians(QiblaUtils.KAABA_LON - lonDeg)

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return ((deg % 360.0) + 360.0).toFloat()
    }

    /**
     * Haversine great-circle distance in kilometers with Android Location cross-check.
     */
    fun distanceKm(latDeg: Double, lonDeg: Double): Double {
        val dLat = Math.toRadians(QiblaUtils.KAABA_LAT - latDeg)
        val dLon = Math.toRadians(QiblaUtils.KAABA_LON - lonDeg)
        val rLat1 = Math.toRadians(latDeg)
        val rLat2 = Math.toRadians(QiblaUtils.KAABA_LAT)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        val haversineKm = EARTH_RADIUS_KM * c

        return try {
            val out = FloatArray(1)
            Location.distanceBetween(latDeg, lonDeg, QiblaUtils.KAABA_LAT, QiblaUtils.KAABA_LON, out)
            val androidKm = out[0] / 1000.0
            (haversineKm + androidKm) / 2.0
        } catch (_: Throwable) {
            haversineKm
        }
    }

    /**
     * Monitors magnetic field strength (in microtesla) to detect nearby metal/magnets.
     */
    fun recordMagneticEvent(event: SensorEvent) {
        if (event.values.size < 3) return
        val magnitude = hypot(
            hypot(event.values[0].toDouble(), event.values[1].toDouble()),
            event.values[2].toDouble()
        ).toFloat()
        lastMagneticFieldUt = magnitude
        magneticInterference = magnitude < MIN_NORMAL_FIELD_UT || magnitude > MAX_NORMAL_FIELD_UT
    }

    /**
     * Adaptive circular smoothing: faster response when turning fast, steadier when held still.
     */
    fun smoothAzimuth(rawAzimuthDeg: Float): Float {
        val normalizedRaw = ((rawAzimuthDeg % 360f) + 360f) % 360f
        val prev = filteredAzimuth
        if (prev == null) {
            filteredAzimuth = normalizedRaw
            return normalizedRaw
        }
        val diff = abs(QiblaUtils.normalize180(normalizedRaw - prev))
        val alpha = when {
            magneticInterference -> 0.08f
            diff > 25f -> 0.35f
            diff > 8f -> 0.22f
            else -> 0.12f
        }
        val next = QiblaUtils.smoothAngle(prev, normalizedRaw, alpha)
        filteredAzimuth = next
        return next
    }

    fun resetFilter() {
        filteredAzimuth = null
    }

    fun buildReport(location: Location, azimuthDeg: Float): QiblaPrecisionReport {
        val bearing = geodesicBearing(location.latitude, location.longitude)
        val dist = distanceKm(location.latitude, location.longitude)
        val delta = QiblaUtils.normalize180(bearing - azimuthDeg)
        val locked = abs(delta) <= LOCK_THRESHOLD_DEG && !magneticInterference
        return QiblaPrecisionReport(
            bearingDeg = bearing,
            distanceKm = dist,
            magneticFieldMicroTesla = lastMagneticFieldUt,
            hasMagneticInterference = magneticInterference,
            alignmentDeltaDeg = delta,
            isLockedOnQibla = locked
        )
    }

    fun interferenceWarning(context: Context): String? {
        if (!magneticInterference) return null
        return String.format(
            Locale.US,
            QiblaUtils.tr(
                context,
                "⚠️ Magnet/sibiila dhihoo jira (%.0f µT). Fageessi!",
                "⚠️ Magnetic interference detected (%.0f µT). Move away from metal.",
                "⚠️ تداخل مغناطيسي قريب (%.0f ميكروتسلا). ابتعد عن المعادن."
            ),
            lastMagneticFieldUt
        )
    }
}
