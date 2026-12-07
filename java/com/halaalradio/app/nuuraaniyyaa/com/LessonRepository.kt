package com.halaal.nuuraaniyyah

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

class LessonRepository(private val context: Context) {

    companion object {
        private const val OWNER = "Halaalradio"
        private const val REPO = "noraina"
        private const val BRANCH = "main"
        private const val CONFIG = "default"
        private const val SPLIT = "train"

        const val DATASET_VIEWER_EMBED_URL =
            "https://huggingface.co/datasets/$OWNER/$REPO/embed/viewer/$CONFIG/$SPLIT"

        const val SPLITS_URL =
            "https://datasets-server.huggingface.co/splits?dataset=$OWNER%2F$REPO"

        const val PARQUET_URL =
            "https://huggingface.co/api/datasets/$OWNER/$REPO/parquet/$CONFIG/$SPLIT"

        const val ROWS_BASE_URL =
            "https://datasets-server.huggingface.co/rows?dataset=$OWNER%2F$REPO&config=$CONFIG&split=$SPLIT"

        private const val TREE_URL =
            "https://huggingface.co/api/datasets/$OWNER/$REPO/tree/$BRANCH?recursive=true"

        private const val RAW_BASE =
            "https://huggingface.co/datasets/$OWNER/$REPO/resolve/$BRANCH/"

        private const val CONNECT_TIMEOUT = 15000
        private const val READ_TIMEOUT = 25000

        // Tarree guutuu Boqonnaa 1 hanga 17 (1-0.mp3 1-0.png .. 17-35.mp3 17-35.png)
        private val FULL_PAIRS_BY_LESSON: Map<Int, List<Pair<String, String>>> = mapOf(
            1 to (0..30).map { "1-$it.mp3" to "1-$it.png" },
            2 to (0..114).map { "2-$it.mp3" to "2-$it.png" },
            3 to (0..15).map { "3-$it.mp3" to "3-$it.png" },
            4 to (0..57).map { "4-$it.mp3" to "4-$it.png" },
            5 to (0..46).map { "5-$it.mp3" to "5-$it.png" },
            6 to (0..37).map { "6-$it.mp3" to "6-$it.png" },
            7 to (0..34).map { "7-$it.mp3" to "7-$it.png" },
            8 to (0..99).map { "8-$it.mp3" to "8-$it.png" },
            9 to (0..102).map { "9-$it.mp3" to "9-$it.png" },
            10 to (0..48).map { "10-$it.mp3" to "10-$it.png" },
            11 to (0..139).map { "11-$it.mp3" to "11-$it.png" },
            12 to (0..22).map { "12-$it.mp3" to "12-$it.png" },
            13 to (0..55).map { "13-$it.mp3" to "13-$it.png" },
            14 to (0..23).map { "14-$it.mp3" to "14-$it.png" },
            15 to (0..11).map { "15-$it.mp3" to "15-$it.png" },
            16 to (0..11).map { "16-$it.mp3" to "16-$it.png" },
            17 to (0..35).map { "17-$it.mp3" to "17-$it.png" }
        )
    }

    private val cacheDir: File =
        File(context.cacheDir, "nuuraaniyyaa_cache").apply {
            mkdirs()
        }

    private val treeCacheFile =
        File(cacheDir, "remote_file_tree.json")

    private val fileTreeLock = Any()

    @Volatile
    private var cachedTree: List<String>? = null

    private val downloadLocks = ConcurrentHashMap<String, Any>()

    // =========================================================
    // FOLDER NAMES
    // =========================================================

    private fun lessonFolder(lesson: Int): String = "boqonnaa ${lesson}ffaa"

    fun imageFolder(lesson: Int): String = "${lessonFolder(lesson)} png"

    fun audioFolder(lesson: Int): String = "${lessonFolder(lesson)} sagalee"

    fun getPairedFiles(lesson: Int): List<Pair<String, String>> =
        FULL_PAIRS_BY_LESSON[lesson] ?: emptyList()

    // =========================================================
    // DATASET SERVER ENDPOINTS (SPLITS, PARQUET, ROWS)
    // =========================================================

    fun buildRowsUrl(offset: Int = 0, length: Int = 100): String {
        val safeOffset = offset.coerceAtLeast(0)
        val safeLength = length.coerceIn(1, 100)
        return "$ROWS_BASE_URL&offset=$safeOffset&length=$safeLength"
    }

    fun fetchSplitsJson(): String? = fetchJsonText(SPLITS_URL)

    fun fetchParquetJson(): String? = fetchJsonText(PARQUET_URL)

