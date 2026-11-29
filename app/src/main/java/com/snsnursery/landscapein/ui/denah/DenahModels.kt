package com.snsnursery.landscapein.ui.denah

import java.util.UUID

/**
 * R6 — Model denah 2D top-down dalam satuan meter.
 *
 * Sistem koordinat: origin di sudut kiri atas lahan, sumbu X ke kanan,
 * sumbu Y ke bawah (searah kanvas). Semua ukuran dalam meter agar satu
 * bahasa dengan kalkulasi R1, kanvas 2.5D ([MapperKoordinat.denahKeRasio]),
 * dan anchor AR ([MapperKoordinat.denahKeAr]).
 */
data class DenahPoint(
    val xMeter: Float = 0f,
    val yMeter: Float = 0f,
)

/**
 * Satu bed/polygon tanam: daftar sudut dalam meter + nama tampilan.
 * Minimal 3 titik agar luas terhitung (shoelace di [MapperKoordinat]).
 */
data class DenahBed(
    val id: String = UUID.randomUUID().toString(),
    val nama: String = "Bed 1",
    val polygon: List<DenahPoint> = emptyList(),
)

/** Satu segmen dinding dalam meter (untuk snap tepi bed). */
data class DenahDinding(
    val id: String = UUID.randomUUID().toString(),
    val dari: DenahPoint = DenahPoint(),
    val ke: DenahPoint = DenahPoint(),
)

/**
 * Satu lahan: ukuran + daftar bed + dinding + penanda tanam dari AR.
 * [penandaTanam] adalah titik hasil place AR (bukan polygon, hanya penanda).
 */
data class DenahSite(
    val lebarMeter: Float = 6f,
    val tinggiMeter: Float = 4f,
    val beds: List<DenahBed> = emptyList(),
    val dinding: List<DenahDinding> = emptyList(),
    val penandaTanam: List<DenahPoint> = emptyList(),
)

/** Site bawaan: lahan 6 x 4 m, dinding keliling, satu bed contoh. */
fun siteDenahBawaan(): DenahSite {
    val lebar = 6f
    val tinggi = 4f
    val dinding = listOf(
        DenahDinding(id = "dinding-utara", dari = DenahPoint(0f, 0f), ke = DenahPoint(lebar, 0f)),
        DenahDinding(id = "dinding-timur", dari = DenahPoint(lebar, 0f), ke = DenahPoint(lebar, tinggi)),
        DenahDinding(id = "dinding-selatan", dari = DenahPoint(lebar, tinggi), ke = DenahPoint(0f, tinggi)),
        DenahDinding(id = "dinding-barat", dari = DenahPoint(0f, tinggi), ke = DenahPoint(0f, 0f)),
    )
    val bed = DenahBed(
        nama = "Bed 1",
        polygon = listOf(
            DenahPoint(0.5f, 0.5f),
            DenahPoint(3.5f, 0.5f),
            DenahPoint(3.5f, 2.5f),
            DenahPoint(0.5f, 2.5f),
        ),
    )
    return DenahSite(
        lebarMeter = lebar,
        tinggiMeter = tinggi,
        beds = listOf(bed),
        dinding = dinding,
    )
}
