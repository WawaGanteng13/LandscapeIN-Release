package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.chat.KartuSetujuDua
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * U5 UI kartu: ubah jumlah per baris dan ganti spesies dari kandidat.
 * Kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KartuSetujuDuaEditTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tanaman(nama: String) = PlantItem(
        id = "id-$nama", botanicalName = nama, commonName = nama,
        category = PlantCategory.SHRUB_PERDU, priceIdr = 10000,
        currentStock = 5, densityPerSqm = 1, spacingCm = 30,
        sunlight = SunlightRequirement.FULL_SUN,
        floweringNotes = "", description = "", drawableResId = 0,
        sampleCalculationTip = ""
    )

    private val daftar = listOf(
        IdentifikasiCocok.HasilCocok(tanaman("Kamboja"), 0.9),
        IdentifikasiCocok.HasilCocok(tanaman("Palem"), 0.8)
    )

    @Test
    fun tambah_dan_kurang_memanggil_ubah_jumlah() {
        val panggil = mutableListOf<Pair<Int, Int>>()
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 20000, onAlihkan = {}, onSetuju = {}, onLihatKanvas = {},
                bentangAwal = true,
                jumlah = { 1 },
                onUbahJumlah = { i, j -> panggil.add(i to j) }
            )
        }
        compose.onNodeWithTag("kartu_setuju2_tambah_0").performClick()
        compose.onNodeWithTag("kartu_setuju2_kurang_1").performClick()
        assertEquals(listOf(0 to 2, 1 to 0), panggil)
    }

    @Test
    fun ganti_membuka_kandidat_dan_memanggil_spesies() {
        var ganti: Pair<Int, PlantItem>? = null
        val kandidat = listOf(tanaman("Kamboja"), tanaman("Anggrek"), tanaman("Palem"))
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 20000, onAlihkan = {}, onSetuju = {}, onLihatKanvas = {},
                bentangAwal = true,
                kandidatGanti = kandidat,
                onGantiSpesies = { i, p -> ganti = i to p }
            )
        }
        compose.onNodeWithTag("kartu_setuju2_ganti_1").performClick()
        compose.onNodeWithTag("kartu_setuju2_kandidat_id-Anggrek").performClick()
        assertEquals(1, ganti?.first)
        assertEquals("id-Anggrek", ganti?.second?.id)
    }
}
