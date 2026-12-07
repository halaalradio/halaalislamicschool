package com.halaalradio.app.screens.home.lessons

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class FullScreenLessonDialog(
    private val context: Context,
    private val folderGrid: GridLayout
) {

    private var dialog: Dialog? = null
    private var lessonContentDialog: Dialog? = null

    private var originalParent: ViewGroup? = null
    private var originalIndex = -1
    private var originalLayoutParams: ViewGroup.LayoutParams? = null

    private val originalTileHeights = mutableListOf<Int>()
    private val originalTileClickListeners = mutableListOf<View.OnClickListener?>()

    private val darkGreen = Color.rgb(0, 61, 38)
    private val midGreen = Color.rgb(0, 105, 61)
    private val lightGreen = Color.rgb(0, 145, 78)
    private val gold = Color.rgb(255, 218, 55)
    private val cream = Color.rgb(255, 249, 224)

    // =============================================
    // SHOW FULL SCREEN DIALOG
    // =============================================

    fun show(
        lessonContents: Map<String, String> = emptyMap()
    ) {

        if (dialog?.isShowing == true) return

        val newDialog = Dialog(context)
        dialog = newDialog

        // =========================================
        // MAIN BACKGROUND
        // =========================================

        val main = LinearLayout(context).apply {

            orientation = LinearLayout.VERTICAL

            gravity = Gravity.CENTER_HORIZONTAL

            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    darkGreen,
                    midGreen,
                    darkGreen
                )
            )

            setPadding(
                dp(12),
                dp(16),
                dp(12),
                dp(12)
            )
        }

        // =========================================
        // HEADER
        // =========================================

        val header = LinearLayout(context).apply {

            orientation = LinearLayout.HORIZONTAL

            gravity = Gravity.CENTER_VERTICAL

            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    lightGreen,
                    darkGreen
                )
            ).apply {

                cornerRadius = dp(16).toFloat()

                setStroke(
                    dp(1),
                    gold
                )
            }

            setPadding(
                dp(16),
                dp(14),
                dp(12),
                dp(14)
            )

            elevation = dp(5).toFloat()
        }

        val title = TextView(context).apply {

            text = "📚 BARNOOTA BARBAACHISOO"

            textSize = 18f

            setTextColor(gold)

            typeface = Typeface.DEFAULT_BOLD

            gravity = Gravity.CENTER_VERTICAL

            maxLines = 2
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(
                0,
                dp(48),
                1f
            )
        )

        // =========================================
        // CLOSE BUTTON
        // =========================================

        val closeButton = TextView(context).apply {

            text = "✕"

            textSize = 23f

            setTextColor(Color.WHITE)

            gravity = Gravity.CENTER

            background = GradientDrawable().apply {

                shape = GradientDrawable.OVAL

                setColor(
                    Color.rgb(160, 35, 35)
                )

                setStroke(
                    dp(1),
                    gold
                )
            }

            isClickable = true
            isFocusable = true

            contentDescription = "Cufi"

            layoutParams = LinearLayout.LayoutParams(
                dp(42),
                dp(42)
            ).apply {
                marginStart = dp(8)
            }

            setOnClickListener {
                newDialog.dismiss()
            }
        }

        header.addView(closeButton)

        main.addView(
            header,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {

                setMargins(
                    dp(12),
                    dp(12),
                    dp(12),
                    dp(10)
                )
            }
        )

        // =========================================
        // DESCRIPTION
        // =========================================

        val description = TextView(context).apply {

            text = "Barnoota Islaamaa keessaa isa barbaadde filadhu"

            textSize = 13f

            setTextColor(cream)

            gravity = Gravity.CENTER

            setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(14)
            )
        }

        main.addView(
            description,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        // =========================================
        // SCROLL VIEW
        // =========================================

        val scrollView = ScrollView(context).apply {

            isFillViewport = true

            isVerticalScrollBarEnabled = false

            overScrollMode = View.OVER_SCROLL_NEVER

            clipToPadding = false

            setPadding(
                dp(12),
                dp(8),
                dp(12),
                dp(16)
            )
        }

        // =========================================
        // SAVE ORIGINAL GRID POSITION & TILE STATES
        // =========================================

        saveOriginalPosition()

        originalTileHeights.clear()
        originalTileClickListeners.clear()

        for (i in 0 until folderGrid.childCount) {

            val tile = folderGrid.getChildAt(i)

            val params = tile.layoutParams

            originalTileHeights.add(
                params?.height ?: dp(68)
            )

            params?.height = dp(78)

            if (params != null) {
                tile.layoutParams = params
            }

            tile.alpha = 0f

            tile.scaleX = 0.92f

            tile.scaleY = 0.92f

            // Yeroo faayilli tuqame qofa qabiyyeen keessaa akka banamu godhi
            tile.isClickable = true
            tile.isFocusable = true
            tile.setOnClickListener {
                val lessonTitle = extractLessonTitle(tile, i)
                val bodyText = lessonContents[lessonTitle]
                    ?: lessonContents.entries.firstOrNull { (key, _) ->
                        lessonTitle.contains(key, ignoreCase = true) || key.contains(lessonTitle, ignoreCase = true)
                    }?.value
                    ?: "Qabiyyeen barnoota \"$lessonTitle\" asitti ni mul'ata."

                openLessonContent(lessonTitle, bodyText)
            }
        }

        // =========================================
        // SHOW GRID
        // =========================================

        folderGrid.visibility = View.VISIBLE

        folderGrid.alpha = 1f

        folderGrid.scaleX = 1f

        folderGrid.scaleY = 1f

        // =========================================
        // ADD GRID TO SCROLL VIEW
        // =========================================

        scrollView.addView(
            folderGrid,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        main.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // =========================================
        // FOOTER
        // =========================================

        val footer = TextView(context).apply {

            text = "☪ HALAAL RADIO FM"

            textSize = 13f

            setTextColor(gold)

            typeface = Typeface.DEFAULT_BOLD

            gravity = Gravity.CENTER

            setPadding(
                dp(12),
                dp(14),
                dp(12),
                dp(14)
            )
        }

        main.addView(
            footer,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        // =========================================
        // SET DIALOG CONTENT
        // =========================================

        newDialog.setContentView(main)

        // =========================================
        // RESTORE WHEN DIALOG CLOSES
        // =========================================

        newDialog.setOnDismissListener {

            lessonContentDialog?.dismiss()
            lessonContentDialog = null

            restoreOriginalPosition()

            if (dialog === newDialog) {
                dialog = null
            }
        }

        // =========================================
        // SHOW DIALOG
        // =========================================

        newDialog.show()

        newDialog.window?.apply {

            setBackgroundDrawableResource(
                android.R.color.transparent
            )

            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )

            addFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN
            )

            decorView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE

            attributes = attributes.apply {
                windowAnimations = android.R.style.Animation_Dialog
            }
        }

        // =========================================
        // OPEN ANIMATION
        // =========================================

        main.alpha = 0f

        main.translationY = dp(25).toFloat()

        main.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(250L)
            .start()

        // =========================================
        // TILE ANIMATION
        // =========================================

        for (i in 0 until folderGrid.childCount) {

            val tile = folderGrid.getChildAt(i)

            tile.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(250L)
                .setStartDelay(i * 35L)
                .start()
        }
    }

    // =============================================
    // OPEN LESSON CONTENT ONLY WHEN TILE IS CLICKED
    // =============================================

    private fun openLessonContent(
        lessonTitle: String,
        lessonBody: String
    ) {
        if (lessonContentDialog?.isShowing == true) {
            lessonContentDialog?.dismiss()
        }

        val contentDialog = Dialog(context)
        lessonContentDialog = contentDialog

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(darkGreen)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1.5f), gold)
            }
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvTitle = TextView(context).apply {
            text = lessonTitle
            textSize = 17f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 2
        }

        val btnClose = TextView(context).apply {
            text = "✕"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(160, 35, 35))
                setStroke(dp(1f), gold)
            }
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                marginStart = dp(10)
            }
            setOnClickListener {
                contentDialog.dismiss()
            }
        }

        topBar.addView(
            tvTitle,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        topBar.addView(btnClose)

        val bodyScroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = true
            overScrollMode = View.OVER_SCROLL_NEVER
            setPadding(0, dp(14), 0, dp(14))
        }

        val tvBody = TextView(context).apply {
            text = lessonBody
            textSize = 14f
            setTextColor(cream)
            setLineSpacing(dp(4).toFloat(), 1.15f)
        }

        bodyScroll.addView(tvBody)

        container.addView(topBar)
        container.addView(
            bodyScroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        contentDialog.setContentView(container)

        contentDialog.setOnDismissListener {
            if (lessonContentDialog === contentDialog) {
                lessonContentDialog = null
            }
        }

        contentDialog.show()

        contentDialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            val width = (context.resources.displayMetrics.widthPixels * 0.90).toInt()
            val height = (context.resources.displayMetrics.heightPixels * 0.75).toInt()
            setLayout(width, height)
        }
    }

    private fun extractLessonTitle(tile: View, index: Int): String {
        if (tile is TextView && !tile.text.isNullOrBlank()) {
            return tile.text.toString().trim()
        }
        if (tile is ViewGroup) {
            for (i in 0 until tile.childCount) {
                val child = tile.getChildAt(i)
                if (child is TextView && !child.text.isNullOrBlank()) {
                    return child.text.toString().trim()
                }
            }
        }
        return "Barnoota ${index + 1}"
    }

    // =============================================
    // SAVE ORIGINAL POSITION
    // =============================================

    private fun saveOriginalPosition() {

        val parent = folderGrid.parent as? ViewGroup

        if (parent != null) {

            originalParent = parent

            originalIndex = parent.indexOfChild(folderGrid)

            originalLayoutParams = folderGrid.layoutParams

            parent.removeView(folderGrid)
        }
    }

    // =============================================
    // RESTORE ORIGINAL POSITION
    // =============================================

    private fun restoreOriginalPosition() {

        // REMOVE GRID FROM DIALOG

        val currentParent = folderGrid.parent as? ViewGroup

        currentParent?.removeView(folderGrid)

        // RESTORE TILE HEIGHTS

        for (i in 0 until folderGrid.childCount) {

            val tile = folderGrid.getChildAt(i)

            if (i < originalTileHeights.size) {

                val params = tile.layoutParams

                if (params != null) {

                    params.height = originalTileHeights[i]

                    tile.layoutParams = params
                }
            }

            tile.alpha = 1f

            tile.scaleX = 1f

            tile.scaleY = 1f
        }

        // HIDE GRID

        folderGrid.visibility = View.GONE

        // RESTORE GRID TO ORIGINAL PARENT

        val parent = originalParent

        if (parent != null && folderGrid.parent == null) {

            val index = originalIndex.coerceIn(
                0,
                parent.childCount
            )

            val oldParams = originalLayoutParams

            if (oldParams != null) {

                parent.addView(
                    folderGrid,
                    index,
                    oldParams
                )

            } else {

                parent.addView(
                    folderGrid,
                    index
                )
            }
        }

        // CLEAR SAVED DATA

        originalParent = null

        originalIndex = -1

        originalLayoutParams = null

        originalTileHeights.clear()
        originalTileClickListeners.clear()
    }

    // =============================================
    // DP CONVERTER
    // =============================================

    private fun dp(value: Int): Int {

        return (
            value *
            context.resources.displayMetrics.density
        ).toInt()
    }

    private fun dp(value: Float): Int {

        return (
            value *
            context.resources.displayMetrics.density
        ).toInt()
    }
}
