package com.halaalradio.qindaaina.argama_masjiidaa

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

data class MosqueItem(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

object NearbyMosquesScreen {

    private const val MASJID_HTML_URL = "file:///android_asset/masjid_mp.html"

    private val ioExecutor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val overpassEndpoints = listOf(
        "https://overpass-api.de/api/interpreter?data=",
        "https://overpass.private.coffee/api/interpreter?data=",
        "https://overpass.kumi.systems/api/interpreter?data="
    )

    private fun dp(context: Context, v: Int): Int {
        return (v * context.resources.displayMetrics.density).toInt()
    }

    private fun tr(lang: String, om: String, en: String, ar: String): String {
        return when (lang) {
            "en" -> en
            "ar" -> ar
            else -> om
        }
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val out = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, out)
        return out[0] / 1000.0
    }

    fun formatDistanceText(km: Double): String {
        return if (km < 1.0) {
            String.format(Locale.US, "%.0f m", km * 1000.0)
        } else {
            String.format(Locale.US, "%.2f km", km)
        }
    }

    private fun progressToRadiusKm(progress: Int): Double {
        val clamped = progress.coerceIn(0, 499)
        return (clamped + 1) / 10.0
    }

    private fun radiusKmToProgress(radiusKm: Double): Int {
        val steps = Math.round((radiusKm.coerceIn(0.1, 50.0)) * 10.0).toInt()
        return (steps - 1).coerceIn(0, 499)
    }

    private fun formatRadiusLabel(radiusKm: Double): String {
        return if (radiusKm < 1.0) {
            String.format(Locale.US, "%.0f m", radiusKm * 1000.0)
        } else if (Math.abs(radiusKm - radiusKm.toInt()) < 0.01) {
            "${radiusKm.toInt()} km"
        } else {
            String.format(Locale.US, "%.1f km", radiusKm)
        }
    }

    fun isInternetAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun showTurnOnInternetDialog(
        context: Context,
        currentLang: String = "om",
        onRetry: (() -> Unit)? = null
    ) {
        AlertDialog.Builder(context)
            .setTitle(tr(currentLang, "Interneti bani", "Turn on Internet", "شغّل الإنترنت"))
            .setMessage(
                tr(
                    currentLang,
                    "Kaartaa fi masjiidota naannoo argachuuf interneetii (Wi-Fi ykn Data) keessan banaa.",
                    "Turn on your internet (Wi-Fi or Mobile Data) to load the map and nearby mosques.",
                    "يرجى تشغيل الإنترنت (Wi-Fi أو بيانات الهاتف) لتحميل الخريطة والمساجد القريبة."
                )
            )
            .setCancelable(false)
            .setPositiveButton(
                tr(currentLang, "Settings Bani", "Open Settings", "فتح الإعدادات")
            ) { _, _ ->
                try {
                    context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                } catch (_: Exception) {
                    try {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(
                            context,
                            tr(currentLang, "Settings banuu hin dandeenye", "Unable to open settings", "تعذر فتح الإعدادات"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            .setNeutralButton(
                tr(currentLang, "Irra Deebi'i", "Retry", "إعادة المحاولة")
            ) { _, _ ->
                onRetry?.invoke()
            }
            .setNegativeButton(
                tr(currentLang, "Cufi", "Close", "إغلاق"),
                null
            )
            .show()
    }

    private fun showMapTypeDialog(
        context: Context,
        currentLang: String,
        currentType: String,
        onSelectType: (String) -> Unit
    ) {
        val types = arrayOf("default", "satellite", "terrain")
        val labels = arrayOf(
            tr(currentLang, "Default (Daandii & Magaalaa)", "Default (Map)", "الافتراضي (خريطة)"),
            tr(currentLang, "Satellite (Suuraa Samiirraa)", "Satellite", "القمر الصناعي"),
            tr(currentLang, "Terrain (Gaara & Teessuma)", "Terrain", "التضاريس")
        )
        val checkedIndex = types.indexOf(currentType).coerceAtLeast(0)

        AlertDialog.Builder(context)
            .setTitle(tr(currentLang, "Gosa Kaartaa Filadhu", "Map type", "نوع الخريطة"))
            .setSingleChoiceItems(labels, checkedIndex) { dialog, which ->
                onSelectType(types[which])
                dialog.dismiss()
            }
            .setNegativeButton(tr(currentLang, "Cufi", "Close", "إغلاق"), null)
            .show()
    }

    private fun openExternalMaps(
        context: Context,
        currentLang: String,
        lat: Double,
        lng: Double,
        label: String
    ) {
        val navUri = Uri.parse("google.navigation:q=$lat,$lng")
        val geoUri = Uri.parse("geo:$lat,$lng?q=${Uri.encode(label)}")
        val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")

        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, navUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) {
        }

        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (_: Exception) {
        }

        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                tr(currentLang, "Appiin kaartaa hin argamne", "No maps app found", "لم يتم العثور على تطبيق خرائط"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showMosqueDetailsDialog(
        context: Context,
        currentLang: String,
        mosque: MosqueItem,
        distKm: Double
    ) {
        val distText = formatDistanceText(distKm)
        val coordsText = String.format(Locale.US, "%.6f, %.6f", mosque.latitude, mosque.longitude)

        AlertDialog.Builder(context)
            .setTitle(mosque.name)
            .setMessage(
                "${mosque.address}\n" +
                    "${tr(currentLang, "Fageenya", "Distance", "المسافة")}: $distText\n" +
                    "${tr(currentLang, "Teessoo", "Coordinates", "الإحداثيات")}: $coordsText"
            )
            .setPositiveButton(
                tr(currentLang, "Karaa Agarsiisi", "Directions", "الاتجاهات")
            ) { _, _ ->
                openExternalMaps(context, currentLang, mosque.latitude, mosque.longitude, mosque.name)
            }
            .setNegativeButton(tr(currentLang, "Cufi", "Close", "إغلاق"), null)
            .show()
    }

    private fun fetchFromNominatimFallback(
        userLat: Double,
        userLng: Double,
        radiusKm: Double
    ): List<MosqueItem> {
        val effectiveKm = radiusKm.coerceIn(0.1, 50.0)
        val latDelta = (effectiveKm / 111.0).coerceAtLeast(0.002)
        val cosLat = Math.cos(Math.toRadians(userLat)).coerceAtLeast(0.2)
        val lonDelta = (effectiveKm / (111.0 * cosLat)).coerceAtLeast(0.002)

        val left = userLng - lonDelta
        val right = userLng + lonDelta
        val top = userLat + latDelta
        val bottom = userLat - latDelta

        val q = URLEncoder.encode("mosque", "UTF-8")
        val urlStr = "https://nominatim.openstreetmap.org/search?format=json&limit=40&q=$q" +
            "&bounded=1&viewbox=$left,$top,$right,$bottom"

        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 15000
            setRequestProperty("User-Agent", "HalaalRadioApp/1.0")
            setRequestProperty("Accept", "application/json")
        }

        val code = conn.responseCode
        val body = if (code in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            ""
        }
        conn.disconnect()

        if (code !in 200..299) return emptyList()
        val trimmed = body.trim()
        if (!trimmed.startsWith("[")) return emptyList()

        val arr = JSONArray(trimmed)
        val list = mutableListOf<MosqueItem>()
        val seen = mutableSetOf<String>()

        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lng = obj.optString("lon").toDoubleOrNull() ?: continue
            if (!lat.isFinite() || !lng.isFinite()) continue
            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue

            val displayName = obj.optString("display_name").orEmpty()
            val parts = displayName.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val name = parts.firstOrNull().orEmpty().ifBlank { "Masjiida / Mosque" }
            val address = parts.drop(1).take(2).joinToString(", ")
                .ifBlank { String.format(Locale.US, "%.4f, %.4f", lat, lng) }

            val key = "${name.lowercase(Locale.ROOT)}_${String.format(Locale.US, "%.4f", lat)}_${String.format(Locale.US, "%.4f", lng)}"
            if (!seen.add(key)) continue

            list.add(MosqueItem(name = name, address = address, latitude = lat, longitude = lng))
        }

        return list.sortedBy { distanceKm(userLat, userLng, it.latitude, it.longitude) }
    }

    fun fetchGlobalMosques(
        userLat: Double,
        userLng: Double,
        radiusKm: Double,
        onResult: (List<MosqueItem>, String?) -> Unit
    ) {
        val radiusMeters = Math.round((radiusKm.coerceIn(0.1, 50.0)) * 1000.0).toInt().coerceAtLeast(100)
        ioExecutor.execute {
            val query = """
                [out:json][timeout:15];
                (
                  node["amenity"="mosque"](around:$radiusMeters,$userLat,$userLng);
                  way["amenity"="mosque"](around:$radiusMeters,$userLat,$userLng);
                  node["building"="mosque"](around:$radiusMeters,$userLat,$userLng);
                  way["building"="mosque"](around:$radiusMeters,$userLat,$userLng);
                );
                out center;
            """.trimIndent()

            val encoded = URLEncoder.encode(query, "UTF-8")
            var lastError: String? = null

            for (baseUrl in overpassEndpoints) {
                try {
                    val url = URL("$baseUrl$encoded")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 12000
                        readTimeout = 18000
                        setRequestProperty("User-Agent", "HalaalRadioApp/1.0")
                        setRequestProperty("Accept", "application/json")
                    }

                    val code = conn.responseCode
                    val body = if (code in 200..299) {
                        conn.inputStream.bufferedReader().use { it.readText() }
                    } else {
                        conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }
                    conn.disconnect()

                    if (code !in 200..299) {
                        lastError = "HTTP $code"
                        continue
                    }

                    val trimmedBody = body.trim()
                    if (!trimmedBody.startsWith("{")) {
                        lastError = "Sarvariin XML/HTML deebise (busy)"
                        continue
                    }

                    val elements = JSONObject(trimmedBody).optJSONArray("elements")
                    val list = mutableListOf<MosqueItem>()
                    val seen = mutableSetOf<String>()

                    if (elements != null) {
                        for (i in 0 until elements.length()) {
                            val obj = elements.optJSONObject(i) ?: continue
                            val tags = obj.optJSONObject("tags")
                            val center = obj.optJSONObject("center")

                            val lat = if (obj.has("lat")) obj.optDouble("lat", Double.NaN)
                            else center?.optDouble("lat", Double.NaN) ?: Double.NaN

                            val lng = if (obj.has("lon")) obj.optDouble("lon", Double.NaN)
                            else center?.optDouble("lon", Double.NaN) ?: Double.NaN

                            if (!lat.isFinite() || !lng.isFinite()) continue
                            if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue

                            val name = tags?.optString("name").orEmpty()
                                .ifBlank { tags?.optString("name:om").orEmpty() }
                                .ifBlank { tags?.optString("name:en").orEmpty() }
                                .ifBlank { tags?.optString("name:ar").orEmpty() }
                                .ifBlank { "Masjiida / Mosque" }

                            val street = tags?.optString("addr:street").orEmpty()
                            val city = tags?.optString("addr:city").orEmpty()
                                .ifBlank { tags?.optString("addr:suburb").orEmpty() }
                                .ifBlank { tags?.optString("addr:state").orEmpty() }

                            val address = listOf(street, city)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                                .ifBlank { String.format(Locale.US, "%.4f, %.4f", lat, lng) }

                            val key = "${name.lowercase(Locale.ROOT)}_${String.format(Locale.US, "%.4f", lat)}_${String.format(Locale.US, "%.4f", lng)}"
                            if (!seen.add(key)) continue

                            list.add(MosqueItem(name = name, address = address, latitude = lat, longitude = lng))
                        }
                    }

                    val sorted = list.sortedBy { distanceKm(userLat, userLng, it.latitude, it.longitude) }
                    mainHandler.post { onResult(sorted, null) }
                    return@execute
                } catch (e: Exception) {
                    lastError = e.localizedMessage ?: "Network error"
                }
            }

            try {
                val fallbackList = fetchFromNominatimFallback(userLat, userLng, radiusKm)
                if (fallbackList.isNotEmpty()) {
                    mainHandler.post { onResult(fallbackList, null) }
                    return@execute
                }
            } catch (_: Exception) {
            }

            mainHandler.post { onResult(emptyList(), lastError ?: "HTTP 502") }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun buildListView(
        context: Context,
        currentLang: String,
        userLatitude: Double,
        userLongitude: Double,
        initialRadiusKm: Double = 5.0,
        mosques: List<MosqueItem> = emptyList(),
        onBackToHome: () -> Unit,
        onOpenMapScreen: ((View) -> Unit)? = null
    ): View {
        val density = context.resources.displayMetrics.density
        var selectedRadiusKm = initialRadiusKm.coerceIn(0.1, 50.0)
        var currentMosques: List<MosqueItem> = mosques
        var currentMapType = "default"
        var internetDialogShown = false
        var pendingHtmlCommand: String? = null
        var htmlLoaded = false

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 248, 247))
        }

        val mapWebView = WebView(context)

        // 1. TOP BAR
        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(context, 12), dp(context, 12), dp(context, 12), dp(context, 12))
            elevation = 3f * density
        }

        val btnBack = TextView(context).apply {
            text = "‹"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(30, 35, 34))
            setPadding(dp(context, 8), 0, dp(context, 14), 0)
            setOnClickListener {
                if (htmlLoaded) {
                    mapWebView.evaluateJavascript(
                        """
                        (function() {
                            var card = document.getElementById('selectedCard');
                            if (card && card.classList.contains('show')) {
                                if (typeof clearSelection === 'function') clearSelection();
                                return 'closed';
                            }
                            return 'exit';
                        })();
                        """.trimIndent()
                    ) { result ->
                        if (result?.contains("exit") == true) {
                            onBackToHome()
                        }
                    }
                } else {
                    onBackToHome()
                }
            }
        }

        val tvTitle = TextView(context).apply {
            text = tr(currentLang, "Masjiidota Dhihoo", "Nearby Mosques", "المساجد القريبة")
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(25, 30, 29))
        }

        topBar.addView(btnBack)
        topBar.addView(tvTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(topBar)

        // 2. RADIUS FILTER BAR (100 m - 50 km)
        val filterBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.rgb(34, 88, 72))
            setPadding(dp(context, 14), dp(context, 8), dp(context, 14), dp(context, 8))
        }

        val tvMin = TextView(context).apply {
            text = "100 m"
            textSize = 12f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        }

        val seekBar = SeekBar(context).apply {
            max = 499
            progress = radiusKmToProgress(selectedRadiusKm)
        }

        val tvMax = TextView(context).apply {
            text = "50 km"
            textSize = 12f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        }

        val tvActiveRadius = TextView(context).apply {
            text = formatRadiusLabel(selectedRadiusKm)
            textSize = 13.5f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            setPadding(dp(context, 12), 0, 0, 0)
        }

        filterBar.addView(tvMin)
        filterBar.addView(
            seekBar,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(context, 8)
                marginEnd = dp(context, 8)
            }
        )
        filterBar.addView(tvMax)
        filterBar.addView(tvActiveRadius)
        root.addView(filterBar)

        // 3. TOP MAP (masjid_mp.html WEBVIEW)
        val mapContainer = FrameLayout(context)
        mapWebView.apply {
            setBackgroundColor(Color.rgb(232, 238, 235))
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                cacheMode = WebSettings.LOAD_DEFAULT
                allowFileAccess = true
                allowContentAccess = true
                javaScriptCanOpenWindowsAutomatically = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            }

            webChromeClient = object : WebChromeClient() {
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    callback?.invoke(origin, true, false)
                }
            }

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val urlStr = request?.url?.toString().orEmpty()
                    if (urlStr.isBlank()) return false

                    if (urlStr.startsWith("file:///android_asset") ||
                        urlStr.startsWith("about:blank") ||
                        urlStr.startsWith("data:")
                    ) {
                        return false
                    }

                    if (urlStr.startsWith("intent://") ||
                        urlStr.startsWith("geo:") ||
                        urlStr.startsWith("google.navigation:") ||
                        urlStr.contains("google.com/maps/dir") ||
                        urlStr.contains("maps.google.com")
                    ) {
                        try {
                            if (urlStr.startsWith("intent://")) {
                                val parsed = Intent.parseUri(urlStr, Intent.URI_INTENT_SCHEME)
                                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                try {
                                    context.startActivity(parsed)
                                } catch (_: Exception) {
                                    val fallback = parsed.getStringExtra("browser_fallback_url")
                                    if (!fallback.isNullOrBlank()) {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(fallback))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            } else {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(urlStr))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                tr(
                                    currentLang,
                                    "Appiin kaartaa banuu hin dandeenye",
                                    "Unable to open maps app",
                                    "تعذر فتح تطبيق الخرائط"
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return true
                    }

                    return false
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    htmlLoaded = true
                    view?.evaluateJavascript(
                        """
                        (function() {
                            if (typeof map !== 'undefined') { map.invalidateSize(true); }
                            if (typeof setMapStyle === 'function') { setMapStyle('$currentMapType'); }
                            if (typeof setStyle === 'function') { setStyle('$currentMapType'); }
                        })();
                        """.trimIndent(),
                        null
                    )
                    pendingHtmlCommand?.let { cmd ->
                        pendingHtmlCommand = null
                        view?.evaluateJavascript(cmd, null)
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    errorCode: Int,
                    description: String?,
                    failingUrl: String?
                ) {
                    if (failingUrl?.startsWith("intent://") == true ||
                        failingUrl?.startsWith("geo:") == true ||
                        failingUrl?.startsWith("google.navigation:") == true
                    ) {
                        return
                    }
                    Toast.makeText(
                        context,
                        tr(
                            currentLang,
                            "Interneti bani — Kaartaa fe'uuf interneetii mirkaneeffadhu",
                            "Turn on Internet — Check connection to load map",
                            "شغّل الإنترنت — تحقق من الاتصال لتحميل الخريطة"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        fun runInMasjidHtml(jsCommand: String) {
            if (!htmlLoaded) {
                pendingHtmlCommand = jsCommand
                mapWebView.loadUrl(MASJID_HTML_URL)
            } else {
                mapWebView.evaluateJavascript(jsCommand, null)
            }
        }

        mapContainer.addView(
            mapWebView,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )

        val btnMapType = TextView(context).apply {
            text = tr(currentLang, "Kaartaa", "Map type", "الخريطة")
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(25, 30, 29))
            setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8))
            elevation = 4f * density
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(context, 8).toFloat()
            }
            setOnClickListener {
                showMapTypeDialog(context, currentLang, currentMapType) { chosenType ->
                    currentMapType = chosenType
                    runInMasjidHtml(
                        """
                        (function() {
                            if (typeof setMapStyle === 'function') { setMapStyle('$currentMapType'); }
                            if (typeof setStyle === 'function') { setStyle('$currentMapType'); }
                        })();
                        """.trimIndent()
                    )
                }
            }
        }

        mapContainer.addView(
            btnMapType,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                topMargin = dp(context, 10)
                marginEnd = dp(context, 10)
            }
        )

        root.addView(mapContainer, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        mapWebView.loadUrl(MASJID_HTML_URL)

        fun updateOverviewMap(items: List<Pair<MosqueItem, Double>>) {
            val arr = JSONArray()
            items.forEachIndexed { index, (m, d) ->
                arr.put(
                    JSONObject().apply {
                        put("index", index)
                        put("name", m.name)
                        put("address", m.address)
                        put("lat", m.latitude)
                        put("lng", m.longitude)
                        put("dist", formatDistanceText(d))
                    }
                )
            }

            val payloadCmd = """
                (function() {
                    window.userLat = $userLatitude;
                    window.userLng = $userLongitude;
                    window.mosquesData = $arr;
                    if (typeof setMosques === 'function') { setMosques($userLatitude, $userLongitude, $arr, '$currentMapType'); }
                    else if (typeof renderNearby === 'function') { renderNearby($userLatitude, $userLongitude, $arr, '$currentMapType'); }
                    else if (typeof initMap === 'function') { initMap($userLatitude, $userLongitude, $arr, '$currentMapType'); }
                })();
            """.trimIndent()

            runInMasjidHtml(payloadCmd)
        }

        // 4. BOTTOM LIST (SCROLLVIEW)
        val scrollView = ScrollView(context).apply { isFillViewport = true }
        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(context, 78))
        }
        scrollView.addView(listContainer)
        root.addView(scrollView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 235)))

        fun loadFromOverpass() {
            if (!isInternetAvailable(context)) {
                listContainer.removeAllViews()
                updateOverviewMap(emptyList())

                val noNetBanner = TextView(context).apply {
                    text = tr(
                        currentLang,
                        "Interneti bani! Masjiidota naannoo argachuuf interneetii keessan banaa.",
                        "Turn on Internet! Enable internet to find nearby mosques.",
                        "شغّل الإنترنت! فعّل الإنترنت للعثور على المساجد القريبة."
                    )
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.rgb(155, 35, 35))
                    setPadding(dp(context, 14), dp(context, 14), dp(context, 14), dp(context, 8))
                }
                listContainer.addView(noNetBanner)

                val btnRetry = Button(context).apply {
                    text = tr(
                        currentLang,
                        "Interneti bani / Irra Deebi'i",
                        "Turn on Internet / Retry",
                        "شغّل الإنترنت / إعادة المحاولة"
                    )
                    isAllCaps = false
                    setOnClickListener { showTurnOnInternetDialog(context, currentLang) { loadFromOverpass() } }
                }
                listContainer.addView(
                    btnRetry,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginStart = dp(context, 14)
                        topMargin = dp(context, 6)
                    }
                )

                if (!internetDialogShown) {
                    internetDialogShown = true
                    showTurnOnInternetDialog(context, currentLang) {
                        internetDialogShown = false
                        loadFromOverpass()
                    }
                }
                return
            }

            val radiusText = formatRadiusLabel(selectedRadiusKm)
            listContainer.removeAllViews()
            tvActiveRadius.text = radiusText

            val loadingTv = TextView(context).apply {
                text = tr(
                    currentLang,
                    "Masjiidota naannoo keessanii ($radiusText) barbaadaa jira...",
                    "Searching nearby mosques ($radiusText)...",
                    "جاري البحث عن المساجد القريبة ($radiusText)..."
                )
                textSize = 12.5f
                setTextColor(Color.rgb(34, 88, 72))
                setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 8))
            }
            listContainer.addView(loadingTv)

            fetchGlobalMosques(userLatitude, userLongitude, selectedRadiusKm) { fetched, error ->
                listContainer.removeAllViews()

                if (error != null) {
                    updateOverviewMap(emptyList())
                    val isGateway502 = error.contains("502") || error.contains("XML")
                    val errBanner = TextView(context).apply {
                        text = if (isGateway502) {
                            tr(
                                currentLang,
                                "Sarvariin masjiidaa yeroo ammaa dhiphateera ($error). Irra deebi'ii yaali.",
                                "Mosque server is busy right now ($error). Please retry.",
                                "خادم المساجد مشغول حالياً ($error). يرجى إعادة المحاولة."
                            )
                        } else {
                            tr(
                                currentLang,
                                "Walqunnamtii mirkaneeffadhu ($error).",
                                "Check connection ($error).",
                                "تحقق من الاتصال ($error)."
                            )
                        }
                        textSize = 12.5f
                        setTextColor(Color.rgb(155, 35, 35))
                        setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 8))
                    }
                    listContainer.addView(errBanner)

                    val btnRetry = Button(context).apply {
                        text = tr(currentLang, "Irra Deebi'i", "Retry", "إعادة المحاولة")
                        isAllCaps = false
                        setOnClickListener { loadFromOverpass() }
                    }
                    listContainer.addView(
                        btnRetry,
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            marginStart = dp(context, 14)
                            topMargin = dp(context, 4)
                        }
                    )
                    return@fetchGlobalMosques
                }

                currentMosques = fetched
                val rowsToShow = currentMosques
                    .map { mosque ->
                        mosque to distanceKm(userLatitude, userLongitude, mosque.latitude, mosque.longitude)
                    }
                    .filter { it.second <= selectedRadiusKm }
                    .sortedBy { it.second }

                updateOverviewMap(rowsToShow)

                if (rowsToShow.isEmpty()) {
                    val emptyTv = TextView(context).apply {
                        text = tr(
                            currentLang,
                            "Daangaa $radiusText keessatti masjiinni galmaa'e hin argamne.",
                            "No mosques found within $radiusText.",
                            "لم يتم العثور على مساجد ضمن $radiusText."
                        )
                        textSize = 12.5f
                        setTextColor(Color.rgb(90, 100, 96))
                        setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 8))
                    }
                    listContainer.addView(emptyTv)
                    return@fetchGlobalMosques
                }

                rowsToShow.forEachIndexed { index, (mosque, distKm) ->
                    val safeName = JSONObject.quote(mosque.name)
                    val safeAddr = JSONObject.quote(mosque.address)

                    val row = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setBackgroundColor(Color.WHITE)
                        setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12))
                        isClickable = true
                        isFocusable = true
                        setOnClickListener {
                            runInMasjidHtml(
                                """
                                (function() {
                                    if (typeof selectMosque === 'function') { selectMosque($index); }
                                    else if (typeof focusMosque === 'function') { focusMosque($index); }
                                    else if (typeof openMosque === 'function') { openMosque(${mosque.latitude}, ${mosque.longitude}, $safeName, $safeAddr); }
                                })();
                                """.trimIndent()
                            )
                        }
                        setOnLongClickListener {
                            showMosqueDetailsDialog(context, currentLang, mosque, distKm)
                            true
                        }
                    }

                    val leftSide = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                    }

                    val tvChevron = TextView(context).apply {
                        text = "‹"
                        textSize = 18f
                        setTextColor(Color.rgb(55, 130, 108))
                        setPadding(0, 0, dp(context, 8), 0)
                    }

                    val tvDist = TextView(context).apply {
                        text = formatDistanceText(distKm)
                        textSize = 13f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.rgb(34, 118, 92))
                    }

                    leftSide.addView(tvChevron)
                    leftSide.addView(tvDist)

                    val rightSide = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

                    val tvName = TextView(context).apply {
                        text = mosque.name
                        textSize = 14f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.rgb(22, 112, 86))
                    }

                    val tvAddr = TextView(context).apply {
                        text = mosque.address
                        textSize = 11.5f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.rgb(38, 44, 42))
                        setPadding(0, dp(context, 2), 0, 0)
                    }

                    rightSide.addView(tvName)
                    rightSide.addView(tvAddr)

                    row.addView(leftSide, LinearLayout.LayoutParams(dp(context, 98), LinearLayout.LayoutParams.WRAP_CONTENT))
                    row.addView(
                        rightSide,
                        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = dp(context, 8)
                        }
                    )

                    listContainer.addView(row)
                    listContainer.addView(
                        View(context).apply { setBackgroundColor(Color.rgb(224, 232, 229)) },
                        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 1))
                    )
                }
            }
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                selectedRadiusKm = progressToRadiusKm(progress)
                tvActiveRadius.text = formatRadiusLabel(selectedRadiusKm)
            }

            override fun onStartTrackingTouch(sb: SeekBar?) = Unit

            override fun onStopTrackingTouch(sb: SeekBar?) {
                loadFromOverpass()
            }
        })

        loadFromOverpass()
        return root
    }
}
