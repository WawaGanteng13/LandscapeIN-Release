package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.QuotationItem
import com.snsnursery.landscapein.data.model.QuotationSummary
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.quotation.ProposalPdfInput
import com.snsnursery.landscapein.ui.quotation.addDaysToMillis
import com.snsnursery.landscapein.ui.quotation.buildProposalFileName
import com.snsnursery.landscapein.ui.quotation.buildProposalNumber
import com.snsnursery.landscapein.ui.quotation.buildProposalText
import com.snsnursery.landscapein.ui.quotation.computeProposalCommercials
import com.snsnursery.landscapein.ui.quotation.formatProposalDate
import com.snsnursery.landscapein.ui.quotation.formatRupiah
import com.snsnursery.landscapein.ui.quotation.proposalSequenceFromTimestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * G3 — Uji logika komersial proposal + isi dokumen (murni JVM).
 * PPN 11%, materai Rp10rb (ambang Rp5jt), DP 30%, nomor runut SNS-TAHUN-XXXX.
 */
class ProposalCommercialsTest {

    @Test
    fun `ppn materai dp dan total dihitung dari subtotal besar`() {
        val c = computeProposalCommercials(10_000_000L)

        assertEquals(10_000_000L, c.baseTotal)
        assertEquals(1_100_000L, c.ppnAmount)
        assertEquals(10_000L, c.materaiAmount)
        assertEquals(11_110_000L, c.grandTotalWithTax)
        assertEquals(3_333_000L, c.dpAmount)
        assertEquals(7_777_000L, c.remainingAmount)
    }

    @Test
    fun `materai nol di bawah ambang lima juta`() {
        val c = computeProposalCommercials(1_000_000L)

        assertEquals(110_000L, c.ppnAmount)
        assertEquals(0L, c.materaiAmount)
        assertEquals(1_110_000L, c.grandTotalWithTax)
        assertEquals(333_000L, c.dpAmount)
        assertEquals(777_000L, c.remainingAmount)
    }

    @Test
    fun `subtotal nol atau negatif dijepit ke nol`() {
        val c = computeProposalCommercials(-500L)

        assertEquals(0L, c.baseTotal)
        assertEquals(0L, c.grandTotalWithTax)
        assertEquals(0L, c.dpAmount)
        assertEquals(0L, c.remainingAmount)
    }

    @Test
    fun `nomor proposal berformat runut empat digit`() {
        assertEquals("SNS-2026-0007", buildProposalNumber(2026, 7))
        assertEquals("SNS-2026-9999", buildProposalNumber(2026, 9999))
        // Sequence di-clamp 1..9999 agar format selalu empat digit.
        assertEquals("SNS-2026-0001", buildProposalNumber(2026, 0))
        assertEquals("SNS-2026-9999", buildProposalNumber(2026, 123456))
    }

    @Test
    fun `sequence fallback selalu dalam rentang seribu`() {
        listOf(0L, 1L, 1_700_000_000_000L, 9_999_999_999_999L).forEach { millis ->
            val seq = proposalSequenceFromTimestamp(millis)
            assertTrue("seq=$seq untuk millis=$millis", seq in 1000..9999)
        }
    }

    @Test
    fun `nama file pdf aman dan berekstensi pdf`() {
        assertEquals("SNS-2026-0007.pdf", buildProposalFileName("SNS-2026-0007"))
        assertTrue(buildProposalFileName("SNS-2026-0007").endsWith(".pdf"))
    }

    @Test
    fun `format rupiah memakai locale indonesia`() {
        assertEquals("Rp 11.110.000", formatRupiah(11_110_000L))
    }

    @Test
    fun `tanggal proposal memakai bahasa indonesia`() {
        // 10 November 2026 00:00 UTC+7 ≈ epoch di bawah (toleransi zona: cek pola saja).
        val label = formatProposalDate(addDaysToMillis(1_793_491_200_000L, 14))
        assertTrue("label=$label", label.matches(Regex("\\d{1,2} \\p{L}+ \\d{4}")))
    }

    @Test
    fun `teks proposal memuat kop tabel item komersial dan tanda tangan`() {
        val plant = com.snsnursery.landscapein.data.model.PlantItem(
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
        val summary = QuotationSummary(
            items = listOf(
                QuotationItem(plant = plant, quantity = 80, unitPrice = 7500L, subtotal = 600_000L)
            ),
            totalPlantCost = 600_000L,
            installationLaborCost = 382_500L,
            soilAndCompostCost = 297_500L,
            drainageLayerCost = 212_500L,
            grandTotal = 1_492_500L,
            estimatedDays = 2
        )
        val commercials = computeProposalCommercials(summary.grandTotal)
        val input = ProposalPdfInput(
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

        val text = buildProposalText(input)

        assertTrue(text.contains("SNS-2026-0007"))
        assertTrue(text.contains("SNS Nursery Official"))
        assertTrue(text.contains("Bpk. Hendra Gunawan"))
        assertTrue(text.contains("Kacang Hias (Pinto Peanut)"))
        assertTrue(text.contains("PPN 11%"))
        assertTrue(text.contains("Materai"))
        assertTrue(text.contains("TOTAL INVESTASI"))
        assertTrue(text.contains("DP 30%"))
        assertTrue(text.contains("Berlaku hingga"))
        assertTrue(text.contains("Disetujui klien"))
        assertTrue(text.contains("Konsultan lanskap"))
    }
}
