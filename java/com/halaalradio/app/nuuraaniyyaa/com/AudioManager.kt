package com.halaal.nuuraaniyyah

import android.app.Activity
import android.content.Context
import android.media.MediaPlayer
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class NuuraaniAudioManager(
    private val context: Context,
    private val repository: LessonRepository
) {

    private var player: MediaPlayer? = null

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val requestId = AtomicInteger(0)

    @Volatile
    var currentAudio: String = ""
        private set

    private fun postToMain(action: () -> Unit) {

        val act = context as? Activity

        if (act != null) {

            act.runOnUiThread {

                if (!act.isFinishing && !act.isDestroyed) {
                    action()
                }
            }

        } else {
            action()
        }
    }

    // ==========================================
    // IMAGE AUDIO
    // ==========================================

    fun playForImage(
        lesson: Int,
        imageFile: String,
        status: TextView
    ) {

        val audioPath = repository.audioPath(lesson, imageFile)

        val stem = imageFile.substringBeforeLast('.', imageFile)
        val pairLabel = "$stem.mp3 $imageFile"

        playAudioInternal(
            audioPath,
            status,
            pairLabel,
            false
        )
    }

    // ==========================================
    // PLAY AUDIO
    // ==========================================

    fun playAudio(
        path: String,
        status: TextView
    ) {

        playAudioInternal(
            path,
            status,
            path.substringAfterLast('/')
                .substringBeforeLast('.', path.substringAfterLast('/')),
            false
        )
    }

    // ==========================================
    // REFRESH AUDIO
    // ==========================================

    fun refreshAudio(
        path: String,
        status: TextView
    ) {

        playAudioInternal(
            path,
            status,
            path.substringAfterLast('/')
                .substringBeforeLast('.', path.substringAfterLast('/')),
            true
        )
    }

    // ==========================================
    // AUDIO PLAYBACK INTERNAL
    // ==========================================

    private fun playAudioInternal(
        path: String,
        status: TextView,
        displayName: String,
        forceRefresh: Boolean
    ) {

        // Request duraa cancel godhi
        val myRequest = requestId.incrementAndGet()

        stopPlayerOnly()

        currentAudio = path

        postToMain {

            if (myRequest != requestId.get()) return@postToMain

            status.text = if (forceRefresh) {
                "Sagalee haaromsamaa jira: $displayName..."
            } else {
                "Sagalee buufamaa jira: $displayName..."
            }
        }

        try {

            ioExecutor.execute {

                if (myRequest != requestId.get()) {
                    return@execute
                }

                try {

                    val audioFile = repository.getCachedOrDownloadFile(
                        path,
                        forceRefresh
                    )

                    if (myRequest != requestId.get()) {
                        return@execute
                    }

                    postToMain {

                        if (myRequest != requestId.get()) {
                            return@postToMain
                        }

                        if (
                            audioFile == null ||
                            !audioFile.exists() ||
                            audioFile.length() <= 0L
                        ) {

                            status.text = "Sagaleen $displayName hin argamne"

                            Toast.makeText(
                                context,
                                "Sagalee buufachuun hin danda'amne",
                                Toast.LENGTH_SHORT
                            ).show()

                            return@postToMain
                        }

                        preparePlayer(
                            audioFile.absolutePath,
                            status,
                            displayName,
                            myRequest
                        )
                    }

                } catch (_: InterruptedException) {

                    Thread.currentThread().interrupt()

                } catch (_: Exception) {

                    if (myRequest == requestId.get()) {

                        postToMain {

                            if (myRequest != requestId.get()) {
                                return@postToMain
                            }

                            status.text =
                                "Sagalee buufachuun hin danda'amne"

                            Toast.makeText(
                                context,
                                "Network ykn faayila sagalee irratti rakkoo uumame",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

        } catch (_: Exception) {

            postToMain {

                status.text = "Sagalee taphachiisuun hin danda'amne"
            }
        }
    }

    // ==========================================
    // MEDIA PLAYER
    // ==========================================

    private fun preparePlayer(
        filePath: String,
        status: TextView,
        displayName: String,
        myRequest: Int
    ) {

        if (myRequest != requestId.get()) {
            return
        }

        stopPlayerOnly()

        try {

            val newPlayer = MediaPlayer()

            player = newPlayer

            newPlayer.setOnPreparedListener { prepared ->

                if (myRequest != requestId.get()) {

                    try {
                        prepared.release()
                    } catch (_: Exception) {
                    }

                    return@setOnPreparedListener
                }

                try {

                    prepared.start()

                    status.text =
                        "Amma dubbachaa jira: $displayName"

                } catch (_: Exception) {

                    stopPlayerOnly()

                    status.text =
                        "Sagalee taphachiisuun hin danda'amne"
                }
            }

            newPlayer.setOnCompletionListener { completed ->

                try {
                    completed.release()
                } catch (_: Exception) {
                }

                if (player === completed) {

                    player = null

                    if (myRequest == requestId.get()) {

                        status.text =
                            "Sagaleen xumurame: $displayName"
                    }
                }
            }

            newPlayer.setOnErrorListener { failed, _, _ ->

                try {
                    failed.release()
                } catch (_: Exception) {
                }

                if (player === failed) {
                    player = null
                }

                if (myRequest == requestId.get()) {

                    status.text =
                        "Sagalee banuun hin danda'amne"
                }

                true
            }

            newPlayer.setDataSource(filePath)

            newPlayer.prepareAsync()

        } catch (_: Exception) {

            stopPlayerOnly()

            status.text =
                "Sagalee banuun hin danda'amne"

            Toast.makeText(
                context,
                "Sagalee dubbachiisuun hin danda'amne",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // ==========================================
    // REPLAY
    // ==========================================

    fun replay(status: TextView) {

        val path = currentAudio

        if (path.isNotEmpty()) {

            playAudio(path, status)

        } else {

            status.text =
                "Sagaleen filatame hin jiru"
        }
    }

    // ==========================================
    // STOP PLAYER
    // ==========================================

    private fun stopPlayerOnly() {

        val oldPlayer = player

        player = null

        try {
            oldPlayer?.stop()
        } catch (_: Exception) {
        }

        try {
            oldPlayer?.release()
        } catch (_: Exception) {
        }
    }

    // ==========================================
    // STOP AUDIO
    // ==========================================

    fun stopAudio() {

        requestId.incrementAndGet()

        stopPlayerOnly()

        currentAudio = ""
    }

    // ==========================================
    // RELEASE
    // ==========================================

    fun release() {

        stopAudio()

        try {
            ioExecutor.shutdownNow()
        } catch (_: Exception) {
        }
    }
}