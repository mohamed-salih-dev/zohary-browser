package com.mohamed.salih.zoharybrowser.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamed.salih.zoharybrowser.core.QuickLink

@Composable
fun HomeScreen(
    quickLinks: List<QuickLink>,
    recentSearches: List<String>,
    topSites: List<QuickLink>,
    tabCount: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onOpenDrawer: () -> Unit,
    onCrown: () -> Unit,
    onSearch: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onAddQuickLink: (QuickLink) -> Unit,
    onDeleteQuickLink: (QuickLink) -> Unit,
    onRestoreQuickLinks: () -> Unit,
    ads: List<com.mohamed.salih.zoharybrowser.core.HouseAd>,
    onAdClick: (com.mohamed.salih.zoharybrowser.core.HouseAd) -> Unit,
    onOpenTabs: () -> Unit,
    onMenu: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<QuickLink?>(null) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var fieldFocused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    // his own past searches, filtered as he types
    val mine = remember(query, recentSearches) {
        if (query.isBlank()) emptyList()
        else recentSearches.filter { it.contains(query, ignoreCase = true) && it != query }.take(3)
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(280)
        suggestions = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.mohamed.salih.zoharybrowser.core.GoogleSuggest.fetch(query)
        }.filter { it != query && !mine.contains(it) }.take(6)
    }

    fun submit(text: String, source: String) {
        com.mohamed.salih.zoharybrowser.core.AdLog.add(
            "search", "submit (" + source + "): \"" + text + "\" len=" + text.length
        )
        query = text
        focus.clearFocus()
        fieldFocused = false
        suggestions = emptyList()
        onSearch(text)
    }

    // The microphone: the phone's own recogniser, and a spoken reason when it cannot start.
    val vctx = androidx.compose.ui.platform.LocalContext.current
    var voiceError by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }
    val voiceNoEngine = stringResource(R.string.k284)
    val voiceDenied = stringResource(R.string.k285)
    val voiceNoMatch = stringResource(R.string.k286)
    val voiceNetwork = stringResource(R.string.k288)
    val voiceEngineRefused = stringResource(R.string.k334)
    val voiceNoService = stringResource(R.string.k336)
    val voiceSystemScreen = stringResource(R.string.k339)
    val voiceNoActivity = stringResource(R.string.k340)

    // The system's own voice screen: it runs in its own process, so the binding that fails on
    // MIUI with error 9 is not involved at all.
    val voiceActivity = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val heard = result.data
            ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()?.trim().orEmpty()
        if (result.resultCode == android.app.Activity.RESULT_OK && heard.isNotEmpty()) {
            com.mohamed.salih.zoharybrowser.core.Voice.preferActivity = true
            voiceError = null
            submit(heard, "voice")
        } else {
            voiceError = voiceNoActivity
        }
    }

    fun startActivityVoice() {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
            putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        voiceError = voiceSystemScreen
        runCatching { voiceActivity.launch(intent) }.onFailure { voiceError = voiceNoActivity }
    }

    fun micGranted(): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(
            vctx, Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    // The recogniser must be started after the window is back in front of him. Starting it from
    // the permission callback runs it while the activity is still paused, and the engine answers
    // "no permission" even though the grant has just been given - which is exactly the false
    // denial he saw.
    var pendingStart by remember { mutableStateOf(false) }
    var micLauncher by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val handler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var tries by remember { mutableStateOf(0) }

    fun startVoice() {
        voiceError = null
        if (!micGranted()) {
            pendingStart = true
            micLauncher?.invoke(Manifest.permission.RECORD_AUDIO)
            return
        }
        // a phone with no speech service at all is a different answer from one that refuses,
        // and only the first one means "this will not work however many times you tap"
        if (com.mohamed.salih.zoharybrowser.core.Voice.services(vctx).isEmpty()) {
            voiceError = voiceNoService
            return
        }
        if (!com.mohamed.salih.zoharybrowser.core.Voice.hasRecogniser(vctx)) {
            voiceError = voiceNoEngine
            return
        }
        listening = true
        com.mohamed.salih.zoharybrowser.core.Voice.listen(
            vctx,
            onText = { heard ->
                listening = false
                if (heard.isBlank()) voiceError = voiceNoMatch else submit(heard, "voice")
            },
            onFail = { code ->
                listening = false
                voiceError = when (code) {
                    com.mohamed.salih.zoharybrowser.core.Voice.FAIL_PERMISSION -> {
                        // the engine can report this on the first start after a grant even though
                        // the permission is there: one clean retry, then it is a real refusal
                        if (micGranted() && tries < 1) {
                            tries++
                            handler.postDelayed({ startVoice() }, 300)
                            null
                        } else if (micGranted()) {
                            // MIUI's in-process recogniser answers 9 even with the grant in hand:
                            // the system's own voice screen runs outside this binding, so use it
                            if (com.mohamed.salih.zoharybrowser.core.Voice.lastErrorCode == 9) {
                                handler.post { startActivityVoice() }
                                null
                            } else {
                                voiceEngineRefused + " (كود " +
                                    com.mohamed.salih.zoharybrowser.core.Voice.lastErrorCode + ")"
                            }
                        } else {
                            voiceDenied
                        }
                    }
                    com.mohamed.salih.zoharybrowser.core.Voice.FAIL_NO_MATCH -> voiceNoMatch
                    com.mohamed.salih.zoharybrowser.core.Voice.FAIL_NETWORK -> voiceNetwork
                    com.mohamed.salih.zoharybrowser.core.Voice.FAIL_NO_ENGINE -> voiceNoEngine
                    else -> voiceNoMatch
                }
            }
        )
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // the grant is in; give the window the moment it needs to come back, then listen
            pendingStart = true
            handler.postDelayed({
                if (pendingStart) {
                    pendingStart = false
                    startVoice()
                }
            }, 350)
        } else {
            pendingStart = false
            voiceError = voiceDenied
        }
    }

    micLauncher = { perm -> micPermission.launch(perm) }

    val onMic: () -> Unit = {
        voiceError = null
        tries = 0
        when {
            com.mohamed.salih.zoharybrowser.core.Voice.preferActivity -> startActivityVoice()
            micGranted() -> startVoice()
            else -> micLauncher?.invoke(Manifest.permission.RECORD_AUDIO)
        }
    }

    Backdrop(BackdropKind.CITY) {
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenDrawer() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Zi.Menu, null, tint = Zc.text, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable { onCrown() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Zi.Crown, null, tint = Zc.gold, modifier = Modifier.size(24.dp))
                    }
                }

                TopBannerSlot("home-top")
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ZoharyMark(size = 96.dp)
                    Spacer(Modifier.height(6.dp))
                    Text("VEXORA", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(2.dp))
                    Text(stringResource(R.string.k148), style = MaterialTheme.typography.bodyMedium, color = Zc.textDim)
                }

                Spacer(Modifier.height(18.dp))
                SearchBar(
                    query = query,
                    onQueryChange = {
                        if (query.isEmpty() && it.isNotEmpty()) {
                            com.mohamed.salih.zoharybrowser.core.AdLog.add("search", "typing started")
                        }
                        query = it
                        if (it.isEmpty()) {
                            suggestions = emptyList()
                            fieldFocused = false
                            focus.clearFocus()
                        }
                    },
                    onFocusChange = {
                        fieldFocused = it
                        com.mohamed.salih.zoharybrowser.core.AdLog.add("search", "field focus=" + it)
                    },
                    onSubmit = { source ->
                        if (query.isNotBlank()) submit(query, source)
                        else com.mohamed.salih.zoharybrowser.core.AdLog.add("search", "submit ignored: empty")
                    },
                    onVoice = onMic,
                    voiceError = voiceError,
                    offerSettings = voiceError != voiceNoService,
                    onOpenSettings = {
                        runCatching {
                            vctx.startActivity(
                                android.content.Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.fromParts("package", vctx.packageName, null)
                                )
                            )
                        }
                    },
                    listening = listening
                )

                if (fieldFocused && query.isNotBlank() && (mine.isNotEmpty() || suggestions.isNotEmpty())) {
                    Spacer(Modifier.height(6.dp))
                    SuggestionList(
                        mine = mine,
                        google = suggestions,
                        onPick = { submit(it, "suggestion") }
                    )
                }

                Spacer(Modifier.height(14.dp))
                AppGrid(
                    links = quickLinks,
                    onOpenUrl = onOpenUrl,
                    onAdd = { showAdd = true },
                    onDelete = { pendingDelete = it }
                )
                // Its own row, clear of the shortcut grid, on an opaque chip: the label used to sit
                // close enough to the second row of tiles to read as if it were behind them.
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "استعادة الافتراضي",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.textDim,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Zc.cardTop)
                            .clickable { onRestoreQuickLinks() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))

                if (ads.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    GlassCard(Modifier.fillMaxWidth(), radius = 24.dp) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.k022), style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Zc.cardTop)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        stringResource(R.string.k033),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Zc.textMuted
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(ads) { item ->
                                    NewsAdCard(item.title, item.body, item.image) { onAdClick(item) }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                GlassCard(Modifier.fillMaxWidth(), radius = 24.dp) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Zi.Sort, null, tint = Zc.textDim, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.weight(1f))
                            Text(stringResource(R.string.k113), style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.width(6.dp))
                            Icon(Zi.ChevronRight, null, tint = Zc.textDim, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(topSites) { site ->
                                TopSiteTile(site, onClick = { onOpenUrl(site.url) })
                            }
                        }
                    }
                }
                // today's matches first, then the news under them
                SportsCard()
                Spacer(Modifier.height(16.dp))
                NewsCard(onOpen = onOpenUrl)

                // the last block on the page: the ad under the most-visited section
                Spacer(Modifier.height(16.dp))
                BigAdSlot("home-bottom")
                TopBannerSlot("home-bottom-extra")
                Spacer(Modifier.height(8.dp))
                BannerSlot(slot = "home")
                Spacer(Modifier.height(16.dp))
            }
            BottomBar(
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                tabCount = tabCount,
                onBack = onBack,
                onForward = onForward,
                onHome = {},
                onTabs = onOpenTabs,
                onMenu = onMenu
            )
        }
    }

    pendingDelete?.let { victim ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف الاختصار") },
            text = { Text("هيتشال «" + victim.title + "» من الرئيسية. تقدر ترجّع الافتراضي في أي وقت.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    onDeleteQuickLink(victim)
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            },
            containerColor = Zc.card
        )
    }
    if (showAdd) {
        AddQuickLinkDialog(
            onDismiss = { showAdd = false },
            onAdd = {
                showAdd = false
                onAddQuickLink(it)
            }
        )
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmit: (String) -> Unit,
    onVoice: () -> Unit,
    voiceError: String?,
    offerSettings: Boolean,
    onOpenSettings: () -> Unit,
    listening: Boolean
) {
    Column(Modifier.fillMaxWidth()) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(Zc.panelSoft)
            .border(1.dp, Zc.purpleLight, RoundedCornerShape(27.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { onVoice() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Zi.Mic,
                    stringResource(R.string.k283),
                    tint = if (listening) Zc.purpleLight else Zc.textDim,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        stringResource(R.string.k040),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Zc.textMuted
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Zc.text,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Start
                    ),
                    cursorBrush = SolidColor(Zc.purpleLight),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { onSubmit("keyboard Go") },
                        onSearch = { onSubmit("keyboard Search") },
                        onDone = { onSubmit("keyboard Done") },
                        onSend = { onSubmit("keyboard Send") }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChange(it.isFocused) }
                )
            }
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Zc.cardBorder)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Zi.Close, stringResource(R.string.k238), tint = Zc.text, modifier = Modifier.size(17.dp))
                }
            }
            Spacer(Modifier.width(8.dp))
            // a real, tappable search button: his keyboard's Go key is not guaranteed to fire
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Zc.purple)
                    .clickable { onSubmit("button") },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Search, stringResource(R.string.k039), tint = Zc.text, modifier = Modifier.size(20.dp))
            }
        }
    }
        if (listening) {
            Text(
                stringResource(R.string.k287),
                style = MaterialTheme.typography.labelSmall,
                color = Zc.purpleLight,
                modifier = Modifier.padding(start = 14.dp, top = 6.dp)
            )
        }
        if (voiceError != null) {
            Text(
                voiceError,
                style = MaterialTheme.typography.labelSmall,
                color = Zc.gold,
                modifier = Modifier.padding(start = 14.dp, top = 6.dp)
            )
            // a refusal is not a dead end: this opens the app's own permission page
            if (offerSettings) Text(
                stringResource(R.string.k333),
                style = MaterialTheme.typography.labelSmall,
                color = Zc.purpleLight,
                modifier = Modifier
                    .padding(start = 14.dp, top = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenSettings() }
                    .padding(vertical = 4.dp)
            )
        }
    }
}

