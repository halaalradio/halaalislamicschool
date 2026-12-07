package com.halaalradio.app.nuuraaniyyaa.com

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.halaal.nuuraaniyyah.DownloadManager
import com.halaal.nuuraaniyyah.LessonActivity
import com.halaal.nuuraaniyyah.LessonRepository

data class BoqonnaaBaafataItem(
    val lessonNumber: Int,
    val titleOromo: String,
    val subtitleArabic: String,
    val pageRangeLabel: String,
    val totalPages: Int
)

object BaafataNuuraaniyyaa {

    private val bgCream = Color.parseColor("#FAF6EE")
    private val emeraldDark = Color.parseColor("#083D27")
    private val emeraldMid = Color.parseColor("#146341")
    private val goldAccent = Color.parseColor("#D4AF37")
    private val goldLight = Color.parseColor("#F6E5A8")
    private val cachedBadgeGreen = Color.parseColor("#1B5E20")
    private val uncachedBadgeGray = Color.parseColor("#546E7A")

    private val boqonnaaleeList: List<BoqonnaaBaafataItem> = listOf(
        BoqonnaaBaafataItem(1, "Boqonnaa 1ffaa", "الحروف الهجائية المفردة", "Fuula 0 – 30", 31),
        BoqonnaaBaafataItem(2, "Boqonnaa 2ffaa", "الحروف الهجائية المركبة", "Fuula 0 – 114", 115),
        BoqonnaaBaafataItem(3, "Boqonnaa 3ffaa", "الحروف المقطعة", "Fuula 0 – 15", 16),
        BoqonnaaBaafataItem(4, "Boqonnaa 4ffaa", "الحركات", "Fuula 0 – 57", 58),
        BoqonnaaBaafataItem(5, "Boqonnaa 5ffaa", "حرفا اللين", "Fuula 0 – 46", 47),
        BoqonnaaBaafataItem(6, "Boqonnaa 6ffaa", "التنوين", "Fuula 0 – 37", 38),
        BoqonnaaBaafataItem(7, "Boqonnaa 7ffaa", "التنوين والساكن", "Fuula 0 – 34", 35),
        BoqonnaaBaafataItem(8, "Boqonnaa 8ffaa", "الإظهار والإدغام", "Fuula 0 – 99", 100),
        BoqonnaaBaafataItem(9, "Boqonnaa 9ffaa", "القلقلة", "Fuula 0 – 102", 103),
        BoqonnaaBaafataItem(10, "Boqonnaa 10ffaa", "المد واللين", "Fuula 0 – 48", 49),
        BoqonnaaBaafataItem(11, "Boqonnaa 11ffaa", "المد المتصل والمنفصل", "Fuula 0 – 139", 140),
        BoqonnaaBaafataItem(12, "Boqonnaa 12ffaa", "الشدة", "Fuula 0 – 22", 23),
        BoqonnaaBaafataItem(13, "Boqonnaa 13ffaa", "الشدة مع الساكن", "Fuula 0 – 55", 56),
        BoqonnaaBaafataItem(14, "Boqonnaa 14ffaa", "الشدة مع التنوين", "Fuula 0 – 23", 24),
        BoqonnaaBaafataItem(15, "Boqonnaa 15ffaa", "الشدة في آخر الكلمة", "Fuula 0 – 11", 12),
        BoqonnaaBaafataItem(16, "Boqonnaa 16ffaa", "أحكام اللام والراء", "Fuula 0 – 11", 12),
        BoqonnaaBaafataItem(17, "Boqonnaa 17ffaa", "الوقف على أواخر الكلم", "Fuula 0 – 35", 36)
    )

