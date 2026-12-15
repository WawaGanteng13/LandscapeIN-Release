package com.snsnursery.landscapein

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.approval.SetujuDuaHost
import com.snsnursery.landscapein.ui.approval.SetujuDuaMode
import com.snsnursery.landscapein.ui.approval.SetujuDuaState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lane 4 RED — Satu permukaan SETUJU-2: mode DIALOG dan KARTU memakai
 * host yang sama (tag `setuju2_host`, coret `setuju2_coret_<i>`, tombol
 * `setuju2_btn`) sehingga satu kontrak UI untuk dua pemanggil.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SetujuDuaHostTest {

    @get:Rule
    val compose = createComposeRule()

    private val repository = SnsNurseryRepository()

    private fun cocok(id: String): IdentifikasiCocok.HasilCocok =
        IdentifikasiCocok.HasilCocok(plant = repository.getPlantById(id)!!, confidence = 0.9)

    private fun tampilkan(
        mode: SetujuDuaMode,
        state: SetujuDuaState = SetujuDuaState(
            daftar = listOf(cocok("sns-sh-001"), cocok("sns-tr-001"))
        ),
        onAlihkan: (Int) -> Unit = {},
        onSetuju: () -> Unit = {},
        onBatal: () -> Unit = {},
    ) {
        compose.setContent {
            SetujuDuaHost(
                mode = mode,
                state = state,
                onAlihkan = onAlihkan,
                onSetuju = onSetuju,
                onBatal = onBatal
            )
        }
        compose.waitForIdle()
    }

    @Test
    fun `dialog dan kartu tampilkan nama dan estimasi yang sama`() {
        val daftar = listOf(cocok("sns-sh-001"), cocok("sns-tr-001"))
        val state = SetujuDuaState(daftar = daftar)
        val nama = repository.getPlantById("sns-sh-001")!!.commonName
        // Satu setContent + ganti mode via state: rule uji hanya boleh
        // setContent sekali per uji.
        var mode by mutableStateOf(SetujuDuaMode.DIALOG)
        compose.setContent {
            SetujuDuaHost(
                mode = mode,
                state = state,
                onAlihkan = {},
                onSetuju = {},
                onBatal = {}
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("setuju2_host").assertIsDisplayed()
        compose.onNodeWithText(nama).assertIsDisplayed()

        mode = SetujuDuaMode.KARTU
        compose.waitForIdle()
        compose.onNodeWithTag("setuju2_host").assertIsDisplayed()
        compose.onNodeWithText(nama).assertIsDisplayed()
    }

    @Test
    fun `satu kontrak coret dan setuju di dua mode`() {
        var mode by mutableStateOf(SetujuDuaMode.DIALOG)
        val coretDialog = mutableListOf<Int>()
        val coretKartu = mutableListOf<Int>()
        var setujuDialog = 0
        var setujuKartu = 0
        compose.setContent {
            SetujuDuaHost(
                mode = mode,
                state = SetujuDuaState(
                    daftar = listOf(cocok("sns-sh-001"), cocok("sns-tr-001"))
                ),
                onAlihkan = {
                    if (mode == SetujuDuaMode.DIALOG) coretDialog += it
                    else coretKartu += it
                },
                onSetuju = {
                    if (mode == SetujuDuaMode.DIALOG) setujuDialog++
                    else setujuKartu++
                },
                onBatal = {}
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("setuju2_coret_1").performClick()
        compose.onNodeWithTag("setuju2_btn").performClick()

        mode = SetujuDuaMode.KARTU
        compose.waitForIdle()
        compose.onNodeWithTag("setuju2_coret_1").performClick()
        compose.onNodeWithTag("setuju2_btn").performClick()

        assertEquals(listOf(1), coretDialog)
        assertEquals(1, setujuDialog)
        assertEquals(listOf(1), coretKartu)
        assertEquals(1, setujuKartu)
    }

    @Test
    fun `baris tercoret tidak masuk estimasi host`() {
        val state = SetujuDuaState(
            daftar = listOf(cocok("sns-sh-001"), cocok("sns-tr-001")),
            dikecualikan = setOf(1)
        )
        val harap = repository.getPlantById("sns-sh-001")!!.priceIdr
        val teks = "Rp " + "%,d".format(harap)
        tampilkan(SetujuDuaMode.KARTU, state)
        // Cocok persis: hanya simpul nilai estimasi yang teksnya tepat
        // sama (rincian baris memuat teks lebih panjang).
        compose.onNodeWithText(teks).assertIsDisplayed()
    }
}
