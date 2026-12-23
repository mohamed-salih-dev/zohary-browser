package com.mohamed.salih.zoharybrowser.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * In-app downloader: real pause/resume through HTTP Range requests, byte-accurate progress, and
 * a speed figure from a rolling window.
 *
 * Where a file lands matters more than how fast it arrives. Every download goes to a place he
 * can actually see afterwards: the SAF folder he picked, or the phone's public Downloads
 * collection through MediaStore. App-private storage is never used, because a file there is
 * invisible in the Files app and disappears with the app.
 */
data class DownloadTask(
    val id: Long,
    val url: String,
    val fileName: String,
    val mime: String,
    /** Where it landed, in words he can find in the Files app: "Download/Zohary Browser/x.pdf". */
    var path: String,
    /** The content:// uri the bytes are written to. Empty until the destination exists. */
    var uri: String
) {
    var total by mutableStateOf(-1L)
    var downloaded by mutableStateOf(0L)
    var status by mutableStateOf(Downloader.QUEUED)
    var speed by mutableStateOf(0L)
    var error by mutableStateOf<String?>(null)
    /** "MediaStore" or "SAF" or "File": which route the bytes took. */
    var method by mutableStateOf("")

    val done: Boolean get() = status == Downloader.DONE
    val failed: Boolean get() = status == Downloader.FAILED
    val running: Boolean get() = status == Downloader.RUNNING
    val paused: Boolean get() = status == Downloader.PAUSED
    val percent: Int
        get() = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else 0
}

/** One resolved destination: a content uri plus how it was obtained. */
private class Dest(val uri: Uri, val label: String, val method: String, val pending: Boolean)

object Downloader {
    const val QUEUED = 0
    const val RUNNING = 1
    const val PAUSED = 2
    const val DONE = 3
    const val FAILED = 4

    /** The public folder every download lands in unless he picks another one. */
    const val DEFAULT_SUBFOLDER = "Zohary Browser"
    /** "Download/<subfolder>", where the subfolder is whatever he picked in the app. */
    private fun relativeOf(ctx: Context): String {
        val sub = Store(ctx).downloadSubdir.trim().trim('/')
        return if (sub.isBlank()) Environment.DIRECTORY_DOWNLOADS + "/" + DEFAULT_SUBFOLDER
        else Environment.DIRECTORY_DOWNLOADS + "/" + sub
    }
    private const val STORE_FILE = "downloads.json"

    val tasks = mutableStateListOf<DownloadTask>()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val jobs = HashMap<Long, Job>()
    private var nextId = 1L
    private var lastNotify = 0L
    private var loaded = false

    /* ---------------------------------------------------------------- destination */

    /** A name that is not taken yet: "clip.mp4" becomes "clip (1).mp4". */
    private fun numbered(name: String, n: Int): String {
        val dot = name.lastIndexOf('.')
        return if (dot <= 0) "$name ($n)"
        else name.substring(0, dot) + " (" + n + ")" + name.substring(dot)
    }

