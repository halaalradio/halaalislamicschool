package com.halaalradio.app.quran

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

object FloatingMushafBar {

    enum class MushafAction {
        PREV_PAGE,
        BOOKMARK,
        NEXT_PAGE,
        DOWNLOAD,
        FULL_VIEW
    }

    private data class BarItem(
        val action: MushafAction,
        val icon: String,
        val label: String
    )

    class Controller(
        val rootContainer: FrameLayout,
        val pillBar: LinearLayout,
        private val itemViews: Map<MushafAction, LinearLayout>,
        private val density: Float
    ) {
        private var fullScreenMode: Boolean = false

        fun setFullScreenMode(enabled: Boolean, animate: Boolean = true) {
            fullScreenMode = enabled
            val targetView = itemViews[MushafAction.FULL_VIEW] ?: return

            targetView.background = GradientDrawable().apply {
                cornerRadius = 18f * density
                setColor(
                    if (enabled) Color.rgb(42, 74, 58)
                    else Color.TRANSPARENT
                )
            }

            val scale = if (enabled) 1.08f else 1.0f
            if (animate) {
                targetView.animate()
                    .scaleX(scale)
                    .scaleY(scale)
                    .setDuration(180L)
                    .setInterpolator(OvershootInterpolator(1.2f))
                    .start()
            } else {
                targetView.scaleX = scale
                targetView.scaleY = scale
            }
        }

        fun setVisible(visible: Boolean, animate: Boolean = true) {
            if (visible) {
                rootContainer.visibility = View.VISIBLE
                if (animate) {
                    rootContainer.alpha = 0f
                    rootContainer.translationY = 24f * density
                    rootContainer.animate()
                        .alpha(1f)
                        .translationY(0f)
                        .setDuration(240L)
                        .start()
                } else {
                    rootContainer.alpha = 1f
                    rootContainer.translationY = 0f
                }
            } else {
                if (animate) {
                    rootContainer.animate()
                        .alpha(0f)
                        .translationY(24f * density)
                        .setDuration(180L)
                        .withEndAction {
                            rootContainer.visibility = View.GONE
                        }
                        .start()
                } else {
                    rootContainer.visibility = View.GONE
                }
            }
        }
    }

    fun create(
        context: Context,
        onActionSelected: (MushafAction) -> Unit
    ): Controller {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val rootContainer = FrameLayout(context).apply {
            clipChildren = false
            clipToPadding = false
        }

        val pillBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6))
            elevation = dp(8).toFloat()
            clipChildren = false
            clipToPadding = false

            background = GradientDrawable().apply {
                setColor(Color.rgb(11, 59, 42))
                cornerRadius = dp(32).toFloat()
                setStroke((1.5f * density).toInt(), Color.rgb(197, 155, 39))
            }
        }

        val items = listOf(
            BarItem(MushafAction.PREV_PAGE, "◀", "Prev"),
            BarItem(MushafAction.BOOKMARK, "🔖", "Save"),
            BarItem(MushafAction.NEXT_PAGE, "▶", "Next"),
            BarItem(MushafAction.DOWNLOAD, "⬇", "Offline"),
            BarItem(MushafAction.FULL_VIEW, "⛶", "Full")
        )

        val itemViews = mutableMapOf<MushafAction, LinearLayout>()
        val controllerHolder = arrayOfNulls<Controller>(1)

        items.forEach { item ->
            val cell = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(4), dp(6), dp(4))
                contentDescription = item.label
            }

            val iconView = TextView(context).apply {
                text = item.icon
                textSize = when (item.action) {
                    MushafAction.BOOKMARK -> 15f
                    else -> 16f
                }
                setTextColor(
                    when (item.action) {
                        MushafAction.DOWNLOAD -> Color.rgb(245, 231, 178)
                        else -> Color.WHITE
                    }
                )
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val labelView = TextView(context).apply {
                text = item.label
                textSize = 9.5f
                setTextColor(Color.rgb(225, 238, 230))
                gravity = Gravity.CENTER
            }

            cell.addView(iconView)
            cell.addView(labelView)

            cell.setOnClickListener {
                if (item.action == MushafAction.FULL_VIEW) {
                    val nextFull = cell.scaleX <= 1.01f
                    controllerHolder[0]?.setFullScreenMode(nextFull, animate = true)
                } else {
                    cell.animate()
                        .scaleX(0.92f)
                        .scaleY(0.92f)
                        .setDuration(90L)
                        .withEndAction {
                            cell.animate()
                                .scaleX(1.0f)
                                .scaleY(1.0f)
                                .setDuration(120L)
                                .start()
                        }
                        .start()
                }
                onActionSelected(item.action)
            }

            val lp = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(dp(2), 0, dp(2), 0)
            }

            pillBar.addView(cell, lp)
            itemViews[item.action] = cell
        }

        rootContainer.addView(
            pillBar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        val controller = Controller(
            rootContainer = rootContainer,
            pillBar = pillBar,
            itemViews = itemViews,
            density = density
        )
        controllerHolder[0] = controller
        controller.setFullScreenMode(false, animate = false)

        return controller
    }
}
