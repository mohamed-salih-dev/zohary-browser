package com.mohamed.salih.zoharybrowser.ui

import com.mohamed.salih.zoharybrowser.R

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.mohamed.salih.zoharybrowser.core.DownloadTask
import com.mohamed.salih.zoharybrowser.core.Downloader
import com.mohamed.salih.zoharybrowser.core.formatBytes
import com.mohamed.salih.zoharybrowser.core.openDownloadsFolder
import java.io.File

@Composable
fun DownloadsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var filter by remember { mutableIntStateOf(0) }
    var selecting by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<Long>() }
    var notice by remember { mutableStateOf<String?>(null) }
    var pathNotice by remember { mutableStateOf<String?>(null) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    val all = Downloader.tasks.toList()
    val shown = when (filter) {
        1 -> all.filter { it.done }
        2 -> all.filter { it.running || it.paused || it.status == Downloader.QUEUED }
        else -> all
    }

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
                        selected.addAll(shown.map { it.id })
                    }
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(R.string.k161),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.red,
                    modifier = Modifier.clickable {
                        if (selected.isEmpty()) {
                            notice = ctx.getString(R.string.k255)
                        } else {
                            val n = selected.size
                            selected.toList().forEach { Downloader.cancel(ctx, it) }
                            selected.clear()
                            selecting = false
                            notice = ctx.getString(R.string.k045, n)
                        }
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
            TopBar(stringResource(R.string.k229), onBack = onBack) {
                Text(
                    stringResource(R.string.k137),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.purpleLight,
                    modifier = Modifier
                        .clickable {
                            selecting = true
                            selected.clear()
                        }
                        .padding(4.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Zc.panelSoft)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(stringResource(R.string.k104), stringResource(R.string.k264), stringResource(R.string.k202)).forEachIndexed { i, label ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (filter == i) Zc.purple else Color.Transparent)
                        .clickable { filter = i },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (filter == i) Color.White else Zc.textDim
                    )
                }
            }
        }

        if (shown.isEmpty()) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                EmptyState(stringResource(R.string.k205), Zi.Download)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(shown, key = { it.id }) { task ->
                    DownloadRow(
                        task = task,
                        ctx = ctx,
                        selecting = selecting,
                        selected = selected.contains(task.id),
                        onLongPress = {
                            selecting = true
                            if (!selected.contains(task.id)) selected.add(task.id)
                        },
                        onOpenFile = {
                            if (!openFile(ctx, task)) {
                                pathNotice = task.path
                                notice = ctx.getString(R.string.k252) + mimeFor(task) + ctx.getString(R.string.k007)
                            }
                        },
                        onClick = {
                            if (selecting) {
                                if (selected.contains(task.id)) selected.remove(task.id) else selected.add(task.id)
                            } else if (task.done) {
                                // a plain tap shows the file where it lives; opening the file
                                // itself is the small button on the row
                                if (!com.mohamed.salih.zoharybrowser.core.openContainingFolder(ctx, task)) {
                                    pathNotice = task.path
                                    notice = ctx.getString(R.string.k254)
                                }
                            }
                        }
                    )
                }
            }
        }

        notice?.let {
            Text(
                it,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Zc.textDim,
                textAlign = TextAlign.Center
            )
        }
        pathNotice?.let { p ->
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(
                    p,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.text
                )
            }
            Text(
                stringResource(R.string.k273),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(p))
                    }
                    .padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Zc.purpleLight,
                textAlign = TextAlign.Center
            )
        }

        TopBannerSlot("downloads-top")
        BannerSlot(slot = "downloads")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlineButton(stringResource(R.string.k193), Modifier.fillMaxWidth(), height = 52.dp, icon = Zi.Folder) {
                if (!openDownloadsFolder(ctx)) {
                    notice = ctx.getString(R.string.k215) +
                        com.mohamed.salih.zoharybrowser.core.Downloader.destinationLabel(ctx)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DownloadRow(
    task: DownloadTask,
    ctx: Context,
    selecting: Boolean,
    selected: Boolean,
    onLongPress: () -> Unit,
    onClick: () -> Unit,
    onOpenFile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Zc.purple.copy(alpha = 0.16f) else Zc.card)
            .border(
                1.dp,
                if (selected) Zc.purpleLight else Zc.cardBorder,
                RoundedCornerShape(18.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Zc.purpleDeep),
            contentAlignment = Alignment.Center
        ) {
            Icon(Zi.Download, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                task.fileName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    sizeLine(ctx, task),
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.textDim
                )
                Spacer(Modifier.weight(1f))
                Text(
                    statusLine(ctx, task),
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        task.done -> Zc.green
                        task.failed -> Zc.red
                        else -> Zc.textDim
                    }
                )
            }
            if (task.done) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.k059),
                        style = MaterialTheme.typography.bodySmall,
                        color = Zc.purpleLight,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenFile() }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    formatBytes(task.downloaded) + " · " + task.path +
                        if (task.method.isNotBlank()) " · " + task.method else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = Zc.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (task.failed && !task.error.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    task.error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = Zc.red
                )
            }
            if (!task.done && !task.failed) {
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Zc.cardBorder)
                ) {
                    if (task.total > 0) {
                        Box(
                            Modifier
                                .fillMaxWidth(task.percent / 100f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Zc.progressGradient)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        if (selecting) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) Zc.purple else Zc.panelSoft),
                contentAlignment = Alignment.Center
            ) {
                if (selected) Icon(Zi.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
            return@Row
        }
        when {
            task.done -> Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Zc.green)
                    .clickable {
                        if (!openFile(ctx, task)) {
                            // handled by the screen notice
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            task.running -> Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Zc.panelSoft)
                    .clickable { Downloader.pause(ctx, task.id) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.Pause, null, tint = Zc.text, modifier = Modifier.size(18.dp))
            }
            task.failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Zc.purple)
                        .clickable { Downloader.retry(ctx, task.id) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.k032), style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Zc.panelSoft)
                        .clickable { Downloader.cancel(ctx, task.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Zi.Close, null, tint = Zc.text, modifier = Modifier.size(18.dp))
                }
            }
            else -> Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Zc.panelSoft)
                    .clickable { Downloader.resume(ctx, task.id) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Zi.PlayArrow, null, tint = Zc.text, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun sizeLine(ctx: Context, task: DownloadTask): String = when {
    task.total > 0 -> "${formatBytes(task.downloaded)} / ${formatBytes(task.total)}"
    task.downloaded > 0 -> formatBytes(task.downloaded)
    else -> ctx.getString(R.string.k088)
}

private fun statusLine(ctx: Context, task: DownloadTask): String = when {
    task.done -> ctx.getString(R.string.k263)
    task.failed -> ctx.getString(R.string.k194)
    task.paused -> "متوقف — ${task.percent}%"
    task.total > 0 -> "${task.percent}% · ${Downloader.formatSpeed(task.speed)}"
    else -> Downloader.formatSpeed(task.speed)
}

/** Opens a finished file with whatever app owns its type. Returns false when nothing can. */
internal fun openFile(ctx: Context, task: DownloadTask): Boolean {
    val mime = mimeFor(task)
    // the file lives in the public Downloads collection or in the folder he picked: open its
    // own uri, never a private path
    val uri = task.uri.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: run {
        com.mohamed.salih.zoharybrowser.core.AdLog.add("dl", "open failed: no uri for " + task.fileName)
        return false
    }
    com.mohamed.salih.zoharybrowser.core.AdLog.add("dl", "open " + task.fileName + " uri=" + uri)

    if (mime == "application/vnd.android.package-archive") {
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { ctx.startActivity(install); true }.getOrElse { false }) return true
        // no installer activity: send him to the "install unknown apps" screen for Zohary
        val settings = runCatching {
            Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                .setData(Uri.parse("package:" + ctx.packageName))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull()
        if (settings != null && runCatching { ctx.startActivity(settings); true }.getOrElse { false }) return true
    }

    for (type in listOf(mime, "*/*")) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, type)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { ctx.startActivity(intent); true }.getOrElse { false }) return true
    }
    return false
}

/** The file's real type: what the server said, or from the extension when it said nothing. */
internal fun mimeFor(task: DownloadTask): String {
    if (task.mime.isNotBlank() && task.mime != "application/octet-stream") return task.mime
    return when (task.fileName.substringAfterLast('.', "").lowercase()) {
        "apk" -> "application/vnd.android.package-archive"
        "pdf" -> "application/pdf"
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "wav" -> "audio/wav"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "zip" -> "application/zip"
        "txt" -> "text/plain"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        else -> "*/*"
    }
}
