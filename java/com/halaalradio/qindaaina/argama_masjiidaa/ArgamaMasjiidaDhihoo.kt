package com.halaalradio.qindaaina.argama_masjiidaa

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.Executors

data class MasjiidaDhihoo(
    val name: String,
    val area: String,
    val latitude: Double,
    val longitude: Double,
    val note: String = ""
)

class ArgamaMasjiidaDhihooViews(
    val rootView: View,
    val tvStatus: TextView,
    val listContainer: LinearLayout,
    val btnRefreshLocation: Button,
    val btnOpenMapsSearch: Button
)

object ArgamaMasjiidaDhihoo {

    private val ioExecutor = Executors.newCachedThreadPool()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun distanceKm(
        userLat: Double,
        userLng: Double,
        mosqueLat: Double,
        mosqueLng: Double
    ): Double {
        val result = FloatArray(1)
        Location.distanceBetween(userLat, userLng, mosqueLat, mosqueLng, result)
        return result[0] / 1000.0
    }

    fun formatDistance(km: Double): String =
        if (km < 1.0) {
            String.format(Locale.US, "%.0f m", km * 1000)
        } else {
            String.format(Locale.US, "%.2f km", km)
        }

    fun sortedByDistance(
        userLat: Double,
        userLng: Double,
        mosques: List<MasjiidaDhihoo>
    ): List<Pair<MasjiidaDhihoo, Double>> =
        mosques.map {
            it to distanceKm(userLat, userLng, it.latitude, it.longitude)
        }.sortedBy { it.second }

