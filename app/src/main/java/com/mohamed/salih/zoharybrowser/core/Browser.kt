package com.mohamed.salih.zoharybrowser.core

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.ValueCallback
import android.webkit.WebViewClient
import com.mohamed.salih.zoharybrowser.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.ByteArrayInputStream

class TabState(
    val id: Int,
    val incognito: Boolean = false,
    var startUrl: String? = null,
    desktop: Boolean = false
) {
    /** Desktop layout for this tab. Sticks across every page he opens in it. */
    var desktop by mutableStateOf(desktop)
    var webView: WebView? = null
    var title by mutableStateOf("تبويب جديد")
    var url by mutableStateOf(startUrl ?: "")
    var progress by mutableStateOf(0f)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var favicon: Bitmap? = null
}

/**
 * Holds the live WebViews. One WebView per tab, created on first use and kept alive
 * so switching tabs keeps scroll position and history.
 */
private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/122.0.0.0 Safari/537.36"

class BrowserEngine(private val ctx: Context, private val store: Store) {

    val tabs = mutableStateListOf<TabState>()

    /** blocked requests for the page on screen, plus a running total kept in prefs */
    var blockedThisPage by mutableStateOf(0)
        private set
    var blockedTotal by mutableStateOf(store.blockedTotal)
        private set

    private val blockedPerTab = HashMap<Int, Int>()

    /** Full URLs already counted on the current page load, so a retry is not a second "block". */
    private val seenPerTab = HashMap<Int, MutableSet<String>>()

    /** Newest first, the last ten hosts a request was actually blocked on. */
    val recentBlocked = mutableStateListOf<String>()

    /** Bumped on every blocked request so screens showing a count recompose at once. */
    var blockedTick by mutableStateOf(0)
        private set

    fun blockedFor(tab: TabState): Int {
        blockedTick // read so the caller subscribes to changes
        return blockedPerTab[tab.id] ?: 0
    }

    private fun countBlocked(tab: TabState, host: String, url: String) {
        val seen = seenPerTab.getOrPut(tab.id) { HashSet() }
        if (!seen.add(url)) return
        blockedPerTab[tab.id] = (blockedPerTab[tab.id] ?: 0) + 1
        if (tab.id == currentTabId) blockedThisPage += 1
        blockedTotal += 1
        // the running total is saved now and then, not on every single blocked request
        if (blockedTotal % 25 == 0) store.blockedTotal = blockedTotal
        recentBlocked.add(0, host)
        while (recentBlocked.size > 10) recentBlocked.removeAt(recentBlocked.size - 1)
        blockedTick += 1
    }

    private fun emptyResponse() = WebResourceResponse(
        "text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))
    )

    private fun looksLikeImage(url: String): Boolean {
        val path = url.substringBefore('?').lowercase()
        return path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
            path.endsWith(".gif") || path.endsWith(".webp") || path.endsWith(".bmp") ||
            path.endsWith(".avif") || path.endsWith(".svg")
    }
    var currentTabId by mutableStateOf(-1)
    private var nextId = 1

    private val blockedHosts = setOf(
        "doubleclick.net", "googleadservices.com", "googlesyndication.com", "google-analytics.com",
        "adservice.google.com", "facebook.net", "scorecardresearch.com", "adnxs.com",
        "criteo.com", "taboola.com", "outbrain.com", "popads.net", "propellerads.com",
        "mgid.com", "zedo.com", "revcontent.com", "adcolony.com", "applovin.com"
    )

    val current: TabState?
        get() = tabs.firstOrNull { it.id == currentTabId }

    fun ensureTab(): TabState {
        if (tabs.isEmpty()) newTab(store.homeUrl)
        return current ?: tabs.first()
    }

    fun newTab(url: String? = null, incognito: Boolean = false): TabState {
        val tab = TabState(nextId++, incognito, url, store.desktopMode)
        tabs.add(tab)
        currentTabId = tab.id
        return tab
    }

