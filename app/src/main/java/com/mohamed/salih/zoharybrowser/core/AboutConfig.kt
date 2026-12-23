package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AboutContent(
    val about: String,
    val aboutDev: String,
    val facebook: String,
    val telegram: String,
    val portfolio: String,
    val privacy: String,
    val updated: String
)

/**
 * Same approach as the Zohary Share app: the «من نحن» text lives in a small about.json
 * in the project's public repo. The app reads a cached copy first so it works with no
 * network, and refreshes in the background when there is one. Editing the page means
 * editing that file on GitHub - no server, no rebuild.
 */
object AboutConfig {
    const val REMOTE = "https://raw.githubusercontent.com/mohamed-salih-dev/zohary-browser/main/about.json"

    private const val PREFS = "zohary_store"
    private const val KEY = "about_json"

    private const val DEFAULT_ABOUT =
        "Zohary هو متصفح إنترنت تم تصميمه ليمنح المستخدم تجربة تصفح سهلة، سريعة، ومريحة.\n\n" +
            "نسعى إلى توفير بيئة تصفح تجمع بين التصميم الأنيق، وسهولة الاستخدام، وأدوات التحكم المتقدمة، " +
            "مع الاهتمام بخصوصية المستخدم وأمان بياناته."

    private const val DEFAULT_DEV =
        "التطبيق من تطوير محمد صالح — مبرمج مواقع وتطبيقات. أعمالي على الموقع الشخصي، " +
            "وتقدر تتواصل معايا على فيسبوك أو تليجرام."

    fun defaults(): AboutContent = AboutContent(
        about = DEFAULT_ABOUT,
        aboutDev = DEFAULT_DEV,
        facebook = "https://www.facebook.com/profile.php?id=61572929499548",
        telegram = "https://t.me/mohamed_salih_new",
        portfolio = "https://mohamed-salih-dev.github.io",
        privacy = "",
        updated = ""
    )

    fun cached(ctx: Context): AboutContent {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return defaults()
        return parse(raw) ?: defaults()
    }

    /** Blocking; call from a background thread. Never throws. */
    fun refresh(ctx: Context) {
        runCatching {
            val conn = (URL(REMOTE).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (parse(body) != null) {
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY, body).apply()
            }
        }
    }

    private fun parse(raw: String): AboutContent? = runCatching {
        val o = JSONObject(raw)
        val about = o.optString("about_ar")
        if (about.isBlank()) return null
        AboutContent(
            about = about,
            aboutDev = o.optString("about_dev_ar"),
            facebook = o.optString("facebook"),
            telegram = o.optString("telegram"),
            portfolio = o.optString("portfolio"),
            privacy = o.optString("privacy"),
            updated = o.optString("updated")
        )
    }.getOrNull()
}
