package com.halaalradio.app.qiblaa

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.abs

class QiblaSensorLocationHelper(
    private val activity: Activity,
    private val onLocationUpdated: (Location, qiblaBearing: Float, distanceKm: Float) -> Unit,
    private val onCompassUpdated: (relativeAngle: Float, aligned: Boolean) -> Unit,
    private val onStatusChanged: (message: String, colorHex: String) -> Unit,
    private val onCompassAccuracyChanged: (text: String) -> Unit
) : SensorEventListener {

    private val sensorManager = activity.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val locationManager = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private var accValues: FloatArray? = null
    private var magValues: FloatArray? = null
    private var currentLocation: Location? = null
    private var currentAzimuth = 0f
    private var qiblaBearing = 0f
    private var locationStarted = false
    private var hasCompass = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) = applyLocation(location)
        override fun onProviderEnabled(provider: String) {
            onStatusChanged(
                QiblaUtils.tr(activity, "GPS banameera jira.", "Location provider enabled.", "تم تشغيل مزود الموقع."),
                QiblaUtils.GREEN
            )
        }
        override fun onProviderDisabled(provider: String) {
            if (!isProviderEnabled()) {
                onStatusChanged(
                    QiblaUtils.tr(activity, "Location cufameera. Banaa.", "Location is off. Turn it on.", "الموقع مغلق. يرجى تشغيله."),
                    QiblaUtils.RED
                )
            }
        }
    }

    private fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun isProviderEnabled(): Boolean = try {
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    } catch (_: Exception) { false }

    fun resume() {
        registerSensors()
        requestLocation()
    }

    fun pause() {
        unregisterSensors()
        stopLocation()
    }

    fun requestLocation() {
        if (!hasPermission()) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                QiblaUtils.LOCATION_REQUEST
            )
            return
        }
        locationStarted = false
        startLocation()
    }

    @SuppressLint("MissingPermission")
    fun startLocation() {
        if (locationStarted || !hasPermission()) return
        locationStarted = true
        onStatusChanged(
            QiblaUtils.tr(activity, "📍 Location barbaadaa jira...", "📍 Searching for location...", "📍 جارٍ البحث عن الموقع..."),
            QiblaUtils.GREEN
        )
        var best: Location? = null
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            try {
                if (locationManager.isProviderEnabled(p)) {
                    val c = locationManager.getLastKnownLocation(p)
                    if (c != null && (best == null || c.time > best.time)) best = c
                    locationManager.requestLocationUpdates(p, 2500L, 5f, locationListener)
                }
            } catch (_: Exception) {}
        }
        if (best != null) {
            applyLocation(best)
        } else if (!isProviderEnabled()) {
            locationStarted = false
            onStatusChanged(
                QiblaUtils.tr(activity, "Location cufaa jira. Banaa.", "Location is off. Turn it on.", "الموقع مغلق. يرجى تشغيله."),
                QiblaUtils.RED
            )
        }
    }

    fun stopLocation() {
        if (!locationStarted) return
        try {
            if (hasPermission()) locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {}
        locationStarted = false
    }

    private fun applyLocation(location: Location) {
        currentLocation = location
        qiblaBearing = QiblaUtils.calculateBearing(location.latitude, location.longitude)
        val dist = FloatArray(1)
        Location.distanceBetween(location.latitude, location.longitude, QiblaUtils.KAABA_LAT, QiblaUtils.KAABA_LON, dist)
        onLocationUpdated(location, qiblaBearing, dist[0] / 1000f)
        refreshCompass()
    }

    private fun registerSensors() {
        try {
            if (rotationSensor != null) {
                sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                accSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
                magSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            }
        } catch (_: Exception) {}
    }

    private fun unregisterSensors() {
        try { sensorManager.unregisterListener(this) } catch (_: Exception) {}
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val matrix = FloatArray(9)
        val orientation = FloatArray(3)
        var ok = false
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(matrix, event.values)
            ok = true
        } else {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) accValues = event.values.clone()
            if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) magValues = event.values.clone()
            val a = accValues; val m = magValues
            if (a != null && m != null) ok = SensorManager.getRotationMatrix(matrix, null, a, m)
        }
        if (ok) {
            SensorManager.getOrientation(matrix, orientation)
            val raw = (Math.toDegrees(orientation[0].toDouble()).toFloat() + 360f) % 360f
            currentAzimuth = if (!hasCompass) raw else QiblaUtils.smoothAngle(currentAzimuth, raw, 0.18f)
            hasCompass = true
            refreshCompass()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor == null) return
        val msg = when (accuracy) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> QiblaUtils.tr(activity, "Compass: sirrii ol'aanaa", "Compass: high accuracy", "البوصلة: دقة عالية")
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> QiblaUtils.tr(activity, "Compass: sirrii giddugaleessaa", "Compass: medium accuracy", "البوصلة: دقة متوسطة")
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> QiblaUtils.tr(activity, "Compass: sirrii gadi-aanaa; calibrate godhi", "Compass: low accuracy; calibrate", "البوصلة: دقة منخفضة؛ قم بالمعايرة")
            else -> QiblaUtils.tr(activity, "Compass: bilbila 8 fakkaatuun naannessi", "Compass: calibrate your phone", "البوصلة: قم بالمعايرة")
        }
        onCompassAccuracyChanged(msg)
    }

    private fun refreshCompass() {
        if (currentLocation == null || !hasCompass) return
        val rel = QiblaUtils.normalize180(qiblaBearing - currentAzimuth)
        onCompassUpdated(rel, abs(rel) <= 5f)
    }

    fun formatGpsAccuracy(location: Location): String =
        if (location.hasAccuracy()) {
            String.format(
                Locale.US,
                QiblaUtils.tr(activity, "Sirrii ta'uu GPS: ±%.0f m", "GPS accuracy: ±%.0f m", "دقة الموقع: ±%.0f م"),
                location.accuracy
            )
        } else {
            QiblaUtils.tr(activity, "Sirrii ta'uu GPS: hin beekamu", "GPS accuracy: unknown", "دقة الموقع: غير معروفة")
        }
}
