package com.halaal.nuuraaniyyah

import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class ImageManager(
    private val activity: Activity,
    private val repository: LessonRepository,
    private val ui: UiHelper
) {

    private val green = Color.rgb(4, 65, 38)
    private val darkGreen = Color.rgb(3, 43, 27)
    private val gold = Color.rgb(255, 195, 25)
    private val ringRed = Color.rgb(215, 38, 49)

    private var executor: ExecutorService =
        Executors.newFixedThreadPool(4)

    @Volatile
    private var released = false

    private var activeRingAnimator: ValueAnimator? = null
    private var activeRingOverlay: View? = null

    private fun pairLabelFor(imageFile: String): String {
        val stem = imageFile.substringBeforeLast('.', imageFile)
        return "$stem.mp3 $imageFile"
    }

    private fun isHeaderCoverImage(path: String, lesson: Int): Boolean {
        val name = path.substringAfterLast('/').substringBeforeLast('.')
        return name.equals("$lesson-0", ignoreCase = true)
    }

    private fun ensureExecutor(): ExecutorService {
        if (executor.isShutdown || executor.isTerminated) {
            executor = Executors.newFixedThreadPool(4)
        }
        return executor
    }

    private fun runOnMain(action: () -> Unit) {
        if (released) return

        activity.runOnUiThread {
            if (
                !released &&
                !activity.isFinishing &&
                !activity.isDestroyed
            ) {
                action()
            }
        }
    }

    fun clearActiveRing() {
        try {
            activeRingAnimator?.cancel()
        } catch (_: Exception) {
        }

        activeRingAnimator = null

        activeRingOverlay?.let { overlay ->
            try {
                (overlay.parent as? ViewGroup)?.removeView(overlay)
            } catch (_: Exception) {
            }
        }

        activeRingOverlay = null
    }

    fun release() {
        released = true
        clearActiveRing()

        try {
            executor.shutdownNow()
        } catch (_: Exception) {
        }
    }

    fun showRotatingRingOnCircle(
        cardContainer: FrameLayout,
        circleSizePx: Int,
        strokeColor: Int = ringRed,
        durationMs: Long = 1400L
    ) {

        if (released) return

        clearActiveRing()

        val ringSize = circleSizePx + ui.dp(8)
        val topOffset = -ui.dp(4)

        val ringOverlay = object : View(activity) {

            private var sweepAngle = 0f

            private val mainRingPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = ui.dp(3).toFloat()
                    strokeCap = Paint.Cap.ROUND
                    color = strokeColor
                }

            private val goldRingPaint =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = ui.dp(2).toFloat()
                    strokeCap = Paint.Cap.ROUND
                    color = gold
                }

            private val circleRect = RectF()

            fun setAngle(angle: Float) {
                sweepAngle = angle
                invalidate()
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                val pad = ui.dp(3).toFloat()
                val size = minOf(width, height) - pad * 2f
                val left = (width - size) / 2f
                val top = (height - size) / 2f

                circleRect.set(
                    left,
                    top,
                    left + size,
                    top + size
                )

                canvas.save()

                canvas.rotate(
                    sweepAngle,
                    width / 2f,
                    height / 2f
                )

                canvas.drawArc(
                    circleRect,
                    0f,
                    300f,
                    false,
                    mainRingPaint
                )

                canvas.drawArc(
                    circleRect,
                    315f,
                    35f,
                    false,
                    goldRingPaint
                )

                canvas.restore()
            }
        }

        val overlayLp = FrameLayout.LayoutParams(
            ringSize,
            ringSize
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            topMargin = topOffset
        }

        ringOverlay.isClickable = false
        ringOverlay.isFocusable = false

        cardContainer.addView(
            ringOverlay,
            overlayLp
        )

        activeRingOverlay = ringOverlay

        val animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = durationMs
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener { anim ->
                ringOverlay.setAngle(
                    anim.animatedValue as Float
                )
            }
        }

        activeRingAnimator = animator
        animator.start()
    }

    private fun loadBitmap(
        path: String,
        maxSize: Int,
        forceRefresh: Boolean
    ): Bitmap? {

        if (released) return null

        try {

            val file = repository.getCachedOrDownloadFile(
                path,
                forceRefresh
            ) ?: return null

            if (!file.exists() || file.length() <= 0L) {
                return null
            }

            if (Thread.currentThread().isInterrupted) {
                return null
            }

            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeFile(
                file.absolutePath,
                bounds
            )

            val width = bounds.outWidth
            val height = bounds.outHeight

            if (width <= 0 || height <= 0) {
                return null
            }

            var sample = 1

            while (
                width / sample > maxSize ||
                height / sample > maxSize
            ) {
                sample *= 2
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }

            if (Thread.currentThread().isInterrupted) {
                return null
            }

            return BitmapFactory.decodeFile(
                file.absolutePath,
                options
            )

        } catch (_: InterruptedException) {

            Thread.currentThread().interrupt()
            return null

        } catch (_: Exception) {

            return null
        }
    }

    fun createGrid(
        lesson: Int,
        onImageClick: (String) -> Unit,
        onImageLongClick: (String, String) -> Unit,
        forceRefresh: Boolean = false
    ): LinearLayout {

        released = false

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val loadingText = TextView(activity).apply {

            text = if (forceRefresh) {
                "Suuraalee haaromsamaa jiru..."
            } else {
                "Suuraalee buufamaa jiru..."
            }

            textSize = 13f
            setTextColor(green)
            gravity = Gravity.CENTER

            setPadding(
                ui.dp(10),
                ui.dp(18),
                ui.dp(10),
                ui.dp(18)
            )
        }

        container.addView(
            loadingText,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ui.dp(100)
            )
        )

        try {

            ensureExecutor().execute {

                if (released) return@execute

                val imageNames = try {

                    repository.getImageFiles(
                        lesson,
                        forceRefresh
                    ).filterNot { path ->
                        isHeaderCoverImage(path, lesson)
                    }

                } catch (_: InterruptedException) {

                    Thread.currentThread().interrupt()
                    return@execute

                } catch (_: Exception) {

                    emptyList()
                }

                runOnMain {

                    container.removeAllViews()

                    if (imageNames.isEmpty()) {

                        val empty = TextView(activity).apply {

                            text =
                                "Suuraaleen boqonnaa kanaa hin argamne.\n" +
                                "(${repository.imageFolder(lesson)})\n\n" +
                                "Internet ykn maqaa faayilaa ilaali."

                            textSize = 14f
                            setTextColor(Color.RED)
                            gravity = Gravity.CENTER

                            setPadding(
                                ui.dp(10),
                                ui.dp(15),
                                ui.dp(10),
                                ui.dp(15)
                            )
                        }

                        container.addView(
                            empty,
                            LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                ui.dp(120)
                            )
                        )

                        return@runOnMain
                    }

                    val horizontalPadding = ui.dp(56)

                    val availableWidth =
                        activity.resources.displayMetrics.widthPixels -
                                horizontalPadding

                    val totalMargins = ui.dp(6) * 5

                    val itemWidth =
                        (availableWidth - totalMargins) / 5

                    val circleSize =
                        minOf(
                            ui.dp(64),
                            itemWidth - ui.dp(4)
                        )

                    val chunks = imageNames.chunked(5)

                    chunks.forEach rowLoop@{ rowItems ->

                        if (released) return@rowLoop

                        val rowLayout = LinearLayout(activity).apply {

                            orientation = LinearLayout.HORIZONTAL
                            gravity = Gravity.CENTER_HORIZONTAL

                            layoutDirection =
                                View.LAYOUT_DIRECTION_LTR
                        }

                        rowItems.reversed().forEach imageLoop@{ file ->

                            if (released) return@imageLoop

                            val path = repository.imagePath(
                                lesson,
                                file
                            )
                            val pairLabel = pairLabelFor(file)

                            val card = FrameLayout(activity).apply {

                                setBackgroundColor(Color.TRANSPARENT)
                                isClickable = true
                                isFocusable = true
                                contentDescription = pairLabel
                            }

                            val outerCircle = FrameLayout(activity).apply {

                                background = GradientDrawable(
                                    GradientDrawable.Orientation.TL_BR,
                                    intArrayOf(
                                        Color.rgb(255, 239, 170),
                                        gold,
                                        Color.rgb(190, 135, 15)
                                    )
                                ).apply {
                                    shape = GradientDrawable.OVAL
                                }

                                elevation = ui.dp(4).toFloat()
                            }

                            val image = ImageView(activity).apply {

                                scaleType =
                                    ImageView.ScaleType.FIT_CENTER

                                contentDescription = pairLabel

                                background = GradientDrawable().apply {
                                    shape = GradientDrawable.OVAL
                                    setColor(Color.WHITE)
                                    setStroke(
                                        ui.dp(1),
                                        Color.WHITE
                                    )
                                }

                                clipToOutline = true
                            }

                            val innerMargin = ui.dp(3)

                            outerCircle.addView(
                                image,
                                FrameLayout.LayoutParams(
                                    -1,
                                    -1
                                ).apply {

                                    setMargins(
                                        innerMargin,
                                        innerMargin,
                                        innerMargin,
                                        innerMargin
                                    )
                                }
                            )

                            card.addView(
                                outerCircle,
                                FrameLayout.LayoutParams(
                                    circleSize,
                                    circleSize
                                ).apply {
                                    gravity =
                                        Gravity.TOP or
                                                Gravity.CENTER_HORIZONTAL
                                }
                            )

                            val parts =
                                file.substringBeforeLast('.')
                                    .split('-', '_')

                            val labelText =
                                if (parts.size > 1) {
                                    parts.last()
                                } else {
                                    file.substringBeforeLast('.')
                                }

                            val numberBadge = TextView(activity).apply {

                                text = labelText
                                textSize = 13f
                                setTextColor(Color.WHITE)
                                gravity = Gravity.CENTER

                                typeface =
                                    Typeface.DEFAULT_BOLD

                                background = GradientDrawable(
                                    GradientDrawable.Orientation.TL_BR,
                                    intArrayOf(
                                        green,
                                        darkGreen
                                    )
                                ).apply {

                                    cornerRadius =
                                        ui.dp(18).toFloat()

                                    setStroke(
                                        ui.dp(2),
                                        gold
                                    )
                                }

                                elevation = ui.dp(5).toFloat()
                            }

                            card.addView(
                                numberBadge,
                                FrameLayout.LayoutParams(
                                    ui.dp(39),
                                    ui.dp(25)
                                ).apply {

                                    gravity =
                                        Gravity.TOP or
                                                Gravity.CENTER_HORIZONTAL

                                    topMargin =
                                        circleSize - ui.dp(8)
                                }
                            )

                            card.setOnClickListener {

                                if (released) {
                                    return@setOnClickListener
                                }

                                showRotatingRingOnCircle(
                                    cardContainer = card,
                                    circleSizePx = circleSize,
                                    strokeColor = ringRed,
                                    durationMs = 1400L
                                )

                                try {
                                    onImageClick(file)
                                } catch (_: Exception) {
                                }
                            }

                            card.setOnLongClickListener {

                                if (released) {
                                    return@setOnLongClickListener true
                                }

                                try {
                                    onImageLongClick(
                                        path,
                                        pairLabel
                                    )
                                } catch (_: Exception) {
                                }

                                true
                            }

                            rowLayout.addView(
                                card,
                                LinearLayout.LayoutParams(
                                    itemWidth,
                                    ui.dp(98)
                                ).apply {

                                    setMargins(
                                        ui.dp(3),
                                        ui.dp(4),
                                        ui.dp(3),
                                        ui.dp(4)
                                    )
                                }
                            )

                            try {

                                ensureExecutor().execute {

                                    if (released) {
                                        return@execute
                                    }

                                    val bitmap = loadBitmap(
                                        path,
                                        400,
                                        forceRefresh
                                    )

                                    if (bitmap != null) {

                                        runOnMain {
                                            image.setImageBitmap(bitmap)
                                        }
                                    }
                                }

                            } catch (_: Exception) {
                            }
                        }

                        container.addView(
                            rowLayout,
                            LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                            )
                        )
                    }
                }
            }

        } catch (_: Exception) {

            container.removeAllViews()

            val errorText = TextView(activity).apply {

                text = "Suuraalee fe'uun hin danda'amne."
                textSize = 14f
                setTextColor(Color.RED)
                gravity = Gravity.CENTER
            }

            container.addView(
                errorText,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    ui.dp(100)
                )
            )
        }

        return container
    }

    fun showImageZoom(
        path: String,
        file: String
    ) {

        if (released) return

        try {

            ensureExecutor().execute {

                if (released) return@execute

                val bitmap = loadBitmap(
                    path,
                    1800,
                    false
                )

                runOnMain {

                    if (bitmap == null) {

                        Toast.makeText(
                            activity,
                            "Suuraa banuun hin danda'amne",
                            Toast.LENGTH_SHORT
                        ).show()

                        return@runOnMain
                    }

                    val image = ImageView(activity).apply {

                        setImageBitmap(bitmap)
                        adjustViewBounds = true
                        scaleType =
                            ImageView.ScaleType.FIT_CENTER

                        setBackgroundColor(Color.BLACK)
                    }

                    val scroll = ScrollView(activity).apply {
                        addView(image)
                    }

                    try {

                        AlertDialog.Builder(activity)
                            .setTitle(file)
                            .setView(scroll)
                            .setPositiveButton("Cufi", null)
                            .show()

                    } catch (_: Exception) {
                    }
                }
            }

        } catch (_: Exception) {

            Toast.makeText(
                activity,
                "Suuraa banuun hin danda'amne",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
