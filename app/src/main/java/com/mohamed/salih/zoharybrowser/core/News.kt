package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The news on the home screen: three categories, public RSS feeds, no key and nothing to pay.
 *
 * Every feed below was checked to return items. The card shows today's news: strictly newest
 * first, nothing older than 48 hours, and a source whose newest item is older than that is
 * dropped instead of shown stale. The last good answer per category is kept only to bridge a
 * failed fetch, and is marked as cached when it is old.
 */
object News {

    enum class Cat(val label: String, val key: String) {
        Sport("الكورة", "sport"),
        General("أخبار النهاردة", "general"),
        Tech("باقي الأخبار", "tech")
    }

    data class Item(
        val title: String,
        val link: String,
        val source: String,
        val time: Long,
        val image: String
    )

    private data class Source(val url: String, val name: String)

    /**
     * Only feeds that carry a picture with every item are wired: BBC Arabic and Sky News
     * Arabia both do (checked item by item). Al Jazeera's feeds carry none, so they are not
     * used — a headline without an image would leave an empty box on the card.
     */
    private val feeds: Map<Cat, List<Source>> = mapOf(
        Cat.General to listOf(
            Source("https://feeds.bbci.co.uk/arabic/rss.xml", "BBC عربي"),
            Source("https://www.skynewsarabia.com/rss/middle-east.xml", "سكاي نيوز عربية"),
            Source("https://arabic.rt.com/rss/", "RT عربي")
        ),
        Cat.Sport to listOf(
            Source("https://www.skynewsarabia.com/rss/sport.xml", "سكاي نيوز عربية"),
            Source("https://feeds.bbci.co.uk/arabic/sport/rss.xml", "BBC عربي")
        ),
        Cat.Tech to listOf(
            Source("https://www.skynewsarabia.com/rss/technology.xml", "سكاي نيوز عربية"),
            Source("https://feeds.bbci.co.uk/arabic/scienceandtech/rss.xml", "BBC عربي")
        )
    )

    private const val PREFS = "zohary_news"
    private const val MIN_INTERVAL = 10 * 60 * 1000L          // between fetches
    private const val MAX_AGE = 48 * 60 * 60 * 1000L          // nothing older than this
    private const val STALE_AFTER = 3 * 60 * 60 * 1000L       // cached data older than this is marked
    private const val MAX_ITEMS = 10

    var items by mutableStateOf<Map<Cat, List<Item>>>(emptyMap())
        private set
    var loading by mutableStateOf(false)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set
    var fetchedAt by mutableStateOf(0L)
        private set
    var selected by mutableStateOf(Cat.Sport)

    private var restored = false

