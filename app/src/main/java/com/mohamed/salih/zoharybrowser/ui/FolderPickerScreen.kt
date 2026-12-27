package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mohamed.salih.zoharybrowser.core.AdLog
import com.mohamed.salih.zoharybrowser.core.Downloader
import com.mohamed.salih.zoharybrowser.core.Store

/**
 * The app's own folder chooser.
 *
 * His phone has no system folder picker, so the save location has to be chosen here. Only
 * places the app can really write to are offered: subfolders of the public Download
 * collection, written through MediaStore. Nothing here can fail with a permission error,
 * because MediaStore creates the folder on the first file.
 */
@Composable
fun FolderPickerScreen(
    store: Store,
    onPickSystem: () -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var path by remember { mutableStateOf(store.downloadSubdir.trim().trim('/')) }
    var newFolder by remember { mutableStateOf(false) }

    // every folder under Download that the phone already knows about
    val known = remember(path) { Downloader.knownFolders(ctx) }
    val prefix = if (path.isBlank()) "" else path + "/"
    val children = known
        .filter { it.startsWith("Download/" + prefix) }
        .map { it.removePrefix("Download/" + prefix) }
        .filter { it.isNotBlank() }
        .map { it.substringBefore('/') }
        .distinct()
        .sorted()

    Column(Modifier.fillMaxSize().background(Zc.panel)) {
        TopBar(stringResource(R.string.k222), onBack = onBack)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(
                stringResource(R.string.k112) + Downloader.publicFolder(ctx),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.k204),
                style = MaterialTheme.typography.bodySmall,
                color = Zc.textDim
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (path.isNotBlank()) {
                    Text(
                        stringResource(R.string.k281),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { path = path.substringBeforeLast('/', "") }
                            .padding(8.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.k224),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Zc.purpleLight,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { newFolder = true }
                        .padding(8.dp)
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(children) { name ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Zc.card)
                            .clickable { path = if (path.isBlank()) name else path + "/" + name }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Zi.Folder, null, tint = Zc.purpleLight, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (children.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.k258),
                            style = MaterialTheme.typography.bodySmall,
                            color = Zc.textDim,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }
            OutlineButton(
                stringResource(R.string.k051),
                Modifier.fillMaxWidth(),
                height = 52.dp,
                icon = Zi.CheckCircle
            ) {
                store.downloadSubdir = path
                AdLog.add("dl", "folder chosen in app: " + Downloader.publicFolder(ctx))
                onBack()
            }
            Spacer(Modifier.height(8.dp))
            OutlineButton(stringResource(R.string.k109), Modifier.fillMaxWidth(), height = 48.dp) {
                store.downloadSubdir = ""
                AdLog.add("dl", "folder reset to " + Downloader.publicFolder(ctx))
                onBack()
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.k217),
                style = MaterialTheme.typography.bodySmall,
                color = Zc.textDim,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPickSystem() }
                    .padding(vertical = 10.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (newFolder) {
        TextInputDialog(
            title = stringResource(R.string.k223),
            label = stringResource(R.string.k053),
            initial = "",
            onDismiss = { newFolder = false },
            onConfirm = { name ->
                val clean = name.trim().trim('/').replace("/", "_")
                if (clean.isNotBlank()) path = if (path.isBlank()) clean else path + "/" + clean
                AdLog.add("dl", "new folder typed: \"" + clean + "\" -> " + Downloader.publicFolder(ctx))
                newFolder = false
            }
        )
    }
}
