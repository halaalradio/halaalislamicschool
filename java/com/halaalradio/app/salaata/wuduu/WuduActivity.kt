package com.halaalradio.app.salaata.wuduu

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

class WuduActivity : AppCompatActivity() {

    private val green = Color.parseColor("#006B35")
    private val darkGreen = Color.parseColor("#004D25")
    private val mediumGreen = Color.parseColor("#008044")
    private val gold = Color.parseColor("#C89B3C")

    private val lightGold = Color.parseColor("#FFF7E1")
    private val lightGreen = Color.parseColor("#EAF6EE")
    private val lighterGreen = Color.parseColor("#F3FAF5")
    private val pageBackground = Color.parseColor("#F5F8F6")

    private val textDark = Color.parseColor("#26352C")
    private val greyText = Color.parseColor("#637168")
    private val white = Color.WHITE
    private val lineColor = Color.parseColor("#B7DCC4")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = darkGreen
        window.navigationBarColor = darkGreen
        buildPage()
    }

    private fun buildPage() {

        val scrollView = ScrollView(this).apply {
            setBackgroundColor(pageBackground)
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(28))
        }

        scrollView.addView(root)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(22), dp(18), dp(22))
            background = gradient(darkGreen, green, 20f)
        }

        header.addView(tv("💧", 42f, white, bold = true, selectable = false).apply {
            gravity = Gravity.CENTER
        })

        header.addView(tv("BARNOOTA WUDUU'AA", 25f, white, bold = true).apply {
            gravity = Gravity.CENTER
        })

        header.addView(tv("Qulqullinaaf • Salaataaf • Jireenyaaf", 14f, Color.parseColor("#E7F5EC")).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        })

        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        addSpace(root, 14)

        loadJsonAndRender(root)

        setContentView(scrollView)
    }

    private fun loadJsonAndRender(root: LinearLayout) {
        try {
            val jsonString = assets.open("wudu_data.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
                .trim()

            if (jsonString.isEmpty()) {
                addError(root, "Faayilli wudu_data.json duwwaa dha.")
                return
            }

            if (jsonString.startsWith("[")) {
                renderJsonArray(root, JSONArray(jsonString))
                return
            }

            val jsonObject = JSONObject(jsonString)
            val mainTitle = pickString(
                jsonObject,
                listOf("title", "name", "heading", "oromoTitle", "afaan_oromoo")
            )
            if (mainTitle.isNotBlank()) {
                addSectionHeading(root, mainTitle)
            }

            val sections = jsonObject.optJSONArray("sections")
                ?: jsonObject.optJSONArray("categories")
                ?: jsonObject.optJSONArray("chapters")

            if (sections != null) {
                for (i in 0 until sections.length()) {
                    val section = sections.optJSONObject(i)
                    if (section != null) {
                        renderJsonObject(root, section)
                    } else {
                        val textVal = stringifyJsonValue(sections.opt(i))
                        if (textVal.isNotBlank()) {
                            addHorizontalStep(root, "${i + 1}", textVal, "")
                        }
                    }
                }
            } else {
                renderJsonObject(root, jsonObject)
            }
        } catch (e: Exception) {
            addError(
                root,
                "Rakkoo JSON dubbisuu keessatti uumame:\n${e.message}"
            )
        }
    }

    private fun renderJsonObject(
        parent: LinearLayout,
        obj: JSONObject
    ) {
        val type = obj.optString("type", "")
        if (type.isNotEmpty()) {
            renderTypedSection(parent, obj, type)
            return
        }

        val arabic = pickString(obj, listOf("arabic", "ar", "text_ar", "arabic_text"))
        val oromo = pickString(obj, listOf("oromo", "om", "afaan_oromoo", "oromoo", "text_om", "translation"))
        val english = pickString(obj, listOf("english", "en", "english_text", "text_en"))
        val transliteration = pickString(obj, listOf("transliteration", "dubbisa"))
        val title = pickString(obj, listOf("title", "name", "heading"))
        val reference = pickString(obj, listOf("reference", "source", "evidence", "hadith"))

        if (title.isNotBlank()) {
            addSectionHeading(parent, title)
        }

        if (arabic.isNotBlank()) {
            addArabicBox(parent, arabic)
        }

        if (oromo.isNotBlank()) {
            addTranslationBox(parent, oromo)
        }

        if (english.isNotBlank()) {
            addInfoBox(parent, "English Translation:", english)
        }

        if (transliteration.isNotBlank()) {
            addInfoBox(parent, "Dubbisa:", transliteration)
        }

        if (reference.isNotBlank()) {
            addInfoBox(parent, "Madda / Ragaa:", reference)
        }

        val handledKeys = setOf(
            "type",
            "arabic", "ar", "text_ar", "arabic_text",
            "oromo", "om", "afaan_oromoo", "oromoo", "text_om", "translation",
            "english", "en", "english_text", "text_en",
            "transliteration", "dubbisa",
            "title", "name", "heading",
            "reference", "source", "evidence", "hadith"
        )

        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.lowercase() in handledKeys) continue

            val value = obj.opt(key)
            val label = displayName(key)

            when (value) {
                is JSONObject -> {
                    addSectionHeading(parent, label)
                    renderJsonObject(parent, value)
                }

                is JSONArray -> {
                    addSectionHeading(parent, label)
                    renderJsonArray(parent, value)
                }

                else -> {
                    val textVal = stringifyJsonValue(value).trim()
                    if (textVal.isNotBlank()) {
                        addInfoBox(parent, "$label:", textVal)
                    }
                }
            }
        }
    }

    private fun renderTypedSection(
        parent: LinearLayout,
        obj: JSONObject,
        type: String
    ) {
        when (type.lowercase()) {
            "arabic" -> {
                val content = pickString(obj, listOf("content", "arabic", "text"))
                if (content.isNotBlank()) addArabicBox(parent, content)
            }

            "translation", "oromo" -> {
                val content = pickString(obj, listOf("content", "translation", "oromo", "text"))
                if (content.isNotBlank()) addTranslationBox(parent, content)
            }

            "title" -> {
                addMainTitle(
                    parent,
                    pickString(obj, listOf("number")),
                    pickString(obj, listOf("title", "name", "content"))
                )
            }

            "paragraph", "text", "note" -> {
                val content = pickString(obj, listOf("content", "text", "description", "body"))
                if (content.isNotBlank()) addParagraph(parent, content)
            }

            "number" -> {
                addHorizontalNumber(
                    parent,
                    pickString(obj, listOf("number")),
                    pickString(obj, listOf("title", "name")),
                    pickString(obj, listOf("description", "content", "text"))
                )
            }

            "step" -> {
                addHorizontalStep(
                    parent,
                    pickString(obj, listOf("number")),
                    pickString(obj, listOf("title", "name")),
                    pickString(obj, listOf("description", "content", "text"))
                )
            }

            else -> {
                val content = pickString(obj, listOf("content", "text", "description"))
                if (content.isNotBlank()) addInfoBox(parent, displayName(type), content)
            }
        }
    }

    private fun renderJsonArray(
        parent: LinearLayout,
        value: Any?
    ) {
        if (value !is JSONArray) {
            renderJsonValue(parent, value)
            return
        }

        for (i in 0 until value.length()) {
            val item = value.opt(i)
            when (item) {
                is JSONObject -> renderJsonObject(parent, item)
                is JSONArray -> renderJsonArray(parent, item)
                is String -> {
                    if (item.isNotBlank()) {
                        addHorizontalStep(parent, "${i + 1}", item, "")
                    }
                }
                else -> renderJsonValue(parent, item)
            }
        }
    }

    private fun renderJsonValue(
        parent: LinearLayout,
        value: Any?
    ) {
        when (value) {
            is JSONObject -> renderJsonObject(parent, value)
            is JSONArray -> renderJsonArray(parent, value)
            else -> {
                val textVal = stringifyJsonValue(value).trim()
                if (textVal.isNotBlank()) {
                    addParagraph(parent, textVal)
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
            "transliteration", "dubbisa" -> "Akkaataa dubbisummaa"
            "reference", "source", "evidence" -> "Madda / Ragaa"
            else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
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

    private fun addSectionHeading(parent: LinearLayout, text: String) {
        addSpace(parent, 8)
        val heading = tv(text, 18f, darkGreen, bold = true).apply {
            setPadding(dp(5), dp(12), dp(5), dp(8))
        }
        parent.addView(heading, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addMainTitle(
        parent: LinearLayout,
        number: String,
        title: String
    ) {
        addSpace(parent, 8)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = rounded(lightGreen, lineColor, 14f)
        }

        val numberView = tv(number, 13f, white, bold = true, selectable = false).apply {
            gravity = Gravity.CENTER
            background = rounded(green, green, 50f)
        }

        box.addView(numberView, LinearLayout.LayoutParams(dp(38), dp(38)))

        val titleView = tv(title, 16f, darkGreen, bold = true).apply {
            setPadding(dp(12), 0, 0, 0)
        }

        box.addView(titleView, LinearLayout.LayoutParams(0, -2, 1f))

        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }
        )
    }

    private fun addParagraph(parent: LinearLayout, text: String) {
        val textView = tv(text, 15f, textDark).apply {
            setLineSpacing(0f, 1.3f)
            setPadding(dp(5), dp(5), dp(5), dp(7))
        }
        parent.addView(textView, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addInfoBox(
        parent: LinearLayout,
        title: String,
        text: String
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(11), dp(13), dp(11))
            background = rounded(lighterGreen, lineColor, 12f)
        }

        box.addView(tv(title, 14f, darkGreen, bold = true))
        box.addView(tv(text, 14f, textDark).apply {
            setLineSpacing(0f, 1.3f)
            setPadding(0, dp(5), 0, 0)
        })

        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }
        )
    }

    private fun addHorizontalNumber(
        parent: LinearLayout,
        number: String,
        title: String,
        description: String
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(white, lineColor, 15f)
        }

        val numberView = tv(number, 16f, white, bold = true, selectable = false).apply {
            gravity = Gravity.CENTER
            background = rounded(green, green, 50f)
        }

        box.addView(numberView, LinearLayout.LayoutParams(dp(38), dp(38)))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        content.addView(tv(title, 15f, darkGreen, bold = true))

        if (description.isNotBlank()) {
            content.addView(tv(description, 14f, greyText).apply {
                setLineSpacing(0f, 1.2f)
                setPadding(0, dp(4), 0, 0)
            })
        }

        box.addView(content, LinearLayout.LayoutParams(0, -2, 1f))

        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }
        )
    }

    private fun addHorizontalStep(
        parent: LinearLayout,
        number: String,
        title: String,
        description: String
    ) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(lighterGreen, lineColor, 15f)
        }

        val numberView = tv(number, 15f, white, bold = true, selectable = false).apply {
            gravity = Gravity.CENTER
            background = rounded(mediumGreen, mediumGreen, 50f)
        }

        box.addView(numberView, LinearLayout.LayoutParams(dp(42), dp(42)))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        content.addView(tv(title, 15f, darkGreen, bold = true))

        if (description.isNotBlank()) {
            content.addView(tv(description, 14f, textDark).apply {
                setLineSpacing(0f, 1.2f)
                setPadding(0, dp(4), 0, 0)
            })
        }

        box.addView(content, LinearLayout.LayoutParams(0, -2, 1f))

        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }
        )
    }

    private fun addTranslationBox(parent: LinearLayout, text: String) {
        val box = tv(text, 15f, textDark).apply {
            setLineSpacing(0f, 1.35f)
            setPadding(dp(15), dp(14), dp(15), dp(14))
            background = rounded(lightGold, Color.parseColor("#E4CF96"), 15f)
        }

        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(6)
                bottomMargin = dp(8)
            }
        )
    }

    private fun addArabicBox(parent: LinearLayout, text: String) {
        val box = tv(text, 21f, darkGreen).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setLineSpacing(0f, 1.5f)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = rounded(lightGreen, lineColor, 16f)
        }

        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(6)
                bottomMargin = dp(8)
            }
        )
    }

    private fun addError(parent: LinearLayout, message: String) {
        val box = tv(message, 14f, Color.RED).apply {
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(Color.WHITE, Color.RED, 12f)
        }
        parent.addView(box, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun rounded(
        fillColor: Int,
        strokeColor: Int,
        radius: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fillColor)
            cornerRadius = dp(radius.toInt()).toFloat()
            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun gradient(
        startColor: Int,
        endColor: Int,
        radius: Float
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(startColor, endColor)
        ).apply {
            cornerRadius = dp(radius.toInt()).toFloat()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
