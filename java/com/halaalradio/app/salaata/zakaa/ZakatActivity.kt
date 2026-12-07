
package com.halaalradio.app.salaata.zakaa

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.floor
import kotlin.math.round

class ZakatActivity : AppCompatActivity() {

    private val green = Color.rgb(10, 84, 56)
    private val darkGreen = Color.rgb(4, 41, 27)
    private val gold = Color.rgb(255, 212, 59)
    private val bg = Color.rgb(230, 236, 232)
    private val prefs by lazy {
        getSharedPreferences("halaal_radio_zakaa_3d_state_v2", MODE_PRIVATE)
    }
    private val executor = Executors.newSingleThreadExecutor()

    private val categories = listOf(
        Category("Maallaqa", "money", "💵", "100000"),
        Category("Warqee", "gold", "🪙", "85"),
        Category("Meetii", "silver", "🥈", "595"),
        Category("Daldala", "business", "🏪", "100000"),
        Category("Gaala", "camel", "🐪", "5"),
        Category("Loon", "cattle", "🐄", "30"),
        Category("Re'ee", "sheep_goat", "🐐", "40"),
        Category("Midhaan", "crops", "🌾", "653"),
        Category("Ruqaazii", "rikaz", "⚱️", "85")
    )

    private data class Category(
        val key: String,
        val langKey: String,
        val emoji: String,
        val nisab: String
    )

    private var lang = "om"
    private var selected = "Maallaqa"
    private var held = false
    private var rates = mutableMapOf("USD" to 1.0, "ETB" to 120.0, "SAR" to 3.75)
    private var goldUsd = 85.0
    private var currency = "ETB"

    private lateinit var root: LinearLayout
    private lateinit var categoryGrid: GridLayout
    private lateinit var amountInput: EditText
    private lateinit var goldInput: EditText
    private lateinit var nisabInput: EditText
    private lateinit var currencySpinner: Spinner
    private lateinit var onlineStatus: TextView
    private lateinit var lockBadge: TextView
    private lateinit var categoryTitle: TextView
    private lateinit var ruleNote: TextView
    private lateinit var amountLabel: TextView
    private lateinit var hawlCheck: CheckBox
    private lateinit var hawlRow: LinearLayout
    private lateinit var irrigationGroup: LinearLayout
    private lateinit var rainRadio: RadioButton
    private lateinit var machineRadio: RadioButton
    private lateinit var mixedRadio: RadioButton
    private lateinit var totalText: TextView
    private lateinit var resultText: TextView
    private lateinit var resultTitle: TextView
    private lateinit var holdButton: Button
    private lateinit var fetchButton: Button
    private lateinit var calcButton: Button
    private lateinit var resetButton: Button
    private lateinit var appName: TextView
    private lateinit var headerTitle: TextView
    private lateinit var headerSubtitle: TextView
    private lateinit var amountCard: LinearLayout
    private lateinit var nisabCard: LinearLayout
    private lateinit var resultCard: LinearLayout
    private lateinit var langButtons: LinearLayout

