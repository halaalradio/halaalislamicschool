package com.halaalradio.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale

object PrayerLocationHelper {

    data class ResolvedPlace(
        val location: Location,
        val placeLabel: String,
        val countryName: String
    )

    private var currentCancellationSignal: CancellationSignal? = null
    private var activeLocationListener: LocationListener? = null
    private var activeLocationManager: LocationManager? = null

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun bestAvailableLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        var best: Location? = null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        for (provider in providers) {
            try {
                @Suppress("MissingPermission")
                val loc = manager.getLastKnownLocation(provider) ?: continue
                if (best == null || loc.time > best.time) {
                    best = loc
                }
            } catch (_: SecurityException) {
            } catch (_: IllegalArgumentException) {
            } catch (_: Exception) {
            }
        }
        return best
    }

    fun preferredActiveProvider(context: Context): String? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val order = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        )
        return order.firstOrNull { provider ->
            try {
                manager.isProviderEnabled(provider)
            } catch (_: Exception) {
                false
            }
        }
    }

    fun cancelPendingRequests() {
        try {
            currentCancellationSignal?.cancel()
        } catch (_: Exception) {
        }
        currentCancellationSignal = null

        val listener = activeLocationListener
        val manager = activeLocationManager
        if (listener != null && manager != null) {
            try {
                manager.removeUpdates(listener)
            } catch (_: Exception) {
            }
        }
        activeLocationListener = null
        activeLocationManager = null
    }

    fun requestLiveLocation(
        context: Context,
        provider: String,
        onLocationResult: (Location?) -> Unit,
        onProviderStateChanged: ((isGpsOff: Boolean) -> Unit)? = null
    ) {
        if (!hasLocationPermission(context)) {
            onLocationResult(null)
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: run {
            onLocationResult(null)
            return
        }

        cancelPendingRequests()
        activeLocationManager = manager

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                currentCancellationSignal = signal
                @Suppress("MissingPermission")
                manager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) { liveLoc ->
                    if (currentCancellationSignal === signal) {
                        currentCancellationSignal = null
                    }
                    onLocationResult(liveLoc)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(loc: Location) {
                        try {
                            manager.removeUpdates(this)
                        } catch (_: Exception) {
                        }
                        if (activeLocationListener === this) {
                            activeLocationListener = null
                        }
                        onLocationResult(loc)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(p: String?, s: Int, e: Bundle?) = Unit

                    override fun onProviderEnabled(p: String) {
                        onProviderStateChanged?.invoke(false)
                    }

                    override fun onProviderDisabled(p: String) {
                        onProviderStateChanged?.invoke(true)
                    }
                }
                activeLocationListener = listener
                @Suppress("DEPRECATION", "MissingPermission")
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        } catch (_: SecurityException) {
            onLocationResult(null)
        } catch (_: Exception) {
            onLocationResult(null)
        }
    }

    fun formatCoordinatesFallback(lat: Double, lng: Double): String {
        return String.format(Locale.US, "%.4f, %.4f", lat, lng)
    }

    fun resolvePlaceName(
        context: Context,
        location: Location,
        locale: Locale,
        onResolved: (ResolvedPlace) -> Unit
    ) {
        val lat = location.latitude
        val lng = location.longitude
        val fallback = formatCoordinatesFallback(lat, lng)

        if (!Geocoder.isPresent()) {
            onResolved(ResolvedPlace(location, fallback, ""))
            return
        }

        if (Build.VERSION.SDK_INT >= 33) {
            try {
                val geocoder = Geocoder(context, locale)
                geocoder.getFromLocation(lat, lng, 1) { addresses ->
                    val address = addresses.firstOrNull()
                    val placeName = address?.locality
                        ?: address?.subLocality
                        ?: address?.subAdminArea
                        ?: address?.adminArea
                        ?: address?.featureName
                        ?: fallback
                    val countryName = address?.countryName.orEmpty()
                    ContextCompat.getMainExecutor(context).execute {
                        onResolved(ResolvedPlace(location, placeName, countryName))
                    }
                }
            } catch (_: Exception) {
                ContextCompat.getMainExecutor(context).execute {
                    onResolved(ResolvedPlace(location, fallback, ""))
                }
            }
        } else {
            Thread {
                var resolvedPlace = fallback
                var resolvedCountry = ""
                try {
                    @Suppress("DEPRECATION")
                    val geocoder = Geocoder(context, locale)
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(lat, lng, 1)
                    val address = addresses?.firstOrNull()
                    if (address != null) {
                        resolvedPlace = address.locality
                            ?: address.subLocality
                            ?: address.subAdminArea
                            ?: address.adminArea
                            ?: address.featureName
                            ?: resolvedPlace
                        resolvedCountry = address.countryName.orEmpty()
                    }
                } catch (_: Exception) {
                }
                ContextCompat.getMainExecutor(context).execute {
                    onResolved(ResolvedPlace(location, resolvedPlace, resolvedCountry))
                }
            }.start()
        }
    }
}
