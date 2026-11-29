package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import com.snsnursery.landscapein.ui.ai.CropRenderSprite
import com.snsnursery.landscapein.ui.ai.FallbackVisual
import com.snsnursery.landscapein.ui.ai.KotakRasio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase A.5: crop render menjadi objek 2.5D. Segmentasi potong tanaman dari
 * render yang disetujui jadi sprite 2.5D; fallback visual katalog/URL/foto
 * bila gagal. Murni lokal: tanpa jaringan dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CropRenderSpriteTest {

    private fun penuh() = KotakRasio(0f, 0f, 1f, 1f)
    private fun tengah() = KotakRasio(0.25f, 0.25f, 0.75f, 0.75f)

    // ---- Validasi kotak ----

    @Test
    fun `kotak penuh dan tengah valid`() {
        assertEquals(true, CropRenderSprite.validasiKotak(penuh()))
        assertEquals(true, CropRenderSprite.validasiKotak(tengah()))
    }

    @Test
    fun `kotak rusak tidak valid`() {
        // Terbalik.
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(0.7f, 0.2f, 0.3f, 0.8f)))
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(0.2f, 0.8f, 0.8f, 0.3f)))
        // Di luar bingkai.
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(-0.1f, 0f, 1f, 1f)))
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(0f, 0f, 1.2f, 1f)))
        // Terlalu kecil (di bawah 5 persen).
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(0.5f, 0.5f, 0.52f, 0.52f)))
        // Non-finite.
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(Float.NaN, 0f, 1f, 1f)))
        assertEquals(false, CropRenderSprite.validasiKotak(KotakRasio(0f, 0f, 0f, 1f)))
    }

    // ---- Petakan ke piksel ----

    @Test
    fun `kotak penuh memetakan seluruh bitmap`() {
        val piksel = CropRenderSprite.kePiksel(penuh(), 100, 50)
        assertNotNull(piksel)
        assertEquals(0, piksel!!.kiri)
        assertEquals(0, piksel.atas)
        assertEquals(100, piksel.kanan)
        assertEquals(50, piksel.bawah)
    }

    @Test
    fun `kotak tengah memetakan proporsional`() {
        val piksel = CropRenderSprite.kePiksel(tengah(), 100, 50)
        assertNotNull(piksel)
        assertEquals(25, piksel!!.kiri)
        assertEquals(12, piksel.atas)
        assertEquals(75, piksel.kanan)
        assertEquals(37, piksel.bawah)
        assertEquals(50, piksel.lebar)
        assertEquals(25, piksel.tinggi)
    }

    @Test
    fun `piksel null untuk kotak rusak atau ukuran nol`() {
        assertNull(CropRenderSprite.kePiksel(KotakRasio(0.5f, 0.5f, 0.52f, 0.52f), 100, 100))
        assertNull(CropRenderSprite.kePiksel(penuh(), 0, 100))
        assertNull(CropRenderSprite.kePiksel(penuh(), 100, -5))
    }

    // ---- Fallback berlapis ----

    @Test
    fun `fallback memilih lapis pertama yang tersedia`() {
        assertEquals(
            FallbackVisual.FOTO_KUSTOM,
            CropRenderSprite.pilihFallback("content://foto/kustom.jpg", "https://contoh/x.jpg", 123, 456)
        )
        assertEquals(
            FallbackVisual.URL_KATALOG,
            CropRenderSprite.pilihFallback(null, "https://contoh/x.jpg", 123, 456)
        )
        assertEquals(
            FallbackVisual.FOTO_REAL,
            CropRenderSprite.pilihFallback("", "  ", 123, 456)
        )
        assertEquals(
            FallbackVisual.IKON_BAWAAN,
            CropRenderSprite.pilihFallback(null, null, null, 456)
        )
        assertEquals(
            FallbackVisual.IKON_BAWAAN,
            CropRenderSprite.pilihFallback(null, null, 0, 456)
        )
    }

    // ---- Potong bitmap ----

    @Test
    fun `potong tengah menghasilkan sprite setengah ukuran`() {
        val sumber = Bitmap.createBitmap(100, 80, Bitmap.Config.ARGB_8888)
        sumber.eraseColor(Color.GREEN)
        val sprite = CropRenderSprite.potongBitmap(sumber, tengah())
        assertNotNull(sprite)
        assertEquals(50, sprite!!.width)
        assertEquals(40, sprite.height)
    }

    @Test
    fun `potong gagal null untuk kotak rusak atau sumber null`() {
        val sumber = Bitmap.createBitmap(100, 80, Bitmap.Config.ARGB_8888)
        assertNull(CropRenderSprite.potongBitmap(sumber, KotakRasio(0.5f, 0.5f, 0.52f, 0.52f)))
        assertNull(CropRenderSprite.potongBitmap(null, tengah()))
    }

    @Test
    fun `potong sprite tepi halus mempertahankan pusat opak dan meluruhkan sudut`() {
        val sumber = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        sumber.eraseColor(Color.GREEN)
        val kotak = CropRenderSprite.kotakDariBbox(100, 100, 900, 900)
        val sprite = CropRenderSprite.potongSpriteDenganTepiHalus(sumber, kotak)
        assertNotNull(sprite)
        val w = sprite!!.width
        val h = sprite.height
        val pusatAlpha = Color.alpha(sprite.getPixel(w / 2, h / 2))
        val sudutAlpha = Color.alpha(sprite.getPixel(0, 0))
        assertEquals(255, pusatAlpha)
        assertEquals(0, sudutAlpha)
    }
}
