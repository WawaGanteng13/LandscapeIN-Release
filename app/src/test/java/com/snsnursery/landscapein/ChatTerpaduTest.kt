package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Chat terpadu RED: status render inline + persetujuan + template hasil
 * hidup di UiState (tahan pindah tab + kill-app via SavedStateHandle),
 * bukan remember lokal ChatStudioScreen. Kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChatTerpaduTest {

    @Test
    fun status_render_inline_awal_idle_belum_disetujui() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val s = vm.uiState.value
        assertEquals("idle", s.statusRenderInline)
        assertFalse(s.renderInlineDisetujui)
    }

    @Test
    fun tandai_render_sukses_menyimpan_template_dan_nomor() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.tandaiRenderInlineSukses("tropis_bali")
        val s = vm.uiState.value
        assertEquals("sukses", s.statusRenderInline)
        assertEquals("tropis_bali", s.templateHasilInline)
        assertEquals(1, s.nomorDesainInline)
        vm.tandaiRenderInlineSukses("tropis_bali")
        assertEquals(2, vm.uiState.value.nomorDesainInline)
    }

    @Test
    fun setujui_dan_gagal_memuat_tertahan_di_state() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.tandaiRenderInlineSukses("kering_xeric")
        vm.setujuiRenderInline()
        assertTrue(vm.uiState.value.renderInlineDisetujui)
        vm.tandaiRenderInlineGagal("jaringan putus")
        assertEquals("gagal", vm.uiState.value.statusRenderInline)
        assertEquals("jaringan putus", vm.uiState.value.galatRenderInline)
    }

    @Test
    fun foto_baru_mereset_status_inline_ke_idle() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.tandaiRenderInlineSukses("tropis_bali")
        vm.setujuiRenderInline()

        vm.selectBackground("custom", "content://foto/lain.jpg")

        val s = vm.uiState.value
        assertEquals("idle", s.statusRenderInline)
        assertFalse(s.renderInlineDisetujui)
        assertEquals(0, s.nomorDesainInline)
    }

    @Test
    fun status_inline_selamat_dari_kill_app() {
        val pegangan = SavedStateHandle()
        val vm = LandscapeViewModel(savedStateHandle = pegangan)
        vm.tandaiRenderInlineSukses("tropis_bali")
        vm.setujuiRenderInline()
        val vmBaru = LandscapeViewModel(savedStateHandle = pegangan)
        val s = vmBaru.uiState.value
        assertEquals("sukses", s.statusRenderInline)
        assertEquals("tropis_bali", s.templateHasilInline)
        assertTrue(s.renderInlineDisetujui)
    }
}
