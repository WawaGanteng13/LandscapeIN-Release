package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.5d — Stepper jujur (temuan E2E Muse #4): centang hijau hanya bila tahap
 * benar terjadi, bukan karena posisi nomor langkah.
 * Tahap 1 Foto = ada foto lahan; 2 Rancang = render disetujui;
 * 3 Wujudkan = ada desain berpenawaran.
 */
class TahapSelesaiTest {

    @Test
    fun `tanpa foto tak ada tahap selesai`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        assertFalse(vm.tahapSelesai(1))
        assertFalse(vm.tahapSelesai(2))
        assertFalse(vm.tahapSelesai(3))
    }

    @Test
    fun `foto terpasang menandai tahap foto selesai saja`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")

        assertTrue(vm.tahapSelesai(1))
        assertFalse(vm.tahapSelesai(2))
        assertFalse(vm.tahapSelesai(3))
    }

    @Test
    fun `foto custom tanpa uri bukan selesai`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", null)

        assertFalse(vm.tahapSelesai(1))
    }

    @Test
    fun `persetujuan render menandai tahap rancang selesai`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()

        assertTrue(vm.tahapSelesai(1))
        assertTrue(vm.tahapSelesai(2))
        assertFalse(vm.tahapSelesai(3))
    }

    @Test
    fun `desain berpenawaran menandai tahap wujudkan selesai`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://foto/lahan.jpg")
        vm.setujuiRenderUntukUji()
        val plant = vm.repository.getAllInternalPlants().first()
        vm.addPlantToCanvas(plant)

        assertTrue(vm.tahapSelesai(3))
    }
}
