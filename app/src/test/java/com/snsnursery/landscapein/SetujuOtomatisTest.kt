package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 wiring OTOMATIS tiap render disetujui: identifikasi jalan sendiri,
 * kosong = fallback jalur template lama, berisi = dialog SETUJU-2 lalu
 * terapkan ke kanvas.
 */
class SetujuOtomatisTest {

    private val repo = SnsNurseryRepository()
    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    private fun cocokkan(id: String) =
        com.snsnursery.landscapein.ai.IdentifikasiCocok.HasilCocok(
            plant = repo.getPlantById(id)!!, confidence = 0.9
        )

    @Test
    fun setujuTanpaFotoIkutJalurTemplateLama() = runTest {
        val v = vm()
        v.setujuiDanIdentifikasi(gambarBase64 = null, templateId = "ikut-referensi", jumlah = emptyMap())

        assertTrue(v.uiState.value.renderDisetujui)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun identifikasiKosongJatuhKeJalurTemplate() = runTest {
        val v = vm()
        v.setujuiDanIdentifikasi(gambarBase64 = "QUJD", templateId = "ikut-referensi", jumlah = emptyMap()) { _ ->
            emptyList()
        }

        assertTrue(v.uiState.value.renderDisetujui)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun terapkanHasilIdentifikasiMenaruhTanamanDiKanvas() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocokkan("sns-sh-001"), cocokkan("sns-tr-001")))
        v.alihkanSertakan(1)

        v.terapkanHasilIdentifikasi()

        val ditempatkan = v.uiState.value.placedElements
        assertEquals(listOf("sns-sh-001"), ditempatkan.map { it.plant.id })
        assertTrue(v.uiState.value.renderDisetujui)
        assertEquals(LandscapeViewModel.TAB_KANVAS, v.uiState.value.tabAktif)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }
}
