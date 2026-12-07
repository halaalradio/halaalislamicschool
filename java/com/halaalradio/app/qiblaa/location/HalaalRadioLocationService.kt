package com.halaalradio.app.qiblaa.location

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.halaalradio.app.R
import com.halaalradio.app.prayer.DailyRescheduler
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

class HalaalRadioLocationService : Service() {

    companion object {
        private const val CHANNEL_ID = "halaal_location_channel"
        private const val NOTIFICATION_ID = 7010

        fun hasForegroundLocationPermission(context: Context): Boolean {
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

        fun start(context: Context) {
            val appContext = context.applicationContext
            if (!hasForegroundLocationPermission(appContext)) return
            val intent = Intent(appContext, HalaalRadioLocationService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ContextCompat.startForegroundService(appContext, intent)
                } else {
                    appContext.startService(intent)
                }
            } catch (t: Throwable) {
                Log.w(HalaalRadioBackgroundLocation.TAG, "failed to start location service", t)
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            try {
                appContext.stopService(Intent(appContext, HalaalRadioLocationService::class.java))
            } catch (_: Throwable) {
            }
        }
    }

    private var locationManager: LocationManager? = null

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            try {
                val now = System.currentTimeMillis()
                DailyRescheduler.saveLocation(
                    this@HalaalRadioLocationService,
                    location.latitude,
                    location.longitude
                )
                HalaalRadioBackgroundLocation.setPlace(
                    this@HalaalRadioLocationService,
                    location.latitude,
                    location.longitude
                )
                HalaalRadioBackgroundLocation.recordSurroundingsNow(
                    this@HalaalRadioLocationService,
                    now
                )
                DailyRescheduler.request(this@HalaalRadioLocationService)
            } finally {
                stopSelf()
            }
        }

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasForegroundLocationPermission(this)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } catch (t: SecurityException) {
            Log.w(HalaalRadioBackgroundLocation.TAG, "foreground location permission missing", t)
            stopSelf(startId)
            return START_NOT_STICKY
        } catch (t: Throwable) {
            Log.w(HalaalRadioBackgroundLocation.TAG, "startForeground failed", t)
            stopSelf(startId)
            return START_NOT_STICKY
        }

        requestSingleUpdate()
        return START_NOT_STICKY
    }

    private fun requestSingleUpdate() {
        val manager = locationManager ?: run {
            stopSelf()
            return
        }

        if (!hasForegroundLocationPermission(this)) {
            stopSelf()
            return
        }

        try {
            val hasFine = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            val provider = when {
                hasFine && isProviderSafe(manager, LocationManager.GPS_PROVIDER) ->
                    LocationManager.GPS_PROVIDER
                isProviderSafe(manager, LocationManager.NETWORK_PROVIDER) ->
                    LocationManager.NETWORK_PROVIDER
                else -> null
            }

            if (provider == null) {
                stopSelf()
                return
            }

            @Suppress("MissingPermission")
            manager.requestLocationUpdates(
                provider,
                2_000L,
                10f,
                locationListener
            )
        } catch (t: Throwable) {
            Log.w(HalaalRadioBackgroundLocation.TAG, "requestLocationUpdates failed", t)
            stopSelf()
        }
    }

    private fun isProviderSafe(lm: LocationManager, provider: String): Boolean {
        return try {
            lm.isProviderEnabled(provider)
        } catch (_: Throwable) {
            false
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Location Update",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Bakka jirtan irratti sa'aatii salaataa sirreessuuf"
                setSound(null, null)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.halaal_radio_logo)
            .setContentTitle("Halaal Radio FM")
            .setContentText("Bakka jirtan irratti sa'aatii salaataa sirreessaa jira...")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

object HalaalRadioBackgroundLocation {
    const val TAG = "HalaalRadioBgLoc"
    private const val PREFS = "halaal_radio_background_location"
    const val ACTION_PASSIVE = "com.halaalradio.app.BACKGROUND_LOCATION"
    const val ACTION_TRAVEL_CHECK = "com.halaalradio.app.TRAVEL_CHECK"
    const val ACTION_LOCATION_MOVED = "com.halaalradio.app.ACTION_LOCATION_MOVED"
    const val ACTION_TIMEZONE_CHANGED_APP = "com.halaalradio.app.ACTION_TIMEZONE_CHANGED"

    private const val REQ_PASSIVE = 1001
    private const val REQ_TRAVEL_CHECK = 1002

    const val MOVE_METERS = 250f
    private const val PASSIVE_MIN_MS = 3 * 60_000L
    private const val PASSIVE_MIN_METERS = 150f
    private const val HANDOFF_GAP_MS = 2 * 60_000L
    private const val ACTIVE_GAP_MS = 15 * 60_000L
    private const val ACTIVE_WAIT_MS = 10_000L
    private const val ACTIVE_RETRY_MS = 5 * 60_000L
    private const val STALE_MS = 30 * 60_000L
    private const val CHECK_INTERVAL_MS = 30 * 60_000L
    private const val COORD_EPSILON = 1e-5

    internal val bgExecutor = Executors.newSingleThreadExecutor()
    private val locationWaitExecutor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingCheckNowRunnable = AtomicReference<Runnable?>(null)

    private fun prefs(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun granted(c: Context, permission: String) =
        ContextCompat.checkSelfPermission(c, permission) == PackageManager.PERMISSION_GRANTED

    fun offered(c: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return try {
            c.packageManager
                .getPackageInfo(c.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                ?.contains(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == true
        } catch (_: Throwable) {
            false
        }
    }

    fun permitted(c: Context): Boolean {
        val foreground =
            granted(c, Manifest.permission.ACCESS_FINE_LOCATION) ||
                granted(c, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!foreground) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return granted(c, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }

    fun enabled(c: Context): Boolean = prefs(c).getBoolean("enabled", false)

    fun setEnabled(c: Context, on: Boolean) {
        prefs(c).edit().putBoolean("enabled", on).apply()
        if (on) register(c) else unregister(c)
    }

    private fun passivePendingIntent(c: Context, noCreate: Boolean = false): PendingIntent? {
        val appCtx = c.applicationContext
        val mutability = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        val flags = (if (noCreate) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT) or mutability
        return PendingIntent.getBroadcast(
            appCtx,
            REQ_PASSIVE,
            Intent(appCtx, HalaalRadioLocationReceiver::class.java).setAction(ACTION_PASSIVE),
            flags,
        )
    }

    private fun travelCheckPendingIntent(c: Context, noCreate: Boolean = false): PendingIntent? {
        val appCtx = c.applicationContext
        val immutability = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        val flags = (if (noCreate) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT) or immutability
        return PendingIntent.getBroadcast(
            appCtx,
            REQ_TRAVEL_CHECK,
            Intent(appCtx, HalaalRadioLocationReceiver::class.java).setAction(ACTION_TRAVEL_CHECK),
            flags,
        )
    }

    fun register(c: Context) {
        val appCtx = c.applicationContext
        if (!enabled(appCtx) || !permitted(appCtx)) {
            unregister(appCtx)
            return
        }
        try {
            listen(appCtx)
            schedulePeriodicTravelCheck(appCtx)
        } catch (t: Throwable) {
            Log.w(TAG, "could not start listening", t)
        }
    }

    private fun listen(c: Context) {
        val appCtx = c.applicationContext
        if (!permitted(appCtx)) return
        val pi = passivePendingIntent(appCtx) ?: return
        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        try {
            @Suppress("MissingPermission")
            lm.requestLocationUpdates(
                LocationManager.PASSIVE_PROVIDER,
                PASSIVE_MIN_MS,
                PASSIVE_MIN_METERS,
                pi,
            )
        } catch (t: Throwable) {
            Log.w(TAG, "passive request failed", t)
        }
    }

    private fun schedulePeriodicTravelCheck(c: Context) {
        val appCtx = c.applicationContext
        if (!enabled(appCtx) || !permitted(appCtx)) return
        val pi = travelCheckPendingIntent(appCtx) ?: return
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + CHECK_INTERVAL_MS
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerAt, CHECK_INTERVAL_MS, pi)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "could not schedule periodic travel check", t)
        }
    }

    fun unregister(c: Context) {
        val appCtx = c.applicationContext
        try {
            passivePendingIntent(appCtx, noCreate = true)?.let { pi ->
                (appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager)?.removeUpdates(pi)
                pi.cancel()
            }
        } catch (_: Throwable) {
        }
        try {
            travelCheckPendingIntent(appCtx, noCreate = true)?.let { pi ->
                (appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.cancel(pi)
                pi.cancel()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "could not stop the check", t)
        }
        pendingCheckNowRunnable.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
    }

    private fun networkCountry(c: Context): String? =
        try {
            (c.applicationContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager)
                ?.networkCountryIso
                ?.takeIf { it.length == 2 }
                ?.uppercase(Locale.ROOT)
        } catch (_: Throwable) {
            null
        }

    private fun offsetMinutes(now: Long) = TimeZone.getDefault().getOffset(now) / 60_000

    private fun rememberSurroundings(c: Context, e: SharedPreferences.Editor, now: Long) {
        e.putString("country", networkCountry(c))
            .putString("zone", TimeZone.getDefault().id)
            .putInt("offset", offsetMinutes(now))
    }

    internal fun recordSurroundingsNow(c: Context, now: Long = System.currentTimeMillis()) {
        val e = prefs(c).edit()
        rememberSurroundings(c, e, now)
        e.apply()
    }

    fun setPlace(c: Context, latitude: Double, longitude: Double) {
        if (!latitude.isFinite() || !longitude.isFinite()) return
        val p = prefs(c)
        val now = System.currentTimeMillis()
        if (p.contains("placeLat") && p.contains("placeLng")) {
            val prevLat = java.lang.Double.longBitsToDouble(p.getLong("placeLat", 0L))
            val prevLng = java.lang.Double.longBitsToDouble(p.getLong("placeLng", 0L))
            if (abs(prevLat - latitude) < COORD_EPSILON && abs(prevLng - longitude) < COORD_EPSILON) {
                p.edit().putLong("placeAt", now).apply()
                return
            }
        }
        p.edit()
            .putLong("placeLat", java.lang.Double.doubleToRawLongBits(latitude))
            .putLong("placeLng", java.lang.Double.doubleToRawLongBits(longitude))
            .putLong("placeAt", now)
            .apply()
    }

    fun confirmPlace(c: Context) {
        val now = System.currentTimeMillis()
        val e = prefs(c).edit().putLong("placeAt", now)
        rememberSurroundings(c, e, now)
        e.apply()
    }

    private fun meters(aLat: Double, aLng: Double, bLat: Double, bLng: Double): Float {
        val out = FloatArray(1)
        Location.distanceBetween(aLat, aLng, bLat, bLng, out)
        return out[0]
    }

    private fun isFreshEnough(location: Location, now: Long): Boolean {
        if (location.time <= 0L) return false
        return (now - location.time) <= STALE_MS
    }

    fun consider(c: Context, location: Location, forceDispatch: Boolean = false): Boolean {
        val appCtx = c.applicationContext
        if (!enabled(appCtx)) return false
        val p = prefs(appCtx)
        val fixTime = if (location.time > 0L) location.time else System.currentTimeMillis()
        val now = System.currentTimeMillis()

        if (!p.contains("placeLat") || forceDispatch) {
            p.edit()
                .putLong("handoffAt", now)
                .putLong("handoffFixAt", fixTime)
                .putLong("handoffLat", java.lang.Double.doubleToRawLongBits(location.latitude))
                .putLong("handoffLng", java.lang.Double.doubleToRawLongBits(location.longitude))
                .apply()
            startUpdate(appCtx, location.latitude, location.longitude, fixTime, now)
            return true
        }

        val placeLat = java.lang.Double.longBitsToDouble(p.getLong("placeLat", 0L))
        val placeLng = java.lang.Double.longBitsToDouble(p.getLong("placeLng", 0L))
        if (meters(placeLat, placeLng, location.latitude, location.longitude) < MOVE_METERS) return false

        val handoffAt = p.getLong("handoffAt", 0L)
        if (now - handoffAt < HANDOFF_GAP_MS && p.getLong("placeAt", 0L) <= handoffAt) {
            val lat = java.lang.Double.longBitsToDouble(p.getLong("handoffLat", 0L))
            val lng = java.lang.Double.longBitsToDouble(p.getLong("handoffLng", 0L))
            if (meters(lat, lng, location.latitude, location.longitude) < MOVE_METERS) return false
        }

        p.edit()
            .putLong("handoffAt", now)
            .putLong("handoffFixAt", fixTime)
            .putLong("handoffLat", java.lang.Double.doubleToRawLongBits(location.latitude))
            .putLong("handoffLng", java.lang.Double.doubleToRawLongBits(location.longitude))
            .apply()
        startUpdate(appCtx, location.latitude, location.longitude, fixTime, now)
        return true
    }

    private fun startUpdate(
        c: Context,
        latitude: Double,
        longitude: Double,
        time: Long,
        recordedAt: Long,
    ) {
        val appCtx = c.applicationContext
        bgExecutor.execute {
            try {
                setPlace(appCtx, latitude, longitude)
                recordSurroundingsNow(appCtx, recordedAt)
                DailyRescheduler.saveLocation(appCtx, latitude, longitude)
                DailyRescheduler.request(appCtx)
                appCtx.sendBroadcast(
                    Intent(ACTION_LOCATION_MOVED)
                        .setPackage(appCtx.packageName)
                        .putExtra("latitude", latitude)
                        .putExtra("longitude", longitude)
                        .putExtra("timestamp", time),
                )
            } catch (t: Throwable) {
                Log.w(TAG, "could not dispatch location moved update", t)
            }
        }
    }

    private fun newestLastKnown(lm: LocationManager, now: Long = System.currentTimeMillis()): Location? {
        var best: Location? = null
        for (provider in arrayOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )) {
            try {
                @Suppress("MissingPermission")
                val l = lm.getLastKnownLocation(provider) ?: continue
                if (!isFreshEnough(l, now)) continue
                if (best == null || l.time > best.time) best = l
            } catch (_: SecurityException) {
            } catch (_: RuntimeException) {
            }
        }
        return best
    }

    private fun enabledProvider(lm: LocationManager): String? {
        val order = arrayOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
        return order.firstOrNull {
            try {
                lm.isProviderEnabled(it)
            } catch (_: RuntimeException) {
                false
            }
        }
    }

    private fun currentLocation(c: Context, lm: LocationManager): Location? {
        val appCtx = c.applicationContext
        if (!HalaalRadioLocationService.hasForegroundLocationPermission(appCtx)) return null
        val provider = enabledProvider(lm) ?: return null
        val latch = CountDownLatch(1)
        var found: Location? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cancel = CancellationSignal()
                @Suppress("MissingPermission")
                lm.getCurrentLocation(provider, cancel, appCtx.mainExecutor) { l ->
                    found = l
                    latch.countDown()
                }
                if (!latch.await(ACTIVE_WAIT_MS, TimeUnit.MILLISECONDS)) cancel.cancel()
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        found = l
                        latch.countDown()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                    override fun onProviderEnabled(provider: String) = Unit

                    override fun onProviderDisabled(provider: String) = Unit
                }
                mainHandler.post {
                    try {
                        @Suppress("DEPRECATION", "MissingPermission")
                        lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    } catch (_: Throwable) {
                        latch.countDown()
                    }
                }
                if (!latch.await(ACTIVE_WAIT_MS, TimeUnit.MILLISECONDS)) {
                    mainHandler.post {
                        try {
                            lm.removeUpdates(listener)
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "current location request failed", t)
        }
        return found
    }

    fun travelCheck(c: Context, forceCurrentFix: Boolean = false) {
        val appCtx = c.applicationContext
        if (!enabled(appCtx)) return
        if (!permitted(appCtx)) {
            unregister(appCtx)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            schedulePeriodicTravelCheck(appCtx)
        }

        val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        try {
            listen(appCtx)
        } catch (t: Throwable) {
            Log.w(TAG, "could not listen again", t)
        }

        val now = System.currentTimeMillis()
        val known = newestLastKnown(lm, now)
        if (!forceCurrentFix && known != null && consider(appCtx, known)) return

        val p = prefs(appCtx)
        val wasCountry = p.getString("country", null)
        val country = networkCountry(appCtx)
        val wasZone = p.getString("zone", null)
        val journey =
            (wasCountry != null && country != null && wasCountry != country) ||
                (wasZone != null && wasZone != TimeZone.getDefault().id &&
                    p.getInt("offset", Int.MIN_VALUE) != offsetMinutes(now))
        val knowsNothing =
            !p.contains("placeLat") ||
                known == null ||
                (now - known.time > STALE_MS && known.time <= p.getLong("placeAt", 0L)) ||
                now - known.time > 2 * STALE_MS

        if (!forceCurrentFix && !journey && !knowsNothing) return
        if (!forceCurrentFix && now - p.getLong("activeAt", 0L) < ACTIVE_GAP_MS) return
        if (enabledProvider(lm) == null) return

        p.edit().putLong("activeAt", now).apply()

        val fix = currentLocation(appCtx, lm)
        if (fix == null) {
            if (journey) p.edit().putLong("activeAt", now - ACTIVE_GAP_MS + ACTIVE_RETRY_MS).apply()
            return
        }

        if (!consider(appCtx, fix, forceDispatch = forceCurrentFix)) {
            val e = p.edit()
            rememberSurroundings(appCtx, e, now)
            e.apply()
        }
    }

    fun checkNow(c: Context) {
        val appCtx = c.applicationContext
        if (!enabled(appCtx)) return
        pendingCheckNowRunnable.getAndSet(null)?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable {
            locationWaitExecutor.execute {
                try {
                    travelCheck(appCtx, forceCurrentFix = true)
                } catch (t: Throwable) {
                    Log.w(TAG, "checkNow failed", t)
                }
            }
        }
        pendingCheckNowRunnable.set(r)
        mainHandler.postDelayed(r, 2_000L)
    }
}

class HalaalRadioLocationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        try {
            when (intent.action) {
                HalaalRadioBackgroundLocation.ACTION_PASSIVE -> {
                    val location: Location? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED, Location::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(LocationManager.KEY_LOCATION_CHANGED)
                    }
                    val targetLocation = location ?: return
                    val pending = goAsync()
                    HalaalRadioBackgroundLocation.bgExecutor.execute {
                        try {
                            HalaalRadioBackgroundLocation.consider(appCtx, targetLocation)
                        } finally {
                            pending.finish()
                        }
                    }
                }
                HalaalRadioBackgroundLocation.ACTION_TRAVEL_CHECK -> {
                    val pending = goAsync()
                    HalaalRadioBackgroundLocation.bgExecutor.execute {
                        try {
                            HalaalRadioBackgroundLocation.travelCheck(appCtx)
                        } finally {
                            pending.finish()
                        }
                    }
                }
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    appCtx.sendBroadcast(
                        Intent(HalaalRadioBackgroundLocation.ACTION_TIMEZONE_CHANGED_APP)
                            .setPackage(appCtx.packageName)
                            .putExtra("zoneId", TimeZone.getDefault().id),
                    )
                    HalaalRadioBackgroundLocation.checkNow(appCtx)
                }
            }
        } catch (t: Throwable) {
            Log.w(HalaalRadioBackgroundLocation.TAG, "receiver failed", t)
        }
    }
}
