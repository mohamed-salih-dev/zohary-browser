package com.mohamed.salih.zoharybrowser.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * The app refuses to run if it is not the build that was signed with our own key.
 *
 * The certificate digest is compared at runtime, not a string in a resource: a repackaged APK is
 * re-signed with someone else's key, so the digest changes and this returns false. It is stored in
 * pieces and assembled at run time so it is not one literal to search for, and R8 folds it into
 * the code rather than leaving it in a table.
 *
 * This does not make the app unmodifiable - nothing can - it makes a modified build not run.
 */
object Integrity {

    private val parts = arrayOf(
        "8a49bea4ecb2c4ba",
        "7d4927ed64f55de4",
        "3f814d20ac716f59",
        "7f0277c2510ecdc4"
    )

    private fun expected(): String = buildString {
        for (p in parts) append(p)
    }

    /** SHA-256 of the certificate this APK was signed with, lowercase hex. */
    fun actual(ctx: Context): String = runCatching {
        val pm = ctx.packageManager
        val certs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures
        }
        val bytes = certs?.firstOrNull()?.toByteArray() ?: return ""
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { b ->
            val v = b.toInt() and 0xFF
            if (v < 16) "0" + Integer.toHexString(v) else Integer.toHexString(v)
        }
    }.getOrDefault("")

    /** True for the build we signed. Debug builds are not checked: they carry a debug key. */
    fun ok(ctx: Context): Boolean {
        if (com.mohamed.salih.zoharybrowser.BuildConfig.DEBUG) return true
        val seen = actual(ctx)
        return seen.isNotEmpty() && seen == expected()
    }
}
