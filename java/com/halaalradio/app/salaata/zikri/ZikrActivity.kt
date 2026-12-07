package com.halaalradio.app.salaata.zikri

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject

class ZikrActivity : AppCompatActivity() {

    private val green = Color.rgb(0, 77, 37)
    private val darkGreen = Color.rgb(0, 43, 22)
    private val gold = Color.rgb(212, 175, 55)
    private val cream = Color.rgb(246, 248, 241)
    private val lightGreen = Color.rgb(232, 242, 232)
    private val white = Color.WHITE
    private val textDark = Color.rgb(35, 55, 42)

    private var mediaPlayer: MediaPlayer? = null
    private var activeAudioAsset: String? = null
    private var audioToggleButton: Button? = null

    private data class ZikrItem(
        val title: String,
        val arabic: String,
        val oromo: String,
        val english: String,
        val meaning: String,
        val count: String,
        val evidence: String,
        val extraFields: Map<String, String> = emptyMap()
    )

    private data class ZikrSection(
        val title: String,
        val arabicTitle: String,
        val subtitle: String,
        val audioAssetPath: String?,
        val items: List<ZikrItem>
    )

    private val fallbackSections = listOf(
        ZikrSection(
            "🌅  Zikrii Ganamaa",
            "أَذْكَارُ الصَّبَاح",
            "Morning Zikr",
            "azaan_sound/zikrii_ganamaa.mp3",
            listOf(
                ZikrItem(
                    "Yeroo Ganamaa / Morning Zikr",
                    "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
                    "Yaa Allaah! Siin ganama geenye; siin galgala geenya; siin jiraanna; siin duuna; deebiinis gara Kee ti.",
                    "O Allah, by You we have reached the morning, and by You we have reached the evening, and by You we live, and by You we die, and to You is the resurrection.",
                    "Jireenya, du'a fi deebii gara Rabbii yaadachuu.",
                    "1×",
                    "Riyaad as-Saaliheen 1453; Tirmidhi 3391"
                )
            )
        ),
        ZikrSection(
            "🌇  Zikrii Galgalaa",
            "أَذْكَارُ الْمَسَاءِ",
            "Evening Zikr",
            "azaan_sound/zikrii_galgalaa.mp3",
            listOf(
                ZikrItem(
                    "Yeroo Galgalaa / Evening Zikr",
                    "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
                    "Yaa Allaah! Siin galgala geenye; siin ganama geenya; siin jiraanna; siin duuna; deebiinis gara Kee ti.",
                    "O Allah, by You we have reached the evening, and by You we have reached the morning, and by You we live, and by You we die, and to You is the final return.",
                    "Jireenya fi deebii gara Rabbii yaadachuu.",
                    "1×",
                    "Tirmidhi 3391; Riyaad as-Saaliheen 1453"
                )
            )
        ),
        ZikrSection(
            "🍽️  Zikrii Yeroo Nyaataa",
            "أَذْكَارُ الطَّعَام",
            "Food Zikr",
            null,
            listOf(
                ZikrItem(
                    "Nyaata Jalqabuu / Starting Meal",
                    "بِسْمِ اللَّهِ",
                    "Maqaa Allaahiin.",
                    "In the name of Allah.",
                    "Nyaata yeroo jalqabdu maqaa Rabbii waami.",
                    "1×",
                    "Jami' at-Tirmidhi 1858"
                )
            )
        ),
        ZikrSection(
            "🕌  Zikrii Salaata Boodaa",
            "أَذْكَارُ بَعْدَ الصَّلَاة",
            "After Prayer Zikr",
            null,
            listOf(
                ZikrItem(
                    "Istighfaar / Seeking Forgiveness",
                    "أَسْتَغْفِرُ اللَّهَ",
                    "Rabbii koo araarama Isa kadhadha.",
                    "I ask Allah for forgiveness.",
                    "Salaata booda araarama Rabbii kadhachuu.",
                    "3×",
                    "Sahih Muslim"
                )
            )
        ),
        ZikrSection(
            "🏠  Yeroo Mana Seenan",
            "دُعَاءُ دُخُولِ الْبَيْت",
                    "Entering Home",
            null,
            listOf(
                ZikrItem(
                    "Mana Seenuu / Entering Home",
                    "بِسْمِ اللَّهِ وَلَجْنَا، وَبِسْمِ اللَّهِ خَرَجْنَا، وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا",
                    "Maqaa Allaahiin seenne; maqaa Allaahiin baanne; Rabbii keenya Allaah irratti hirkanna.",
                    "In the name of Allah we enter, and in the name of Allah we leave, and upon our Lord we rely.",
                    "Mana seenuu fi bahuu keessatti maqaa Rabbii yaadachuu.",
                    "1×",
                    "Sunan Abi Dawud"
                )
            )
        ),
        ZikrSection(
            "🚪  Yeroo Manaa Bahan",
            "دُعَاءُ الْخُرُوجِ",
            "Leaving Home",
            null,
            listOf(
                ZikrItem(
                    "Mana Baa'u / Leaving Home",
                    "بِسْمِ اللَّهِ، تَوَكَّلْتُ عَلَى اللَّهِ، لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                    "Maqaa Allaahiin; Allaah irratti hirkadhe; humnii fi dandeettiin Allaah malee hin jiru.",
                    "In the name of Allah, I have placed my trust in Allah; there is no might nor power except with Allah.",
                    "Rabbirratti tawakkul gochuu.",
                    "1×",
                    "Jami' at-Tirmidhi 3426"
                )
            )
        )
    )