    private val T = mapOf(
        "om" to mapOf(
            "app_name" to "☪ HALAAL RADIO FM",
            "title" to "KALKULAATARA ZAKAA",
            "subtitle" to "Zakaa kee bifa 3D laafaatti shallagi",
            "money" to "Zakaa Maallaqaa",
            "gold" to "Zakaa Warqee",
            "silver" to "Zakaa Meetii",
            "business" to "Zakaa Daldalaa",
            "camel" to "Zakaa Gaalaa",
            "cattle" to "Zakaa Loonii",
            "sheep_goat" to "Zakaa Re'ee",
            "crops" to "Zakaa Midhaanii",
            "rikaz" to "Zakaa Ruqaazii",
            "selected" to "Filatame",
            "select" to "Filadhu",
            "selected_wealth" to "Qabeenya: %s",
            "amount_label" to "Qabeenya Galchi",
            "amount_money" to "Gatii (%s)",
            "gold_grams" to "Warqee (Grama)",
            "silver_grams" to "Meetii (Grama)",
            "camel_amount" to "Baay'ina Gaalaa",
            "cattle_amount" to "Baay'ina Loonaa",
            "goat_amount" to "Baay'ina Re'ee / Hoolaa",
            "crop_amount" to "Baay'ina Midhaanii (Kg)",
            "rikaz_amount" to "Gatii Ruqaazii (%s)",
            "nisab_title" to "NISAABA 85G & ONLINE",
            "currency_label" to "Maallaqa",
            "gold_gram_label" to "Warqee 1g",
            "nisab_field" to "Nisaaba (85g)",
            "hawl" to "Hawl (Waggaa 1) guuteera",
            "rain_water" to "Bishaan Bokkaa / Lagee (10%)",
            "machine_water" to "Machiinaa / Jallisii Baasii Qabu (5%)",
            "mixed_water" to "Wal-makaa Bokkaa fi Machiinaa (7.5%)",
            "result_title" to "WALIIGALA ZAKAA",
            "enter_value" to "Gatii qabeenyaa galchi.",
            "calculate" to "☪ SHALLAGI",
            "reset" to "↻ IRRA DEEBI'I",
            "fetch_btn" to "🌐 Online Fidi",
            "hold_btn" to "📌 Achirra Dhaabbadhu",
            "release_btn" to "🔓 Gadhiisi",
            "enter_correct" to "Qabeenya fi Nisaaba sirrii galchi.",
            "hawl_required" to "Hawl (Waggaa 1) guutuun dirqama.",
            "camel_below" to "Nisaaba gaala 5 gadi jira.",
            "cattle_zakat" to "Loona: %s → %s",
            "cattle_below" to "Nisaaba loon 30 gadi jira.",
            "goat_below" to "Nisaaba re'ee 40 gadi jira.",
            "crop_result" to "Midhaan: %s Kg (%s) → %s Kg",
            "crop_below" to "Nisaaba midhaan 653 Kg gadi jira.",
            "wealth_grams" to "Qabeenya: %sg → Zakaa (2.5%%): %sg",
            "wealth_grams_below" to "Nisaaba (%sg) gadi jira.",
            "wealth_money" to "Qabeenya: %s → Zakaa (2.5%%): %s",
            "rikaz_result" to "Ruqaazii: %s → Zakaa (20%%): %s",
            "nisab_remaining" to "Nisaaba gadi. Hafe: %s",
            "refreshed" to "Haaromfameera.",
            "locked_badge" to "📌 Qabame: %s",
            "unlocked_badge" to "🔓 Auto (85g)",
            "unit_gram" to "Grama",
            "unit_kg" to "Kg",
            "camel_goat_1" to "1 Re'ee / Hoolaa",
            "camel_goat_2" to "2 Re'ee / Hoolaa",
            "camel_goat_3" to "3 Re'ee / Hoolaa",
            "camel_goat_4" to "4 Re'ee / Hoolaa",
            "camel_bint_makhaad" to "1 Bint Makhaad (Gaala 1)",
            "camel_bint_labuun" to "1 Bint Labuun (Gaala 2)",
            "camel_hiqqah" to "1 Hiqqah (Gaala 3)",
            "camel_jazah" to "1 Jaz'ah (Gaala 4)",
            "camel_2_labuun" to "2 Bint Labuun",
            "camel_2_hiqqah" to "2 Hiqqah",
            "camel_hiqqah_part" to "%s Hiqqah",
            "camel_labuun_part" to "%s Bint Labuun",
            "cattle_tabi_part" to "%s Tabii' (1yr)",
            "cattle_musinna_part" to "%s Musinnaa (2yr)",
            "toast_online_ok" to "Gatiin 85g online irraa argameera.",
            "toast_nisab_err" to "Dura nisaaba sirrii galchi.",
            "toast_nisab_held" to "Nisaabni achirra dhaabrateera!",
            "note_money" to "Nisaabni maallaqaa warqee 85g irratti hundaa'a; zakaa 2.5% (Hawl waggaa 1).",
            "note_gold" to "Nisaabni warqee giraama 85; zakaa 2.5% (Hawl waggaa 1).",
            "note_silver" to "Nisaabni meetii giraama 595; zakaa 2.5% (Hawl waggaa 1).",
            "note_business" to "Qabeenya daldalaa nisaaba warqee 85g yoo ga'e zakaa 2.5%.",
            "note_camel" to "Nisaabni gaalaa 5 irraa jalqaba; Hawl waggaa 1 dirqama.",
            "note_cattle" to "Nisaabni loonii 30 irraa jalqaba (30=Tabii', 40=Musinnaa); Hawl waggaa 1.",
            "note_goat" to "Nisaabni re'ee/hoolaa 40 irraa jalqaba; Hawl waggaa 1 dirqama.",
            "note_crops" to "Nisaabni midhaanii 653 Kg; yeroo haamuu/sassaabuu kaffalama (Hawl hin barbaadu).",
            "note_rikaz" to "Qabeenya durii/dhokfamaa argame irratti zakaa 20% (Hawl hin barbaadu)."
        ),
        "en" to mapOf(
            "app_name" to "☪ HALAAL RADIO FM",
            "title" to "ZAKAT CALCULATOR",
            "subtitle" to "Calculate Zakat easily in 3D",
            "money" to "Money Zakat", "gold" to "Gold Zakat",
            "silver" to "Silver Zakat", "business" to "Business Zakat",
            "camel" to "Camel Zakat", "cattle" to "Cattle Zakat",
            "sheep_goat" to "Goat/Sheep Zakat", "crops" to "Crops Zakat",
            "rikaz" to "Rikaz Zakat", "selected" to "Selected",
            "select" to "Select", "selected_wealth" to "Wealth: %s",
            "amount_label" to "Enter Wealth", "amount_money" to "Value (%s)",
            "gold_grams" to "Gold (Grams)", "silver_grams" to "Silver (Grams)",
            "camel_amount" to "Number of Camels", "cattle_amount" to "Number of Cattle",
            "goat_amount" to "Number of Goats/Sheep", "crop_amount" to "Crops (Kg)",
            "rikaz_amount" to "Rikaz Value (%s)", "nisab_title" to "NISAB 85G & ONLINE",
            "currency_label" to "Currency", "gold_gram_label" to "Gold 1g",
            "nisab_field" to "Nisab (85g)", "hawl" to "Hawl (1 year) completed",
            "rain_water" to "Rain / Natural Water (10%)",
            "machine_water" to "Paid Irrigation / Machine (5%)",
            "mixed_water" to "Mixed Rain & Machine (7.5%)",
            "result_title" to "TOTAL ZAKAT", "enter_value" to "Enter wealth to calculate.",
            "calculate" to "☪ CALCULATE", "reset" to "↻ RESET",
            "fetch_btn" to "🌐 Fetch Online", "hold_btn" to "📌 Hold Nisab",
            "release_btn" to "🔓 Release", "enter_correct" to "Enter valid wealth & Nisab.",
            "hawl_required" to "Hawl (1 lunar year) is required.",
            "camel_below" to "Below 5 camels Nisab.",
            "cattle_zakat" to "Cattle: %s → %s", "cattle_below" to "Below 30 cattle Nisab.",
            "goat_below" to "Below 40 goats/sheep Nisab.",
            "crop_result" to "Crops: %s Kg (%s) → %s Kg",
            "crop_below" to "Below 653 Kg crops Nisab.",
            "wealth_grams" to "Wealth: %sg → Zakat (2.5%%): %sg",
            "wealth_grams_below" to "Below Nisab (%sg).",
            "wealth_money" to "Wealth: %s → Zakat (2.5%%): %s",
            "rikaz_result" to "Rikaz: %s → Zakat (20%%): %s",
            "nisab_remaining" to "Below Nisab. Left: %s",
            "refreshed" to "Reset done.", "locked_badge" to "📌 Held: %s",
            "unlocked_badge" to "🔓 Auto (85g)", "unit_gram" to "Grams",
            "unit_kg" to "Kg", "camel_goat_1" to "1 Goat / Sheep",
            "camel_goat_2" to "2 Goats / Sheep", "camel_goat_3" to "3 Goats / Sheep",
            "camel_goat_4" to "4 Goats / Sheep",
            "camel_bint_makhaad" to "1 Bint Makhaad (1yr Camel)",
            "camel_bint_labuun" to "1 Bint Labuun (2yr Camel)",
            "camel_hiqqah" to "1 Hiqqah (3yr Camel)", "camel_jazah" to "1 Jaz'ah (4yr Camel)",
            "camel_2_labuun" to "2 Bint Labuun", "camel_2_hiqqah" to "2 Hiqqah",
            "camel_hiqqah_part" to "%s Hiqqah", "camel_labuun_part" to "%s Bint Labuun",
            "cattle_tabi_part" to "%s Tabi' (1yr)", "cattle_musinna_part" to "%s Musinna (2yr)",
            "toast_online_ok" to "85g gold price updated online.",
            "toast_nisab_err" to "Enter a valid Nisab first.",
            "toast_nisab_held" to "Nisab is now held!",
            "note_money" to "Cash Nisab equals 85g gold; Zakat is 2.5% after 1 lunar year (Hawl).",
            "note_gold" to "Gold Nisab is 85g; Zakat is 2.5% after 1 lunar year (Hawl).",
            "note_silver" to "Silver Nisab is 595g; Zakat is 2.5% after 1 lunar year (Hawl).",
            "note_business" to "Trade inventory above 85g gold Nisab requires 2.5% Zakat after 1 year.",
            "note_camel" to "Camel Zakat starts at 5 camels; 1 lunar year (Hawl) required.",
            "note_cattle" to "Cattle Zakat starts at 30 cattle (30=Tabi', 40=Musinna); 1 year Hawl.",
            "note_goat" to "Sheep/goat Zakat starts at 40 heads; 1 lunar year (Hawl) required.",
            "note_crops" to "Crops Nisab is 653 Kg; due at harvest (no Hawl required).",
            "note_rikaz" to "Buried/found treasure (Rikaz) has 20% Zakat upon finding (no Hawl)."
        ),
        "ar" to mapOf(
            "app_name" to "☪ إذاعة حلال FM",
            "title" to "حاسبة الزكاة",
            "subtitle" to "احسب زكاتك بسهولة ثلاثية الأبعاد",
            "money" to "زكاة النقود", "gold" to "زكاة الذهب",
            "silver" to "زكاة الفضة", "business" to "زكاة التجارة",
            "camel" to "زكاة الإبل", "cattle" to "زكاة البقر",
            "sheep_goat" to "زكاة الغنم", "crops" to "زكاة الزروع",
            "rikaz" to "زكاة الركاز", "selected" to "مختار",
            "select" to "اختر", "selected_wealth" to "المال: %s",
            "amount_label" to "أدخل المال", "amount_money" to "القيمة (%s)",
            "gold_grams" to "الذهب (غرام)", "silver_grams" to "الفضة (غرام)",
            "camel_amount" to "عدد الإبل", "cattle_amount" to "عدد البقر",
            "goat_amount" to "عدد الغنم / الماعز", "crop_amount" to "المحصول (كغ)",
            "rikaz_amount" to "قيمة الركاز (%s)", "nisab_title" to "نصاب 85غ وأونلاين",
            "currency_label" to "العملة", "gold_gram_label" to "ذهب 1غ",
            "nisab_field" to "النصاب (85غ)", "hawl" to "اكتمل الحول (سنة قمرية)",
            "rain_water" to "سقي المطر / الأنهار (10٪)",
            "machine_water" to "سقي الآلة / بكلفة (5٪)",
            "mixed_water" to "مختلط مطر وآلة (7.5٪)",
            "result_title" to "إجمالي الزكاة", "enter_value" to "أدخل قيمة المال.",
            "calculate" to "☪ احسب", "reset" to "↻ إعادة",
            "fetch_btn" to "🌐 جلب أونلاين", "hold_btn" to "📌 تثبيت النصاب",
            "release_btn" to "🔓 إلغاء التثبيت",
            "enter_correct" to "أدخل المال والنصاب بشكل صحيح.",
            "hawl_required" to "يجب اكتمال الحول.",
            "camel_below" to "أقل من نصاب الإبل (5).",
            "cattle_zakat" to "البقر: %s ← %s",
            "cattle_below" to "أقل من نصاب البقر (30).",
            "goat_below" to "أقل من نصاب الغنم (40).",
            "crop_result" to "المحصول: %s كغ (%s) ← %s كغ",
            "crop_below" to "أقل من نصاب الزروع (653 كغ).",
            "wealth_grams" to "المال: %sغ ← الزكاة (2.5٪): %sغ",
            "wealth_grams_below" to "أقل من النصاب (%sغ).",
            "wealth_money" to "المال: %s ← الزكاة (2.5٪): %s",
            "rikaz_result" to "الركاز: %s ← الزكاة (20٪): %s",
            "nisab_remaining" to "أقل من النصاب. المتبقي: %s",
            "refreshed" to "تم التحديث.", "locked_badge" to "📌 مثبّت: %s",
            "unlocked_badge" to "🔓 تلقائي (85غ)", "unit_gram" to "غرام",
            "unit_kg" to "كغ", "camel_goat_1" to "1 شاة",
            "camel_goat_2" to "2 شاتان", "camel_goat_3" to "3 شياه",
            "camel_goat_4" to "4 شياه", "camel_bint_makhaad" to "1 بنت مخاض (إبل 1 سنة)",
            "camel_bint_labuun" to "1 بنت لبون (إبل 2 سنة)",
            "camel_hiqqah" to "1 حقة (إبل 3 سنوات)", "camel_jazah" to "1 جذعة (إبل 4 سنوات)",
            "camel_2_labuun" to "2 بنت لبون", "camel_2_hiqqah" to "2 حقة",
            "camel_hiqqah_part" to "%s حقة", "camel_labuun_part" to "%s بنت لبون",
            "cattle_tabi_part" to "%s تبيع (1 سنة)", "cattle_musinna_part" to "%s مسنة (2 سنة)",
            "toast_online_ok" to "تم تحديث سعر 85غ أونلاين.",
            "toast_nisab_err" to "أدخل نصاباً صحيحاً أولاً.",
            "toast_nisab_held" to "تم تثبيت النصاب!",
            "note_money" to "نصاب النقود 85غ ذهب؛ الزكاة 2.5٪ بعد تمام الحول.",
            "note_gold" to "نصاب الذهب 85غ؛ الزكاة 2.5٪ بعد تمام الحول.",
            "note_silver" to "نصاب الفضة 595غ؛ الزكاة 2.5٪ بعد تمام الحول.",
            "note_business" to "عروض التجارة إذا بلغت نصاب 85غ ذهب ففيها 2.5٪ بعد الحول.",
            "note_camel" to "زكاة الإبل تبدأ من 5 مع اشتراط الحول.",
            "note_cattle" to "زكاة البقر تبدأ من 30 (30 تبيع، 40 مسنة) مع الحول.",
            "note_goat" to "زكاة الغنم تبدأ من 40 مع اشتراط الحول.",
            "note_crops" to "نصاب الزروع 653 كغ وتجب يوم الحصاد بلا حول.",
            "note_rikaz" to "الركاز فيه الخمس (20٪) وقت وجوده بلا حول."
        )
    )

