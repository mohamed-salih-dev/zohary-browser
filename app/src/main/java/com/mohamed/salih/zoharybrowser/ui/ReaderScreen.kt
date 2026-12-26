package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width

/**
 * Reader mode: the page's own article text, with the navigation, ads and sidebars stripped,
 * in one column that he can make bigger or smaller. Nothing of the page's styling survives,
 * which is the point: it is the text.
 */
@Composable
fun ReaderScreen(
    title: String,
    text: String,
    onBack: () -> Unit,
    onReload: () -> Unit
) {
    var size by remember { mutableStateOf(18f) }
    val clipboard = LocalClipboardManager.current

    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Zc.panel)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(R.string.k199), onBack = onBack) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.k021),
                        style = MaterialTheme.typography.titleMedium,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { if (size > 14f) size -= 2f }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Text(
                        stringResource(R.string.k020),
                        style = MaterialTheme.typography.titleMedium,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { if (size < 30f) size += 2f }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            TopBannerSlot("reader-top")

            if (text.isBlank()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.padding(horizontal = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EmptyState(stringResource(R.string.k261), Zi.Bookmark)
                        Spacer(Modifier.height(12.dp))
                        OutlineButton(stringResource(R.string.k155), Modifier.fillMaxWidth(), height = 46.dp) { onReload() }
                    }
                }
            } else {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    if (title.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(title, style = MaterialTheme.typography.headlineSmall, color = Zc.text)
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        text,
                        fontSize = size.sp,
                        lineHeight = (size * 1.65f).sp,
                        color = Zc.text,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlineButton(stringResource(R.string.k274), Modifier.weight(1f), height = 46.dp) {
                            clipboard.setText(AnnotatedString(text))
                        }
                        OutlineButton(stringResource(R.string.k171), Modifier.weight(1f), height = 46.dp) { onBack() }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            BannerSlot(slot = "reader")
        }
    }
}
