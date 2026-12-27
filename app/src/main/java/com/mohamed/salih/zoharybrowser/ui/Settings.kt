package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.Bookmark
import com.mohamed.salih.zoharybrowser.core.HistoryEntry
import com.mohamed.salih.zoharybrowser.core.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.mohamed.salih.zoharybrowser.ui.DownloadFolderDialog

@Composable
fun SettingsScreen(
    store: Store,
    version: String,
    dark: Boolean,
    onToggleDark: (Boolean) -> Unit,
    onBlockToggle: () -> Unit,
    onDataSaver: (Boolean) -> Unit,
    onGoogleSignIn: () -> Unit,
    notice: String? = null,
    onNoticeShown: () -> Unit = {},
    onPickFolder: () -> Unit,
    onLanguageChange: () -> Unit,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val ctx = LocalContext.current
    var engineDialog by remember { mutableStateOf(false) }
    var folderDialog by remember { mutableStateOf(false) }
    var folderError by remember { mutableStateOf<String?>(null) }
    var langDialog by remember { mutableStateOf(false) }
    var homeDialog by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
    var adBlock by remember { mutableStateOf(store.adBlock) }
    var dataSaver by remember { mutableStateOf(store.dataSaver) }
    var googleSignedIn by remember { mutableStateOf(com.mohamed.salih.zoharybrowser.core.GoogleSession.signedIn()) }
    var signOutNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val gs = com.mohamed.salih.zoharybrowser.core.GoogleSession
        gs.loadCached(ctx)
        googleSignedIn = gs.signedIn()
        if (googleSignedIn) gs.refreshEmail(ctx)
    }

    Column(Modifier.fillMaxSize().background(Zc.panel)) {
        TopBar(stringResource(R.string.k069), onBack = onBack)
        TopBannerSlot("settings-top")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            SettingGroup(stringResource(R.string.k071)) {
                SettingRow(
                    title = stringResource(R.string.k226),
                    value = when (store.searchEngine) {
                        "bing" -> "Bing"
                        "duck" -> "DuckDuckGo"
                        else -> "Google"
                    }
                ) { engineDialog = true }
                SettingRow(
                    title = "اللغة",
                    value = when (store.appLanguage) {
                        "ar" -> "العربية"
                        "en" -> "English"
                        "fr" -> "Français"
                        else -> "لغة النظام"
                    }
                ) { langDialog = true }
                SettingRow(title = stringResource(R.string.k097), value = store.homeUrl) { homeDialog = true }
                SettingRow(
                    title = stringResource(R.string.k222),
                    value = com.mohamed.salih.zoharybrowser.core.Downloader.destinationLabel(ctx)
                ) { folderDialog = true }
            }
            Spacer(Modifier.height(16.dp))
            SettingGroup(stringResource(R.string.k100)) {
                SettingSwitch(stringResource(R.string.k120), dark) { onToggleDark(it) }
                SettingSwitch(stringResource(R.string.k153), dataSaver) {
                    dataSaver = it
                    store.dataSaver = it
                    onDataSaver(it)
                }
                SettingSwitch(stringResource(R.string.k165), adBlock) {
                    adBlock = it
                    store.adBlock = it
                    onBlockToggle()
                }
            }
            Spacer(Modifier.height(16.dp))
            SettingGroup(stringResource(R.string.k163)) {
                val gs = com.mohamed.salih.zoharybrowser.core.GoogleSession
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.k087), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(
                        if (googleSignedIn) stringResource(R.string.k233) else stringResource(R.string.k244),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (googleSignedIn) Zc.mint else Zc.textDim
                    )
                }
                if (googleSignedIn) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.k090), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                gs.multi -> stringResource(R.string.k025)
                                !gs.email.isNullOrBlank() -> gs.email ?: ""
                                else -> stringResource(R.string.k130)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (signOutNote != null) {
                    Text(
                        signOutNote ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.gold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                if (notice != null) {
                    LaunchedEffect(notice) {
                        kotlinx.coroutines.delay(6000)
                        onNoticeShown()
                    }
                    Text(
                        notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = Zc.gold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Column(Modifier.padding(horizontal = 16.dp)) {
                    if (googleSignedIn) {
                        OutlineButton(stringResource(R.string.k143), Modifier.fillMaxWidth(), height = 46.dp) {
                            val done = gs.signOut(ctx)
                            googleSignedIn = gs.signedIn()
                            signOutNote = if (done) ctx.getString(R.string.k341)
                            else ctx.getString(R.string.k342)
                        }
                    } else {
                        OutlineButton(stringResource(R.string.k144), Modifier.fillMaxWidth(), height = 46.dp) {
                            onGoogleSignIn()
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(16.dp))
            SettingGroup(stringResource(R.string.k073)) {
                SettingRow(title = stringResource(R.string.k239), value = stringResource(R.string.k095)) { clearDialog = true }
                SettingRow(title = stringResource(R.string.k064), value = version)
            }
            Spacer(Modifier.height(18.dp))
            BannerSlot(slot = "settings")
            Spacer(Modifier.height(24.dp))
        }
    }

    if (engineDialog) {
        ChoiceDialog(
            title = stringResource(R.string.k226),
            options = listOf("google" to "Google", "bing" to "Bing", "duck" to "DuckDuckGo"),
            selected = store.searchEngine,
            onPick = {
                store.searchEngine = it
                engineDialog = false
            },
            onDismiss = { engineDialog = false }
        )
    }
    if (folderDialog) {
        AlertDialog(
            onDismissRequest = { folderDialog = false },
            title = { Text(stringResource(R.string.k222)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.k084) +
                            com.mohamed.salih.zoharybrowser.core.Downloader.destinationLabel(ctx),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.k216),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim
                    )
                    folderError?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = Zc.red)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    folderDialog = false
                    // the Activity opens the system picker and handles the result itself: a
                    // plain startActivityForResult, so nothing here depends on the Compose
                    // activity-result registry or on this screen still being composed
                    onPickFolder()
                }) { Text(stringResource(R.string.k050)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    store.downloadTreeUri = ""
                    com.mohamed.salih.zoharybrowser.core.AdLog.add(
                        "dl", "folder reset to public Downloads/Zohary Browser"
                    )
                    folderDialog = false
                }) { Text(stringResource(R.string.k108)) }
            }
        )
    }
    if (langDialog) {
        ChoiceDialog(
            title = "لغة التطبيق",
            options = listOf(
                "" to "لغة النظام",
                "ar" to "العربية",
                "en" to "English",
                "fr" to "Français"
            ),
            selected = store.appLanguage,
            onPick = {
                store.appLanguage = it
                com.mohamed.salih.zoharybrowser.core.AdLog.add("i18n", "language set to " + it)
                langDialog = false
                onLanguageChange()
            },
            onDismiss = { langDialog = false }
        )
    }
    if (homeDialog) {
        TextInputDialog(
            title = stringResource(R.string.k097),
            label = stringResource(R.string.k101),
            initial = store.homeUrl,
            onDismiss = { homeDialog = false },
            onConfirm = {
                store.homeUrl = it.trim().ifBlank { "https://www.google.com" }
                homeDialog = false
            }
        )
    }
    if (clearDialog) {
        AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text(stringResource(R.string.k235)) },
            text = { Text(stringResource(R.string.k182)) },
            confirmButton = {
                TextButton(onClick = {
                    store.clearBrowsingData()
                    android.webkit.CookieManager.getInstance().removeAllCookies(null)
                    android.webkit.WebStorage.getInstance().deleteAllData()
                    clearDialog = false
                    onChanged()
                }) { Text(stringResource(R.string.k234), color = Zc.red) }
            },
            dismissButton = { TextButton(onClick = { clearDialog = false }) { Text(stringResource(R.string.k036)) } },
            containerColor = Zc.card
        )
    }
}

