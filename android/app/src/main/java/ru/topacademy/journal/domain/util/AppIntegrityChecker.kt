package ru.topacademy.journal.domain.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

object AppIntegrityChecker {
    // Populate with release keystore SHA-256 hex (uppercase, no colons) once signing is configured.
    private val EXPECTED_SIGNING_SHA256: Set<String> = emptySet()

    fun isSignatureValid(context: Context): Boolean {
        if (EXPECTED_SIGNING_SHA256.isEmpty()) return true
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = info.signingInfo ?: return false
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                ).signatures
            } ?: return false

            signatures.any { sig ->
                val hash = MessageDigest.getInstance("SHA-256")
                    .digest(sig.toByteArray())
                    .joinToString("") { "%02X".format(it) }
                hash in EXPECTED_SIGNING_SHA256
            }
        } catch (_: Exception) {
            false
        }
    }
}
