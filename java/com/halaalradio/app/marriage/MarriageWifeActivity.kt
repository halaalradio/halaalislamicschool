package com.halaalradio.app.marriage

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

class MarriageWifeActivity : AppCompatActivity() {

    private val greenDark = Color.rgb(3, 43, 29)
    private val green = Color.rgb(8, 112, 65)
    private val gold = Color.rgb(212, 175, 55)
    private val white = Color.WHITE
    private val textDark = Color.rgb(30, 42, 35)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 18)
            setBackgroundColor(greenDark)
        }

        val title = TextView(this).apply {
            text = "👩 RAKKOOLEE GAMA HAADHA MANAA"
            textSize = 22f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextIsSelectable(true)
            setPadding(16, 24, 16, 24)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(green, greenDark)
            ).apply {
                cornerRadius = 28f
                setStroke(3, gold)
            }
            elevation = 14f
        }

        root.addView(
            title,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 18
            }
        )

        val displayText = try {
            val jsonString = assets.open("wife_issues.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
                .trim()

            if (jsonString.isEmpty()) {
                "Faayilli wife_issues.json duwwaa dha."
            } else {
                parseJsonToDisplay(jsonString)
            }
        } catch (e: Exception) {
            "Qabiyyichi argamuu hin dandeenye.\n\nSababa: ${e.message}"
        }

        val content = TextView(this).apply {
            text = displayText
            textSize = 16f
            setTextColor(textDark)
            setPadding(20, 24, 20, 24)
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setLineSpacing(7f, 1.08f)
            setTextIsSelectable(true)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.WHITE,
                    Color.rgb(246, 250, 247),
                    Color.rgb(232, 243, 235)
                )
            ).apply {
                cornerRadius = 24f
                setStroke(2, gold)
            }
            elevation = 10f
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(
                content,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun parseJsonToDisplay(jsonStr: String): String {
        return try {
            val sb = StringBuilder()
            sb.append("RAKKOOLEE GAMA HAADHA MANAATII (51–101)\n─────────────────────────────\n\n")

            if (jsonStr.startsWith("[")) {
                appendArrayContent(sb, JSONArray(jsonStr))
                return sb.toString().trim()
            }

            val jsonObject = JSONObject(jsonStr)
            val mainTitle = pickString(jsonObject, listOf("title", "name", "heading"))
            if (mainTitle.isNotBlank()) {
                sb.append("$mainTitle\n\n")
            }

            val issuesArray = jsonObject.optJSONArray("issues")
                ?: jsonObject.optJSONArray("items")
                ?: jsonObject.optJSONArray("sections")

            if (issuesArray != null) {
                appendIssuesArray(sb, issuesArray)
                val handledRootKeys = setOf("title", "name", "heading", "issues", "items", "sections")
                val rootKeys = jsonObject.keys()
                while (rootKeys.hasNext()) {
                    val k = rootKeys.next()
                    if (k.lowercase() !in handledRootKeys) {
                        val extra = stringifyJsonValue(jsonObject.opt(k)).trim()
                        if (extra.isNotBlank()) {
                            sb.append("${displayName(k)}: $extra\n\n")
                        }
                    }
                }
            } else {
                appendObjectContent(sb, jsonObject)
            }

            sb.toString().trim()
        } catch (e: Exception) {
            "Rakkoo dubbisuu JSON keessatti uumame: ${e.message}"
        }
    }

    private fun appendIssuesArray(sb: StringBuilder, issuesArray: JSONArray) {
        for (i in 0 until issuesArray.length()) {
            when (val rawItem = issuesArray.opt(i)) {
                is JSONObject -> appendIssueObject(sb, rawItem, i + 1)
                is JSONArray -> {
                    sb.append("${i + 1}.\n")
                    appendArrayContent(sb, rawItem)
                    sb.append("\n")
                }
                else -> {
                    val textVal = stringifyJsonValue(rawItem).trim()
                    if (textVal.isNotBlank()) {
                        sb.append("${i + 1}. $textVal\n\n")
                    }
                }
            }
        }
    }

    private fun appendIssueObject(sb: StringBuilder, item: JSONObject, index: Int) {
        val idVal = if (item.has("id") && !item.isNull("id")) {
            stringifyJsonValue(item.opt("id")).trim().ifBlank { index.toString() }
        } else {
            index.toString()
        }

        val problem = pickString(item, listOf("problem", "issue", "title", "question", "topic"))
        val solution = pickString(item, listOf("solution", "answer", "advice", "guidance", "furmaata"))
        val evidence = pickString(item, listOf("evidence", "reference", "source", "proof", "ragaa"))

        val headerText = if (problem.isNotBlank()) "$idVal. $problem" else "$idVal."
        sb.append("$headerText\n")
        if (solution.isNotBlank()) {
            sb.append("Furmaata: $solution\n")
        }
        if (evidence.isNotBlank()) {
            sb.append("Ragaa: $evidence\n")
        }

        val handledKeys = setOf(
            "id",
            "problem", "issue", "title", "question", "topic",
            "solution", "answer", "advice", "guidance", "furmaata",
            "evidence", "reference", "source", "proof", "ragaa"
        )

        val keys = item.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.lowercase() in handledKeys) continue
            val valStr = stringifyJsonValue(item.opt(key)).trim()
            if (valStr.isNotBlank()) {
                sb.append("${displayName(key)}: $valStr\n")
            }
        }

        sb.append("\n")
    }

    private fun appendObjectContent(sb: StringBuilder, obj: JSONObject) {
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.opt(key)
            when (value) {
                is JSONArray -> {
                    sb.append("${displayName(key)}:\n")
                    appendIssuesArray(sb, value)
                }
                is JSONObject -> {
                    sb.append("${displayName(key)}:\n")
                    appendObjectContent(sb, value)
                }
                else -> {
                    val str = stringifyJsonValue(value).trim()
                    if (str.isNotBlank()) {
                        sb.append("${displayName(key)}: $str\n\n")
                    }
                }
            }
        }
    }

    private fun appendArrayContent(sb: StringBuilder, arr: JSONArray) {
        for (i in 0 until arr.length()) {
            when (val item = arr.opt(i)) {
                is JSONObject -> appendIssueObject(sb, item, i + 1)
                is JSONArray -> appendArrayContent(sb, item)
                else -> {
                    val str = stringifyJsonValue(item).trim()
                    if (str.isNotBlank()) {
                        sb.append("${i + 1}. $str\n")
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

    private fun displayName(key: String): String {
        return when (key.lowercase()) {
            "problem", "issue", "question", "topic" -> "Rakkoo"
            "solution", "answer", "advice", "guidance", "furmaata" -> "Furmaata"
            "evidence", "reference", "source", "proof", "ragaa" -> "Ragaa"
            "arabic", "ar", "arabic_text", "text_ar" -> "Afaan Arabaa"
            "oromo", "om", "afaan_oromoo", "oromoo", "text_om", "translation" -> "Hiika Afaan Oromoo"
            "english", "en", "english_text", "text_en" -> "English"
            "note" -> "Hubachiisa"
            else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
        }
    }
}
