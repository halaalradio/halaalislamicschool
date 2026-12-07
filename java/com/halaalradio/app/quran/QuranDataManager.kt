package com.halaalradio.app.quran

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class QuranAyah(
    val surah: Int,
    val ayah: Int,
    val arabic: String,
    val meaning: String,
    val tafsir: String
)

object QuranDataManager {

    // --------------------------------------------------
    // QURAN PNG PAGES (1 - 604)
    // --------------------------------------------------

    private const val BASE_URL =
        "https://raw.githubusercontent.com/halaalradio/Islamicschool/main/"

    private const val IMAGE_EXTENSION = "png"
    private const val TOTAL_PAGES = 604
    private const val DATA_SUBDIR = "quran_data"

    // Optional text metadata only if ever needed
    val REMOTE_JSON_FILES = emptyList<String>()

    private var loaded = false

    private val warnings = mutableListOf<String>()
    private val arabicAyahs = mutableMapOf<String, String>()
    private val meanings = mutableMapOf<String, String>()
    private val tafsirs = mutableMapOf<String, String>()
    private val surahNames = mutableMapOf<Int, String>()
    private val allAyahs = mutableListOf<QuranAyah>()

    private fun key(surah: Int, ayah: Int): String = "$surah:$ayah"

    fun getTotalPages(): Int = TOTAL_PAGES

    fun getPageImageUrl(page: Int): String {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        return "$BASE_URL$safePage.$IMAGE_EXTENSION"
    }

    fun getWarnings(): List<String> = warnings.toList()

    // --------------------------------------------------
    // LOCAL DATA & METADATA HELPERS
    // --------------------------------------------------

    fun getDataDirectory(context: Context): File =
        File(context.filesDir, DATA_SUBDIR).apply {
            if (!exists()) mkdirs()
        }

    fun getLocalJsonFile(context: Context, fileName: String): File =
        File(getDataDirectory(context), fileName)

    fun getRemoteJsonUrl(fileName: String): String =
        "$BASE_URL$fileName"

    fun getTafsirRemoteUrl(): String =
        "${BASE_URL}tafsira.json"

    fun areAllJsonDownloaded(context: Context): Boolean = true

    fun getDownloadedJsonCount(context: Context): Int = 0

    fun deleteDownloadedJsonFiles(context: Context): Boolean {
        val directory = getDataDirectory(context)
        val result = if (directory.exists()) directory.deleteRecursively() else true
        invalidate()
        return result
    }

    fun downloadSingleJsonBlocking(context: Context, fileName: String): Boolean = false

    fun downloadAllJsonBlocking(
        context: Context,
        onProgress: ((Int, Int, String) -> Unit)? = null
    ): Int = 0

