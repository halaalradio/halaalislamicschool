package com.halaalradio.app.salaata.xahraa

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

class TaharahActivity : AppCompatActivity() {

    private val greenDark = Color.rgb(3, 43, 29)
    private val green = Color.rgb(8, 112, 65)
    private val gold = Color.rgb(212, 175, 55)
    private val cream = Color.rgb(246, 250, 247)
    private val lightGreen = Color.rgb(232, 242, 232)
    private val softBlue = Color.rgb(235, 240, 245)
    private val softGold = Color.rgb(252, 248, 232)
    private val textDark = Color.rgb(30, 42, 35)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        supportActionBar?.apply {
            title = "Xaharaa"
            setDisplayHomeAsUpEnabled(true)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setBackgroundColor(greenDark)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(20))
        }

        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        try {
            val rawJson = assets.open("taharah_data.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
                .trim()

            if (rawJson.isEmpty()) {
                addCard(
                    content,
                    "Hubachiisa",
                    "Faayilli taharah_data.json duwwaa dha.",
                    softGold
                )
                return
            }

            if (rawJson.startsWith("[")) {
                addMainTitle(content, "💧 BARNOOTA XAHARAA")
                renderArray(content, "Kutaa Xaharaa", JSONArray(rawJson))
            } else {
                val json = JSONObject(rawJson)
                val mainTitle = pickString(
                    json,
                    listOf("title", "name", "heading", "oromoTitle", "afaan_oromoo")
                ).ifBlank { "BARNOOTA XAHARAA" }

                addMainTitle(content, "💧 $mainTitle")

                val sections = json.optJSONArray("sections")
                    ?: json.optJSONArray("categories")
                    ?: json.optJSONArray("chapters")

                if (sections != null) {
                    for (i in 0 until sections.length()) {
                        val item = sections.optJSONObject(i)
                        if (item != null) {
                            addSection(content, item, i + 1)
                        } else {
                            val textVal = stringifyJsonValue(sections.opt(i))
                            if (textVal.isNotBlank()) {
                                addNumberedCard(content, i + 1, textVal)
                            }
                        }
                    }
                } else {
                    renderObject(content, json, 0)
                }
            }
        } catch (e: Exception) {
            addCard(
                content,
                "Dogoggora dubbisuu",
                "Faayila taharah_data.json dubbisuu hin dandeenye.\n\nSababa: ${e.message}",
                softGold
            )
        }
    }

    private fun addMainTitle(parent: LinearLayout, title: String) {
        val view = tv(
            text = title,
            size = 22f,
            color = Color.WHITE,
            bold = true,
            selectable = true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(24), dp(16), dp(24))
            background = gradient(
                intArrayOf(green, greenDark),
                26f,
                gold,
                3
            )
            elevation = dp(8).toFloat()
        }

        parent.addView(
            view,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(18)
            }
        )
    }

    private fun addSection(
        parent: LinearLayout,
        obj: JSONObject,
        number: Int
    ) {
        val title = pickString(
            obj,
            listOf("title", "name", "heading", "section", "category", "oromoTitle", "afaan_oromoo")
        ).ifBlank { "Kutaa $number" }

        addSectionHeading(parent, "$number. $title")

        val arabicTitle = pickString(obj, listOf("arabicTitle", "arabic_title"))
        if (arabicTitle.isNotBlank()) {
            addArabic(parent, arabicTitle)
        }

        val subtitle = pickString(obj, listOf("subtitle", "englishTitle", "english_title"))
        if (subtitle.isNotBlank()) {
            addCard(parent, "Mata Duree Dabalataa", subtitle, softBlue)
        }

        renderObject(parent, obj, 1)
    }

    private fun renderObject(
        parent: LinearLayout,
        obj: JSONObject,
        depth: Int
    ) {
        val skipKeys = if (depth > 0) {
            setOf("title", "name", "heading", "section", "category", "arabicTitle", "arabic_title", "subtitle", "englishTitle", "english_title", "id", "type", "language")
        } else {
            setOf("title", "name", "heading", "id", "type", "language")
        }

        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.lowercase() in skipKeys) continue

            val rawValue = obj.opt(key)
            when (rawValue) {
                is JSONObject -> {
                    val heading = pickString(
                        rawValue,
                        listOf("title", "name", "heading")
                    ).ifBlank { displayName(key) }
                    addSectionHeading(parent, heading)
                    renderObject(parent, rawValue, depth + 1)
                }

                is JSONArray -> {
                    renderArray(parent, key, rawValue)
                }

                else -> {
                    val textVal = stringifyJsonValue(rawValue).trim()
                    if (textVal.isNotBlank()) {
                        when (key.lowercase()) {
                            "arabic", "ar", "text_ar", "arabic_text" ->
                                addArabic(parent, textVal)

                            "oromo", "om", "afaan_oromoo", "oromoo", "text_om", "translation" ->
                                addCard(parent, displayName(key), textVal, lightGreen)

                            "english", "en", "english_text", "text_en", "transliteration" ->
                                addCard(parent, displayName(key), textVal, softBlue)

                            "reference", "source", "evidence", "hadith" ->
                                addSmallText(parent, "Madda / Ragaa: $textVal")

                            else ->
                                addCard(parent, displayName(key), textVal, cream)
                        }
                    }
                }
            }
        }
    }

    private fun renderArray(
        parent: LinearLayout,
        key: String,
        array: JSONArray
    ) {
        if (array.length() == 0) return

        addSectionHeading(parent, displayName(key))

        for (i in 0 until array.length()) {
            val item = array.opt(i)
            when (item) {
                is JSONObject -> {
                    renderObject(parent, item, 1)
                }

                is JSONArray -> {
                    renderArray(parent, key, item)
                }

                else -> {
                    val textVal = stringifyJsonValue(item).trim()
                    if (textVal.isNotBlank()) {
                        addNumberedCard(parent, i + 1, textVal)
                    }
                }
            }
        }
    }

    private fun pickString(obj: JSONObject, candidates: List<String>): String {
        for (key in candidates) {
            if (obj.has(key) && !obj.isNull(key)) {
                val s = stringifyJsonValue(obj.opt(key)).trim()
                if (s.isNotEmpty()) return s
            }
        }
        return ""
    }

    private fun stringifyJsonValue(value: Any?): String {
        return when (value) {
            null, JSONObject.NULL -> ""
            is String -> value
            is Number, is Boolean -> value.toString()
            is JSONArray -> (0 until value.length())
                .mapNotNull { idx -> stringifyJsonValue(value.opt(idx)).takeIf { it.isNotBlank() } }
                .joinToString("\n")
            is JSONObject -> {
                val parts = mutableListOf<String>()
                val it = value.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    val v = stringifyJsonValue(value.opt(k))
                    if (v.isNotBlank()) parts.add("${displayName(k)}: $v")
                }
                parts.joinToString("\n")
            }
            else -> value.toString()
        }
    }

    private fun addSectionHeading(parent: LinearLayout, heading: String) {
        val view = tv(
            text = heading,
            size = 18f,
            color = gold,
            bold = true,
            selectable = true
        ).apply {
            gravity = Gravity.START
            setPadding(dp(4), dp(14), dp(4), dp(10))
        }
        parent.addView(view)
    }

    private fun addCard(
        parent: LinearLayout,
        heading: String,
        body: String,
        boxColor: Int
    ) {
        val card = createCard(boxColor)

        card.addView(tv(
            text = heading,
            size = 15f,
            color = green,
            bold = true,
            selectable = true
        ).apply {
            gravity = Gravity.START
            setPadding(0, 0, 0, dp(8))
        })

        card.addView(tv(
            text = body,
            size = 15f,
            color = textDark,
            bold = false,
            selectable = true
        ).apply {
            gravity = Gravity.START
            setLineSpacing(dp(5).toFloat(), 1.05f)
        })

        addCardToParent(parent, card)
    }

    private fun addNumberedCard(
        parent: LinearLayout,
        number: Int,
        body: String
    ) {
        val card = createCard(cream).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }

        val numberView = tv(
            text = number.toString(),
            size = 15f,
            color = Color.WHITE,
            bold = true,
            selectable = false
        ).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(green)
            }
        }

        card.addView(
            numberView,
            LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                rightMargin = dp(12)
            }
        )

        card.addView(tv(
            text = body,
            size = 15f,
            color = textDark,
            bold = false,
            selectable = true
        ).apply {
            gravity = Gravity.START
            setLineSpacing(dp(5).toFloat(), 1.05f)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })

        addCardToParent(parent, card)
    }

    private fun addArabic(parent: LinearLayout, arabic: String) {
        val card = createCard(softGold)

        card.addView(tv(
            text = arabic,
            size = 24f,
            color = greenDark,
            bold = true,
            selectable = true
        ).apply {
            gravity = Gravity.CENTER
            textDirection = TextView.TEXT_DIRECTION_RTL
            typeface = Typeface.create("serif", Typeface.BOLD)
            setLineSpacing(dp(9).toFloat(), 1.2f)
        })

        addCardToParent(parent, card)
    }

    private fun addSmallText(parent: LinearLayout, text: String) {
        val view = tv(
            text = text,
            size = 13f,
            color = gold,
            bold = true,
            selectable = true
        ).apply {
            gravity = Gravity.START
            setPadding(dp(5), dp(4), dp(5), dp(8))
        }
        parent.addView(view)
    }

    private fun tv(
        text: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        selectable: Boolean = true
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            setTextIsSelectable(selectable)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun createCard(bgColor: Int = cream): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(15), dp(16), dp(17))
            background = gradient(
                intArrayOf(Color.WHITE, bgColor),
                20f,
                gold,
                2
            )
            elevation = dp(4).toFloat()
        }
    }

    private fun addCardToParent(
        parent: LinearLayout,
        card: LinearLayout
    ) {
        parent.addView(
            card,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(12)
            }
        )
    }

    private fun displayName(key: String): String {
        return when (key.lowercase()) {
            "content" -> "Ibsa"
            "intro" -> "Seensa"
            "quran" -> "Qur'aana"
            "hadith" -> "Hadiisa"
            "hadith_intro" -> "Seensa Hadiisaa"
            "how_to" -> "Akkaataa raawwachuu"
            "method" -> "Mala raawwii"
            "steps" -> "Tarkaanfiiwwan"
            "dua" -> "Du'aa'ii"
            "virtue" -> "Faayidaa"
            "invalidators" -> "Wanta balleessan"
            "obligations" -> "Dirqamoota"
            "items" -> "Tarree"
            "note" -> "Hubachiisa"
            "arabic", "ar", "text_ar", "arabic_text" -> "Afaan Arabaa"
            "oromo", "om", "afaan_oromoo", "oromoo", "text_om", "translation" -> "Hiika Afaan Oromoo"
            "english", "en", "english_text", "text_en" -> "English Translation"
            "transliteration" -> "Akkaataa dubbisummaa"
            "reference", "source", "evidence" -> "Madda / Ragaa"
            else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    }

    private fun gradient(
        colors: IntArray,
        radius: Float,
        strokeColor: Int,
        strokeWidth: Int
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            colors
        ).apply {
            cornerRadius = dp(radius.toInt()).toFloat()
            setStroke(dp(strokeWidth), strokeColor)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
