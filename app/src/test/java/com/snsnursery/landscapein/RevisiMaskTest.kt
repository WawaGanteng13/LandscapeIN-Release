package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.ai.render.KompositRevisi
import com.snsnursery.landscapein.ai.render.MaskZona
import com.snsnursery.landscapein.ai.render.RevisiDelta
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Asesmen-2 revisi-mask: revisi chat lewat mask bila area ditandai
 * (reuse MaskZona + KompositRevisi); tanpa tandai = perilaku lama +
 * peringatan jujur. RED dulu, kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RevisiMaskTest {

    private fun bitmapPenuh(warna: Int, w: Int = 40, h: Int = 40): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (x in 0 until w) for (y in 0 until h) b.setPixel(x, y, warna)
        return b
    }

    private fun kotak(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0.25f, 0.25f),
        TitikAreaTanam(0.5f, 0.25f),
        TitikAreaTanam(0.5f, 0.5f),
        TitikAreaTanam(0.25f, 0.5f)
    )

    @Test
    fun `rencana bermask bawa mask tandai`() {
        val dasar = bitmapPenuh(Color.BLACK)
        val rencana = RevisiDelta.rencanakanBermask(dasar, "tambah teduh", kotak())
        assertTrue(rencana != null)
        assertTrue(rencana!!.mask != null)
        assertEquals(40, rencana.mask!!.width)
        // Putih di dalam kotak.
        assertEquals(Color.WHITE, rencana.mask!!.getPixel(15, 15))
    }

    @Test
    fun `tanpa polygon mask null plus peringatan jujur`() {
        val rencana = RevisiDelta.rencanakanBermask(
            bitmapPenuh(Color.BLACK), "tambah teduh", emptyList()
        )
        assertTrue(rencana != null)
        assertNull(rencana!!.mask)
        assertTrue(RevisiDelta.PERINGATAN_TANPA_MASK.contains("seluruh gambar"))
    }

    @Test
    fun `komposit revisi luar mask identik dasar`() {
        // Kanvas 200px: sudut jauh di luar jangkauan dilasi+feather.
        val dasar = bitmapPenuh(Color.BLUE, 200, 200)
        val hasil = bitmapPenuh(Color.RED, 200, 200)
        val rencana = RevisiDelta.rencanakanBermask(dasar, "tambah teduh", kotak())
        val gabung = KompositRevisi.gabung(dasar, hasil, rencana!!.mask, featherPx = 8)
        assertEquals(Color.RED, gabung.getPixel(75, 75))
        assertEquals(Color.BLUE, gabung.getPixel(0, 0))
        assertEquals(Color.BLUE, gabung.getPixel(199, 199))
    }

    @Test
    fun `mask revisi pakai dilasi zona`() {
        val maskLangsung = MaskZona.rasterPolygon(40, 40, kotak(), dilasiPx = 0)
        val rencana = RevisiDelta.rencanakanBermask(
            bitmapPenuh(Color.BLACK), "tambah teduh", kotak()
        )
        // Dilasi: titik tepi-luar putih di rencana, hitam tanpa dilasi.
        assertEquals(Color.BLACK, maskLangsung.getPixel(6, 15))
        assertEquals(Color.WHITE, rencana!!.mask!!.getPixel(6, 15))
    }
}
