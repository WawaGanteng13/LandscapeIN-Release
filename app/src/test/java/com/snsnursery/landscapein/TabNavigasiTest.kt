package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 1 — Tab permanen: Chat | Kanvas (terkunci sampai render disetujui) |
 * Katalog | Inspirasi | Penawaran. Tak ada lagi tab tiga-wajah; Back dari
 * kanvas pindah ke tab Chat tanpa mencabut persetujuan.
 */
class TabNavigasiTest {

    @Test
    fun `kanvas terkunci sebelum render disetujui`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())

        assertFalse(vm.tabTersedia(LandscapeViewModel.TAB_KANVAS))
        assertTrue(vm.tabTersedia(LandscapeViewModel.TAB_CHAT))
        assertTrue(vm.tabTersedia(LandscapeViewModel.TAB_KATALOG))
        assertTrue(vm.tabTersedia(LandscapeViewModel.TAB_INSPIRASI))
        assertTrue(vm.tabTersedia(LandscapeViewModel.TAB_PENAWARAN))
    }

    @Test
    fun `pilih tab terkunci ditolak dan bertahan di chat`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())

        vm.pilihTab(LandscapeViewModel.TAB_KANVAS)

        assertEquals(LandscapeViewModel.TAB_CHAT, vm.uiState.value.tabAktif)
    }

    @Test
    fun `setuju render membuka kanvas dan bisa dipilih`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()

        assertTrue(vm.tabTersedia(LandscapeViewModel.TAB_KANVAS))
        vm.pilihTab(LandscapeViewModel.TAB_KANVAS)
        assertEquals(LandscapeViewModel.TAB_KANVAS, vm.uiState.value.tabAktif)
    }

    @Test
    fun `kembali dari kanvas pindah ke tab chat tanpa cabut persetujuan`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()
        vm.pilihTab(LandscapeViewModel.TAB_KANVAS)

        vm.kembaliDariKanvas()

        assertEquals(LandscapeViewModel.TAB_CHAT, vm.uiState.value.tabAktif)
        assertTrue(vm.uiState.value.renderDisetujui)
    }

    @Test
    fun `foto baru mengunci kanvas lagi dan kembali ke chat`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()
        vm.pilihTab(LandscapeViewModel.TAB_KANVAS)

        vm.selectBackground("custom", "content://foto/lain.jpg")

        assertFalse(vm.tabTersedia(LandscapeViewModel.TAB_KANVAS))
        assertEquals(LandscapeViewModel.TAB_CHAT, vm.uiState.value.tabAktif)
    }
}
