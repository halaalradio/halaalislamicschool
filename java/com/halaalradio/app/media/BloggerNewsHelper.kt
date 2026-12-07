package com.halaalradio.app.media

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import com.bumptech.glide.Glide
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object BloggerNewsHelper {

    data class MediaFeedItem(
        val title: String,
        val link: String,
        val date: String = "",
        val imageUrl: String = ""
    )

    private const val BLOG_URL = "https://halaalmedia.blogspot.com/feeds/posts/default?alt=json"
    private const val PREFS = "halaal_news_cache"
    private const val CACHE_KEY = "cached_news"

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var cachedNewsItems: List<MediaFeedItem> = emptyList()

    private var refreshHandler: Handler? = null
    private var refreshRunnable: Runnable? = null

    private fun saveCache(context: Context) {
        try {
            val array = JSONArray()
            cachedNewsItems.forEach { item ->
                val obj = JSONObject().apply {
                    put("title", item.title)
                    put("link", item.link)
                    put("date", item.date)
                    put("imageUrl", item.imageUrl)
                }
                array.put(obj)
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(CACHE_KEY, array.toString()).apply()
        } catch (e: Exception) {
            Log.e("BloggerNews", "Cache save error", e)
        }
    }

    private fun loadCache(context: Context) {
        try {
            val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(CACHE_KEY, null) ?: return
            val array = JSONArray(json)
            val list = mutableListOf<MediaFeedItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    MediaFeedItem(
                        title = obj.optString("title"),
                        link = obj.optString("link"),
                        date = obj.optString("date"),
                        imageUrl = obj.optString("imageUrl")
                    )
                )
            }
            cachedNewsItems = list
        } catch (e: Exception) {
            Log.e("BloggerNews", "Cache load error", e)
        }
    }

    private fun fetchFromBlogger(): List<MediaFeedItem> {
        val connection = URL(BLOG_URL).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) HalaalRadioFM/1.0")

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return emptyList()
            }

            val jsonString = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(jsonString)
            val feed = root.getJSONObject("feed")
            val entries = feed.optJSONArray("entry") ?: return emptyList()

            val result = mutableListOf<MediaFeedItem>()
            for (i in 0 until entries.length()) {
                val entry = entries.getJSONObject(i)
                val title = entry.optJSONObject("title")?.optString("\$t") ?: ""

                var link = ""
                val links = entry.optJSONArray("link")
                if (links != null) {
                    for (j in 0 until links.length()) {
                        val obj = links.getJSONObject(j)
                        if (obj.optString("rel") == "alternate") {
                            link = obj.optString("href")
                            break
                        }
                    }
                }

                val content = entry.optJSONObject("content")?.optString("\$t")
                    ?: entry.optJSONObject("summary")?.optString("\$t") ?: ""

                val imageUrl = Regex(
                    """<img[^>]+src=["']([^"']+)["'][^>]*>""",
                    RegexOption.IGNORE_CASE
                ).find(content)?.groupValues?.get(1) ?: ""

                val date = entry.optJSONObject("published")?.optString("\$t") ?: ""

                if (title.isNotBlank() && link.isNotBlank()) {
                    result.add(MediaFeedItem(title, link, date, imageUrl))
                }
            }
            result
        } finally {
            connection.disconnect()
        }
    }

    fun getLatestNews(context: Context): MediaFeedItem? {
        if (cachedNewsItems.isEmpty()) loadCache(context)
        return if (cachedNewsItems.isNotEmpty()) cachedNewsItems[0] else null
    }

    fun fetchNews(tvLatestNews: TextView, language: String, onLoaded: (() -> Unit)? = null) {
        val context = tvLatestNews.context.applicationContext
        if (cachedNewsItems.isEmpty()) loadCache(context)
        updateMarquee(tvLatestNews, language)
        onLoaded?.invoke()

        executor.execute {
            try {
                val result = fetchFromBlogger()
                if (result.isNotEmpty()) {
                    cachedNewsItems = result
                    saveCache(context)
                }
                tvLatestNews.post {
                    updateMarquee(tvLatestNews, language)
                    onLoaded?.invoke()
                }
            } catch (_: Exception) {
                tvLatestNews.post {
                    updateMarquee(tvLatestNews, language)
                    onLoaded?.invoke()
                }
            }
        }
    }

    private fun updateMarquee(textView: TextView, language: String) {
        val fallback = when (language) {
            "ar" -> "🔴 آخر أخبار حلال ميديا"
            "en" -> "🔴 Latest Halaal Media News"
            else -> "🔴 Oduu haaraa Halaal Media"
        }
        val text = if (cachedNewsItems.isNotEmpty()) {
            cachedNewsItems.joinToString("     •     ") { "🔴 ${it.title}" }
        } else {
            fallback
        }
        textView.apply {
            this.text = "$text     •     "
            setSingleLine(true)
            ellipsize = TextUtils.TruncateAt.MARQUEE
            isFocusable = true
            isFocusableInTouchMode = true
            isSelected = true
            marqueeRepeatLimit = -1
            setHorizontallyScrolling(true)
        }
    }

    fun startAutoRefresh(tvLatestNews: TextView, language: String, onRefreshed: (() -> Unit)? = null) {
        stopAutoRefresh()
        val handler = Handler(Looper.getMainLooper())
        val runnable = object : Runnable {
            override fun run() {
                fetchNews(tvLatestNews, language) { onRefreshed?.invoke() }
                handler.postDelayed(this, 15 * 60 * 1000L)
            }
        }
        refreshHandler = handler
        refreshRunnable = runnable
        handler.post(runnable)
    }

    fun stopAutoRefresh() {
        refreshRunnable?.let { refreshHandler?.removeCallbacks(it) }
        refreshRunnable = null
        refreshHandler = null
    }

    fun openMediaUrl(context: Context, url: String) {
        try {
            val colorScheme = CustomTabColorSchemeParams.Builder()
                .setToolbarColor(Color.rgb(16, 70, 48))
                .build()
            val customTabs = CustomTabsIntent.Builder()
                .setDefaultColorSchemeParams(colorScheme)
                .build()
            customTabs.launchUrl(context, Uri.parse(url))
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Exception) {
                Toast.makeText(context, "Link kana banuun hin danda'amne.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun showNewsDialog(context: Context, language: String) {
        if (cachedNewsItems.isEmpty()) loadCache(context)
        if (cachedNewsItems.isEmpty()) {
            Toast.makeText(context, "Oduun hin jiru ykn internetiin rakkoo qaba.", Toast.LENGTH_SHORT).show()
            return
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(6, 30, 22))
        }

        val header = TextView(context).apply {
            text = when (language) {
                "ar" -> "أخبار حلال ميديا"
                "en" -> "HALAAL MEDIA NEWS"
                else -> "ODUU HAARAA HALAAL MEDIA"
            }
            textSize = 21f
            setTextColor(Color.WHITE)
            setPadding(20, 22, 20, 22)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(16, 70, 48))
            typeface = Typeface.DEFAULT_BOLD
        }

        val listView = ListView(context).apply {
            divider = null
            dividerHeight = 0
            setPadding(12, 8, 12, 8)
            setBackgroundColor(Color.rgb(6, 30, 22))
        }

        container.addView(header)
        container.addView(listView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val adapter = object : BaseAdapter() {
            override fun getCount() = cachedNewsItems.size
            override fun getItem(position: Int) = cachedNewsItems[position]
            override fun getItemId(position: Int) = position.toLong()

            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val item = cachedNewsItems[position]
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(14, 12, 14, 12)
                    gravity = Gravity.CENTER_VERTICAL
                    setBackgroundColor(Color.rgb(6, 30, 22))
                }

                val imageView = ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(140, 100).apply { rightMargin = 12 }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }

                val titleView = TextView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    text = item.title
                    textSize = 15f
                    setTextColor(Color.WHITE)
                    typeface = Typeface.DEFAULT_BOLD
                }

                card.addView(imageView)
                card.addView(titleView)

                if (item.imageUrl.isNotBlank()) {
                    Glide.with(context).load(item.imageUrl).into(imageView)
                } else {
                    imageView.setBackgroundColor(Color.rgb(16, 70, 48))
                }
                return card
            }
        }

        listView.adapter = adapter

        val dialog = AlertDialog.Builder(context, android.R.style.Theme_Material_Light_NoActionBar_Fullscreen)
            .setView(container)
            .create()

        listView.setOnItemClickListener { _, _, position, _ ->
            openMediaUrl(context, cachedNewsItems[position].link)
        }

        dialog.show()
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.window?.statusBarColor = Color.rgb(6, 30, 22)
        dialog.window?.navigationBarColor = Color.rgb(6, 30, 22)
    }
}
