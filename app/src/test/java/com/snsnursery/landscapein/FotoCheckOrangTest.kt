package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.FotoCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Gerbang foto + orang: foto berisi orang/wajah ditolak SEBELUM memakai
 * kuota render AI. Semua prompt render menuntut "no people", jadi orang
 * di foto lahan berarti hasil render pasti salah.
 */
class FotoCheckOrangTest {

    @Test
    fun `foto berisi orang ditolak sebagai ADA_ORANG`() {
        val hasil = FotoCheck.nilai(
            meanLuminansi = 120.0,
            varians = 2500.0,
            ketajaman = 80.0,
            adaOrang = true
        )

        assertFalse(hasil.layak)
        assertEquals(FotoCheck.Alasan.ADA_ORANG, hasil.alasan)
    }

    @Test
    fun `orang mengalahkan foto layak`() {
        val tanpaOrang = FotoCheck.nilai(120.0, 2500.0, 80.0, adaOrang = false)
        assertTrue(tanpaOrang.layak)

        val denganOrang = FotoCheck.nilai(120.0, 2500.0, 80.0, adaOrang = true)
        assertFalse(denganOrang.layak)
        assertEquals(FotoCheck.Alasan.ADA_ORANG, denganOrang.alasan)
    }

    @Test
    fun `masalah kualitas lebih dulu daripada orang`() {
        val gelapBerorang = FotoCheck.nilai(10.0, 2500.0, 80.0, adaOrang = true)
        assertEquals(FotoCheck.Alasan.TERLALU_GELAP, gelapBerorang.alasan)

        val buramBerorang = FotoCheck.nilai(130.0, 2500.0, 5.0, adaOrang = true)
        assertEquals(FotoCheck.Alasan.BURAM, buramBerorang.alasan)
    }

    @Test
    fun `pesan orang jujur berbahasa Indonesia`() {
        val pesan = FotoCheck.pesan(FotoCheck.Hasil(false, FotoCheck.Alasan.ADA_ORANG))

        assertTrue(pesan.contains("orang"))
    }
}