    private fun isValidJson(text: String): Boolean {
        val content = text.trim()
        if (content.isEmpty()) return false
        return try {
            when {
                content.startsWith("{") -> {
                    JSONObject(content)
                    true
                }
                content.startsWith("[") -> {
                    JSONArray(content)
                    true
                }
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun readFileOrAsset(context: Context, fileName: String): String? {
        val local = getLocalJsonFile(context, fileName)
        if (local.exists() && local.length() > 0L) {
            try {
                val text = local.readText(Charsets.UTF_8)
                if (isValidJson(text)) return text
            } catch (_: Exception) {
            }
        }
        return try {
            context.assets.open(fileName)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        } catch (_: Exception) {
            null
        }
    }

    private fun firstString(obj: JSONObject, vararg fields: String): String {
        for (field in fields) {
            val value = obj.opt(field)
            if (value is String && value.isNotBlank()) return value.trim()
        }
        return ""
    }

    private fun firstInt(obj: JSONObject, vararg fields: String): Int {
        for (field in fields) {
            val value = obj.opt(field)
            when (value) {
                is Number -> if (value.toInt() > 0) return value.toInt()
                is String -> {
                    val number = value.toIntOrNull()
                    if (number != null && number > 0) return number
                }
            }
        }
        return 0
    }

    private fun extractSurahNumber(obj: JSONObject): Int {
        val surahObject = obj.optJSONObject("surah")
        if (surahObject != null) {
            val number = firstInt(surahObject, "number", "surah_number", "surahNumber", "id")
            if (number > 0) return number
        }
        return firstInt(obj, "surah_number", "surahNumber", "surah", "chapter", "chapter_number")
    }

    private fun extractAyahNumber(obj: JSONObject): Int =
        firstInt(obj, "numberInSurah", "ayah_number", "ayahNumber", "ayah", "verse_number", "verse", "number")

    private fun extractSurahName(obj: JSONObject): String {
        val surahObject = obj.optJSONObject("surah")
        if (surahObject != null) {
            val name = firstString(surahObject, "name", "arabicName", "englishName", "name_en", "name_ar")
            if (name.isNotBlank()) return name
        }
        return firstString(obj, "surahName", "surah_name", "name")
    }

    private fun parseArabicSurahs(root: JSONObject) {
        val surahs = root.optJSONArray("surahs")
            ?: root.optJSONObject("data")?.optJSONArray("surahs")
            ?: root.optJSONArray("chapters")

        if (surahs == null) {
            val data = root.optJSONArray("data")
            if (data != null) parseArabicArray(data)
            return
        }

        for (i in 0 until surahs.length()) {
            val surah = surahs.optJSONObject(i) ?: continue
            val s = firstInt(surah, "number", "surah_number", "surahNumber", "id")
                .let { if (it > 0) it else i + 1 }
            if (s !in 1..114) continue

            val name = firstString(surah, "name", "arabicName", "englishName", "name_ar")
            if (name.isNotBlank()) surahNames[s] = name

            val ayahs = surah.optJSONArray("ayahs")
                ?: surah.optJSONArray("verses")
                ?: surah.optJSONArray("items")
                ?: continue

            for (j in 0 until ayahs.length()) {
                val ayah = ayahs.optJSONObject(j) ?: continue
                val a = firstInt(ayah, "numberInSurah", "ayah_number", "ayahNumber", "ayah", "verse_number", "number")
                    .let { if (it > 0) it else j + 1 }
                val arabic = firstString(ayah, "text", "arabic", "text_ar", "arabic_text")
                if (a > 0 && arabic.isNotBlank()) {
                    arabicAyahs[key(s, a)] = arabic
                }
            }
        }
    }

    private fun parseArabicArray(array: JSONArray) {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val s = extractSurahNumber(obj)
            val a = extractAyahNumber(obj)
            if (s !in 1..114 || a <= 0) continue

            val arabic = firstString(obj, "arabic", "text_ar", "arabic_text", "text")
            if (arabic.isNotBlank()) arabicAyahs[key(s, a)] = arabic

            val name = extractSurahName(obj)
            if (name.isNotBlank()) surahNames[s] = name
        }
    }

    private fun parseArabicJson(raw: String?) {
        if (raw.isNullOrBlank()) return
        try {
            val text = raw.trim()
            when {
                text.startsWith("{") -> parseArabicSurahs(JSONObject(text))
                text.startsWith("[") -> parseArabicArray(JSONArray(text))
            }
        } catch (e: Exception) {
            warnings.add("Qur'aana Arabaa: ${e.message}")
        }
    }

    private fun extractMeaningText(obj: JSONObject): String =
        firstString(obj, "meaning", "oromo_meaning", "oromoMeaning", "translation", "translated_text", "text", "oromo", "om")

    private fun parseMeaningArray(array: JSONArray) {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val s = extractSurahNumber(obj)
            val a = extractAyahNumber(obj)
            if (s !in 1..114 || a <= 0) continue

            val text = extractMeaningText(obj)
            if (text.isNotBlank()) meanings[key(s, a)] = text

            val name = extractSurahName(obj)
            if (name.isNotBlank()) surahNames[s] = name
        }
    }

    private fun parseMeaningSurahs(array: JSONArray) {
        for (i in 0 until array.length()) {
            val surahObj = array.optJSONObject(i) ?: continue
            val s = firstInt(surahObj, "number", "surah_number", "surahNumber", "id")
                .let { if (it > 0) it else i + 1 }
            if (s !in 1..114) continue

            val name = firstString(surahObj, "name", "surahName", "surah_name", "englishName")
            if (name.isNotBlank()) surahNames[s] = name

            val ayahs = surahObj.optJSONArray("ayahs")
                ?: surahObj.optJSONArray("verses")
                ?: surahObj.optJSONArray("items")
                ?: continue

            for (j in 0 until ayahs.length()) {
                val ayahObj = ayahs.optJSONObject(j) ?: continue
                val a = extractAyahNumber(ayahObj).let { if (it > 0) it else j + 1 }
                val text = extractMeaningText(ayahObj)
                if (a > 0 && text.isNotBlank()) meanings[key(s, a)] = text
            }
        }
    }

    private fun parseMeaningJson(raw: String?) {
        if (raw.isNullOrBlank()) return
        try {
            val text = raw.trim()
            when {
                text.startsWith("{") -> {
                    val root = JSONObject(text)
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (!k.matches(Regex("\\d+:\\d+"))) continue
                        val value = root.opt(k)
                        val meaning = when (value) {
                            is String -> value.trim()
                            is JSONObject -> extractMeaningText(value)
                            else -> ""
                        }
                        if (meaning.isNotBlank()) meanings[k] = meaning
                    }

                    val surahs = root.optJSONArray("surahs")
                        ?: root.optJSONObject("data")?.optJSONArray("surahs")
                    if (surahs != null) parseMeaningSurahs(surahs)

                    val dataArray = root.optJSONArray("data")
                    if (dataArray != null) parseMeaningArray(dataArray)

                    val ayahs = root.optJSONArray("ayahs")
                        ?: root.optJSONArray("verses")
                        ?: root.optJSONArray("items")
                    if (ayahs != null) parseMeaningArray(ayahs)
                }
                text.startsWith("[") -> parseMeaningArray(JSONArray(text))
            }
        } catch (e: Exception) {
            warnings.add("Hiika Afaan Oromoo: ${e.message}")
        }
    }

