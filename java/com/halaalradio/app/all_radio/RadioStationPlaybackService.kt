package com.halaalradio.app.all_radio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.util.Log

class RadioStationPlaybackService : Service() {

    companion object {
        private const val TAG = "RadioPlaybackService"

        const val ACTION_PLAY = "com.halaalradio.app.all_radio.PLAY"
        const val ACTION_PAUSE = "com.halaalradio.app.all_radio.PAUSE"
        const val ACTION_STOP = "com.halaalradio.app.all_radio.STOP"

        const val EXTRA_URL = "station_url"
        const val EXTRA_NAME = "station_name"

        private const val CHANNEL_ID = "all_stations_playback"
        private const val NOTIFICATION_ID = 7801
    }

    private var player: MediaPlayer? = null
    private var stationName = "Halaal Radio FM"
    private var stationUrl = ""
    private var paused = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        when (intent?.action) {
            ACTION_PAUSE -> {
                togglePlayback()
                return START_STICKY
            }

            ACTION_STOP -> {
                stopPlayback()
                return START_NOT_STICKY
            }
        }

        // Extra lamaanuu ni deeggara: "station_url" fi "STREAM_URL"
        val incomingUrl = (
            intent?.getStringExtra(EXTRA_URL)
                ?: intent?.getStringExtra("STREAM_URL")
                ?: ""
            ).trim()

        val incomingName = (
            intent?.getStringExtra(EXTRA_NAME)
                ?: intent?.getStringExtra("STATION_NAME")
                ?: ""
            ).trim()

        if (incomingUrl.isNotBlank()) {
            stationUrl = incomingUrl
            if (incomingName.isNotBlank()) {
                stationName = incomingName
            }
            paused = false
            Log.d(TAG, "Starting playback: $stationName -> $stationUrl")
            startPlayback(stationUrl)
        } else if (stationUrl.isNotBlank() && player == null) {
            startPlayback(stationUrl)
        } else {
            Log.w(TAG, "No valid stream URL provided")
            startForeground(NOTIFICATION_ID, createNotification("Liinkii hin qabu", true))
        }

        return START_STICKY
    }

    private fun startPlayback(url: String) {
        stopPlayerOnly()

        startForeground(
            NOTIFICATION_ID,
            createNotification("Walqabsiisaa jira...", false)
        )

        try {
            val headers = mapOf(
                "User-Agent" to "HalaalRadioFM-Android/1.0"
            )

            val newPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )

                setOnPreparedListener { mp ->
                    try {
                        mp.start()
                        paused = false
                        Log.d(TAG, "Playback started: $stationName")
                        updateNotification("LIVE", false)
                    } catch (e: Exception) {
                        Log.e(TAG, "Error starting MediaPlayer", e)
                        stopPlayback()
                    }
                }

                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error: what=$what, extra=$extra, url=$url")
                    updateNotification("Tamsaasa banuu hin dandeenye ($what)", true)
                    stopPlayerOnly()
                    true
                }

                setDataSource(applicationContext, android.net.Uri.parse(url), headers)
                prepareAsync()
            }

            player = newPlayer
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MediaPlayer for url=$url", e)
            stopPlayerOnly()
            updateNotification("Walqunnamtiin kufeera", true)
        }
    }

    private fun togglePlayback() {
        val mp = player
        if (mp == null) {
            if (stationUrl.isNotBlank()) {
                startPlayback(stationUrl)
            } else {
                updateNotification("Hin taphatu", true)
            }
            return
        }

        try {
            if (mp.isPlaying) {
                mp.pause()
                paused = true
                updateNotification("Dhaabbateera", true)
            } else {
                mp.start()
                paused = false
                updateNotification("LIVE", false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Toggle playback error", e)
            updateNotification("Dogoggora taphachuu", true)
        }
    }

    private fun stopPlayerOnly() {
        val old = player
        player = null

        try {
            if (old?.isPlaying == true) {
                old.stop()
            }
        } catch (_: Exception) {
        }

        try {
            old?.reset()
            old?.release()
        } catch (_: Exception) {
        }
    }

    private fun stopPlayback() {
        stopPlayerOnly()
        paused = false
        stationUrl = ""

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) {
        }

        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Radio Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background radio playback"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(
        status: String,
        isPaused: Boolean
    ): Notification {
        val pauseIntent = Intent(this, RadioStationPlaybackService::class.java).apply {
            action = ACTION_PAUSE
        }

        val stopIntent = Intent(this, RadioStationPlaybackService::class.java).apply {
            action = ACTION_STOP
        }

        val pausePending = PendingIntent.getService(
            this,
            7802,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPending = PendingIntent.getService(
            this,
            7803,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setContentTitle(stationName)
            .setContentText("Halaal Radio FM • $status")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(!isPaused)
            .setOnlyAlertOnce(true)
            .addAction(
                if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (isPaused) "Play" else "Pause",
                pausePending
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stopPending
            )

        return builder.build()
    }

    private fun updateNotification(
        status: String,
        isPaused: Boolean
    ) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, createNotification(status, isPaused))
    }

    override fun onDestroy() {
        stopPlayerOnly()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
