package com.halaalradio.app.prayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.halaalradio.app.R
import com.halaalradio.app.screens.MainActivity

class AdhanService : Service() {

    companion object {
        private const val CHANNEL_ID = "prayer_audio_channel"
        private const val NOTIFICATION_ID = 7001
        private const val WAKELOCK_TIMEOUT_MS = 10 * 60 * 1000L

        @Volatile
        var isAudioPlaying: Boolean = false
            private set

        fun requestStop(context: Context) {
            PrayerAlarmReceiver.stopAdhanService(context)
        }
    }

    private var mediaPlayer: MediaPlayer? = null
    private var currentStartId: Int = 0

    private var wakeLock: PowerManager.WakeLock? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus: Boolean = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                stopAudioCompletely(currentStartId)
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                try {
                    if (mediaPlayer?.isPlaying == true) {
                        mediaPlayer?.pause()
                        isAudioPlaying = false
                    }
                } catch (_: Exception) {
                }
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try {
                    mediaPlayer?.setVolume(0.2f, 0.2f)
                } catch (_: Exception) {
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    mediaPlayer?.setVolume(1.0f, 1.0f)
                    if (mediaPlayer != null && mediaPlayer?.isPlaying == false) {
                        mediaPlayer?.start()
                        isAudioPlaying = true
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        createNotificationChannel()

        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "HalaalRadio::AdhanWakeLock"
            ).apply {
                setReferenceCounted(false)
            }
        } catch (_: Exception) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        currentStartId = startId

        val action = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_ACTION)
            ?: intent?.action
            ?: PrayerAlarmReceiver.ACTION_ADHAN

        val prayer = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_PRAYER) ?: "Salaata"
        val resourceId = intent?.getIntExtra(PrayerAlarmReceiver.EXTRA_RES, 0) ?: 0
        val assetPath = intent?.getStringExtra(PrayerAlarmReceiver.EXTRA_ASSET)?.trim().orEmpty()

        if (action == PrayerAlarmReceiver.ACTION_STOP) {
            stopAudioCompletely(startId)
            return START_NOT_STICKY
        }

        if (action == PrayerAlarmReceiver.ACTION_ADHAN && !AdhanController.isEnabled(this)) {
            stopAudioCompletely(startId)
            return START_NOT_STICKY
        }

        startAsForeground(createNotification(prayer, action))

        if (assetPath.isEmpty() && resourceId == 0) {
            stopAudioCompletely(startId)
            return START_NOT_STICKY
        }

        releasePlayerOnly()
        acquireWakeLock()

        if (!requestAudioFocus()) {
            stopAudioCompletely(startId)
            return START_NOT_STICKY
        }

        playAudio(assetPath, resourceId, startId)
        return START_NOT_STICKY
    }

    private fun startAsForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun requestAudioFocus(): Boolean {
        val manager = audioManager ?: return false

        return try {
            val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()

                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attributes)
                    .setAcceptsDelayedFocusGain(false)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()

                focusRequest = request
                manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                manager.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }

            hasAudioFocus = granted
            granted
        } catch (_: Exception) {
            hasAudioFocus = false
            false
        }
    }

    private fun abandonAudioFocus() {
        if (!hasAudioFocus) return
        hasAudioFocus = false

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.abandonAudioFocus(audioFocusChangeListener)
            }
        } catch (_: Exception) {
        } finally {
            focusRequest = null
        }
    }

    private fun createPlayerFromAssetOrRes(
        assetPath: String,
        resourceId: Int,
        attributes: AudioAttributes
    ): MediaPlayer? {
        if (assetPath.isNotEmpty()) {
            assets.openFd(assetPath).use { afd ->
                return MediaPlayer().apply {
                    setAudioAttributes(attributes)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    prepare()
                }
            }
        }

        return MediaPlayer.create(this, resourceId, attributes, 0)
    }

    private fun playAudio(assetPath: String, resourceId: Int, startId: Int) {
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val player = createPlayerFromAssetOrRes(assetPath, resourceId, attributes)
            if (player == null) {
                stopAudioCompletely(startId)
                return
            }

            mediaPlayer = player

            player.setOnCompletionListener { completedPlayer ->
                if (mediaPlayer === completedPlayer) {
                    stopAudioCompletely(startId)
                }
            }

            player.setOnErrorListener { failedPlayer, _, _ ->
                if (mediaPlayer === failedPlayer) {
                    stopAudioCompletely(startId)
                }
                true
            }

            player.start()
            isAudioPlaying = true
        } catch (_: Exception) {
            stopAudioCompletely(startId)
        }
    }

    private fun releasePlayerOnly() {
        val player = mediaPlayer
        mediaPlayer = null
        isAudioPlaying = false

        if (player != null) {
            try {
                if (player.isPlaying) {
                    player.stop()
                }
            } catch (_: Exception) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun stopAudioCompletely(startId: Int) {
        if (startId != currentStartId && startId != 0) return

        releasePlayerOnly()
        abandonAudioFocus()
        releaseWakeLock()
        stopForegroundCompat()
        stopSelf()
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock?.isHeld != true) {
                wakeLock?.acquire(WAKELOCK_TIMEOUT_MS)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun createNotification(prayer: String, action: String): Notification {
        val title = when (action) {
            PrayerAlarmReceiver.ACTION_ADHAN -> "🕌 Azaanaa"
            PrayerAlarmReceiver.ACTION_REMINDER -> "Yaadachiisa Salaataa"
            PrayerAlarmReceiver.ACTION_IQAMA -> "Iqaamaa"
            PrayerAlarmReceiver.ACTION_ZIKR -> "Zikrii"
            else -> "Halaal Radio FM"
        }

        val prayerName = when (prayer.lowercase().trim()) {
            "subhii" -> "Subhii"
            "zuhrii" -> "Zuhrii"
            "asrii" -> "Asrii"
            "maghrib" -> "Maghrib"
            "ishaa" -> "Ishaa"
            "leylii" -> "Leylii"
            "ganamaa" -> "Ganamaa"
            "galgalaa" -> "Galgalaa"
            else -> prayer
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            7100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, PrayerAlarmReceiver::class.java).apply {
            this.action = PrayerAlarmReceiver.ACTION_STOP
            putExtra(PrayerAlarmReceiver.EXTRA_ACTION, PrayerAlarmReceiver.ACTION_STOP)
        }

        val stopPendingIntent = PendingIntent.getBroadcast(
            this,
            7200,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.halaal_radio_logo)
            .setContentTitle(title)
            .setContentText("Halaal Radio FM • $prayerName")
            .setSubText("Adhaan tamsaasaa jira")
            .setContentIntent(pendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Dhaabi",
                stopPendingIntent
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Prayer Audio",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Azaana, yaadachiisa, Iqaamaa fi Zikrii"
                setSound(null, null)
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        releasePlayerOnly()
        abandonAudioFocus()
        releaseWakeLock()
        stopForegroundCompat()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
