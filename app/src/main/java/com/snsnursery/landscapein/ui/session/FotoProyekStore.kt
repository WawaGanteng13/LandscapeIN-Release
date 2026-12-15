package com.snsnursery.landscapein.ui.session

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Folder proyek — foto tahan-restart DUAL-RESOLUTION.
 * Saat foto dipasang, SALIN ke filesDir (bukan content URI mentah):
 * working max 1280px JPEG85 + thumbnail 320px WebP75, path relatif
 * `projects/{projectId}/`. JANGAN blob di Room. Gagal salin = null
 * (pemanggil tampilkan pesan jujur, jangan crash).
 * Kuota 0: murni lokal, tanpa jaringan.
 */
object FotoProyekStore {

    const val SISI_WORKING_MAKS = 1280
    const val SISI_THUMB_MAKS = 320

    data class HasilSalin(
        val workingPath: String,
        val thumbPath: String
    )

    /** Sanitasi id proyek untuk nama direktori (huruf/digit/strip). */
    fun direktoriAman(projectId: String): String {
        val aman = projectId.map { c ->
            if (c.isLetterOrDigit() || c == '-') c else '-'
        }.joinToString("").trim('-').ifBlank { "demo" }
        return "projects/$aman"
    }

    /**
     * Salin foto [uri] menjadi working + thumbnail. Kembalikan path
     * relatif atau null bila gagal. Sinkron; pemanggil atur thread.
     */
    fun salin(
        context: Context,
        projectId: String,
        uri: Uri,
        namaDasar: String = "lahan"
    ): HasilSalin? {
        return runCatching {
            val dir = File(context.filesDir, direktoriAman(projectId)).apply { mkdirs() }
            val cap = System.currentTimeMillis()
            val dasar = namaDasar.map { c ->
                if (c.isLetterOrDigit() || c == '-') c else '-'
            }.joinToString("").trim('-').ifBlank { "lahan" }
            val bitmap = muatBatas(context, uri, SISI_WORKING_MAKS) ?: return null
            val working = File(dir, "$dasar-$cap.jpg")
            FileOutputStream(working).use { keluar ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, keluar)
            }
            val thumb = muatKecil(bitmap, SISI_THUMB_MAKS)
            val berkasThumb = File(dir, "$dasar-${cap}_thumb.webp")
            FileOutputStream(berkasThumb).use { keluar ->
                // WEBP_LOSSY butuh API 30+; di bawah itu pakai WEBP klasik.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    thumb.compress(Bitmap.CompressFormat.WEBP_LOSSY, 75, keluar)
                } else {
                    @Suppress("DEPRECATION")
                    thumb.compress(Bitmap.CompressFormat.WEBP, 75, keluar)
                }
            }
            if (thumb !== bitmap) runCatching { thumb.recycle() }
            runCatching { bitmap.recycle() }
            val rel = direktoriAman(projectId)
            HasilSalin("$rel/${working.name}", "$rel/${berkasThumb.name}")
        }.getOrNull()
    }

    /** Selesaikan path relatif menjadi File absolut; null bila di luar filesDir. */
    fun keFile(context: Context, pathRelatif: String?): File? {
        if (pathRelatif.isNullOrBlank()) return null
        if (pathRelatif.contains("..")) return null
        val f = File(context.filesDir, pathRelatif)
        return if (f.exists()) f else null
    }

    /** Muat bitmap dengan sisi panjang dibatasi (hemat memori). */
    fun muatBatas(context: Context, uri: Uri, sisiMaks: Int): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, batas) }
            val w = batas.outWidth
            val h = batas.outHeight
            if (w <= 0 || h <= 0) return null
            var skala = 1
            val sisi = maxOf(w, h)
            while (sisi / (skala * 2) >= sisiMaks) skala *= 2
            val opsi = BitmapFactory.Options().apply { inSampleSize = skala }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opsi) }
        }.getOrNull()
    }

    /** Kecilkan bitmap agar sisi panjang = sisiMaks (tanpa upscale). */
    fun muatKecil(bitmap: Bitmap, sisiMaks: Int): Bitmap {
        val sisi = maxOf(bitmap.width, bitmap.height)
        if (sisi <= sisiMaks) return bitmap
        val faktor = sisiMaks.toFloat() / sisi
        val w = (bitmap.width * faktor).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * faktor).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
