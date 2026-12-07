package com.halaalradio.app.quran

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

object QuranDownloadManager {

    private const val TAG = "QuranDownloadManager"
    private const val TOTAL_PAGES = 604
    private const val SUBDIR_NAME = "quran_pages"

    private const val CONCURRENT_DOWNLOADS = 6
    private const val PROGRESS_STEP = 1
    private const val BUFFER_SIZE = 64 * 1024
    private const val MAX_RETRIES = 3

    @Volatile
    var lastError: String? = null
        private set

    data class DownloadProgress(
        val currentPage: Int,
        val totalPages: Int,
        val downloadedCount: Int,
        val failedCount: Int,
        val downloadedBytes: Long = 0L
    )

    fun getPagesDirectory(context: Context): File {
        return File(context.filesDir, SUBDIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun getPageFile(context: Context, page: Int): File {
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        return File(getPagesDirectory(context), "$safePage.png")
    }

    private fun isValidImageFile(file: File): Boolean {
        if (!file.exists() || file.length() <= 100L) return false
        return try {
            val opts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            opts.outWidth > 0 && opts.outHeight > 0
        } catch (_: Exception) {
            false
        }
    }

    fun isPageDownloaded(context: Context, page: Int): Boolean {
        val file = getPageFile(context, page)
        return isValidImageFile(file)
    }

    fun getDownloadedCount(context: Context): Int {
        var count = 0
        for (p in 1..TOTAL_PAGES) {
            if (isPageDownloaded(context, p)) count++
        }
        return count
    }

    fun getDownloadedBytes(context: Context): Long {
        var total = 0L
        for (p in 1..TOTAL_PAGES) {
            val f = getPageFile(context, p)
            if (f.exists() && f.length() > 100L) {
                total += f.length()
            }
        }
        return total
    }

    fun isAllDownloaded(context: Context): Boolean {
        return getDownloadedCount(context) >= TOTAL_PAGES
    }

    fun deleteAllDownloaded(context: Context): Boolean {
        val dir = getPagesDirectory(context)
        return dir.deleteRecursively()
    }

    // --------------------------------------------------
    // TAFSIIRA DOWNLOAD & MANAGEMENT
    // --------------------------------------------------

    fun isTafsiiraDownloaded(context: Context): Boolean {
        return Tafsiira.isDownloaded(context)
    }

    fun deleteTafsiiraDownloaded(context: Context): Boolean {
        val deleted = Tafsiira.clearCache(context)
        QuranDataManager.refreshTafsir(context)
        return deleted
    }

    suspend fun downloadTafsiira(
        context: Context,
        forceOverwrite: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {

        val appContext = context.applicationContext
        val targetFile = Tafsiira.getLocalFile(appContext)

        if (!forceOverwrite &&
            targetFile.exists() &&
            targetFile.length() > 0L
        ) {
            Tafsiira.invalidate()

            withContext(Dispatchers.Main) {
                QuranDataManager.refreshTafsir(appContext)
            }

            return@withContext true
        }

        val success = Tafsiira.downloadBlocking(appContext)

        if (success) {
            withContext(Dispatchers.Main) {
                QuranDataManager.refreshTafsir(appContext)
            }
        }

        success
    }

    // --------------------------------------------------
    // QURAN PAGE DOWNLOAD (WITH RETRY & VALIDATION)
    // --------------------------------------------------

    suspend fun downloadPage(
        context: Context,
        page: Int,
        forceOverwrite: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {

        val appContext = context.applicationContext
        val safePage = page.coerceIn(1, TOTAL_PAGES)
        val targetFile = getPageFile(appContext, safePage)

        if (!forceOverwrite && isValidImageFile(targetFile)) {
            lastError = null
            return@withContext true
        } else if (targetFile.exists() && !isValidImageFile(targetFile)) {
            targetFile.delete()
        }

        val urlString = QuranDataManager.getPageImageUrl(safePage)
        if (urlString.isBlank()) {
            lastError = "URL duwwaadha (page $safePage)"
            Log.e(TAG, lastError!!)
            return@withContext false
        }

        val dir = getPagesDirectory(appContext)
        val tempFile = File(dir, "$safePage.png.tmp")

        for (attempt in 1..MAX_RETRIES) {
            if (tempFile.exists()) {
                tempFile.delete()
            }

            var connection: HttpURLConnection? = null
            try {
                val url = URL(urlString)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "Mozilla/5.0 HalaalRadioFM-Android")
                    setRequestProperty("Accept", "image/png,image/jpeg,image/*,*/*")
                    useCaches = false
                }

                connection.connect()

                val responseCode = connection.responseCode
                if (responseCode != HttpURLConnection.HTTP_OK) {
                    lastError = "HTTP $responseCode (attempt $attempt/$MAX_RETRIES): $urlString"
                    Log.w(TAG, lastError!!)
                    tempFile.delete()
                    if (attempt < MAX_RETRIES) {
                        delay(400L * attempt)
                        continue
                    }
                    return@withContext false
                }

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                        }
                        output.flush()
                    }
                }

                if (!isValidImageFile(tempFile)) {
                    lastError = "Faayilli buufame suuraa sirrii miti (page $safePage, attempt $attempt)"
                    Log.w(TAG, lastError!!)
                    tempFile.delete()
                    if (attempt < MAX_RETRIES) {
                        delay(400L * attempt)
                        continue
                    }
                    return@withContext false
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }

                val renamed = tempFile.renameTo(targetFile)
                if (!renamed) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                lastError = null
                return@withContext true

            } catch (e: Exception) {
                if (tempFile.exists()) {
                    tempFile.delete()
                }
                lastError = "${e.javaClass.simpleName}: ${e.message ?: "Error"} (page $safePage, attempt $attempt)"
                Log.w(TAG, lastError!!)
                if (attempt < MAX_RETRIES) {
                    delay(500L * attempt)
                }
            } finally {
                connection?.disconnect()
            }
        }

