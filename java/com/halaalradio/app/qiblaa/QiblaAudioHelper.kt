package com.halaalradio.app.qiblaa

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import kotlin.math.abs

class QiblaAudioHelper(private val context: Context) {

    private var player: MediaPlayer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastAlignedState: Boolean? = null
    private var lastWrongAlertAt = 0L

    private val correctAssetPath = "qibla/qiblaa_sagalee/sagalee_sirrii.wav"
    private val wrongAssetPath = "qibla/qiblaa_sagalee/sagalee_dogongoraa.wav"

    fun onAlignmentChanged(relativeAngleDeg: Float, aligned: Boolean) {
        if (aligned) {
            if (lastAlignedState != true) {
                lastAlignedState = true
                playAsset(correctAssetPath)
            }
        } else {
            val wasAligned = lastAlignedState == true
            lastAlignedState = false
            val now = System.currentTimeMillis()
            val deviatedFar = abs(relativeAngleDeg) > 12f
            if (wasAligned || (deviatedFar && now - lastWrongAlertAt > 2500L)) {
                lastWrongAlertAt = now
                playAsset(wrongAssetPath)
            }
        }
    }

    fun resetState() {
        lastAlignedState = null
    }

    private fun playAsset(assetPath: String) {
        mainHandler.post {
            try {
                releasePlayer()
                val afd = context.assets.openFd(assetPath)
                player = MediaPlayer().apply {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    setOnCompletionListener { releasePlayer() }
                    setOnErrorListener { _, _, _ ->
                        releasePlayer()
                        true
                    }
                    prepare()
                    start()
                }
            } catch (_: Exception) {
                releasePlayer()
            }
        }
    }

    private fun releasePlayer() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        releasePlayer()
        lastAlignedState = null
    }
}
