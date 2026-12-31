package com.mohamed.salih.zoharybrowser

import com.mohamed.salih.zoharybrowser.R

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mohamed.salih.zoharybrowser.ui.Zi
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.mohamed.salih.zoharybrowser.core.AboutConfig
import com.mohamed.salih.zoharybrowser.core.AdsConfig
import com.mohamed.salih.zoharybrowser.core.BrowserEngine
import com.mohamed.salih.zoharybrowser.core.Store
import com.mohamed.salih.zoharybrowser.core.AppUpdate
import com.mohamed.salih.zoharybrowser.core.UpdatesConfig
import com.mohamed.salih.zoharybrowser.core.ControlConfig
import com.mohamed.salih.zoharybrowser.ui.ForceUpdateScreen
import com.mohamed.salih.zoharybrowser.ui.StopScreen
import com.mohamed.salih.zoharybrowser.ui.AboutScreen
import com.mohamed.salih.zoharybrowser.ui.BrowserScreen
import com.mohamed.salih.zoharybrowser.ui.CrashScreen
import com.mohamed.salih.zoharybrowser.ui.CrownDialog
import com.mohamed.salih.zoharybrowser.ui.DownloadsScreen
import com.mohamed.salih.zoharybrowser.ui.FavoritesScreen
import com.mohamed.salih.zoharybrowser.ui.HistoryScreen
import com.mohamed.salih.zoharybrowser.ui.HomeScreen
import com.mohamed.salih.zoharybrowser.ui.MenuSheetContent
import com.mohamed.salih.zoharybrowser.ui.OnboardingScreen
import com.mohamed.salih.zoharybrowser.ui.PrivacyScreen
import com.mohamed.salih.zoharybrowser.ui.ReaderScreen
import com.mohamed.salih.zoharybrowser.ui.SafeMode
import com.mohamed.salih.zoharybrowser.ui.SettingsScreen
import com.mohamed.salih.zoharybrowser.ui.SplashScreen
import com.mohamed.salih.zoharybrowser.ui.TabsScreen
import com.mohamed.salih.zoharybrowser.ui.TranslateScreen
import com.mohamed.salih.zoharybrowser.ui.UpdateBar
import com.mohamed.salih.zoharybrowser.ui.UpdateSheetContent
import com.mohamed.salih.zoharybrowser.ui.Zc
import com.mohamed.salih.zoharybrowser.ui.ZoharyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val REQ_TREE = 4711

