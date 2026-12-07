
package com.halaalradio.app.qiblaa.location

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class GpsLocationActivity : Activity() {

    private lateinit var locationManager: LocationManager
    private lateinit var statusText: TextView
    private lateinit var locationText: TextView
    private lateinit var gpsButton: Button

    private val permissionRequestCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        locationManager =
            getSystemService(Context.LOCATION_SERVICE) as LocationManager

        createUI()
    }

    private fun createUI() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
            setBackgroundColor(Color.rgb(13, 59, 42))
        }

        val title = TextView(this).apply {
            text = "📍 GPS / LOCATION"
            textSize = 25f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(225, 190, 105))
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "GPS bakka jiru qorachuuf qophaa'e."
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        locationText = TextView(this).apply {
            text = "Location hin argamne."
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 30, 0, 30)
        }

        gpsButton = Button(this).apply {
            text = "📍 LOCATION ARGADHU"
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.rgb(225, 190, 105))
            setOnClickListener {
                getLocation()
            }
        }

        val backButton = Button(this).apply {
            text = "← DEEBI"
            setOnClickListener {
                finish()
            }
        }

        root.addView(title)
        root.addView(statusText)
        root.addView(locationText)
        root.addView(gpsButton)
        root.addView(backButton)

        setContentView(root)
    }

    private fun getLocation() {

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                permissionRequestCode
            )
            return
        }

        try {

            statusText.text = "GPS location barbaadaa jira..."

            val gpsEnabled =
                locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)

            val networkEnabled =
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!gpsEnabled && !networkEnabled) {
                statusText.text = "GPS fi Network location cufamaniiru."
                Toast.makeText(
                    this,
                    "GPS bani!",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            var provider = LocationManager.GPS_PROVIDER

            if (!gpsEnabled && networkEnabled) {
                provider = LocationManager.NETWORK_PROVIDER
            }

            val lastLocation =
                locationManager.getLastKnownLocation(provider)

            if (lastLocation != null) {
                showLocation(lastLocation)
            }

            locationManager.requestLocationUpdates(
                provider,
                2000L,
                1f,
                locationListener,
                Looper.getMainLooper()
            )

        } catch (e: Exception) {

            statusText.text = "Rakkoo Location: ${e.message}"

        }
    }

    private val locationListener = object : LocationListener {

        override fun onLocationChanged(location: Location) {
            showLocation(location)
        }

        override fun onProviderDisabled(provider: String) {
            statusText.text = "Provider cufameera: $provider"
        }

        override fun onProviderEnabled(provider: String) {
            statusText.text = "Provider banameera: $provider"
        }
    }

    private fun showLocation(location: Location) {

        val latitude = location.latitude
        val longitude = location.longitude

        statusText.text = "Location milkaa'inaan argame!"

        locationText.text =
            "Latitude:\n$latitude\n\nLongitude:\n$longitude\n\nAccuracy:\n${location.accuracy} m"

        gpsButton.text = "📍 LOCATION DEEBI'EE ARGADHU"

        val resultIntent = intent.apply {
            putExtra("latitude", latitude)
            putExtra("longitude", longitude)
            putExtra("accuracy", location.accuracy)
        }

        setResult(RESULT_OK, resultIntent)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == permissionRequestCode) {

            if (grantResults.isNotEmpty() &&
                grantResults.any {
                    it == PackageManager.PERMISSION_GRANTED
                }
            ) {
                getLocation()
            } else {
                statusText.text =
                    "Permission Location hin kennine."
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        try {
            locationManager.removeUpdates(locationListener)
        } catch (_: Exception) {
        }
    }
}
