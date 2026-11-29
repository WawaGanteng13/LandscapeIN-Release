package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.IsiKlaster
import com.snsnursery.landscapein.ui.ai.PreRenderChip
import com.snsnursery.landscapein.ui.chat.ChatPanelKebutuhan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Isi-klaster: 1 box hamparan (groundcover) menjadi N sprite ubin
 * deterministik; panel memakai N engine + label hamparan jujur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IsiKlasterTest {

    @get:Rule
    val compose = createComposeRule()

    private val repo = SnsNurseryRepository()
    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    private fun box(xMin: Int, yMin: Int, xMax: Int, yMax: Int) =
        IdentifikasiCocok.Bbox(xMin, yMin, xMax, yMax)

    @Test
    fun `hitung N Kacang B1 menjadi 8`() {
        // Fraksi 352x109, bedeng 8.5m2, spacing 20cm -> 8.15 -> 8.
        val n = IsiKlaster.hitungJumlah(box(318, 435, 670, 544), 8.5f, 20)

        assertEquals(8, n)
    }

    @Test
    fun `hitung dijepit MAKS 40`() {
        val n = IsiKlaster.hitungJumlah(box(0, 0, 1000, 1000), 8.5f, 20)

        assertEquals(40, n)
    }

    @Test
    fun `hitung minimum 1 dan spacing 0 pakai bawaan`() {
        assertEquals(1, IsiKlaster.hitungJumlah(box(0, 0, 10, 10), 8.5f, 20))
        // 1.0m2 / (0.25^2) = 16.
        assertEquals(16, IsiKlaster.hitungJumlah(box(0, 0, 1000, 1000), 1.0f, 0))
    }

    @Test
    fun `ubin deterministik dan di dalam box`() {
        val pertama = IsiKlaster.ubin(box(100, 100, 500, 500), 8, PlantCategory.GROUND_COVER)
        val kedua = IsiKlaster.ubin(box(100, 100, 500, 500), 8, PlantCategory.GROUND_COVER)

        assertEquals(8, pertama.size)
        assertEquals(pertama, kedua)
        assertTrue(pertama.all { it.xRatio in 0.1f..0.5f && it.yRatio in 0.1f..0.5f })
    }

    @Test
    fun `ubin z peringkat dan skala terjepit`() {
        val hasil = IsiKlaster.ubin(box(0, 0, 1000, 1000), 9, PlantCategory.GROUND_COVER)

        assertEquals((0 until 9).toList(), hasil.map { it.zIndex }.sorted())
        assertTrue(hasil.all { it.scale in 0.4f..2.5f })
    }

    @Test
    fun `label hamparan format pasti`() {
        assertEquals("(hamparan ±1.0 m2)", IsiKlaster.labelHamparan(1.0f))
    }

    @Test
    fun `area per id menjumlah per spesies`() {
        val area = IsiKlaster.areaPerId(
            listOf(
                IdentifikasiCocok.HasilCocok(
                    repo.getPlantById("sns-gc-001")!!, 0.9, true,
                    box(0, 0, 500, 500), true
                ),
                IdentifikasiCocok.HasilCocok(
                    repo.getPlantById("sns-gc-001")!!, 0.9, true,
                    box(500, 500, 1000, 1000), true
                ),
                IdentifikasiCocok.HasilCocok(
                    repo.getPlantById("sns-sh-001")!!, 0.9, true,
                    box(0, 0, 500, 500), false
                )
            ),
            8.0f
        )

        assertEquals(4.0f, area["sns-gc-001"]!!, 0.01f)
        assertNull(area["sns-sh-001"])
    }

    private fun cocokKlaster(id: String, bbox: IdentifikasiCocok.Bbox) =
        IdentifikasiCocok.HasilCocok(repo.getPlantById(id)!!, 0.9, true, bbox, true)

    @Test
    fun `terapkan klaster menjadi N elemen`() {
        val v = vm()
        v.setYardAreaSqm(8.5f)
        v.terimaIdentifikasi(listOf(cocokKlaster("sns-gc-001", box(318, 435, 670, 544))))

        v.terapkanHasilIdentifikasi()

        assertEquals(8, v.uiState.value.placedElements.size)
        assertTrue(v.uiState.value.placedElements.all { it.plant.id == "sns-gc-001" })
    }

    @Test
    fun `non-klaster bbox tetap 1 elemen`() {
        val v = vm()
        v.terimaIdentifikasi(
            listOf(IdentifikasiCocok.HasilCocok(
                repo.getPlantById("sns-sh-001")!!, 0.9, true, box(100, 200, 300, 500), false
            ))
        )

        v.terapkanHasilIdentifikasi()

        assertEquals(1, v.uiState.value.placedElements.size)
    }

    @Test
    fun `kunci menghitung N klaster engine`() {
        val v = vm()
        v.setYardAreaSqm(8.5f)
        v.terimaIdentifikasi(listOf(cocokKlaster("sns-gc-001", box(318, 435, 670, 544))))

        val jumlah = v.konfirmasiIdentifikasi()

        assertEquals(8, jumlah["sns-gc-001"])
    }

    @Test
    fun `panel menampilkan label hamparan`() {
        compose.setContent {
            ChatPanelKebutuhan(
                kebutuhan = listOf(PreRenderChip("sns-gc-001", "Kacang Hias", 8, 0.33f)),
                luasEfektifSqm = 8.5f,
                luasManualSqm = 8.5f,
                onLihatKanvas = {}
            )
        }

        compose.onNodeWithText("(hamparan ±0.3 m2)", substring = true).assertIsDisplayed()
    }
}