    fun closeTab(id: Int) {
        val idx = tabs.indexOfFirst { it.id == id }
        if (idx < 0) return
        val tab = tabs[idx]
        tab.webView?.let { wv ->
            (wv.parent as? android.view.ViewGroup)?.removeView(wv)
            wv.stopLoading()
            wv.destroy()
        }
        tabs.removeAt(idx)
        if (tabs.isEmpty()) {
            newTab(store.homeUrl)
        } else if (currentTabId == id) {
            currentTabId = tabs[minOf(idx, tabs.lastIndex)].id
        }
    }

    fun closeAll() {
        tabs.toList().forEach { closeTab(it.id) }
    }

    fun select(id: Int) {
        currentTabId = id
    }

    /**
     * True when the navigation was handled here (app link, or refused) and the webview must not
     * load it. False only for real web pages.
     */
    private fun handleNavigation(url: String?): Boolean {
        val u = url?.trim().orEmpty()
        if (u.isEmpty()) return false
        if (Schemes.isWeb(u)) return false
        // the webview's own internal schemes must keep working
        if (u.startsWith("about:", true) || u.startsWith("javascript:", true) ||
            u.startsWith("data:", true) || u.startsWith("blob:", true)
        ) return false
        AdLog.add("nav", "app link handed to the system: " + u)
        Schemes.openOutside(ctx, u)
        return true
    }

    fun load(tab: TabState, url: String) {
        if (!Schemes.isWeb(url) && Schemes.isAppLink(url)) {
            AdLog.add("nav", "load refused for app link: " + url)
            Schemes.openOutside(ctx, url)
            return
        }
        val normalized = store.normalize(url)
        AdLog.add("nav", "load in=\"" + url + "\" -> \"" + normalized + "\" webview=" + (tab.webView != null))
        val existing = tab.webView
        if (existing == null) {
            tab.startUrl = normalized
        } else {
            existing.loadUrl(normalized)
        }
    }

    fun loadCurrent(url: String) {
        val tab = current ?: ensureTab()
        load(tab, url)
    }

    fun search(input: String) {
        val tab = current ?: ensureTab()
        load(tab, input)
    }

    /* ---------------------------------------------------------- find in page */

    var findTotal by mutableStateOf(0)
        private set
    var findActive by mutableStateOf(0)
        private set

    fun findAll(tab: TabState, query: String) {
        val wv = tab.webView ?: return
        if (query.isBlank()) {
            clearFind(tab)
            return
        }
        wv.setFindListener { active, total, done ->
            if (done) {
                findActive = active
                findTotal = total
            }
        }
        wv.findAllAsync(query)
    }

    fun findNext(tab: TabState, forward: Boolean) {
        tab.webView?.findNext(forward)
    }

    fun clearFind(tab: TabState) {
        tab.webView?.clearMatches()
        findTotal = 0
        findActive = 0
    }

    /* ------------------------------------------------------------- translate */

    var translateNote by mutableStateOf<String?>(null)
        private set
    var translated by mutableStateOf(false)
        private set

    /** Short record of the last translation attempt: endpoint, result, code. */
    var translateLog by mutableStateOf<String?>(null)
        private set

    private var originals: List<String> = emptyList()

    /**
     * Translates the page in place. The app does the network call itself, so a page that blocks
     * third-party scripts can still be translated; only the page's own text is sent.
     */
    var translateTarget by mutableStateOf("ar")

