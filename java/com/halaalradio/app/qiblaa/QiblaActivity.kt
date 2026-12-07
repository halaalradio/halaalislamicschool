
package com.halaalradio.app.qiblaa

import android.animation.ValueAnimator
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.SweepGradient
import android.graphics.Shader
import android.graphics.Matrix
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class QiblaActivity : AppCompatActivity() {

    private lateinit var helper: QiblaSensorLocationHelper
    private lateinit var audioHelper: QiblaAudioHelper
    private lateinit var compassView: QiblaCompassView

    private lateinit var tvStatus: TextView
    private lateinit var tvGpsAccuracy: TextView
    private lateinit var tvCompassAccuracy: TextView
    private lateinit var tvDirection: TextView
    private lateinit var tvDegree: TextView
    private lateinit var tvDistance: TextView
    private lateinit var tvLocation: TextView

    private val gold = Color.parseColor("#D9B45B")
    private val brightGold = Color.parseColor("#E8C568")
    private val softGoldBg = Color.parseColor("#FBF2D6")
    private val darkGoldText = Color.parseColor("#7A5600")
    private val darkGreen = Color.parseColor("#063D2B")
    private val midGreen = Color.parseColor("#0A573C")
    private val green = Color.parseColor("#087044")
    private val softGreenBanner = Color.parseColor("#D6EED8")
    private val cream = Color.parseColor("#FFFDF5")
    private val textDark = Color.parseColor("#164B35")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        applyDirection()

        window.statusBarColor = darkGreen
        window.navigationBarColor = darkGreen

        audioHelper = QiblaAudioHelper(this)

        helper = QiblaSensorLocationHelper(
            activity = this,

            onLocationUpdated = { loc, bearing, distKm ->

                tvDistance.text = String.format(
                    Locale.US, "≈ %.1f km", distKm
                )

                tvLocation.text = String.format(
                    Locale.US,
                    "%.4f°, %.4f°",
                    loc.latitude,
                    loc.longitude
                )

                tvDegree.text = String.format(
                    Locale.US, "%.1f°", bearing
                )

                tvDirection.text =
                    QiblaUtils.directionName(this, bearing)

                tvGpsAccuracy.text =
                    helper.formatGpsAccuracy(loc)
            },

            onCompassUpdated = { relAngle, aligned ->

                compassView.setQiblaAngle(relAngle)

                audioHelper.onAlignmentChanged(
                    relAngle,
                    aligned
                )

                val msg = when {
                    aligned -> QiblaUtils.tr(
                        this,
                        "🕋 Qiblaa kallattii sirriirra jirta",
                        "🕋 You are facing the Qibla",
                        "🕋 أنت تواجه القبلة"
                    )

                    relAngle > 0f -> QiblaUtils.tr(
                        this,
                        "Qiblaa gara MIRGAA ➜",
                        "Qibla is to the RIGHT ➜",
                        "القبلة إلى اليمين ➜"
                    )

                    else -> QiblaUtils.tr(
                        this,
                        "Qiblaa gara BITAA ⬅",
                        "Qibla is to the LEFT ⬅",
                        "القبلة إلى اليسار ⬅"
                    )
                }

                setStatus(msg, QiblaUtils.GREEN)
            },

            onStatusChanged = { msg, hex ->
                setStatus(msg, hex)
            },

            onCompassAccuracyChanged = { txt ->
                tvCompassAccuracy.text = txt
            }
        )

        buildUi()
    }

    private fun applyDirection() {
        window.decorView.layoutDirection =
            if (QiblaUtils.isArabic(this))
                View.LAYOUT_DIRECTION_RTL
            else
                View.LAYOUT_DIRECTION_LTR
    }

    private fun setStatus(msg: String, hexColor: String) {
        if (::tvStatus.isInitialized) {
            tvStatus.text = msg

            try {
                tvStatus.setTextColor(Color.parseColor(hexColor))
            } catch (_: Exception) {
                tvStatus.setTextColor(green)
            }
        }
    }

    // ---------------------------------------------------------
    // BACKGROUND KEE: SUURAA QIBLA BG QOFA
    // ---------------------------------------------------------

    private fun loadBackgroundBitmap(): Bitmap? {
        return try {
            assets.open(
                "qibla/qibla_bg/qibla_bg.jpg"
            ).use { stream ->

                val original = BitmapFactory.decodeStream(stream)

                if (original != null) {
                    val cropHeight = (original.height * 0.72f)
                        .toInt()
                        .coerceAtMost(original.height)

                    Bitmap.createBitmap(
                        original,
                        0,
                        0,
                        original.width,
                        cropHeight
                    )
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    // ---------------------------------------------------------
    // GRADIENT DRAWABLE
    // ---------------------------------------------------------

    private fun roundedBorderDrawable(
        fillColor: Int,
        strokeColor: Int,
        strokeWidthDp: Int,
        radiusDp: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            setStroke(dp(strokeWidthDp), strokeColor)
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun gradientDrawable(
        colors: IntArray,
        radiusDp: Int,
        strokeColor: Int = Color.TRANSPARENT,
        strokeWidthDp: Int = 0
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            colors
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()

            if (strokeWidthDp > 0) {
                setStroke(dp(strokeWidthDp), strokeColor)
            }
        }
    }

    // ---------------------------------------------------------
    // ANIMATED RAINBOW BORDER
    // ---------------------------------------------------------

    private open inner class AnimatedRingFrame(
        private val rainbow: Boolean
    ) : FrameLayout(this) {

        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val path = Path()

        private var rotation = 0f
        private var animator: ValueAnimator? = null

        init {
            setWillNotDraw(false)
            setLayerType(View.LAYER_TYPE_SOFTWARE, null)
            clipChildren = false
            clipToPadding = false
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            if (width <= 0 || height <= 0) return

            val stroke = if (rainbow) dp(4).toFloat()
            else dp(3).toFloat()

            val inset = stroke + dp(3).toFloat()

            rect.set(
                inset,
                inset,
                width - inset,
                height - inset
            )

            if (rect.width() <= 0 || rect.height() <= 0) return

            val colors = if (rainbow) {
                intArrayOf(
                    Color.parseColor("#00E5FF"),
                    Color.parseColor("#00FF91"),
                    Color.parseColor("#E8C568"),
                    Color.parseColor("#FF4FD8"),
                    Color.parseColor("#6A5CFF"),
                    Color.parseColor("#00E5FF")
                )
            } else {
                intArrayOf(
                    Color.parseColor("#D9B45B"),
                    Color.parseColor("#FFF0A6"),
                    Color.parseColor("#0A8F5B"),
                    Color.parseColor("#E8C568"),
                    Color.parseColor("#D9B45B")
                )
            }

            val shader = SweepGradient(
                width / 2f,
                height / 2f,
                colors,
                null
            )

            val matrix = Matrix()
            matrix.setRotate(
                rotation,
                width / 2f,
                height / 2f
            )
            shader.setLocalMatrix(matrix)

            borderPaint.apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                this.shader = shader
                strokeCap = Paint.Cap.ROUND
                setShadowLayer(
                    if (rainbow) dp(9).toFloat()
                    else dp(6).toFloat(),
                    0f,
                    0f,
                    if (rainbow) Color.CYAN else brightGold
                )
            }

            path.reset()
            path.addRoundRect(
                rect,
                dp(22).toFloat(),
                dp(22).toFloat(),
                Path.Direction.CW
            )

            canvas.drawPath(path, borderPaint)

            borderPaint.clearShadowLayer()
            borderPaint.shader = null
        }

        private fun startAnimation() {
            if (animator?.isRunning == true) return

            animator = ValueAnimator.ofFloat(0f, 360f).apply {
                duration = if (rainbow) 4500L else 6500L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()

                addUpdateListener {
                    rotation = it.animatedValue as Float
                    invalidate()
                }

                start()
            }
        }

        private fun stopAnimation() {
            animator?.cancel()
            animator = null
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            startAnimation()
        }

        override fun onDetachedFromWindow() {
            stopAnimation()
            super.onDetachedFromWindow()
        }
    }

    // Rainbow ring naannoo compass
    private inner class RainbowGlowView :
        AnimatedRingFrame(true)

    // Gold/green border kaardiiwwan
    private inner class AnimatedPrayerBorder :
        AnimatedRingFrame(false)

    // ---------------------------------------------------------
    // ANIMATED CONTAINER
    // ---------------------------------------------------------

    private fun animatedContainer(
        child: View,
        rainbow: Boolean = false,
        fixedHeight: Int? = null
    ): FrameLayout {

        val frame = if (rainbow) {
            RainbowGlowView()
        } else {
            AnimatedPrayerBorder()
        }

        frame.setBackgroundColor(Color.TRANSPARENT)

        val childParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ).apply {
            setMargins(
                dp(if (rainbow) 8 else 4),
                dp(if (rainbow) 8 else 4),
                dp(if (rainbow) 8 else 4),
                dp(if (rainbow) 8 else 4)
            )
        }

        frame.addView(child, childParams)

        frame.layoutParams = if (fixedHeight != null) {
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                fixedHeight
            )
        } else {
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        return frame
    }

    // ---------------------------------------------------------
    // 3D TEXT ANIMATION
    // ---------------------------------------------------------

    private fun animate3DText(view: TextView) {

        view.setShadowLayer(
            dp(5).toFloat(),
            0f,
            dp(2).toFloat(),
            Color.argb(110, 0, 0, 0)
        )

        var animator: ValueAnimator? = null

        view.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {

                override fun onViewAttachedToWindow(v: View) {
                    if (animator?.isRunning == true) return

                    animator = ValueAnimator.ofFloat(
                        0.97f,
                        1.035f
                    ).apply {
                        duration = 1400L
                        repeatCount = ValueAnimator.INFINITE
                        repeatMode = ValueAnimator.REVERSE
                        interpolator = LinearInterpolator()

                        addUpdateListener {
                            val scale = it.animatedValue as Float
                            view.scaleX = scale
                            view.scaleY = scale

                            view.setShadowLayer(
                                dp(7).toFloat(),
                                0f,
                                dp(3).toFloat(),
                                Color.argb(
                                    130,
                                    217,
                                    180,
                                    91
                                )
                            )
                        }

                        start()
                    }
                }

                override fun onViewDetachedFromWindow(v: View) {
                    animator?.cancel()
                    animator = null
                    view.scaleX = 1f
                    view.scaleY = 1f
                }
            }
        )
    }

    // ---------------------------------------------------------
    // MAIN UI
    // ---------------------------------------------------------

    private fun buildUi() {

        val rtl = QiblaUtils.isArabic(this)

        val root = FrameLayout(this)

        val bgImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP

            val bitmap = loadBackgroundBitmap()

            if (bitmap != null) {
                setImageBitmap(bitmap)
            } else {
                setBackgroundColor(darkGreen)
            }
        }

        root.addView(
            bgImage,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val overlay = View(this).apply {
            setBackgroundColor(
                Color.argb(14, 0, 20, 12)
            )
        }

        root.addView(
            overlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection =
                if (rtl) View.LAYOUT_DIRECTION_RTL
                else View.LAYOUT_DIRECTION_LTR
        }

        // -----------------------------------------------------
        // HEADER
        // -----------------------------------------------------

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))

            background = gradientDrawable(
                intArrayOf(
                    Color.parseColor("#042D20"),
                    Color.parseColor("#0A573C"),
                    Color.parseColor("#063D2B")
                ),
                0,
                brightGold,
                1
            )

            elevation = dp(7).toFloat()
        }

        val title = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "🕋 QIBLAA",
                "🕋 QIBLA",
                "🕋 القبلة"
            ),
            25f,
            brightGold,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        animate3DText(title)

        val subtitle = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "Kallattii Ka'abaa • Makkah",
                "Direction of the Kaaba • Makkah",
                "اتجاه الكعبة • مكة"
            ),
            13f,
            Color.WHITE,
            false
        ).apply {
            gravity = Gravity.CENTER
        }

        val ornament = QiblaUtils.textView(
            this,
            "✦ ━━━━━━━━━━ ✦",
            12f,
            brightGold,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        header.addView(title)
        header.addView(subtitle)
        header.addView(ornament)

        main.addView(header, QiblaUtils.matchWidth())

        // -----------------------------------------------------
        // SCROLL AREA
        // -----------------------------------------------------

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            clipToPadding = false
            setPadding(0, 0, 0, 0)
            setBackgroundColor(Color.TRANSPARENT)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(8), dp(14), dp(12))
        }

        // -----------------------------------------------------
        // 1. COMPASS SECTION
        // -----------------------------------------------------

        val compassSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(4), dp(6), dp(8))
        }

        compassSection.addView(
            pillHeader(
                QiblaUtils.tr(
                    this,
                    "🧭 Kallattii Qiblaa",
                    "🧭 Qibla Direction",
                    "🧭 اتجاه القبلة"
                )
            )
        )

        compassView = QiblaCompassView(this)

        // Compass kee duraanii hin jijjiiramu.
        // Rainbow glow isaa qofa naannoo isaatti dabala.

        val compassFrame = animatedContainer(
            child = compassView,
            rainbow = true,
            fixedHeight = dp(235)
        )

        compassSection.addView(
            compassFrame,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(235)
            ).apply {
                topMargin = dp(4)
                bottomMargin = dp(4)
            }
        )

        val rotateHint = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "Bilbila kee suuta naannessi",
                "Rotate your phone slowly",
                "حرّك هاتفك ببطء"
            ),
            13f,
            Color.WHITE,
            true
        ).apply {
            gravity = Gravity.CENTER

            background = gradientDrawable(
                intArrayOf(
                    Color.parseColor("#0A573C"),
                    Color.parseColor("#063D2B")
                ),
                16,
                brightGold,
                1
            )

            elevation = dp(5).toFloat()
            setPadding(dp(16), dp(7), dp(16), dp(7))
        }

        compassSection.addView(
            rotateHint,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        )

        // -----------------------------------------------------
        // 2. STATUS CARD
        // -----------------------------------------------------

        val statusCard = makeCard()

        statusCard.addView(
            pillHeader(
                QiblaUtils.tr(
                    this,
                    "📡 Haala Qiblaa",
                    "📡 Qibla Status",
                    "📡 حالة القبلة"
                )
            )
        )

        tvStatus = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "Location barbaadaa jira...",
                "Searching for location...",
                "جارٍ البحث عن الموقع..."
            ),
            14f,
            darkGreen,
            true
        ).apply {
            gravity = Gravity.CENTER

            background = roundedBorderDrawable(
                softGreenBanner,
                Color.parseColor("#B5DEB9"),
                1,
                14
            )

            setPadding(dp(10), dp(8), dp(10), dp(8))
        }

        statusCard.addView(
            tvStatus,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(7)
                bottomMargin = dp(7)
            }
        )

        val statusColumns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val leftStatusCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val gpsLabel = QiblaUtils.textView(
            this,
            "📍 GPS",
            12f,
            textDark,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        tvGpsAccuracy = QiblaUtils.textView(
            this,
            "--",
            13f,
            darkGreen,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        leftStatusCol.addView(gpsLabel)
        leftStatusCol.addView(tvGpsAccuracy)

        val rightStatusCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val compassLabel = QiblaUtils.textView(
            this,
            "🧭 Compass",
            12f,
            textDark,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        tvCompassAccuracy = QiblaUtils.textView(
            this,
            "--",
            13f,
            darkGreen,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        rightStatusCol.addView(compassLabel)
        rightStatusCol.addView(tvCompassAccuracy)

        statusColumns.addView(
            leftStatusCol,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        statusColumns.addView(
            verticalDivider(),
            LinearLayout.LayoutParams(dp(1), dp(36)).apply {
                leftMargin = dp(6)
                rightMargin = dp(6)
            }
        )

        statusColumns.addView(
            rightStatusCol,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        statusCard.addView(statusColumns)

        // -----------------------------------------------------
        // 3. INFORMATION CARD
        // -----------------------------------------------------

        val infoCard = makeCard()

        infoCard.addView(
            pillHeader(
                QiblaUtils.tr(
                    this,
                    "📍 Odeeffannoo",
                    "📍 Information",
                    "📍 معلومات"
                )
            )
        )

        tvDirection = QiblaUtils.textView(
            this,
            "--",
            17f,
            darkGreen,
            true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, dp(2))
        }

        animate3DText(tvDirection)

        tvDegree = QiblaUtils.textView(
            this,
            "--°",
            15f,
            darkGoldText,
            true
        ).apply {
            gravity = Gravity.CENTER

            background = roundedBorderDrawable(
                softGoldBg,
                gold,
                1,
                12
            )

            setPadding(dp(12), dp(3), dp(12), dp(3))

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(6)
            }
        }

        animate3DText(tvDegree)

        val infoColumns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val distCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val distTitle = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "🕌 Fageenya Makkah",
                "🕌 Distance",
                "🕌 المسافة"
            ),
            12f,
            textDark,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        tvDistance = QiblaUtils.textView(
            this,
            "-- km",
            14f,
            darkGreen,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        distCol.addView(distTitle)
        distCol.addView(tvDistance)

        val locCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }

        val locTitle = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "🌍 Bakka keenya",
                "🌍 Location",
                "🌍 الموقع"
            ),
            12f,
            textDark,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        tvLocation = QiblaUtils.textView(
            this,
            QiblaUtils.tr(
                this,
                "Location hin argamne",
                "Location not found",
                "لم يتم العثور على الموقع"
            ),
            12f,
            darkGreen,
            true
        ).apply {
            gravity = Gravity.CENTER
        }

        locCol.addView(locTitle)
        locCol.addView(tvLocation)

        infoColumns.addView(
            distCol,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        infoColumns.addView(
            verticalDivider(),
            LinearLayout.LayoutParams(dp(1), dp(36)).apply {
                leftMargin = dp(6)
                rightMargin = dp(6)
            }
        )

        infoColumns.addView(
            locCol,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        infoCard.addView(tvDirection)
        infoCard.addView(tvDegree)
        infoCard.addView(infoColumns)

        // -----------------------------------------------------
        // 4. BUTTONS
        // -----------------------------------------------------

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val btnRefresh = Button(this).apply {
            text = QiblaUtils.tr(
                this@QiblaActivity,
                "⟳ LOCATION HAAROMSI",
                "⟳ REFRESH LOCATION",
                "⟳ تحديث الموقع"
            )

            isAllCaps = false
            textSize = 11f
            setTextColor(Color.WHITE)

            background = gradientDrawable(
                intArrayOf(
                    Color.parseColor("#0A6845"),
                    Color.parseColor("#063D2B")
                ),
                20,
                brightGold,
                2
            )

            elevation = dp(6).toFloat()
            setPadding(dp(5), dp(8), dp(5), dp(8))

            setOnClickListener {
                helper.requestLocation()
            }
        }

        val btnCalibrate = Button(this).apply {
            text = QiblaUtils.tr(
                this@QiblaActivity,
                "🧭 CALIBRATE KOMPAA",
                "🧭 CALIBRATE COMPASS",
                "🧭 معايرة البوصلة"
            )

            isAllCaps = false
            textSize = 11f
            setTextColor(darkGreen)

            background = gradientDrawable(
                intArrayOf(
                    Color.parseColor("#FFE69A"),
                    Color.parseColor("#D9B45B")
                ),
                20,
                Color.parseColor("#9A7400"),
                2
            )

            elevation = dp(6).toFloat()
            setPadding(dp(5), dp(8), dp(5), dp(8))

            setOnClickListener {
                Toast.makeText(
                    this@QiblaActivity,
                    QiblaUtils.tr(
                        this@QiblaActivity,
                        "Bilbila lakkoofsa 8 fakkaatuun naannessi.",
                        "Move phone in a figure-eight.",
                        "حرّك الهاتف على شكل رقم 8."
                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        buttonRow.addView(
            btnRefresh,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginEnd = dp(4)
            }
        )

        buttonRow.addView(
            btnCalibrate,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(4)
            }
        )

        // -----------------------------------------------------
        // ADD ALL SECTIONS
        // -----------------------------------------------------

        val statusAnimated = animatedContainer(statusCard)
        val infoAnimated = animatedContainer(infoCard)

        val gap = dp(8)

        listOf(
            compassSection,
            statusAnimated,
            infoAnimated,
            buttonRow
        ).forEach { view ->

            content.addView(
                view,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = gap
                }
            )
        }

        scroll.addView(content)

        main.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        root.addView(
            main,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)
    }

    // ---------------------------------------------------------
    // CARD
    // ---------------------------------------------------------

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL

            setPadding(
                dp(10),
                dp(9),
                dp(10),
                dp(10)
            )

            background = roundedBorderDrawable(
                cream,
                gold,
                2,
                20
            )

            elevation = dp(4).toFloat()
        }
    }

    // ---------------------------------------------------------
    // PILL HEADER
    // ---------------------------------------------------------

    private fun pillHeader(text: String): TextView {

        return QiblaUtils.textView(
            this,
            text,
            15f,
            Color.WHITE,
            true
        ).apply {

            gravity = Gravity.CENTER

            background = gradientDrawable(
                intArrayOf(
                    Color.parseColor("#0A573C"),
                    Color.parseColor("#063D2B")
                ),
                18,
                brightGold,
                1
            )

            elevation = dp(4).toFloat()

            setPadding(
                dp(14),
                dp(6),
                dp(14),
                dp(6)
            )

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        }
    }

    private fun verticalDivider(): View {
        return View(this).apply {
            setBackgroundColor(gold)
        }
    }

    private fun dp(value: Int): Int {
        return QiblaUtils.dp(this, value)
    }

    // ---------------------------------------------------------
    // ACTIVITY LIFECYCLE
    // ---------------------------------------------------------

    override fun onResume() {
        super.onResume()

        applyDirection()

        audioHelper.resetState()
        helper.resume()
    }

    override fun onPause() {
        helper.pause()
        audioHelper.release()

        super.onPause()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == QiblaUtils.LOCATION_REQUEST) {

            if (grantResults.any {
                    it == PackageManager.PERMISSION_GRANTED
                }
            ) {
                helper.startLocation()

            } else {
                setStatus(
                    QiblaUtils.tr(
                        this,
                        "Hayyamni Location hin kennamne.",
                        "Location permission denied.",
                        "لم يتم منح إذن الموقع."
                    ),
                    QiblaUtils.RED
                )
            }
        }
    }
}
