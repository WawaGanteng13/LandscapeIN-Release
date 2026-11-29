package com.snsnursery.landscapein

import com.snsnursery.landscapein.ui.ai.FotoCheck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 slice B — statistik piksel murni JVM (tanpa Bitmap Android).
 * Wrapper Bitmap tipis diuji di emulator (E2E), bukan di sini.
 */
class FotoCheckPikselTest {

    private fun solid(argb: Int, w: Int = 10, h: Int = 10) = IntArray(w * h) { argb }

    private fun papanCatur(): IntArray {
        val w = 8
        val h = 8
        return IntArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if ((x + y) % 2 == 0) -0x1000000 else -1
        }
    }

    @Test
    fun `abu solid ditolak karena tanpa variasi`() {
        val hasil = FotoCheck.nilaiDariPiksel(solid(-0x777778), 10, 10)

        assertEquals(FotoCheck.Alasan.TAK_BERVARIASI, hasil.alasan)
    }

    @Test
    fun `hitam pekat ditolak sebagai gelap`() {
        val hasil = FotoCheck.nilaiDariPiksel(solid(-0x1000000), 10, 10)

        assertEquals(FotoCheck.Alasan.TERLALU_GELAP, hasil.alasan)
    }

    @Test
    fun `papan catur lolos`() {
        val hasil = FotoCheck.nilaiDariPiksel(papanCatur(), 8, 8)

        assertTrue(hasil.layak)
        assertEquals(FotoCheck.Alasan.LAYAK, hasil.alasan)
    }

    @Test
    fun `ukuran salah tidak crash`() {
        assertTrue(FotoCheck.nilaiDariPiksel(intArrayOf(), 0, 0).alasan != FotoCheck.Alasan.LAYAK)
        assertTrue(FotoCheck.nilaiDariPiksel(intArrayOf(-1), 2, 2).alasan != FotoCheck.Alasan.LAYAK)
    }
}