@Composable
private fun SettingGroup(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium,
            color = Zc.textMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Zc.card)
        ) { content() }
    }
}

@Composable
private fun SettingRow(title: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = Zc.textDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (onClick != null) {
            Spacer(Modifier.width(6.dp))
            Icon(Zi.ChevronRight, null, tint = Zc.textMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Zc.purple,
                uncheckedThumbColor = Color(0xFF8B90AD),
                uncheckedTrackColor = Zc.cardBorder
            )
        )
    }
}

@Composable
fun PrivacyScreen(
    store: Store,
    recentBlocked: List<String>,
    blockedTotal: Int,
    blockedThisPage: Int,
    onAllowCurrentSite: () -> Unit,
    onBlockToggle: () -> Unit,
    onBack: () -> Unit
) {
    var adBlock by remember { mutableStateOf(store.adBlock) }
    var allowed by remember { mutableStateOf(store.allowedHosts) }
    var showBlocked by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Zc.panel)) {
        TopBar(stringResource(R.string.k092), onBack = onBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Zi.Shield, Zc.mint, size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(stringResource(R.string.k218), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.k132),
                                style = MaterialTheme.typography.bodySmall,
                                color = Zc.textDim
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatBox(stringResource(R.string.k187), blockedThisPage.toString(), Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        StatBox(stringResource(R.string.k026), blockedTotal.toString(), Modifier.weight(1f))
                    }
                    if (recentBlocked.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (showBlocked) stringResource(R.string.k017) else stringResource(R.string.k056),
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.purpleLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showBlocked = !showBlocked }
                                .padding(vertical = 6.dp)
                        )
                        if (showBlocked) {
                            recentBlocked.forEach { host ->
                                Text(
                                    "• " + host,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Zc.textMuted,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.k145), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = adBlock,
                            onCheckedChange = {
                                adBlock = it
                                store.adBlock = it
                                onBlockToggle()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Zc.purple
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.k270), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.k114),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim
                    )
                    Spacer(Modifier.height(10.dp))
                    if (allowed.isEmpty()) {
                        Text(stringResource(R.string.k208), style = MaterialTheme.typography.bodySmall, color = Zc.textMuted)
                    } else {
                        allowed.forEach { host ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(host, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Icon(
                                    Zi.Close,
                                    null,
                                    tint = Zc.textMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            store.disallowHost(host)
                                            allowed = store.allowedHosts
                                        }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlineButton(stringResource(R.string.k054), Modifier.fillMaxWidth(), height = 46.dp) {
                        onAllowCurrentSite()
                        allowed = store.allowedHosts
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.k079), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.k075) +
                            stringResource(R.string.k106),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Zc.panelSoft)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = Zc.mint)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Zc.textMuted)
    }
}