    private fun takenInMediaStore(ctx: Context, name: String, relPath: String): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        val projection = arrayOf(MediaStore.Downloads._ID)
        val selection = MediaStore.Downloads.RELATIVE_PATH + "=? AND " + MediaStore.Downloads.DISPLAY_NAME + "=?"
        return runCatching {
            ctx.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI, projection, selection,
                arrayOf(relPath, name), null
            )?.use { it.count > 0 } ?: false
        }.getOrDefault(false)
    }

    private fun mediaStoreDest(ctx: Context, name: String, mime: String): Dest? {
        if (Build.VERSION.SDK_INT < 29) return null
        val rel = relativeOf(ctx) + "/"
        var candidate = name
        var i = 1
        while (takenInMediaStore(ctx, candidate, rel) && i < 500) candidate = numbered(name, i++)
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, candidate)
            put(MediaStore.Downloads.MIME_TYPE, mime.ifBlank { "application/octet-stream" })
            put(MediaStore.Downloads.RELATIVE_PATH, rel)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = runCatching {
            ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        }.getOrNull()
        if (uri == null) {
            AdLog.add("dl", "MediaStore insert returned null for " + candidate)
            return null
        }
        return Dest(uri, relativeOf(ctx) + "/" + candidate, "MediaStore", true)
    }

    private fun safDest(ctx: Context, tree: Uri, name: String, mime: String): Dest? {
        val root = runCatching { DocumentFile.fromTreeUri(ctx, tree) }.getOrNull()
        if (root == null || !root.canWrite()) {
            AdLog.add("dl", "SAF tree not writable: " + tree)
            return null
        }
        var candidate = name
        var i = 1
        while (root.findFile(candidate) != null && i < 500) candidate = numbered(name, i++)
        val doc = runCatching {
            root.createFile(mime.ifBlank { "application/octet-stream" }, candidate)
        }.getOrNull()
        if (doc == null) {
            AdLog.add("dl", "SAF createFile returned null in " + tree)
            return null
        }
        return Dest(doc.uri, root.name.orEmpty() + "/" + doc.name.orEmpty(), "SAF", false)
    }

    private fun legacyDest(ctx: Context, name: String, mime: String): Dest? {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            DEFAULT_SUBFOLDER
        )
        if (!dir.exists() && !dir.mkdirs()) {
            AdLog.add("dl", "cannot create " + dir.absolutePath)
            return null
        }
        var candidate = name
        var i = 1
        while (File(dir, candidate).exists() && i < 500) candidate = numbered(name, i++)
        val file = File(dir, candidate)
        return Dest(Uri.fromFile(file), file.absolutePath, "File", false)
    }

    /**
     * Resolve where this file goes, in order of preference: the folder he picked, then the
     * public Downloads collection, then (Android 9 and older only) a plain file.
     */
    private fun resolveDest(ctx: Context, name: String, mime: String): Dest? {
        val tree = Store(ctx).downloadTreeUri
        if (tree.isNotBlank()) {
            val dest = safDest(ctx, Uri.parse(tree), name, mime)
            if (dest != null) {
                AdLog.add("dl", "destination SAF " + dest.label)
                return dest
            }
            AdLog.add("dl", "picked folder failed, falling back to Downloads")
        }
        val media = mediaStoreDest(ctx, name, mime)
        if (media != null) {
            AdLog.add("dl", "destination MediaStore " + media.label)
            return media
        }
        val legacy = legacyDest(ctx, name, mime)
        if (legacy != null) AdLog.add("dl", "destination File " + legacy.label)
        return legacy
    }

    private fun finalize(ctx: Context, dest: Dest) {
        if (!dest.pending || Build.VERSION.SDK_INT < 29) return
        runCatching {
            val values = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
            ctx.contentResolver.update(dest.uri, values, null, null)
        }
    }

    private fun dropDest(ctx: Context, uri: String) {
        if (uri.isBlank()) return
        runCatching {
            val u = Uri.parse(uri)
            if (u.scheme == "file") File(u.path.orEmpty()).delete()
            else ctx.contentResolver.delete(u, null, null)
        }
    }

    private fun sizeOf(ctx: Context, uri: String): Long {
        if (uri.isBlank()) return 0L
        return runCatching {
            val u = Uri.parse(uri)
            if (u.scheme == "file") File(u.path.orEmpty()).length()
            else ctx.contentResolver.openAssetFileDescriptor(u, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L)
    }

    private fun outputFor(ctx: Context, uri: String, append: Boolean): java.io.OutputStream? {
        val u = Uri.parse(uri)
        return runCatching {
            if (u.scheme == "file") {
                File(u.path.orEmpty()).let { f ->
                    f.parentFile?.mkdirs()
                    java.io.FileOutputStream(f, append)
                }
            } else {
                ctx.contentResolver.openOutputStream(u, if (append) "wa" else "w")
            }
        }.getOrNull()
    }

    /* ---------------------------------------------------------------- public api */

    fun start(ctx: Context, url: String, mime: String?, suggested: String?) {
        restore(ctx)
        val raw = suggested?.takeIf { it.isNotBlank() }
            ?: url.substringAfterLast('/').substringBefore('?').ifBlank { "file_${System.currentTimeMillis()}" }
        val safe = raw.replace(Regex("[^\\p{L}\\p{N}._-]"), "_").take(120)
        val type = (mime ?: "").ifBlank { "application/octet-stream" }
        AdLog.add("dl", "enqueue \"" + safe + "\" mime=" + type + " from " + url)
        val dest = resolveDest(ctx, safe, type)
        if (dest == null) {
            val task = DownloadTask(nextId++, url, safe, type, "", "")
            task.status = FAILED
            task.error = "مش قادر أجهز مكان الملف"
            tasks.add(0, task)
            AdLog.add("dl", "no destination, marked failed")
            save(ctx)
            return
        }
        val task = DownloadTask(nextId++, url, safe, type, dest.label, dest.uri.toString())
        task.method = dest.method
        tasks.add(0, task)
        save(ctx)
        startService(ctx)
        launch(ctx, task)
    }

    fun pause(ctx: Context, id: Long) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        jobs.remove(id)?.cancel()
        task.status = PAUSED
        task.speed = 0
        AdLog.add("dl", "paused " + task.fileName + " at " + task.downloaded + " B")
        notifyProgress(ctx, force = true)
        save(ctx)
    }

    fun resume(ctx: Context, id: Long) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        if (task.done) return
        AdLog.add("dl", "resume " + task.fileName + " from " + task.downloaded + " B")
        startService(ctx)
        launch(ctx, task)
    }

    fun retry(ctx: Context, id: Long) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        task.error = null
        task.status = QUEUED
        startService(ctx)
        launch(ctx, task)
    }

    fun cancel(ctx: Context, id: Long) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        jobs.remove(id)?.cancel()
        dropDest(ctx, task.uri)
        tasks.remove(task)
        AdLog.add("dl", "deleted " + task.fileName + " (" + task.uri + ")")
        notifyProgress(ctx, force = true)
        save(ctx)
    }

    fun clearFinished() {
        tasks.removeAll { it.done || it.failed }
    }

    private fun launch(ctx: Context, task: DownloadTask) {
        jobs[task.id]?.cancel()
        jobs[task.id] = scope.launch {
            var conn: HttpURLConnection? = null
            try {
                task.status = RUNNING
                task.error = null
                var existing = sizeOf(ctx, task.uri)
                conn = (URL(task.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept-Encoding", "identity")
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Zohary")
                    if (existing > 0) setRequestProperty("Range", "bytes=$existing-")
                }
                conn.connect()
                val code = conn.responseCode
                AdLog.add("dl", "response " + code + " for " + task.fileName)
                if (code !in 200..299) {
                    task.status = FAILED
                    task.error = "السيرفر رفض الطلب (HTTP $code)"
                    task.speed = 0
                    AdLog.add("dl", "failed HTTP " + code + " " + task.fileName)
                    notifyProgress(ctx, force = true)
                    save(ctx)
                    return@launch
                }
                val append = code == 206 && existing > 0
                if (!append) existing = 0
                val len = conn.contentLengthLong
                task.total = if (len > 0) len + existing else -1
                task.downloaded = existing

                val out = outputFor(ctx, task.uri, append)
                if (out == null) {
                    task.status = FAILED
                    task.error = "مش قادر أكتب في مكان الملف"
                    AdLog.add("dl", "openOutputStream failed for " + task.uri)
                    notifyProgress(ctx, force = true)
                    save(ctx)
                    return@launch
                }
                out.use { sink ->
                    conn.inputStream.use { input ->
                        val buf = ByteArray(64 * 1024)
                        var windowStart = System.currentTimeMillis()
                        var windowBytes = task.downloaded
                        while (isActive) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            sink.write(buf, 0, n)
                            task.downloaded += n
                            val now = System.currentTimeMillis()
                            if (now - windowStart >= 700) {
                                task.speed = ((task.downloaded - windowBytes) * 1000L) / (now - windowStart)
                                windowStart = now
                                windowBytes = task.downloaded
                                notifyProgress(ctx)
                            }
                        }
                        runCatching { sink.flush() }
                    }
                }
                task.speed = 0
                if (task.total > 0 && task.downloaded < task.total) {
                    task.status = PAUSED
                    AdLog.add("dl", "stopped short at " + task.downloaded + "/" + task.total)
                } else {
                    if (task.total <= 0) task.total = task.downloaded
                    task.status = DONE
                    finalize(ctx, Dest(Uri.parse(task.uri), task.path, task.method, task.method == "MediaStore"))
                    if (Uri.parse(task.uri).scheme == "file") {
                        runCatching {
                            MediaScannerConnection.scanFile(
                                ctx, arrayOf(Uri.parse(task.uri).path.orEmpty()), arrayOf(task.mime), null
                            )
                        }
                    }
                    AdLog.add(
                        "dl", "done " + task.fileName + " " + task.downloaded + " B via " +
                            task.method + " at " + task.path
                    )
                }
                notifyProgress(ctx, force = true)
                save(ctx)
            } catch (c: CancellationException) {
                if (task.status == RUNNING) task.status = PAUSED
                save(ctx)
                throw c
            } catch (t: Throwable) {
                task.status = FAILED
                task.error = classify(t)
                task.speed = 0
                AdLog.add("dl", "error " + (t.javaClass.simpleName) + ": " + (t.message ?: "") + " on " + task.fileName)
                notifyProgress(ctx, force = true)
                save(ctx)
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
    }

    /* ------------------------------------------------------------- persistence */

    /** The list survives leaving the app: it is read back from disk on the next start. */
    fun restore(ctx: Context) {
        if (loaded) return
        loaded = true
        val f = File(ctx.filesDir, STORE_FILE)
        if (!f.exists()) return
        runCatching {
            val arr = JSONArray(f.readText())
            val restored = ArrayList<DownloadTask>()
            var maxId = 0L
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = DownloadTask(
                    id = o.optLong("id"),
                    url = o.optString("url"),
                    fileName = o.optString("name"),
                    mime = o.optString("mime"),
                    path = o.optString("path"),
                    uri = o.optString("uri")
                )
                t.total = o.optLong("total", -1)
                t.downloaded = o.optLong("downloaded", 0)
                t.status = o.optInt("status", DONE)
                t.method = o.optString("method")
                t.error = o.optString("error").takeIf { it.isNotBlank() }
                // nothing is running after a restart: anything unfinished can be resumed
                if (t.status == RUNNING || t.status == QUEUED) t.status = PAUSED
                maxId = maxOf(maxId, t.id)
                restored.add(t)
            }
            if (restored.isNotEmpty()) {
                tasks.clear()
                tasks.addAll(restored)
                nextId = maxId + 1
                AdLog.add("dl", "restored " + restored.size + " downloads from disk")
            }
        }.onFailure { AdLog.add("dl", "restore failed: " + it.message) }
    }

    private fun save(ctx: Context) {
        runCatching {
            val arr = JSONArray()
            tasks.take(80).forEach { t ->
                arr.put(
                    JSONObject().apply {
                        put("id", t.id); put("url", t.url); put("name", t.fileName)
                        put("mime", t.mime); put("path", t.path); put("uri", t.uri)
                        put("total", t.total); put("downloaded", t.downloaded)
                        put("status", t.status); put("method", t.method)
                        put("error", t.error ?: "")
                    }
                )
            }
            File(ctx.filesDir, STORE_FILE).writeText(arr.toString())
        }
    }

    /** The public folder every MediaStore download lands in: "Download/<subfolder>". */
    fun publicFolder(ctx: Context): String = relativeOf(ctx)

    /** True once at least one file has actually landed in the public folder. */
    fun hasPublicFiles(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 29) {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                DEFAULT_SUBFOLDER
            )
            return (dir.listFiles()?.any { it.isFile } == true)
        }
        return runCatching {
            ctx.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads._ID),
                MediaStore.Downloads.RELATIVE_PATH + "=?",
                arrayOf(relativeOf(ctx) + "/"),
                null
            )?.use { it.count > 0 } ?: false
        }.getOrDefault(false)
    }

    /** Where a download would go right now, for the settings row and the log. */
    fun destinationLabel(ctx: Context): String {
        val tree = Store(ctx).downloadTreeUri
        if (tree.isNotBlank()) {
            val name = runCatching { DocumentFile.fromTreeUri(ctx, Uri.parse(tree))?.name }.getOrNull()
            return name ?: "مجلد مختار"
        }
        return relativeOf(ctx)
    }

    /** Every folder under Download that MediaStore knows about, as relative paths. */
    fun knownFolders(ctx: Context): List<String> {
        if (Build.VERSION.SDK_INT < 29) return emptyList()
        val out = LinkedHashSet<String>()
        runCatching {
            ctx.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Downloads.RELATIVE_PATH),
                null, null, null
            )?.use { c ->
                val i = c.getColumnIndex(MediaStore.Downloads.RELATIVE_PATH)
                while (c.moveToNext()) {
                    val p = c.getString(i)?.trimEnd('/') ?: continue
                    if (p.startsWith(Environment.DIRECTORY_DOWNLOADS)) out.add(p)
                }
            }
        }
        return out.sorted()
    }

    /* ------------------------------------------------------------ notification */

    private const val CHANNEL = "zohary_downloads"
    private const val NOTIF_ID = 41

    private fun startService(ctx: Context) {
        runCatching {
            val i = Intent(ctx, DownloadService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i) else ctx.startService(i)
        }
    }

    private fun notifyProgress(ctx: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastNotify < 900) return
        lastNotify = now
        runCatching {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (nm.getNotificationChannel(CHANNEL) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(CHANNEL, "التنزيلات", NotificationManager.IMPORTANCE_LOW)
                    )
                }
            }
            val active = tasks.filter { it.running || it.paused }
            if (active.isEmpty()) {
                nm.cancel(NOTIF_ID)
                return
            }
            val totalBytes = active.sumOf { it.downloaded }
            val totalSize = active.sumOf { if (it.total > 0) it.total else it.downloaded }
            val pct = if (totalSize > 0) ((totalBytes * 100) / totalSize).toInt() else 0
            val speed = active.sumOf { it.speed }
            val text = if (speed > 0) "${formatSpeed(speed)} · $pct%" else "$pct%"
            val open = Intent(ctx, com.mohamed.salih.zoharybrowser.MainActivity::class.java).apply {
                putExtra("open", "downloads")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val pending = android.app.PendingIntent.getActivity(
                ctx, 0, open,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
            val notif: Notification = NotificationCompat.Builder(ctx, CHANNEL)
                .setContentIntent(pending)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(if (active.size == 1) active[0].fileName else "${active.size} ملفات")
                .setContentText(text)
                .setOngoing(active.any { it.running })
                .setOnlyAlertOnce(true)
                .setProgress(100, pct, totalSize <= 0)
                .build()
            nm.notify(NOTIF_ID, notif)
        }
    }

    private fun classify(t: Throwable): String = when (t) {
        is java.net.UnknownHostException, is java.net.ConnectException, is java.net.SocketTimeoutException ->
            "مشكلة في الشبكة"
        is java.io.IOException -> {
            val m = (t.message ?: "").lowercase()
            when {
                m.contains("space") || m.contains("enospc") -> "مساحة التخزين مش كفاية"
                m.contains("permission") || m.contains("eacces") -> "التطبيق مش قادر يكتب الملف"
                else -> "انقطع الاتصال أثناء التحميل"
            }
        }
        else -> "خطأ غير متوقع"
    }

    fun formatSpeed(bytesPerSec: Long): String = when {
        bytesPerSec <= 0 -> "—"
        bytesPerSec >= 1024 * 1024 -> String.format("%.1f م.ب/ث", bytesPerSec / (1024.0 * 1024.0))
        else -> String.format("%.0f ك.ب/ث", bytesPerSec / 1024.0)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 100) "${mb.toInt()} MB" else String.format("%.1f MB", mb)
}
