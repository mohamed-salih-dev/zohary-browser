package com.mohamed.salih.zoharybrowser.core

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLDecoder

/** What he searched for before, pulled out of the pages he visited. */
object SearchHistory {
    fun queries(history: List<HistoryEntry>, limit: Int = 30): List<String> {
        val out = LinkedHashSet<String>()
        for (h in history) {
            val q = queryOf(h.url) ?: continue
            if (q.isNotBlank()) out.add(q)
            if (out.size >= limit) break
        }
        return out.toList()
    }

    private fun queryOf(url: String): String? {
        val u = runCatching { URI(url) }.getOrNull() ?: return null
        val host = u.host?.lowercase() ?: return null
        val path = u.path.orEmpty()
        val isSearch =
            (host.contains("google.") && path.startsWith("/search")) ||
                (host.contains("bing.com") && path.startsWith("/search")) ||
                host.contains("duckduckgo.com") ||
                host.contains("search.yahoo.com") ||
                (host.contains("yandex.") && path.startsWith("/search"))
        if (!isSearch) return null
        val raw = u.query.orEmpty().split("&").firstOrNull { it.startsWith("q=") }
            ?: return null
        return runCatching { URLDecoder.decode(raw.removePrefix("q="), "UTF-8") }.getOrNull()
    }
}

/** Google's own autocomplete, the same list the search box shows. Blocking: call off the main thread. */
object GoogleSuggest {
    fun fetch(query: String, limit: Int = 6): List<String> {
        if (query.isBlank()) return emptyList()
        return runCatching {
            val encoded = java.net.URLEncoder.encode(query, "UTF-8")
            val url = URL(
                "https://suggestqueries.google.com/complete/search?client=firefox&hl=ar&q=" + encoded
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            if (body.isBlank()) return emptyList()
            val arr = JSONArray(body)
            val list = arr.optJSONArray(1) ?: return emptyList()
            (0 until list.length()).mapNotNull { list.optString(it).takeIf { s -> s.isNotBlank() } }
                .take(limit)
        }.getOrElse { emptyList() }
    }
}
