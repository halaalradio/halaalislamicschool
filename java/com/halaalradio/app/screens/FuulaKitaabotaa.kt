
package com.halaalradio.app.screens

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.halaalradio.app.quran.ArabicMushafActivity

data class KitaabaItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val cardBgColor: Int,
    val accentColor: Int,
    val logoAssetName: String,
    val surah: Int = 1,
    val ayah: Int = 1
)

object FuulaKitaabotaa {

    private val bgCream = Color.parseColor("#FAF6EE")
    private val emeraldDark = Color.parseColor("#083D27")
    private val emeraldMid = Color.parseColor("#146341")
    private val goldAccent = Color.parseColor("#D4AF37")
    private val goldLight = Color.parseColor("#F6E5A8")

    private val kitaabaList = mutableListOf<KitaabaItem>()

    fun createView(
        context: Context,
        initialSurah: Int = 1,
        initialAyah: Int = 1,
        onBackClick: (() -> Unit)? = null
    ): View {

        val safeSurah = initialSurah.coerceIn(1, 114)
        val safeAyah = initialAyah.coerceAtLeast(1)

        kitaabaList.clear()
        kitaabaList.addAll(
            getInitialBooks(safeSurah, safeAyah)
        )

        // ROOT LAYOUT

        val rootLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(bgCream)

            setPadding(
                dp(context, 12),
                dp(context, 16),
                dp(context, 12),
                dp(context, 16)
            )
        }

        // 1. RGB HEADER

        val animatedHeader =
            createAnimatedHeaderBanner(context)

        rootLayout.addView(animatedHeader)

        // 2. WELCOME BANNER

        val glossy3DWelcome =
            create3DGlossyWelcomeBanner(context)

        rootLayout.addView(glossy3DWelcome)

        // 3. BOOKS SCROLL VIEW

