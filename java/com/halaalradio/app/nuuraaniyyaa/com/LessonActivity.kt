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
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.*
import java.util.concurrent.Executors

class LessonActivity : Activity() {

    private val green = Color.rgb(8, 58, 38)
    private val darkGreen = Color.rgb(4, 39, 26)
    private val gold = Color.rgb(255, 210, 63)
    private val cream = Color.rgb(250, 248, 240)
    private val ringColor = Color.rgb(215, 38, 49)

    private val ioExecutor = Executors.newCachedThreadPool()

    private lateinit var ui: UiHelper
    private lateinit var repository: LessonRepository
    private lateinit var imageManager: ImageManager
    private lateinit var audio: NuuraaniAudioManager
    private lateinit var status: TextView

    private var currentLesson = 1

    private var activeRingAnimator: ValueAnimator? = null
    private var activeRingView: View? = null
    private var activeHeaderDialog: AlertDialog? = null

    private lateinit var gestureDetector: GestureDetector

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = darkGreen
        window.navigationBarColor = darkGreen

        ui = UiHelper(this)
        repository = LessonRepository(this)
        imageManager = ImageManager(this, repository, ui)
        audio = NuuraaniAudioManager(this, repository)

        currentLesson = intent.getIntExtra(
            "LESSON_NUMBER",
            1
        ).coerceIn(1, 17)

