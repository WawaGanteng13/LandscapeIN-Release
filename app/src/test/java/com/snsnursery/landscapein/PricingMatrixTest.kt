package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.GunaZona
import com.snsnursery.landscapein.ui.ai.RabZonaItem
import com.snsnursery.landscapein.ui.quotation.QuotationCalculator
import com.snsnursery.landscapein.ui.quotation.computeProposalCommercials
import com.snsnursery.landscapein.ui.quotation.computeTerminSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lane 4 RED — Kontrak tunggal quotation: satu [QuotationCalculator] sebagai
 * satu-satunya jalan agregasi tanaman + jasa + media + drainase + zona ke
 * grandTotal, lalu PPN/DP/termin dari grandTotal itu. Tanpa jaringan.
 */
class PricingMatrixTest {

    private val repository = SnsNurseryRepository()

    private fun zonaBiaya(label: String, biaya: Long): RabZonaItem = RabZonaItem(
        zonaId = "z-$label",
        labelZona = label,
        guna = GunaZona.TANAM,
        luasSqm = 4.25f,
        jumlahTanaman = 123,
        satuanTanaman = "polybag",
        volumeMediaM3 = 0.34f,
        karungMedia = 7,
        panjangEdgingM = 8.7f,
        biayaMaterial = biaya,
        catatan = "uji"
    )

    @Test
    fun `matriks margin dan luas diskala ke jasa media drainase`() {
        val semak = repository.getPlantById("sns-sh-001")!!
        val pohon = repository.getPlantById("sns-tr-001")!!
        val hitung = mapOf(semak.id to 2, pohon.id to 1)
        val cari = { id: String -> repository.getPlantById(id) }

        listOf(1.0f to 10f, 1.15f to 10f, 1.0f to 20f, 1.0f to 0f).forEach { (margin, luas) ->
            val hasil = QuotationCalculator.hitung(
                groupedCounts = hitung,
                plantLookup = cari,
                areaSqm = luas,
                tenantMarginMultiplier = margin
            )
            val efektif = maxOf(2f, luas)
            val unitSemak = (semak.priceIdr * margin).toLong()
            val unitPohon = (pohon.priceIdr * margin).toLong()
            val harapTanaman = unitSemak * 2 + unitPohon
            val harapJasa = (efektif * (45000L * margin).toLong()).toLong()
            val harapMedia = (efektif * (35000L * margin).toLong()).toLong()
            val harapDrainase = (efektif * (25000L * margin).toLong()).toLong()
            assertEquals("tanaman margin=$margin luas=$luas", harapTanaman, hasil.totalPlantCost)
            assertEquals(harapJasa, hasil.installationLaborCost)
            assertEquals(harapMedia, hasil.soilAndCompostCost)
            assertEquals(harapDrainase, hasil.drainageLayerCost)
            assertEquals(0L, hasil.zoneTotal)
            assertEquals(
                harapTanaman + harapJasa + harapMedia + harapDrainase,
                hasil.grandTotal
            )
        }
    }

    @Test
    fun `agregasi zona masuk grandTotal lalu PPN DP termin konsisten`() {
        val semak = repository.getPlantById("sns-sh-001")!!
        val hasil = QuotationCalculator.hitung(
            groupedCounts = mapOf(semak.id to 1),
            plantLookup = { id -> repository.getPlantById(id) },
            areaSqm = 10f,
            zoneItems = listOf(zonaBiaya("Depan", 1_000_000L), zonaBiaya("Teras", 250_000L))
        )
        assertEquals(1_250_000L, hasil.zoneTotal)
        val tanpaZona = QuotationCalculator.hitung(
            groupedCounts = mapOf(semak.id to 1),
            plantLookup = { id -> repository.getPlantById(id) },
            areaSqm = 10f
        )
        assertEquals(
            "zona wajib menambah grandTotal, bukan ditempel di teks saja",
            tanpaZona.grandTotal + 1_250_000L,
            hasil.grandTotal
        )
        val komersial = computeProposalCommercials(hasil.grandTotal)
        assertEquals(hasil.grandTotal, komersial.baseTotal)
        assertEquals((hasil.grandTotal * 0.11).toLong(), komersial.ppnAmount)
        assertTrue("DP 30 persen dari total berpajak", komersial.dpAmount == (komersial.grandTotalWithTax * 0.3).toLong())
        val termin = computeTerminSchedule(komersial)
        assertEquals(
            "termin 1 + 2 + pelunasan = total",
            komersial.grandTotalWithTax,
            termin.termin1Dp + termin.termin2Progress + termin.pelunasanSerahTerima
        )
    }

