package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.quotation.RabDefault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TDD RED rab-default: struktur 8 komponen RAB + default tengah rentang
 * per m2 + flag butuh-kalibrasi sampai validasi vendor Surabaya.
 *
 * Sumber: riset vault 2026-11-26 (internet research agent) + dispatch
 * gelombang 1 koordinator: struktur 8 komponen (jasa desain, tanaman,
 * tanah/pupuk/media, hardscape, drainase, irigasi, lampu, maintenance) +
 * default tengah rentang di luar fee desain and maintenance (minimalis
 * Rp750rb/m2, tropis Bali Rp1,5jt/m2) + flag butuh-kalibrasi.
 *
 * RED: merujuk ke RabDefault yang belum ada. GREEN: buat
 * ui/quotation/RabDefault.kt agar semua tes ini hijau.
 */
class RabDefaultTest {

    @Test
    fun `delapan komponen sesuai riset`() {
        assertEquals(8, RabDefault.KOMPONEN.size)
        val id = RabDefault.KOMPONEN.map { it.id }
        assertEquals(
            listOf(
                "jasa_desain",
                "tanaman",
                "tanah_pupuk_media",
                "hardscape",
                "drainase",
                "irigasi",
                "lampu",
                "maintenance"
            ),
            id
        )
    }

    @Test
    fun `fee desain dan maintenance di luar default per m2`() {
        val luar = RabDefault.KOMPONEN.filterNot { it.masukDefaultPerM2 }.map { it.id }
        assertEquals(listOf("jasa_desain", "maintenance"), luar)
    }

    @Test
    fun `default tengah rentang minimalis 750rb per m2`() {
        assertEquals(750_000L, RabDefault.defaultPerM2(RabDefault.GAYA_MINIMALIS))
    }

    @Test
    fun `default tengah rentang tropis 1,5jt per m2`() {
        assertEquals(1_500_000L, RabDefault.defaultPerM2(RabDefault.GAYA_TROPIS))
    }

    @Test
    fun `estimasi default luas kali tarif gaya`() {
        assertEquals(7_500_000L, RabDefault.estimasiDefault(RabDefault.GAYA_MINIMALIS, 10f))
        assertEquals(15_000_000L, RabDefault.estimasiDefault(RabDefault.GAYA_TROPIS, 10f))
        assertEquals(0L, RabDefault.estimasiDefault(RabDefault.GAYA_MINIMALIS, 0f))
        assertEquals(0L, RabDefault.estimasiDefault(RabDefault.GAYA_MINIMALIS, -2f))
    }

    @Test
    fun `gaya tak dikenal memakai tarif minimalis`() {
        assertEquals(750_000L, RabDefault.defaultPerM2("gaya-asing"))
    }

    @Test
    fun `flag butuh kalibrasi menyala sampai validasi vendor`() {
        assertTrue("default harus ditandai butuh kalibrasi vendor", RabDefault.butuhKalibrasi)
        assertTrue(RabDefault.pesanKalibrasi.isNotBlank())
        assertTrue(
            "pesan harus menyebut vendor, bukan janji harga final: ${RabDefault.pesanKalibrasi}",
            RabDefault.pesanKalibrasi.contains("vendor", ignoreCase = true)
        )
    }

    @Test
    fun `teks tanpa em dash`() {
        val semua = RabDefault.KOMPONEN.map { it.label } + RabDefault.pesanKalibrasi
        semua.forEach { teks ->
            assertTrue(teks.isNotBlank())
            assertTrue("memakai em-dash: $teks", !teks.contains("—"))
        }
    }
}
