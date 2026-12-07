package com.halaalradio.app.prayer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

object AzaanHomeScreen {

    fun openScreen(
        context: Context,
        setContentView: (View) -> Unit,
        onBackClick: () -> Unit = {}
    ) {
        if (context is Activity) {
            applyFullScreen(context)
        }
        setContentView(
            buildView(
                context = context,
                onBackClick = {
                    if (context is Activity) {
                        restoreSystemBars(context)
                    }
                    onBackClick()
                },
                onOpenAdhanPlayer = { ctx -> openAdhanPlayer(ctx) },
                onStartAdhanService = { ctx -> startAdhanService(ctx) },
                onStopAdhanService = { ctx -> stopAdhanService(ctx) }
            )
        )
    }

    fun openFullScreen(
        activity: Activity,
        onBackClick: () -> Unit = { activity.finish() }
    ) {
        applyFullScreen(activity)
        val view = buildView(
            context = activity,
            onBackClick = {
                restoreSystemBars(activity)
                onBackClick()
            },
            onOpenAdhanPlayer = { ctx -> openAdhanPlayer(ctx) },
            onStartAdhanService = { ctx -> startAdhanService(ctx) },
            onStopAdhanService = { ctx -> stopAdhanService(ctx) }
        )
        activity.setContentView(
            view,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    fun applyFullScreen(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.window.setDecorFitsSystemWindows(false)
            activity.window.insetsController?.apply {
                hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            activity.window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    fun restoreSystemBars(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.window.setDecorFitsSystemWindows(true)
            activity.window.insetsController?.show(
                WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
            )
        } else {
            @Suppress("DEPRECATION")
            activity.window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    fun buildView(
        context: Context,
        onBackClick: () -> Unit = {},
        onOpenAdhanPlayer: (Context) -> Unit = { openAdhanPlayer(it) },
        onStartAdhanService: (Context) -> Unit = { startAdhanService(it) },
        onStopAdhanService: (Context) -> Unit = { stopAdhanService(it) }
    ): View {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val bgColor = Color.rgb(3, 43, 29)
        val cardColor = Color.rgb(8, 72, 48)
        val accentColor = Color.rgb(212, 175, 55)
        val textColor = Color.WHITE
        val secondaryColor = Color.rgb(190, 205, 194)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(bgColor)
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }

        // Top Bar
        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(14))
        }

        val tvTitle = TextView(context).apply {
            text = "🕌 Azaana"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor)
        }

        val btnClose = Button(context).apply {
            text = "✕ Cufi"
            textSize = 12f
            isAllCaps = false
            minWidth = 0
            minimumWidth = 0
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.rgb(145, 35, 35))
                cornerRadius = dp(10).toFloat()
            }
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { onBackClick() }
        }

        topBar.addView(tvTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        topBar.addView(btnClose)
        root.addView(topBar)

        val scroll = ScrollView(context).apply {
            isFillViewport = true
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Main Card
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(cardColor)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1).coerceAtLeast(1), accentColor)
            }
            setPadding(dp(16), dp(18), dp(16), dp(18))
        }

        val tvSubtitle = TextView(context).apply {
            text = "Tajaajila Azaanaa fi Sagantaa Salaataa"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(accentColor)
        }

        val tvDesc = TextView(context).apply {
            text = "Fuula tajaajila Azaanaa banuuf ykn tajaajila sagalee Azaanaa jalqabuuf/dhaabuuf filannoowwan armaan gadii fayyadami."
            textSize = 13.5f
            setTextColor(secondaryColor)
            setPadding(0, dp(8), 0, dp(16))
        }

        fun makeActionButton(label: String, fillColor: Int, strokeColor: Int): Button {
            return Button(context).apply {
                text = label
                textSize = 14f
                isAllCaps = false
                minHeight = dp(48)
                setTextColor(Color.WHITE)
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(fillColor)
                    cornerRadius = dp(12).toFloat()
                    setStroke((1.5f * density).toInt().coerceAtLeast(1), strokeColor)
                }
                setPadding(dp(12), dp(10), dp(12), dp(10))
            }
        }

        val btnOpenPlayer = makeActionButton(
            label = "▶ Fuula Tajaajila Azaanaa Banuu",
            fillColor = Color.rgb(24, 116, 98),
            strokeColor = accentColor
        ).apply {
            setOnClickListener { onOpenAdhanPlayer(context) }
        }

        val btnStartService = makeActionButton(
            label = "🔊 Tajaajila Azaanaa Jalqabsiisi",
            fillColor = Color.rgb(18, 86, 60),
            strokeColor = accentColor
        ).apply {
            setOnClickListener { onStartAdhanService(context) }
        }

        val btnStopService = makeActionButton(
            label = "⏹ Tajaajila Azaanaa Dhaabi",
            fillColor = Color.rgb(90, 32, 32),
            strokeColor = Color.rgb(200, 90, 90)
        ).apply {
            setOnClickListener { onStopAdhanService(context) }
        }

        val lpFull = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        card.addView(tvSubtitle, lpFull)
        card.addView(tvDesc, lpFull)
        card.addView(btnOpenPlayer, lpFull)
        card.addView(
            btnStartService,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )
        card.addView(
            btnStopService,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )

        content.addView(card, lpFull)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        return root
    }

    fun openAdhanPlayer(context: Context) {
        try {
            val intent = Intent(context, AdhanPlayerActivity::class.java)
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Fuula Azaanaa banuu hin dandeenye: ${e.localizedMessage ?: "Dogoggora"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun startAdhanService(context: Context) {
        try {
            val intent = Intent(context, AdhanService::class.java)
            context.startService(intent)
            Toast.makeText(context, "Tajaajilli Azaanaa jalqabeera", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Tajaajila Azaanaa jalqabuu hin dandeenye: ${e.localizedMessage ?: "Dogoggora"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun stopAdhanService(context: Context) {
        try {
            val intent = Intent(context, AdhanService::class.java)
            context.stopService(intent)
            Toast.makeText(context, "Tajaajilli Azaanaa dhaabbateera", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "Tajaajila Azaanaa dhaabuu hin dandeenye: ${e.localizedMessage ?: "Dogoggora"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
