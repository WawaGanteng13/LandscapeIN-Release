package com.snsnursery.landscapein

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.QuotationItem
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.quotation.ProposalPageSink
import com.snsnursery.landscapein.ui.quotation.ProposalPdfInput
import com.snsnursery.landscapein.ui.quotation.addDaysToMillis
import com.snsnursery.landscapein.ui.quotation.buildProposalNumber
import com.snsnursery.landscapein.ui.quotation.buildProposalText
import com.snsnursery.landscapein.ui.quotation.computeProposalCommercials
import com.snsnursery.landscapein.ui.quotation.computeTerminSchedule
import com.snsnursery.landscapein.ui.quotation.formatProposalDate
import com.snsnursery.landscapein.ui.quotation.gambarIsiHalamanDenah
import com.snsnursery.landscapein.ui.quotation.gambarProposal
import com.snsnursery.landscapein.ui.quotation.hitungSkalaMuat
import com.snsnursery.landscapein.ui.quotation.muatBitmapVisual
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * R5 — proposal gabungan: halaman visual before/after + tabel QuotationSummary
 * + blok komersial N5 + tanda tangan + seam halaman denah untuk R6.
 * Semua isi dari data nyata (tanaman katalog, commercials terhitung).
 *
 * Catatan lingkungan: `PdfDocument.startPage` framework melempar
 * `IllegalStateException: document is closed!` di Robolectric 4.16.1 bahkan
 * untuk `PdfDocument()` baru. Karena itu alur halaman diuji lewat
 * [ProposalPageSink] palsu + [RecordingCanvas]: semua teks dan bitmap yang
 * digambar tercatat dan diverifikasi; glue dokumen (startPage/finishPage)
 * tetap dipakai jalur produksi G3/R5 tanpa perubahan perilaku.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProposalPdfR5Test {

    /** Kanvas perekam: catat teks dan bitmap yang digambar (tanpa native). */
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

    /** Sink palsu: buka halaman di kanvas perekam, hitung halaman selesai. */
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

    private fun bitmapContoh(
        lebar: Int = 16,
        tinggi: Int = 12,
        warna: Int = Color.RED
    ): Bitmap =
        Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888).apply {
            eraseColor(warna)
        }

    private fun tanamanContoh(): PlantItem = PlantItem(
        id = "sns-gc-001",
        botanicalName = "Arachis pintoi",
        commonName = "Kacang Hias (Pinto Peanut)",
        category = PlantCategory.GROUND_COVER,
        priceIdr = 7500L,
        currentStock = 850,
        densityPerSqm = 20,
        spacingCm = 20,
        sunlight = SunlightRequirement.FULL_SUN,
        floweringNotes = "",
        description = "",
        drawableResId = 0,
        sampleCalculationTip = ""
    )

    private fun inputContoh(): ProposalPdfInput {
        val summary = QuotationSummary(
            items = listOf(
                QuotationItem(plant = tanamanContoh(), quantity = 80, unitPrice = 7500L, subtotal = 600_000L)
            ),
            totalPlantCost = 600_000L,
            installationLaborCost = 382_500L,
            soilAndCompostCost = 297_500L,
            drainageLayerCost = 212_500L,
            grandTotal = 1_492_500L,
            estimatedDays = 2
        )
        val commercials = computeProposalCommercials(summary.grandTotal)
        return ProposalPdfInput(
            proposalNumber = "SNS-2026-0007",
            proposalDateMillis = 1_793_491_200_000L,
            validUntilMillis = addDaysToMillis(1_793_491_200_000L, 14),
            companyName = "SNS Nursery Official",
            clientName = "Bpk. Hendra Gunawan",
            clientPhone = "0812-9876-5432",
            projectAddress = "Cluster Pine Forest No. 18, BSD City",
            yardAreaSqm = 8.5f,
            summary = summary,
            commercials = commercials
        )
    }

    private fun gambarKeSink(
        input: ProposalPdfInput = inputContoh(),
        visualSebelum: Bitmap? = null,
        visualSesudah: Bitmap? = null,
        bitmapDenah: Bitmap? = null
    ): FakeSink {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sink = FakeSink()
        val jumlah = gambarProposal(
            sink, context, input, 595, 842,
            visualSebelum, visualSesudah, bitmapDenah
        )
        assertEquals(sink.jumlahHalaman, jumlah)
        return sink
    }

    @Test
    fun `proposal tanpa visual dan denah muat satu halaman`() {
        val sink = gambarKeSink()
        assertEquals(1, sink.jumlahHalaman)
    }

    @Test
    fun `halaman visual menambah satu halaman pdf`() {
        val dasar = gambarKeSink()
        val denganVisual = gambarKeSink(
            visualSebelum = bitmapContoh(),
            visualSesudah = bitmapContoh()
        )
        assertEquals(dasar.jumlahHalaman + 1, denganVisual.jumlahHalaman)
        assertTrue(denganVisual.semuaTeks.any { it.contains("VISUAL SEBELUM DAN SESUDAH") })
        assertTrue(denganVisual.semuaTeks.any { it.contains("Sebelum: foto lahan") })
        assertTrue(denganVisual.semuaTeks.any { it.contains("Sesudah: hasil render terlampir") })
    }

    @Test
    fun `seam denah menambah satu halaman di akhir (placeholder R6)`() {
        val denah = bitmapContoh(64, 48, Color.BLUE)
        val dasar = gambarKeSink()
        val denganDenah = gambarKeSink(bitmapDenah = denah)
        assertEquals(dasar.jumlahHalaman + 1, denganDenah.jumlahHalaman)
        assertTrue(denganDenah.semuaTeks.any { it == "DENAH DESAIN" })
        assertTrue(denganDenah.semuaBitmap.any { it === denah })
        assertTrue(denganDenah.semuaTeks.any { it.contains("SNS-2026-0007") })
    }

    @Test
    fun `proposal lengkap tiga halaman dengan semua blok terisi`() {
        val sebelum = bitmapContoh(warna = Color.GREEN)
        val sesudah = bitmapContoh(warna = Color.BLUE)
        val denah = bitmapContoh(64, 48, Color.RED)
        val sink = gambarKeSink(
            visualSebelum = sebelum,
            visualSesudah = sesudah,
            bitmapDenah = denah
        )
        assertEquals(3, sink.jumlahHalaman)

        val teks = sink.semuaTeks
        // Halaman visual.
        assertTrue(teks.any { it.contains("VISUAL SEBELUM DAN SESUDAH") })
        // Kop + info klien.
        assertTrue(teks.any { it.contains("SNS Nursery Official") })
        assertTrue(teks.any { it.contains("SNS-2026-0007") })
        assertTrue(teks.any { it.contains("Bpk. Hendra Gunawan") })
        // Tabel item nyata.
        assertTrue(teks.any { it.contains("RINCIAN MATERIAL DAN TANAMAN") })
        assertTrue(teks.any { it.contains("Kacang Hias (Pinto Peanut)") })
        // Blok komersial N5.
        assertTrue(teks.any { it.contains("TOTAL INVESTASI") })
        assertTrue(teks.any { it.contains("PPN 11%") })
        assertTrue(teks.any { it.contains("Materai") })
        assertTrue(teks.any { it.contains("Termin 1") })
        assertTrue(teks.any { it.contains("Termin 2") })
        assertTrue(teks.any { it.contains("Pelunasan") })
        assertTrue(teks.any { it.contains("Masa berlaku:") })
        // Tanda tangan.
        assertTrue(teks.any { it.contains("Disetujui klien,") })
        assertTrue(teks.any { it.contains("Konsultan lanskap,") })
        // Denah R6.
        assertTrue(teks.any { it == "DENAH DESAIN" })
        // Bitmap nyata digambar: sebelum, sesudah, denah (+ logo bila ada).
        assertTrue(sink.semuaBitmap.any { it === sebelum })
        assertTrue(sink.semuaBitmap.any { it === sesudah })
        assertTrue(sink.semuaBitmap.any { it === denah })
    }

    @Test
    fun `isi halaman denah tergambar dari bitmap nyata`() {
        val denah = bitmapContoh(64, 48, Color.BLUE)
        val kanvas = RecordingCanvas()
        gambarIsiHalamanDenah(
            kanvas, denah, 595, 842,
            "Denah desain - SNS Nursery Official - SNS-2026-0007"
        )
        assertTrue(kanvas.teks.any { it == "DENAH DESAIN" })
        assertTrue(kanvas.teks.any { it.contains("SNS-2026-0007") })
        assertTrue(kanvas.bitmapDigambar.any { it === denah })
    }

    @Test
    fun `skala gambar muat proporsional di area`() {
        assertEquals(0.5f, hitungSkalaMuat(200, 100, 100f, 100f))
        assertEquals(0.5f, hitungSkalaMuat(100, 200, 100f, 100f))
        assertEquals(2.0f, hitungSkalaMuat(50, 50, 100f, 100f))
        assertEquals(0f, hitungSkalaMuat(0, 10, 100f, 100f))
        assertEquals(0f, hitungSkalaMuat(10, 10, 0f, 100f))
    }

    @Test
    fun `teks proposal memuat semua blok N5 tanpa em-dash`() {
        val teks = buildProposalText(inputContoh())

        assertTrue(teks.contains("SNS-2026-0007"))
        assertTrue(teks.contains("SNS Nursery Official"))
        assertTrue(teks.contains("Bpk. Hendra Gunawan"))
        assertTrue(teks.contains("Kacang Hias (Pinto Peanut)"))
        assertTrue(teks.contains("PPN 11%"))
        assertTrue(teks.contains("Materai"))
        assertTrue(teks.contains("TOTAL INVESTASI"))
        assertTrue(teks.contains("DP 30%"))
        assertTrue(teks.contains("Termin 2"))
        assertTrue(teks.contains("Pelunasan"))
        assertTrue(teks.contains("Berlaku hingga"))
        assertTrue(teks.contains("Disetujui klien"))
        assertTrue(teks.contains("Konsultan lanskap"))
        assertTrue(teks.none { it == '—' || it == '–' })
    }

    @Test
    fun `nomor runut dan masa berlaku konsisten di teks`() {
        val input = inputContoh()
        assertEquals("SNS-2026-0007", buildProposalNumber(2026, 7))
        val teks = buildProposalText(input)
        assertTrue(teks.contains(formatProposalDate(input.validUntilMillis)))
    }

    @Test
    fun `jadwal termin berjumlah sama dengan total berpajak`() {
        val commercials = computeProposalCommercials(10_000_000L)
        val termin = computeTerminSchedule(commercials)

        assertEquals(commercials.dpAmount, termin.termin1Dp)
        assertEquals(
            commercials.grandTotalWithTax,
            termin.termin1Dp + termin.termin2Progress + termin.pelunasanSerahTerima
        )
        assertTrue(termin.termin2Progress > 0)
        assertTrue(termin.pelunasanSerahTerima > 0)
    }

    @Test
    fun `muatBitmapVisual null untuk uri kosong atau berkas hilang`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(muatBitmapVisual(context, null))
        assertNull(muatBitmapVisual(context, ""))
        assertNull(muatBitmapVisual(context, "   "))
        assertNull(muatBitmapVisual(context, "file:///tidak/ada/nowhere.png"))
    }

    @Test
    fun `muatBitmapVisual tidak crash untuk uri buruk`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // ShadowBitmapFactory Robolectric bisa mengarang bitmap untuk stream
        // asing; yang penting pemanggilan tidak melempar.
        muatBitmapVisual(context, "content://tidak/ada/nowhere.png")
    }
}