class MainActivity : ComponentActivity() {
    /** The system file picker behind every page's file input. */
    private val fileChooser = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val uris: Array<android.net.Uri>? = when {
            result.resultCode != RESULT_OK -> null
            data?.clipData != null -> data.clipData!!.let { clip ->
                Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
            }
            data?.data != null -> arrayOf(data.data!!)
            else -> null
        }
        com.mohamed.salih.zoharybrowser.core.FilePick.deliver?.invoke(uris)
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        val lang = runCatching { Store(newBase).appLanguage }.getOrDefault("")
        if (lang.isBlank()) {
            super.attachBaseContext(newBase)
            return
        }
        val locale = java.util.Locale(lang)
        java.util.Locale.setDefault(locale)
        val config = android.content.res.Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getStringExtra("open") == "downloads") NavSignal.pending = "downloads"
        // a link shared while the app is already running opens in a new tab
        com.mohamed.salih.zoharybrowser.core.Incoming.read(intent)?.let {
            com.mohamed.salih.zoharybrowser.core.ShareSignal.pending = it
        }
    }

    /**
     * The folder picker, run from the Activity rather than from Compose.
     *
     * A plain startActivityForResult with its result handled here is the most compatible path
     * on MIUI: no activity-result registry, no dependence on a screen still being composed
     * when the picker returns, and every branch is logged.
     */
    fun pickDownloadFolder() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }
        com.mohamed.salih.zoharybrowser.core.AdLog.add("dl", "folder picker launch")
        val ok = runCatching { startActivityForResult(intent, REQ_TREE) }.isSuccess
        if (!ok) {
            com.mohamed.salih.zoharybrowser.core.AdLog.add("dl", "folder picker could not launch")
            toast(getString(R.string.k253))
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_TREE) return
        runCatching {
            val uri = data?.data
            com.mohamed.salih.zoharybrowser.core.AdLog.add(
                "dl", "folder picker result code=" + resultCode + " uri=" + (uri?.toString() ?: "none")
            )
            if (resultCode != RESULT_OK || uri == null) {
                com.mohamed.salih.zoharybrowser.core.AdLog.add("dl", "folder picker cancelled")
                return
            }
            val persisted = runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                true
            }.getOrElse {
                com.mohamed.salih.zoharybrowser.core.AdLog.add(
                    "dl", "persist permission failed: " + (it.javaClass.simpleName + ": " + it.message)
                )
                false
            }
            Store(this).downloadTreeUri = uri.toString()
            com.mohamed.salih.zoharybrowser.core.AdLog.add(
                "dl", "folder set to " + uri + " persisted=" + persisted
            )
            toast(getString(R.string.k107))
        }.onFailure {
            com.mohamed.salih.zoharybrowser.core.AdLog.add(
                "dl", "picker result handling failed: " + it.javaClass.simpleName + ": " + it.message
            )
            toast(getString(R.string.k164))
        }
    }

    private fun toast(message: String) {
        runCatching {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    override fun onPause() {
        super.onPause()
        com.mohamed.salih.zoharybrowser.core.GoogleSession.persist()
    }

    override fun onStop() {
        super.onStop()
        com.mohamed.salih.zoharybrowser.core.GoogleSession.persist()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.attach(this)
        com.mohamed.salih.zoharybrowser.core.FolderPick.launch = { runCatching { pickDownloadFolder() } }
        com.mohamed.salih.zoharybrowser.core.FilePick.launch = { intent ->
            val started = runCatching { fileChooser.launch(intent) }.isSuccess
            if (!started) {
                com.mohamed.salih.zoharybrowser.core.AdLog.add("pick", "file chooser could not launch")
                com.mohamed.salih.zoharybrowser.core.FilePick.deliver?.invoke(null)
            }
        }
        val buildVersion = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull() ?: "?"
        val previousCrash = readLastCrash(filesDir)
        val bootStore = Store(this)
        SafeMode.enabled = bootStore.safeMode

        if (intent?.getStringExtra("open") == "downloads") NavSignal.pending = "downloads"
        com.mohamed.salih.zoharybrowser.core.Incoming.read(intent)?.let {
            com.mohamed.salih.zoharybrowser.core.ShareSignal.pending = it
        }

        // A repackaged build is signed with another key: refuse to run at all, with no way past it.
    if (!com.mohamed.salih.zoharybrowser.core.Integrity.ok(this)) {
        setContent {
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color(0xFF05061A)),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    "النسخة دي معدّلة ومش النسخة الأصلية. نزّل VEXORA من المصدر الرسمي.",
                    color = androidx.compose.ui.graphics.Color(0xFFFF5A5F),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                    modifier = androidx.compose.ui.Modifier.padding(32.dp)
                )
            }
        }
        return
    }
    setContent {
            val systemDark = isSystemInDarkTheme()
            val bootDark = bootStore.resolvedDark(systemDark)
            ZoharyTheme(bootDark) {
                val isRtl = java.util.Locale.getDefault().language == "ar"
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Surface(color = Zc.bg, contentColor = Zc.text, modifier = Modifier.fillMaxSize()) {
                        if (previousCrash != null) {
                            CrashScreen(
                                trace = previousCrash,
                                version = buildVersion,
                                onShare = {
                                    runCatching {
                                        startActivity(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "VEXORA crash")
                                                putExtra(Intent.EXTRA_TEXT, previousCrash)
                                            }
                                        )
                                    }
                                },
                                onDismiss = {
                                    clearLastCrash(filesDir)
                                    bootStore.safeMode = true
                                    recreate()
                                }
                            )
                        } else {
                            ZoharyAppRoot(bootStore, startScreen = intent.getStringExtra("open"))
                        }
                    }
                }
            }
        }
    }
}

