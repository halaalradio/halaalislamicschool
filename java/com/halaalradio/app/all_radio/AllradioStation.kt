package com.halaalradio.app.all_radio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class RadioStationItem(
    val id: String,
    val name: String,
    val country: String,
    val category: String,
    val streamUrl: String,
    val language: String = "",
    val countryCode: String = ""
)

object AllradioStation {

    private const val JSON_URL =
        "https://raw.githubusercontent.com/halaalradio/islamic-school-backend/main/islamic_radio_stations.json"

    private const val CACHE_FILE =
        "islamic_radio_stations_cache.json"

    fun loadFromHtmlAssets(context: Context): List<RadioStationItem> {
        // 1. GitHub
        try {
            val json = downloadJson()
            if (json.isNotBlank()) {
                val stations = parseJson(json)
                if (stations.isNotEmpty()) {
                    saveCache(context, json)
                    return stations
                }
            }
        } catch (_: Exception) {
        }

        // 2. Cache
        try {
            val cache = File(context.filesDir, CACHE_FILE)
            if (cache.exists()) {
                val json = cache.readText(Charsets.UTF_8)
                if (json.isNotBlank()) {
                    val stations = parseJson(json)
                    if (stations.isNotEmpty()) return stations
                }
            }
        } catch (_: Exception) {
        }

        // 3. Local Assets
        val assetNames = listOf(
            "islamic_radio_stations.json",
            "all_radio_stations.json",
            "radio_stations.json"
        )

        for (assetName in assetNames) {
            try {
                context.assets.open(assetName).use { input ->
                    val json = input.bufferedReader(Charsets.UTF_8).readText()
                    val stations = parseJson(json)
                    if (stations.isNotEmpty()) return stations
                }
            } catch (_: Exception) {
            }
        }

        return emptyList()
    }

    private fun downloadJson(): String {
        val connection = URL(JSON_URL).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12000
        connection.readTimeout = 20000
        connection.setRequestProperty("User-Agent", "HalaalRadioFM-Android")
        connection.setRequestProperty("Accept", "application/json")

        try {
            connection.connect()
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw Exception("HTTP ${connection.responseCode}")
            }
            return BufferedReader(
                InputStreamReader(connection.inputStream, Charsets.UTF_8)
            ).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun saveCache(context: Context, json: String) {
        try {
            File(context.filesDir, CACHE_FILE).writeText(json, Charsets.UTF_8)
        } catch (_: Exception) {
        }
    }

    private fun parseJson(json: String): List<RadioStationItem> {
        val result = mutableListOf<RadioStationItem>()
        try {
            val root = json.trim()
            when {
                root.startsWith("[") -> scanArray(JSONArray(root), result)
                root.startsWith("{") -> scanObject(JSONObject(root), result)
                else -> return emptyList()
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return result.distinctBy { it.streamUrl.trim().lowercase() }
    }

    private fun scanArray(array: JSONArray, result: MutableList<RadioStationItem>) {
        for (i in 0 until array.length()) {
            try {
                when (val item = array.opt(i)) {
                    is JSONObject -> scanObject(item, result)
                    is JSONArray -> scanArray(item, result)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun scanObject(obj: JSONObject, result: MutableList<RadioStationItem>) {
        val streamUrl = firstString(
            obj,
            "url", "streamUrl", "stream_url", "url_resolved",
            "listen_url", "listenUrl", "audio_url", "stream"
        )

        if (streamUrl.isNotBlank()) {
            parseStation(obj, result)
        }

        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            try {
                when (val value = obj.opt(key)) {
                    is JSONArray -> scanArray(value, result)
                    is JSONObject -> scanObject(value, result)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun parseStation(obj: JSONObject, result: MutableList<RadioStationItem>) {
        val name = firstString(
            obj,
            "name", "title", "station_name", "radio_name", "channel_name", "label"
        )
        val streamUrl = firstString(
            obj,
            "url", "streamUrl", "stream_url", "url_resolved",
            "listen_url", "listenUrl", "audio_url", "stream"
        )
        val country = firstString(obj, "country", "country_name", "countryName", "state", "region")
        val countryCode = firstString(obj, "countrycode", "country_code", "countryCode")
        val language = firstString(obj, "language", "languages", "lang")
        val category = firstString(
            obj,
            "category", "categories", "genre", "genres", "tags", "tag", "type"
        )
        val stationId = firstString(obj, "stationuuid", "station_uuid", "uuid", "id")

        if (
            name.isBlank() ||
            streamUrl.isBlank() ||
            !streamUrl.startsWith("http", ignoreCase = true)
        ) {
            return
        }

        result.add(
            RadioStationItem(
                id = stationId.ifBlank { "radio_${UUID.randomUUID()}" },
                name = name,
                country = country.ifBlank { "Addunyaa" },
                category = category.ifBlank { "Raadiyoo Addunyaa" },
                streamUrl = streamUrl,
                language = language,
                countryCode = countryCode
            )
        )
    }

    private fun firstString(obj: JSONObject, vararg keys: String): String {
        for (key in keys) {
            try {
                val value = obj.opt(key)
                if (value != null && value != JSONObject.NULL) {
                    val text = when (value) {
                        is JSONArray -> (0 until value.length())
                            .mapNotNull { idx -> value.opt(idx)?.toString()?.trim()?.takeIf { it.isNotEmpty() } }
                            .joinToString(", ")
                        is JSONObject -> {
                            val parts = mutableListOf<String>()
                            val it = value.keys()
                            while (it.hasNext()) {
                                val k = it.next()
                                val v = value.opt(k)?.toString()?.trim()
                                if (!v.isNullOrEmpty()) parts.add("$k: $v")
                            }
                            parts.joinToString(", ")
                        }
                        else -> value.toString()
                    }
                    if (text.isNotBlank()) return text.trim()
                }
            } catch (_: Exception) {
            }
        }
        return ""
    }
}
