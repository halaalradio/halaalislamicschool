package com.halaal.nuuraaniyyah

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

data class DownloadProgress(
    val currentLesson: Int,
    val totalLessons: Int,
    val completedFiles: Int,
    val totalFiles: Int,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val percent: Int,
    val summaryText: String
)

object DownloadManager {

    private const val WORKER_COUNT = 5
    private const val UI_THROTTLE_MS = 250L

    private var workerPool: ExecutorService =
        Executors.newFixedThreadPool(WORKER_COUNT)

    private var controllerPool: ExecutorService =
        Executors.newSingleThreadExecutor()

    private val mainHandler =
        Handler(Looper.getMainLooper())

    private val isCancelled = AtomicBoolean(false)

    private fun ensureWorkerPool(): ExecutorService {
        if (workerPool.isShutdown || workerPool.isTerminated) {
            workerPool = Executors.newFixedThreadPool(WORKER_COUNT)
        }
        return workerPool
    }

    private fun ensureControllerPool(): ExecutorService {
        if (controllerPool.isShutdown || controllerPool.isTerminated) {
            controllerPool = Executors.newSingleThreadExecutor()
        }
        return controllerPool
    }

    // ---------------------------------------------------------
    // MAIN THREAD
    // ---------------------------------------------------------

    private fun postToMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    // ---------------------------------------------------------
    // FORMAT MB
    // ---------------------------------------------------------