@Composable
fun FavoritesScreen(
    bookmarks: List<Bookmark>,
    onOpen: (String) -> Unit,
    onDelete: (Bookmark) -> Unit,
    onDeleteAll: () -> Unit,
    onBack: () -> Unit
) {
    var selecting by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }

    Column(Modifier.fillMaxSize().background(Zc.panel)) {
        if (selecting) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Zc.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "المحدد: ${selected.size}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    stringResource(R.string.k138),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.purpleLight,
                    modifier = Modifier.clickable {
                        selected.clear()
                        selected.addAll(bookmarks.map { it.url })
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(R.string.k161),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.red,
                    modifier = Modifier.clickable {
                        bookmarks.filter { selected.contains(it.url) }.forEach { onDelete(it) }
                        selected.clear()
                        selecting = false
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(R.string.k036),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim,
                    modifier = Modifier.clickable {
                        selecting = false
                        selected.clear()
                    }
                )
            }
        } else {
            TopBar(stringResource(R.string.k111), onBack = onBack) {
                if (bookmarks.isNotEmpty()) {
                    Text(
                        stringResource(R.string.k137),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clickable { selecting = true }
                            .padding(4.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { confirmClear = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Zi.DeleteSweep, stringResource(R.string.k160), tint = Zc.textDim, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // the ad slot sits above the list, so it is there in the empty state too
        TopBannerSlot("favorites-top")
        BannerSlot(slot = "favorites")

        if (bookmarks.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(stringResource(R.string.k206), Zi.Star)
            }
        } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                items(bookmarks) { b ->
                    val isSelected = selected.contains(b.url)
                    ListRow(
                        title = b.title,
                        subtitle = b.url,
                        onClick = {
                            if (selecting) {
                                if (isSelected) selected.remove(b.url) else selected.add(b.url)
                            } else {
                                onOpen(b.url)
                            }
                        },
                        onDelete = if (selecting) null else ({ onDelete(b) }),
                        selected = isSelected,
                        onLongPress = {
                            selecting = true
                            if (!selected.contains(b.url)) selected.add(b.url)
                        }
                    )
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.k162)) },
            text = { Text(stringResource(R.string.k277) + bookmarks.size + stringResource(R.string.k003)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onDeleteAll()
                }) { Text(stringResource(R.string.k160)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.k036)) } },
            containerColor = Zc.card
        )
    }
}

