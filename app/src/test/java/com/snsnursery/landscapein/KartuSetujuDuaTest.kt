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
 * Kartu SETUJU-2 inline: rincian, coret, setuju, kanvas.
 * Kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KartuSetujuDuaTest {

    @get:Rule
    val compose = createComposeRule()

    private fun tanaman(nama: String, harga: Long) = PlantItem(
        id = "id-$nama", botanicalName = nama, commonName = nama,
        category = PlantCategory.SHRUB_PERDU, priceIdr = harga,
        currentStock = 5, densityPerSqm = 1, spacingCm = 30,
        sunlight = SunlightRequirement.FULL_SUN,
        floweringNotes = "", description = "", drawableResId = 0,
        sampleCalculationTip = ""
    )

    private val daftar = listOf(
        IdentifikasiCocok.HasilCocok(tanaman("Kamboja", 150000), 0.9),
        IdentifikasiCocok.HasilCocok(tanaman("Palem", 200000), 0.8)
    )

    @Test
    fun ringkas_tampil_setuju_tanpa_rincian() {
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 350000, onAlihkan = {}, onSetuju = {}, onLihatKanvas = {}
            )
        }
        compose.onNodeWithText("2 tanaman dikenali. Coret yang salah.").assertIsDisplayed()
        compose.onNodeWithTag("kartu_setuju2_btn").assertIsDisplayed()
    }

    @Test
    fun bentang_coret_memanggil_indeks() {
        var coret: Int? = null
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 350000, onAlihkan = { coret = it },
                onSetuju = {}, onLihatKanvas = {}
            )
        }
        compose.onNodeWithTag("kartu_setuju2_bentang").performClick()
        compose.onNodeWithText("Kamboja", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("kartu_setuju2_coret_1").performClick()
        assertEquals(1, coret)
    }

    @Test
    fun disetujui_menampilkan_kanvas_bukan_setuju() {
        var kanvas = 0
        compose.setContent {
            KartuSetujuDua(
                identifikasi = daftar, dikecualikan = emptySet(),
                estimasi = 350000, onAlihkan = {}, onSetuju = {},
                onLihatKanvas = { kanvas++ }, disetujui = true
            )
        }
        compose.onNodeWithTag("kartu_setuju2_kanvas").performClick()
        assertEquals(1, kanvas)
    }
}
