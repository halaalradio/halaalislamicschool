package com.halaalradio.app.screens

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

object FloatingNavigationBar {

    enum class NavTab {
        HOME,
        REFRESH,
        MOSQUES,
        INFO
    }

    data class NavItem(
        val tab: NavTab,
        val icon: String,
        val contentDesc: String
    )

    class Controller(
        val rootContainer: FrameLayout,
        val pillBar: LinearLayout,
        private val itemViews: Map<NavTab, TextView>,
        private val density: Float
    ) {
        private var activeTab: NavTab = NavTab.HOME

        fun setSelected(tab: NavTab, animate: Boolean = true) {
            activeTab = tab

            itemViews.forEach { (itemTab, view) ->
                val isSelected = itemTab == tab

                view.background = GradientDrawable().apply {
                    cornerRadius = 18f * density
                    setColor(
                        if (isSelected) Color.rgb(42, 46, 22)
                        else Color.TRANSPARENT
                    )
                }

                if (animate) {
                    val targetScale = if (isSelected) 1.12f else 1.0f
                    view.animate()
                        .scaleX(targetScale)
                        .scaleY(targetScale)
                        .setDuration(180L)
                        .setInterpolator(OvershootInterpolator(1.2f))
                        .start()
                } else {
                    view.scaleX = if (isSelected) 1.12f else 1.0f
                    view.scaleY = if (isSelected) 1.12f else 1.0f
                }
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
        initialTab: NavTab = NavTab.HOME,
        onTabSelected: (NavTab) -> Unit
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
            setPadding(dp(10), dp(8), dp(10), dp(8))
            elevation = dp(8).toFloat()
            clipChildren = false
            clipToPadding = false

            background = GradientDrawable().apply {
                setColor(Color.rgb(10, 12, 11))
                cornerRadius = dp(34).toFloat()
                setStroke((1.5f * density).toInt(), Color.rgb(55, 75, 62))
            }
        }

        val items = listOf(
            NavItem(NavTab.HOME, "🏠", "Home"),
            NavItem(NavTab.REFRESH, "🔄", "Refresh"),
            NavItem(NavTab.MOSQUES, "🕌", "Nearby Mosques"),
            NavItem(NavTab.INFO, "🌐", "Waa'ee Keenya")
        )

        val itemViews = mutableMapOf<NavTab, TextView>()
        val controllerHolder = arrayOfNulls<Controller>(1)

        items.forEach { item ->
            val tv = TextView(context).apply {
                text = item.icon
                contentDescription = item.contentDesc
                textSize = when (item.tab) {
                    NavTab.MOSQUES -> 19f
                    else -> 18f
                }
                setTextColor(
                    when (item.tab) {
                        NavTab.INFO -> Color.rgb(65, 175, 245)
                        else -> Color.WHITE
                    }
                )
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))

                setOnClickListener {
                    if (item.tab != NavTab.REFRESH) {
                        controllerHolder[0]?.setSelected(item.tab, animate = true)
                    } else {
                        it.animate()
                            .rotation(it.rotation + 360f)
                            .setDuration(350L)
                            .start()
                    }
                    onTabSelected(item.tab)
                }
            }

            val lp = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                setMargins(dp(3), 0, dp(3), 0)
            }

            pillBar.addView(tv, lp)
            itemViews[item.tab] = tv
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
        controller.setSelected(initialTab, animate = false)

        return controller
    }
}