        false
    }

    // --------------------------------------------------
    // DOWNLOAD ALL PAGES (6 PARALLEL + AUTO RETRY + MB)
    // --------------------------------------------------

    suspend fun downloadAllPages(
        context: Context,
        startPage: Int = 1,
        endPage: Int = TOTAL_PAGES,
        onProgress: suspend (DownloadProgress) -> Unit = {}
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {

        val appContext = context.applicationContext

        val from = startPage.coerceIn(1, TOTAL_PAGES)
        val to = endPage.coerceIn(from, TOTAL_PAGES)
        val totalInRange = to - from + 1

        getPagesDirectory(appContext)

        val downloaded = AtomicInteger(0)
        val failed = AtomicInteger(0)
        val processed = AtomicInteger(0)
        val totalBytes = AtomicLong(getDownloadedBytes(appContext))

        val semaphore = Semaphore(CONCURRENT_DOWNLOADS)

        coroutineScope {
            val tasks = (from..to).map { page ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val success = downloadPage(
                            appContext,
                            page,
                            forceOverwrite = false
                        )

                        if (success) {
                            downloaded.incrementAndGet()
                            val f = getPageFile(appContext, page)
                            if (f.exists()) totalBytes.addAndGet(f.length())
                        } else {
                            failed.incrementAndGet()
                        }

                        val done = processed.incrementAndGet()

                        if (done % PROGRESS_STEP == 0 || done == totalInRange) {
                            val successCount = downloaded.get()
                            val failCount = failed.get()
                            val bytesNow = totalBytes.get()

                            withContext(Dispatchers.Main) {
                                onProgress(
                                    DownloadProgress(
                                        currentPage = page,
                                        totalPages = totalInRange,
                                        downloadedCount = successCount,
                                        failedCount = failCount,
                                        downloadedBytes = bytesNow
                                    )
                                )
                            }
                        }
                    }
                }
            }

            tasks.awaitAll()
        }

        downloaded.get() to failed.get()
    }
}
