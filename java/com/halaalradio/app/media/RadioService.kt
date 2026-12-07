package com.halaalradio.app.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.halaalradio.app.screens.MainActivity

class RadioService : Service() {

    private var player: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private var retryCount = 0
    private var isStopping = false
    private var isPrepared = false
    private var isPausedForFocus = false

    private val handler = Handler(Looper.getMainLooper())

    private val retryRunnable = Runnable {
        if (!isStopping) {
            startRadio()
        }
    }

    companion object {
        const val ACTION_STOP = "com.halaalradio.app.ACTION_STOP"
        const val ACTION_PLAY = "com.halaalradio.app.ACTION_PLAY"
        const val ACTION_STATE_CHANGED = "com.halaalradio.app.ACTION_STATE_CHANGED"

        const val EXTRA_IS_PLAYING = "extra_is_playing"
        const val EXTRA_STATUS = "extra_status"

        const val CHANNEL_ID = "halaal_radio_live"
        const val NOTIFICATION_ID = 4902

        const val RADIO_URL = "https://stream.zeno.fm/rqx24qj7offvv"

        private const val MAX_RETRY = 3
        private const val RETRY_DELAY = 5000L
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        createNotificationChannel()
    }

    private fun promoteToForeground(isPlaying: Boolean) {
        val notification = createNotification(isPlaying)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Halaal Radio FM",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Halaal Radio FM Live Stream"
                setShowBadge(false)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(isPlaying: Boolean): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actionIntent = Intent(this, RadioService::class.java).apply {
            action = if (isPlaying) ACTION_STOP else ACTION_PLAY
        }

        val actionPendingIntent = PendingIntent.getService(
            this,
            101,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val actionIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val actionTitle = if (isPlaying) "DHAABI" else "TAPHACHIISI"
        val statusText = if (isPlaying) "🔴 LIVE — Halaal Radio" else "⏸ RADIO DHAABBATEERA"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Halaal Radio FM")
            .setContentText(statusText)
            .setContentIntent(pendingIntent)
            .addAction(actionIcon, actionTitle, actionPendingIntent)
            .setOngoing(isPlaying)
            .setAutoCancel(!isPlaying)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun updateNotification(isPlaying: Boolean) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        try {
            manager.notify(NOTIFICATION_ID, createNotification(isPlaying))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun broadcastState(isPlaying: Boolean, status: String) {
        val intent = Intent(ACTION_STATE_CHANGED).apply {
            setPackage(packageName)
            putExtra(EXTRA_IS_PLAYING, isPlaying)
            putExtra(EXTRA_STATUS, status)
        }
        sendBroadcast(intent)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground(player?.isPlaying == true)

        when (intent?.action) {
            ACTION_STOP -> stopRadio()

            ACTION_PLAY -> {
                isStopping = false
                handler.removeCallbacks(retryRunnable)
                if (player?.isPlaying != true) {
                    startRadio()
                }
            }

            else -> {
                isStopping = false
                if (player?.isPlaying != true && player == null) {
                    startRadio()
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun startRadio() {
        if (isStopping) return
        if (player?.isPlaying == true) return

        if (!requestAudioFocus()) {
            broadcastState(false, "AUDIO FOCUS ARGACHUUF HIN DANDENYE")
            return
        }

        releasePlayer()

        try {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )

                setDataSource(this@RadioService, Uri.parse(RADIO_URL))

                setOnPreparedListener { mediaPlayer ->
                    if (isStopping) {
                        releasePlayer()
                        return@setOnPreparedListener
                    }

                    isPrepared = true
                    retryCount = 0

                    try {
                        mediaPlayer.start()
                        updateNotification(true)
                        broadcastState(true, "🔴 ON AIR • HOJJETAA JIRA")
                    } catch (e: Exception) {
                        e.printStackTrace()
                        retryRadio()
                    }
                }

                setOnCompletionListener {
                    if (!isStopping) {
                        retryRadio()
                    }
                }

                setOnErrorListener { _, _, _ ->
                    if (!isStopping) {
                        retryRadio()
                    }
                    true
                }

                prepareAsync()
            }

            broadcastState(false, "🔄 RADIO WALIN QUNNAMAA JIRA...")

        } catch (e: Exception) {
            e.printStackTrace()
            releasePlayer()
            retryRadio()
        }
    }

    private fun retryRadio() {
        if (isStopping) return

        releasePlayer()
        updateNotification(false)
        broadcastState(false, "🔄 CONNECTION CITEERA — IRRA DEEBI'EE YAALAA JIRA")

        if (retryCount >= MAX_RETRY) {
            broadcastState(false, "❌ RADIO HIN HOJJENNE — INTERNET ILAALI")
            stopRadio()
            return
        }

        retryCount++
        handler.removeCallbacks(retryRunnable)
        handler.postDelayed(retryRunnable, RETRY_DELAY)
    }

    private fun stopRadio() {
        isStopping = true
        handler.removeCallbacks(retryRunnable)

        releasePlayer()
        abandonAudioFocus()

        updateNotification(false)
        broadcastState(false, "⏸ RADIO DHAABBATEERA")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        stopSelf()
    }

    private fun releasePlayer() {
        isPrepared = false
        try {
            player?.setOnPreparedListener(null)
            player?.setOnCompletionListener(null)
            player?.setOnErrorListener(null)
            player?.stop()
            player?.reset()
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }

    private fun requestAudioFocus(): Boolean {
        val manager = audioManager ?: return true

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attributes)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { focusChange ->
                    when (focusChange) {
                        AudioManager.AUDIOFOCUS_LOSS -> stopRadio()
                        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pauseRadio()
                        AudioManager.AUDIOFOCUS_GAIN -> {
                            if (isPausedForFocus) {
                                resumeRadio()
                            }
                        }
                    }
                }
                .build()

            audioFocusRequest = request
            manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun pauseRadio() {
        try {
            if (player?.isPlaying == true) {
                player?.pause()
                isPausedForFocus = true
                updateNotification(false)
                broadcastState(false, "⏸ RADIO YEROO DHAABBATEERA")
            }
        } catch (_: Exception) {
        }
    }

    private fun resumeRadio() {
        try {
            val currentPlayer = player
            if (currentPlayer != null && isPrepared) {
                currentPlayer.start()
                isPausedForFocus = false
                updateNotification(true)
                broadcastState(true, "🔴 ON AIR • HOJJETAA JIRA")
            } else {
                startRadio()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            startRadio()
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let {
                manager.abandonAudioFocusRequest(it)
            }
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(null)
        }
        audioFocusRequest = null
    }

    override fun onDestroy() {
        isStopping = true
        handler.removeCallbacks(retryRunnable)
        releasePlayer()
        abandonAudioFocus()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
