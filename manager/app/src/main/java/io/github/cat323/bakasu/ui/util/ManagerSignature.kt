package io.github.cat323.bakasu.ui.util

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import io.github.cat323.bakasu.BuildConfig
import java.security.MessageDigest

/**
 * Checks whether this APK is signed with the BakaSU release key that the kernel
 * trusts (kernel/Kbuild KSU_NEXT_MANAGER_HASH, copied into BuildConfig at build
 * time). A build signed with any other key installs fine but the kernel will
 * never hand it the manager role, so we tell the user why.
 */
object ManagerSignature {
    enum class Status { OFFICIAL, UNKNOWN, UNAVAILABLE }

    private fun signingCertificates(context: Context): Array<Signature>? = runCatching {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
    }.getOrNull()

    /** SHA-256 of the signing certificate, lowercase hex, as the kernel computes it. */
    fun currentSha256(context: Context): String? {
        val cert = signingCertificates(context)?.firstOrNull() ?: return null
        return MessageDigest.getInstance("SHA-256")
            .digest(cert.toByteArray())
            .joinToString("") { "%02x".format(it) }
    }

    /** Length in bytes of the signing certificate, as the kernel checks it (EXPECTED_MANAGER_SIZE). */
    fun currentCertSize(context: Context): Int? =
        signingCertificates(context)?.firstOrNull()?.toByteArray()?.size

    fun status(context: Context): Status {
        val expected = BuildConfig.EXPECTED_SIGNATURE_SHA256
        val current = currentSha256(context)
        return when {
            expected.isBlank() || current == null -> Status.UNAVAILABLE
            current.equals(expected, ignoreCase = true) -> Status.OFFICIAL
            else -> Status.UNKNOWN
        }
    }
}
