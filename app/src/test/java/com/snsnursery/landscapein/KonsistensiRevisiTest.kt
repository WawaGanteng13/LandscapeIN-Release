package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.ai.render.CodecGambar
import com.snsnursery.landscapein.ai.render.GeminiImageBackend
import com.snsnursery.landscapein.ai.render.HttpHasil
import com.snsnursery.landscapein.ai.render.KompositRevisi
import com.snsnursery.landscapein.ai.render.RevisiDelta
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Konsistensi revisi: base = render-terakhir-yang-disetujui (bukan
 * render terkini buta-persetujuan), instruksi delta-only, komposit
 * feather untuk revisi area. Tanpa seed pengunci (tak ada di kode).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KonsistensiRevisiTest {

    private fun bitmapPenuh(warna: Int, w: Int = 20, h: Int = 20): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (x in 0 until w) for (y in 0 until h) b.setPixel(x, y, warna)
        return b
    }

    @Test
    fun `tanpa approval rencanakan null`() {
        assertNull(RevisiDelta.rencanakan(null, "tambah teduh"))
    }

    @Test
    fun `dengan approval rencanakan bawa base dan instruksi`() {
        val dasar = bitmapPenuh(Color.BLACK)

        val rencana = RevisiDelta.rencanakan(dasar, "tambah teduh")

        assertTrue(rencana != null)
        assertEquals(dasar, rencana!!.dasar)
        assertEquals("tambah teduh", rencana.instruksi)
    }

    @Test
    fun `revisi kosong rencanakan null`() {
        assertNull(RevisiDelta.rencanakan(bitmapPenuh(Color.BLACK), "   "))
    }

    @Test
    fun `tanpa mask gabung kembalikan revisi`() {
        val dasar = bitmapPenuh(Color.BLACK)
        val revisi = bitmapPenuh(Color.WHITE)

        val hasil = KompositRevisi.gabung(dasar, revisi, null, 8)

        assertEquals(Color.WHITE, hasil.getPixel(0, 0))
        assertEquals(Color.WHITE, hasil.getPixel(19, 19))
    }

    @Test
    fun `mask penuh revisi mask kosong dasar`() {
        val dasar = bitmapPenuh(Color.BLACK)
        val revisi = bitmapPenuh(Color.WHITE)

        val penuh = KompositRevisi.gabung(dasar, revisi, bitmapPenuh(Color.WHITE), 8)
        assertEquals(Color.WHITE, penuh.getPixel(10, 10))

        val kosong = KompositRevisi.gabung(dasar, revisi, bitmapPenuh(Color.BLACK), 8)
        assertEquals(Color.BLACK, kosong.getPixel(10, 10))
    }

    @Test
    fun `feather menghaluskan tepi mask`() {
        val dasar = bitmapPenuh(Color.BLACK)
        val revisi = bitmapPenuh(Color.WHITE)
        val mask = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
        for (x in 0 until 20) for (y in 0 until 20) {
            mask.setPixel(x, y, if (x < 10) Color.BLACK else Color.WHITE)
        }

        val hasil = KompositRevisi.gabung(dasar, revisi, mask, 8)
        val tepi = Color.red(hasil.getPixel(10, 10))

        assertTrue("piksel tepi harus campuran, dapat $tepi", tepi in 1..254)
        assertEquals(0, Color.red(hasil.getPixel(0, 10)))
        assertEquals(255, Color.red(hasil.getPixel(19, 10)))
    }

    private class CodecUji : CodecGambar() {
        override fun bitmapKeJpegBase64(bitmap: Bitmap): String = "B64_DASAR"
        override fun dariBase64(data: String): Bitmap? =
            Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
    }

    private fun badanSuksesRevisi(): String =
        """{"candidates":[{"content":{"role":"model","parts":[""" +
            """{"text":"ok"},""" +
            """{"inlineData":{"mimeType":"image/png","data":"GAMBAR"}}]}}]}"""

    @Test
    fun `badan revisi mengandung klausa delta-only`() = runTest {
        val tertangkap = mutableListOf<String>()
        val backend = GeminiImageBackend(
            apiKey = "kunci-palsu",
            httpPost = { badan ->
                tertangkap += badan
                HttpHasil(200, badanSuksesRevisi())
            },
            codecGambar = CodecUji()
        )

        backend.renderLanjutan(bitmapPenuh(Color.BLACK), null, "tambah teduh")

        assertTrue(tertangkap.single().contains("ONLY"))
    }

    @Test
    fun `tone sama tidak bergeser tone lompat bergeser`() {
        val dasar = bitmapPenuh(Color.rgb(100, 100, 100))

        assertFalse(KompositRevisi.toneBergeser(dasar, bitmapPenuh(Color.rgb(100, 100, 100))))
        assertTrue(KompositRevisi.toneBergeser(dasar, bitmapPenuh(Color.rgb(200, 200, 200))))
    }
}