    fun fetchRows(offset: Int = 0, length: Int = 100): List<JSONObject> {
        val rawJson = fetchJsonText(buildRowsUrl(offset, length)) ?: return emptyList()
        return try {
            val root = JSONObject(rawJson)
            val rowsArray = root.optJSONArray("rows") ?: return emptyList()
            val result = ArrayList<JSONObject>(rowsArray.length())
            for (i in 0 until rowsArray.length()) {
                val wrapper = rowsArray.optJSONObject(i) ?: continue
                val rowObj = wrapper.optJSONObject("row") ?: wrapper
                result.add(rowObj)
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchJsonText(urlString: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT
                readTimeout = READ_TIMEOUT
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Nuuraaniyyaa-Android")
            }
            if (connection.responseCode !in 200..299) {
                null
            } else {
                connection.inputStream.bufferedReader().use { it.readText() }
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } catch (_: Exception) {
            null
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Exception) {
            }
        }
    }

    // =========================================================
    // FILE TREE
    // =========================================================

    fun getRemoteFileTree(): List<String> {
        cachedTree?.let { return it }

        synchronized(fileTreeLock) {
            cachedTree?.let { return it }

            val local = getCachedFileTree()
            if (local.isNotEmpty()) {
                cachedTree = local
                return local
            }

            return refreshRemoteFileTree()
        }
    }

    fun getCachedFileTree(): List<String> {
        if (!treeCacheFile.exists()) return emptyList()

        return try {
            val array = JSONArray(treeCacheFile.readText())
            ArrayList<String>(array.length()).apply {
                for (i in 0 until array.length()) {
                    add(array.getString(i))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun refreshRemoteFileTree(): List<String> {
        synchronized(fileTreeLock) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(TREE_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT
                    readTimeout = READ_TIMEOUT
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Nuuraaniyyaa-Android")
                }

                if (connection.responseCode !in 200..299) {
                    return cachedTree ?: getCachedFileTree()
                }

                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val array = JSONArray(text)
                val paths = ArrayList<String>(array.length())

                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val path = item.optString("path", "")
                    if (path.isNotBlank()) {
                        paths.add(path)
                    }
                }

                val uniquePaths = paths.distinct()
                saveTree(uniquePaths)
                cachedTree = uniquePaths
                return uniquePaths
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return cachedTree ?: getCachedFileTree()
            } catch (_: Exception) {
                return cachedTree ?: getCachedFileTree()
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun saveTree(paths: List<String>) {
        try {
            val array = JSONArray()
            paths.forEach { array.put(it) }
            treeCacheFile.writeText(array.toString())
        } catch (_: Exception) {
        }
    }

    // =========================================================
    // LESSON MATCHING & FILE LISTS
    // =========================================================

    private fun belongsToFolder(path: String, targetFolder: String, lesson: Int): Boolean {
        val normalized = path.replace('\\', '/').trim('/')
        val parent = normalized.substringBeforeLast('/', "")
        val name = normalized.substringAfterLast('/')

        if (
            parent.equals(targetFolder, ignoreCase = true) ||
            normalized.startsWith("$targetFolder/", ignoreCase = true)
        ) {
            return true
        }

        if (parent.isEmpty() && name.startsWith("$lesson-")) return true

        return false
    }

    fun getImageFiles(
        lesson: Int,
        forceRefresh: Boolean = false
    ): List<String> {
        val tree = if (forceRefresh) refreshRemoteFileTree() else getRemoteFileTree()
        val imgFolder = imageFolder(lesson)

        val remoteImages = tree.filter { path ->
            belongsToFolder(path, imgFolder, lesson) && isImageFile(path)
        }.sortedWith(
            compareBy<String> { fileSortNumber(it) }.thenBy { it.lowercase() }
        )

        if (remoteImages.isNotEmpty()) {
            return remoteImages
        }

        return FULL_PAIRS_BY_LESSON[lesson]?.map { "$imgFolder/${it.second}" } ?: emptyList()
    }

    fun getAudioFiles(
        lesson: Int,
        forceRefresh: Boolean = false
    ): List<String> {
        val tree = if (forceRefresh) refreshRemoteFileTree() else getRemoteFileTree()
        val audFolder = audioFolder(lesson)

        val remoteAudios = tree.filter { path ->
            belongsToFolder(path, audFolder, lesson) && isAudioFile(path)
        }.sortedWith(
            compareBy<String> { fileSortNumber(it) }.thenBy { it.lowercase() }
        )

        if (remoteAudios.isNotEmpty()) {
            return remoteAudios
        }

        return FULL_PAIRS_BY_LESSON[lesson]?.map { "$audFolder/${it.first}" } ?: emptyList()
    }

    fun refreshImageList(lesson: Int): List<String> = getImageFiles(lesson, true)

    private fun isImageFile(path: String): Boolean {
        val name = path.substringAfterLast('/').lowercase()
        return name.endsWith(".png") ||
                name.endsWith(".jpg") ||
                name.endsWith(".jpeg") ||
                name.endsWith(".webp")
    }

    private fun isAudioFile(path: String): Boolean {
        val name = path.substringAfterLast('/').lowercase()
        return name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".m4a")
    }

    private fun fileSortNumber(path: String): Int {
        val name = path.substringAfterLast('/')
        val stem = name.substringBeforeLast('.')
        val afterDash = stem.substringAfterLast('-', stem).toIntOrNull()
        if (afterDash != null) return afterDash

        val match = Regex("""\d+""").find(name)
        return match?.value?.toIntOrNull() ?: Int.MAX_VALUE
    }

    // =========================================================
    // PATHS & URLS
    // =========================================================

    fun imagePath(lesson: Int, fileName: String): String {
        if (fileName.contains('/')) return fileName
        val tree = getRemoteFileTree()
        if (tree.contains(fileName)) return fileName
        val folderMatch = "${imageFolder(lesson)}/$fileName"
        if (tree.any { it.equals(folderMatch, ignoreCase = true) }) return folderMatch
        return folderMatch
    }

    fun audioPath(lesson: Int, imageFile: String): String {
        val stem = imageFile.substringAfterLast('/').substringBeforeLast('.')
        val mp3Name = "$stem.mp3"
        val tree = getRemoteFileTree()
        if (tree.contains(mp3Name)) return mp3Name
        val folderMatch = "${audioFolder(lesson)}/$mp3Name"
        if (tree.any { it.equals(folderMatch, ignoreCase = true) }) return folderMatch
        return folderMatch
    }

    fun buildRawUrl(path: String): String = buildHuggingFaceUrl(path)

    fun buildHuggingFaceUrl(path: String): String {
        val cleaned = path.trim().trimStart('/')
        val encodedPath = cleaned.split('/').joinToString("/") { encodeSegment(it) }
        return RAW_BASE + encodedPath
    }

    private fun encodeSegment(segment: String): String {
        return URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }

    // =========================================================
    // CACHE & DOWNLOAD
    // =========================================================

    fun getCachedFile(path: String): File? {
        val file = cacheFile(path)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun isFileCached(path: String): Boolean {
        val file = cacheFile(path)
        return file.exists() && file.length() > 0L
    }

    fun getCachedFileSize(path: String): Long {
        val file = cacheFile(path)
        return if (file.exists()) file.length() else 0L
    }

    private fun cacheFile(path: String): File {
        val cleaned = path.trim().trimStart('/')
        val safeName = cleaned.replace('/', '_')
        return File(cacheDir, safeName)
    }

    fun getCachedOrDownloadFile(
        path: String,
        forceRefresh: Boolean = false
    ): File? {
        val cleaned = path.trim().trimStart('/')
        if (cleaned.isEmpty()) return null

        val target = cacheFile(cleaned)
        val lock = downloadLocks.getOrPut(cleaned) { Any() }

        synchronized(lock) {
            if (!forceRefresh && target.exists() && target.length() > 0L) {
                return target
            }

            var connection: HttpURLConnection? = null
            val tempFile = File(target.parentFile, "${target.name}.download")

            try {
                connection = (URL(buildHuggingFaceUrl(cleaned)).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT
                    readTimeout = READ_TIMEOUT
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Nuuraaniyyaa-Android")
                }

                if (connection.responseCode !in 200..299) {
                    try {
                        tempFile.delete()
                    } catch (_: Exception) {
                    }
                    return if (target.exists() && target.length() > 0L) target else null
                }

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            if (Thread.currentThread().isInterrupted) {
                                throw InterruptedException()
                            }
                            val count = input.read(buffer)
                            if (count == -1) break
                            output.write(buffer, 0, count)
                        }
                        output.flush()
                    }
                }

                if (!tempFile.exists() || tempFile.length() <= 0L) {
                    tempFile.delete()
                    return null
                }

                if (target.exists()) {
                    target.delete()
                }

                if (!tempFile.renameTo(target)) {
                    tempFile.copyTo(target, overwrite = true)
                    tempFile.delete()
                }

                return if (target.exists() && target.length() > 0L) target else null
            } catch (_: InterruptedException) {
                tempFile.delete()
                Thread.currentThread().interrupt()
                return null
            } catch (_: Exception) {
                tempFile.delete()
                return if (target.exists() && target.length() > 0L) target else null
            } finally {
                try {
                    connection?.disconnect()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun refreshFile(path: String): File? = getCachedOrDownloadFile(path, forceRefresh = true)

    fun decodeImage(
        path: String,
        maxSize: Int = 1600,
        forceRefresh: Boolean = false
    ): Bitmap? {
        val file = getCachedOrDownloadFile(path, forceRefresh) ?: return null
        if (!file.exists() || file.length() <= 0L) return null

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)

            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return null

            var sampleSize = 1
            while (width / sampleSize > maxSize || height / sampleSize > maxSize) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        } catch (_: Exception) {
            null
        }
    }

    fun clearLessonCache(lesson: Int) {
        val prefixes = listOf(
            "${lessonFolder(lesson).replace('/', '_')}_",
            "${imageFolder(lesson).replace('/', '_')}_",
            "${audioFolder(lesson).replace('/', '_')}_"
        )
        try {
            cacheDir.listFiles()?.forEach { file ->
                if (file != treeCacheFile && prefixes.any { file.name.startsWith(it) }) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun clearAllCache() {
        try {
            cacheDir.listFiles()?.forEach { file ->
                if (file != treeCacheFile) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }
}
