package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * U5 ubah-jumlah/ganti-spesies: tiap baris identifikasi bisa diubah
 * jumlahnya (1..99) dan diganti spesiesnya dari katalog internal.
 * Jumlah dipakai saat konfirmasi (peta id -> jumlah untuk RAB).
 * Murni lokal: tanpa jaringan.
 */
class IdentifikasiEditTest {

    private fun vmDuaBaris(): LandscapeViewModel {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val katalog = vm.repository.getAllInternalPlants()
        val hasil = listOf(
            IdentifikasiCocok.HasilCocok(katalog[0], 0.9),
            IdentifikasiCocok.HasilCocok(katalog[1], 0.8)
        )
        vm.terimaIdentifikasi(hasil)
        return vm
    }

    @Test
    fun `jumlah bawaan tiap baris satu`() {
        val vm = vmDuaBaris()

        assertEquals(1, vm.jumlahIdentifikasi(0))
        assertEquals(1, vm.jumlahIdentifikasi(1))
    }

    @Test
    fun `ubah jumlah baris memengaruhi konfirmasi`() {
        val vm = vmDuaBaris()
        val id0 = vm.uiState.value.identifikasi[0].plant.id

        vm.setJumlahIdentifikasi(0, 3)
        val kunci = vm.konfirmasiIdentifikasi()

        assertEquals(3, kunci[id0])
    }

    @Test
    fun `jumlah dijepit satu sampai sembilan puluh sembilan`() {
        val vm = vmDuaBaris()

        vm.setJumlahIdentifikasi(0, 0)
        assertEquals(1, vm.jumlahIdentifikasi(0))
        vm.setJumlahIdentifikasi(0, 500)
        assertEquals(99, vm.jumlahIdentifikasi(0))
    }

    @Test
    fun `ganti spesies baris memakai kandidat katalog`() {
        val vm = vmDuaBaris()
        val pengganti = vm.repository.getAllInternalPlants()[2]

        vm.gantiSpesiesIdentifikasi(1, pengganti)

        assertEquals(pengganti.id, vm.uiState.value.identifikasi[1].plant.id)
    }

    @Test
    fun `harga pending bila ada baris kosong atau eksternal`() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        val katalog = vm.repository.getAllInternalPlants()
        val luar = katalog.first().copy(
            id = "luar-1", priceIdr = 0, currentStock = 0,
            isInternalInventory = false, needsAdminQuote = true
        )
        vm.terimaIdentifikasi(
            listOf(
                IdentifikasiCocok.HasilCocok(katalog[0], 0.9),
                IdentifikasiCocok.HasilCocok(luar, 0.7)
            )
        )
        assertEquals(true, vm.adaHargaPending())
        // Coret baris pending = tidak pending lagi.
        vm.alihkanSertakan(1)
        assertEquals(false, vm.adaHargaPending())
    }

    @Test
    fun `estimasi dikali jumlah manual agar konsisten dengan RAB`() {
        val vm = vmDuaBaris()
        val harga0 = vm.uiState.value.identifikasi[0].plant.priceIdr
        val harga1 = vm.uiState.value.identifikasi[1].plant.priceIdr

        assertEquals(harga0 + harga1, vm.estimasiIdentifikasi())
        vm.setJumlahIdentifikasi(0, 3)
        assertEquals(harga0 * 3 + harga1, vm.estimasiIdentifikasi())
    }
}
