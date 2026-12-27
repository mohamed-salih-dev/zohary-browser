package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

/** The remote stop switch: one row in the same project, read the same way as the update row. */
object ControlConfig {
    private const val BASE = "https://fqtuamaznpdxrlygkodd.supabase.co"
    const val ANON_PUBLIC =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZxdHVhbWF6bnBkeHJseWdrb2RkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY3NTk5MDksImV4cCI6MjExMjMzNTkwOX0.VCV0M8c1AoWNKvJHfzzzxwu2YDUY74ugWDOHBwyNR5U"
    private const val TABLE = "/rest/v1/zohary_control"
    private const val PREFS = "zohary_store"
    private const val KEY = "control_supabase"

    var version by mutableStateOf(0)
        private set

    /** (stop, message) as last read from the server. Offline keeps the last known answer. */
    fun cached(ctx: Context): Pair<Boolean, String> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return false to ""
        return runCatching {
            val arr = JSONArray(raw)
            var stop = false
            var message = ""
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optInt("id", 0) == 1) {
                    stop = o.optBoolean("stop", false)
                    message = o.optString("message", "")
                }
            }
            stop to message
        }.getOrElse { false to "" }
    }

    /**
     * Version codes the dashboard has stopped one by one, read from the second control row.
     * An install whose own code is in this list shows the stop screen; every other install
     * carries on untouched.
     */
    fun blockedCodes(ctx: Context): Set<Int> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optInt("id", 0) == 2) {
                    return o.optString("message", "")
                        .split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .filter { it > 0 }
                        .toSet()
                }
            }
            emptySet<Int>()
        }.getOrElse { emptySet() }
    }

    fun refresh(ctx: Context) {
        runCatching {
            val query = TABLE + "?select=id,stop,message&id=in.(1,2)"
            val conn = (URL(BASE + query).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("apikey", ANON_PUBLIC)
                setRequestProperty("Authorization", "Bearer " + ANON_PUBLIC)
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code == 200) conn.inputStream.bufferedReader().use { it.readText() } else ""
            conn.disconnect()
            if (code == 200 && body.startsWith("[")) {
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY, body).apply()
                version += 1
            }
        }
    }
}

data class AppUpdate(
    val versionCode: Int,
    val versionName: String,
    val title: String,
    val notes: String,
    val url: String
)

/**
 * In-app update notices, published from the admin panel on his site. The app reads the newest
 * active row on launch, keeps the last good copy on the device so the bar appears instantly and
 * still appears with no network, and only shows it when that row is newer than what is installed.
 */
object UpdatesConfig {
    private const val BASE = "https://fqtuamaznpdxrlygkodd.supabase.co"
    const val ANON_PUBLIC =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImZxdHVhbWF6bnBkeHJseWdrb2RkIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTY3NTk5MDksImV4cCI6MjExMjMzNTkwOX0.VCV0M8c1AoWNKvJHfzzzxwu2YDUY74ugWDOHBwyNR5U"

    private const val TABLE = "/rest/v1/zohary_updates"
    private const val PREFS = "zohary_store"
    private const val KEY = "updates_supabase"
    private const val KEY_DISMISSED = "update_dismissed_code"

    /** Bumped after every successful pull so the bar re-reads without a restart. */
    var version by mutableStateOf(0)
        private set

    fun cached(ctx: Context): AppUpdate? {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return null
        return parse(raw)
    }

    /** Blocking; call from a background thread. Never throws. */
    fun refresh(ctx: Context) {
        runCatching {
            val query = TABLE +
                "?select=version_code,version_name,title,notes,download_url,active" +
                "&active=eq.true&order=version_code.desc&limit=10"
            val conn = (URL(BASE + query).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("apikey", ANON_PUBLIC)
                setRequestProperty("Authorization", "Bearer " + ANON_PUBLIC)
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

    /** The version the user closed the bar on, so it stays closed for that one only. */
    fun dismissed(ctx: Context): Int =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_DISMISSED, 0)

    fun dismiss(ctx: Context, code: Int) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_DISMISSED, code).apply()
    }

    /**
     * The newest active row only. If several rows are active, the highest version_code wins and
     * the rest are ignored, so a bar never stacks and an older notice never replaces a newer one.
     */
    private fun parse(raw: String): AppUpdate? = runCatching {
        val arr = JSONArray(raw)
        var best: AppUpdate? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (!o.optBoolean("active", true)) continue
            val url = o.optString("download_url")
            val code = o.optInt("version_code", 0)
            if (url.isBlank() || code <= 0) continue
            if (best == null || code > best.versionCode) {
                best = AppUpdate(
                    versionCode = code,
                    versionName = o.optString("version_name"),
                    title = o.optString("title"),
                    notes = o.optString("notes"),
                    url = url
                )
            }
        }
        best
    }.getOrNull()
}
