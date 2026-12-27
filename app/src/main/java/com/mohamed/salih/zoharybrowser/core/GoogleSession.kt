package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The Google account kept inside the app's own cookie jar. Signing out clears Google cookies only,
 * so every other site keeps its login.
 */
object GoogleSession {
    private val HOSTS = listOf(
        "https://accounts.google.com",
        "https://www.google.com",
        "https://mail.google.com",
        "https://www.youtube.com",
        "https://myaccount.google.com"
    )

    private val MARKERS = listOf("SID=", "SAPISID=", "__Secure-1PSID=", "__Secure-3PSID=", "HSID=")

    /** The account Google shows as current, cached on the device. */
    var email by mutableStateOf<String?>(null)
        private set

    /** True when more than one account is signed in, so no single email is claimed. */
    var multi by mutableStateOf(false)
        private set

    private const val PREFS = "zohary_store"
    private const val KEY_EMAIL = "google_email"
    private const val KEY_MULTI = "google_multi"

    fun loadCached(ctx: Context) {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        email = sp.getString(KEY_EMAIL, null)
        multi = sp.getBoolean(KEY_MULTI, false)
    }

    private fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_EMAIL, email)
            .putBoolean(KEY_MULTI, multi)
            .apply()
    }

    /**
     * Reads the account Google itself shows as current. A hidden WebView opens the account page
     * with the app's own cookies, the page text is scanned for addresses, and nothing is claimed
     * when several accounts are signed in.
     */
    fun refreshEmail(ctx: Context) {
        if (!signedIn()) {
            email = null
            multi = false
            save(ctx)
            return
        }
        runCatching {
            val wv = WebView(ctx)
            wv.settings.javaScriptEnabled = true
            wv.settings.userAgentString = wv.settings.userAgentString.replace("; wv", "")
            runCatching { CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true) }
            wv.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String?) {
                    view.evaluateJavascript(
                        "(function(){try{return document.body.innerText||''}catch(e){return ''}})()"
                    ) { raw ->
                        val text = decode(raw)
                        apply(text, ctx)
                        runCatching { view.destroy() }
                    }
                }
            }
            wv.loadUrl("https://accounts.google.com/")
        }
    }

    private fun decode(raw: String?): String = runCatching {
        if (raw == null || raw == "null") "" else org.json.JSONTokener(raw).nextValue() as String
    }.getOrElse { "" }

    private fun apply(pageText: String, ctx: Context) {
        val found = Regex("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}")
            .findAll(pageText)
            .map { it.value.lowercase() }
            .filterNot { it.endsWith("google.com") || it.endsWith("googlemail.com") }
            .distinct()
            .toList()
        when {
            found.size == 1 -> {
                email = found[0]
                multi = false
            }
            found.size > 1 -> {
                // more than one account: keep the last known single account, but say it is many
                multi = true
            }
            else -> {
                // nothing readable on the page: keep whatever was cached
            }
        }
        save(ctx)
    }

    /** True when Google's own session cookie is sitting in the app's cookie jar. */
    fun signedIn(): Boolean = runCatching {
        val cm = CookieManager.getInstance()
        HOSTS.any { host ->
            val jar = cm.getCookie(host).orEmpty()
            MARKERS.any { jar.contains(it) }
        }
    }.getOrDefault(false)

    /** Clears Google cookies only. Other sites stay signed in. */
    fun signOut(ctx: Context): Boolean {
        email = null
        multi = false
        save(ctx)
        var cleared = false
        runCatching {
            val cm = CookieManager.getInstance()
            val domains = listOf(
                "https://accounts.google.com", "https://www.google.com", "https://mail.google.com",
                "https://www.youtube.com", "https://myaccount.google.com"
            )
            // a cookie set for .google.com is not removed by expiring it on a host URL, so every
            // name found is expired once per domain form as well
            val names = HashSet<String>()
            domains.forEach { host ->
                cm.getCookie(host).orEmpty().split(";").forEach { pair ->
                    val name = pair.substringBefore("=").trim()
                    if (name.isNotEmpty()) names.add(name)
                }
            }
            val forms = listOf("domain=.google.com", "domain=.youtube.com")
            names.forEach { name ->
                domains.forEach { host ->
                    cm.setCookie(host, "$name=; Max-Age=0; path=/")
                    forms.forEach { form -> cm.setCookie(host, "$name=; Max-Age=0; path=/; " + form) }
                }
            }
            cm.flush()
            cleared = !signedIn()
        }
        return cleared
    }

    /** Writes the cookie jar to disk so the session survives a restart. */
    fun persist() {
        runCatching { CookieManager.getInstance().flush() }
    }
}