    fun createView(
        context: Context,
        onBackClick: (() -> Unit)? = null
    ): View {
        val repository = LessonRepository(context.applicationContext)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgCream)
            setPadding(
                dp(context, 12),
                dp(context, 14),
                dp(context, 12),
                dp(context, 14)
            )
        }

        // 1. Seensa (Intro / Welcome Header)
        root.addView(createIntroCard(context))

        // 2. Baafata Boqonnaalee (Scrollable List 1 - 17)
        val scrollView = ScrollView(context).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_ALWAYS
        }

        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(context, 8), 0, dp(context, 12))
        }

        boqonnaaleeList.forEach { item ->
            listContainer.addView(
                createLessonRowCard(
                    context = context,
                    repository = repository,
                    item = item
                )
            )
        }

        listContainer.addView(createFooterBar(context, onBackClick))
        scrollView.addView(listContainer)

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        return root
    }

    fun showOnScreen(
        activity: Activity,
        onBackClick: (() -> Unit)? = null
    ): View {
        val view = createView(activity, onBackClick)
        activity.setContentView(view)
        return view
    }

    private fun createIntroCard(context: Context): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 8)
            }
            setPadding(
                dp(context, 16),
                dp(context, 16),
                dp(context, 16),
                dp(context, 16)
            )
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(emeraldDark, emeraldMid)
            ).apply {
                cornerRadius = dp(context, 18).toFloat()
                setStroke(dp(context, 2), goldAccent)
            }
            elevation = dp(context, 6).toFloat()

            addView(TextView(context).apply {
                text = "📖 SEENSAA & BAAFATA NUURAANIYYAA"
                textSize = 18f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
            })

            addView(TextView(context).apply {
                text =
                    "Baga nagaan gara barnoota Qubee Arabiffaa fi Seera Dubbisuu (Nuuraaniyyaa) dhuftan. " +
                    "Boqonnaa 1ffaa hanga 17ffaatti suuraa fi sagalee (MP3) wajjin qophaa'eera. " +
                    "Boqonnaa barbaaddan tuquun banaa, ykn 'Fuula' jedhu cuqaasuun fuula addaa filadhaa."
                textSize = 12.5f
                setTextColor(goldLight)
                gravity = Gravity.CENTER
                setLineSpacing(dp(context, 3).toFloat(), 1.15f)
                setPadding(0, dp(context, 8), 0, 0)
            })
        }
    }

    private fun createLessonRowCard(
        context: Context,
        repository: LessonRepository,
        item: BoqonnaaBaafataItem
    ): LinearLayout {
        val isCached = try {
            DownloadManager.isLessonCached(repository, item.lessonNumber)
        } catch (_: Exception) {
            false
        }

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(context, 8)
            }
            setPadding(
                dp(context, 12),
                dp(context, 10),
                dp(context, 12),
                dp(context, 10)
            )
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FFFDF9"))
                cornerRadius = dp(context, 14).toFloat()
                setStroke(dp(context, 1), goldAccent)
            }
            elevation = dp(context, 3).toFloat()

            setOnClickListener {
                openLessonActivity(context, item.lessonNumber, 0)
            }
        }

        // Badge lakkoofsa boqonnaa
        val badge = TextView(context).apply {
            text = "${item.lessonNumber}"
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(emeraldDark, emeraldMid)
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(context, 2), goldAccent)
            }
        }

        row.addView(
            badge,
            LinearLayout.LayoutParams(dp(context, 42), dp(context, 42)).apply {
                rightMargin = dp(context, 10)
            }
        )

        // Mata-duree boqonnaa + Arabiffaa + daangaa fuulaa
        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        textCol.addView(TextView(context).apply {
            text = "${item.titleOromo} • ${item.pageRangeLabel}"
            textSize = 13.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(emeraldDark)
        })

        textCol.addView(TextView(context).apply {
            text = "${item.subtitleArabic} (${item.totalPages} faayila)"
            textSize = 12f
            setTextColor(Color.parseColor("#4E342E"))
            setPadding(0, dp(context, 2), 0, 0)
        })

        row.addView(
            textCol,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        // Button / Pill "Fuula" (Baafata fuula 0..N filachuuf)
        val pagePickerBtn = TextView(context).apply {
            text = if (isCached) "Fuula ✓" else "Fuula"
            textSize = 11.5f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(
                dp(context, 10),
                dp(context, 6),
                dp(context, 10),
                dp(context, 6)
            )
            background = GradientDrawable().apply {
                setColor(if (isCached) cachedBadgeGreen else uncachedBadgeGray)
                cornerRadius = dp(context, 10).toFloat()
            }
            setOnClickListener {
                showPagePickerDialog(context, item)
            }
        }

        row.addView(
            pagePickerBtn,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        return row
    }

    private fun showPagePickerDialog(context: Context, item: BoqonnaaBaafataItem) {
        val pages = (0 until item.totalPages).map { pageNum ->
            if (pageNum == 0) {
                "Fuula 0 — Seensa / Mata-duree (${item.lessonNumber}-0)"
            } else {
                "Fuula $pageNum (${item.lessonNumber}-$pageNum)"
            }
        }.toTypedArray()

        AlertDialog.Builder(context)
            .setTitle("${item.titleOromo} — Baafata Fuulaa")
            .setItems(pages) { dialog, which ->
                dialog.dismiss()
                openLessonActivity(context, item.lessonNumber, which)
            }
            .setNegativeButton("Cufi", null)
            .show()
    }

    fun openLessonActivity(
        context: Context,
        lessonNumber: Int,
        pageIndex: Int = 0
    ) {
        val intent = Intent(context, LessonActivity::class.java).apply {
            putExtra("LESSON_NUMBER", lessonNumber.coerceIn(1, 17))
            putExtra("PAGE_INDEX", pageIndex.coerceAtLeast(0))
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(intent)
        if (context !is Activity) {
            Toast.makeText(context, "Boqonnaa $lessonNumber-ffaa banamaa jira", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createFooterBar(
        context: Context,
        onBackClick: (() -> Unit)?
    ): FrameLayout {
        return FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, 8)
            }

            addView(TextView(context).apply {
                text = "◀ Deebi'i"
                textSize = 13f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(emeraldDark)
                gravity = Gravity.CENTER
                setPadding(dp(context, 16), dp(context, 10), dp(context, 16), dp(context, 10))
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#FFFDF9"))
                    cornerRadius = dp(context, 12).toFloat()
                    setStroke(dp(context, 1), Color.parseColor("#DEC882"))
                }
                setOnClickListener {
                    when {
                        onBackClick != null -> onBackClick()
                        context is ComponentActivity -> context.onBackPressedDispatcher.onBackPressed()
                        context is Activity -> context.finish()
                    }
                }
            }, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ))
        }
    }

    private fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }
}
