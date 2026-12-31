package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Web pages versus app links.
 *
 * An ad click can hand us market://details?id=..., intent://..., tel:, mailto: and similar.
 * Those are not pages: a WebView answers them with ERR_UNKNOWN_URL_SCHEME and an error screen,
 * and they must never end up in history. They go to the system instead, and if nothing can
 * handle them the tap is simply ignored.
 */
object Schemes {

    fun isWeb(url: String?): Boolean {
        val u = url?.trim().orEmpty()
        return u.startsWith("http://", true) || u.startsWith("https://", true)
    }

    /** The schemes that belong to another app: market, intent, phone, mail, chat, payments. */
    private val appSchemes = setOf(
        "market", "intent", "tel", "mailto", "sms", "smsto", "whatsapp", "upi", "geo",
        "maps", "tg", "viber", "fb", "instagram", "twitter", "spotify", "content", "file"
    )

    /**
     * True for a scheme we should hand to the system rather than load in a webview.
     *
     * A plain search phrase has no scheme at all and must never be treated as an app link:
     * "cats" is a query, not a link. Only something with a real scheme (or ://) counts.
     */
    fun isAppLink(url: String?): Boolean {
        val u = url?.trim().orEmpty()
        if (u.isEmpty() || isWeb(u)) return false
        if (u.startsWith("about:", true) || u.startsWith("javascript:", true)) return false
        if (u.startsWith("data:", true) || u.startsWith("blob:", true)) return false
        if (u.contains("://")) return true
        val colon = u.indexOf(':')
        if (colon <= 0) return false
        val scheme = u.substring(0, colon).lowercase()
        return scheme in appSchemes
    }

    /**
     * Opens an app link with the system. market:// and intent:// go to the store or the target
     * app. Returns false when nothing can handle it, so the caller can stay quiet.
     */
    fun openOutside(ctx: Context, url: String?): Boolean {
        val u = url?.trim().orEmpty()
        if (!isAppLink(u)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(u))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
            true
        }.getOrElse { false }
    }
}