@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    onOpen: (String) -> Unit,
    onClear: () -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onDeleteMany: (List<HistoryEntry>) -> Unit,
    onToggleFavorite: (HistoryEntry) -> Unit,
    onIsFavorite: (String) -> Boolean,
    onBack: () -> Unit
) {
    var selecting by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
    var confirmClear by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Zc.panel)) {
        if (selecting) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Zc.card)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "المحدد: ${selected.size}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    stringResource(R.string.k138),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.purpleLight,
                    modifier = Modifier.clickable {
                        selected.clear()
                        selected.addAll(history.map { it.url })
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(R.string.k161),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.red,
                    modifier = Modifier.clickable {
                        val gone = history.filter { selected.contains(it.url) }
                        onDeleteMany(gone)
                        selected.clear()
                        selecting = false
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(R.string.k036),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim,
                    modifier = Modifier.clickable {
                        selecting = false
                        selected.clear()
                    }
                )
            }
        } else {
            TopBar(stringResource(R.string.k175), onBack = onBack) {
                if (history.isNotEmpty()) {
                    Text(
                        stringResource(R.string.k137),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clickable { selecting = true }
                            .padding(4.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Zi.DeleteSweep,
                        stringResource(R.string.k237),
                        tint = Zc.textDim,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { confirmClear = true }
                    )
                }
            }
        }

        // the ad slot sits above the list, so it is there in the empty state too
        TopBannerSlot("history-top")
        BannerSlot(slot = "history")

        if (history.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(stringResource(R.string.k176), Zi.History)
            }
        } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                items(history) { h ->
                    val saved = onIsFavorite(h.url)
                    val isSelected = selected.contains(h.url)
                    ListRow(
                        title = h.title,
                        subtitle = h.url,
                        onClick = {
                            if (selecting) {
                                if (isSelected) selected.remove(h.url) else selected.add(h.url)
                            } else {
                                onOpen(h.url)
                            }
                        },
                        onDelete = if (selecting) null else ({ onDelete(h) }),
                        selected = isSelected,
                        onLongPress = {
                            selecting = true
                            if (!selected.contains(h.url)) selected.add(h.url)
                        },
                        trailing = {
                            Icon(
                                if (saved) Zi.Star else Zi.StarOutline,
                                if (saved) stringResource(R.string.k227) else stringResource(R.string.k024),
                                tint = if (saved) Zc.gold else Zc.textMuted,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable { onToggleFavorite(h) }
                            )
                        }
                    )
                }
            }
        }
    }

    if (confirmClear) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.k240)) },
            text = { Text(stringResource(R.string.k278)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmClear = false
                    selecting = false
                    selected.clear()
                    onClear()
                }) { Text(stringResource(R.string.k122), color = Zc.red) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.k036)) }
            }
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ListRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    selected: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Zc.purple.copy(alpha = 0.16f) else Zc.card)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress ?: {}
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SiteIcon(subtitle, size = 34.dp, radius = 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Zc.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(Zi.Check, null, tint = Zc.purpleLight, modifier = Modifier.size(20.dp))
        } else {
            if (trailing != null) trailing()
            // the delete control is its own tappable area, so it is never lost behind another
            // trailing action (that is why history rows had no way to delete)
            if (onDelete != null) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onDelete() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Zi.Delete, stringResource(R.string.k159), tint = Zc.textMuted, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}