    fun translatePage(tab: TabState, target: String = translateTarget) {
        val wv = tab.webView ?: run {
            translateNote = "افتح صفحة الأول"
            return
        }
        if (translated) {
            translateNote = "الصفحة مترجمة بالفعل"
            return
        }
        translateNote = "بجمع نص الصفحة…"
        wv.evaluateJavascript(DomTranslate.COLLECT) { raw ->
            val list = DomTranslate.parseCollected(raw)
            if (list.isEmpty()) {
                translateNote = "مفيش نص قابل للترجمة في الصفحة دي"
                return@evaluateJavascript
            }
            translateNote = "بترجم…"
            Thread {
                val result = DomTranslate.translateAll(list, target)
                handler.post {
                    translateLog = result.log.ifBlank { null }
                    val err = result.error
                    if (err != null) {
                        translateNote = "الترجمة وقفت: " + err
                    } else if (result.nothingToDo) {
                        translateNote = "الصفحة عربية أصلاً — مفيش حاجة تترجم"
                    } else {
                        originals = list
                        wv.evaluateJavascript(DomTranslate.apply(result.texts)) { }
                        translated = true
                        translateTarget = target
                        val where = if (target == "en") "للإنجليزي" else "للعربي"
                        translateNote = if (result.alternative) "اتترجمت " + where + " (مصدر بديل)" else "اتترجمت " + where
                    }
                }
            }.start()
        }
    }

    /** Puts the page's own words back. */
    fun restorePage(tab: TabState) {
        val wv = tab.webView ?: return
        if (!translated || originals.isEmpty()) return
        wv.evaluateJavascript(DomTranslate.apply(originals)) { }
        translated = false
        translateNote = "رجعت للنص الأصلي"
    }

    fun clearTranslateNote() {
        translateNote = null
        translateLog = null
    }

    fun reload() {
        current?.webView?.reload()
    }

    fun stop() {
        current?.webView?.stopLoading()
    }

    fun goBack() {
        val wv = current?.webView ?: return
        if (wv.canGoBack()) wv.goBack()
    }

    fun goForward() {
        val wv = current?.webView ?: return
        if (wv.canGoForward()) wv.goForward()
    }

    /**
     * Turns the data saver on or off for every open tab, then reloads the page on screen.
     *
     * The reload is the guaranteed half: it applies the setting to the page he is looking at
     * without him having to leave it and come back. The hiding style is injected as well, so
     * the pictures go the instant the switch flips rather than when the reload lands.
     */
    fun applyDataSaver() {
        val on = store.dataSaver
        tabs.forEach { tab ->
            runCatching { tab.webView?.settings?.blockNetworkImage = on }
            tab.webView?.let { wv ->
                val js = if (on) {
                    "(function(){if(document.getElementById('zohary-saver'))return;" +
                        "var s=document.createElement('style');s.id='zohary-saver';" +
                        "s.innerHTML='img,picture,video,canvas{visibility:hidden !important}';" +
                        "document.documentElement.appendChild(s);})()"
                } else {
                    "(function(){var s=document.getElementById('zohary-saver');if(s)s.remove();})()"
                }
                runCatching { wv.evaluateJavascript(js, null) }
            }
        }
        // the page on screen comes back by itself: no leaving and returning
        current?.webView?.reload()
    }

    /**
     * Pulls the readable text out of the current page.
     *
     * It scores the page's containers by how much text they hold against how much navigation
     * they carry, takes the best one, and reads textContent from a cleaned copy. textContent,
     * not innerText: a detached copy has no layout, and innerText on a detached copy comes back
     * empty in this WebView, which is why some sites reported no readable text.
     */
    fun readArticle(onResult: (title: String, text: String) -> Unit) =
        readArticleWithLang { title, text, lang -> onResult(title, text) }