/**
 * Today's news in three sections: general, football, everything else.
 *
 * Every headline carries its own picture, the newest comes first, and nothing older than 48
 * hours is shown. Nothing here waits on the network: the cached list shows at once and a
 * failed fetch leaves it in place, marked as saved.
 */
@Composable
private fun NewsCard(onOpen: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        com.mohamed.salih.zoharybrowser.core.News.loadIfStale(ctx)
    }
    val news = com.mohamed.salih.zoharybrowser.core.News
    val all = news.items
    val loading = news.loading
    if (all.values.all { it.isEmpty() } && !loading) return

    GlassCard(Modifier.fillMaxWidth(), radius = 26.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.k016), style = MaterialTheme.typography.titleLarge)
                    if (news.isStale()) {
                        Text(
                            stringResource(R.string.k228),
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.gold
                        )
                    }
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Zc.cardBorder)
                        .clickable(enabled = !loading) { news.refresh(ctx) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (loading) stringResource(R.string.k134) else stringResource(R.string.k158),
                        style = MaterialTheme.typography.labelMedium,
                        color = Zc.purpleLight
                    )
                }
            }

            com.mohamed.salih.zoharybrowser.core.News.Cat.values().forEach { cat ->
                val list = all[cat].orEmpty()
                if (list.isEmpty()) return@forEach
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(width = 4.dp, height = 16.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Zc.primaryGradient)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        cat.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = Zc.text
                    )
                }
                Spacer(Modifier.height(10.dp))
                NewsLead(list.first(), onOpen)
                list.drop(1).take(9).forEach { item ->
                    Spacer(Modifier.height(10.dp))
                    NewsRow(item, onOpen)
                }
            }

            if (all.values.all { it.isEmpty() }) {
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.k129),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim
                )
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}

