package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.ui.ai.PenempatanBbox
import kotlin.math.roundToInt

/**
 * Ganti-AI (§3 blueprint): mask biner dari geometri elemen kanvas +
 * prompt locking. Murni JVM (setPixel deterministik), teruji.
 *
 * Kotak elemen = invers F1: fraksi-lebar dari skala lawan acuan
 * kategori [PenempatanBbox], berpusat di rasio elemen. Dilasi §3:
 * ~5% lebar objek, dijepit 15-30px. Feather 6-10px dikerjakan saat
 * komposit oleh [KompositRevisi.gabung], bukan di mask ini.
 */
object MaskGanti {

    /** Kalimat cahaya PERSIS SAMA untuk semua tahap (§5 blueprint). */
    const val KUNCI_CAHAYA =
        "pencahayaan siang hari berawan lembut dari arah atas, " +
            "bayangan halus, white balance netral"

    /** Batas bawah/atas dilasi mask piksel (§3: 15-30). */
    const val DILASI_MIN_PX = 15
    const val DILASI_MAKS_PX = 30

    /** Kotak piksel [kiri], [atas], [kanan], [bawah] dalam gambar. */
    data class Kotak(
        val kiri: Float,
        val atas: Float,
        val kanan: Float,
        val bawah: Float
    )

    /**
     * Kotak elemen pada gambar [w]x[h]: pusat di rasio kanvas, sisi =
     * fraksi F1 (skala lawan acuan kategori), dijepit ke gambar.
     */
    fun kotakDariElemen(
        xRatio: Float,
        yRatio: Float,
        scale: Float,
        kategori: PlantCategory,
        w: Int,
        h: Int
    ): Kotak {
        val fraksi = scale *
            PenempatanBbox.ukuranDasarDp(kategori) /
            PenempatanBbox.LEBAR_KANVAS_ACUAN_DP
        val setengah = (fraksi * w / 2f).coerceAtLeast(1f)
        val cx = (xRatio * w).coerceIn(0f, w.toFloat())
        val cy = (yRatio * h).coerceIn(0f, h.toFloat())
        return Kotak(
            kiri = (cx - setengah).coerceAtLeast(0f),
            atas = (cy - setengah).coerceAtLeast(0f),
            kanan = (cx + setengah).coerceAtMost(w.toFloat()),
            bawah = (cy + setengah).coerceAtMost(h.toFloat())
        )
    }

    /** Dilasi = 5% lebar objek, dijepit 15-30px. */
    fun dilasiUntukLebar(lebarPx: Float): Int =
        (lebarPx * 0.05f).roundToInt().coerceIn(DILASI_MIN_PX, DILASI_MAKS_PX)

    /**
     * Raster mask biner [w]x[h]: putih di [kotak] + [dilasiPx],
     * hitam di luar. Dijepit ke tepi gambar.
     */
    fun rasterMask(w: Int, h: Int, kotak: Kotak, dilasiPx: Int): Bitmap {
        val keluar = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val kiri = (kotak.kiri - dilasiPx).coerceAtLeast(0f).toInt()
        val atas = (kotak.atas - dilasiPx).coerceAtLeast(0f).toInt()
        val kanan = (kotak.kanan + dilasiPx).coerceAtMost(w.toFloat()).toInt()
        val bawah = (kotak.bawah + dilasiPx).coerceAtMost(h.toFloat()).toInt()
        for (y in 0 until h) {
            for (x in 0 until w) {
                keluar.setPixel(
                    x, y,
                    if (x in kiri until kanan && y in atas until bawah) Color.WHITE
                    else Color.BLACK
                )
            }
        }
        return keluar
    }

    /**
     * Raster mask biner gabungan [w]x[h] untuk seleksi grup: putih di seluruh
     * kotak dalam [areaList] (masing-masing dengan dilasinya), hitam di luar.
     */
    fun rasterMaskGabungan(w: Int, h: Int, areaList: List<Pair<Kotak, Int>>): Bitmap {
        val keluar = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val batas = areaList.map { (kotak, dilasiPx) ->
            val kiri = (kotak.kiri - dilasiPx).coerceAtLeast(0f).toInt()
            val atas = (kotak.atas - dilasiPx).coerceAtLeast(0f).toInt()
            val kanan = (kotak.kanan + dilasiPx).coerceAtMost(w.toFloat()).toInt()
            val bawah = (kotak.bawah + dilasiPx).coerceAtMost(h.toFloat()).toInt()
            intArrayOf(kiri, atas, kanan, bawah)
        }
        for (y in 0 until h) {
            for (x in 0 until w) {
                var putih = false
                for (b in batas) {
                    if (x in b[0] until b[2] && y in b[1] until b[3]) {
                        putih = true
                        break
                    }
                }
                keluar.setPixel(x, y, if (putih) Color.WHITE else Color.BLACK)
            }
        }
        return keluar
    }

    /**
     * Prompt locking ganti: nama B exact-string, tetangga + dinding
     * sebagai jangkar mati (anti-bleed), cahaya dikunci, delta-only.
     */
    fun rakitPromptGanti(namaA: String, namaB: String, tetangga: List<String>): String {
        val jangkar = (tetangga + "dinding pagar").distinct().joinToString(", ")
        return "Inpaint ONLY the white region of IMAGE 2 (mask) on IMAGE 1 " +
            "(current approved render): replace \"$namaA\" with \"$namaB\" " +
            "following IMAGE 3 (catalog reference photo of \"$namaB\"). " +
            "Dead anchors that must stay pixel-identical: $jangkar. " +
            "Lighting locked: $KUNCI_CAHAYA. " +
            "Change ONLY the masked region; keep every other pixel identical."
    }

    /**
     * Varian prompt ganti dengan instruksi chat bebas pengguna agar warna,
     * bentuk, atau nuansa penggantian sesuai permintaan di chat.
     */
    fun rakitPromptGanti(
        namaA: String,
        namaB: String,
        tetangga: List<String>,
        catatanPrompt: String
    ): String {
        val dasar = rakitPromptGanti(namaA, namaB, tetangga)
        val catatan = catatanPrompt.trim().take(240)
        return if (catatan.isBlank()) dasar else "$dasar User chat instruction: $catatan."
    }
}
