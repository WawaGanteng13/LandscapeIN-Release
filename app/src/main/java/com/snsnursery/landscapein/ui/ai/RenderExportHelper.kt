package com.snsnursery.landscapein.ui.ai

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * R4: simpan dan bagikan PNG hasil render.
 *
 * - Simpan: MediaStore Images (API 29+, scoped storage) dengan fallback
 *   berkas cache + FileProvider (jalur `render_cache` di filepaths.xml),
 *   pola yang sama dengan ekspor PDF proposal G3.
 * - Bagikan: Intent ACTION_SEND `image/png` + FLAG_GRANT_READ_URI_PERMISSION.
 * - Lampiran proposal hanya menyimpan URI string ke ViewModel/ProjectRepository
 *   sebagai seam untuk R5 (render di PDF proposal).
 * - Kirim WA memakai [com.snsnursery.landscapein.ui.consult.WhatsappHelper] yang sudah ada.
 *
 * Semua string di sini memakai tanda hubung biasa (-) dan tidak memakai
 * em-dash. Murni lokal: tanpa jaringan dan tanpa kunci.
 */
object RenderExportHelper {

    /** Direktori galeri untuk PNG render pada API 29+. */
    const val RELATIVE_PATH_GALERI = "Pictures/SNSLandscape"

    /** Ganti em-dash/en-dash dari label backend agar string UI tetap bersih. */
    fun sanitasiLabel(label: String): String =
        label.replace("—", "-").replace("–", "-")

    /**
     * Nama berkas aman: `render-<templateId>-<millis>.png`.
     * Id template disanitasi ke huruf, digit, dan strip saja.
     */
    fun buildRenderFileName(templateId: String, waktuMillis: Long = System.currentTimeMillis()): String {
        val aman = templateId.map { c ->
            if (c.isLetterOrDigit() || c == '-') c else '-'
        }.joinToString("").trim('-').ifBlank { "render" }
        return "render-$aman-$waktuMillis.png"
    }

    /** Kompres bitmap ke byte PNG (dipakai simpan + uji unit). */
    fun bitmapKePngBytes(bitmap: Bitmap): ByteArray {
        val keluar = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, keluar)
        return keluar.toByteArray()
    }

    /**
     * Muat foto lahan dari [uri] sebagai bitmap kecil (sisi maks 1024).
     * Null bila URI mock/tidak terbaca; pemanggil menampilkan placeholder.
     */
    fun muatBitmapLahan(context: Context, uri: Uri, sisiMaks: Int = 1024): Bitmap? {
        return runCatching {
            val resolver = context.contentResolver
            val batas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, batas) }
            val sisiTerbesar = maxOf(batas.outWidth, batas.outHeight)
            if (sisiTerbesar <= 0) return@runCatching null
            var sampel = 1
            while (sisiTerbesar / sampel > sisiMaks && sampel < 16) sampel *= 2
            val opsi = BitmapFactory.Options().apply { inSampleSize = sampel }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opsi) }
        }.getOrNull()
    }

    /**
     * Simpan [bitmap] sebagai PNG; kembalikan Uri `content://` atau null.
     * Coba MediaStore dulu (API 29+), jatuh ke cache + FileProvider bila gagal
     * (termasuk di lingkungan uji).
     */
    suspend fun saveRenderPng(
        context: Context,
        bitmap: Bitmap,
        templateId: String
    ): Uri? = withContext(Dispatchers.IO) {
        val namaBerkas = buildRenderFileName(templateId)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val viaGaleri = runCatching {
                val nilai = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, namaBerkas)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_PATH_GALERI)
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, nilai)
                    ?: return@runCatching null
                val tersimpan = runCatching {
                    resolver.openOutputStream(uri)?.use { keluar ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, keluar)) {
                            throw IllegalStateException("kompres PNG gagal")
                        }
                    } ?: throw IllegalStateException("output stream null")
                }
                if (tersimpan.isFailure) {
                    runCatching { resolver.delete(uri, null, null) }
                    return@runCatching null
                }
                nilai.clear()
                nilai.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, nilai, null, null)
                uri
            }.getOrNull()
            viaGaleri ?: simpanPngKeCache(context, bitmap, namaBerkas)
        } else {
            simpanPngKeCache(context, bitmap, namaBerkas)
        }
    }

    /**
     * Tulis PNG ke cache `renders/` lalu kembalikan Uri berbagi.
     * FileProvider dulu (`render_cache`), fallback `Uri.fromFile` agar
     * pemanggil uji tetap mendapat Uri walau provider belum terdaftar.
     */
    fun simpanPngKeCache(context: Context, bitmap: Bitmap, namaBerkas: String): Uri? {
        return runCatching {
            val direktori = File(context.cacheDir, "renders").apply { mkdirs() }
            val berkas = File(direktori, namaBerkas)
            FileOutputStream(berkas).use { keluar ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, keluar)) {
                    return@runCatching null
                }
            }
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", berkas)
            }.getOrNull() ?: Uri.fromFile(berkas)
        }.getOrNull()
    }

    /** Intent berbagi gambar `image/png` dengan izin baca URI. */
    fun buildShareRenderIntent(uri: Uri, teks: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, teks)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    /** Bagikan PNG render lewat chooser sistem. */
    fun shareRenderImage(context: Context, uri: Uri, teks: String) {
        try {
            val niat = buildShareRenderIntent(uri, teks)
            context.startActivity(Intent.createChooser(niat, "Bagikan hasil render"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Tidak ada aplikasi berbagi gambar.", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Pesan konsultasi render untuk WhatsApp (dipakai bersama
     * WhatsappHelper.openWhatsappConsult). Label backend dibersihkan dulu
     * agar tetap jujur (mock vs AI) dan tanpa em-dash.
     */
    fun buildRenderWhatsappMessage(
        namaTemplate: String,
        label: String,
        luasM2: Float,
        kisaranBiaya: String
    ): String {
        val labelBersih = sanitasiLabel(label)
        return "Halo Tim SNS Nursery Landscape,\n\nSaya suka pratinjau render gaya $namaTemplate ($labelBersih).\n" +
            "Luas lahan: $luasM2 m2\n" +
            "Kisaran biaya: $kisaranBiaya\n\nMohon info jadwal survei lahan dan penawaran resminya. Terima kasih!"
    }

    /** Lokasi pra-29 untuk dokumen (dipakai hanya bila MediaStore tak ada). */
    @Suppress("unused")
    fun direktoriDokumenLuar(context: Context): File =
        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
}
