package com.snsnursery.landscapein.ui.ai

import android.graphics.Bitmap
import android.media.FaceDetector

/**
 * Fase 2 slice A — Gerbang kualitas foto: tolak foto yang pasti gagal
 * (gelap total, datar tanpa detail, buram, ada orang) SEBELUM memakai
 * kuota render AI. Keputusan angka + flag adaOrang murni JVM agar bisa
 * diuji; pengukuran Bitmap dan deteksi wajah hidup di lapisan tipis
 * Android. Orang ditolak karena semua prompt render menuntut no people.
 */
object FotoCheck {

    /** Ambang batas, bisa dikalibrasi ulang dari data lapangan. */
    const val GELAP_MAKS = 25.0
    const val VARIANS_MIN = 100.0
    const val KETAJAMAN_MIN = 20.0

    /** Sisi terpanjang bitmap untuk deteksi wajah, hemat CPU. */
    const val WAJAH_SISI_MAKS = 320

    enum class Alasan {
        LAYAK,
        TERLALU_GELAP,
        TAK_BERVARIASI,
        BURAM,
        ADA_ORANG,
        DATA_TIDAK_VALID
    }

    data class Hasil(val layak: Boolean, val alasan: Alasan)

    /**
     * Pesan jujur per alasan untuk pengguna. Kosong bila layak
     * (tak ada yang perlu dikatakan).
     */
    fun pesan(hasil: Hasil): String = when (hasil.alasan) {
        Alasan.LAYAK -> ""
        Alasan.TERLALU_GELAP ->
            "Foto terlalu gelap. Cari cahaya lebih terang lalu ambil ulang."
        Alasan.TAK_BERVARIASI ->
            "Foto kurang detail. Dekatkan kamera ke area tanam lalu ambil ulang."
        Alasan.BURAM ->
            "Foto buram. Pegang HP stabil lalu ambil ulang."
        Alasan.ADA_ORANG ->
            "Ada orang di foto. Minta orang menjauh lalu ambil ulang foto lahan saja."
        Alasan.DATA_TIDAK_VALID ->
            "Foto tidak terbaca. Ambil ulang foto lahan."
    }

    /**
     * Kualitas buruk (gelap, datar, buram) dilaporkan lebih dulu karena
     * itu cacat foto yang pasti; orang dicek terakhir sebagai gerbang
     * privasi sebelum render.
     */
    fun nilai(
        meanLuminansi: Double,
        varians: Double,
        ketajaman: Double,
        adaOrang: Boolean = false
    ): Hasil {
        if (meanLuminansi < GELAP_MAKS) return Hasil(false, Alasan.TERLALU_GELAP)
        if (varians < VARIANS_MIN) return Hasil(false, Alasan.TAK_BERVARIASI)
        if (ketajaman < KETAJAMAN_MIN) return Hasil(false, Alasan.BURAM)
        if (adaOrang) return Hasil(false, Alasan.ADA_ORANG)
        return Hasil(true, Alasan.LAYAK)
    }

