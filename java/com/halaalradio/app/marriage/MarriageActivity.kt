package com.halaalradio.app.marriage

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.halaalradio.app.marriage.MarriageHusbandActivity
import com.halaalradio.app.marriage.MarriageWifeActivity

class MarriageActivity : AppCompatActivity() {

    private val greenDark = Color.rgb(3, 43, 29)
    private val green = Color.rgb(8, 112, 65)
    private val gold = Color.rgb(212, 175, 55)
    private val cream = Color.rgb(246, 250, 247)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(20))
            setBackgroundColor(greenDark)
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }

        val contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        // MATA-DUREE KITAABAA
        val titleCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(24), dp(18), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(green, greenDark)
            ).apply {
                cornerRadius = dp(26).toFloat()
                setStroke(dp(2), gold)
            }
            elevation = dp(12).toFloat()
        }

        val mainTitle = TextView(this).apply {
            text = "💍 100 FURMAATA\nRAKKOOLEE GAA’ELAA"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setLineSpacing(dp(5).toFloat(), 1.05f)
        }

        val arabicTitle = TextView(this).apply {
            text = "100 حل للمشكلات الزوجية"
            textSize = 23f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }

        val subtitle = TextView(this).apply {
            text = "Kitaaba rakkoolee gaa’elaa fi furmaata isaanii"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        titleCard.addView(mainTitle)
        titleCard.addView(arabicTitle)
        titleCard.addView(subtitle)

        contentLayout.addView(
            titleCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(20)
            }
        )

        addTextCard(
            contentLayout,
            "📖 SEENSA & HUBACHIISA RAGAALEE",
            """
Rakkoo fi furmaata 1–101 tokkoon tokkoon isaanii jalatti ragaan Qur’aanaa fi hadiisaa dabalameera. Ragaan tokko tokko rakkoo sana irratti kallattiidhaan dubbata; kanneen biroo immoo qajeelfama waliigalaa akka rahmata, amanamummaa, marii, obsa, itti gaafatamummaa fi araaraa deeggaru.

Hubachiisa: Lakkoofsi hadiisaa maxxansa kitaabaa garaagaraa keessatti garaagarummaa qabaachuu danda’a. Madda beekamaa fi lakkoofsa isaa kaa’ameera. Dhimma fiqhii addaa irratti ulamaa’ota amanamoo waliin mirkaneeffachuun gaarii dha.

Bismillaahira Hmaanir Raheem

بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ
""".trimIndent()
        )

        addTextCard(
            contentLayout,
            "1. RABBIIN SODAACHUU",
            """
يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ حَقَّ تُقَاتِهِ وَلَا تَمُوتُنَّ إِلَّا وَأَنْتُمْ مُسْلِمُونَ

"Yaa warra amantan! Akkuma Isa sodaachuun malu Rabbiin sodaadhaa; Muslimoota taatanii malee hin du’inaa."

(Suuratu Aali Imraan 3:102)
""".trimIndent()
        )

        addTextCard(
            contentLayout,
            "2. BU’UURA UUMAMA NAMAA",
            """
يَا أَيُّهَا النَّاسُ اتَّقُوا رَبَّكُمُ الَّذِي خَلَقَكُمْ مِنْ نَفْسٍ وَاحِدَةٍ وَخَلَقَ مِنْهَا زَوْجَهَا وَبَثَّ مِنْهُمَا رِجَالًا كَثِيرًا وَنِسَاءً...

"Yaa namoota! Gooftaa keessan kan isin nama tokko irraa uume sodaadhaa; ishee irraa immoo cimdii ishee uume; isaan lamaan irraa dhiiraa fi dubartoota baay’ee facaase..."

(Suuratu An-Nisaa 4:1)
""".trimIndent()
        )

        addTextCard(
            contentLayout,
            "3. DUBBII SIRRII FI AMANAMUMMAA",
            """
يَا أَيُّهَا الَّذِينَ آمَنُوا اتَّقُوا اللَّهَ وَقُولُوا قَوْلًا سَدِيدًا...

"Yaa warra amantan! Rabbiin sodaadhaa, dubbii sirrii dubbadhaa. Inni hojii keessan isiniif sirreessa, cubbuu keessanis isiniif araarama..."

(Suuratu Al-Ahzaab 33:70–71)
""".trimIndent()
        )

        addTextCard(
            contentLayout,
            "🕌 GAA’ELA ISLAAMAA KEESSATTI",
            """
Islaamni jireenya gaa’elaatiif seerota bu’uuraa kaa’eera; mirgaa fi dirqama abbaa manaa fi haadha manaa ibsee, wantoota hariiroo gaa’elaa jeequu danda’an irraa akeekkachiiseera.

Gaa’elli jaalalaa, rahmataa, kabajaa, amanamummaa, marii fi walitti gaafatamummaa irratti hundaa’uu qaba. Rakkoo uumame mariidhaan, obsaadhaan, haqaan fi gorsa gaariidhaan furuun barbaachisaa dha.
""".trimIndent()
        )

        addTextCard(
            contentLayout,
            "🌙 ERGAMAA RABBII ﷺ KEESSATTI FAKKEENYA GAARII",
            """
لَقَدْ كَانَ لَكُمْ فِي رَسُولِ اللَّهِ أُسْوَةٌ حَسَنَةٌ...

"Dhugumatti, nama Rabbiin fi Guyyaa Aakhiraa abdatu, Rabbiinis baay’ee yaadatuuf Ergamaa Rabbii keessatti fakkeenya gaariin isiniif jira."

(Suuratu Al-Ahzaab 33:21)

Ergamaan Rabbii ﷺ maatii isaanii waliin gaarummaa, rahmata, obsa fi amala gaariidhaan jiraachuu keessatti fakkeenya guddaa dha.
""".trimIndent()
        )

        addTextCard(
            contentLayout,
            "📚 QOODAMSA KITAABAA",
            """
Rakkooleen gaa’elaa gara kutaa lamaatti qoodamu:

👨 KUTAA TOKKO: RAKKOOLEE GAMA ABBAA MANAA

Rakkoolee abbaa manaa irraa maddu, dirqama isaa, amala isaa, haala maatii itti bulchu fi furmaata isaanii.

👩 KUTAA LAMA: RAKKOOLEE GAMA HAADHA MANAA

Rakkoolee haadha manaa irraa maddu, dirqama ishee, amala ishee, haala hariiroo gaa’elaa itti eegdu fi furmaata isaanii.

Kaayyoon kitaabichaa wal komachuu qofa osoo hin taane, rakkoo hubachuu, furmaata barbaaduu fi maatii nagaa qabu ijaaruu dha.
""".trimIndent()
        )

        // BUTTON ABBAA MANAA
        val btnHusband = MaterialButton(this).apply {
            text = "👨 RAKKOOLEE GAMA ABBAA MANAA"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(green)
            strokeColor = ColorStateList.valueOf(gold)
            strokeWidth = dp(2)
            cornerRadius = dp(18)
            elevation = dp(8).toFloat()
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }

        contentLayout.addView(
            btnHusband,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
                bottomMargin = dp(12)
            }
        )

        btnHusband.setOnClickListener {
            startActivity(Intent(this, MarriageHusbandActivity::class.java))
        }

        // BUTTON HAADHA MANAA
        val btnWife = MaterialButton(this).apply {
            text = "👩 RAKKOOLEE GAMA HAADHA MANAA"
            textSize = 15f
            isAllCaps = false
            setTextColor(greenDark)
            backgroundTintList = ColorStateList.valueOf(gold)
            strokeColor = ColorStateList.valueOf(Color.WHITE)
            strokeWidth = dp(2)
            cornerRadius = dp(18)
            elevation = dp(8).toFloat()
            setPadding(dp(12), dp(14), dp(12), dp(14))
        }

        contentLayout.addView(
            btnWife,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18)
            }
        )

        btnWife.setOnClickListener {
            startActivity(Intent(this, MarriageWifeActivity::class.java))
        }

        val footer = TextView(this).apply {
            text = "اللَّهُ أَعْلَمُ بِالصَّوَابِ\n\nRabbiin sirrii hunda caalaa beeka."
            textSize = 15f
            setTextColor(gold)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(18), dp(12), dp(18))
        }

        contentLayout.addView(footer)

        scrollView.addView(
            contentLayout,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun addTextCard(
        parent: LinearLayout,
        heading: String,
        body: String
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.WHITE, cream, Color.rgb(232, 243, 235))
            ).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(2), gold)
            }
            elevation = dp(7).toFloat()
        }

        val headingView = TextView(this).apply {
            text = heading
            textSize = 18f
            setTextColor(green)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(12))
        }

        val bodyView = TextView(this).apply {
            text = body
            textSize = 16f
            setTextColor(Color.rgb(30, 42, 35))
            setLineSpacing(dp(6).toFloat(), 1.05f)
            setTextIsSelectable(true)
        }

        card.addView(headingView)
        card.addView(bodyView)

        parent.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