    /**
     * The same read, plus the language the page says it is in (its lang attribute). The text is
     * the page as it stands now, so after an in-place translation this is the Arabic text.
     */
    fun readArticleWithLang(onResult: (title: String, text: String, lang: String) -> Unit) {
        val wv = current?.webView ?: return onResult("", "", "")
        val js = "(function(){try{" +
            "var nodes=document.querySelectorAll('article,main,[role=main],section,div,td');" +
            "var best=null,bestScore=0;" +
            "for(var i=0;i<nodes.length;i++){var el=nodes[i];" +
            "if(el.closest('nav,header,footer,aside'))continue;" +
            "var t=el.textContent||'';if(t.length<200)continue;" +
            "var score=t.length-(el.querySelectorAll('a').length*40)-(el.querySelectorAll('div').length*4);" +
            "if(score>bestScore){bestScore=score;best=el;}}" +
            "var root=best||document.body;" +
            "var clone=root.cloneNode(true);" +
            "var junk=clone.querySelectorAll('script,style,nav,header,footer,aside,form,iframe,noscript,button,svg,video,select,input,textarea');" +
            "for(var j=0;j<junk.length;j++){if(junk[j].parentNode)junk[j].parentNode.removeChild(junk[j]);}" +
            "var text=(clone.textContent||'').replace(/[ \\t]+/g,' ').replace(/\\n{3,}/g,'\\n\\n').trim();" +
            "if(text.length<120){text=(document.body?document.body.textContent:'').replace(/[ \\t]+/g,' ').trim();}" +
            "var lg='';try{lg=(document.documentElement.getAttribute('lang')||document.body&&document.body.getAttribute('lang')||'');}catch(e){}" +
            "return JSON.stringify({t:document.title||'',x:text,l:lg});" +
            "}catch(e){return JSON.stringify({t:'',x:''});}})()"
        wv.evaluateJavascript(js) { raw ->
            val unquoted = runCatching {
                org.json.JSONTokener(raw).nextValue() as String
            }.getOrElse { "" }
            val obj = runCatching { org.json.JSONObject(unquoted) }.getOrNull()
            val title = obj?.optString("t").orEmpty()
            val text = obj?.optString("x").orEmpty()
            val lang = obj?.optString("l").orEmpty()
            AdLog.add("reader", "live-dom lang=" + lang + " chars=" + text.length +
                " arabic=" + text.any { it in '\u0600'..'\u06FF' })
            onResult(title, text, lang)
        }
    }

