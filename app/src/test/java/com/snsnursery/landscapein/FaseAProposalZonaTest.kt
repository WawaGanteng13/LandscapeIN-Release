package com.snsnursery.landscapein

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.test.core.app.ApplicationProvider
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.GunaZona
import com.snsnursery.landscapein.ui.ai.RabZonaCalculator
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import com.snsnursery.landscapein.ui.quotation.ProposalPageSink
import com.snsnursery.landscapein.ui.quotation.ProposalPdfInput
import com.snsnursery.landscapein.ui.quotation.addDaysToMillis
import com.snsnursery.landscapein.ui.quotation.buildProposalText
import com.snsnursery.landscapein.ui.quotation.computeProposalCommercials
import com.snsnursery.landscapein.ui.quotation.gambarProposal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase A.1+A: RAB zona masuk proposal PDF (R5). Murni lokal: tanpa jaringan
 * dan tanpa kunci. Pola FakeSink mengikuti ProposalPdfR5Test karena
 * `PdfDocument.startPage` framework melempar di Robolectric.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FaseAProposalZonaTest {

    class RecordingCanvas : Canvas() {
        val teks = mutableListOf<String>()
        override fun drawText(text: String, x: Float, y: Float, paint: Paint) {
            teks.add(text)
        }
        override fun drawBitmap(bitmap: Bitmap, left: Float, top: Float, paint: Paint?) = Unit
        override fun drawBitmap(bitmap: Bitmap, src: Rect?, dst: RectF, paint: Paint?) = Unit
    }

    class FakeSink : ProposalPageSink {
        val kanvas = mutableListOf<RecordingCanvas>()
        private var selesai = 0
        override fun bukaHalaman(pageW: Int, pageH: Int, nomor: Int): Canvas =
            RecordingCanvas().also { kanvas.add(it) }
        override fun tutupHalaman() { selesai++ }
        override val jumlahHalaman: Int get() = selesai
        val semuaTeks: List<String> get() = kanvas.flatMap { it.teks }
    }

    private fun zonaContoh(): List<ZonaTanam> = listOf(
        ZonaTanam(
            label = "Depan",
            guna = GunaZona.TANAM,
            polygon = listOf(
                TitikAreaTanam(0f, 0.5f),
                TitikAreaTanam(1f, 0.5f),
                TitikAreaTanam(1f, 1f),
                TitikAreaTanam(0f, 1f),
            ),
            plantId = "sns-gc-001"
        ),
        ZonaTanam(
            label = "Teras",
            guna = GunaZona.PAVING,
            polygon = listOf(
                TitikAreaTanam(0f, 0f),
                TitikAreaTanam(1f, 0f),
                TitikAreaTanam(1f, 0.5f),
                TitikAreaTanam(0f, 0.5f),
            )
        ),
    )

    private fun inputContoh(rabZonaTeks: List<String> = emptyList()): ProposalPdfInput {
        val commercials = computeProposalCommercials(1_492_500L)
        return ProposalPdfInput(
            proposalNumber = "SNS-2026-0007",
            proposalDateMillis = 1_793_491_200_000L,
            validUntilMillis = addDaysToMillis(1_793_491_200_000L, 14),
            companyName = "SNS Nursery Official",
            clientName = "Bpk. Hendra Gunawan",
            clientPhone = "0812-9876-5432",
            projectAddress = "Cluster Pine Forest No. 18, BSD City",
            yardAreaSqm = 8.5f,
            summary = null,
            commercials = commercials,
            rabZonaTeks = rabZonaTeks
        )
    }

    @Test
    fun `teks proposal memuat RAB zona berlabel`() {
        val rab = listOf(
            "- [Tanam] Depan: 4.2 m2, 100 polybag - Rp 100",
            "- [Paving] Teras: 4.2 m2, tanpa tanaman - Rp 200",
        )
        val teks = buildProposalText(inputContoh(rab))
        assertTrue(teks.contains("RAB ZONA OTOMATIS:"))
        assertTrue(teks.contains("[Tanam] Depan"))
        assertTrue(teks.contains("[Paving] Teras"))
        assertTrue(teks.none { it == '—' || it == '–' })
    }

    @Test
    fun `teks proposal tanpa zona tidak memuat bagian RAB`() {
        val teks = buildProposalText(inputContoh())
        assertFalse(teks.contains("RAB ZONA OTOMATIS:"))
        // Blok lama tetap ada (kompatibel).
        assertTrue(teks.contains("TOTAL INVESTASI"))
    }

    @Test
    fun `gambar proposal menggambar bagian RAB zona`() {
        val rab = listOf("- [Tanam] Depan: 4.2 m2, 100 polybag - Rp 100")
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sink = FakeSink()
        gambarProposal(sink, context, inputContoh(rab), 595, 842)
        assertTrue(sink.semuaTeks.any { it == "RAB ZONA OTOMATIS" })
        assertTrue(sink.semuaTeks.any { it.contains("[Tanam] Depan") })
    }

    @Test
    fun `gambar proposal tanpa zona tidak menggambar bagian RAB`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sink = FakeSink()
        gambarProposal(sink, context, inputContoh(), 595, 842)
        assertFalse(sink.semuaTeks.any { it == "RAB ZONA OTOMATIS" })
    }

    @Test
    fun `viewmodel menghitung teks RAB dari zona dan katalog`() {
        val vm = LandscapeViewModel()
        assertTrue(vm.rabZonaTeksUntukProposal().isEmpty())
        vm.setDaftarZonaTanam(zonaContoh())
        val items = vm.rabZonaItems()
        assertEquals(2, items.size)
        assertEquals(4.25f, items[0].luasSqm, 0.0001f)
        // Setengah 8,5 m2 spacing 20 cm pola segitiga = 123 polybag.
        assertEquals(123, items[0].jumlahTanaman)
        val teks = vm.rabZonaTeksUntukProposal()
        assertEquals(2, teks.size)
        assertTrue(teks[0].contains("[Tanam] Depan"))
        assertTrue(teks[1].contains("[Paving] Teras"))
        teks.forEach { assertFalse("em-dash: $it", it.contains("—")) }

        vm.hapusZonaTanam(items[1].zonaId)
        assertEquals(1, vm.rabZonaItems().size)
    }

    @Test
    fun `zona luar inventori berlabel menunggu harga admin`() {
        val repository = SnsNurseryRepository()
        val items = RabZonaCalculator.hitungSemua(
            listOf(
                ZonaTanam(
                    label = "Sisi",
                    guna = GunaZona.TANAM,
                    polygon = listOf(
                        TitikAreaTanam(0f, 0f),
                        TitikAreaTanam(1f, 0f),
                        TitikAreaTanam(1f, 1f),
                        TitikAreaTanam(0f, 1f),
                    ),
                    plantId = "ext-sp-005"
                )
            ),
            8.5f,
            spacingCmResolver = { id -> repository.getPlantById(id)?.spacingCm },
            // Tanaman luar inventori: harga 0 (menunggu admin).
            hargaSatuanResolver = { 0L }
        )
        assertEquals(1, items.size)
        assertTrue(items[0].catatan.contains("Menunggu harga admin"))
        assertTrue(RabZonaCalculator.barisTeks(items[0]).contains("menunggu harga admin"))
    }
}
