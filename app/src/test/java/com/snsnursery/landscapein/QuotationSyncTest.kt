package com.snsnursery.landscapein

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.GunaZona
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import com.snsnursery.landscapein.ui.ai.ZonaTanam
import com.snsnursery.landscapein.ui.quotation.QuotationCalculator
import com.snsnursery.landscapein.ui.quotation.QuotationPanel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane 4 RED — Dua UI quotation (sheet + tab) membaca satu store yang sama:
 * angka, jumlah baris, dan teks luas dua desimal wajib identik.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuotationSyncTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = SnsNurseryRepository()

    private fun zonaSetengah(): List<ZonaTanam> = listOf(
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
        )
    )

    @Test
    fun `satu store menghitung zona ke grandTotal ViewModel`() {
        val vm = LandscapeViewModel()
        vm.setYardAreaSqm(8.5f)
        vm.setDaftarZonaTanam(zonaSetengah())
        vm.addPlantToCanvas(repository.getPlantById("sns-sh-001")!!)

        val ringkas = vm.uiState.value.quotationSummary
        assertNotNull("ringkasan wajib ada setelah tanam di kanvas", ringkas)
        val zona = vm.rabZonaItems()
        val harapZona = zona.sumOf { it.biayaMaterial }
        assertEquals(harapZona, ringkas!!.zoneTotal)
        assertEquals(
            "grandTotal = tanaman + jasa + media + drainase + zona",
            ringkas.totalPlantCost + ringkas.installationLaborCost +
                ringkas.soilAndCompostCost + ringkas.drainageLayerCost + harapZona,
            ringkas.grandTotal
        )
    }

    @Test
    fun `dua host satu panel tampilkan angka dan luas identik`() {
        val semak = repository.getPlantById("sns-sh-001")!!
        val ringkas = QuotationCalculator.hitung(
            groupedCounts = mapOf(semak.id to 2),
            plantLookup = { id -> repository.getPlantById(id) },
            areaSqm = 8.5f
        )
        val totalTeks = "Rp " + "%,d".format(ringkas.grandTotal)

        // Dua host (sheet + tab) memakai satu QuotationPanel yang sama.
        compose.setContent {
            Column {
                QuotationPanel(summary = ringkas, luasSqm = 8.5f)
                QuotationPanel(summary = ringkas, luasSqm = 8.5f)
            }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText(totalTeks).assertCountEquals(2)
        compose.onAllNodesWithText("8.50 m2", substring = true).assertCountEquals(2)
        compose.onNodeWithText(semak.commonName).assertIsDisplayed()
    }
}
