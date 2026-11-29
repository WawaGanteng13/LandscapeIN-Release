package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T2 — Layar kamera: BackHandler + flag UiState agar teruji JVM.
 * Kamera dibuka dari stepper langkah 2 / toolbar kanvas (showCameraScreen
 * lokal di MainActivity, tak teruji). Flag kameraAktif di-hoist ke UiState
 * agar back kamera → Chat tanpa cabut persetujuan bisa diuji murni JVM.
 */
class KameraKembaliTest {

    @Test
    fun `kamera mati secara bawaan`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())

        assertFalse(vm.uiState.value.kameraAktif)
    }

    @Test
    fun `buka tutup kamera lewat setter`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())

        vm.setKameraAktif(true)
        assertTrue(vm.uiState.value.kameraAktif)

        vm.setKameraAktif(false)
        assertFalse(vm.uiState.value.kameraAktif)
    }

    @Test
    fun `kembali dari kamera pindah ke tab chat tanpa cabut persetujuan`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()
        vm.setKameraAktif(true)

        vm.kembaliDariKamera()

        assertEquals(LandscapeViewModel.TAB_CHAT, vm.uiState.value.tabAktif)
        assertFalse(vm.uiState.value.kameraAktif)
        assertTrue(vm.uiState.value.renderDisetujui)
    }
}
