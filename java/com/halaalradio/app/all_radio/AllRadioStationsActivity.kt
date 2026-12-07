package com.halaalradio.app.all_radio

import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class AllRadioStationsActivity : AppCompatActivity() {

    private val darkGreen = Color.rgb(4, 39, 26)
    private val green = Color.rgb(8, 58, 38)
    private val gold = Color.rgb(255, 210, 63)
    private val lightCard = Color.rgb(255, 250, 232)
    private val white = Color.WHITE
    private val liveRed = Color.rgb(255, 50, 50)

    private val allStations = mutableListOf<RadioStationItem>()
    private val filteredStations = mutableListOf<RadioStationItem>()

    private lateinit var etSearch: EditText
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var listContainer: LinearLayout

    private var selectedStationId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = darkGreen
        window.navigationBarColor = darkGreen

        buildUi()
        loadStationsAsync()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun rounded(
        color: Int,
        radius: Int,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidth: Int = 0
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (strokeWidth > 0) {
                setStroke(dp(strokeWidth), strokeColor)
            }
        }
    }

    private fun buildHeaderBackground(assetPath: String): android.graphics.drawable.Drawable {
        val fallback = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(darkGreen, green, darkGreen)
        ).apply {
            cornerRadius = dp(20).toFloat()
            setStroke(dp(2), gold)
        }

        return try {
            assets.open(assetPath).use { input ->
                val bmp = BitmapFactory.decodeStream(input) ?: return fallback
                val photo = BitmapDrawable(resources, bmp).apply {
                    gravity = Gravity.CENTER
                }
                val darkOverlay = GradientDrawable().apply {
                    setColor(Color.argb(125, 4, 39, 26))
                }
                val border = GradientDrawable().apply {
                    setColor(Color.TRANSPARENT)
                    setStroke(dp(2), gold)
                }
                LayerDrawable(arrayOf(photo, darkOverlay, border))
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun buildUi() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(darkGreen)
            setPadding(dp(10), dp(10), dp(10), dp(8))
        }

        // HEADER (Hin scroll ta'u)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(14), dp(10))
            background = buildHeaderBackground("radio_bg/radio_bg.png")
        }

        val title = TextView(this).apply {
            text = "📡 Raadiyoo Islaamaa Hunda"
            textSize = 18f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setShadowLayer(6f, 0f, 2f, Color.BLACK)
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(-1, -2)
        )

        // WELCOME MESSAGE
        val welcome = TextView(this).apply {
            text = "Baga nagayaan gara fuula Raadiyoo Islaamaa adda addaa dhaggeeffachuutti dhuftan"
            textSize = 13f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(4))
            setShadowLayer(6f, 0f, 2f, Color.BLACK)
        }

        header.addView(welcome)

        // ANIMATED RADIO GLOW
        val glowView = WelcomeGlowView(this)

        header.addView(
            glowView,
            LinearLayout.LayoutParams(dp(120), dp(120)).apply {
                gravity = Gravity.CENTER
            }
        )

        // LIVE INDICATOR
        val liveRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(4))
        }

        val liveDot = LivePulseView(this)

        liveRow.addView(
            liveDot,
            LinearLayout.LayoutParams(dp(14), dp(14)).apply {
                rightMargin = dp(6)
            }
        )

        val liveText = TextView(this).apply {
            text = "LIVE RADIO"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(liveRed)
            gravity = Gravity.CENTER
            setShadowLayer(5f, 0f, 1f, Color.BLACK)
        }

        liveRow.addView(liveText)

        header.addView(liveRow)

        tvStatus = TextView(this).apply {
            text = "Buufata raadiyoo fe'aa jira..."
            textSize = 12f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = rounded(Color.argb(185, 4, 39, 26), 12, gold, 1)
        }

        header.addView(
            tvStatus,
            LinearLayout.LayoutParams(-2, -2).apply {
                gravity = Gravity.CENTER
                topMargin = dp(2)
            }
        )

        root.addView(
            header,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(10)
            }
        )

        // SEARCH (Hin scroll ta'u)
        etSearch = EditText(this).apply {
            hint = "Maqaa raadiyoo ykn biyya barbaadi..."
            setHintTextColor(Color.rgb(130, 140, 135))
            setTextColor(darkGreen)
            textSize = 14f
            setSingleLine(true)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(white, 14, gold, 1)

            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) = Unit

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {
                    applyFilter(s?.toString().orEmpty())
                }

                override fun afterTextChanged(s: Editable?) = Unit
            })
        }

        root.addView(
            etSearch,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }
        )

        // LOADING
        progressBar = ProgressBar(this).apply {
            visibility = View.VISIBLE
        }

        root.addView(
            progressBar,
            LinearLayout.LayoutParams(-2, -2).apply {
                gravity = Gravity.CENTER
                bottomMargin = dp(8)
            }
        )

        // STATION GRID SCROLL (Buufatoota qofti scroll ta'u)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        scroll.addView(listContainer)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        setContentView(root)
    }

    private fun loadStationsAsync() {
        progressBar.visibility = View.VISIBLE
        tvStatus.text = "Buufata raadiyoo buufamaa jira..."

        Thread {
            val loaded = try {
                AllradioStation.loadFromHtmlAssets(applicationContext)
            } catch (_: Exception) {
                emptyList()
            }

            runOnUiThread {
                progressBar.visibility = View.GONE

                allStations.clear()
                allStations.addAll(loaded)

                applyFilter(etSearch.text?.toString().orEmpty())
            }
        }.start()
    }

    private fun applyFilter(query: String) {

        val q = query.trim().lowercase(Locale.ROOT)

        filteredStations.clear()

        if (q.isEmpty()) {
            filteredStations.addAll(allStations)
        } else {
            filteredStations.addAll(
                allStations.filter { item ->
                    item.name.lowercase(Locale.ROOT).contains(q) ||
                    item.country.lowercase(Locale.ROOT).contains(q) ||
                    item.language.lowercase(Locale.ROOT).contains(q)
                }
            )
        }

        tvStatus.text = "Buufata argame: ${filteredStations.size}"

        renderStations()
    }

    // GRID 5 COLUMNS
    private fun renderStations() {

        listContainer.removeAllViews()

        if (filteredStations.isEmpty()) {

            listContainer.addView(
                TextView(this).apply {
                    text = "Buufanni raadiyoo hin argamne."
                    textSize = 14f
                    setTextColor(white)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(24), 0, dp(24))
                }
            )

            return
        }

        val columns = 5

        val rows = filteredStations.chunked(columns)

        rows.forEachIndexed { _, rowStations ->

            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            rowStations.forEach { station ->

                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(3), dp(4), dp(3), dp(4))
                    background = rounded(
                        lightCard,
                        10,
                        if (station.id == selectedStationId) liveRed else gold,
                        if (station.id == selectedStationId) 2 else 1
                    )
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        playStation(station)
                    }
                }

                // LOGO / RADIO ICON
                val logo = TextView(this).apply {
                    text = if (station.id == selectedStationId) {
                        "📡"
                    } else {
                        "📻"
                    }

                    textSize = 23f
                    gravity = Gravity.CENTER
                    setTextColor(darkGreen)
                    background = rounded(
                        if (station.id == selectedStationId)
                            Color.rgb(255, 235, 180)
                        else
                            Color.rgb(235, 243, 229),
                        8
                    )
                }

                tile.addView(
                    logo,
                    LinearLayout.LayoutParams(-1, dp(54))
                )

                // STATION NAME
                val stationName = TextView(this).apply {
                    text = station.name
                    textSize = 9f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(darkGreen)
                    gravity = Gravity.CENTER
                    maxLines = 2
                    setPadding(dp(1), dp(4), dp(1), dp(2))
                }

                tile.addView(
                    stationName,
                    LinearLayout.LayoutParams(-1, dp(36))
                )

                // PLAY / LIVE STATUS
                val playLabel = TextView(this).apply {
                    text = if (station.id == selectedStationId) {
                        "🔴 LIVE"
                    } else {
                        "▶"
                    }
                    textSize = if (station.id == selectedStationId) 8f else 12f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(
                        if (station.id == selectedStationId)
                            liveRed
                        else
                            darkGreen
                    )
                    gravity = Gravity.CENTER
                }

                tile.addView(
                    playLabel,
                    LinearLayout.LayoutParams(-1, dp(22))
                )

                rowLayout.addView(
                    tile,
                    LinearLayout.LayoutParams(0, -2, 1f).apply {
                        leftMargin = dp(2)
                        rightMargin = dp(2)
                    }
                )
            }

            // Empty cells in the last row
            repeat(columns - rowStations.size) {
                rowLayout.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(1), 1f)
                )
            }

            listContainer.addView(
                rowLayout,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(8)
                }
            )
        }
    }

    private fun playStation(station: RadioStationItem) {

        val intent = Intent(
            this,
            RadioStationPlaybackService::class.java
        ).apply {
            putExtra("STATION_ID", station.id)
            putExtra("STATION_NAME", station.name)
            putExtra("STREAM_URL", station.streamUrl)
            putExtra("COUNTRY", station.country)
        }

        try {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            selectedStationId = station.id

            renderStations()

            Toast.makeText(
                this,
                "Taphachaa jira: ${station.name}",
                Toast.LENGTH_SHORT
            ).show()

        } catch (_: Exception) {

            Toast.makeText(
                this,
                "Tamsaasa jalqabuu hin dandeenye",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // INFINITE GLOW RING ANIMATION
    private inner class WelcomeGlowView(
        context: android.content.Context
    ) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var rotation = 0f
        private var pulse = 0f

        private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 6000L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener {
                rotation = it.animatedValue as Float
                pulse = (1f + kotlin.math.sin(
                    Math.toRadians(rotation.toDouble())
                ).toFloat()) / 2f

                invalidate()
            }
        }

        init {
            animator.start()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val cx = width / 2f
            val cy = height / 2f
            val base = minOf(cx, cy)

            // OUTER GLOW RING
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = base * 0.10f
            paint.color = Color.argb(
                (100 + pulse * 100).toInt(),
                0,
                255,
                170
            )

            canvas.drawCircle(
                cx, cy, base * 0.82f, paint
            )

            // SECOND RING
            paint.strokeWidth = base * 0.07f
            paint.color = gold

            canvas.drawCircle(
                cx, cy, base * 0.66f, paint
            )

            // ROTATING LIGHT
            canvas.save()
            canvas.rotate(rotation, cx, cy)

            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(0, 255, 180)

            canvas.drawCircle(
                cx, cy - base * 0.82f,
                base * 0.13f, paint
            )

            canvas.restore()

            // CENTER
            paint.style = Paint.Style.FILL
            paint.color = green

            canvas.drawCircle(
                cx, cy, base * 0.54f, paint
            )

            // RADIO SYMBOL
            paint.color = gold
            paint.textSize = base * 0.65f
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD

            canvas.drawText(
                "📡", cx, cy + base * 0.22f, paint
            )

            // PULSATING LIGHT
            paint.color = Color.argb(
                (70 + pulse * 180).toInt(),
                0,
                255,
                180
            )

            canvas.drawCircle(
                cx, cy, base * (0.52f + pulse * 0.04f),
                paint
            )

            paint.color = gold
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = base * 0.05f

            canvas.drawCircle(
                cx, cy, base * 0.52f, paint
            )
        }

        override fun onDetachedFromWindow() {
            animator.cancel()
            super.onDetachedFromWindow()
        }
    }

    // PULSATING RED LIVE DOT
    private inner class LivePulseView(
        context: android.content.Context
    ) : View(context) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var pulse = 0f

        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE

            addUpdateListener {
                pulse = it.animatedValue as Float
                invalidate()
            }
        }

        init {
            animator.start()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val cx = width / 2f
            val cy = height / 2f

            paint.style = Paint.Style.FILL
            paint.color = liveRed

            canvas.drawCircle(
                cx, cy, dp(4).toFloat(), paint
            )

            paint.color = Color.argb(
                (50 + pulse * 120).toInt(),
                255,
                40,
                40
            )

            canvas.drawCircle(
                cx, cy, dp(5).toFloat() + pulse * dp(3), paint
            )
        }

        override fun onDetachedFromWindow() {
            animator.cancel()
            super.onDetachedFromWindow()
        }
    }
}
