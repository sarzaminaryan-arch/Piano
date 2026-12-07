package com.mohamadrezalak.pianolaxpartem.core.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * اثر انگشت SHA-256 امضای دیجیتالی که همین نصب با آن امضا شده است.
 *
 * برای نمایش در «دربارهٔ برنامه» به کار می‌رود تا هر کسی بتواند بررسی کند نسخه‌ای که
 * نصب کرده واقعاً همین اپ است (امضای همهٔ نسخه‌ها ثابت است).
 */
fun signingCertificateSha256(context: Context): String = try {
    val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES,
        )
        info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        @Suppress("DEPRECATION")
        info.signatures?.firstOrNull()?.toByteArray()
    }

    if (certBytes == null) {
        "—"
    } else {
        MessageDigest.getInstance("SHA-256")
            .digest(certBytes)
            .joinToString(":") { byte -> "%02X".format(byte.toInt() and 0xFF) }
    }
} catch (e: Throwable) {
    "—"
}
