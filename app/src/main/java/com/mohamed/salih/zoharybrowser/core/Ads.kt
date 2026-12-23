package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class HouseAd(
    val id: String,
    val title: String,
    val body: String,
    val cta: String,
    val url: String,
    val image: String
)

/**
 * His own ads, kept in the same Supabase project as his site and edited from the hidden admin
 * panel there. The app reads the table, keeps the last good copy on the device so a dead network
 * still shows ads, and never shows a paused row.
 */
object AdsConfig {
    private const val BASE = "https://fqtuamaznpdxrlygkodd.supabase.co"
    private const val ANON =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZxdHVhbWF6bnBkeHJseWdrb2RkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY3NTk5MDksImV4cCI6MjExMjMzNTkwOX0.VCV0M8c1AoWNKvJHfzzzxwu2YDUY74ugWDOHBwyNR5U"

    /** Bumped after every successful pull so the home screen re-reads the cache at once. */
    var version by mutableStateOf(0)
        private set

    private const val TABLE = "/rest/v1/zohary_ads"
    private const val PREFS = "zohary_store"
    private const val KEY = "ads_supabase"

    fun cached(ctx: Context): List<HouseAd> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptyList()
        return parse(raw)
    }

    /** Blocking; call from a background thread. Never throws. */
    fun refresh(ctx: Context) {
        runCatching {
            val query = TABLE + "?select=id,title,body,image_url,link_url,sort_order,active" +
                "&active=eq.true&order=sort_order.asc"
            val conn = (URL(BASE + query).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("apikey", ANON)
                setRequestProperty("Authorization", "Bearer " + ANON)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                runCatching { conn.errorStream?.close() }
                ""
            }
            conn.disconnect()
            if (code == 200 && body.startsWith("[")) {
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY, body).apply()
                version += 1
            }
        }
    }

    /** Reads the live table once, for the diagnostics line in settings. */
    fun probe(ctx: Context): String {
        var result = "مفيش رد"
        runCatching {
            val conn = (URL(BASE + TABLE + "?select=id&limit=1").openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("apikey", ANON)
                setRequestProperty("Authorization", "Bearer " + ANON)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            result = if (code == 200) "الجدول متاح (HTTP 200)" else "الجدول رجّع HTTP $code"
        }.onFailure { result = "فشل الاتصال: " + (it.javaClass.simpleName) }
        return result
    }

    private fun parse(raw: String): List<HouseAd> = runCatching {
        val arr = JSONArray(raw)
        val out = ArrayList<HouseAd>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (!o.optBoolean("active", true)) continue
            val url = o.optString("link_url")
            if (url.isBlank()) continue
            out.add(
                HouseAd(
                    id = o.optString("id", "ad$i"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    cta = "اعرف أكثر",
                    url = url,
                    image = o.optString("image_url")
                )
            )
        }
        out
    }.getOrElse { emptyList() }
}