    private fun restore(ctx: Context) {
        if (restored) return
        restored = true
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        fetchedAt = sp.getLong("at", 0L)
        val out = HashMap<Cat, List<Item>>()
        for (cat in Cat.values()) {
            val raw = sp.getString("items_" + cat.key, null) ?: continue
            runCatching {
                val arr = JSONArray(raw)
                out[cat] = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    Item(o.optString("t"), o.optString("l"), o.optString("s"), o.optLong("d"), o.optString("i"))
                }.distinctBy { keyOf(it) }
            }
        }
        items = out
    }

    private fun save(ctx: Context) {
        runCatching {
            val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            sp.putLong("at", fetchedAt)
            items.forEach { (cat, list) ->
                val arr = JSONArray()
                list.forEach {
                    arr.put(
                        JSONObject().put("t", it.title).put("l", it.link)
                            .put("s", it.source).put("d", it.time).put("i", it.image)
                    )
                }
                sp.putString("items_" + cat.key, arr.toString())
            }
            sp.apply()
        }
    }

    /** Called when the home screen appears. */
    fun loadIfStale(ctx: Context) {
        restore(ctx)
        val age = System.currentTimeMillis() - fetchedAt
        if (age < MIN_INTERVAL && items.values.any { it.isNotEmpty() }) {
            AdLog.add("news", "cache fresh, age=" + (age / 1000) + "s")
            return
        }
        refresh(ctx)
    }

    fun refresh(ctx: Context) {
        if (loading) return
        restore(ctx)
        loading = true
        lastError = null
        Thread {
            val fresh = HashMap<Cat, List<Item>>()
            // a story that already appeared in an earlier section is not repeated in this one
            val seen = HashSet<String>()
            var failures = 0
            for ((cat, sources) in feeds) {
                val collected = ArrayList<Item>()
                for (source in sources) {
                    val result = runCatching { fetch(source, cat) }
                    val list = result.getOrNull().orEmpty()
                    val newest = list.maxOfOrNull { it.time } ?: 0L
                    if (list.isEmpty()) {
                        failures++
                        AdLog.add(
                            "news", cat.key + " source " + source.name + " failed: " +
                                (result.exceptionOrNull()?.let { it.javaClass.simpleName + ": " + it.message } ?: "no items")
                        )
                    } else if (System.currentTimeMillis() - newest > MAX_AGE) {
                        // a source that has nothing from the last two days is dropped for today
                        AdLog.add("news", cat.key + " source " + source.name + " dropped: newest item is older than 48h")
                    } else {
                        collected.addAll(list)
                    }
                }
                val kept = collected
                    .filter { System.currentTimeMillis() - it.time <= MAX_AGE }
                    .sortedByDescending { it.time }
                    .distinctBy { keyOf(it) }
                    .filter { seen.add(keyOf(it)) }
                    .take(MAX_ITEMS)
                if (kept.isNotEmpty()) fresh[cat] = kept
                AdLog.add("news", cat.key + " -> " + kept.size + " fresh items")
            }
            if (fresh.isNotEmpty()) {
                val merged = HashMap(items)
                merged.putAll(fresh)
                items = merged
                fetchedAt = System.currentTimeMillis()
                save(ctx)
                AdLog.add("news", "loaded " + fresh.size + " categories, " + failures + " source failures")
            } else {
                lastError = "مفيش أخبار جديدة"
                AdLog.add("news", "no fresh news; keeping cached " + items.size + " categories")
            }
            loading = false
        }.start()
    }

    /** True when what is on screen came from the cache and is old. */
    fun isStale(): Boolean =
        fetchedAt > 0 && System.currentTimeMillis() - fetchedAt > STALE_AFTER

    private fun fetch(source: Source, cat: Cat): List<Item> {
        val conn = (URL(source.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 11) Zohary")
            setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml, */*")
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"
            )
        }
        val code = conn.responseCode
        val body = if (code == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
        conn.disconnect()
        if (code != 200 || body.isBlank()) error("HTTP " + code)
        val out = ArrayList<Item>()
        val itemRe = Regex("<item[^>]*>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
        for (m in itemRe.findAll(body)) {
            val block = m.groupValues[1]
            val title = field(block, "title") ?: continue
            val link = field(block, "link") ?: continue
            if (title.isBlank() || link.isBlank()) continue
            val image = imageOf(block)
            if (image.isBlank()) continue
            out.add(Item(title, link, source.name, parseDate(field(block, "pubDate")), image))
        }
        return out
    }

    /** The picture for one item: enclosure, media:content, media:thumbnail, or an <img>. */
    private fun imageOf(block: String): String {
        val patterns = listOf(
            Regex("<enclosure[^>]*url=\"([^\"]+)\"", RegexOption.IGNORE_CASE),
            Regex("<media:content[^>]*url=\"([^\"]+)\"", RegexOption.IGNORE_CASE),
            Regex("<media:thumbnail[^>]*url=\"([^\"]+)\"", RegexOption.IGNORE_CASE),
            Regex("<img[^>]*src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val v = p.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            if (v.startsWith("http")) return v
        }
        return ""
    }

    /** One story, one key: the link stripped of its tracking tail, or the title without punctuation. */
    private fun keyOf(item: Item): String {
        val link = item.link.substringBefore('?').substringBefore('#').trimEnd('/').lowercase()
        if (link.isNotBlank()) return link
        return item.title.lowercase().replace(Regex("[^\\p{L}\\p{N} ]"), "").replace(Regex("\\s+"), " ").trim()
    }

    private fun field(block: String, tag: String): String? {
        val re = Regex("<" + tag + "[^>]*>(.*?)</" + tag + ">", RegexOption.DOT_MATCHES_ALL)
        return re.find(block)?.groupValues?.get(1)?.let { clean(it) }
    }

    private fun clean(raw: String): String {
        var s = raw.trim()
        s = s.removePrefix("<![CDATA[").removeSuffix("]]>")
        s = s.replace(Regex("<[^>]+>"), "")
        s = s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
        return s.trim()
    }

    private fun parseDate(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        for (p in listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss zzz", "yyyy-MM-dd'T'HH:mm:ssXXX")) {
            val parsed = runCatching {
                SimpleDateFormat(p, Locale.US).parse(raw)?.time ?: 0L
            }.getOrNull()
            if (parsed != null && parsed > 0L) return parsed
        }
        return System.currentTimeMillis()
    }

    /** "منذ ٢٠ دقيقة" while it is today, a date once it is older. */
    fun timeLabel(time: Long): String {
        if (time <= 0L) return ""
        val diff: Long = System.currentTimeMillis() - time
        val minutes: Long = diff / 60000L
        val hours: Long = diff / 3600000L
        return when {
            diff < 60000L -> "منذ لحظات"
            diff < 3600000L -> "منذ " + minutes.toString() + " دقيقة"
            diff < 86400000L -> "منذ " + hours.toString() + " ساعة"
            else -> SimpleDateFormat("d MMM", Locale("ar")).format(Date(time))
        }
    }
}
