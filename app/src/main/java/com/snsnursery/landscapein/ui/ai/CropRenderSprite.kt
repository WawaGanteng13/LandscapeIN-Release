package com.snsnursery.landscapein.ui.ai

import android.graphics.Bitmap

/**
 * Fase A: crop render menjadi objek 2.5D.
 *
 * Segmentasi potong tanaman dari render yang disetujui menjadi sprite 2.5D:
 * kotak rasio tervalidasi dipotong dari bitmap render; bila gagal (kotak tak
 * valid, bitmap rusak, atau crop melempar), pemanggil memakai fallback visual
 * berlapis: foto kustom > URL katalog > foto real > ikon bawaan.
 *
 * Bagian validasi/piksel/fallback murni JVM dan teruji offline; [potongBitmap]
 * memakai android.graphics.Bitmap sehingga diuji lewat Robolectric.
 */
data class KotakRasio(
    val kiri: Float = 0f,
    val atas: Float = 0f,
    val kanan: Float = 1f,
    val bawah: Float = 1f,
)

data class RectPiksel(
    val kiri: Int,
    val atas: Int,
    val kanan: Int,
    val bawah: Int,
) {
    val lebar: Int get() = kanan - kiri
    val tinggi: Int get() = bawah - atas
}

/** Urutan fallback visual bila crop render gagal. */
enum class FallbackVisual {
    FOTO_KUSTOM,
    URL_KATALOG,
    FOTO_REAL,
    IKON_BAWAAN,
}

object CropRenderSprite {

    /** Sisi minimum kotak agar hasil crop masih bermakna (5% bingkai). */
    const val SISI_MIN_RASIO = 0.05f

    /**
     * Validasi kotak rasio: semua finite, dalam 0..1, kiri < kanan, atas <
     * bawah, dan tiap sisi minimal [SISI_MIN_RASIO].
     */
    fun validasiKotak(kotak: KotakRasio): Boolean {
        val l = kotak.kiri
        val t = kotak.atas
        val r = kotak.kanan
        val b = kotak.bawah
        if (!l.isFinite() || !t.isFinite() || !r.isFinite() || !b.isFinite()) return false
        if (l < 0f || t < 0f || r > 1f || b > 1f) return false
        if (l >= r || t >= b) return false
        if ((r - l) < SISI_MIN_RASIO || (b - t) < SISI_MIN_RASIO) return false
        return true
    }

    /**
     * Petakan kotak rasio ke piksel bitmap. Null bila kotak tak valid atau
     * ukuran bitmap tak positif. Hasil dijepit agar selalu di dalam bitmap
     * dengan lebar/tinggi minimal 1 px.
     */
    fun kePiksel(kotak: KotakRasio, lebarPx: Int, tinggiPx: Int): RectPiksel? {
        if (!validasiKotak(kotak)) return null
        if (lebarPx <= 0 || tinggiPx <= 0) return null
        val kiri = (kotak.kiri * lebarPx).toInt().coerceIn(0, lebarPx - 1)
        val atas = (kotak.atas * tinggiPx).toInt().coerceIn(0, tinggiPx - 1)
        val kanan = (kotak.kanan * lebarPx).toInt().coerceIn(kiri + 1, lebarPx)
        val bawah = (kotak.bawah * tinggiPx).toInt().coerceIn(atas + 1, tinggiPx)
        return RectPiksel(kiri, atas, kanan, bawah)
    }

    /**
     * Pilih fallback visual berlapis: foto kustom pengguna > URL katalog >
     * foto real bawaan > ikon bawaan.
     */
    fun pilihFallback(
        customPhotoUri: String?,
        imageUrl: String?,
        realPhotoResId: Int?,
        drawableResId: Int? = null,
    ): FallbackVisual = when {
        !customPhotoUri.isNullOrBlank() -> FallbackVisual.FOTO_KUSTOM
        !imageUrl.isNullOrBlank() -> FallbackVisual.URL_KATALOG
        realPhotoResId != null && realPhotoResId != 0 -> FallbackVisual.FOTO_REAL
        else -> FallbackVisual.IKON_BAWAAN
    }

    /**
     * Potong sprite dari bitmap render sesuai kotak rasio. Null bila kotak tak
     * valid, bitmap daur-ulang/berukuran nol, atau crop melempar (pemanggil
     * lalu memakai [pilihFallback]).
     */
    fun potongBitmap(sumber: Bitmap?, kotak: KotakRasio): Bitmap? {
        if (sumber == null) return null
        return runCatching {
            if (sumber.isRecycled || sumber.width <= 0 || sumber.height <= 0) return null
            val piksel = kePiksel(kotak, sumber.width, sumber.height) ?: return null
            Bitmap.createBitmap(sumber, piksel.kiri, piksel.atas, piksel.lebar, piksel.tinggi)
        }.getOrNull()
    }

    /** Konversi koordinat bbox 0..1000 ke [KotakRasio] 0..1. */
    fun kotakDariBbox(xMin: Int, yMin: Int, xMax: Int, yMax: Int): KotakRasio = KotakRasio(
        kiri = (xMin / 1000f).coerceIn(0f, 1f),
        atas = (yMin / 1000f).coerceIn(0f, 1f),
        kanan = (xMax / 1000f).coerceIn(0f, 1f),
        bawah = (yMax / 1000f).coerceIn(0f, 1f),
    )

    /**
     * Potong sprite dari bitmap render dengan tepi alfa halus (elliptical feather)
     * agar potongan foto menyatu alami saat digeser atau diubah ukuran di Kanvas 2.5D.
     */
    fun potongSpriteDenganTepiHalus(sumber: Bitmap?, kotak: KotakRasio): Bitmap? {
        val potongan = potongBitmap(sumber, kotak) ?: return null
        val w = potongan.width
        val h = potongan.height
        if (w < 8 || h < 8) return potongan
        return runCatching {
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(w * h)
            potongan.getPixels(pixels, 0, w, 0, 0, w, h)
            val rx = w / 2f
            val ry = h / 2f
            for (y in 0 until h) {
                val dy = (y + 0.5f - ry) / ry
                val dy2 = dy * dy
                val rowOffset = y * w
                for (x in 0 until w) {
                    val dx = (x + 0.5f - rx) / rx
                    val dist = kotlin.math.sqrt(dx * dx + dy2)
                    val factor = when {
                        dist <= 0.72f -> 1f
                        dist >= 1.0f -> 0f
                        else -> (1f - (dist - 0.72f) / 0.28f)
                    }
                    if (factor < 1f) {
                        val px = pixels[rowOffset + x]
                        val a = ((px ushr 24) * factor).toInt().coerceIn(0, 255)
                        pixels[rowOffset + x] = (a shl 24) or (px and 0x00FFFFFF)
                    }
                }
            }
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            out
        }.getOrElse { potongan }
    }
}
