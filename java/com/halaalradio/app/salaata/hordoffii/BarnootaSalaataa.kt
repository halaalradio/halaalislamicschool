package com.halaalradio.app.salaata.hordoffii

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

class BarnootaSalaataa : AppCompatActivity() {

    private val greenDark = Color.rgb(3, 43, 29)
    private val green = Color.rgb(8, 112, 65)
    private val gold = Color.rgb(212, 175, 55)
    private val cream = Color.rgb(250, 249, 242)
    private val textDark = Color.rgb(27, 48, 34)

    private lateinit var contentLayout: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        supportActionBar?.apply {
            title = "Barnoota Salaataa"
            setDisplayHomeAsUpEnabled(true)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(18))
            setBackgroundColor(greenDark)
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(greenDark)
        }

        contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(24))
            background = GradientDrawable().apply {
                setColor(cream)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), gold)
            }
        }

        scrollView.addView(contentLayout)
        root.addView(scrollView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        readJsonFile()
    }

    private fun readJsonFile() {
        try {
            val jsonText = assets.open("salaata_data.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
                .trim()

            if (jsonText.isEmpty()) {
                showError("Faayilli salaata_data.json duwwaa dha.")
                return
            }

            if (jsonText.startsWith("[")) {
                addMainTitle("📖 BARNOOTA SALAATAA")
                val arr = JSONArray(jsonText)
                for (i in 0 until arr.length()) {
                    when (val item = arr.opt(i)) {
                        is JSONObject -> addLessonButton(item, i + 1)
                        is String -> addTextButton(item)
                        is JSONArray -> {
                            val obj = JSONObject()
                            obj.put("title", "Barnoota ${i + 1}")
                            obj.put("content", item)
                            addLessonButton(obj, i + 1)
                        }
                        else -> {
                            val str = stringifyJsonValue(item)
                            if (str.isNotBlank()) addTextButton(str)
                        }
                    }
                }
                return
            }

            val json = JSONObject(jsonText)
            val mainTitle = pickString(
                json,
                listOf("title", "name", "heading", "oromoTitle", "afaan_oromoo")
            ).ifBlank { "BARNOOTA SALAATAA" }

            addMainTitle("📖 $mainTitle")

            val lessons = findLessonsArray(json)
            if (lessons != null) {
                for (i in 0 until lessons.length()) {
                    when (val lesson = lessons.opt(i)) {
                        is JSONObject -> addLessonButton(lesson, i + 1)
                        is String -> addTextButton(lesson)
                        is JSONArray -> {
                            val buttonObject = JSONObject()
                            buttonObject.put("content", lesson)
                            buttonObject.put("title", "Barnoota ${i + 1}")
                            addLessonButton(buttonObject, i + 1)
                        }
                        else -> {
                            val str = stringifyJsonValue(lesson)
                            if (str.isNotBlank()) addTextButton(str)
                        }
                    }
                }
            } else {
                val displayObject = JSONObject(json.toString())
                displayObject.remove("title")
                displayObject.remove("name")
                displayObject.remove("heading")
                renderJsonObject(contentLayout, displayObject)
            }
        } catch (e: Exception) {
            showError(
                "JSON dubbisuu hin dandeenye.\n\n" +
                    "Maqaa faayilaa: salaata_data.json\n\n" +
                    "Dogoggora: ${e.message}"
            )
        }
    }

    private fun findLessonsArray(json: JSONObject): JSONArray? {
        val candidateArrays = listOf("lessons", "sections", "chapters", "items", "topics", "data")
        for (key in candidateArrays) {
            val arr = json.optJSONArray(key)
            if (arr != null) return arr
        }

        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = json.opt(key)
            if (value is JSONObject) {
                val nested = findLessonsArray(value)
                if (nested != null) return nested
            }
        }

        return null
    }

    private fun addMainTitle(title: String) {
        val titleCard = tv(title, 22f, Color.WHITE, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(24), dp(16), dp(24))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(green, greenDark)
            ).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(3), gold)
            }
            elevation = dp(10).toFloat()
        }

        contentLayout.addView(
            titleCard,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(20)
            }
        )
    }

    private fun addLessonButton(lesson: JSONObject, number: Int) {
        val buttonTitle = pickString(
            lesson,
            listOf("button", "title", "name", "heading", "oromoTitle", "afaan_oromoo")
        ).ifBlank { "Barnoota $number" }

        val button = Button(this).apply {
            text = buttonTitle
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(green)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener { showLesson(lesson) }
        }

        contentLayout.addView(
            button,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(12)
            }
        )
    }

    private fun addTextButton(text: String) {
        val button = Button(this).apply {
            this.text = text
            isAllCaps = false
            setTextColor(Color.WHITE)
            backgroundTintList = ColorStateList.valueOf(green)
            setOnClickListener { showTextLesson(text) }
        }

        contentLayout.addView(
            button,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(12)
            }
        )
    }

    private fun showLesson(lesson: JSONObject) {
        val title = pickString(
            lesson,
            listOf("title", "button", "name", "heading", "oromoTitle", "afaan_oromoo")
        ).ifBlank { "Barnoota Salaataa" }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(20))
            background = GradientDrawable().apply {
                setColor(cream)
                cornerRadius = dp(18).toFloat()
                setStroke(dp(2), gold)
            }
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            setBackgroundColor(cream)
        }

        scroll.addView(container)

        val heading = tv(title, 19f, green, bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(15))
        }

        container.addView(heading)

        val copy = JSONObject(lesson.toString())
        copy.remove("button")
        copy.remove("title")
        copy.remove("id")

        renderJsonObject(container, copy)

        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton("Cufi", null)
            .show()
    }

    private fun showTextLesson(text: String) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(cream)
        }

        addBodyText(container, text)

        AlertDialog.Builder(this)
            .setView(container)
            .setPositiveButton("Cufi", null)
            .show()
    }

    private fun renderJsonObject(parent: LinearLayout, obj: JSONObject) {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)

            when (value) {
                is String -> {
                    if (value.isNotBlank()) {
                        renderString(parent, key, value)
                    }
                }

                is JSONObject -> {
                    addFieldHeading(parent, displayName(key))
                    renderJsonObject(parent, value)
                }

                is JSONArray -> {
                    addFieldHeading(parent, displayName(key))
                    renderJsonArray(parent, value)
                }

                is Number, is Boolean -> {
                    addFieldHeading(parent, displayName(key))
                    addBodyText(parent, value.toString())
                }
            }
        }
    }

    private fun renderJsonArray(parent: LinearLayout, array: JSONArray) {
        for (i in 0 until array.length()) {
            when (val item = array.opt(i)) {
                is String -> {
                    if (item.isNotBlank()) {
                        addNumberedText(parent, i + 1, item)
                    }
                }

                is JSONObject -> {
                    renderJsonObject(parent, item)
                }

                is JSONArray -> {
                    renderJsonArray(parent, item)
                }

                is Number, is Boolean -> {
                    addNumberedText(parent, i + 1, item.toString())
                }
            }
        }
    }

    private fun renderString(parent: LinearLayout, key: String, value: String) {
        when (key.lowercase()) {
            "arabic", "ar", "arabic_text", "text_ar" -> {
                addArabicText(parent, value)
            }

            "title", "heading", "name", "oromoTitle", "afaan_oromoo" -> {
                addFieldHeading(parent, value)
            }

            "reference", "source", "madda", "evidence", "hadith" -> {
                addReference(parent, value)
            }

            else -> {
                addFieldHeading(parent, displayName(key))
                addBodyText(parent, value)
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

    private fun addFieldHeading(parent: LinearLayout, title: String) {
        val heading = tv(title, 16f, green, bold = true).apply {
            setPadding(0, dp(12), 0, dp(7))
        }
        parent.addView(heading)
    }

    private fun addBodyText(parent: LinearLayout, text: String) {
        val body = tv(text, 15f, textDark).apply {
            setLineSpacing(dp(5).toFloat(), 1.15f)
            setPadding(0, dp(4), 0, dp(8))
        }
        parent.addView(body)
    }

    private fun addArabicText(parent: LinearLayout, arabic: String) {
        val arabicBox = tv(arabic, 25f, greenDark).apply {
            gravity = Gravity.CENTER
            textDirection = TextView.TEXT_DIRECTION_RTL
            typeface = Typeface.create("serif", Typeface.NORMAL)
            setLineSpacing(dp(8).toFloat(), 1.2f)
            setPadding(dp(12), dp(16), dp(12), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), gold)
            }
        }

        parent.addView(
            arabicBox,
            LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(7)
                bottomMargin = dp(8)
            }
        )
    }

    private fun addReference(parent: LinearLayout, reference: String) {
        val view = tv(reference, 13f, green, bold = true).apply {
            setPadding(0, dp(4), 0, dp(10))
        }
        parent.addView(view)
    }

    private fun addNumberedText(parent: LinearLayout, number: Int, text: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(0, dp(5), 0, dp(7))
        }

        val numberView = tv("$number.", 15f, green, bold = true, selectable = false)
        val body = tv(text, 15f, textDark).apply {
            setLineSpacing(dp(5).toFloat(), 1.1f)
        }

        row.addView(numberView, LinearLayout.LayoutParams(dp(30), -2))
        row.addView(body, LinearLayout.LayoutParams(0, -2, 1f))
        parent.addView(row)
    }

    private fun displayName(key: String): String {
        return when (key.lowercase()) {
            "content" -> "Qabiyyee"
            "text" -> "Ibsa"
            "intro" -> "Seensa"
            "translation", "oromo", "om", "afaan_oromoo", "oromoo", "text_om" -> "Hiika Afaan Oromoo"
            "english", "en", "english_text", "text_en" -> "English Translation"
            "transliteration" -> "Akkaataa dubbisummaa"
            "quran" -> "Ragaa Qur'aanaa"
            "hadith" -> "Ragaa Hadiisaa"
            "hadith_intro" -> "Seensa Hadiisaa"
            "steps" -> "Tarkaanfiiwwan"
            "method" -> "Akkaataa raawwii"
            "dua" -> "Du'aa'ii"
            "virtue" -> "Faayidaa"
            "invalidators" -> "Wantoota balleessan"
            "obligations" -> "Dirqamoota"
            "items" -> "Tarree"
            "note" -> "Hubachiisa"
            "reference", "source", "madda", "evidence" -> "Madda"
            "arabic", "ar", "arabic_text", "text_ar" -> "Afaan Arabaa"
            "title", "heading", "name" -> "Mata duree"
            "description" -> "Ibsa"
            "examples" -> "Fakkeenya"
            "conditions" -> "Shuruutota"
            "pillars" -> "Arkaana"
            else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    }

    private fun showError(message: String) {
        val error = tv(message, 15f, textDark).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(20), dp(16), dp(20))
        }
        contentLayout.addView(error)
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
