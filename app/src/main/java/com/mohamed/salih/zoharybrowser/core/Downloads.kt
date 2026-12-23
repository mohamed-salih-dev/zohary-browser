package com.mohamed.salih.zoharybrowser.core

import android.app.DownloadManager
import android.content.Context
import android.database.Cursor
import android.net.Uri

data class DlItem(
    val id: Long,
    val title: String,
    val mime: String,
    val status: Int,
    val downloaded: Long,
    val total: Long,
    val localUri: String?
) {
    val done: Boolean get() = status == DownloadManager.STATUS_SUCCESSFUL
    val failed: Boolean get() = status == DownloadManager.STATUS_FAILED
    val active: Boolean get() = status == DownloadManager.STATUS_RUNNING || status == DownloadManager.STATUS_PENDING || status == DownloadManager.STATUS_PAUSED
    val percent: Int
        get() = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else 0
}

fun queryDownloads(ctx: Context, ids: List<Long>): List<DlItem> {
    if (ids.isEmpty()) return emptyList()
    val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val out = mutableListOf<DlItem>()
    val cursor: Cursor = dm.query(DownloadManager.Query().setFilterById(*ids.toLongArray())) ?: return emptyList()
    cursor.use { c ->
        val iId = c.getColumnIndex(DownloadManager.COLUMN_ID)
        val iTitle = c.getColumnIndex(DownloadManager.COLUMN_TITLE)
        val iMime = c.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE)
        val iStatus = c.getColumnIndex(DownloadManager.COLUMN_STATUS)
        val iDown = c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
        val iTotal = c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
        val iUri = c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
        while (c.moveToNext()) {
            out.add(
                DlItem(
                    id = c.getLong(iId),
                    title = c.getString(iTitle) ?: "ملف",
                    mime = c.getString(iMime) ?: "",
                    status = c.getInt(iStatus),
                    downloaded = c.getLong(iDown),
                    total = c.getLong(iTotal),
                    localUri = c.getString(iUri)
                )
            )
        }
    }
    return out.sortedByDescending { it.id }
}

fun cancelDownload(ctx: Context, id: Long) {
    val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    dm.remove(id)
}

fun openDownloaded(ctx: Context, item: DlItem) {
    val uri = item.localUri?.let { Uri.parse(it) } ?: return
    runCatching {
        ctx.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW)
                .setDataAndType(uri, item.mime.ifBlank { "*/*" })
                .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

/**
 * Opens the download folder in a real file manager. Archive tools accept any file type and then
 * fail on a directory, so they are excluded instead of being handed the folder.
 */
/**
 * Opens the folder downloads actually land in, not the shared Downloads root.
 *
 * Returns false when there is nothing there yet, so the caller can say so instead of dropping
 * him into an empty directory. The folder is the same one MediaStore writes to: the relative
 * path comes from Downloader, so the two can never disagree.
 */
fun openDownloadsFolder(ctx: Context): Boolean {
    val tree = Store(ctx).downloadTreeUri
    if (tree.isNotBlank()) {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(tree), "vnd.android.document/directory")
            addFlags(
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            )
        }
        if (runCatching { ctx.startActivity(intent); true }.getOrElse { false }) return true
        AdLog.add("dl", "picked folder could not be opened: " + tree)
    }

    if (!Downloader.hasPublicFiles(ctx)) {
        AdLog.add("dl", "folder open skipped: nothing in " + Downloader.publicFolder(ctx))
        return false
    }

    // the app's own folder inside the public Downloads collection
    val docId = "primary:" + Downloader.publicFolder(ctx)
    val uri = android.provider.DocumentsContract.buildDocumentUri(
        "com.android.externalstorage.documents", docId
    )
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "vnd.android.document/directory")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { ctx.startActivity(intent); true }.getOrElse { false }) {
        AdLog.add("dl", "opened folder " + docId)
        return true
    }
    AdLog.add("dl", "no file manager opened " + docId + ", falling back to Downloads")
    runCatching {
        ctx.startActivity(
            android.content.Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    return true
}

/**
 * Opens the folder that holds a downloaded file, so he can see it and pick it himself.
 * Tries the app's own folder first, then the Download root, then the system Downloads screen.
 * Returns false when nothing on the phone can show a folder at all.
 */
fun openContainingFolder(ctx: Context, task: com.mohamed.salih.zoharybrowser.core.DownloadTask): Boolean {
    val full = task.path
    val folder = if (full.contains('/')) full.substringBeforeLast('/') else Downloader.publicFolder(ctx)
    val docId = "primary:" + folder
    val folderUri = android.provider.DocumentsContract.buildDocumentUri(
        "com.android.externalstorage.documents", docId
    )
    val pm = ctx.packageManager

    fun tryOpen(intent: android.content.Intent, label: String): Boolean {
        val resolved = runCatching { pm.resolveActivity(intent, 0) }.getOrNull()
        val ok = runCatching { ctx.startActivity(intent); true }.getOrElse { false }
        AdLog.add(
            "dl", "folder intent " + label + " handler=" + (resolved?.activityInfo?.packageName ?: "none") +
                " launched=" + ok + " uri=" + intent.data
        )
        return ok
    }

    val folderIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
        setDataAndType(folderUri, "vnd.android.document/directory")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    if (tryOpen(folderIntent, "app folder")) return true

    val rootIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
        setDataAndType(
            android.provider.DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:" + android.os.Environment.DIRECTORY_DOWNLOADS
            ),
            "vnd.android.document/directory"
        )
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    if (tryOpen(rootIntent, "downloads root")) return true

    val sysIntent = android.content.Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (tryOpen(sysIntent, "system downloads")) return true

    AdLog.add("dl", "no folder handler on this device for " + folder)
    return false
}

fun formatMb(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 100) "${mb.toInt()} MB" else String.format("%.1f MB", mb)
}
