package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * U4 hierarki-nav ke goal: stepper tiga tahap (Foto, Rancang, Wujudkan)
 * hanya tampil di tab goal path (Chat, Kanvas, Penawaran), disembunyikan
 * di Katalog dan Inspirasi agar tidak dobel dengan bottom bar 5 tab.
 * Murni lokal: tanpa jaringan.
 */
class StepperVisibilitasTest {

    @Test
    fun `stepper tampil di tab goal path`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())

        assertTrue(vm.stepperTerlihatUntukTab(LandscapeViewModel.TAB_CHAT))
        assertTrue(vm.stepperTerlihatUntukTab(LandscapeViewModel.TAB_KANVAS))
        assertTrue(vm.stepperTerlihatUntukTab(LandscapeViewModel.TAB_PENAWARAN))
    }

    @Test
    fun `stepper disembunyikan di tab jelajah`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())

        assertFalse(vm.stepperTerlihatUntukTab(LandscapeViewModel.TAB_KATALOG))
        assertFalse(vm.stepperTerlihatUntukTab(LandscapeViewModel.TAB_INSPIRASI))
    }
}
