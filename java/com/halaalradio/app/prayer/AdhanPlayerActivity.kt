package com.halaalradio.app.prayer

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

class AdhanPlayerActivity : Activity() {

    private var mediaPlayer: MediaPlayer? = null
    private var currentAsset = "azaan_sound/fajr_adhan.mp3"
    private var currentLabel = "Azaanaa Subhii"
    private var isPrepared = false

    private lateinit var statusText: TextView
    private lateinit var playButton: Button
    private lateinit var pauseButton: Button
    private lateinit var root: LinearLayout

    private val green = Color.rgb(13, 59, 42)
    private val gold = Color.rgb(225, 190, 105)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createUI()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun createUI() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(green)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "🕌"
            textSize = 60f
            gravity = Gravity.CENTER
        }

        val heading = TextView(this).apply {
            text = "PLAYER AZAANAA"
            textSize = 25f
            setTextColor(gold)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "HALAAL RADIO FM"
            textSize = 14f
            setTextColor(white)
            gravity = Gravity.CENTER
        }

        statusText = TextView(this).apply {
            text = "Azaanaa taphachiisuuf qophaa'e."
            textSize = 16f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(24), dp(8), dp(24))
        }

        val fajrButton = createButton("🌅  AZAANAA SUBHII (FAJR)") {
            currentAsset = "azaan_sound/fajr_adhan.mp3"
            currentLabel = "Azaanaa Subhii"
            playAdhan(currentAsset, currentLabel)
        }

        val nightButton = createButton("🌙  AZAANAA LEYLII") {
            currentAsset = "azaan_sound/leylii_adhan.mp3"
            currentLabel = "Azaanaa Leylii"
            playAdhan(currentAsset, currentLabel)
        }

        playButton = createButton("▶  TAPHA AZAANAA") {
            playAdhan(currentAsset, currentLabel)
        }

        pauseButton = createButton("⏸  PAUSE") {
            pauseAdhan()
        }

        val stopButton = createButton("■  DHAABI") {
            stopAdhan()
        }

        val backButton = createButton("←  DEEBI") {
            finish()
        }

        content.addView(title)
        content.addView(heading)
        content.addView(subtitle)
        content.addView(statusText)
        content.addView(fajrButton)
        content.addView(nightButton)
        content.addView(playButton)
        content.addView(pauseButton)
        content.addView(stopButton)
        content.addView(backButton)

        scroll.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
    }

    private fun createButton(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            textSize = 14.5f
            setTextColor(green)
            setTypeface(null, Typeface.BOLD)

            background = GradientDrawable().apply {
                setColor(gold)
                cornerRadius = dp(14).toFloat()
            }

            isAllCaps = false

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(54)
            ).apply {
                setMargins(0, dp(6), 0, dp(6))
            }

            setOnClickListener { action() }
        }
    }

    private fun setMediaPlayerDataSourceFromAsset(
        player: MediaPlayer,
        assetPath: String
    ) {
        try {
            val afd = assets.openFd(assetPath)
            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
        } catch (_: Exception) {
            // Yoo faayilli compress ta'e (openFd hin hojjenne), cache keessatti garagalchee taphachiisi
            val safeName = assetPath.replace("/", "_")
            val outFile = File(cacheDir, safeName)
            assets.open(assetPath).use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            player.setDataSource(outFile.absolutePath)
        }
    }

    private fun playAdhan(
        assetPath: String,
        label: String
    ) {
        val audioManager = getSystemService(AUDIO_SERVICE) as? AudioManager
        val mediaVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 1
        if (mediaVol == 0) {
            Toast.makeText(
                this,
                "Sagaleen Media (Volume) 0 irratti jira; ol kaasi.",
                Toast.LENGTH_LONG
            ).show()
        }

        if (mediaPlayer != null &&
            currentAsset == assetPath &&
            isPrepared
        ) {
            val player = mediaPlayer!!
            if (!player.isPlaying) {
                player.start()
                statusText.text = "🔊 $label taphataa jira."
                playButton.text = "▶  DEEBISII TAPHI"
                pauseButton.text = "⏸  PAUSE"
            }
            return
        }

        releasePlayer()
        currentAsset = assetPath
        currentLabel = label

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
        }

        mediaPlayer = player

        player.setOnPreparedListener {
            isPrepared = true
            it.start()
            statusText.text = "🔊 $label taphataa jira."
            playButton.text = "▶  DEEBISII TAPHI"
            pauseButton.text = "⏸  PAUSE"
        }

        player.setOnCompletionListener {
            statusText.text = "✓ $label xumurame."
            releasePlayer()
            playButton.text = "▶  TAPHA AZAANAA"
            pauseButton.text = "⏸  PAUSE"
        }

        player.setOnErrorListener { _, what, extra ->
            releasePlayer()
            statusText.text = "Rakkoon sagalee uumame ($what/$extra)."
            Toast.makeText(
                this,
                "Sagalee taphachiisuun hin danda'amne.",
                Toast.LENGTH_LONG
            ).show()
            true
        }

        try {
            setMediaPlayerDataSourceFromAsset(player, assetPath)
            player.prepareAsync()
            statusText.text = "Azaanaa qopheessaa jira..."
        } catch (e: Exception) {
            releasePlayer()
            statusText.text = "Dogoggora: ${e.message ?: "faayila banuu hin dandeenye"}"
            Toast.makeText(
                this,
                "assets/$assetPath banuu hin dandeenye.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun pauseAdhan() {
        val player = mediaPlayer
        if (player != null && isPrepared) {
            if (player.isPlaying) {
                player.pause()
                statusText.text = "Azaanaan yeroo muraasaaf dhaabbate."
                pauseButton.text = "▶  DEEBISII"
            } else {
                player.start()
                statusText.text = "🔊 Azaanaan itti fufe."
                pauseButton.text = "⏸  PAUSE"
            }
        }
    }

    private fun stopAdhan() {
        releasePlayer()
        statusText.text = "Azaanaan dhaabbate."
        playButton.text = "▶  TAPHA AZAANAA"
        pauseButton.text = "⏸  PAUSE"
    }

    private fun releasePlayer() {
        val player = mediaPlayer
        mediaPlayer = null
        isPrepared = false
        try {
            player?.setOnCompletionListener(null)
            player?.setOnPreparedListener(null)
            player?.setOnErrorListener(null)
            player?.release()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        releasePlayer()
        super.onDestroy()
    }
}