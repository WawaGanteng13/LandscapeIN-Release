package com.snsnursery.landscapein.ui.consult

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

/**
 * G5 — Konsultasi WhatsApp yang di-hardening:
 * - Nomor CS dari DataStore ([com.snsnursery.landscapein.data.prefs.UserPrefsRepository.csWhatsappNumber]),
 *   bukan hardcoded di dialog.
 * - Format kanonis `https://wa.me/<kode-tanpa-+>?text=<Uri.encode(pesan)>`.
 * - `try/catch ActivityNotFoundException` + cek `PackageManager`
 *   (`com.whatsapp` / `com.whatsapp.w4b`, lihat `<queries>` di manifest)
 *   + fallback chooser kirim teks biasa.
 */
object WhatsappHelper {

    const val PACKAGE_WHATSAPP = "com.whatsapp"
    const val PACKAGE_WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    /**
     * Kanonisasi nomor ke format wa.me: hanya digit, `0` depan → `62`,
     * `+` spasi strip tanda baca dibuang. Kosong bila tak ada digit.
     */
    fun normalizeWhatsappNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return if (digits.startsWith("0")) "62" + digits.drop(1) else digits
    }

    /** `https://wa.me/<digit>?text=<pesan ter-encode>`; digit kosong → tetap dibentuk apa adanya. */
    fun buildWaMeConsultUrl(csNumberRaw: String, message: String): Uri {
        val digits = normalizeWhatsappNumber(csNumberRaw)
        return Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
    }

    fun isWhatsappInstalled(packageManager: PackageManager): Boolean {
        if (packageManager.getLaunchIntentForPackage(PACKAGE_WHATSAPP) != null) return true
        return packageManager.getLaunchIntentForPackage(PACKAGE_WHATSAPP_BUSINESS) != null
    }

    /**
     * Buka konsultasi via wa.me; bila WhatsApp tak ada / intent gagal,
     * fallback ke chooser teks biasa. Kembalikan true bila wa.me terkirim.
     */
    fun openWhatsappConsult(context: Context, csNumberRaw: String, message: String): Boolean {
        val waUri = buildWaMeConsultUrl(csNumberRaw, message)
        val waIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val canTryDirect = runCatching { isWhatsappInstalled(context.packageManager) }.getOrDefault(false)
        if (canTryDirect) {
            try {
                context.startActivity(waIntent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Jatuh ke fallback chooser di bawah.
            }
        } else {
            // Tetap coba wa.me (browser/chooser bisa menanganinya), kecuali gagal total.
            try {
                context.startActivity(waIntent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Jatuh ke fallback chooser di bawah.
            }
        }
        return try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(shareIntent, "Kirim Permintaan Konsultasi").apply {
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            false
        } catch (_: Exception) {
            false
        }
    }

    /** Kembalikan nama paket WhatsApp yang terpasang, atau null bila tidak ada. */
    fun resolveWhatsappPackage(packageManager: PackageManager): String? {
        if (packageManager.getLaunchIntentForPackage(PACKAGE_WHATSAPP) != null) return PACKAGE_WHATSAPP
        if (packageManager.getLaunchIntentForPackage(PACKAGE_WHATSAPP_BUSINESS) != null) return PACKAGE_WHATSAPP_BUSINESS
        return null
    }

    /**
     * Kirim berkas PDF proposal (`content://`) bersama ringkasan teks langsung
     * ke WhatsApp (atau chooser aplikasi berbagi bila WhatsApp tidak terpasang).
     * Kembalikan true bila intent berhasil diluncurkan.
     */
    fun sharePdfToWhatsapp(
        context: Context,
        pdfUri: Uri,
        subject: String,
        message: String
    ): Boolean {
        val waPkg = runCatching { resolveWhatsappPackage(context.packageManager) }.getOrNull()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
            clipData = android.content.ClipData.newUri(context.contentResolver, subject, pdfUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (waPkg != null) {
                setPackage(waPkg)
            }
        }
        return try {
            if (waPkg != null) {
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Bagikan Proposal PDF ke WhatsApp").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
            true
        } catch (_: ActivityNotFoundException) {
            try {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, pdfUri)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, message)
                    clipData = android.content.ClipData.newUri(context.contentResolver, subject, pdfUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(fallback, "Bagikan Proposal PDF").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
                true
            } catch (_: Exception) {
                false
            }
        } catch (_: Exception) {
            false
        }
    }
}
