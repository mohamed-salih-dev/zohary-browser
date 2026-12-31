package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

data class QuickLink(val title: String, val url: String)
data class Bookmark(val title: String, val url: String, val time: Long)
data class HistoryEntry(val title: String, val url: String, val time: Long)

/** Everything that has to survive a restart. Plain SharedPreferences + JSON. */
class Store(context: Context) {

    private val sp = context.getSharedPreferences("zohary_store", Context.MODE_PRIVATE)

    var safeMode: Boolean
        get() = sp.getBoolean("safe_mode", false)
        set(v) = sp.edit().putBoolean("safe_mode", v).apply()

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = sp.edit().putBoolean("onboarded", v).apply()

    /** "system" until the user flips the switch, then "light" or "dark". */
    var themeChoice: String
        get() = sp.getString("theme_choice", "system") ?: "system"
        set(v) = sp.edit().putString("theme_choice", v).apply()

    fun resolvedDark(systemDark: Boolean): Boolean = when (themeChoice) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    var darkMode: Boolean
        get() = sp.getBoolean("dark_mode", true)
        set(v) = sp.edit().putBoolean("dark_mode", v).apply()

    /** Pages open in the desktop layout when this is on. */
    var desktopMode: Boolean
        get() = sp.getBoolean("desktop_mode", false)
        set(v) = sp.edit().putBoolean("desktop_mode", v).apply()

    /** Cuts data: pages load without images and the ad blocker stays on. */
    var dataSaver: Boolean
        get() = sp.getBoolean("data_saver", false)
        set(v) = sp.edit().putBoolean("data_saver", v).apply()

    var adBlock: Boolean
        get() = sp.getBoolean("ad_block", true)
        set(v) = sp.edit().putBoolean("ad_block", v).apply()

    var searchEngine: String
        get() = sp.getString("engine", "google") ?: "google"
        set(v) = sp.edit().putString("engine", v).apply()

    var homeUrl: String
        get() = sp.getString("home_url", "https://www.google.com") ?: "https://www.google.com"
        set(v) = sp.edit().putString("home_url", v).apply()

    /**
     * The SAF folder he picked for downloads, as a tree uri with a persisted permission.
     * Empty means the public Downloads collection, in its «VEXORA» subfolder.
     */
    /** App language: "ar", "en", "fr", or empty for the system language. */
    var appLanguage: String
        get() = sp.getString("app_language", "") ?: ""
        set(v) = sp.edit().putString("app_language", v).apply()

    /** Subfolder of the public Download directory that downloads go to. Empty means default. */
    var downloadSubdir: String
        get() = sp.getString("download_subdir", "") ?: ""
        set(v) = sp.edit().putString("download_subdir", v).apply()

    var downloadTreeUri: String
        get() = sp.getString("download_tree", "") ?: ""
        set(v) = sp.edit().putString("download_tree", v).apply()

    var diagRevealed: Boolean
        get() = sp.getBoolean("diag_revealed", false)
        set(v) = sp.edit().putBoolean("diag_revealed", v).apply()

    var blockedTotal: Int
        get() = sp.getInt("blocked_total", 0)
        set(v) = sp.edit().putInt("blocked_total", v).apply()

    var allowedHosts: List<String>
        get() = (sp.getString("allowed_hosts", "") ?: "").split(",").map { it.trim() }.filter { it.isNotBlank() }
        set(v) = sp.edit().putString("allowed_hosts", v.distinct().joinToString(",")).apply()

    fun isAllowed(host: String): Boolean {
        val h = host.removePrefix("www.")
        return allowedHosts.any { it == h || h.endsWith(".$it") }
    }

    fun allowHost(host: String) {
        allowedHosts = allowedHosts + host.removePrefix("www.")
    }

    fun disallowHost(host: String) {
        allowedHosts = allowedHosts.filterNot { it == host }
    }

    // Observable state, so a tile appears the moment it is added instead of after a restart.
    private var quickLinksState: List<QuickLink> by mutableStateOf(readQuickLinks())