    fun fetchNearbyMosquesFromLocation(
        userLat: Double,
        userLng: Double,
        radiusMeters: Int = 5000,
        onResult: (List<Pair<MasjiidaDhihoo, Double>>, String?) -> Unit
    ) {
        ioExecutor.execute {
            try {
                val query = """
                    [out:json][timeout:25];
                    (
                      node["amenity"="mosque"](around:$radiusMeters,$userLat,$userLng);
                      way["amenity"="mosque"](around:$radiusMeters,$userLat,$userLng);
                      relation["amenity"="mosque"](around:$radiusMeters,$userLat,$userLng);
                      node["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$userLat,$userLng);
                      way["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$userLat,$userLng);
                      relation["amenity"="place_of_worship"]["religion"="muslim"](around:$radiusMeters,$userLat,$userLng);
                    );
                    out center;
                """.trimIndent()

                val encoded = URLEncoder.encode(query, "UTF-8")
                val url = URL("https://overpass-api.de/api/interpreter?data=$encoded")

                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 25000
                    setRequestProperty("User-Agent", "HalaalRadioApp/1.0")
                }

                val code = connection.responseCode
                val body = if (code in 200..299) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                connection.disconnect()

                if (code !in 200..299) {
                    mainHandler.post {
                        onResult(emptyList(), "Masjiida barbaaduun hin danda'amne. Code: $code")
                    }
                    return@execute
                }

                val elements = JSONObject(body).optJSONArray("elements")
                val parsed = mutableListOf<MasjiidaDhihoo>()
                val seen = mutableSetOf<String>()

                if (elements != null) {
                    for (i in 0 until elements.length()) {
                        val obj = elements.optJSONObject(i) ?: continue
                        val tags = obj.optJSONObject("tags")

                        val center = obj.optJSONObject("center")
                        val lat = if (obj.has("lat")) {
                            obj.optDouble("lat", Double.NaN)
                        } else {
                            center?.optDouble("lat", Double.NaN) ?: Double.NaN
                        }

                        val lng = if (obj.has("lon")) {
                            obj.optDouble("lon", Double.NaN)
                        } else {
                            center?.optDouble("lon", Double.NaN) ?: Double.NaN
                        }

                        if (!lat.isFinite() || !lng.isFinite()) continue
                        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) continue

                        val name = tags?.optString("name").orEmpty()
                            .ifBlank { tags?.optString("name:om").orEmpty() }
                            .ifBlank { tags?.optString("name:en").orEmpty() }
                            .ifBlank { tags?.optString("name:ar").orEmpty() }
                            .ifBlank { "Masjiida" }

                        val street = tags?.optString("addr:street").orEmpty()
                        val city = tags?.optString("addr:city").orEmpty()
                            .ifBlank { tags?.optString("addr:suburb").orEmpty() }

                        val area = listOf(street, city)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                            .ifBlank {
                                String.format(Locale.US, "%.5f, %.5f", lat, lng)
                            }

                        val key = "${name.lowercase(Locale.ROOT)}_" +
                            "${String.format(Locale.US, "%.5f", lat)}_" +
                            String.format(Locale.US, "%.5f", lng)

                        if (!seen.add(key)) continue

                        parsed.add(
                            MasjiidaDhihoo(
                                name = name,
                                area = area,
                                latitude = lat,
                                longitude = lng,
                                note = tags?.optString("denomination").orEmpty()
                            )
                        )
                    }
                }

                val sorted = sortedByDistance(userLat, userLng, parsed)

                mainHandler.post {
                    onResult(sorted, null)
                }

            } catch (e: Exception) {
                mainHandler.post {
                    onResult(
                        emptyList(),
                        e.localizedMessage ?: "Dogoggora walqunnamtii"
                    )
                }
            }
        }
    }

    fun build(
        context: Context,
        userLat: Double,
        userLng: Double,
        locationLabel: String = "",
        radiusMeters: Int = 5000,
        onRefreshClick: () -> Unit = {},
        onBackToList: () -> Unit = {}
    ): ArgamaMasjiidaDhihooViews {

        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val bg = Color.rgb(235, 244, 242)
        val green = Color.rgb(8, 112, 65)
        val gold = Color.rgb(212, 175, 55)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(16), dp(14), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(4, 48, 32), green)
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(2), gold)
            }
        }

        val title = TextView(context).apply {
            text = "🕌 Argama Masjiida Dhihoo"
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        val placeSummary = formatPlaceSummary(userLat, userLng, locationLabel)

        val status = TextView(context).apply {
            text = "📍 $placeSummary • Masjiidota barbaadaa jira..."
            textSize = 12.5f
            gravity = Gravity.CENTER
            setTextColor(gold)
            setPadding(0, dp(6), 0, 0)
        }

        header.addView(title)
        header.addView(status)
        root.addView(header)

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, dp(10))
        }

        val refresh = Button(context).apply {
            text = "📍 Bakka Haaromsi"
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(green)
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener { onRefreshClick() }
        }

        val maps = Button(context).apply {
            text = "🗺 Maps Irratti Barbaadi"
            isAllCaps = false
            textSize = 12f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.rgb(20, 65, 95))
                cornerRadius = dp(12).toFloat()
            }
            setOnClickListener {
                openMosqueSearchInMaps(context, userLat, userLng)
            }
        }

        actions.addView(refresh, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginEnd = dp(5)
        })
        actions.addView(maps, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(5)
        })
        root.addView(actions)

        val scroll = ScrollView(context).apply {
            isFillViewport = true
        }

        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val views = ArgamaMasjiidaDhihooViews(
            root, status, list, refresh, maps
        )

        updateLocation(
            context = context,
            views = views,
            userLat = userLat,
            userLng = userLng,
            locationLabel = locationLabel,
            radiusMeters = radiusMeters,
            onBackToList = onBackToList
        )

        return views
    }

    private fun formatPlaceSummary(
        lat: Double,
        lng: Double,
        label: String
    ): String {
        val coords = String.format(Locale.US, "%.4f, %.4f", lat, lng)
        return if (label.isNotBlank()) "$label ($coords)" else coords
    }

    fun updateLocation(
        context: Context,
        views: ArgamaMasjiidaDhihooViews,
        userLat: Double,
        userLng: Double,
        locationLabel: String = "",
        radiusMeters: Int = 5000,
        onBackToList: () -> Unit = {},
        onMosqueClick: (MasjiidaDhihoo, Double) -> Unit = { mosque, _ ->
            showMosqueActionDialog(context, userLat, userLng, mosque)
        }
    ) {
        val activity = context as? Activity
        val placeSummary = formatPlaceSummary(userLat, userLng, locationLabel)

        views.tvStatus.text =
            "📍 $placeSummary • Masjiidota barbaadaa jira..."

        views.listContainer.removeAllViews()

        val loading = TextView(context).apply {
            text = "⏳ Masjiidota naannoo keessanii barbaadaa jira..."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
            setPadding(20, 40, 20, 40)
        }
        views.listContainer.addView(loading)

        fetchNearbyMosquesFromLocation(
            userLat, userLng, radiusMeters
        ) { items, error ->

            if (error != null) {
                views.tvStatus.text = "📍 $placeSummary"
                views.listContainer.removeAllViews()

                val message = TextView(context).apply {
                    text = "⚠ $error\n\nInterneetii keessan mirkaneeffadhaa."
                    textSize = 14f
                    gravity = Gravity.CENTER
                    setTextColor(Color.rgb(150, 35, 35))
                    setPadding(20, 30, 20, 30)
                }
                views.listContainer.addView(message)
                return@fetchNearbyMosquesFromLocation
            }

            views.tvStatus.text =
                "📍 $placeSummary • ${items.size} argaman"

            if (items.isEmpty()) {
                views.listContainer.removeAllViews()
                val empty = TextView(context).apply {
                    text = "Naannoo ${radiusMeters / 1000} km keessatti " +
                        "masjiinni galmaa'e hin argamne.\nMaps irratti barbaadaa."
                    textSize = 14f
                    gravity = Gravity.CENTER
                    setTextColor(Color.DKGRAY)
                    setPadding(20, 30, 20, 30)
                }
                views.listContainer.addView(empty)
                return@fetchNearbyMosquesFromLocation
            }

            if (activity != null) {
                activity.setContentView(views.rootView)
            }

            populateList(
                context,
                views.listContainer,
                items,
                onMosqueClick
            )
            onBackToList()
        }
    }

    private fun showMosqueActionDialog(
        context: Context,
        userLat: Double,
        userLng: Double,
        mosque: MasjiidaDhihoo
    ) {
        val distText = formatDistance(distanceKm(userLat, userLng, mosque.latitude, mosque.longitude))
        AlertDialog.Builder(context)
            .setTitle(mosque.name)
            .setMessage("${mosque.area}\nFageenya: $distText")
            .setPositiveButton("🧭 Gara Masjiidaa Deemi") { _, _ ->
                openMosqueNavigation(context, mosque)
            }
            .setNeutralButton("🗺 Maps Irratti Ilaali") { _, _ ->
                openMosqueInAppMap(context, userLat, userLng, mosque)
            }
            .setNegativeButton("Cufi", null)
            .show()
    }

    private fun populateList(
        context: Context,
        container: LinearLayout,
        items: List<Pair<MasjiidaDhihoo, Double>>,
        onMosqueClick: (MasjiidaDhihoo, Double) -> Unit
    ) {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        container.removeAllViews()

        items.forEach { (mosque, distance) ->

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(14).toFloat()
                    setStroke(dp(1), Color.rgb(205, 220, 216))
                }
                elevation = dp(2).toFloat()
            }

            val row = LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
            }

            val name = TextView(context).apply {
                text = mosque.name
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(8, 112, 65))
            }

            val dist = TextView(context).apply {
                text = formatDistance(distance)
                textSize = 12f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(8, 112, 65))
            }

            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(dist)

            val area = TextView(context).apply {
                text = mosque.area
                textSize = 12.5f
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(5), 0, dp(8))
            }

            val button = Button(context).apply {
                text = "🧭 Gara Masjiidaa Deemi"
                isAllCaps = false
                setOnClickListener {
                    openMosqueNavigation(context, mosque)
                }
            }

            card.addView(row)
            card.addView(area)
            card.addView(button)

            card.setOnClickListener {
                onMosqueClick(mosque, distance)
            }

            container.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            })
        }
    }

    fun openMosqueInAppMap(
        context: Context,
        userLat: Double,
        userLng: Double,
        mosque: MasjiidaDhihoo
    ) {
        val uri = Uri.parse(
            "geo:${mosque.latitude},${mosque.longitude}?q=${Uri.encode("${mosque.name} (${mosque.area})")}"
        )
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Fuula kaartaa banuu hin dandeenye",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openMosqueNavigation(
        context: Context,
        mosque: MasjiidaDhihoo
    ) {
        val uri = Uri.parse(
            "google.navigation:q=${mosque.latitude},${mosque.longitude}&mode=w"
        )

        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri)
                    .setPackage("com.google.android.apps.maps")
            )
        } catch (_: Exception) {
            try {
                val fallback = Uri.parse(
                    "geo:${mosque.latitude},${mosque.longitude}?q=${Uri.encode(mosque.name)}"
                )
                context.startActivity(Intent(Intent.ACTION_VIEW, fallback))
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "Appiin kaartaa hin banne",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun openMosqueSearchInMaps(
        context: Context,
        lat: Double,
        lng: Double
    ) {
        val uri = Uri.parse("geo:$lat,$lng?q=${Uri.encode("mosque masjid")}")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "Maps banachuu hin dandeenye",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