    private fun loadTafsir(context: Context) {
        try {
            val data = Tafsiira.getAllTafsiira(context)
            tafsirs.putAll(data)
        } catch (_: Exception) {
        }
    }

    private fun buildAyahs() {
        allAyahs.clear()
        val sorted = arabicAyahs.keys.sortedWith(
            compareBy<String> { it.substringBefore(":").toIntOrNull() ?: 0 }
                .thenBy { it.substringAfter(":").toIntOrNull() ?: 0 }
        )
        for (k in sorted) {
            val parts = k.split(":")
            if (parts.size != 2) continue
            val s = parts[0].toIntOrNull() ?: continue
            val a = parts[1].toIntOrNull() ?: continue
            allAyahs.add(
                QuranAyah(
                    surah = s,
                    ayah = a,
                    arabic = arabicAyahs[k] ?: "",
                    meaning = meanings[k] ?: "",
                    tafsir = tafsirs[k] ?: ""
                )
            )
        }
    }

    @Synchronized
    fun invalidate(context: Context? = null) {
        loaded = false
        clearData()
        if (context != null) load(context)
    }

    private fun clearData() {
        warnings.clear()
        arabicAyahs.clear()
        meanings.clear()
        tafsirs.clear()
        surahNames.clear()
        allAyahs.clear()
    }

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        clearData()

        val arabic = readFileOrAsset(context, "quran-arabic.json")
        parseArabicJson(arabic)

        val oromo = readFileOrAsset(context, "oromo_meaning.json")
        parseMeaningJson(oromo)

        loadTafsir(context)
        buildAyahs()
        loaded = true
    }

    fun hasData(context: Context): Boolean {
        load(context)
        return allAyahs.isNotEmpty()
    }

    fun getAllAyahs(context: Context): List<QuranAyah> {
        load(context)
        return allAyahs.toList()
    }

    fun getAyah(context: Context, surah: Int, ayah: Int): QuranAyah? {
        load(context)
        val k = key(surah, ayah)
        val arabic = arabicAyahs[k] ?: ""
        val meaning = meanings[k] ?: ""
        val tafsir = tafsirs[k] ?: ""
        if (arabic.isBlank() && meaning.isBlank() && tafsir.isBlank()) return null
        return QuranAyah(surah, ayah, arabic, meaning, tafsir)
    }

    fun getAyahsForSurah(context: Context, surah: Int): List<QuranAyah> {
        load(context)
        return allAyahs.filter { it.surah == surah }
    }

    fun getSurahName(context: Context, surah: Int): String {
        load(context)
        return surahNames[surah] ?: "Suuraa $surah"
    }

    fun getMeaning(context: Context, surah: Int, ayah: Int): String {
        load(context)
        return meanings[key(surah, ayah)] ?: ""
    }

    fun getTafsir(context: Context, surah: Int, ayah: Int): String {
        load(context)
        return tafsirs[key(surah, ayah)] ?: ""
    }

    fun getTafsirCount(context: Context): Int {
        load(context)
        return tafsirs.size
    }

    fun hasTafsir(context: Context, surah: Int, ayah: Int): Boolean {
        load(context)
        return tafsirs[key(surah, ayah)]?.isNotBlank() == true
    }

    fun getMeaningCount(context: Context): Int {
        load(context)
        return meanings.size
    }

    fun getArabicAyahCount(context: Context): Int {
        load(context)
        return arabicAyahs.size
    }

    fun getMissingMeaningCount(context: Context): Int {
        load(context)
        return arabicAyahs.keys.count { meanings[it].isNullOrBlank() }
    }

    fun getMissingTafsirCount(context: Context): Int {
        load(context)
        return arabicAyahs.keys.count { tafsirs[it].isNullOrBlank() }
    }

    @Synchronized
    fun refreshTafsir(context: Context) {
        tafsirs.clear()
        try {
            Tafsiira.invalidate()
        } catch (_: Exception) {
        }
        loadTafsir(context)
        buildAyahs()
    }
}