    private lateinit var sections: List<ZikrSection>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = darkGreen
        window.navigationBarColor = darkGreen
        sections = loadZikrFromAssets("zikri.json")
        buildScreen()
    }

    private fun loadZikrFromAssets(fileName: String): List<ZikrSection> {
        return try {
            val rawJson = assets.open(fileName).bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            if (rawJson.isEmpty()) return fallbackSections

            val parsedSections = mutableListOf<ZikrSection>()
            if (rawJson.startsWith("{")) {
                val rootObj = JSONObject(rawJson)
                val sectionsArray = rootObj.optJSONArray("sections")
                    ?: rootObj.optJSONArray("categories")
                    ?: rootObj.optJSONArray("zikri")

                if (sectionsArray != null) {
                    for (i in 0 until sectionsArray.length()) {
                        val secObj = sectionsArray.optJSONObject(i) ?: continue
                        parsedSections.add(parseSectionObject(secObj, i))
                    }
                } else {
                    val items = parseItemsFromAny(rootObj)
                    if (items.isNotEmpty()) {
                        parsedSections.add(
                            ZikrSection("📿  Zikrii", "أَذْكَار", "Zikr & Du'aa", null, items)
                        )
                    }
                }
            } else if (rawJson.startsWith("[")) {
                val arr = JSONArray(rawJson)
                val firstObj = arr.optJSONObject(0)
                if (firstObj != null && (firstObj.has("items") || firstObj.has("zikr") || firstObj.has("duaa"))) {
                    for (i in 0 until arr.length()) {
                        val secObj = arr.optJSONObject(i) ?: continue
                        parsedSections.add(parseSectionObject(secObj, i))
                    }
                } else {
                    val items = parseItemsArray(arr)
                    if (items.isNotEmpty()) {
                        parsedSections.add(
                            ZikrSection("📿  Zikrii", "أَذْكَار", "Zikr & Du'aa", null, items)
                        )
                    }
                }
            }

            if (parsedSections.isNotEmpty()) parsedSections else fallbackSections
        } catch (e: Exception) {
            Toast.makeText(this, "zikri.json dubbisuu hin dandeenye: ${e.message}", Toast.LENGTH_LONG).show()
            fallbackSections
        }
    }

    private fun parseSectionObject(obj: JSONObject, index: Int): ZikrSection {
        val title = pickString(obj, listOf("title", "name", "section", "category", "oromoTitle", "afaan_oromoo"))
            .ifBlank { "Kutaa ${index + 1}" }
        val arabicTitle = pickString(obj, listOf("arabicTitle", "arabic_title", "arabic", "ar"))
        val subtitle = pickString(obj, listOf("subtitle", "description", "englishTitle", "english_title", "en"))
        val audioPath = pickString(obj, listOf("audio", "audioAsset", "audio_asset", "audioPath", "audio_path", "sound"))
            .ifBlank { null }

        val itemsArray = obj.optJSONArray("items")
            ?: obj.optJSONArray("zikr")
            ?: obj.optJSONArray("duaa")
            ?: obj.optJSONArray("list")
            ?: obj.optJSONArray("data")

        val items = if (itemsArray != null) parseItemsArray(itemsArray) else parseItemsFromAny(obj)
        return ZikrSection(title, arabicTitle, subtitle, audioPath, items)
    }

    private fun parseItemsFromAny(obj: JSONObject): List<ZikrItem> {
        val keys = obj.keys()
        val result = mutableListOf<ZikrItem>()
        while (keys.hasNext()) {
            val k = keys.next()
            val arr = obj.optJSONArray(k)
            if (arr != null) {
                result.addAll(parseItemsArray(arr))
            }
        }
        if (result.isEmpty()) {
            result.add(parseSingleZikr(obj))
        }
        return result
    }

    private fun parseItemsArray(arr: JSONArray): List<ZikrItem> {
        val list = mutableListOf<ZikrItem>()
        for (i in 0 until arr.length()) {
            val itemObj = arr.optJSONObject(i)
            if (itemObj != null) {
                list.add(parseSingleZikr(itemObj))
            } else {
                val str = arr.optString(i, "")
                if (str.isNotBlank()) {
                    list.add(ZikrItem("Zikr ${i + 1}", str, str, "", "", "1×", ""))
                }
            }
        }
        return list
    }

    private fun parseSingleZikr(obj: JSONObject): ZikrItem {
        val knownKeys = setOf(
            "title", "name", "heading",
            "arabic", "ar", "text_ar", "arabic_text",
            "oromo", "om", "afaan_oromoo", "oromoo", "text_om",
            "english", "en", "translation", "english_text", "text_en",
            "meaning", "hikma", "benefit", "note",
            "count", "repeat", "times",
            "evidence", "source", "reference", "hadith"
        )

        val title = pickString(obj, listOf("title", "name", "heading")).ifBlank { "Zikr" }
        val arabic = pickString(obj, listOf("arabic", "ar", "text_ar", "arabic_text"))
        val oromo = pickString(obj, listOf("oromo", "om", "afaan_oromoo", "oromoo", "text_om"))
        val english = pickString(obj, listOf("english", "en", "translation", "english_text", "text_en"))
        val meaning = pickString(obj, listOf("meaning", "hikma", "benefit", "note"))
        val count = pickString(obj, listOf("count", "repeat", "times")).ifBlank { "1×" }
        val evidence = pickString(obj, listOf("evidence", "source", "reference", "hadith"))

        val extras = linkedMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key !in knownKeys) {
                val valStr = stringifyJsonValue(obj.opt(key))
                if (valStr.isNotBlank()) {
                    extras[key] = valStr
                }
            }
        }

        return ZikrItem(title, arabic, oromo, english, meaning, count, evidence, extras)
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
                    if (v.isNotBlank()) parts.add("$k: $v")
                }
                parts.joinToString("\n")
            }
            else -> value.toString()
        }
    }

    private fun rounded(color: Int, radius: Float = 18f, strokeColor: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (strokeColor != null) setStroke(2, strokeColor)
        }
    }

    private fun gradient(): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(green, darkGreen)
        ).apply {
            cornerRadius = 24f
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
            gravity = Gravity.CENTER
            setTextIsSelectable(selectable)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun buildScreen() {
        stopAudio()
        audioToggleButton = null

        val scroll = ScrollView(this).apply {
            setBackgroundColor(cream)
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 24)
        }

        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = gradient()
            setPadding(16, 18, 16, 18)
        }

        header.addView(tv("📿", 34f, gold, true, selectable = false))
        header.addView(tv("ZIKRII FI YAADANNOO RABBII", 22f, white, true))
        header.addView(tv("أَذْكَارٌ وَأَدْعِيَةٌ • Zikr & Du'aa", 17f, gold, true))

        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
        root.addView(sectionTitle("📚 KUTAA ZIKRII"))

        sections.forEach { sec ->
            addSectionButton(root, sec)
        }
    }

    private fun sectionTitle(text: String): TextView {
        return tv(text, 15f, green, true, selectable = false).apply {
            gravity = Gravity.START
            setPadding(4, 6, 4, 8)
        }
    }

    private fun addSectionButton(root: LinearLayout, section: ZikrSection) {
        val button = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(white, 18f, Color.rgb(215, 225, 217))
            elevation = 2f
            setPadding(14, 14, 14, 14)

            setOnClickListener {
                showSection(section)
            }
        }

        button.addView(tv(section.title, 16f, green, true, selectable = false).apply { gravity = Gravity.START })
        if (section.arabicTitle.isNotBlank()) {
            button.addView(tv(section.arabicTitle, 17f, darkGreen, true, selectable = false).apply {
                gravity = Gravity.START
                setPadding(0, 5, 0, 2)
            })
        }
        if (section.subtitle.isNotBlank()) {
            button.addView(tv(section.subtitle, 12f, Color.DKGRAY, selectable = false).apply {
                gravity = Gravity.START
            })
        }

        root.addView(button, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
    }

    private fun showSection(section: ZikrSection) {
        stopAudio()
        audioToggleButton = null

        val scroll = ScrollView(this).apply { setBackgroundColor(cream) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 24)
        }

        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = gradient()
            setPadding(14, 18, 14, 18)
        }

        header.addView(tv(section.title, 21f, white, true))
        if (section.arabicTitle.isNotBlank()) {
            header.addView(tv(section.arabicTitle, 19f, gold, true))
        }
        if (section.subtitle.isNotBlank()) {
            header.addView(tv(section.subtitle, 12f, Color.rgb(220, 235, 220)))
        }

        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })

        if (section.audioAssetPath != null) {
            val audioBtn = Button(this).apply {
                text = "🔊 Dhaggeeffadhu (Play Audio)"
                setTextColor(white)
                setBackgroundColor(green)
                setOnClickListener {
                    toggleZikrAudio(section.title, section.audioAssetPath, this)
                }
            }
            audioToggleButton = audioBtn
            root.addView(audioBtn, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
        }

        val back = TextView(this).apply {
            text = "← Gara Zikrii Hundaa / Back"
            textSize = 14f
            setTextColor(white)
            gravity = Gravity.CENTER
            background = rounded(green, 14f)
            setPadding(12, 12, 12, 12)
            setOnClickListener {
                buildScreen()
            }
        }

        root.addView(back, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })

        section.items.forEachIndexed { index, item ->
            addZikrCard(root, index + 1, item)
        }
    }

    private fun toggleZikrAudio(title: String, assetPath: String, button: Button) {
        val isSamePlaying = mediaPlayer?.isPlaying == true && activeAudioAsset == assetPath
        stopAudio()

        if (isSamePlaying) {
            button.text = "🔊 Dhaggeeffadhu (Play Audio)"
            return
        }

        try {
            val afd = assets.openFd(assetPath)
            val player = MediaPlayer().apply {
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                prepare()
                start()
                setOnCompletionListener {
                    stopAudio()
                    button.text = "🔊 Dhaggeeffadhu (Play Audio)"
                    Toast.makeText(this@ZikrActivity, "$title xumurame.", Toast.LENGTH_SHORT).show()
                }
            }
            mediaPlayer = player
            activeAudioAsset = assetPath
            button.text = "■ Dhaabi (Stop Audio)"
            Toast.makeText(this, "$title taphachaa jira...", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            button.text = "🔊 Dhaggeeffadhu (Play Audio)"
            Toast.makeText(this, "Faayila sagalee ($assetPath) hin arganne.", Toast.LENGTH_LONG).show()
        }
    }

    private fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        activeAudioAsset = null
        audioToggleButton?.text = "🔊 Dhaggeeffadhu (Play Audio)"
    }

    override fun onStop() {
        stopAudio()
        super.onStop()
    }

    override fun onDestroy() {
        stopAudio()
        super.onDestroy()
    }

    private fun addZikrCard(root: LinearLayout, number: Int, item: ZikrItem) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(white, 20f)
            elevation = 3f
            setPadding(16, 16, 16, 16)
        }

        card.addView(tv("$number. ${item.title}", 17f, green, true).apply { gravity = Gravity.START })
        if (item.count.isNotBlank()) {
            card.addView(tv(item.count, 12f, Color.rgb(121, 91, 0), true).apply { gravity = Gravity.END })
        }
        if (item.arabic.isNotBlank()) {
            card.addView(tv(item.arabic, 23f, darkGreen, true).apply {
                gravity = Gravity.CENTER
                setPadding(4, 12, 4, 12)
            })
        }

        if (item.oromo.isNotBlank()) {
            val oromoBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(lightGreen, 14f)
                setPadding(12, 10, 12, 10)
            }
            oromoBox.addView(tv("Afaan Oromoo", 12f, green, true).apply { gravity = Gravity.START })
            oromoBox.addView(tv(item.oromo, 14f, textDark).apply { gravity = Gravity.START; setPadding(0, 5, 0, 0) })
            card.addView(oromoBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
        }

        if (item.english.isNotBlank()) {
            val englishBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.rgb(235, 240, 245), 14f)
                setPadding(12, 10, 12, 10)
            }
            englishBox.addView(tv("English Translation", 12f, Color.rgb(40, 80, 120), true).apply {
                gravity = Gravity.START
            })
            englishBox.addView(tv(item.english, 13f, textDark).apply { gravity = Gravity.START; setPadding(0, 5, 0, 0) })
            card.addView(englishBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
        }

        if (item.meaning.isNotBlank() || item.evidence.isNotBlank() || item.extraFields.isNotEmpty()) {
            val extraBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.rgb(252, 248, 232), 14f)
                setPadding(12, 10, 12, 10)
            }
            if (item.meaning.isNotBlank()) {
                extraBox.addView(tv("Hiika / Faayidaa: ${item.meaning}", 12f, textDark).apply {
                    gravity = Gravity.START
                    setPadding(0, 2, 0, 4)
                })
            }
            if (item.evidence.isNotBlank()) {
                extraBox.addView(tv("Madda / Ragaa: ${item.evidence}", 12f, Color.rgb(90, 70, 10), true).apply {
                    gravity = Gravity.START
                    setPadding(0, 2, 0, 4)
                })
            }
            item.extraFields.forEach { (k, v) ->
                extraBox.addView(tv("$k: $v", 12f, textDark).apply {
                    gravity = Gravity.START
                    setPadding(0, 2, 0, 2)
                })
            }
            card.addView(extraBox, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 4 })
        }

        root.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
    }
}