/** The first story of a section: picture on top, headline under it. */
@Composable
private fun NewsLead(
    item: com.mohamed.salih.zoharybrowser.core.News.Item,
    onOpen: (String) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Zc.card)
            .clickable { onOpen(item.link) }
    ) {
        coil.compose.AsyncImage(
            model = item.image,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(18.dp))
        )
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall,
                color = Zc.text,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
            Spacer(Modifier.height(6.dp))
            Text(
                com.mohamed.salih.zoharybrowser.core.News.timeLabel(item.time) + " · " + item.source,
                style = MaterialTheme.typography.labelSmall,
                color = Zc.textMuted
            )
        }
    }
}

/** A following story: a small square picture with the headline beside it. */
@Composable
private fun NewsRow(
    item: com.mohamed.salih.zoharybrowser.core.News.Item,
    onOpen: (String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onOpen(item.link) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        coil.compose.AsyncImage(
            model = item.image,
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .size(78.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyMedium,
                color = Zc.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start
            )
            Spacer(Modifier.height(4.dp))
            Text(
                com.mohamed.salih.zoharybrowser.core.News.timeLabel(item.time) + " · " + item.source,
                style = MaterialTheme.typography.labelSmall,
                color = Zc.textMuted
            )
        }
    }
}

@Composable
private fun AppGrid(
    links: List<QuickLink>,
    onOpenUrl: (String) -> Unit,
    onAdd: () -> Unit,
    onDelete: (QuickLink) -> Unit
) {
    // every shortcut is shown: the add tile is the last cell, never a replacement for one
    val cells: List<QuickLink?> = links + listOf(null)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        cells.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { link ->
                    if (link == null) AddTile(onAdd)
                    else AppTile(link.title, link.url, onOpen = { onOpenUrl(link.url) }, onDelete = { onDelete(link) })
                }
                repeat(4 - row.size) { Spacer(Modifier.width(66.dp)) }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AppTile(
    title: String,
    url: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier.width(66.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(onClick = onOpen, onLongClick = onDelete)
        ) {
            SiteIcon(url, size = 58.dp, radius = 16.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            title.trim().trimEnd(':').trim(),
            style = MaterialTheme.typography.labelSmall,
            color = Zc.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddTile(onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(66.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Zc.panelSoft)
                .border(1.dp, Zc.cardBorder, RoundedCornerShape(16.dp))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Zi.Add, null, tint = Zc.textDim, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.k029), style = MaterialTheme.typography.labelSmall, color = Zc.text)
    }
}

@Composable
private fun TopSiteTile(site: QuickLink, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(72.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Zc.cardBorder)
                .padding(3.dp)
                .clickable { onClick() }
        ) {
            SiteIcon(site.url, size = 62.dp, radius = 18.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            site.title,
            style = MaterialTheme.typography.labelSmall,
            color = Zc.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Past searches first, then Google's own suggestions. Tap one to run it. */
@Composable
private fun SuggestionList(
    mine: List<String>,
    google: List<String>,
    onPick: (String) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Zc.card)
            .border(1.dp, Zc.cardBorder, RoundedCornerShape(18.dp))
            .padding(vertical = 6.dp)
    ) {
        mine.forEach { text ->
            SuggestionRow(text, Zc.cyan, Zi.History, onPick)
        }
        if (mine.isNotEmpty() && google.isNotEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .height(1.dp)
                    .background(Zc.cardBorder)
            )
        }
        google.forEach { text ->
            SuggestionRow(text, Zc.textMuted, Zi.Search, onPick)
        }
    }
}

@Composable
private fun SuggestionRow(
    text: String,
    tint: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onPick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPick(text) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = Zc.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
