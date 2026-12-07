package com.halaalradio.app.quran

import android.content.Context
import android.text.Html
import android.text.Spanned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object Tafsiira {

    private const val JSON_FILE_NAME = "tafsira.json"
    private const val HTML_FILE_NAME = "tafsiira.html"

    private const val REMOTE_URL =
        "https://raw.githubusercontent.com/halaalradio/halaalislamicschool/main/tafsira.json"

    private val lock = Any()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var tafsiiraMap: Map<String, String> = emptyMap()
    private var rawHtmlCache: String? = null
    private var loaded = false

    fun getLocalFile(context: Context): File =
        File(context.filesDir, JSON_FILE_NAME)

    fun getLocalHtmlFile(context: Context): File =
        File(context.filesDir, HTML_FILE_NAME)

    fun isDownloaded(context: Context): Boolean {
        val file = getLocalFile(context)
        return file.exists() && file.length() > 0L
    }

    fun load(context: Context) {
        if (loaded) return

        synchronized(lock) {
            if (loaded) return

            val appContext = context.applicationContext
            val mergedMap = linkedMapOf<String, String>()
            var htmlResult: String? = null

            // 1. Local JSON
            val localJson = getLocalFile(appContext)
            if (localJson.exists() && localJson.length() > 0L) {
                try {
                    mergedMap.putAll(parseJson(localJson.readText(Charsets.UTF_8)))
                } catch (_: Exception) {
                }
            }

            // 2. Asset JSON fallback
            if (mergedMap.isEmpty()) {
                try {
                    val jsonText = appContext.assets
                        .open(JSON_FILE_NAME)
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                    mergedMap.putAll(parseJson(jsonText))
                } catch (_: Exception) {
                }
            }

            // 3. Local HTML (if present)
            val localHtml = getLocalHtmlFile(appContext)
            if (localHtml.exists() && localHtml.length() > 0L) {
                try {
                    htmlResult = localHtml.readText(Charsets.UTF_8)
                } catch (_: Exception) {
                    htmlResult = null
                }
            }

            // 4. Asset HTML fallback (tafsiira.html)
            if (htmlResult.isNullOrBlank()) {
                try {
                    htmlResult = appContext.assets
                        .open(HTML_FILE_NAME)
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                } catch (_: Exception) {
                    htmlResult = null
                }
            }

            // 5. HTML keessaa tafsiira baasuun bakka hin guutamnetti dabaluu
            if (!htmlResult.isNullOrBlank()) {
                val htmlTafsirs = parseHtmlTafsirs(htmlResult)
                for ((k, v) in htmlTafsirs) {
                    if (mergedMap[k].isNullOrBlank() && v.isNotBlank()) {
                        mergedMap[k] = v
                    }
                }
            }

            tafsiiraMap = mergedMap
            rawHtmlCache = htmlResult
            loaded = true
        }
    }

    fun loadAsync(
        context: Context,
        onLoaded: (() -> Unit)? = null
    ) {
        if (loaded) {
            onLoaded?.invoke()
            return
        }

        val appContext = context.applicationContext
        ioScope.launch {
            load(appContext)
            if (onLoaded != null) {
                withContext(Dispatchers.Main) {
                    onLoaded()
                }
            }
        }
    }

    fun getTafsiira(
        context: Context,
        surah: Int,
        ayah: Int
    ): String {
        load(context)
        val raw = synchronized(lock) {
            tafsiiraMap["$surah:$ayah"] ?: ""
        }
        return if (raw.contains("<")) {
            htmlToPlainText(raw)
        } else {
            raw
        }
    }

    fun getAyahHtml(
        context: Context,
        surah: Int,
        ayah: Int
    ): String {
        load(context)
        val entry = synchronized(lock) {
            tafsiiraMap["$surah:$ayah"] ?: ""
        }
        if (entry.isBlank()) return ""

        return if (entry.contains("<")) {
            entry
        } else {
            "<p>${escapeHtml(entry)}</p>"
        }
    }

    fun getAyahSpanned(
        context: Context,
        surah: Int,
        ayah: Int
    ): Spanned {
        return fromHtmlCompat(getAyahHtml(context, surah, ayah))
    }

    fun getFullTafsiiraHtml(context: Context): String {
        load(context)
        return synchronized(lock) {
            rawHtmlCache ?: ""
        }
    }

    fun getAllTafsiira(context: Context): Map<String, String> {
        load(context)
        synchronized(lock) {
            return tafsiiraMap.toMap()
        }
    }

    fun getTafsiiraCount(context: Context): Int {
        load(context)
        synchronized(lock) {
            return tafsiiraMap.size
        }
    }

    fun fromHtmlCompat(html: String): Spanned {
        return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
    }

    fun htmlToPlainText(html: String): String {
        return fromHtmlCompat(html).toString().trim()
    }

    private fun escapeHtml(text: String): String {
        return buildString(text.length) {
            for (ch in text) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    '\n' -> append("<br>")
                    else -> append(ch)
                }
            }
        }
    }

    // HTML keessaa id="1:1" / data-ayah="1:1" yookaan data-surah & data-ayah barbaada
    private fun parseHtmlTafsirs(html: String): Map<String, String> {
        val map = linkedMapOf<String, String>()

        val keyBlockRegex = Regex(
            pattern = """<(?:div|section|article|p)[^>]*\b(?:id|data-ayah|data-key)=["'](\d+:\d+)["'][^>]*>(.*?)</(?:div|section|article|p)>""",
            options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )

        keyBlockRegex.findAll(html).forEach { match ->
            val key = match.groupValues[1]
            val innerHtml = match.groupValues[2]
            val plain = htmlToPlainText(innerHtml)
            if (plain.isNotBlank()) {
                map[key] = plain
            }
        }

        return map
    }

    private fun parseJson(jsonText: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val text = jsonText.trim()
        if (text.isEmpty()) return result

        if (text.startsWith("{")) {
            val root = JSONObject(text)
            val keys = root.keys()

            while (keys.hasNext()) {
                val key = keys.next()
                val value = root.opt(key)

                if (key.matches(Regex("\\d+:\\d+"))) {
                    val tafsirText = stringifyJsonValue(value).trim()
                    if (tafsirText.isNotBlank()) {
                        result[key] = tafsirText
                    }
                } else if (value is JSONObject) {
                    val innerKeys = value.keys()
                    while (innerKeys.hasNext()) {
                        val innerKey = innerKeys.next()
                        if (innerKey.matches(Regex("\\d+:\\d+"))) {
                            val tafsirText = stringifyJsonValue(value.opt(innerKey)).trim()
                            if (tafsirText.isNotBlank()) {
                                result[innerKey] = tafsirText
                            }
                        }
                    }
                }
            }

            val surahs = root.optJSONArray("surahs")
                ?: root.optJSONArray("chapters")
                ?: root.optJSONObject("data")?.optJSONArray("surahs")

            if (surahs != null) {
                parseSurahs(surahs, result)
            }

            val dataArray = root.optJSONArray("data")
            if (dataArray != null) {
                parseArray(dataArray, result)
            }
        } else if (text.startsWith("[")) {
            parseArray(JSONArray(text), result)
        }

        return result
    }

    private fun parseSurahs(
        surahs: JSONArray,
        result: MutableMap<String, String>
    ) {
        for (i in 0 until surahs.length()) {
            val surahObj = surahs.optJSONObject(i) ?: continue
            val surahNumber = surahObj.optInt(
                "number",
                surahObj.optInt("surah_number", surahObj.optInt("id", i + 1))
            )
            if (surahNumber <= 0) continue

            val ayahs = surahObj.optJSONArray("ayahs")
                ?: surahObj.optJSONArray("verses")
                ?: surahObj.optJSONArray("items")
                ?: continue

            for (j in 0 until ayahs.length()) {
                val ayahObj = ayahs.optJSONObject(j) ?: continue
                val ayahNumber = ayahObj.optInt(
                    "numberInSurah",
                    ayahObj.optInt(
                        "ayah_number",
                        ayahObj.optInt("ayah", ayahObj.optInt("number", j + 1))
                    )
                )
                if (ayahNumber <= 0) continue

                val tafsirText = extractText(ayahObj)
                if (tafsirText.isNotBlank()) {
                    result["$surahNumber:$ayahNumber"] = tafsirText.trim()
                }
            }
        }
    }

    private fun parseArray(
        array: JSONArray,
        result: MutableMap<String, String>
    ) {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val surahObject = obj.optJSONObject("surah")

            val surahNumber = obj.optInt(
                "surah_number",
                obj.optInt("surah", obj.optInt("chapter", surahObject?.optInt("number", 0) ?: 0))
            )
            val ayahNumber = obj.optInt(
                "ayah_number",
                obj.optInt("ayah", obj.optInt("numberInSurah", obj.optInt("verse", 0)))
            )
            if (surahNumber <= 0 || ayahNumber <= 0) continue

            val tafsirText = extractText(obj)
            if (tafsirText.isNotBlank()) {
                result["$surahNumber:$ayahNumber"] = tafsirText.trim()
            }
        }
    }

    private fun extractText(obj: JSONObject): String {
        val priorityFields = listOf(
            "tafsir",
            "tafsir_oromo",
            "tafsirOromo",
            "oromo_tafsir",
            "oromoTafsir",
            "oromo",
            "afaan_oromoo",
            "translation",
            "commentary",
            "explanation",
            "text",
            "content",
            "arabic"
        )

        val parts = mutableListOf<String>()
        val usedKeys = mutableSetOf<String>()

        for (field in priorityFields) {
            if (obj.has(field) && !obj.isNull(field)) {
                val str = stringifyJsonValue(obj.opt(field)).trim()
                if (str.isNotBlank()) {
                    parts.add(str)
                }
                usedKeys.add(field.lowercase())
            }
        }

        val ignoreMetaKeys = setOf(
            "number", "numberinsurah", "surah_number", "surah",
            "ayah_number", "ayah", "verse", "chapter", "id"
        )

        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val lower = key.lowercase()
            if (lower in usedKeys || lower in ignoreMetaKeys) continue
            val str = stringifyJsonValue(obj.opt(key)).trim()
            if (str.isNotBlank()) {
                parts.add("$key: $str")
            }
        }

        return parts.joinToString("\n\n").trim()
    }

    private fun stringifyJsonValue(value: Any?): String {
        return when (value) {
            null, JSONObject.NULL -> ""
            is String -> value
            is Number, is Boolean -> value.toString()
            is JSONArray -> (0 until value.length())
                .mapNotNull { idx -> stringifyJsonValue(value.opt(idx)).takeIf { it.isNotBlank() } }
                .joinToString("\n")
            is JSONObject -> {
                val parts = mutableListOf<String>()
                val it = value.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = stringifyJsonValue(value.opt(k))
                    if (v.isNotBlank()) parts.add("$k: $v")
                }
                parts.joinToString("\n")
            }
            else -> value.toString()
        }
    }

    fun downloadBlocking(context: Context): Boolean {
        var connection: HttpURLConnection? = null
        val appContext = context.applicationContext
        val targetFile = getLocalFile(appContext)
        val tempFile = File(appContext.filesDir, "$JSON_FILE_NAME.tmp")

        return try {
            connection = (URL(REMOTE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 30000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "HalaalRadioFM-Android")
            }

            connection?.connect()

            val responseCode = connection?.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                tempFile.delete()
                return false
            }

            val inputStream = connection?.inputStream
            if (inputStream == null) {
                tempFile.delete()
                return false
            }

            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count == -1) break
                        output.write(buffer, 0, count)
                    }
                    output.flush()
                }
            }

            if (!tempFile.exists() || tempFile.length() <= 0L) {
                tempFile.delete()
                return false
            }

            val downloadedText = tempFile.readText(Charsets.UTF_8)
            val parsed = parseJson(downloadedText)

            if (parsed.size < 10) {
                tempFile.delete()
                return false
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }

            val renamed = tempFile.renameTo(targetFile)
            if (!renamed) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            synchronized(lock) {
                tafsiiraMap = parsed
                loaded = true
            }

            QuranDataManager.invalidate(appContext)
            true
        } catch (_: Exception) {
            tempFile.delete()
            false
        } finally {
            connection?.disconnect()
        }
    }

    fun invalidate() {
        synchronized(lock) {
            tafsiiraMap = emptyMap()
            rawHtmlCache = null
            loaded = false
        }
    }

    fun clearCache(context: Context): Boolean {
        invalidate()
        val file = getLocalFile(context)
        val temp = File(context.filesDir, "$JSON_FILE_NAME.tmp")
        temp.delete()
        return if (file.exists()) file.delete() else true
    }
}
