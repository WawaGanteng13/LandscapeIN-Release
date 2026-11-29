package com.snsnursery.landscapein

import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlacedElement
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.PreRenderChip
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.chat.ChatWaPesan
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

/**
 * 0.5b + 0.5c — Satu sumber kebenaran angka RAB + satuan item yang benar
 * (temuan E2E Muse #2 kartu Rp892.500 vs pil Rp3.525.000; #3 "tanaman" utk lampu).
 * Kartu chat (dari kebutuhan) dan pil kanvas (dari elemen terpasang) boleh beda
 * HANYA bila inputnya beda; untuk input setara hasilnya harus identik.
 */
class RabParityTest {

    private val repository = SnsNurseryRepository()

    private fun duaTanamanBerharga(): List<PlantItem2> {
        val semua = repository.getAllInternalPlants()
            .filter { it.priceIdr > 0 && it.category != PlantCategory.GROUND_COVER }
        assert(semua.size >= 2) { "Butuh >=2 tanaman internal berharga utk uji paritas" }
        return semua.take(2).map { PlantItem2(it.id, it.priceIdr) }
    }

    private data class PlantItem2(val id: String, val price: Long)

    /** Satu-satunya jalan menghitung estimasi kebutuhan: jumlah x harga resmi. */
    private fun estimasi(chips: List<PreRenderChip>): Long =
        PreRenderQuantities.estimasi(chips) { id ->
            repository.getPlantById(id)?.priceIdr ?: 0L
        }

    @Test
    fun `estimasi kebutuhan = jumlah x harga resmi`() {
        val (a, b) = duaTanamanBerharga()
        val chips = listOf(
            PreRenderChip(plantId = a.id, namaUmum = "A", jumlah = 2),
            PreRenderChip(plantId = b.id, namaUmum = "B", jumlah = 3)
        )
        assertEquals(2 * a.price + 3 * b.price, estimasi(chips))
    }

    @Test
    fun `id tak dikenal dan daftar kosong = nol bukan rusak`() {
        assertEquals(0L, estimasi(emptyList()))
        assertEquals(
            0L,
            estimasi(
                listOf(PreRenderChip(plantId = "tidak-ada", namaUmum = "X", jumlah = 5))
            )
        )
    }

    @Test
    fun `paritas kebutuhan vs elemen terpasang untuk input setara`() {
        val (a, b) = duaTanamanBerharga()
        val chips = listOf(
            PreRenderChip(plantId = a.id, namaUmum = "A", jumlah = 1),
            PreRenderChip(plantId = b.id, namaUmum = "B", jumlah = 1)
        )
        val planted = chips.map {
            PlacedElement(
                id = UUID.randomUUID().toString(),
                plant = repository.getPlantById(it.plantId)!!,
            )
        }
        val quotation = repository.calculateQuotation(
            placedElements = planted,
            areaSqm = 10f,
            includeInstallation = false,
            includeSoilCompost = false,
            includeDrainage = false,
            tenantMarginMultiplier = 1.0f
        )
        assertEquals(quotation.totalPlantCost, estimasi(chips))
    }

    @Test
    fun `satuan non tanaman memakai unit`() {
        assertEquals("tanaman", ChatWaPesan.satuanJumlah(PlantCategory.SHRUB_PERDU))
        assertEquals("tanaman", ChatWaPesan.satuanJumlah(PlantCategory.TREE_POHON))
        assertEquals("unit", ChatWaPesan.satuanJumlah(PlantCategory.HARDSCAPE_LIGHTING))
    }
}
