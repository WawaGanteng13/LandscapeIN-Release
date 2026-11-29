package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.ai.SetujuDuaDialog
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase 2 SETUJU-2 — UI dialog konfirmasi identifikasi: daftar spesies
 * + estimasi, coret yang salah, Setuju/Batal memanggil callback.
 * Murni lokal: tanpa jaringan dan tanpa kunci.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SetujuDuaUiTest {

    @get:Rule
    val compose = createComposeRule()

    private val repo = SnsNurseryRepository()

    private fun cocok(id: String, conf: Double = 0.9): IdentifikasiCocok.HasilCocok {
        val plant = repo.getPlantById(id)!!
        return IdentifikasiCocok.HasilCocok(plant = plant, confidence = conf)
    }

    private fun tampilkan(
        daftar: List<IdentifikasiCocok.HasilCocok> = listOf(
            cocok("sns-sh-001"),
            cocok("sns-tr-001")
        ),
        dikecualikan: Set<Int> = emptySet(),
        onAlihkan: (Int) -> Unit = {},
        onSetuju: () -> Unit = {},
        onBatal: () -> Unit = {},
    ) {
        val estimasi = daftar.filterIndexed { i, _ -> i !in dikecualikan }
            .sumOf { it.plant.priceIdr }
        compose.setContent {
            SetujuDuaDialog(
                identifikasi = daftar,
                dikecualikan = dikecualikan,
                estimasi = estimasi,
                onAlihkan = onAlihkan,
                onSetuju = onSetuju,
                onBatal = onBatal,
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun `dialog tampil daftar nama dan estimasi`() {
        tampilkan()

        compose.onNodeWithTag("setuju2_dialog").assertIsDisplayed()
        compose.onNodeWithText(repo.getPlantById("sns-sh-001")!!.commonName)
            .assertIsDisplayed()
        compose.onNodeWithText(repo.getPlantById("sns-tr-001")!!.commonName)
            .assertIsDisplayed()
        compose.onNodeWithTag("setuju2_estimasi").assertIsDisplayed()
    }

    @Test
    fun `coret memanggil alih dengan indeks benar`() {
        val dipanggil = mutableListOf<Int>()
        tampilkan(onAlihkan = { dipanggil += it })

        compose.onNodeWithTag("setuju2_coret_1").performClick()

        assertEquals(listOf(1), dipanggil)
    }

    @Test
    fun `setuju dan batal memanggil callback masing-masing`() {
        var setuju = 0
        var batal = 0
        tampilkan(onSetuju = { setuju++ }, onBatal = { batal++ })

        compose.onNodeWithTag("setuju2_btn").performClick()
        assertEquals(1, setuju)
        assertEquals(0, batal)

        compose.onNodeWithTag("setuju2_batal_btn").performClick()
        assertEquals(1, setuju)
        assertEquals(1, batal)
    }
}