    /**
     * Statistik langsung dari piksel ARGB (murni JVM, bisa diuji).
     * Ketajaman = rerata Laplacian dinormalisasi ke 0..100.
     */
    fun nilaiDariPiksel(
        argb: IntArray,
        lebar: Int,
        tinggi: Int,
        adaOrang: Boolean = false
    ): Hasil {
        if (lebar < 3 || tinggi < 3 || argb.size != lebar * tinggi) {
            return Hasil(false, Alasan.DATA_TIDAK_VALID)
        }
        val lum = DoubleArray(argb.size)
        var jumlah = 0.0
        var jumlahKuadrat = 0.0
        for (i in argb.indices) {
            val p = argb[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val l = 0.299 * r + 0.587 * g + 0.114 * b
            lum[i] = l
            jumlah += l
            jumlahKuadrat += l * l
        }
        val n = argb.size.toDouble()
        val rerata = jumlah / n
        val varians = (jumlahKuadrat / n - rerata * rerata).coerceAtLeast(0.0)
        var lap = 0.0
        var hitung = 0
        for (y in 1 until tinggi - 1) {
            for (x in 1 until lebar - 1) {
                val c = lum[y * lebar + x]
                lap += kotlin.math.abs(
                    4 * c - lum[(y - 1) * lebar + x] - lum[(y + 1) * lebar + x] -
                        lum[y * lebar + x - 1] - lum[y * lebar + x + 1]
                )
                hitung++
            }
        }
        val ketajaman = if (hitung == 0) 0.0 else lap / hitung / 10.2
        return nilai(rerata, varians, ketajaman, adaOrang)
    }

    /**
     * Bungkus tipis Android: kecilkan ke maks 64px (hemat CPU) untuk
     * statistik, lalu deteksi wajah terpisah di bitmap 320px.
     * Fail-closed: orang selalu dilaporkan sebagai ADA_ORANG (tak pernah
     * diturunkan ke alasan kualitas yang bisa dioverride), dan deteksi
     * yang gagal dilaporkan sebagai DATA_TIDAK_VALID (ditolak, tanpa
     * override). Logika angka tetap di [nilaiDariPiksel] yang teruji.
     */
    fun ukurDariBitmap(bitmap: Bitmap, sisiMaks: Int = 64): Hasil {
        if (bitmap.width < 3 || bitmap.height < 3) return Hasil(false, Alasan.DATA_TIDAK_VALID)
        val skala = minOf(1f, sisiMaks.toFloat() / maxOf(bitmap.width, bitmap.height))
        val kecil = if (skala >= 1f) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(
                bitmap,
                maxOf(3, (bitmap.width * skala).toInt()),
                maxOf(3, (bitmap.height * skala).toInt()),
                true
            )
        }
        val piksel = IntArray(kecil.width * kecil.height)
        kecil.getPixels(piksel, 0, kecil.width, 0, 0, kecil.width, kecil.height)
        if (kecil !== bitmap) kecil.recycle()
        return when (adaWajah(bitmap)) {
            is HasilDeteksi.TakDiketahui -> Hasil(false, Alasan.DATA_TIDAK_VALID)
            is HasilDeteksi.Berorang -> Hasil(false, Alasan.ADA_ORANG)
            is HasilDeteksi.Bersih -> nilaiDariPiksel(piksel, kecil.width, kecil.height, adaOrang = false)
        }
    }

    /**
     * Hasil deteksi wajah fail-closed: tak ada varian "tidak ada orang"
     * untuk kasus gagal; galat berarti status orang tak diketahui.
     */
    sealed interface HasilDeteksi {
        /** Terverifikasi tanpa wajah/orang. */
        data object Bersih : HasilDeteksi

        /** Terverifikasi ada wajah/orang. */
        data object Berorang : HasilDeteksi

        /** Deteksi gagal (salinan gagal, API melempar, luring): tolak. */
        data class TakDiketahui(val penyebab: String = "") : HasilDeteksi
    }

    /**
     * Deteksi wajah on-device tanpa dependensi baru via
     * android.media.FaceDetector. Fail-closed: bila salin gagal atau API
     * melempar, kembalikan [HasilDeteksi.TakDiketahui] (ditolak sebagai
     * DATA_TIDAK_VALID) dan JANGAN pernah menganggap tidak ada orang.
     */
    fun adaWajah(bitmap: Bitmap): HasilDeteksi {
        return try {
            val skala = minOf(1f, WAJAH_SISI_MAKS.toFloat() / maxOf(bitmap.width, bitmap.height))
            val wajah = if (skala >= 1f) {
                bitmap.copy(Bitmap.Config.RGB_565, false)
            } else {
                val kecil = Bitmap.createScaledBitmap(
                    bitmap,
                    maxOf(8, (bitmap.width * skala).toInt()),
                    maxOf(8, (bitmap.height * skala).toInt()),
                    true
                )
                val salinan = kecil.copy(Bitmap.Config.RGB_565, false)
                kecil.recycle()
                salinan
            } ?: return HasilDeteksi.TakDiketahui("salinan")
            val temuan = try {
                val detektor = FaceDetector(wajah.width, wajah.height, 3)
                detektor.findFaces(wajah, arrayOfNulls(3))
            } finally {
                wajah.recycle()
            }
            if (temuan > 0) HasilDeteksi.Berorang else HasilDeteksi.Bersih
        } catch (_: Exception) {
            HasilDeteksi.TakDiketahui("galat")
        }
    }
}
