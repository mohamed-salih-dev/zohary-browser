package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * What the ads SDK actually said, kept small enough to show on a phone.
 * Written to logcat and to filesDir/ad_log.txt so a build can be diagnosed without a cable.
 */
object AdLog {
    private const val TAG = "ZoharyAds"
    private val lines = ArrayDeque<String>()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var last: String = "لسه مفيش محاولة تحميل إعلان"
        private set

    fun install(ctx: Context) {
        appContext = ctx.applicationContext
    }

    fun add(tag: String, message: String) {
        val line = tag + ": " + message
        last = line
        Log.i(TAG, line)
        synchronized(this) {
            lines.addLast(line)
            while (lines.size > 150) lines.removeFirst()
        }
        runCatching {
            val ctx = appContext ?: return@runCatching
            File(ctx.filesDir, "ad_log.txt").writeText(
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()) + "\n" + dump()
            )
        }
    }

    fun dump(): String = synchronized(this) { lines.joinToString("\n") }
}