/** Lets a notification tap reach the running UI, not only a cold start. */
object NavSignal {
    var pending by mutableStateOf<String?>(null)
}

object Trace {
    @Volatile
    var last: String = "start"
}

enum class Screen { Splash, Onboarding, Home, Browser, Tabs, Downloads, About, Settings, Favorites, History, Privacy, Translate, Reader, FolderPicker }

@Composable
fun ZoharyAppRoot(store: Store, startScreen: String? = null) {
    val systemDark = isSystemInDarkTheme()
    var dark by remember { mutableStateOf(store.resolvedDark(systemDark)) }

    ZoharyTheme(dark) {
        val isRtl = java.util.Locale.getDefault().language == "ar"
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Surface(color = Zc.bg, contentColor = Zc.text, modifier = Modifier.fillMaxSize()) {
                ZoharyApp(store = store, dark = dark, startScreen = startScreen) { newDark ->
                    store.themeChoice = if (newDark) "dark" else "light"
                    store.darkMode = newDark
                    dark = newDark
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoharyApp(store: Store, dark: Boolean, startScreen: String? = null, onThemeChange: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val engine = remember { BrowserEngine(ctx, store) }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1.0.0" }
            .getOrElse { "1.0.0" }
    }

    var screen by remember {
        mutableStateOf(
            when {
                startScreen == "downloads" -> Screen.Downloads
                store.onboarded -> Screen.Home
                else -> Screen.Splash
            }
        )
    }
    Trace.last = "screen=" + screen.name

    val installedCode = remember {
        runCatching {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionCode
        }.getOrElse { 0 }
    }
    var update by remember { mutableStateOf(UpdatesConfig.cached(ctx)) }
    var control by remember { mutableStateOf(ControlConfig.cached(ctx)) }
    var updateDismissed by remember { mutableStateOf(UpdatesConfig.dismissed(ctx)) }
    var showUpdate by remember { mutableStateOf(false) }
    val visibleUpdate = update?.takeIf { it.versionCode > installedCode && it.versionCode != updateDismissed }
    var about by remember { mutableStateOf(AboutConfig.cached(ctx)) }
    var ads by remember { mutableStateOf(AdsConfig.cached(ctx)) }
    var showCrown by remember { mutableStateOf(false) }
    var dlToast by remember { mutableStateOf<String?>(null) }
    var lastDlId by remember { mutableStateOf(0L) }
    var signInTab by remember { mutableStateOf<Int?>(null) }
    var signInNote by remember { mutableStateOf<String?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    // Google sign-in: he leaves settings for Google's own page, so the app watches where that
    // tab lands and brings him back to settings the moment the flow is done - or says it stopped.
    LaunchedEffect(signInTab, screen) {
        val id = signInTab ?: return@LaunchedEffect
        if (screen != Screen.Browser) return@LaunchedEffect
        val started = System.currentTimeMillis()
        while (true) {
            kotlinx.coroutines.delay(600)
            val tab = engine.tabs.firstOrNull { it.id == id }
            if (tab == null) {
                // the tab is gone (he closed it): nothing to wait for, stay where he is
                signInTab = null
                return@LaunchedEffect
            }
            val url = tab.url.lowercase()
            val done = com.mohamed.salih.zoharybrowser.core.GoogleSession.signedIn() &&
                url.contains("google.") &&
                !url.contains("accounts.google") &&
                !url.contains("servicelogin") &&
                !url.contains("signin")
            if (done) {
                com.mohamed.salih.zoharybrowser.core.GoogleSession.refreshEmail(ctx)
                runCatching { engine.closeTab(id) }
                signInTab = null
                signInNote = ctx.getString(R.string.k337)
                screen = Screen.Settings
                return@LaunchedEffect
            }
            if (System.currentTimeMillis() - started > 180_000L) {
                runCatching { engine.closeTab(id) }
                signInTab = null
                signInNote = ctx.getString(R.string.k338)
                screen = Screen.Settings
                return@LaunchedEffect
            }
        }
    }


    // the switch's own state: Compose-observable, so the button lights up the moment it is tapped
    var dataSaverOn by remember { mutableStateOf(store.dataSaver) }
    var readerTitle by remember { mutableStateOf("") }
    var readerText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        // a start that got this far means any stored report is stale
        clearLastCrash(ctx.filesDir)
        runCatching { store.purgeBadHistory() }
        withContext(Dispatchers.IO) {
            AboutConfig.refresh(ctx)
            AdsConfig.refresh(ctx)
            UpdatesConfig.refresh(ctx)
            ControlConfig.refresh(ctx)
        }
        about = AboutConfig.cached(ctx)
        ads = AdsConfig.cached(ctx)
        update = UpdatesConfig.cached(ctx)
        control = ControlConfig.cached(ctx)
    }

    // any later pull (settings refresh) drops straight into the home screen
    LaunchedEffect(AdsConfig.version) {
        ads = AdsConfig.cached(ctx)
    }

    LaunchedEffect(UpdatesConfig.version) {
        update = UpdatesConfig.cached(ctx)
    }

    LaunchedEffect(ControlConfig.version) {
        control = ControlConfig.cached(ctx)
    }

    LaunchedEffect(dark) { engine.setDark(dark) }

    // Warm the home banner as soon as the ad SDK is up, while the splash is still on screen,
    // so home draws with the ad already in place instead of asking when it appears.
    LaunchedEffect(com.mohamed.salih.zoharybrowser.core.UnityAdsState.initOk) {
        if (!com.mohamed.salih.zoharybrowser.core.UnityAdsState.initOk) return@LaunchedEffect
        kotlinx.coroutines.delay(150)
        runCatching {
            com.mohamed.salih.zoharybrowser.core.UnityAdsBridge
                .createBanner(ctx, "home-bottom-big", 300, 250)
            com.mohamed.salih.zoharybrowser.core.UnityAdsBridge
                .createBanner(ctx, "home-top", 320, 50)
        }
    }

    fun openBrowser(url: String) {
        val isWeb = com.mohamed.salih.zoharybrowser.core.Schemes.isWeb(url)
        val isApp = com.mohamed.salih.zoharybrowser.core.Schemes.isAppLink(url)
        com.mohamed.salih.zoharybrowser.core.AdLog.add(
            "search", "openBrowser in=\"" + url + "\" web=" + isWeb + " appLink=" + isApp
        )
        // only a real app link (market://, tel:, ...) leaves the app; a search phrase is a
        // query and must go to the engine as before
        if (isApp) {
            val opened = com.mohamed.salih.zoharybrowser.core.Schemes.openOutside(ctx, url)
            com.mohamed.salih.zoharybrowser.core.AdLog.add("search", "handed to system=" + opened)
            return
        }
        val target = store.normalize(url)
        val tab = engine.newTab(target)
        com.mohamed.salih.zoharybrowser.core.AdLog.add(
            "search", "new tab " + tab.id + " -> \"" + target + "\" tabs=" + engine.tabs.size
        )
        screen = Screen.Browser
    }

    LaunchedEffect(com.mohamed.salih.zoharybrowser.core.ShareSignal.pending) {
        val incoming = com.mohamed.salih.zoharybrowser.core.ShareSignal.pending
        if (incoming != null) {
            com.mohamed.salih.zoharybrowser.core.ShareSignal.pending = null
            if (com.mohamed.salih.zoharybrowser.core.Schemes.isWeb(incoming)) {
                engine.newTab(incoming)
                screen = Screen.Browser
            } else {
                // market://, intent://, tel: and the like are app links from an ad click, not
                // pages: decide them with the same policy, never open a tab and never hand a raw
                // intent to the system
                com.mohamed.salih.zoharybrowser.core.Schemes.openOutside(ctx, incoming)
            }
        }
    }

    // a download that starts shows a bar over whatever screen he is on
    LaunchedEffect(Unit) {
        while (true) {
            val newest = com.mohamed.salih.zoharybrowser.core.Downloader.tasks.firstOrNull()
            if (newest != null && newest.id > lastDlId) {
                lastDlId = newest.id
                dlToast = newest.fileName
            }
            kotlinx.coroutines.delay(700)
        }
    }
    LaunchedEffect(dlToast) {
        if (dlToast != null) {
            kotlinx.coroutines.delay(6000)
            dlToast = null
        }
    }

    LaunchedEffect(NavSignal.pending) {
        if (NavSignal.pending == "downloads") {
            screen = Screen.Downloads
            NavSignal.pending = null
        }
    }

    BackHandler(enabled = screen != Screen.Home) {
        when {
            screen == Screen.Browser -> {
                val wv = engine.current?.webView
                if (wv != null && wv.canGoBack()) wv.goBack() else screen = Screen.Home
            }
            else -> screen = Screen.Home
        }
    }

    val requiredUpdate = update?.takeIf { it.versionCode > com.mohamed.salih.zoharybrowser.BuildConfig.RELEASE_NUMBER }

    if (control.first) {
        StopScreen(control.second)
        return
    }
    // a version the dashboard stopped on its own: only installs on that exact build stop
    val stoppedVersion = remember(control) {
        runCatching {
            val blocked = ControlConfig.blockedCodes(ctx)
            com.mohamed.salih.zoharybrowser.core.AdLog.add(
                "gate", "blocked=" + blocked.joinToString(",") + " installed=" + installedCode
            )
            blocked.contains(installedCode)
        }.getOrElse {
            com.mohamed.salih.zoharybrowser.core.AdLog.add("gate", "blocked read failed: " + it)
            false
        }
    }
    if (stoppedVersion) {
        StopScreen(control.second.ifBlank { stringResource(R.string.k116) })
        return
    }
    if (requiredUpdate != null) {
        ForceUpdateScreen(requiredUpdate) {
            val link = requiredUpdate.url
            val opened = runCatching {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
            if (!opened) openBrowser(link)
        }
        return
    }

    Box(Modifier.fillMaxSize().background(Zc.bg)) {
        androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            UpdateBar(
                update = visibleUpdate,
                onOpen = { showUpdate = true },
                onClose = {
                    val code = visibleUpdate?.versionCode ?: 0
                    updateDismissed = code
                    UpdatesConfig.dismiss(ctx, code)
                }
            )
            Box(Modifier.weight(1f)) {
            when (screen) {
                Screen.Splash -> SplashScreen(
                    autoAdvance = store.onboarded,
                    onStart = { screen = Screen.Onboarding },
                    onSkip = { screen = Screen.Home }
                )

                Screen.Onboarding -> OnboardingScreen {
                    store.onboarded = true
                    screen = Screen.Home
                }

                Screen.Home -> HomeScreen(
                    quickLinks = store.quickLinks,
                    recentSearches = com.mohamed.salih.zoharybrowser.core.SearchHistory.queries(store.history),
                    topSites = store.topSites(),
                    tabCount = engine.tabs.size.coerceAtLeast(1),
                    canGoBack = engine.current?.canGoBack == true,
                    canGoForward = engine.current?.canGoForward == true,
                    onOpenDrawer = { showMenu = true },
                    onCrown = { showCrown = true },
                    onSearch = { openBrowser(it) },
                    onOpenUrl = { openBrowser(it) },
                    onDeleteQuickLink = { store.deleteQuickLink(it) },
                    onRestoreQuickLinks = { store.restoreDefaultQuickLinks() },
                    onAddQuickLink = {
                        runCatching { store.addQuickLink(it) }
                            .onFailure {
                                com.mohamed.salih.zoharybrowser.core.AdLog.add(
                                    "home", "shortcut save failed: " + it.javaClass.simpleName + ": " + it.message
                                )
                            }
                    },
                    ads = ads,
                    onAdClick = { openBrowser(it.url) },
                    onOpenTabs = { screen = Screen.Tabs },
                    onMenu = { showMenu = true },
                    onBack = { engine.goBack() },
                    onForward = { engine.goForward() }
                )

                Screen.Browser -> {
                    val tab = engine.current ?: engine.ensureTab()
                    BrowserScreen(
                        engine = engine,
                        tab = tab,
                        tabCount = engine.tabs.size,
                        onOpenTabs = { screen = Screen.Tabs },
                        onMenu = { showMenu = true },
                        onNewTab = { engine.newTab(store.homeUrl) },
                        onCloseTab = { id ->
                            engine.closeTab(id)
                            if (engine.tabs.isEmpty()) screen = Screen.Home
                        },
                        onHome = { screen = Screen.Home }
                    )
                }

                Screen.Tabs -> TabsScreen(
                    tabs = engine.tabs,
                    currentId = engine.currentTabId,
                    onSelect = {
                        engine.select(it)
                        screen = Screen.Browser
                    },
                    onClose = { engine.closeTab(it) },
                    onCloseAll = {
                        engine.closeAll()
                        screen = Screen.Home
                    },
                    onNewTab = {
                        engine.newTab(store.homeUrl)
                        screen = Screen.Browser
                    },
                    onBack = { screen = Screen.Home }
                )

                Screen.Downloads -> DownloadsScreen { screen = Screen.Home }

                Screen.FolderPicker -> com.mohamed.salih.zoharybrowser.ui.FolderPickerScreen(
                    store = store,
                    onPickSystem = {
                        screen = Screen.Settings
                        com.mohamed.salih.zoharybrowser.core.FolderPick.launch?.invoke()
                    },
                    onBack = { screen = Screen.Settings }
                )

                Screen.About -> AboutScreen(
                    content = about,
                    version = version,
                    packageName = ctx.packageName,
                    onBack = { screen = Screen.Home }
                )

                Screen.Translate -> TranslateScreen(onBack = { screen = Screen.Home })

                Screen.Reader -> ReaderScreen(
                    title = readerTitle,
                    text = readerText,
                    onBack = { screen = Screen.Browser },
                    onReload = {
                        engine.readArticle { t, x ->
                            readerTitle = t
                            readerText = x
                        }
                    }
                )

                Screen.Settings -> SettingsScreen(
                    notice = signInNote,
                    onNoticeShown = { signInNote = null },
                    store = store,
                    version = version,
                    dark = dark,
                    onToggleDark = onThemeChange,
                    onBlockToggle = { engine.refreshBlocking() },
                    onDataSaver = {
                        dataSaverOn = it
                        engine.applyDataSaver()
                    },
                    onPickFolder = { screen = Screen.FolderPicker },
                    onLanguageChange = { (ctx as? android.app.Activity)?.recreate() },
                    onGoogleSignIn = {
                        val tab = engine.newTab("https://accounts.google.com/ServiceLogin?service=mail")
                        signInTab = tab.id
                        signInNote = null
                        engine.select(tab.id)
                        screen = Screen.Browser
                    },
                    onBack = { screen = Screen.Home },
                    onChanged = { engine.setDark(dark) }
                )

                Screen.Favorites -> FavoritesScreen(
                    bookmarks = store.bookmarks,
                    onOpen = { openBrowser(it) },
                    onDelete = {
                        val before = store.bookmarks.size
                        store.bookmarks = store.bookmarks.filterNot { b -> b.url == it.url }
                        com.mohamed.salih.zoharybrowser.core.AdLog.add(
                            "fav", "bookmark deleted: " + it.url + " (" + before + " -> " + store.bookmarks.size + ")"
                        )
                    },
                    onDeleteAll = {
                        val before = store.bookmarks.size
                        store.bookmarks = emptyList()
                        com.mohamed.salih.zoharybrowser.core.AdLog.add(
                            "fav", "all bookmarks deleted (" + before + ")"
                        )
                    },
                    onBack = { screen = Screen.Home }
                )

                Screen.History -> HistoryScreen(
                    history = store.history,
                    onOpen = { openBrowser(it) },
                    onClear = { store.history = emptyList() },
                    onDelete = { h ->
                        val before = store.history.size
                        store.history = store.history.filterNot { it.url == h.url }
                        com.mohamed.salih.zoharybrowser.core.AdLog.add(
                            "hist", "history row deleted: " + h.url + " (" + before + " -> " + store.history.size + ")"
                        )
                    },
                    onDeleteMany = { gone ->
                        val urls = gone.map { it.url }.toSet()
                        store.history = store.history.filterNot { it.url in urls }
                    },
                    onToggleFavorite = { h ->
                        val saved = store.bookmarks.any { it.url == h.url }
                        store.bookmarks = if (saved) {
                            store.bookmarks.filterNot { it.url == h.url }
                        } else {
                            store.bookmarks + com.mohamed.salih.zoharybrowser.core.Bookmark(
                                h.title, h.url, System.currentTimeMillis()
                            )
                        }
                    },
                    onIsFavorite = { url -> store.bookmarks.any { it.url == url } },
                    onBack = { screen = Screen.Home }
                )

                Screen.Privacy -> PrivacyScreen(
                    store = store,
                    recentBlocked = engine.recentBlocked.toList(),
                    blockedTotal = engine.blockedTotal,
                    blockedThisPage = engine.blockedThisPage,
                    onAllowCurrentSite = { engine.allowCurrentSite() },
                    onBlockToggle = { engine.refreshBlocking() },
                    onBack = { screen = Screen.Home }
                )
            }
            }
        }
    }

    dlToast?.let { name ->
        Box(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = androidx.compose.ui.Alignment.BottomCenter
        ) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 14.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                    .background(Zc.card)
                    .clickable {
                        dlToast = null
                        screen = Screen.Downloads
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Icon(
                    Zi.Download, null, tint = Zc.mint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.k133), style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = Zc.textDim)
                    Text(
                        name,
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.k083),
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = Zc.purpleLight
                )
            }
        }
    }

    // while the page is being read aloud there is always a way to stop it
    val speechNotice = com.mohamed.salih.zoharybrowser.core.PageSpeech.notice
    if (speechNotice != null) {
        Box(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = androidx.compose.ui.Alignment.BottomCenter
        ) {
            com.mohamed.salih.zoharybrowser.ui.SpeechNoticeBar(
                text = speechNotice,
                onSettings = {
                    com.mohamed.salih.zoharybrowser.core.PageSpeech.openSettings(ctx)
                    com.mohamed.salih.zoharybrowser.core.PageSpeech.dismissNotice()
                },
                onDismiss = { com.mohamed.salih.zoharybrowser.core.PageSpeech.dismissNotice() },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 14.dp)
            )
        }
    }

    // what the bar says: the chosen language, and the voice the engine actually took
    @androidx.compose.runtime.Composable
    fun speechLanguageLabel(): String {
        val chosen = com.mohamed.salih.zoharybrowser.core.PageSpeech.current()
            ?: java.util.Locale.getDefault()
        val name = chosen.getDisplayName(java.util.Locale.forLanguageTag("ar"))
        val voice = com.mohamed.salih.zoharybrowser.core.PageSpeech.voiceLabel
        return if (voice.isNullOrBlank()) name else name + " · " + voice
    }

    var showSpeechLang by remember { mutableStateOf(false) }
    if (com.mohamed.salih.zoharybrowser.core.PageSpeech.speaking) {
        Box(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = androidx.compose.ui.Alignment.BottomCenter
        ) {
            com.mohamed.salih.zoharybrowser.ui.SpeechStopBar(
                languageLabel = speechLanguageLabel(),
                onLanguage = {
                    com.mohamed.salih.zoharybrowser.core.PageSpeech.warmUp(ctx)
                    showSpeechLang = true
                },
                onStop = { com.mohamed.salih.zoharybrowser.core.PageSpeech.stop() },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 14.dp)
            )
        }
    }
    if (showSpeechLang) {
        com.mohamed.salih.zoharybrowser.ui.SpeechLanguageSheet(
            languages = com.mohamed.salih.zoharybrowser.core.PageSpeech.languages(ctx),
            current = com.mohamed.salih.zoharybrowser.core.PageSpeech.current(),
            autoOn = com.mohamed.salih.zoharybrowser.core.PageSpeech.manual == null,
            onAuto = {
                com.mohamed.salih.zoharybrowser.core.PageSpeech.clearOverride(ctx)
                showSpeechLang = false
            },
            onPick = { locale ->
                com.mohamed.salih.zoharybrowser.core.PageSpeech.choose(ctx, locale)
                showSpeechLang = false
                // the new language takes effect on what he is hearing now, not on the next page
                if (com.mohamed.salih.zoharybrowser.core.PageSpeech.speaking) {
                    engine.readArticleWithLang { t2, x2, l2 ->
                        com.mohamed.salih.zoharybrowser.core.PageSpeech.speak(ctx, t2, x2, l2) { msg ->
                            if (msg.isNotBlank()) {
                                android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            },
            onDismiss = { showSpeechLang = false }
        )
    }

    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Zc.panel,
            contentColor = Zc.text,
            dragHandle = { BottomSheetDefaults.DragHandle(color = Zc.textMuted) }
        ) {
            MenuSheetContent(
                version = version,
                darkMode = dark,
                onToggleDark = onThemeChange,
                desktop = engine.current?.desktop == true,
                onToggleDesktop = {
                    showMenu = false
                    val t = engine.current
                    if (t != null) engine.setDesktop(t, !t.desktop)
                },
                dataSaver = dataSaverOn,
                onToggleDataSaver = {
                    val next = !dataSaverOn
                    dataSaverOn = next
                    store.dataSaver = next
                    engine.applyDataSaver()
                },
                onReader = {
                    showMenu = false
                    engine.readArticle { t, x ->
                        readerTitle = t
                        readerText = x
                        screen = Screen.Reader
                    }
                },
                onSpeakPage = {
                    showMenu = false
                    engine.readArticleWithLang { t, x, lg ->
                        if (x.isBlank()) {
                            android.widget.Toast.makeText(
                                ctx, ctx.getString(R.string.k292), android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            com.mohamed.salih.zoharybrowser.core.PageSpeech.speak(ctx, t, x, lg) { msg ->
                                if (msg.isNotBlank()) {
                                    android.widget.Toast.makeText(
                                        ctx, msg, android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                },
                onFavorites = { showMenu = false; screen = Screen.Favorites },
                onHistory = { showMenu = false; screen = Screen.History },
                onDownloads = { showMenu = false; screen = Screen.Downloads },
                onIncognito = {
                    showMenu = false
                    engine.newTab(store.homeUrl, incognito = true)
                    screen = Screen.Browser
                },
                onPrivacy = { showMenu = false; screen = Screen.Privacy },
                onSettings = { showMenu = false; screen = Screen.Settings },
                onAbout = { showMenu = false; screen = Screen.About },
                onTranslateText = { showMenu = false; screen = Screen.Translate },
                onFindInPage = {
                    showMenu = false
                    if (engine.current != null) {
                        com.mohamed.salih.zoharybrowser.core.FindSignal.pending =
                            com.mohamed.salih.zoharybrowser.core.FindSignal.pending + 1
                        screen = Screen.Browser
                    }
                },
                onTranslate = {
                    showMenu = false
                    val t = engine.current
                    if (t != null) {
                        screen = Screen.Browser
                        engine.translatePage(t)
                    }
                },
                blockedTotal = engine.blockedTotal
            )
        }
    }

    if (showUpdate && visibleUpdate != null) {
        ModalBottomSheet(
            onDismissRequest = { showUpdate = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Zc.panel,
            contentColor = Zc.text,
            dragHandle = { BottomSheetDefaults.DragHandle(color = Zc.textMuted) }
        ) {
            UpdateSheetContent(
                update = visibleUpdate,
                onDownload = {
                    showUpdate = false
                    val link = visibleUpdate.url
                    val opened = runCatching {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.isSuccess
                    if (!opened) openBrowser(link)
                },
                onClose = { showUpdate = false }
            )
        }
    }

    if (showCrown) CrownDialog { showCrown = false }
}