    private fun tr(key: String): String =
        T[lang]?.get(key) ?: T["om"]?.get(key) ?: key

    private fun tpl(key: String, vararg args: Any): String {
        var value = tr(key)
        args.forEach { value = value.replaceFirst("%s", it.toString()) }
        return value
    }

    private fun fmt(value: Double): String {
        val locale = if (lang == "ar") Locale("ar", "EG") else Locale.US
        return NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }.format(value)
    }

    private fun money(value: Double) = "${fmt(value)} $currency"

    private fun numberInput(hint: String = ""): EditText {
        return EditText(this).apply {
            this.hint = hint
            textSize = 14f
            setTextColor(Color.rgb(24, 34, 28))
            setHintTextColor(Color.GRAY)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                    android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or
                    android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
            setPadding(12, 7, 12, 7)
            background = shape(Color.rgb(245, 249, 247), 9, Color.rgb(190, 203, 195))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(43)
            )
        }
    }

    private fun shape(color: Int, radius: Int, stroke: Int = Color.TRANSPARENT): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(
        value: String,
        size: Float = 13f,
        color: Int = Color.rgb(24, 34, 28),
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
    }

    private fun label(value: String) = text(value, 12f, Color.rgb(24, 34, 28), true)

    private fun card(color: Int = Color.WHITE): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = shape(color, 14, Color.rgb(203, 214, 207))
            elevation = dp(5).toFloat()
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(9)
            }
        }
    }

    private fun addGap(parent: LinearLayout, height: Int = 7) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun addLabel(parent: LinearLayout, value: String) {
        parent.addView(label(value))
        addGap(parent, 4)
    }

    private fun button(value: String, color: Int): Button {
        return Button(this).apply {
            text = value
            textSize = 11f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = shape(color, 10)
            elevation = dp(3).toFloat()
            minHeight = dp(40)
            setPadding(dp(5), 0, dp(5), 0)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadState()
        buildScreen()
        applyLanguage()
        selectCategory(selected, false)
        fetchOnline()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(bg)
            isFillViewport = true
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(9), dp(10), dp(15))
            layoutDirection = if (lang == "ar") View.LAYOUT_DIRECTION_RTL
            else View.LAYOUT_DIRECTION_LTR
        }
        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(13), dp(12), dp(13), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(16, 118, 79), green, darkGreen)
            ).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), gold)
            }
            elevation = dp(6).toFloat()
        }
        root.addView(header, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(9)
        })

        appName = text("", 11f, gold, true)
        headerTitle = text("", 20f, Color.WHITE, true)
        headerSubtitle = text("", 11f, Color.rgb(223, 242, 231))
        header.addView(appName)
        header.addView(headerTitle)
        header.addView(headerSubtitle)

        langButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        header.addView(langButtons)

        categoryGrid = GridLayout(this).apply {
            columnCount = 3
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        root.addView(categoryGrid, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(9)
        })

        amountCard = card()
        root.addView(amountCard)

        categoryTitle = text("", 13f, green, true)
        amountCard.addView(categoryTitle)
        addGap(amountCard, 7)
        amountLabel = label("")
        amountCard.addView(amountLabel)
        addGap(amountCard, 4)
        amountInput = numberInput()
        amountCard.addView(amountInput)

        addGap(amountCard, 8)
        ruleNote = text("", 11f, Color.rgb(85, 102, 92))
        ruleNote.setPadding(dp(8), dp(7), dp(8), dp(7))
        ruleNote.background = shape(Color.rgb(242, 247, 244), 7, green)
        amountCard.addView(ruleNote)

        irrigationGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        amountCard.addView(irrigationGroup)
        val irrigationRadios = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
        }
        rainRadio = RadioButton(this)
        machineRadio = RadioButton(this)
        mixedRadio = RadioButton(this)
        irrigationRadios.addView(rainRadio)
        irrigationRadios.addView(machineRadio)
        irrigationRadios.addView(mixedRadio)
        rainRadio.isChecked = true
        irrigationGroup.addView(irrigationRadios)

        hawlRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        hawlCheck = CheckBox(this).apply {
            isChecked = true
            buttonTintList = android.content.res.ColorStateList.valueOf(green)
        }
        hawlRow.addView(hawlCheck)
        amountCard.addView(hawlRow)

        nisabCard = card()
        root.addView(nisabCard)

        val nisabTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nisabCard.addView(nisabTop)
        val nisabHeading = text("", 13f, green, true)
        nisabTop.addView(nisabHeading, LinearLayout.LayoutParams(0, -2, 1f))
        fetchButton = button("", green)
        nisabTop.addView(fetchButton)

        addGap(nisabCard, 8)
        val currencyRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        nisabCard.addView(currencyRow)

        val currencyColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        currencyRow.addView(currencyColumn, LinearLayout.LayoutParams(0, -2, 1f))
        currencyColumn.addView(label(""))
        currencySpinner = Spinner(this)
        currencySpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("ETB", "USD", "SAR")
        )
        currencyColumn.addView(currencySpinner)

        val goldColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), 0, 0, 0)
        }
        currencyRow.addView(goldColumn, LinearLayout.LayoutParams(0, -2, 1f))
        goldColumn.addView(label(""))
        goldInput = numberInput("1g")
        goldColumn.addView(goldInput)

        onlineStatus = text("Online: ...", 11f, darkGreen, true)
        nisabCard.addView(onlineStatus)
        addGap(nisabCard, 5)
        lockBadge = text("", 10f, Color.rgb(92, 61, 0), true)
        lockBadge.background = shape(Color.rgb(255, 249, 219), 20, Color.rgb(212, 160, 23))
        lockBadge.setPadding(dp(8), dp(5), dp(8), dp(5))
        nisabCard.addView(lockBadge)
        addGap(nisabCard, 8)
        nisabCard.addView(label(""))
        nisabInput = numberInput()
        nisabCard.addView(nisabInput)

        resultCard = card( green )
        resultCard.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(15, 115, 77), green, darkGreen)
        ).apply {
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), gold)
        }
        resultCard.gravity = Gravity.CENTER
        root.addView(resultCard, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(9)
        })
        resultTitle = text("", 11f, gold, true)
        totalText = text("0 ETB", 22f, Color.WHITE, true)
        resultText = text("", 11f, Color.WHITE)
        resultText.gravity = Gravity.CENTER
        totalText.gravity = Gravity.CENTER
        resultTitle.gravity = Gravity.CENTER
        resultCard.addView(resultTitle)
        resultCard.addView(totalText)
        resultCard.addView(resultText)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        root.addView(actions)

        holdButton = button("", Color.rgb(170, 119, 0))
        calcButton = button("", green)
        resetButton = button("", Color.rgb(84, 94, 88))
        actions.addView(holdButton, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginEnd = dp(3)
        })
        actions.addView(calcButton, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        })
        actions.addView(resetButton, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(3)
        })

        fetchButton.setOnClickListener { fetchOnline() }
        calcButton.setOnClickListener { calculate() }
        resetButton.setOnClickListener { resetCalculator() }
        holdButton.setOnClickListener { toggleHold() }

        amountInput.addTextChangedListener(watcher { calculate() })
        nisabInput.addTextChangedListener(watcher {
            updateLockBadge()
            saveState()
            calculate()
        })
        goldInput.addTextChangedListener(watcher {
            val v = goldInput.number()
            val rate = rates[currency] ?: 1.0
            if (v > 0 && rate > 0) goldUsd = v / rate
            syncNisab()
            saveState()
            calculate()
        })
        hawlCheck.setOnCheckedChangeListener { _, _ -> calculate() }
        rainRadio.setOnCheckedChangeListener { _, checked -> if (checked) calculate() }
        machineRadio.setOnCheckedChangeListener { _, checked -> if (checked) calculate() }
        mixedRadio.setOnCheckedChangeListener { _, checked -> if (checked) calculate() }

        currencySpinner.setSelection(listOf("ETB", "USD", "SAR").indexOf(currency).coerceAtLeast(0))
        currencySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                val newCurrency = listOf("ETB", "USD", "SAR")[position]
                if (currency != newCurrency) {
                    currency = newCurrency
                    goldInput.setText((goldUsd * (rates[currency] ?: 1.0)).round2().toString())
                    syncNisab()
                    saveState()
                    updateLabels()
                    calculate()
                }
            }
        }
    }

    private fun watcher(action: () -> Unit): android.text.TextWatcher =
        object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                action()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }

    private fun EditText.number(): Double =
        text.toString().replace(",", "").trim().toDoubleOrNull() ?: 0.0

    private fun Double.round2() = round(this * 100.0) / 100.0

    private fun isMoney() = selected == "Maallaqa" || selected == "Daldala"
    private fun noHawl() = selected == "Midhaan" || selected == "Ruqaazii"

    private fun noteKey() = when (selected) {
        "Warqee" -> "note_gold"
        "Meetii" -> "note_silver"
        "Daldala" -> "note_business"
        "Gaala" -> "note_camel"
        "Loon" -> "note_cattle"
        "Re'ee" -> "note_goat"
        "Midhaan" -> "note_crops"
        "Ruqaazii" -> "note_rikaz"
        else -> "note_money"
    }

    private fun amountHint(): String = when (selected) {
        "Warqee" -> tr("gold_grams")
        "Meetii" -> tr("silver_grams")
        "Gaala" -> tr("camel_amount")
        "Loon" -> tr("cattle_amount")
        "Re'ee" -> tr("goat_amount")
        "Midhaan" -> tr("crop_amount")
        "Ruqaazii" -> tpl("rikaz_amount", currency)
        else -> tpl("amount_money", currency)
    }

    private fun selectCategory(key: String, clearAmount: Boolean = true) {
        selected = key
        val meta = categories.first { it.key == key }

        categoryTitle.text = tpl("selected_wealth", tr(meta.langKey))
        amountLabel.text = tr("amount_label")
        amountInput.hint = amountHint()
        if (clearAmount) amountInput.setText("")
        ruleNote.text = tr(noteKey())

        irrigationGroup.visibility = if (key == "Midhaan") View.VISIBLE else View.GONE
        hawlRow.visibility = if (noHawl()) View.GONE else View.VISIBLE

        if (!held) {
            nisabInput.setText(
                if (isMoney()) (goldInput.number() * 85).round2().toString()
                else meta.nisab
            )
        }

        when (key) {
            "Warqee", "Meetii" -> totalText.text = "0 ${tr("unit_gram")}"
            "Midhaan" -> totalText.text = "0 ${tr("unit_kg")}"
            "Gaala", "Loon", "Re'ee" -> totalText.text = "0"
            else -> totalText.text = "0 $currency"
        }

        updateLockBadge()
        renderCategories()
        saveState()
        calculate()
    }

    private fun renderCategories() {
        categoryGrid.removeAllViews()
        categories.forEach { cat ->
            val selectedNow = cat.key == selected
            val box = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(3), dp(7), dp(3), dp(7))
                background = shape(
                    if (selectedNow) Color.rgb(255, 242, 190) else Color.WHITE,
                    11,
                    if (selectedNow) Color.rgb(184, 130, 0) else Color.rgb(203, 214, 207)
                )
                elevation = dp(if (selectedNow) 5 else 2).toFloat()
                setOnClickListener { selectCategory(cat.key) }
            }
            box.addView(text(cat.emoji, 19f))
            box.addView(text(tr(cat.langKey), 10f, darkGreen, true))
            box.addView(text(
                if (selectedNow) "✓ ${tr("selected")}" else "＋ ${tr("select")}",
                9f, Color.DKGRAY
            ))
            val lp = GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(4))
            }
            categoryGrid.addView(box, lp)
        }
    }

    private fun updateLabels() {
        appName.text = tr("app_name")
        headerTitle.text = tr("title")
        headerSubtitle.text = tr("subtitle")
        resultTitle.text = tr("result_title")
        calcButton.text = tr("calculate")
        resetButton.text = tr("reset")
        fetchButton.text = tr("fetch_btn")
        holdButton.text = if (held) tr("release_btn") else tr("hold_btn")
        amountLabel.text = tr("amount_label")
        ruleNote.text = tr(noteKey())
        categoryTitle.text = tpl("selected_wealth", tr(categories.first { it.key == selected }.langKey))
        amountInput.hint = amountHint()
        hawlCheck.text = tr("hawl")
        rainRadio.text = tr("rain_water")
        machineRadio.text = tr("machine_water")
        mixedRadio.text = tr("mixed_water")
    }

    private fun applyLanguage() {
        root.layoutDirection = if (lang == "ar") View.LAYOUT_DIRECTION_RTL
        else View.LAYOUT_DIRECTION_LTR

        langButtons.removeAllViews()
        listOf("om" to "Afaan Oromoo", "en" to "English", "ar" to "العربية")
            .forEach { (code, name) ->
                val b = button(name, if (lang == code) Color.rgb(212, 155, 0) else darkGreen)
                b.setTextColor(if (lang == code) darkGreen else Color.WHITE)
                langButtons.addView(b, LinearLayout.LayoutParams(-2, dp(34)).apply {
                    setMargins(dp(3), dp(5), dp(3), dp(2))
                })
                b.setOnClickListener {
                    lang = code
                    applyLanguage()
                    updateLabels()
                    renderCategories()
                    updateLockBadge()
                    calculate()
                    saveState()
                }
            }
        updateLabels()
        renderCategories()
    }

    private fun updateLockBadge() {
        val n = nisabInput.number()
        val display = if (isMoney() || selected == "Ruqaazii") money(n) else fmt(n)
        lockBadge.text = if (held) tpl("locked_badge", display) else tr("unlocked_badge")
        holdButton.text = if (held) tr("release_btn") else tr("hold_btn")
    }

    private fun syncNisab() {
        if (held) {
            updateLockBadge()
            return
        }
        if (isMoney()) {
            val price = goldInput.number()
            if (price > 0) nisabInput.setText((price * 85).round2().toString())
        } else {
            nisabInput.setText(categories.first { it.key == selected }.nisab)
        }
        updateLockBadge()
    }

    private fun toggleHold() {
        if (held) {
            held = false
            syncNisab()
            saveState()
            calculate()
            toast(tr("release_btn"))
            return
        }
        if (nisabInput.number() <= 0) {
            toast(tr("toast_nisab_err"))
            return
        }
        held = true
        updateLockBadge()
        saveState()
        calculate()
        toast(tr("toast_nisab_held"))
    }

    private fun fetchOnline() {
        fetchButton.isEnabled = false
        onlineStatus.text = "⏳ Online..."
        executor.execute {
            try {
                var newRates = rates.toMutableMap()
                var newGoldUsd = goldUsd

                val fxConnection = URL("https://open.er-api.com/v6/latest/USD")
                    .openConnection() as HttpURLConnection
                fxConnection.connectTimeout = 12000
                fxConnection.readTimeout = 12000
                fxConnection.requestMethod = "GET"
                val fxText = fxConnection.inputStream.bufferedReader().use { it.readText() }
                fxConnection.disconnect()

                val fxJson = JSONObject(fxText)
                val fx = fxJson.optJSONObject("rates")
                if (fx != null) {
                    newRates["USD"] = 1.0
                    if (fx.has("ETB")) newRates["ETB"] = fx.getDouble("ETB")
                    if (fx.has("SAR")) newRates["SAR"] = fx.getDouble("SAR")
                }

                val goldConnection = URL("https://api.gold-api.com/price/XAU")
                    .openConnection() as HttpURLConnection
                goldConnection.connectTimeout = 12000
                goldConnection.readTimeout = 12000
                goldConnection.requestMethod = "GET"
                val goldText = goldConnection.inputStream.bufferedReader().use { it.readText() }
                goldConnection.disconnect()

                val ouncePrice = JSONObject(goldText).optDouble("price", 0.0)
                if (ouncePrice > 0) newGoldUsd = ouncePrice / 31.1034768

                rates = newRates
                goldUsd = newGoldUsd

                runOnUiThread {
                    val rate = rates[currency] ?: 1.0
                    val gramPrice = goldUsd * rate
                    goldInput.setText(gramPrice.round2().toString())

                    val nisab85 = gramPrice * 85
                    onlineStatus.text =
                        "✅ 1g: ${fmt(gramPrice)} $currency | 85g: ${fmt(nisab85)} $currency"

                    if (!held && isMoney()) {
                        nisabInput.setText(nisab85.round2().toString())
                    }
                    updateLockBadge()
                    saveState()
                    calculate()
                    toast(tr("toast_online_ok"))
                    fetchButton.isEnabled = true
                }
            } catch (_: Exception) {
                runOnUiThread {
                    val rate = rates[currency] ?: 1.0
                    if (goldInput.number() <= 0) {
                        goldInput.setText((goldUsd * rate).round2().toString())
                    }
                    onlineStatus.text = "⚠ Offline ($currency)"
                    syncNisab()
                    calculate()
                    fetchButton.isEnabled = true
                }
            }
        }
    }

    private fun camelZakat(n: Int): String? {
        if (n < 5) return null
        if (n <= 9) return tr("camel_goat_1")
        if (n <= 14) return tr("camel_goat_2")
        if (n <= 19) return tr("camel_goat_3")
        if (n <= 24) return tr("camel_goat_4")
        if (n <= 35) return tr("camel_bint_makhaad")
        if (n <= 45) return tr("camel_bint_labuun")
        if (n <= 60) return tr("camel_hiqqah")
        if (n <= 75) return tr("camel_jazah")
        if (n <= 90) return tr("camel_2_labuun")
        if (n <= 120) return tr("camel_2_hiqqah")

        val hiqqah = n / 50
        val rem = n % 50
        val labuun = rem / 40
        val parts = mutableListOf<String>()
        if (hiqqah > 0) parts.add(tpl("camel_hiqqah_part", hiqqah))
        if (labuun > 0) parts.add(tpl("camel_labuun_part", labuun))
        if (parts.isEmpty()) parts.add(tpl("camel_hiqqah_part", 1))
        return parts.joinToString(" + ")
    }

    private fun goatZakat(n: Int): Int = when {
        n < 40 -> 0
        n <= 120 -> 1
        n <= 200 -> 2
        n <= 399 -> 3
        else -> n / 100
    }

    private fun cattleZakat(n: Int): String? {
        if (n < 30) return null
        var tabi = 0
        var musinna = 0
        var rem = n
        while (rem >= 30) {
            if (rem % 40 == 0) {
                musinna += rem / 40
                rem = 0
                break
            }
            rem -= 30
            tabi++
        }
        val parts = mutableListOf<String>()
        if (tabi > 0) parts.add(tpl("cattle_tabi_part", tabi))
        if (musinna > 0) parts.add(tpl("cattle_musinna_part", musinna))
        return parts.joinToString(", ").ifEmpty { tpl("cattle_tabi_part", 1) }
    }

    private fun calculate() {
        val amount = amountInput.number()
        val nisab = nisabInput.number()

        if (amount <= 0 || nisab <= 0) {
            totalText.text = when (selected) {
                "Warqee", "Meetii" -> "0 ${tr("unit_gram")}"
                "Midhaan" -> "0 ${tr("unit_kg")}"
                "Gaala", "Loon", "Re'ee" -> "0"
                else -> "0 $currency"
            }
            resultText.text = tr("enter_correct")
            return
        }

        if (!hawlCheck.isChecked && !noHawl()) {
            totalText.text = "0"
            resultText.text = tr("hawl_required")
            return
        }

        when (selected) {
            "Gaala" -> {
                val n = floor(amount).toInt()
                val due = if (n >= maxOf(5, nisab.toInt())) camelZakat(n) else null
                if (due != null) {
                    totalText.text = due
                    resultText.text = "${fmt(n.toDouble())} → $due"
                } else {
                    totalText.text = "0"
                    resultText.text = tr("camel_below")
                }
            }

            "Loon" -> {
                val n = floor(amount).toInt()
                val due = if (n >= maxOf(30, nisab.toInt())) cattleZakat(n) else null
                if (due != null) {
                    totalText.text = due
                    resultText.text = tpl("cattle_zakat", fmt(n.toDouble()), due)
                } else {
                    totalText.text = "0"
                    resultText.text = tr("cattle_below")
                }
            }

            "Re'ee" -> {
                val n = floor(amount).toInt()
                val due = if (n >= maxOf(40, nisab.toInt())) goatZakat(n) else 0
                if (due > 0) {
                    val label = if (due == 1) tr("camel_goat_1")
                    else "${fmt(due.toDouble())} (${tr("sheep_goat")})"
                    totalText.text = label
                    resultText.text = "${fmt(n.toDouble())} → $label"
                } else {
                    totalText.text = "0"
                    resultText.text = tr("goat_below")
                }
            }

            "Midhaan" -> {
                if (amount >= nisab) {
                    val rate: Double
                    val percent: String
                    when {
                        machineRadio.isChecked -> {
                            rate = 0.05
                            percent = "5%"
                        }
                        mixedRadio.isChecked -> {
                            rate = 0.075
                            percent = "7.5%"
                        }
                        else -> {
                            rate = 0.10
                            percent = "10%"
                        }
                    }
                    val due = amount * rate
                    totalText.text = "${fmt(due)} ${tr("unit_kg")}"
                    resultText.text = tpl(
                        "crop_result", fmt(amount), percent, fmt(due)
                    )
                } else {
                    totalText.text = "0 ${tr("unit_kg")}"
                    resultText.text = tr("crop_below")
                }
            }

            "Ruqaazii" -> {
                val due = amount * 0.20
                totalText.text = money(due)
                resultText.text = tpl("rikaz_result", money(amount), money(due))
            }

            "Warqee", "Meetii" -> {
                if (amount >= nisab) {
                    val due = amount * 0.025
                    totalText.text = "${fmt(due)} ${tr("unit_gram")}"
                    resultText.text = tpl("wealth_grams", fmt(amount), fmt(due))
                } else {
                    totalText.text = "0 ${tr("unit_gram")}"
                    resultText.text = tpl("wealth_grams_below", fmt(nisab))
                }
            }

            else -> {
                if (amount >= nisab) {
                    val due = amount * 0.025
                    totalText.text = money(due)
                    resultText.text = tpl("wealth_money", money(amount), money(due))
                } else {
                    totalText.text = "0 $currency"
                    resultText.text = tpl("nisab_remaining", money(nisab - amount))
                }
            }
        }
    }

    private fun resetCalculator() {
        held = false
        amountInput.setText("")
        hawlCheck.isChecked = true
        rainRadio.isChecked = true
        selectCategory("Maallaqa")
        syncNisab()
        saveState()
        totalText.text = "0 $currency"
        resultText.text = tr("enter_value")
        toast(tr("refreshed"))
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun saveState() {
        prefs.edit()
            .putString("lang", lang)
            .putString("selectedCategory", selected)
            .putString("currency", currency)
            .putString("goldGramPrice", goldInput.text.toString())
            .putString("nisabValue", nisabInput.text.toString())
            .putBoolean("isNisabHeld", held)
            .putString("fxRatesFromUsd", JSONObject(rates as Map<*, *>).toString())
            .putFloat("goldPricePerGramUsd", goldUsd.toFloat())
            .apply()
    }

    private fun loadState() {
        lang = prefs.getString("lang", "om") ?: "om"
        if (lang !in listOf("om", "en", "ar")) lang = "om"

        selected = prefs.getString("selectedCategory", "Maallaqa") ?: "Maallaqa"
        if (categories.none { it.key == selected }) selected = "Maallaqa"

        currency = prefs.getString("currency", "ETB") ?: "ETB"
        if (currency !in listOf("ETB", "USD", "SAR")) currency = "ETB"

        held = prefs.getBoolean("isNisabHeld", false)
        goldUsd = prefs.getFloat("goldPricePerGramUsd", 85f).toDouble()

        try {
            val savedRates = JSONObject(prefs.getString("fxRatesFromUsd", "{}") ?: "{}")
            listOf("USD", "ETB", "SAR").forEach {
                if (savedRates.has(it)) rates[it] = savedRates.getDouble(it)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