        val booksScrollView = ScrollView(context).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
        }

        val scrollContent = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL

            setPadding(
                0,
                0,
                0,
                dp(context, 12)
            )
        }

        // 4. THREE BOOK CARDS

        val kitaabaGridView = GridView(context).apply {

            numColumns = 3

            horizontalSpacing = dp(context, 8)
            verticalSpacing = dp(context, 10)

            stretchMode = GridView.STRETCH_COLUMN_WIDTH

            isScrollContainer = false

            setPadding(
                0,
                dp(context, 14),
                0,
                0
            )
        }

        val gridHeight =
            dp(context, 156)

        val adapter = KitaabaGridAdapter(
            context,
            kitaabaList
        ) { clickedView, item ->

            triggerCardBorderAnimation(clickedView) {

                openBook(
                    context = context,
                    bookKey = item.key,
                    surah = item.surah,
                    ayah = item.ayah,
                    bookTitle = item.title
                )
            }
        }

        kitaabaGridView.adapter = adapter

        scrollContent.addView(
            kitaabaGridView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                gridHeight
            )
        )

        // 5. DOWNLOAD SECTION REMOVED

        // 6. BACK BUTTON

        scrollContent.addView(
            createBottomFooterBar(
                context,
                onBackClick
            )
        )

        booksScrollView.addView(scrollContent)

        rootLayout.addView(
            booksScrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // 7. ANIMATIONS

        rootLayout.post {

            start3DWelcomeAnimation(
                glossy3DWelcome
            )

            startHeaderRGBOrbitAnimation(
                animatedHeader
            )
        }

        return rootLayout
    }

    // =====================================================
    // LOAD LOGOS FROM ASSETS
    // =====================================================

    private fun loadBookLogo(
        context: Context,
        assetName: String
    ): android.graphics.Bitmap? {

        return try {

            context.assets.open(
                "fuula_kitaabaa_icon/$assetName"
            ).use { stream ->

                BitmapFactory.decodeStream(stream)
            }

        } catch (e: Exception) {

            e.printStackTrace()
            null
        }
    }

    // =====================================================
    // RGB HEADER
    // =====================================================

    private fun createAnimatedHeaderBanner(
        context: Context
    ): OrbitGlowContainer {

        val innerContent = LinearLayout(context).apply {

            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER

            setPadding(
                dp(context, 18),
                dp(context, 20),
                dp(context, 18),
                dp(context, 20)
            )

            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    Color.parseColor("#052E1B"),
                    Color.parseColor("#08734A"),
                    Color.parseColor("#052E1B")
                )
            ).apply {
                cornerRadius = dp(context, 22).toFloat()
            }

            addView(TextView(context).apply {

                text = "📚 KITAABOTA ISLAAMAA"

                textSize = 21f

                setTypeface(
                    typeface,
                    Typeface.BOLD
                )

                setTextColor(Color.WHITE)

                gravity = Gravity.CENTER

                setShadowLayer(
                    12f,
                    0f,
                    3f,
                    Color.parseColor("#FFFFD700")
                )
            })

            addView(TextView(context).apply {

                text =
                    "Kitaabota Islaamaa bebbeekkammoo dubbisaafi barumsaaf filataman baayyee as keessaa ni argattu. Dubbisa gaarii!"

                textSize = 14f

                setTypeface(
                    typeface,
                    Typeface.BOLD
                )

                setTextColor(
                    Color.parseColor("#FFFFE6A0")
                )

                gravity = Gravity.CENTER

                setLineSpacing(
                    dp(context, 4).toFloat(),
                    1.15f
                )

                setPadding(
                    0,
                    dp(context, 10),
                    0,
                    0
                )

                setShadowLayer(
                    5f,
                    0f,
                    2f,
                    Color.BLACK
                )
            })
        }

        return OrbitGlowContainer(
            context,
            dp(context, 6).toFloat(),
            dp(context, 22).toFloat()
        ).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            setPadding(
                dp(context, 7),
                dp(context, 7),
                dp(context, 7),
                dp(context, 7)
            )

            addView(
                innerContent,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    private fun startHeaderRGBOrbitAnimation(
        container: OrbitGlowContainer
    ) {

        ValueAnimator.ofFloat(0f, 360f).apply {

            duration = 1800L

            repeatCount = ValueAnimator.INFINITE

            repeatMode = ValueAnimator.RESTART

            interpolator = LinearInterpolator()

            addUpdateListener { animation ->

                container.sweepAngle =
                    animation.animatedValue as Float

                container.invalidate()
            }

            start()
        }
    }

    // =====================================================
    // WELCOME BANNER
    // =====================================================

    private fun create3DGlossyWelcomeBanner(
        context: Context
    ): FrameLayout {

        val card = FrameLayout(context).apply {

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, 10)
            }

            setPadding(
                dp(context, 16),
                dp(context, 18),
                dp(context, 16),
                dp(context, 18)
            )

            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#0B4F33"),
                    Color.parseColor("#062B1B")
                )
            ).apply {

                cornerRadius = dp(context, 14).toFloat()

                setStroke(
                    dp(context, 2),
                    goldAccent
                )
            }

            elevation = dp(context, 8).toFloat()
        }

        val glossOverlay = View(context).apply {

            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(context, 30)
            ).apply {
                gravity = Gravity.TOP
            }

            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#4DFFFFFF"),
                    Color.parseColor("#00FFFFFF")
                )
            ).apply {
                cornerRadius = dp(context, 12).toFloat()
            }
        }

        val text3D = TextView(context).apply {

            tag = "welcome_3d_text"

            text =
                "Baga nagayaan gara fuula kitaabota islaamaatti dhuftan"

            textSize = 18f

            setTypeface(
                typeface,
                Typeface.BOLD
            )

            gravity = Gravity.CENTER

            setLineSpacing(
                dp(context, 4).toFloat(),
                1.2f
            )

            setShadowLayer(
                9f,
                0f,
                6f,
                Color.parseColor("#D9000000")
            )

            alpha = 0f

            scaleX = 0.88f
            scaleY = 0.88f

            translationY = -dp(context, 16).toFloat()
        }

        text3D.post {

            val width = text3D.width.toFloat().coerceAtLeast(1f)
            val height = text3D.height.toFloat().coerceAtLeast(1f)

            text3D.paint.shader = LinearGradient(
                0f,
                0f,
                width,
                height,
                intArrayOf(
                    Color.parseColor("#FFFFFF"),
                    Color.parseColor("#FFE58F"),
                    Color.parseColor("#FFD166"),
                    Color.parseColor("#FFF8DC")
                ),
                floatArrayOf(
                    0f,
                    0.35f,
                    0.7f,
                    1f
                ),
                Shader.TileMode.CLAMP
            )

            text3D.invalidate()
        }

        card.addView(glossOverlay)

        card.addView(
            text3D,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
            }
        )

        return card
    }

    private fun start3DWelcomeAnimation(
        banner: FrameLayout
    ) {

        val target =
            banner.findViewWithTag<TextView>("welcome_3d_text")
                ?: return

        val fadeIn = ObjectAnimator.ofFloat(
            target,
            "alpha",
            0f,
            1f
        ).apply {
            duration = 750L
            interpolator = DecelerateInterpolator()
        }

        val moveDown = ObjectAnimator.ofFloat(
            target,
            "translationY",
            target.translationY,
            0f
        ).apply {
            duration = 800L
            interpolator = DecelerateInterpolator()
        }

        val zoomX = ObjectAnimator.ofFloat(
            target,
            "scaleX",
            0.88f,
            1.04f,
            1.0f
        ).apply {
            duration = 900L
            interpolator = DecelerateInterpolator()
        }

        val zoomY = ObjectAnimator.ofFloat(
            target,
            "scaleY",
            0.88f,
            1.04f,
            1.0f
        ).apply {
            duration = 900L
            interpolator = DecelerateInterpolator()
        }

        AnimatorSet().apply {

            playTogether(
                fadeIn,
                moveDown,
                zoomX,
                zoomY
            )

            start()
        }
    }

    // =====================================================
    // BOOKS DATA
    // =====================================================

    private fun getInitialBooks(
        surah: Int,
        ayah: Int
    ): List<KitaabaItem> {

        return listOf(

            KitaabaItem(
                key = "quran_book",
                title = "1. Quraana\nguutuu",
                subtitle = "القرآن",
                cardBgColor = Color.parseColor("#1B5E20"),
                accentColor = goldAccent,
                logoAssetName = "logo_quraana.png",
                surah = surah,
                ayah = ayah
            ),

            KitaabaItem(
                key = "tafsir_book",
                title = "2. Tafsiira\nOromoo",
                subtitle = "التفسير",
                cardBgColor = Color.parseColor("#0F4C5C"),
                accentColor = goldAccent,
                logoAssetName = "logo_tafsiira.png",
                surah = surah,
                ayah = ayah
            ),

            KitaabaItem(
                key = "nuuraaniyyaa_book",
                title = "3. Nuuraa-\nniyyaa",
                subtitle = "النورانية",
                cardBgColor = Color.parseColor("#7C5A0B"),
                accentColor = goldAccent,
                logoAssetName = "logo_nuuraaniyyaa.png"
            )
        )
    }

    // =====================================================
    // GRID ADAPTER
    // =====================================================

    private class KitaabaGridAdapter(
        private val context: Context,
        private val items: List<KitaabaItem>,
        private val onItemClick: (View, KitaabaItem) -> Unit
    ) : BaseAdapter() {

        override fun getCount(): Int = items.size

        override fun getItem(position: Int): KitaabaItem =
            items[position]

        override fun getItemId(position: Int): Long =
            position.toLong()

        override fun getView(
            position: Int,
            convertView: View?,
            parent: ViewGroup?
        ): View {

            val item = items[position]

            return createCleanBookCard(
                context = context,
                title = item.title,
                subtitle = item.subtitle,
                cardBgColor = item.cardBgColor,
                accentColor = item.accentColor,
                logoAssetName = item.logoAssetName
            ).apply {

                setOnClickListener { view ->
                    onItemClick(view, item)
                }
            }
        }
    }

    // =====================================================
    // BOOK CARD WITH ASSET LOGO
    // =====================================================

    private fun createCleanBookCard(
        context: Context,
        title: String,
        subtitle: String,
        cardBgColor: Int,
        accentColor: Int,
        logoAssetName: String
    ): FrameLayout {

        val radius = dp(context, 14).toFloat()

        return FrameLayout(context).apply {

            isClickable = true
            isFocusable = true

            val content = LinearLayout(context).apply {

                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER

                setPadding(
                    dp(context, 5),
                    dp(context, 5),
                    dp(context, 5),
                    dp(context, 5)
                )

                background = GradientDrawable().apply {

                    setColor(cardBgColor)

                    cornerRadius = radius

                    setStroke(
                        dp(context, 1),
                        accentColor
                    )
                }

                elevation = dp(context, 4).toFloat()

                // LOGO

                val logo = ImageView(context).apply {

                    val bitmap = loadBookLogo(
                        context,
                        logoAssetName
                    )

                    if (bitmap != null) {
                        setImageBitmap(bitmap)
                    } else {
                        setImageResource(
                            android.R.drawable.ic_menu_report_image
                        )
                    }

                    scaleType = ImageView.ScaleType.FIT_CENTER

                    contentDescription =
                        title.replace("\n", " ")

                    adjustViewBounds = true
                }

                addView(
                    logo,
                    LinearLayout.LayoutParams(
                        dp(context, 55),
                        dp(context, 48)
                    )
                )

                // BOOK TITLE

                addView(TextView(context).apply {

                    text = title

                    textSize = 13f

                    setTypeface(
                        typeface,
                        Typeface.BOLD
                    )

                    setTextColor(Color.WHITE)

                    gravity = Gravity.CENTER

                    maxLines = 2
                })

                // ARABIC SUBTITLE

                addView(TextView(context).apply {

                    text = subtitle

                    textSize = 11.5f

                    setTextColor(goldLight)

                    gravity = Gravity.CENTER

                    maxLines = 1

                    setPadding(
                        0,
                        dp(context, 3),
                        0,
                        0
                    )
                })
            }

            val borderOverlay = DualBorderOverlayView(
                context = context,
                cornerRadius = radius,
                strokeWidthPx = dp(context, 2).toFloat()
            ).apply {
                tag = "dual_border_overlay"
            }

            addView(
                content,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )

            addView(
                borderOverlay,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    // =====================================================
    // CARD BORDER ANIMATION
    // =====================================================

    private fun triggerCardBorderAnimation(
        cardView: View,
        onFinished: () -> Unit
    ) {

        val overlay =
            cardView.findViewWithTag<DualBorderOverlayView>(
                "dual_border_overlay"
            )

        if (overlay == null) {
            onFinished()
            return
        }

        overlay.resetAndAnimate {

            Handler(Looper.getMainLooper()).postDelayed(
                {
                    onFinished()
                },
                120L
            )
        }
    }

    // =====================================================
    // FOOTER
    // =====================================================

    private fun createBottomFooterBar(
        context: Context,
        onBackClick: (() -> Unit)?
    ): LinearLayout {

        return LinearLayout(context).apply {

            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER

            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, 16)
            }

            setPadding(
                dp(context, 14),
                dp(context, 10),
                dp(context, 14),
                dp(context, 10)
            )

            background = GradientDrawable().apply {

                setColor(
                    Color.parseColor("#FFFDF9")
                )

                cornerRadius = dp(context, 12).toFloat()

                setStroke(
                    dp(context, 1),
                    Color.parseColor("#DEC882")
                )
            }

            addView(TextView(context).apply {

                text = "◀ Deebi'i"

                textSize = 13f

                setTypeface(
                    typeface,
                    Typeface.BOLD
                )

                setTextColor(emeraldDark)

                gravity = Gravity.CENTER

                setPadding(
                    dp(context, 12),
                    dp(context, 4),
                    dp(context, 12),
                    dp(context, 4)
                )

                setOnClickListener {

                    when {

                        onBackClick != null ->
                            onBackClick()

                        context is ComponentActivity ->
                            context.onBackPressedDispatcher
                                .onBackPressed()

                        context is Activity ->
                            context.finish()
                    }
                }
            })
        }
    }

    // =====================================================
    // OPEN BOOKS
    // =====================================================

    fun openBook(
        context: Context,
        bookKey: String,
        surah: Int = 1,
        ayah: Int = 1,
        bookTitle: String = ""
    ) {

        when (bookKey) {

            "quran_book" ->
                openFullQuran(context, surah, ayah)

            "tafsir_book" ->
                openOromoTafsir(context, surah, ayah)

            "nuuraaniyyaa_book" ->
                openNuuraaniyyaa(context)

            else -> {

                val cleanTitle =
                    bookTitle.replace("\n", " ")

                Toast.makeText(
                    context,
                    "$cleanTitle qophaa'aa jira.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun openFullQuran(
        context: Context,
        surah: Int = 1,
        ayah: Int = 1
    ) {

        val intent = Intent(
            context,
            ArabicMushafActivity::class.java
        ).apply {

            putExtra(
                "extra_surah",
                surah.coerceIn(1, 114)
            )

            putExtra(
                "extra_ayah",
                ayah.coerceAtLeast(1)
            )

            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

        context.startActivity(intent)
    }

    fun openOromoTafsir(
        context: Context,
        surah: Int = 1,
        ayah: Int = 1
    ) {

        val targetClass = resolveClass(
            listOf(
                "com.halaalradio.app.quran.TafsirActivity",
                "com.halaalradio.app.quran.OromoTafsirActivity",
                "com.halaalradio.app.quran.TafsiiraActivity"
            )
        )

        if (targetClass != null) {

            val intent = Intent(
                context,
                targetClass
            ).apply {

                putExtra(
                    "extra_surah",
                    surah.coerceIn(1, 114)
                )

                putExtra(
                    "extra_ayah",
                    ayah.coerceAtLeast(1)
                )

                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            context.startActivity(intent)

        } else {

            Toast.makeText(
                context,
                "Kutaa Tafsiira afaan oromoo qophaa'aa jira.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun openNuuraaniyyaa(context: Context) {

        try {

            val baafataClazz = Class.forName(
                "com.halaalradio.app.nuuraaniyyaa.com.BaafataNuuraaniyyaa"
            )

            val showMethod = baafataClazz.methods.firstOrNull {
                it.name == "showOnScreen"
            }

            if (showMethod != null && context is Activity) {

                showMethod.invoke(
                    null,
                    context,
                    { showOnScreen(context) }
                )

                return
            }

        } catch (_: Exception) {
        }

        val targetClass = resolveClass(
            listOf(
                "com.halaal.nuuraaniyyah.LessonActivity",
                "com.halaalradio.app.quran.LessonActivity"
            )
        )

        if (targetClass != null) {

            val intent = Intent(
                context,
                targetClass
            ).apply {

                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }

            context.startActivity(intent)

        } else {

            Toast.makeText(
                context,
                "Kutaa Nuuraaniyyaa qophaa'aa jira.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun resolveClass(
        candidates: List<String>
    ): Class<*>? {

        for (className in candidates) {

            try {
                return Class.forName(className)

            } catch (_: ClassNotFoundException) {
            } catch (_: Exception) {
            }
        }

        return null
    }

    // =====================================================
    // RGB HEADER CONTAINER
    // =====================================================

    private class OrbitGlowContainer(
        context: Context,
        private val strokeWidth: Float,
        private val cornerRadius: Float
    ) : FrameLayout(context) {

        var sweepAngle: Float = 0f

        private val glowPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            style = Paint.Style.STROKE
            strokeWidth = strokeWidth * 2.5f
            strokeCap = Paint.Cap.ROUND
        }

        private val borderPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            style = Paint.Style.STROKE
            strokeWidth = strokeWidth
            strokeCap = Paint.Cap.ROUND
        }

        private val brightPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            style = Paint.Style.STROKE
            strokeWidth = strokeWidth * 0.65f
            strokeCap = Paint.Cap.ROUND
        }

        private val rect = RectF()
        private val shaderMatrix = Matrix()

        init {

            setLayerType(
                View.LAYER_TYPE_SOFTWARE,
                null
            )

            clipChildren = false
            clipToPadding = false
        }

        override fun dispatchDraw(canvas: Canvas) {

            super.dispatchDraw(canvas)

            val inset = strokeWidth * 1.7f

            rect.set(
                inset,
                inset,
                width - inset,
                height - inset
            )

            val cx = width / 2f
            val cy = height / 2f

            val colors = intArrayOf(
                Color.parseColor("#FFFF005D"),
                Color.parseColor("#FFFF7A00"),
                Color.parseColor("#FFFFFF00"),
                Color.parseColor("#FF00FF88"),
                Color.parseColor("#FF00E5FF"),
                Color.parseColor("#FF304FFE"),
                Color.parseColor("#FFB000FF"),
                Color.parseColor("#FFFF00C8"),
                Color.parseColor("#FFFF005D")
            )

            val positions = floatArrayOf(
                0f,
                0.12f,
                0.24f,
                0.36f,
                0.48f,
                0.60f,
                0.72f,
                0.86f,
                1f
            )

            shaderMatrix.setRotate(
                sweepAngle,
                cx,
                cy
            )

            val shader = SweepGradient(
                cx,
                cy,
                colors,
                positions
            ).apply {
                setLocalMatrix(shaderMatrix)
            }

            glowPaint.shader = shader

            glowPaint.setShadowLayer(
                strokeWidth * 3.5f,
                0f,
                0f,
                Color.WHITE
            )

            canvas.drawRoundRect(
                rect,
                cornerRadius,
                cornerRadius,
                glowPaint
            )

            glowPaint.clearShadowLayer()

            borderPaint.shader = shader

            canvas.drawRoundRect(
                rect,
                cornerRadius,
                cornerRadius,
                borderPaint
            )

            brightPaint.shader = shader

            canvas.drawRoundRect(
                rect,
                cornerRadius,
                cornerRadius,
                brightPaint
            )
        }
    }

    // =====================================================
    // DUAL BORDER OVERLAY
    // =====================================================

    private class DualBorderOverlayView(
        context: Context,
        private val cornerRadius: Float,
        private val strokeWidthPx: Float
    ) : View(context) {

        private var progress: Float = 0f
        private var isAnimating: Boolean = false

        private val beforePaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            color = Color.parseColor("#FFE58F")
            strokeCap = Paint.Cap.ROUND
        }

        private val afterPaint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            style = Paint.Style.STROKE
            strokeWidth = strokeWidthPx
            color = Color.parseColor("#00F5D4")
            strokeCap = Paint.Cap.ROUND
        }

        fun resetAndAnimate(
            onEnd: () -> Unit
        ) {

            progress = 0f
            isAnimating = true

            invalidate()

            ValueAnimator.ofFloat(
                0f,
                1f
            ).apply {

                duration = 650L

                interpolator = LinearInterpolator()

                addUpdateListener { anim ->

                    progress =
                        anim.animatedValue as Float

                    invalidate()
                }

                addListener(
                    object : android.animation.AnimatorListenerAdapter() {

                        override fun onAnimationEnd(
                            animation: android.animation.Animator
                        ) {

                            isAnimating = false
                            progress = 0f

                            invalidate()

                            onEnd()
                        }
                    }
                )

                start()
            }
        }

        override fun onDraw(canvas: Canvas) {

            super.onDraw(canvas)

            if (!isAnimating || progress <= 0f) {
                return
            }

            val w = width.toFloat()
            val h = height.toFloat()

            val inset = strokeWidthPx / 2f

            if (progress <= 0.5f) {

                val t = progress / 0.5f

                canvas.drawLine(
                    inset,
                    inset,
                    inset + (w - strokeWidthPx) * t,
                    inset,
                    beforePaint
                )

            } else {

                val t = (progress - 0.5f) / 0.5f

                canvas.drawLine(
                    inset,
                    inset,
                    w - inset,
                    inset,
                    beforePaint
                )

                canvas.drawLine(
                    w - inset,
                    inset,
                    w - inset,
                    inset + (h - strokeWidthPx) * t,
                    beforePaint
                )
            }

            if (progress <= 0.5f) {

                val t = progress / 0.5f

                canvas.drawLine(
                    inset,
                    inset,
                    inset,
                    inset + (h - strokeWidthPx) * t,
                    afterPaint
                )

            } else {

                val t = (progress - 0.5f) / 0.5f

                canvas.drawLine(
                    inset,
                    inset,
                    inset,
                    h - inset,
                    afterPaint
                )

                canvas.drawLine(
                    inset,
                    h - inset,
                    inset + (w - strokeWidthPx) * t,
                    h - inset,
                    afterPaint
                )
            }
        }
    }

    // =====================================================
    // SHOW SCREEN
    // =====================================================

    fun showOnScreen(
        activity: Activity,
        initialSurah: Int = 1,
        initialAyah: Int = 1,
        onBackClick: (() -> Unit)? = null
    ): View {

        val view = createView(
            context = activity,
            initialSurah = initialSurah,
            initialAyah = initialAyah,
            onBackClick = onBackClick
        )

        activity.setContentView(view)

        return view
    }

    fun openBooksScreen(
        activity: Activity,
        initialSurah: Int = 1,
        initialAyah: Int = 1,
        onBackClick: (() -> Unit)? = null
    ): View {

        return showOnScreen(
            activity = activity,
            initialSurah = initialSurah,
            initialAyah = initialAyah,
            onBackClick = onBackClick
        )
    }

    // =====================================================
    // DP
    // =====================================================

    private fun dp(
        context: Context,
        value: Int
    ): Int {

        return (
            value *
            context.resources.displayMetrics.density
        ).toInt()
    }
}
