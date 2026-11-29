package com.snsnursery.landscapein.ui.quotation

import kotlin.math.max

/**
 * rab-default: struktur 8 komponen RAB + default tengah rentang per m2
 * + flag butuh-kalibrasi sampai validasi vendor Surabaya.
 *
 * Sumber: riset vault 2026-11-26 (internet research agent). BUKAN harga
 * final: angka default hanya tengah rentang untuk estimasi awal di chat
 * sebelum kanvas terisi; harga final tetap dari katalog resmi dan
 * quotation elemen terpasang. Bahasa Indonesia, tanpa em-dash.
 *
 * Murni Kotlin agar bisa diuji di JVM tanpa Android.
 */
data class KomponenRab(
    val id: String,
    val label: String,
    /** true = termasuk tarif default per m2; false = di luar (fee desain, maintenance). */
    val masukDefaultPerM2: Boolean
)

object RabDefault {

    const val GAYA_MINIMALIS = "minimalis"
    const val GAYA_TROPIS = "tropis"

    /** 8 komponen sesuai riset: desain, tanaman, media, hardscape, drainase, irigasi, lampu, maintenance. */
    val KOMPONEN: List<KomponenRab> = listOf(
        KomponenRab("jasa_desain", "Jasa desain", masukDefaultPerM2 = false),
        KomponenRab("tanaman", "Tanaman", masukDefaultPerM2 = true),
        KomponenRab("tanah_pupuk_media", "Tanah, pupuk, dan media", masukDefaultPerM2 = true),
        KomponenRab("hardscape", "Hardscape", masukDefaultPerM2 = true),
        KomponenRab("drainase", "Drainase", masukDefaultPerM2 = true),
        KomponenRab("irigasi", "Irigasi", masukDefaultPerM2 = true),
        KomponenRab("lampu", "Lampu taman", masukDefaultPerM2 = true),
        KomponenRab("maintenance", "Maintenance", masukDefaultPerM2 = false)
    )

    /**
     * Default tengah rentang per m2, di luar fee desain dan maintenance:
     * minimalis Rp750rb/m2, tropis Bali Rp1,5jt/m2. Gaya tak dikenal
     * memakai tarif minimalis agar estimasi tetap konservatif.
     */
    const val TARIF_MINIMALIS_PER_M2 = 750_000L
    const val TARIF_TROPIS_PER_M2 = 1_500_000L

    fun defaultPerM2(gaya: String): Long =
        if (gaya.trim().lowercase() == GAYA_TROPIS) TARIF_TROPIS_PER_M2
        else TARIF_MINIMALIS_PER_M2

    /** Estimasi awal = luas x tarif gaya. Luas nol atau negatif = Rp0, bukan rusak. */
    fun estimasiDefault(gaya: String, luasSqm: Float): Long {
        if (luasSqm <= 0f) return 0L
        return (luasSqm * defaultPerM2(gaya)).toLong().let { max(0L, it) }
    }

    /**
     * Flag butuh-kalibrasi: menyala sampai harga divalidasi ke 2-3 vendor
     * Surabaya lewat update pemilik. Selama menyala, UI wajib menampilkan
     * [pesanKalibrasi] di samping angka estimasi agar tak dikira harga final.
     */
    const val butuhKalibrasi: Boolean = true

    const val pesanKalibrasi: String =
        "Estimasi awal memakai tarif tengah rentang, bukan harga final. " +
            "Angka final menunggu validasi 2 sampai 3 vendor Surabaya."
}