        gestureDetector = GestureDetector(
            this,
            object : GestureDetector.SimpleOnGestureListener() {

                override fun onDown(e: MotionEvent): Boolean = true

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {

                    try {
                        if (e1 == null) return false

                        val diffX = e2.x - e1.x
                        val diffY = e2.y - e1.y

                        if (kotlin.math.abs(diffX) > kotlin.math.abs(diffY)) {

                            if (
                                kotlin.math.abs(diffX) > 80 &&
                                kotlin.math.abs(velocityX) > 100
                            ) {

                                if (diffX > 0) {
                                    onSwipeLeftAction()
                                } else {
                                    onSwipeRightAction()
                                }

                                return true
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    return false
                }
            }
        )

        showLesson(currentLesson)
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev != null) {
            gestureDetector.onTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun onSwipeLeftAction() {
        if (currentLesson < 17) {
            showLesson(currentLesson + 1)

            Toast.makeText(
                this,
                "Boqonnaa ${currentLesson + 1}-ffaa",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                this,
                "Dhumarra jirta",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun onSwipeRightAction() {
        if (currentLesson > 1) {
            showLesson(currentLesson - 1)

            Toast.makeText(
                this,
                "Boqonnaa ${currentLesson - 1}-ffaa",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                this,
                "Jalqabarra jirta",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun clearActiveRing() {
        activeRingAnimator?.cancel()
        activeRingAnimator = null

        activeRingView?.let { ring ->
            (ring.parent as? ViewGroup)?.removeView(ring)
        }

        activeRingView = null
    }

    private fun resetHeaderState(targetView: View?) {
        clearActiveRing()

        activeHeaderDialog?.dismiss()
        activeHeaderDialog = null

        targetView?.let {
            it.animate().cancel()
            it.scaleX = 1f
            it.scaleY = 1f
            it.rotation = 0f
        }
    }

    fun showRotatingRingOnTarget(
        targetView: View,
        strokeColor: Int = ringColor,
        durationMs: Long = 1400L,
        cornerRadiusPx: Float = ui.dp(12).toFloat()
    ) {

        clearActiveRing()

        val parentGroup = targetView.parent as? ViewGroup ?: return

        if (targetView.width <= 0 || targetView.height <= 0) {
            targetView.post {
                if (!isFinishing && !isDestroyed) {
                    showRotatingRingOnTarget(
                        targetView,
                        strokeColor,
                        durationMs,
                        cornerRadiusPx
                    )
                }
            }
            return
        }

        val ringOverlay = object : View(this) {

            private var sweepAngle = 0f

            private val mainArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = ui.dp(4).toFloat()
                strokeCap = Paint.Cap.ROUND
                color = strokeColor
            }

            private val accentArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = ui.dp(2).toFloat()
                strokeCap = Paint.Cap.ROUND
                color = gold
            }

            private val rect = RectF()

            fun setRotationAngle(angle: Float) {
                sweepAngle = angle
                invalidate()
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)

                val pad = ui.dp(2).toFloat()

                rect.set(
                    pad,
                    pad,
                    width - pad,
                    height - pad
                )

                canvas.save()

                canvas.rotate(
                    sweepAngle,
                    width / 2f,
                    height / 2f
                )

                canvas.drawRoundRect(
                    rect,
                    cornerRadiusPx,
                    cornerRadiusPx,
                    mainArcPaint
                )

                canvas.drawArc(
                    rect,
                    310f,
                    35f,
                    false,
                    accentArcPaint
                )

                canvas.restore()
            }
        }

        val hostContainer: ViewGroup = if (parentGroup is FrameLayout) {
            parentGroup
        } else {

            val wrapper = FrameLayout(this)

            val idx = parentGroup.indexOfChild(targetView)
            val oldLp = targetView.layoutParams

            parentGroup.removeViewAt(idx)

            wrapper.addView(
                targetView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )

            parentGroup.addView(
                wrapper,
                idx,
                oldLp
            )

            wrapper
        }

        val overlayLp = FrameLayout.LayoutParams(
            targetView.width,
            targetView.height
        ).apply {
            leftMargin = targetView.left
            topMargin = targetView.top
        }

        ringOverlay.isClickable = false
        ringOverlay.isFocusable = false

        hostContainer.addView(
            ringOverlay,
            overlayLp
        )

        activeRingView = ringOverlay

        val animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = durationMs
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()

            addUpdateListener { anim ->
                ringOverlay.setRotationAngle(
                    anim.animatedValue as Float
                )
            }
        }

        activeRingAnimator = animator
        animator.start()
    }

    private fun showHeaderZoomDialog(
        bitmap: Bitmap?,
        fileName: String,
        headerView: View
    ) {

        if (bitmap == null) {

            Toast.makeText(
                this,
                "Suuraa mata-duree banuun hin danda'amne",
                Toast.LENGTH_SHORT
            ).show()

            resetHeaderState(headerView)
            return
        }

        activeHeaderDialog?.dismiss()

        val image = ImageView(this).apply {
            setImageBitmap(bitmap)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.BLACK)
        }

        val scroll = ScrollView(this).apply {
            addView(image)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Boqonnaa $currentLesson — $fileName")
            .setView(scroll)
            .setPositiveButton("Cufi") { d, _ ->
                d.dismiss()
            }
            .setOnDismissListener {
                resetHeaderState(headerView)
            }
            .create()

        activeHeaderDialog = dialog
        dialog.show()
    }

    private fun animateLessonEntrance(
        header: View,
        scrollView: View,
        controls: View
    ) {

        header.alpha = 0f
        header.translationY = -ui.dp(18).toFloat()

        header.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(340L)
            .setInterpolator(DecelerateInterpolator())
            .start()

        scrollView.alpha = 0f
        scrollView.translationY = ui.dp(22).toFloat()

        scrollView.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(80L)
            .setDuration(380L)
            .setInterpolator(DecelerateInterpolator())
            .start()

        controls.alpha = 0f
        controls.translationY = ui.dp(14).toFloat()

        controls.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(140L)
            .setDuration(320L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun loadHeaderBitmapFromGithub(
        lesson: Int,
        onResult: (Bitmap?, String) -> Unit,
        forceRefresh: Boolean = false
    ) {

        ioExecutor.execute {

            val pngRelPath = repository.imagePath(
                lesson,
                "$lesson-0.png"
            )

            val jpgRelPath = repository.imagePath(
                lesson,
                "$lesson-0.jpg"
            )

            val pngFile = repository.getCachedOrDownloadFile(
                pngRelPath,
                forceRefresh
            )

            if (pngFile != null) {

                val bmp = BitmapFactory.decodeFile(
                    pngFile.absolutePath
                )

                if (bmp != null) {

                    runOnUiThread {
                        if (
                            !isFinishing &&
                            !isDestroyed &&
                            currentLesson == lesson
                        ) {
                            onResult(
                                bmp,
                                "$lesson-0.png"
                            )
                        }
                    }

                    return@execute
                }
            }

            val jpgFile = repository.getCachedOrDownloadFile(
                jpgRelPath,
                forceRefresh
            )

            val jpgBmp = jpgFile?.let {
                BitmapFactory.decodeFile(it.absolutePath)
            }

            runOnUiThread {
                if (
                    !isFinishing &&
                    !isDestroyed &&
                    currentLesson == lesson
                ) {
                    onResult(
                        jpgBmp,
                        "$lesson-0.jpg"
                    )
                }
            }
        }
    }

    private fun refreshCurrentLesson() {

        val lessonToRefresh = currentLesson

        audio.stopAudio()

        status.text = "Suuraalee boqonnaa $lessonToRefresh haaromsaa..."

        Toast.makeText(
            this,
            "Suuraalee boqonnaa $lessonToRefresh haaromsaa...",
            Toast.LENGTH_SHORT
        ).show()

        showLesson(
            lessonToRefresh,
            true
        )
    }

    private fun refreshCurrentAudio() {

        val path = audio.currentAudio

        if (path.isEmpty()) {

            Toast.makeText(
                this,
                "Dura sagalee tokko taphachiisi",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        Toast.makeText(
            this,
            "Sagalee haaromsaa...",
            Toast.LENGTH_SHORT
        ).show()

        audio.refreshAudio(
            path,
            status
        )
    }

    private fun showLesson(
        lesson: Int,
        forceRefresh: Boolean = false
    ) {

        clearActiveRing()

        activeHeaderDialog?.dismiss()
        activeHeaderDialog = null

        val safeLesson = lesson.coerceIn(1, 17)

        currentLesson = safeLesson

        audio.stopAudio()

        val root = ui.baseLayout()

        val header = LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER

            setPadding(
                ui.dp(8),
                ui.dp(6),
                ui.dp(8),
                ui.dp(6)
            )

            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.rgb(4, 39, 26),
                    Color.rgb(8, 58, 38)
                )
            ).apply {
                cornerRadius = ui.dp(18).toFloat()
                setStroke(
                    ui.dp(2),
                    Color.rgb(255, 210, 63)
                )
            }

            elevation = ui.dp(5).toFloat()
            clipToOutline = true
        }

        var loadedBitmap: Bitmap? = null
        var loadedFileName = "$safeLesson-0.png"

        val headerImageView = ImageView(this).apply {

            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER

            isClickable = true
            isFocusable = true

            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = ui.dp(10).toFloat()
                setStroke(
                    ui.dp(2),
                    Color.rgb(255, 210, 63)
                )
            }

            clipToOutline = true
            elevation = ui.dp(3).toFloat()

            setOnClickListener { view ->

                showRotatingRingOnTarget(
                    targetView = view,
                    strokeColor = ringColor,
                    durationMs = 1400L,
                    cornerRadiusPx = ui.dp(10).toFloat()
                )

                audio.playForImage(
                    currentLesson,
                    loadedFileName,
                    status
                )

                showHeaderZoomDialog(
                    loadedBitmap,
                    loadedFileName,
                    view
                )
            }
        }

        loadHeaderBitmapFromGithub(
            safeLesson,
            { bmp, fileName ->

                loadedBitmap = bmp
                loadedFileName = fileName

                if (bmp != null) {
                    headerImageView.setImageBitmap(bmp)
                }
            },
            forceRefresh
        )

        header.addView(
            headerImageView,
            LinearLayout.LayoutParams(
                -1,
                ui.dp(135)
            ).apply {
                topMargin = ui.dp(2)
                bottomMargin = ui.dp(2)
            }
        )

        root.addView(
            header,
            LinearLayout.LayoutParams(
                -1,
                -2
            ).apply {
                bottomMargin = ui.dp(6)
            }
        )

        status = TextView(this).apply {

            text = if (forceRefresh) {
                "Boqonnaa $safeLesson / 17 — Suuraalee haaromsaa..."
            } else {
                "Boqonnaa $safeLesson / 17 — Suuraa tuqi sagalee dhageessuuf"
            }

            textSize = 12f
            setTextColor(green)
            gravity = Gravity.CENTER

            setPadding(
                ui.dp(5),
                ui.dp(5),
                ui.dp(5),
                ui.dp(5)
            )

            background = ui.rounded(
                Color.rgb(239, 235, 218),
                10
            )
        }

        root.addView(
            status,
            LinearLayout.LayoutParams(
                -1,
                -2
            ).apply {
                bottomMargin = ui.dp(6)
            }
        )

        val scroll = ScrollView(this)

        val grid = imageManager.createGrid(
            safeLesson,

            onImageClick = { file: String ->
                audio.playForImage(
                    safeLesson,
                    file,
                    status
                )
            },

            onImageLongClick = { path: String, file: String ->
                imageManager.showImageZoom(
                    path,
                    file
                )
            },

            forceRefresh = forceRefresh
        )

        scroll.addView(grid)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                -1,
                0,
                1f
            )
        )

        // Controls

        val controls = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL

            setPadding(
                0,
                ui.dp(6),
                0,
                0
            )
        }

        val refreshBtn = ui.makeButton(
            "🔄",
            gold,
            green
        )

        refreshBtn.setOnClickListener {
            refreshCurrentLesson()
        }

        val refreshAudioBtn = ui.makeButton(
            "🎵",
            green,
            gold
        )

        refreshAudioBtn.setOnClickListener {
            refreshCurrentAudio()
        }

        val prevBtn = ui.makeButton(
            "⏪️",
            green,
            gold
        )

        prevBtn.setOnClickListener {

            if (currentLesson > 1) {
                showLesson(currentLesson - 1)
            } else {

                Toast.makeText(
                    this,
                    "Boqonnaa jalqabaarra jirta",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val backBtn = ui.makeButton(
            "⤵️",
            green,
            gold
        )

        backBtn.setOnClickListener {

            resetHeaderState(headerImageView)

            audio.stopAudio()

            finish()
        }

        val playBtn = ui.makeButton(
            "▶️",
            green,
            gold
        )

        playBtn.setOnClickListener {

            if (audio.currentAudio.isNotEmpty()) {

                audio.playAudio(
                    audio.currentAudio,
                    status
                )

            } else {

                ioExecutor.execute {

                    val first = repository
                        .getImageFiles(currentLesson)
                        .firstOrNull { file ->
                            val stem = file.substringAfterLast('/').substringBeforeLast('.')
                            !stem.endsWith("-0")
                        }
                        ?: repository.getImageFiles(currentLesson).firstOrNull()

                    if (first != null) {

                        runOnUiThread {

                            if (
                                !isFinishing &&
                                !isDestroyed
                            ) {

                                audio.playForImage(
                                    currentLesson,
                                    first,
                                    status
                                )
                            }
                        }
                    } else {

                        runOnUiThread {

                            Toast.makeText(
                                this,
                                "Suuraa ykn sagalee hin argamne",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }

        val stopBtn = ui.makeButton(
            "⏹",
            green,
            gold
        )

        stopBtn.setOnClickListener {

            resetHeaderState(headerImageView)

            audio.stopAudio()

            status.text = "Sagaleen dhaabbateera"
        }

        val replayBtn = ui.makeButton(
            "🔄",
            gold,
            green
        )

        replayBtn.setOnClickListener {
            audio.replay(status)
        }

        val nextBtn = ui.makeButton(
            "⏩️",
            green,
            gold
        )

        nextBtn.setOnClickListener {

            if (currentLesson < 17) {
                showLesson(currentLesson + 1)
            } else {

                Toast.makeText(
                    this,
                    "Kun boqonnaa dhumaati",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        controls.addView(
            refreshBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            refreshAudioBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            prevBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            backBtn,
            LinearLayout.LayoutParams(
                ui.dp(40),
                ui.dp(44)
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            playBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            stopBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            replayBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            ).apply {
                rightMargin = ui.dp(3)
            }
        )

        controls.addView(
            nextBtn,
            LinearLayout.LayoutParams(
                0,
                ui.dp(44),
                1f
            )
        )

        root.addView(controls)

        setContentView(root)

        animateLessonEntrance(
            header,
            scroll,
            controls
        )
    }

    override fun onStop() {

        clearActiveRing()

        activeHeaderDialog?.dismiss()
        activeHeaderDialog = null

        audio.stopAudio()

        super.onStop()
    }

    override fun onDestroy() {

        clearActiveRing()

        activeHeaderDialog?.dismiss()
        activeHeaderDialog = null

        imageManager.release()
        audio.release()

        ioExecutor.shutdownNow()

        super.onDestroy()
    }
}