    fun formatMb(bytes: Long): String {
        val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    // ---------------------------------------------------------
    // FILE DOWNLOAD
    // ---------------------------------------------------------

    private fun downloadFile(
        repository: LessonRepository,
        relativePath: String,
        forceRefresh: Boolean = false
    ): File? {
        if (isCancelled.get()) return null

        return try {
            val file = repository.getCachedOrDownloadFile(relativePath, forceRefresh) ?: return null
            if (file.exists() && file.isFile && file.length() > 0L) {
                file
            } else {
                null
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // ---------------------------------------------------------
    // LESSON TARGETS
    // ---------------------------------------------------------

    private fun collectLessonTargets(
        repository: LessonRepository,
        lesson: Int
    ): List<String> {
        val targets = mutableListOf<String>()

        // Header cover (e.g. "3-0.png") if present in repo
        val coverPng = repository.imagePath(lesson, "$lesson-0.png")
        val coverJpg = repository.imagePath(lesson, "$lesson-0.jpg")
        val tree = try {
            repository.getRemoteFileTree()
        } catch (_: Exception) {
            emptyList()
        }
        if (tree.any { it.equals(coverPng, ignoreCase = true) }) {
            targets.add(coverPng)
        } else if (tree.any { it.equals(coverJpg, ignoreCase = true) }) {
            targets.add(coverJpg)
        }

        val images = try {
            repository.getImageFiles(lesson)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }

        for (image in images) {
            targets.add(repository.imagePath(lesson, image))
        }

        val audios = try {
            repository.getAudioFiles(lesson)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }

        targets.addAll(audios)
        return targets.distinct()
    }

    // ---------------------------------------------------------
    // DOWNLOAD ONE LESSON OFFLINE
    // ---------------------------------------------------------

    fun downloadLessonOffline(
        context: Context,
        repository: LessonRepository,
        lesson: Int,
        forceRefresh: Boolean = false,
        onProgress: ((DownloadProgress) -> Unit)? = null,
        onComplete: (
            (downloadedCount: Int,
             totalCount: Int,
             failedCount: Int) -> Unit
        )? = null
    ) {
        val safeLesson = lesson.coerceIn(1, 17)
        isCancelled.set(false)

        ensureControllerPool().execute {
            val targets = try {
                collectLessonTargets(repository, safeLesson)
            } catch (e: Exception) {
                e.printStackTrace()
                emptyList()
            }

            val totalFiles = targets.size
            if (totalFiles == 0) {
                postToMain {
                    onComplete?.invoke(0, 0, 0)
                }
                return@execute
            }

            val completedFiles = AtomicInteger(0)
            val successCount = AtomicInteger(0)
            val failedCount = AtomicInteger(0)
            val downloadedBytes = AtomicLong(0L)
            val lastUiTick = AtomicLong(0L)

            fun emitProgress(force: Boolean = false) {
                val now = SystemClock.elapsedRealtime()
                val prev = lastUiTick.get()

                if (!force && now - prev < UI_THROTTLE_MS) {
                    return
                }
                if (!force && !lastUiTick.compareAndSet(prev, now)) {
                    return
                }

                val done = completedFiles.get()
                val bytes = downloadedBytes.get()
                val pct = (done * 100.0 / totalFiles).toInt().coerceIn(0, 100)
                val summary = "Boqonnaa $safeLesson • $pct% • $done/$totalFiles • ${formatMb(bytes)}"

                postToMain {
                    onProgress?.invoke(
                        DownloadProgress(
                            currentLesson = safeLesson,
                            totalLessons = 17,
                            completedFiles = done,
                            totalFiles = totalFiles,
                            downloadedBytes = bytes,
                            totalBytes = bytes,
                            percent = pct,
                            summaryText = summary
                        )
                    )
                }
            }

            val tasks = targets.map { path ->
                Callable {
                    if (isCancelled.get()) {
                        failedCount.incrementAndGet()
                        completedFiles.incrementAndGet()
                        return@Callable
                    }

                    try {
                        val file = downloadFile(repository, path, forceRefresh)
                        if (file != null && file.exists() && file.isFile && file.length() > 0L) {
                            successCount.incrementAndGet()
                            downloadedBytes.addAndGet(file.length())
                        } else {
                            failedCount.incrementAndGet()
                        }
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        failedCount.incrementAndGet()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        failedCount.incrementAndGet()
                    }

                    completedFiles.incrementAndGet()
                    emitProgress()
                }
            }

            try {
                ensureWorkerPool().invokeAll(tasks).forEach { future ->
                    try {
                        future.get()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            emitProgress(force = true)

            postToMain {
                onComplete?.invoke(
                    successCount.get(),
                    totalFiles,
                    failedCount.get()
                )
            }
        }
    }

    // ---------------------------------------------------------
    // DOWNLOAD ALL LESSONS 1 - 17 AT ONCE (SEQUENTIAL LESSONS)
    // ---------------------------------------------------------

    fun downloadAllLessonsOffline(
        context: Context,
        repository: LessonRepository,
        forceRefresh: Boolean = false,
        onProgress: ((DownloadProgress) -> Unit)? = null,
        onAllComplete: (
            (completedLessons: Int,
             totalMbText: String) -> Unit
        )? = null
    ) {
        isCancelled.set(false)

        ensureControllerPool().execute {
            val lessonTargetsMap = LinkedHashMap<Int, List<String>>()
            var grandTotalFiles = 0

            for (lesson in 1..17) {
                if (isCancelled.get()) break
                val targets = try {
                    collectLessonTargets(repository, lesson)
                } catch (e: Exception) {
                    e.printStackTrace()
                    emptyList()
                }
                lessonTargetsMap[lesson] = targets
                grandTotalFiles += targets.size
            }

            val totalFilesSafe = grandTotalFiles.coerceAtLeast(1)
            val completedFiles = AtomicInteger(0)
            val downloadedBytes = AtomicLong(0L)
            val completedLessonsCount = AtomicInteger(0)
            val lastUiTick = AtomicLong(0L)

            fun emitProgress(activeLesson: Int, force: Boolean = false) {
                val now = SystemClock.elapsedRealtime()
                val prev = lastUiTick.get()

                if (!force && now - prev < UI_THROTTLE_MS) {
                    return
                }
                if (!force && !lastUiTick.compareAndSet(prev, now)) {
                    return
                }

                val done = completedFiles.get().coerceAtMost(totalFilesSafe)
                val bytes = downloadedBytes.get()
                val pct = (done * 100.0 / totalFilesSafe).toInt().coerceIn(0, 100)
                val summary = "Boqonnaa $activeLesson/17 • $pct% • $done/$grandTotalFiles • ${formatMb(bytes)}"

                postToMain {
                    onProgress?.invoke(
                        DownloadProgress(
                            currentLesson = activeLesson.coerceIn(1, 17),
                            totalLessons = 17,
                            completedFiles = done,
                            totalFiles = grandTotalFiles,
                            downloadedBytes = bytes,
                            totalBytes = bytes,
                            percent = pct,
                            summaryText = summary
                        )
                    )
                }
            }

            for ((lesson, targets) in lessonTargetsMap) {
                if (isCancelled.get()) break
                if (targets.isEmpty()) {
                    completedLessonsCount.incrementAndGet()
                    emitProgress(lesson, force = true)
                    continue
                }

                emitProgress(lesson, force = true)

                val tasks = targets.map { path ->
                    Callable {
                        if (isCancelled.get()) {
                            completedFiles.incrementAndGet()
                            return@Callable
                        }

                        try {
                            val file = downloadFile(repository, path, forceRefresh)
                            if (file != null && file.exists() && file.isFile && file.length() > 0L) {
                                downloadedBytes.addAndGet(file.length())
                            }
                        } catch (_: InterruptedException) {
                            Thread.currentThread().interrupt()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        completedFiles.incrementAndGet()
                        emitProgress(lesson)
                    }
                }

                try {
                    ensureWorkerPool().invokeAll(tasks).forEach { future ->
                        try {
                            future.get()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                if (!isCancelled.get()) {
                    completedLessonsCount.incrementAndGet()
                }
                emitProgress(lesson, force = true)
            }

            val finalLessons = completedLessonsCount.get()
            val totalText = formatMb(downloadedBytes.get())

            postToMain {
                onAllComplete?.invoke(finalLessons, totalText)
            }
        }
    }

    // ---------------------------------------------------------
    // CHECK LESSON OFFLINE
    // ---------------------------------------------------------

    fun isLessonCached(
        repository: LessonRepository,
        lesson: Int
    ): Boolean {
        val safeLesson = lesson.coerceIn(1, 17)

        val images = try {
            repository.getImageFiles(safeLesson)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }

        if (images.isEmpty()) {
            return false
        }

        val allImagesCached = images.all { img ->
            val path = repository.imagePath(safeLesson, img)
            repository.isFileCached(path)
        }

        if (!allImagesCached) {
            return false
        }

        val audios = try {
            repository.getAudioFiles(safeLesson)
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }

        return audios.all { audioPath ->
            repository.isFileCached(audioPath)
        }
    }

    // ---------------------------------------------------------
    // CANCEL / SHUTDOWN
    // ---------------------------------------------------------

    fun cancelDownload() {
        isCancelled.set(true)
    }

    fun shutdown() {
        isCancelled.set(true)
        workerPool.shutdownNow()
        controllerPool.shutdownNow()
    }
}