    var quickLinks: List<QuickLink>
        get() = quickLinksState
        set(v) {
            quickLinksState = v
            val arr = JSONArray()
            v.forEach { arr.put(JSONObject().put("t", it.title).put("u", it.url)) }
            sp.edit().putString("quick_links", arr.toString()).apply()
        }

    private fun readQuickLinks(): List<QuickLink> {
        val raw = sp.getString("quick_links", null) ?: return defaultLinks()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                QuickLink(cleanTitle(o.getString("t")), o.getString("u"))
            }
        }.getOrElse { defaultLinks() }
    }

    /**
     * A shortcut label as it should read: no trailing colon or stray space. Older saves carry
     * "Instagram:" style titles, and a label is never a sentence.
     */
    fun cleanTitle(raw: String): String = raw.trim().trimEnd(':', '\u060C', ',').trim()

    /** Removes one shortcut. The grid is observable, so the tile goes at once. */
    fun deleteQuickLink(link: QuickLink): List<QuickLink> {
        val before = quickLinks
        val next = before.filterNot { it.url.trimEnd('/').equals(link.url.trimEnd('/'), true) }
        quickLinks = next
        AdLog.add("home", "shortcut deleted: \"" + link.title + "\" " + link.url +
            " (" + before.size + " -> " + next.size + ")")
        return next
    }

    /** Puts the original set of shortcuts back. */
    fun restoreDefaultQuickLinks(): List<QuickLink> {
        val next = defaultLinks()
        quickLinks = next
        AdLog.add("home", "shortcuts restored to defaults (" + next.size + ")")
        return next
    }

    /** Adds a shortcut, replaces one with the same address, and returns the saved list. */
    fun addQuickLink(link: QuickLink): List<QuickLink> {
        val cleaned = link.copy(title = cleanTitle(link.title))
        val current = quickLinks
        val without = current.filterNot { it.url.trimEnd('/').equals(cleaned.url.trimEnd('/'), true) }
        val next = without + cleaned
        quickLinks = next
        AdLog.add(
            "home", "shortcut saved: \"" + cleaned.title + "\" " + cleaned.url +
                " (was " + current.size + ", now " + next.size + ")"
        )
        return next
    }

    // Kept as observable state, so a row, a star or a count changes the moment it is written.
    private var bookmarksState: List<Bookmark> by mutableStateOf(readBookmarks())

    var bookmarks: List<Bookmark>
        get() = bookmarksState
        set(v) {
            bookmarksState = v
            val arr = JSONArray()
            v.forEach { arr.put(JSONObject().put("t", it.title).put("u", it.url).put("time", it.time)) }
            sp.edit().putString("bookmarks", arr.toString()).apply()
        }

    private fun readBookmarks(): List<Bookmark> {
        val raw = sp.getString("bookmarks", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Bookmark(o.getString("t"), o.getString("u"), o.optLong("time"))
            }
        }.getOrElse { emptyList() }
    }

    private var historyState: List<HistoryEntry> by mutableStateOf(readHistory())

    var history: List<HistoryEntry>
        get() = historyState
        set(v) {
            val kept = v.take(300)
            historyState = kept
            val arr = JSONArray()
            kept.forEach { arr.put(JSONObject().put("t", it.title).put("u", it.url).put("time", it.time)) }
            sp.edit().putString("history", arr.toString()).apply()
        }

    private fun readHistory(): List<HistoryEntry> {
        val raw = sp.getString("history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                HistoryEntry(o.getString("t"), o.getString("u"), o.optLong("time"))
            }
        }.getOrElse { emptyList() }
    }

    var downloadIds: List<Long>
        get() = (sp.getString("download_ids", "") ?: "")
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
        set(v) = sp.edit().putString("download_ids", v.takeLast(100).joinToString(",")).apply()

    fun addDownloadId(id: Long) {
        downloadIds = downloadIds + id
    }

    /** Anything that is not a web page is not history: market://, intent://, tel: and the rest. */
    private fun isWebPage(url: String): Boolean =
        url.startsWith("http://", true) || url.startsWith("https://", true)

    fun addHistory(title: String, url: String) {
        if (url.isBlank()) return
        // only real web pages belong in history: market://, intent://, tel: and friends are
        // app links, not pages, and they must never reach history or the most-visited list
        if (!isWebPage(url)) return
        val clean = history.filterNot { it.url == url }
        history = listOf(HistoryEntry(title.ifBlank { url }, url, System.currentTimeMillis())) + clean
    }

    /** Drops history rows that are not web pages, including any an ad link left behind. */
    fun purgeBadHistory() {
        val clean = history.filter { isWebPage(it.url) }
        if (clean.size != history.size) history = clean
    }

    fun topSites(): List<QuickLink> {
        val counts = LinkedHashMap<String, Int>()
        val titles = HashMap<String, String>()
        history.forEach { h ->
            val host = hostOf(h.url)
            if (host.isBlank()) return@forEach
            counts[host] = (counts[host] ?: 0) + 1
            titles.putIfAbsent(host, h.title)
        }
        val fromHistory = counts.entries
            .sortedByDescending { it.value }
            .take(8)
            .map { QuickLink(titles[it.key] ?: it.key, "https://${it.key}") }
        return if (fromHistory.isEmpty()) defaultTopSites() else fromHistory
    }

    fun hostOf(url: String): String = runCatching {
        java.net.URI(url).host?.removePrefix("www.") ?: ""
    }.getOrElse { "" }

    private fun defaultLinks() = listOf(
        QuickLink("Google", "https://www.google.com"),
        QuickLink("YouTube", "https://www.youtube.com"),
        QuickLink("Facebook", "https://www.facebook.com"),
        QuickLink("X", "https://x.com"),
        QuickLink("Wikipedia", "https://ar.wikipedia.org"),
        QuickLink("Instagram", "https://www.instagram.com"),
        QuickLink("TikTok", "https://www.tiktok.com")
    )

    private fun defaultTopSites() = listOf(
        QuickLink("YouTube", "https://www.youtube.com"),
        QuickLink("Facebook", "https://www.facebook.com"),
        QuickLink("Google", "https://www.google.com"),
        QuickLink("X", "https://x.com")
    )

    fun searchUrl(query: String): String = when (searchEngine) {
        "bing" -> "https://www.bing.com/search?q=" + java.net.URLEncoder.encode(query, "UTF-8")
        "duck" -> "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(query, "UTF-8")
        else -> "https://www.google.com/search?q=" + java.net.URLEncoder.encode(query, "UTF-8")
    }

    fun normalize(input: String): String {
        val q = input.trim()
        if (q.isEmpty()) return homeUrl
        if (q.startsWith("http://", true) || q.startsWith("https://", true)) return q
        return if (looksLikeHost(q)) "https://$q" else searchUrl(q)
    }

    /**
     * A bare host, not a phrase.
     *
     * "example.com" and "192.168.1.1" are hosts. "سعر.الدولار" is a sentence with a full stop
     * inside it, and "a:b" is not a scheme, so both go to the search engine. Treating any
     * string with a dot or a colon as a URL is what swallowed his Arabic searches.
     */
    private fun looksLikeHost(input: String): Boolean {
        val q = input.trim()
        if (q.isEmpty() || q.contains(' ')) return false
        // a non-ASCII phrase is never a host name
        if (q.any { it.code > 127 }) return false
        val authority = q.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringBefore(':')
        if (host.isEmpty()) return false
        if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(host)) return true
        val parts = host.split('.')
        if (parts.size < 2) return false
        val label = Regex("^[A-Za-z0-9]([A-Za-z0-9-]{0,61}[A-Za-z0-9])?$")
        if (parts.any { !label.matches(it) }) return false
        val tld = parts.last()
        return tld.length >= 2 && tld.all { it.isLetter() }
    }

    fun clearBrowsingData() {
        history = emptyList()
        bookmarks = emptyList()
    }
}
