package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.FotoCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 slice A — Gerbang kualitas foto: tolak foto yang pasti gagal
 * (gelap total, datar tanpa detail, buram) SEBELUM memakai kuota render AI.
 * Keputusan murni angka 0..255 agar bisa diuji di JVM tanpa Bitmap.
 */
class FotoCheckTest {

    @Test
    fun `foto normal lolos`() {
        val hasil = FotoCheck.nilai(meanLuminansi = 120.0, varians = 2500.0, ketajaman = 80.0)

        assertTrue(hasil.layak)
        assertEquals(FotoCheck.Alasan.LAYAK, hasil.alasan)
    }

    @Test
    fun `foto nyaris hitam ditolak`() {
        val hasil = FotoCheck.nilai(meanLuminansi = 12.0, varians = 2500.0, ketajaman = 80.0)

        assertFalse(hasil.layak)
        assertEquals(FotoCheck.Alasan.TERLALU_GELAP, hasil.alasan)
    }

    @Test
    fun `foto overexposed putih polos ditolak`() {
        val hasil = FotoCheck.nilai(meanLuminansi = 250.0, varians = 30.0, ketajaman = 80.0)

        assertFalse(hasil.layak)
    }

    @Test
    fun `foto datar tanpa detail ditolak`() {
        val hasil = FotoCheck.nilai(meanLuminansi = 130.0, varians = 40.0, ketajaman = 80.0)

        assertFalse(hasil.layak)
        assertEquals(FotoCheck.Alasan.TAK_BERVARIASI, hasil.alasan)
    }

    @Test
    fun `foto buram ditolak walau terang`() {
        val hasil = FotoCheck.nilai(meanLuminansi = 130.0, varians = 2500.0, ketajaman = 5.0)

        assertFalse(hasil.layak)
        assertEquals(FotoCheck.Alasan.BURAM, hasil.alasan)
    }
}