    @Test
    fun `item menunggu admin dikecualikan dari total tapi dihitung`() {
        val semak = repository.getPlantById("sns-sh-001")!!
        val pending = semak.copy(id = "ext-pending-1", needsAdminQuote = true, priceIdr = 0L)
        val hasil = QuotationCalculator.hitung(
            groupedCounts = mapOf(semak.id to 1, pending.id to 3),
            plantLookup = { id ->
                if (id == pending.id) pending else repository.getPlantById(id)
            },
            areaSqm = 10f,
            includeInstallation = false,
            includeSoilCompost = false,
            includeDrainage = false
        )
        // Satu baris reguler + tiga unit menunggu harga admin.
        assertEquals(3, hasil.pendingExternalItemsCount)
        assertEquals(semak.priceIdr, hasil.totalPlantCost)
        assertEquals(semak.priceIdr, hasil.grandTotal)
    }

    @Test
    fun `tentatif AI masuk total dan terhitung`() {
        val semak = repository.getPlantById("sns-sh-001")!!
        val tentatif = semak.copy(id = "ai-tentatif-1", isInternalInventory = false, priceIdr = 125_000L)
        val hasil = QuotationCalculator.hitung(
            groupedCounts = mapOf(tentatif.id to 2),
            plantLookup = { id -> if (id == tentatif.id) tentatif else repository.getPlantById(id) },
            areaSqm = 10f,
            includeInstallation = false,
            includeSoilCompost = false,
            includeDrainage = false
        )
        assertEquals(250_000L, hasil.totalPlantCost)
        assertEquals(250_000L, hasil.grandTotal)
        assertEquals(2, hasil.tentativeAiItemsCount)
    }

    @Test
    fun `repository mendelegasikan ke kalkulator tunggal termasuk zona`() {
        val semak = repository.getPlantById("sns-sh-001")!!
        val pohon = repository.getPlantById("sns-tr-001")!!
        val elemen = listOf(
            PlacedElement(id = "e1", plant = semak),
            PlacedElement(id = "e2", plant = semak),
            PlacedElement(id = "e3", plant = pohon)
        )
        val zona = listOf(zonaBiaya("Depan", 500_000L))
        val dariRepo = repository.calculateQuotation(
            placedElements = elemen,
            areaSqm = 10f,
            zoneItems = zona
        )
        val dariKalkulator = QuotationCalculator.hitung(
            groupedCounts = mapOf(semak.id to 2, pohon.id to 1),
            plantLookup = { id -> repository.getPlantById(id) },
            areaSqm = 10f,
            zoneItems = zona
        )
        assertEquals(dariKalkulator.totalPlantCost, dariRepo.totalPlantCost)
        assertEquals(dariKalkulator.zoneTotal, dariRepo.zoneTotal)
        assertEquals(dariKalkulator.grandTotal, dariRepo.grandTotal)
        assertEquals(500_000L, dariRepo.zoneTotal)
    }

    @Test
    fun `format luas dua desimal untuk presisi kanvas`() {
        assertEquals("8.50", QuotationCalculator.formatLuasDuaDesimal(8.5f))
        assertEquals("10.00", QuotationCalculator.formatLuasDuaDesimal(10f))
        assertEquals("4.25", QuotationCalculator.formatLuasDuaDesimal(4.25f))
        assertEquals("0.00", QuotationCalculator.formatLuasDuaDesimal(Float.NaN))
        assertEquals("0.00", QuotationCalculator.formatLuasDuaDesimal(-3f))
    }
}
