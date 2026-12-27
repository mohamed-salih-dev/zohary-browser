package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mohamed.salih.zoharybrowser.core.BrowserEngine
import com.mohamed.salih.zoharybrowser.core.TabState

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BrowserScreen(
    engine: BrowserEngine,
    tab: TabState,
    tabCount: Int,
    onOpenTabs: () -> Unit,
    onMenu: () -> Unit,
    onNewTab: () -> Unit,
    onCloseTab: (Int) -> Unit,
    onHome: () -> Unit
) {
    var address by remember(tab.id) { mutableStateOf(tab.url) }
    // while he is typing, or has just cleared the field, the page URL must not be pushed
    // back into it under his finger
    var addressEditing by remember(tab.id) { mutableStateOf(false) }
    var lastUrl by remember(tab.id) { mutableStateOf(tab.url) }
    var findOpen by remember(tab.id) { mutableStateOf(false) }
    var findQuery by remember(tab.id) { mutableStateOf("") }

    // opened from the menu or the bottom bar
    LaunchedEffect(com.mohamed.salih.zoharybrowser.core.FindSignal.pending) {
        if (com.mohamed.salih.zoharybrowser.core.FindSignal.pending > 0) findOpen = true
    }
    val focus = LocalFocusManager.current
    val sctx = androidx.compose.ui.platform.LocalContext.current

    fun submitAddress(text: String) {
        com.mohamed.salih.zoharybrowser.core.AdLog.add(
            "search", "address bar submit: \"" + text + "\""
        )
        focus.clearFocus()
        addressEditing = false
        engine.loadCurrent(text)
    }

    LaunchedEffect(tab.url) {
        if (tab.url != lastUrl) {
            // a real navigation: the field follows the page again
            lastUrl = tab.url
            addressEditing = false
            if (tab.url.isNotBlank()) address = tab.url
        } else if (!addressEditing && tab.url.isNotBlank() && tab.url != address) {
            address = tab.url
        }
    }

    Column(Modifier.fillMaxSize().background(Zc.bg)) {
        // tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Zc.panel)
                .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                    .background(Zc.cardTop)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Zc.cardTop),
                    contentAlignment = Alignment.Center
                ) {
                    ZoharyMark(size = 16.dp, ring = false, glow = false)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    tab.title.ifBlank { stringResource(R.string.k135) },
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    Zi.Close,
                    null,
                    tint = Zc.textDim,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onCloseTab(tab.id) }
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable { onNewTab() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Add, null, tint = Zc.text, modifier = Modifier.size(22.dp))
            }
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable { onMenu() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.MoreVert, null, tint = Zc.text, modifier = Modifier.size(20.dp))
            }
        }

        // address bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Zc.panel)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val blocked = engine.blockedFor(tab)
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable { onMenu() },
                contentAlignment = Alignment.Center
            ) {
                if (blocked > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Zc.cardBorder)
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Icon(Zi.Shield, null, tint = Zc.mint, modifier = Modifier.size(14.dp))
                        Text(blocked.toString(), style = MaterialTheme.typography.labelSmall, color = Zc.mint)
                    }
                } else {
                    Icon(Zi.Bookmark, null, tint = Zc.textDim, modifier = Modifier.size(20.dp))
                }
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Zc.panelSoft)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Zi.Lock, null, tint = Zc.textDim, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    BasicTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            addressEditing = true
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Zc.text,
                            fontSize = 13.sp,
                            textDirection = androidx.compose.ui.text.style.TextDirection.Ltr
                        ),
                        cursorBrush = SolidColor(Zc.purpleLight),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = { submitAddress(address) },
                            onSearch = { submitAddress(address) },
                            onDone = { submitAddress(address) },
                            onSend = { submitAddress(address) }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (address.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Zc.cardBorder)
                            .clickable {
                                address = ""
                                addressEditing = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Zi.Close, stringResource(R.string.k236), tint = Zc.text, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (tab.desktop) Zc.purple.copy(alpha = 0.22f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { engine.setDesktop(tab, !tab.desktop) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Zi.DesktopMode,
                    if (tab.desktop) stringResource(R.string.k172) else stringResource(R.string.k184),
                    tint = if (tab.desktop) Zc.purpleLight else Zc.text,
                    modifier = Modifier.size(21.dp)
                )
            }
            var pickTarget by remember { mutableStateOf(false) }
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable {
                    // the language he picks is the language it translates to, and it is remembered
                    pickTarget = true
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Language, null, tint = Zc.text, modifier = Modifier.size(20.dp))
            }
            if (pickTarget) {
                androidx.compose.material3.ModalBottomSheet(
                    onDismissRequest = { pickTarget = false },
                    containerColor = Zc.panel,
                    contentColor = Zc.text
                ) {
                    androidx.compose.foundation.layout.Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 26.dp)
                    ) {
                        Text(
                            stringResource(R.string.k335),
                            style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                            color = Zc.cyan
                        )
                        listOf("ar" to R.string.k038, "en" to R.string.k037).forEach { (code, label) ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        pickTarget = false
                                        engine.translatePage(tab, code)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(label),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                    color = if (engine.translateTarget == code) Zc.purpleLight else Zc.text,
                                    modifier = Modifier.weight(1f)
                                )
                                if (engine.translateTarget == code) {
                                    Text("\u2713", color = Zc.mint)
                                }
                            }
                        }
                    }
                }
            }
            // read aloud, next to translate and desktop mode, and still in the menu
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable {
                    engine.readArticleWithLang { t, x, lg ->
                        if (x.isBlank()) {
                            android.widget.Toast.makeText(
                                sctx,
                                sctx.getString(R.string.k292),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            com.mohamed.salih.zoharybrowser.core.PageSpeech.speak(sctx, t, x, lg) { msg ->
                                if (msg.isNotBlank()) {
                                    android.widget.Toast.makeText(
                                        sctx, msg, android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Zi.Volume,
                    stringResource(R.string.k291),
                    tint = if (com.mohamed.salih.zoharybrowser.core.PageSpeech.speaking) Zc.purpleLight else Zc.text,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).clickable { engine.reload() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Refresh, null, tint = Zc.text, modifier = Modifier.size(20.dp))
            }
        }

        if (findOpen) {
            FindBar(
                query = findQuery,
                onQuery = {
                    findQuery = it
                    engine.findAll(tab, it)
                },
                active = engine.findActive,
                total = engine.findTotal,
                onUp = { engine.findNext(tab, false) },
                onDown = { engine.findNext(tab, true) },
                onClose = {
                    findOpen = false
                    findQuery = ""
                    engine.clearFind(tab)
                }
            )
        }

        engine.translateNote?.let { note ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Zc.cardTop)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.textDim
                    )
                    engine.translateLog?.let { line ->
                        Text(
                            stringResource(R.string.k019) + line,
                            style = MaterialTheme.typography.labelSmall,
                            color = Zc.textMuted
                        )
                    }
                }
                if (engine.translated) {
                    Text(
                        stringResource(R.string.k031),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.purpleLight,
                        modifier = Modifier.clickable { engine.restorePage(tab) }
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    stringResource(R.string.k027),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim,
                    modifier = Modifier.clickable { engine.clearTranslateNote() }
                )
            }
        }

        if (tab.progress in 0.02f..0.99f) {
            LinearProgressIndicator(
                progress = { tab.progress },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = Zc.purpleLight,
                trackColor = Zc.panelSoft
            )
        }

        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { container ->
                val wv = engine.webViewFor(tab)
                if (wv.parent !== container) {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    container.removeAllViews()
                    container.addView(
                        wv,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            }
        )
        }

        BottomBar(
            canGoBack = tab.canGoBack,
            canGoForward = tab.canGoForward,
            tabCount = tabCount,
            onBack = { engine.goBack() },
            onForward = { engine.goForward() },
            onHome = onHome,
            onTabs = onOpenTabs,
            onMenu = onMenu
        )
    }
}

/** In-page search: counts matches, steps through them, works for Arabic and Latin text. */
@Composable
private fun FindBar(
    query: String,
    onQuery: (String) -> Unit,
    active: Int,
    total: Int,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Zc.panelSoft)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Zi.Search, null, tint = Zc.textDim, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = Zc.text, fontSize = 13.sp),
                cursorBrush = SolidColor(Zc.purpleLight),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Text(
            if (query.isBlank()) "" else "$active/$total",
            style = MaterialTheme.typography.bodySmall,
            color = Zc.textDim,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable { onUp() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Zi.ChevronRight, null, tint = Zc.text,
                modifier = Modifier.size(18.dp).rotate(-90f)
            )
        }
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable { onDown() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Zi.ChevronRight, null, tint = Zc.text,
                modifier = Modifier.size(18.dp).rotate(90f)
            )
        }
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Zi.Close, null, tint = Zc.textDim, modifier = Modifier.size(16.dp))
        }
    }
}
