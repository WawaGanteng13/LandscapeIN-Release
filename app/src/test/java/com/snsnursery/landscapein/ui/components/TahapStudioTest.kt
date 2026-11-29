package com.snsnursery.landscapein.ui.components

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * U1 stepper-bersih: UI bicara nomor tahap studio (1..3), bukan nomor
 * langkah lama (1..10). Peta kompat 1..10 tetap ada untuk state lama,
 * tapi tampilan dan callback memakai tahap.
 * Murni lokal: tanpa jaringan dan tanpa kunci.
 */
class TahapStudioTest {

    @Test
    fun `tahap aktif dari langkah lama mengikuti peta kompat`() {
        assertEquals(1, tahapUntukTampil(2))
        assertEquals(2, tahapUntukTampil(6))
        assertEquals(3, tahapUntukTampil(8))
    }

    @Test
    fun `langkah kerja tiap tahap tetap benar`() {
        assertEquals(2, TAHAP_STUDIO[0].langkahLama)
        assertEquals(6, TAHAP_STUDIO[1].langkahLama)
        assertEquals(8, TAHAP_STUDIO[2].langkahLama)
    }

    @Test
    fun `tiga tahap memakai label Indonesia singkat`() {
        assertEquals(listOf("Foto", "Rancang", "Wujudkan"), TAHAP_STUDIO.map { it.label })
    }

    @Test
    fun `setTahapStudio memetakan tahap ke langkah kerja`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setTahapStudio(1)
        assertEquals(2, vm.uiState.value.currentWorkflowStep)
        vm.setTahapStudio(2)
        assertEquals(6, vm.uiState.value.currentWorkflowStep)
        vm.setTahapStudio(3)
        assertEquals(8, vm.uiState.value.currentWorkflowStep)
    }
}
