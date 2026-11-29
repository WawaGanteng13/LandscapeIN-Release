package com.snsnursery.landscapein.ui.ai

import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantCategory

/**
 * F1-penempatan: box deteksi 0-1000 menjadi penempatan elemen kanvas.
 * Murni JVM, teruji. Asumsi terdokumentasi:
 * - Foto render segeometri foto lahan (backend wajib menjaga geometri)
 *   sehingga fraksi box langsung menjadi rasio kanvas.
 * - Lebar kanvas acuan 400dp (ponsel tipikal); salah +-10% antar
 *   perangkat diterima karena slider skala mengoreksi.
 */
object PenempatanBbox {

    /** Lebar kanvas acuan dp untuk menerjemahkan fraksi-lebar ke skala. */
    const val LEBAR_KANVAS_ACUAN_DP = 400f

    /** Rentang jepit skala = rentang slider panel transformasi. */
    const val SKALA_MIN = 0.4f
    const val SKALA_MAKS = 2.5f

    /** Ukuran dasar dp per kategori (cermin LandscapeCanvasView). */
    fun ukuranDasarDp(kategori: PlantCategory): Float = when (kategori) {
        PlantCategory.GROUND_COVER -> 130f
        PlantCategory.TREE_POHON -> 145f
        PlantCategory.PALM_BONSAI -> 135f
        PlantCategory.SHRUB_PERDU -> 95f
        PlantCategory.HARDSCAPE_LIGHTING -> 80f
    }

    /** Masukan satu item: kategori + box (null = tanpa deteksi). */
    data class Masukan(
        val kategori: PlantCategory,
        val bbox: IdentifikasiCocok.Bbox?
    )

    /** Hasil penempatan sejajar masukan; null bila tanpa bbox. */
    data class Penempatan(
        val xRatio: Float,
        val yRatio: Float,
        val scale: Float,
        val zIndex: Int
    )

    /**
     * Tempatkan tiap box: jangkar = tengah box (sprite berjangkar tengah);
     * skala = fraksi-lebar lawan acuan kategori, dijepit rentang slider;
     * z = peringkat yMax menaik (pelukis: yang bawah = depan).
     * Tanpa bbox kembalikan null agar pemanggil memakai slot lama.
     */
    fun tempatkan(masukan: List<Masukan>): List<Penempatan?> {
        val berindeks = masukan.mapIndexedNotNull { indeks, m ->
            m.bbox?.let { indeks to it }
        }
        val peringkat = berindeks.sortedBy { it.second.yMax }
            .mapIndexed { urutan, (indeks, _) -> indeks to urutan }
            .toMap()
        return masukan.mapIndexed { indeks, m ->
            val box = m.bbox ?: return@mapIndexed null
            val fraksiLebar = (box.xMax - box.xMin) / 1000f
            val acuan = ukuranDasarDp(m.kategori) / LEBAR_KANVAS_ACUAN_DP
            Penempatan(
                xRatio = (box.xMin + box.xMax) / 2000f,
                yRatio = (box.yMin + box.yMax) / 2000f,
                scale = (fraksiLebar / acuan).coerceIn(SKALA_MIN, SKALA_MAKS),
                zIndex = peringkat[indeks] ?: 1
            )
        }
    }
}