    /**
     * Dark pages, without a filter on the root element.
     *
     * The old build inverted the whole document (filter: invert on <html>). That makes WebView
     * build one compositing layer for the entire page, and on a page with a video that layer
     * can be left behind as a flat grey wash over the app. The platform's own darkening does
     * the same job without touching the document, and never touches a photo or a video.
     */
    @Suppress("DEPRECATION")
    fun setDark(enabled: Boolean) {
        tabs.forEach { tab ->
            tab.webView?.let { wv ->
                runCatching {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        wv.settings.forceDark =
                            if (enabled) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
                        // the old injected style, if this tab still carries one, goes away
                        wv.evaluateJavascript(GENTLE_LIGHT, null)
                    } else {
                        wv.evaluateJavascript(if (enabled) GENTLE_DARK else GENTLE_LIGHT, null)
                    }
                }
            }
        }
    }

    private companion object {
        /** No filter anywhere: only the page's own colours, darkened where it sets none. */
        const val GENTLE_DARK =
            "(function(){var s=document.getElementById('zohary-dark');" +
            "if(!s){s=document.createElement('style');s.id='zohary-dark';" +
            "document.documentElement.appendChild(s);}" +
            "s.innerHTML='html{background:#0b0d1c !important}" +
            "body{background:#0b0d1c !important;color:#e6e6f0 !important}';})()"

        const val GENTLE_LIGHT =
            "(function(){var s=document.getElementById('zohary-dark');if(s)s.remove();})()"
    }

    fun shareCurrent(): String = current?.url.orEmpty()

    /**
     * Flips this tab between the phone layout and the desktop layout. Changing the user agent is
     * only half of it: a WebView keeps its own width, so a responsive page stays on its mobile
     * breakpoint unless the viewport itself is widened. Both happen here, then the page reloads.
     */
    fun setDesktop(tab: TabState, on: Boolean) {
        tab.desktop = on
        val wv = tab.webView ?: return
        val phone = chromeUserAgent(wv.settings.userAgentString)
        runCatching { wv.settings.userAgentString = if (on) DESKTOP_UA else phone }
        runCatching { wv.settings.useWideViewPort = true }
        runCatching { wv.settings.loadWithOverviewMode = true }
        runCatching { wv.settings.setSupportZoom(true) }
        runCatching { wv.settings.builtInZoomControls = true }
        runCatching { wv.settings.displayZoomControls = false }
        runCatching { wv.clearCache(false) }
        if (on) runCatching { wv.setInitialScale(0) }
        wv.reload()
    }

    /** Forces the layout viewport wide, which is what makes responsive pages render their desktop layout. */
    private fun applyDesktopViewport(wv: WebView) {
        runCatching {
            wv.evaluateJavascript(
                "(function(){" +
                    "var h=document.head||document.documentElement;" +
                    "var m=document.querySelector('meta[name=\"viewport\"]');" +
                    "if(!m){m=document.createElement('meta');m.setAttribute('name','viewport');h.appendChild(m);}" +
                    "m.setAttribute('content','width=1280, initial-scale=0.25, maximum-scale=5.0');" +
                    "document.documentElement.style.minWidth='1280px';" +
                    "window.dispatchEvent(new Event('resize'));" +
                    "})()",
                null
            )
        }
    }

    /** The device's own Chrome UA with the WebView markers removed. */
    private fun chromeUserAgent(base: String): String {
        val cleaned = base.replace("; wv", "").replace("Version/4.0 ", "")
        return if (cleaned.contains("Chrome/")) cleaned
        else "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/122.0.0.0 Mobile Safari/537.36"
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun webViewFor(tab: TabState): WebView {
        tab.webView?.let { return it }
        val wv = WebView(ctx)
        // The app is Arabic, but a page must render in its own direction: Latin pages stay LTR
        // and pages that declare dir="rtl" still render RTL. Never inherit the app's RTL here.
        wv.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
        wv.setTextDirection(android.view.View.TEXT_DIRECTION_LTR)
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            // data saver: no images at all, so a page costs a fraction of the bytes
            blockNetworkImage = store.dataSaver
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = true
            // a plain Chrome UA: no "; wv" marker, so Google does not treat it as an embedded view
            userAgentString = if (tab.desktop) DESKTOP_UA else chromeUserAgent(userAgentString)
        }
        val cookies = CookieManager.getInstance()
        if (tab.incognito) {
            cookies.setAcceptCookie(false)
        } else {
            cookies.setAcceptCookie(true)
            cookies.setAcceptThirdPartyCookies(wv, true)
        }
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return handleNavigation(request.url?.toString())
            }

            // The deprecated overload still fires on some WebView builds and on ad click
            // redirects; without it a market:// link sails straight into the webview.
            @Suppress("DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String?): Boolean {
                return handleNavigation(url)
            }

            /**
             * One rule for every navigation: only http and https load here. Anything else is an
             * app link, it goes to the system, and if nothing can open it the tap is swallowed.
             * Nothing non-web is ever handed to the webview, so no error page can appear.
             */
            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                val internal = url != null && (
                    url.startsWith("about:", true) || url.startsWith("javascript:", true) ||
                        url.startsWith("data:", true) || url.startsWith("blob:", true)
                    )
                if (url != null && !internal && !Schemes.isWeb(url)) {
                    AdLog.add("nav", "non-web url reached history, stopped: " + url)
                    view.stopLoading()
                    Schemes.openOutside(ctx, url)
                    view.goBack()
                }
            }

            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                val url = request.url?.toString() ?: return null
                val host = request.url?.host?.lowercase() ?: return null
                if (store.allowedHosts.any { host == it || host.endsWith("." + it) }) return null
                // data saver: no image bytes at all
                if (store.dataSaver && looksLikeImage(url)) {
                    countBlocked(tab, host, url)
                    return emptyResponse()
                }
                // the ad and tracker blocker
                if (store.adBlock && blockedHosts.any { host == it || host.endsWith("." + it) }) {
                    countBlocked(tab, host, url)
                    return emptyResponse()
                }
                return null
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (!request.isForMainFrame) return
                val failed = request.url?.toString().orEmpty()
                val desc = runCatching { error.description?.toString() }.getOrNull().orEmpty()
                val code = runCatching { error.errorCode }.getOrDefault(-1)
                AdLog.add("nav", "page error code=" + code + " desc=" + desc + " url=\"" + failed + "\"")
                // never leave him on a blank screen when a load dies
                val html = "<html><head><meta name=\"viewport\" content=\"width=device-width\"></head>"
                    .plus("<body style=\"background:#0e0b16;color:#e8e4f5;font-family:sans-serif;padding:28px;direction:rtl\">")
                    .plus("<h2>الصفحة مفتحتش</h2>")
                    .plus("<p style=\"color:#b6aee0\">" + desc + " (كود " + code + ")</p>")
                    .plus("<p style=\"color:#8d85b8;font-size:13px;word-break:break-all\">" + failed + "</p>")
                    .plus("<p><a style=\"color:#a98bff\" href=\"" + failed + "\">جرّب تاني</a></p>")
                    .plus("</body></html>")
                view.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                val internal = url != null && (
                    url.startsWith("about:", true) || url.startsWith("javascript:", true) ||
                        url.startsWith("data:", true) || url.startsWith("blob:", true)
                    )
                if (url != null && !internal && !Schemes.isWeb(url)) {
                    // belt and braces: an app link must never become a page
                    AdLog.add("nav", "non-web page start refused: " + url)
                    view.stopLoading()
                    Schemes.openOutside(ctx, url)
                    return
                }
                AdLog.add("nav", "page started \"" + (url ?: "") + "\" tab=" + tab.id)
                tab.url = url ?: tab.url
                tab.progress = 0.08f
                blockedPerTab[tab.id] = 0
                seenPerTab[tab.id] = HashSet()
                if (tab.id == currentTabId) blockedThisPage = 0
                favicon?.let { tab.favicon = it }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                tab.url = url ?: tab.url
                tab.title = view.title?.takeIf { it.isNotBlank() } ?: tab.url
                tab.canGoBack = view.canGoBack()
                tab.canGoForward = view.canGoForward()
                tab.progress = 1f
                if (!tab.incognito) store.addHistory(tab.title, tab.url)
                if (store.darkMode) setDark(true)
                if (!tab.incognito) runCatching { CookieManager.getInstance().flush() }
                if (tab.desktop) applyDesktopViewport(view)
            }
        }

        wv.webChromeClient = object : WebChromeClient() {
            // Any site's file input opens the system picker: uploads, avatars, store consoles.
            override fun onShowFileChooser(
                view: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: WebChromeClient.FileChooserParams
            ): Boolean {
                pendingFileChooser?.let { runCatching { it.onReceiveValue(null) } }
                pendingFileChooser = filePathCallback
                val launcher = FilePick.launch
                if (launcher == null) {
                    pendingFileChooser = null
                    AdLog.add("pick", "file chooser asked for, no launcher")
                    return false
                }
                FilePick.deliver = { uris -> deliverFileChooser(uris) }
                val params = fileChooserParams
                val intent = runCatching { buildFileChooserIntent(params) }.getOrNull()
                    ?: runCatching { params.createIntent() }.getOrNull()
                if (intent == null) {
                    pendingFileChooser = null
                    return false
                }
                AdLog.add(
                    "pick",
                    "file chooser opened accept=" + (params.acceptTypes?.joinToString(",") ?: "") +
                        " multiple=" + (params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE)
                )
                val launched = runCatching { launcher(intent) }.isSuccess
                if (!launched) pendingFileChooser = null
                return launched
            }

            // a popup a site opens (Google does this on sign-in) loads in the same tab
            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message
            ): Boolean {
                val probe = WebView(ctx)
                probe.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(v: WebView, req: WebResourceRequest): Boolean {
                        val target = req.url.toString()
                        handler.post {
                            runCatching { probe.destroy() }
                            view.loadUrl(target)
                        }
                        return true
                    }
                }
                (resultMsg.obj as? WebView.WebViewTransport)?.webView = probe
                resultMsg.sendToTarget()
                return true
            }

            override fun onProgressChanged(view: WebView, newProgress: Int) {
                tab.progress = newProgress / 100f
                tab.canGoBack = view.canGoBack()
                tab.canGoForward = view.canGoForward()
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                title?.takeIf { it.isNotBlank() }?.let { tab.title = it }
            }

            override fun onReceivedIcon(view: WebView, icon: Bitmap?) {
                icon?.let { tab.favicon = it }
            }
        }
        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            enqueueDownload(url, userAgent, contentDisposition, mimeType)
        }
        tab.webView = wv
        tab.startUrl?.let {
            val target = store.normalize(it)
            AdLog.add("nav", "webview created, loading \"" + target + "\" tab=" + tab.id)
            wv.loadUrl(target)
        }
        return wv
    }


    private var pendingFileChooser: ValueCallback<Array<Uri>>? = null

    /** Called from the activity when the picker returns. Null means the user cancelled. */
    fun deliverFileChooser(uris: Array<Uri>?) {
        val cb = pendingFileChooser ?: return
        pendingFileChooser = null
        runCatching { cb.onReceiveValue(uris) }
        AdLog.add("pick", "file chooser returned " + (uris?.size ?: 0) + " file(s)")
    }

    /** The intent the system picker opens with: the site's accepted types, and multiple if it asked. */
    private fun buildFileChooserIntent(params: WebChromeClient.FileChooserParams): Intent {
        val accepts = params.acceptTypes?.filter { it.isNotBlank() } ?: emptyList()
        val mimes = accepts.mapNotNull { mimeFor(it) }.distinct()
        val wantsImage = accepts.any { a ->
            val v = a.trim().lowercase()
            v.startsWith("image/") || v.endsWith(".jpg") || v.endsWith(".jpeg") ||
                v.endsWith(".png") || v.endsWith(".webp")
        }
        val multiple = params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE
        val base = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (mimes.size == 1) mimes[0] else "*/*"
            if (mimes.size > 1) putExtra(Intent.EXTRA_MIME_TYPES, mimes.toTypedArray())
            if (multiple) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        val camera = if (wantsImage) cameraIntent() else null
        if (camera == null) return base
        return Intent.createChooser(base, ctx.getString(R.string.k343)).apply {
            putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(camera))
        }
    }

    /** Camera capture for image inputs, writing into our own cache through the file provider. */
    private fun cameraIntent(): Intent? = runCatching {
        val dir = java.io.File(ctx.cacheDir, "capture").apply { mkdirs() }
        val shot = java.io.File(dir, "capture-" + System.currentTimeMillis() + ".jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", shot)
        Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
            putExtra(android.provider.MediaStore.EXTRA_OUTPUT, uri)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }.getOrNull()

    /** An image wildcard stays as it is; a bare extension a site asked for becomes its mime type. */
    private fun mimeFor(raw: String): String? {
        val a = raw.trim().lowercase()
        if (a.isEmpty()) return null
        if (a.contains('/')) return a
        return when (a) {
            ".jpg", ".jpeg" -> "image/jpeg"
            ".png" -> "image/png"
            ".webp" -> "image/webp"
            ".gif" -> "image/gif"
            ".pdf" -> "application/pdf"
            ".txt", ".md", ".csv" -> "text/plain"
            ".zip" -> "application/zip"
            ".apk" -> "application/vnd.android.package-archive"
            ".doc" -> "application/msword"
            ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            ".mp4" -> "video/mp4"
            else -> null
        }
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    fun allowCurrentSite() {
        val host = current?.url?.let { store.hostOf(it) } ?: return
        if (host.isNotBlank()) store.allowHost(host)
    }

    fun isCurrentSiteAllowed(): Boolean {
        val host = current?.url?.let { store.hostOf(it) } ?: return false
        return host.isNotBlank() && store.isAllowed(host)
    }

    private fun enqueueDownload(url: String, userAgent: String?, contentDisposition: String?, mime: String?) {
        runCatching {
            val name = android.webkit.URLUtil.guessFileName(url, contentDisposition, mime)
            Downloader.start(ctx, url, mime, name)
        }
    }

    /** Called when the blocker switch changes so the page reflects it immediately. */
    fun refreshBlocking() {
        blockedPerTab.clear()
        blockedThisPage = 0
        current?.webView?.reload()
    }
}
