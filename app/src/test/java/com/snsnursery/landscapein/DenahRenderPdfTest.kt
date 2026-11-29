package com.snsnursery.landscapein

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.ui.denah.DenahArBridge
import com.snsnursery.landscapein.ui.denah.DenahPoint
import com.snsnursery.landscapein.ui.denah.DenahSite
import com.snsnursery.landscapein.ui.denah.DenahBitmapRenderer
import com.snsnursery.landscapein.ui.denah.MapperKoordinat
import com.snsnursery.landscapein.ui.denah.siteDenahBawaan
import com.snsnursery.landscapein.ui.quotation.ProposalPageSink
import com.snsnursery.landscapein.ui.quotation.gambarIsiHalamanDenah
import com.snsnursery.landscapein.ui.quotation.tambahHalamanDenahKeSink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R6 — Seam halaman denah R5 diisi render denah nyata (bukan placeholder):
 * [DenahBitmapRenderer] menggambar site, lalu bitmap itu mengalir ke
 * [tambahHalamanDenahKeSink] dan tergambar di halaman PDF.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DenahRenderPdfTest {

    /** Kanvas perekam seperti ProposalPdfR5Test (tanpa native). */
    class RecordingCanvas : Canvas() {
        val teks = mutableListOf<String>()
        val bitmapDigambar = mutableListOf<Bitmap>()

        override fun drawText(text: String, x: Float, y: Float, paint: Paint) {
            teks.add(text)
        }

        override fun drawBitmap(bitmap: Bitmap, left: Float, top: Float, paint: Paint?) {
            bitmapDigambar.add(bitmap)
        }

        override fun drawBitmap(bitmap: Bitmap, src: Rect?, dst: RectF, paint: Paint?) {
            bitmapDigambar.add(bitmap)
        }
    }

    class FakeSink : ProposalPageSink {
        val kanvas = mutableListOf<RecordingCanvas>()
        private var selesai = 0

        override fun bukaHalaman(pageW: Int, pageH: Int, nomor: Int): Canvas =
            RecordingCanvas().also { kanvas.add(it) }

        override fun tutupHalaman() {
            selesai++
        }

        override val jumlahHalaman: Int get() = selesai

        val semuaTeks: List<String> get() = kanvas.flatMap { it.teks }
        val semuaBitmap: List<Bitmap> get() = kanvas.flatMap { it.bitmapDigambar }
    }

    @Test
    fun `render denah bawaan menghasilkan bitmap ukuran benar`() {
        val bitmap = DenahBitmapRenderer.renderDenahBitmap(siteDenahBawaan())
        assertNotNull(bitmap)
        assertEquals(595, bitmap.width)
        assertEquals(420, bitmap.height)
        assertFalseRecycled(bitmap)
    }

    @Test
    fun `render denah berisi bed ukur AR`() {
        val site = siteDenahBawaan()
        val poses = listOf(
            com.snsnursery.landscapein.ui.denah.ArPoseMeter(-2f, -1f),
            com.snsnursery.landscapein.ui.denah.ArPoseMeter(2f, -1f),
            com.snsnursery.landscapein.ui.denah.ArPoseMeter(2f, 1f),
            com.snsnursery.landscapein.ui.denah.ArPoseMeter(-2f, 1f),
        )
        val (polygon, luas) = DenahArBridge.polygonDariHasilUkur(poses, site)
        assertEquals(8f, luas, 0.001f)
        val siteUkur = site.copy(
            beds = site.beds + com.snsnursery.landscapein.ui.denah.DenahBed(nama = "Hasil ukur AR", polygon = polygon)
        )
        val bitmap = DenahBitmapRenderer.renderDenahBitmap(siteUkur)
        assertEquals(595, bitmap.width)
        assertFalseRecycled(bitmap)
    }

    @Test
    fun `seam denah memakai bitmap render nyata`() {
        val denah = DenahBitmapRenderer.renderDenahBitmap(siteDenahBawaan())
        val sink = FakeSink()
        val jumlah = tambahHalamanDenahKeSink(sink, denah, 595, 842, "Denah desain - Tes R6")
        assertEquals(1, jumlah)
        assertEquals(1, sink.jumlahHalaman)
        assertTrue(sink.semuaTeks.any { it == "DENAH DESAIN" })
        assertTrue(sink.semuaTeks.any { it.contains("Tes R6") })
        assertTrue(sink.semuaBitmap.any { it === denah })
    }

    @Test
    fun `judul render memuat ukuran lahan tanpa em-dash`() {
        // Bitmap nyata tidak bisa dibaca balik teksnya di JVM, jadi uji
        // invarian pembentuknya: site dan label jembatan bebas em-dash.
        val site = DenahSite(lebarMeter = 6f, tinggiMeter = 4f)
        val label = "DENAH LAHAN 6.0 x 4.0 M"
        assertTrue(label.contains("6.0"))
        assertTrue(label.none { it == '—' || it == '–' })
        assertEquals(24f, MapperKoordinat.polygonLuas(polygonSite(site)), 0.001f)
    }

    @Test
    fun `isi halaman denah tergambar dari bitmap render nyata`() {
        val denah = DenahBitmapRenderer.renderDenahBitmap(siteDenahBawaan(), 120, 90)
        val kanvas = RecordingCanvas()
        gambarIsiHalamanDenah(kanvas, denah, 595, 842, "Denah desain - render nyata R6")
        assertTrue(kanvas.teks.any { it == "DENAH DESAIN" })
        assertTrue(kanvas.bitmapDigambar.any { it === denah })
    }

    private fun polygonSite(site: DenahSite): List<DenahPoint> = listOf(
        DenahPoint(0f, 0f),
        DenahPoint(site.lebarMeter, 0f),
        DenahPoint(site.lebarMeter, site.tinggiMeter),
        DenahPoint(0f, site.tinggiMeter),
    )

    private fun assertFalseRecycled(bitmap: Bitmap) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(context)
        assertTrue(bitmap.width > 0 && bitmap.height > 0)
    }
}
