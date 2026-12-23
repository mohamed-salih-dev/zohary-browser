package com.mohamed.salih.zoharybrowser

import android.app.Application
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Writes the last uncaught exception to the app's own storage before the process dies,
 * so a crash can be reported from the phone without a cable or logcat.
 */
class ZoharyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        com.mohamed.salih.zoharybrowser.core.AdLog.install(this)
        runCatching {
            val info = packageManager.getPackageInfo(packageName, 0)
            @Suppress("DEPRECATION")
            val code = info.versionCode
            com.mohamed.salih.zoharybrowser.core.AdLog.add(
                "app",
                "versionName=" + info.versionName + " versionCode=" + code +
                    " release=" + com.mohamed.salih.zoharybrowser.BuildConfig.RELEASE_NUMBER
            )
        }
        // the download list is on disk, so it survives leaving the app
        runCatching { com.mohamed.salih.zoharybrowser.core.Downloader.restore(this) }
            .onFailure { com.mohamed.salih.zoharybrowser.core.AdLog.add("dl", "restore threw " + it.message) }
        // Unity Ads is the only ad network in the app; a failure here never blocks the app
        runCatching { com.mohamed.salih.zoharybrowser.core.UnityAdsBridge.init(this) }
            .onFailure { com.mohamed.salih.zoharybrowser.core.AdLog.add("unity", "init threw " + it.message) }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { writeCrash(error) }
            previous?.uncaughtException(thread, error)
        }
        // mark the launch so a crash before the UI shows is still attributable
        runCatching {
            File(crashDir(), "last-launch.txt").writeText(
                "launch=${System.currentTimeMillis()}\napi=${Build.VERSION.SDK_INT}\n" +
                    "device=${Build.MANUFACTURER} ${Build.MODEL}\n"
            )
        }
    }

    private fun crashDir(): File = File(filesDir, "crash").apply { mkdirs() }

    private fun writeCrash(error: Throwable) {
        val version = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrElse { "?" }
        val body = buildString {
            appendLine("time=${System.currentTimeMillis()}")
            appendLine("app=$packageName version=$version")
            appendLine("android=${Build.VERSION.SDK_INT} device=${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("thread=${Thread.currentThread().name}")
            appendLine("last=${Trace.last}")
            appendLine()
            appendLine(Log.getStackTraceString(error))
            error.cause?.let {
                appendLine()
                appendLine("caused by:")
                appendLine(Log.getStackTraceString(it))
            }
        }
        File(crashDir(), "last-crash.txt").writeText(body)
    }
}

fun readLastCrash(filesDir: File): String? {
    val f = File(File(filesDir, "crash"), "last-crash.txt")
    return if (f.exists()) runCatching { f.readText() }.getOrNull() else null
}

fun clearLastCrash(filesDir: File) {
    runCatching { File(File(filesDir, "crash"), "last-crash.txt").delete() }
}
