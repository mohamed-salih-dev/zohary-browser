package com.mohamed.salih.zoharybrowser.ui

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
    onPickFolder: () -> Unit,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    val ctx = LocalContext.current
    var engineDialog by remember { mutableStateOf(false) }
    var folderDialog by remember { mutableStateOf(false) }
    var folderError by remember { mutableStateOf<String?>(null) }
    var homeDialog by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
    var adBlock by remember { mutableStateOf(store.adBlock) }
    var dataSaver by remember { mutableStateOf(store.dataSaver) }
    var googleSignedIn by remember { mutableStateOf(com.mohamed.salih.zoharybrowser.core.GoogleSession.signedIn()) }
    LaunchedEffect(Unit) {
        val gs = com.mohamed.salih.zoharybrowser.core.GoogleSession
        gs.loadCached(ctx)
        googleSignedIn = gs.signedIn()
        if (googleSignedIn) gs.refreshEmail(ctx)
    }

    Column(Modifier.fillMaxSize().background(Zc.panel)) {
        TopBar("الإعدادات", onBack = onBack)
        TopBannerSlot("settings-top")
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            SettingGroup("البحث") {
                SettingRow(
                    title = "محرك البحث",
                    value = when (store.searchEngine) {
                        "bing" -> "Bing"
                        "duck" -> "DuckDuckGo"
                        else -> "Google"
                    }
                ) { engineDialog = true }
                SettingRow(title = "الصفحة الرئيسية", value = store.homeUrl) { homeDialog = true }
                SettingRow(
                    title = "مجلد التنزيلات",
                    value = com.mohamed.salih.zoharybrowser.core.Downloader.destinationLabel(ctx)
                ) { folderDialog = true }
            }
            Spacer(Modifier.height(16.dp))
            SettingGroup("العرض") {
                SettingSwitch("الوضع الليلي", dark) { onToggleDark(it) }
                SettingSwitch("توفير البيانات (من غير صور)", dataSaver) {
                    dataSaver = it
                    store.dataSaver = it
                    onDataSaver(it)
                }
                SettingSwitch("حظر الإعلانات والمتابعة", adBlock) {
                    adBlock = it
                    store.adBlock = it
                    onBlockToggle()
                }
            }
            Spacer(Modifier.height(16.dp))
            SettingGroup("حساب جوجل") {
                val gs = com.mohamed.salih.zoharybrowser.core.GoogleSession
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الحالة", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(
                        if (googleSignedIn) "مسجل" else "مش مسجل",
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
                        Text("الحساب", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(
                            when {
                                gs.multi -> "أكتر من حساب مسجل"
                                !gs.email.isNullOrBlank() -> gs.email ?: ""
                                else -> "بيتحقق…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.textDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(Modifier.padding(horizontal = 16.dp)) {
                    if (googleSignedIn) {
                        OutlineButton("تسجيل الخروج", Modifier.fillMaxWidth(), height = 46.dp) {
                            gs.signOut(ctx)
                            googleSignedIn = gs.signedIn()
                        }
                    } else {
                        OutlineButton("تسجيل الدخول", Modifier.fillMaxWidth(), height = 46.dp) {
                            onGoogleSignIn()
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(16.dp))
            SettingGroup("البيانات") {
                SettingRow(title = "مسح بيانات التصفح", value = "السجل والمفضلة") { clearDialog = true }
                SettingRow(title = "الإصدار", value = version)
            }
            Spacer(Modifier.height(18.dp))
            BannerSlot(slot = "settings")
            Spacer(Modifier.height(24.dp))
        }
    }

    if (engineDialog) {
        ChoiceDialog(
            title = "محرك البحث",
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
            title = { Text("مجلد التنزيلات") },
            text = {
                Column {
                    Text(
                        "التنزيلات بتتحفظ دلوقتي في: " +
                            com.mohamed.salih.zoharybrowser.core.Downloader.destinationLabel(ctx),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "لو اختارت مجلد، كل الملفات هتنزل فيه وتفضل موجودة بعد ما تقفل التطبيق أو تحذفه.",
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
                }) { Text("اختَر مجلد") }
            },
            dismissButton = {
                TextButton(onClick = {
                    store.downloadTreeUri = ""
                    com.mohamed.salih.zoharybrowser.core.AdLog.add(
                        "dl", "folder reset to public Downloads/Zohary Browser"
                    )
                    folderDialog = false
                }) { Text("المجلد الافتراضي") }
            }
        )
    }
    if (homeDialog) {
        TextInputDialog(
            title = "الصفحة الرئيسية",
            label = "العنوان",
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
            title = { Text("مسح البيانات") },
            text = { Text("سيتم حذف سجل التصفح والمفضلة والكوكيز. هل تريد المتابعة؟") },
            confirmButton = {
                TextButton(onClick = {
                    store.clearBrowsingData()
                    android.webkit.CookieManager.getInstance().removeAllCookies(null)
                    android.webkit.WebStorage.getInstance().deleteAllData()
                    clearDialog = false
                    onChanged()
                }) { Text("مسح", color = Zc.red) }
            },
            dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("إلغاء") } },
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
        TopBar("الحماية والخصوصية", onBack = onBack)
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
                            Text("مانع الإعلانات والمتابعة", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "بيتمنع الطلب قبل ما يوصل، يعني الإعلان مش بيتحمّل أصلاً.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Zc.textDim
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatBox("طلب اتمنع في الصفحة دي", blockedThisPage.toString(), Modifier.weight(1f))
                        Spacer(Modifier.width(10.dp))
                        StatBox("إجمالي الطلبات الممنوعة", blockedTotal.toString(), Modifier.weight(1f))
                    }
                    if (recentBlocked.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (showBlocked) "آخر الطلبات الممنوعة" else "اعرض آخر الطلبات الممنوعة",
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
                        Text("تشغيل الحظر", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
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
                    Text("مواقع مسموح لها", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "المواقع دي مش بيتمنع فيها أي حاجة، لو المانع كسر موقع محتاجه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim
                    )
                    Spacer(Modifier.height(10.dp))
                    if (allowed.isEmpty()) {
                        Text("لا يوجد", style = MaterialTheme.typography.bodySmall, color = Zc.textMuted)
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
                    OutlineButton("اسمح للموقع المفتوح حالياً", Modifier.fillMaxWidth(), height = 46.dp) {
                        onAllowCurrentSite()
                        allowed = store.allowedHosts
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("التصفح الخفي", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "التبويبات اللي بتفتحها في الوضع الخفي مش بتتسجل في سجل التصفح ولا في المفضلة. " +
                            "الكوكيز مشتركة مع التبويبات العادية في الإصدار ده.",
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
                    "تحديد الكل",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.purpleLight,
                    modifier = Modifier.clickable {
                        selected.clear()
                        selected.addAll(bookmarks.map { it.url })
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    "حذف المحدد",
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
                    "إلغاء",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim,
                    modifier = Modifier.clickable {
                        selecting = false
                        selected.clear()
                    }
                )
            }
        } else {
            TopBar("المفضلة", onBack = onBack) {
                if (bookmarks.isNotEmpty()) {
                    Text(
                        "تحديد",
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
                        Icon(Zi.DeleteSweep, "حذف الكل", tint = Zc.textDim, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        // the ad slot sits above the list, so it is there in the empty state too
        TopBannerSlot("favorites-top")
        BannerSlot(slot = "favorites")

        if (bookmarks.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState("لا توجد صفحات محفوظة. أضف صفحة من قائمة المتصفح.", Zi.Star)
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
            title = { Text("حذف كل المفضلة") },
            text = { Text("هيتحذف " + bookmarks.size + " صفحة محفوظة. مش هينفع ترجعهم.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onDeleteAll()
                }) { Text("حذف الكل") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("إلغاء") } },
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
                    "تحديد الكل",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.purpleLight,
                    modifier = Modifier.clickable {
                        selected.clear()
                        selected.addAll(history.map { it.url })
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    "حذف المحدد",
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
                    "إلغاء",
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim,
                    modifier = Modifier.clickable {
                        selecting = false
                        selected.clear()
                    }
                )
            }
        } else {
            TopBar("سجل التصفح", onBack = onBack) {
                if (history.isNotEmpty()) {
                    Text(
                        "تحديد",
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clickable { selecting = true }
                            .padding(4.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Icon(
                        Zi.DeleteSweep,
                        "مسح الكل",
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
                EmptyState("سجل التصفح فارغ.", Zi.History)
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
                                if (saved) "محفوظ في المفضلة" else "أضف للمفضلة",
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
            title = { Text("مسح سجل التصفح") },
            text = { Text("هيتحذف السجل كله. المفضلة مش هتتأثر. تحب تكمل؟") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    confirmClear = false
                    selecting = false
                    selected.clear()
                    onClear()
                }) { Text("امسح", color = Zc.red) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmClear = false }) { Text("إلغاء") }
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
                    Icon(Zi.Delete, "حذف", tint = Zc.textMuted, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}
