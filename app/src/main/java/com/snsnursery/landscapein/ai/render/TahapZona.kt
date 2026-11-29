package com.snsnursery.landscapein.ai.render

import android.graphics.Bitmap
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam

/**
 * F3-c painter (§5): urutan back-to-front + bagi tahap 2-3 spesies +
 * klausa oklusi + cahaya dikunci. Tahap-2 image-edit REUSE
 * [GantiRequest] Ganti-AI (tiap tahap = satu inpainting zona dengan
 * mask [MaskZona.overlapBawah], base = output tahap sebelumnya).
 */
object TahapZona {

    /** Maksimal spesies per tahap painter (§5: 2-3). */
    const val MAKS_PER_TAHAP = 3

    /**
     * Urut zona belakang-ke-depan: atas polygon terkecil (paling jauh)
     * dicat dulu. Masukan: pasangan (idZona, polygon).
     */
    fun urutBelakangKeDepan(
        zonas: List<Pair<String, List<TitikAreaTanam>>>
    ): List<String> =
        zonas.sortedBy { (_, polygon) ->
            polygon.minOfOrNull { it.yRatio } ?: Float.MAX_VALUE
        }.map { (id, _) -> id }

    /** Bagi daftar spesies menjadi tahap-tahap [maksPerTahap] butir. */
    fun bagiTahap(spesies: List<String>, maksPerTahap: Int = MAKS_PER_TAHAP): List<List<String>> =
        spesies.chunked(maksPerTahap.coerceAtLeast(1))

    /**
     * Klausa tahap painter: oklusi + bayangan kontak ke tahap
     * sebelumnya + cahaya dikunci ([MaskGanti.KUNCI_CAHAYA] bersama).
     */
    fun klausaTahap(namaB: String, tahap: Int, totalTahap: Int): String =
        "Stage $tahap of $totalTahap: paint \"$namaB\" with correct " +
            "occlusion over the previous stage; add contact shadow " +
            "(bayangan kontak) at stem/pot base and ambient occlusion " +
            "where foliage overlaps. Lighting locked: " +
            MaskGanti.KUNCI_CAHAYA + "."

    /**
     * Minta tahap-2: bungkus base + mask zona + referensi menjadi
     * [GantiRequest] (jalur inpainting Ganti-AI yang sudah teruji).
     */
    fun permintaanTahap2(
        gambarDasar: Bitmap,
        mask: Bitmap,
        referensi: Bitmap,
        namaA: String,
        namaB: String,
        tetangga: List<String> = emptyList()
    ): GantiRequest = GantiRequest(
        gambarDasar = gambarDasar,
        mask = mask,
        referensiB = referensi,
        namaA = namaA,
        namaB = namaB,
        tetangga = tetangga
    )
}
