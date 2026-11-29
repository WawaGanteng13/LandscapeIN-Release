package com.snsnursery.landscapein

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.canvas.BarisPutar
import com.snsnursery.landscapein.ui.canvas.PanelGrup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Grup+rotasi (gap D5/D6): multi-select + aksi grup + kontrol rotasi
 * UI. RED dulu, kuota 0.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GrupRotasiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun vmDua(): LandscapeViewModel {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setujuiRenderUntukUji()
        val katalog = vm.repository.getAllPlants()
            .filter { it.isInternalInventory && it.category == PlantCategory.SHRUB_PERDU }
        vm.addPlantToCanvas(katalog[0])
        vm.addPlantToCanvas(katalog[1])
        return vm
    }

    private fun ids(vm: LandscapeViewModel): List<String> =
        vm.uiState.value.placedElements.map { it.id }

    // ---- grup: seleksi ----

    @Test
    fun `tap biasa seleksi satu ganti yang lama`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.selectElement(b)
        assertEquals(setOf(b), vm.uiState.value.selectedIds)
        assertEquals(b, vm.uiState.value.selectedElementId)
    }

    @Test
    fun `tambah seleksi kumpulkan tanpa hapus lama`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        assertEquals(setOf(a, b), vm.uiState.value.selectedIds)
        // Kompatibel: tunggal = pertama.
        assertEquals(a, vm.uiState.value.selectedElementId)
    }

    @Test
    fun `tambah ulang keluarkan dari grup`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        vm.toggleTambahSeleksi(a)
        assertEquals(setOf(b), vm.uiState.value.selectedIds)
    }

    @Test
    fun `bubar kosongkan semua`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        vm.bubarSeleksi()
        assertTrue(vm.uiState.value.selectedIds.isEmpty())
        assertEquals(null, vm.uiState.value.selectedElementId)
    }

    // ---- grup: aksi ----

    @Test
    fun `pindah grup delta sama jepit per elemen`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        // Tepi kanan (x>=0.86) = zona larangan sirkulasi, jadi uji jepit
        // di tepi kiri 0.05 (kontrak updateElementPosition).
        vm.updateElementPosition(a, 0.5f, 0.5f)
        vm.updateElementPosition(b, 0.1f, 0.5f)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        vm.pindahGrup(-0.1f, 0.0f)
        val pos = vm.uiState.value.placedElements.associate { it.id to it.xRatio }
        assertEquals(0.4f, pos[a]!!, 0.001f)
        assertEquals(0.05f, pos[b]!!, 0.001f)
    }

    @Test
    fun `pindah grup lewati terkunci`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.updateElementPosition(a, 0.5f, 0.5f)
        vm.updateElementPosition(b, 0.5f, 0.5f)
        vm.toggleElementLock(a)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        vm.pindahGrup(0.1f, 0.0f)
        val pos = vm.uiState.value.placedElements.associate { it.id to it.xRatio }
        assertEquals(0.5f, pos[a]!!, 0.001f)
        assertEquals(0.6f, pos[b]!!, 0.001f)
    }

    @Test
    fun `hapus grup buang semua RAB ikut`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        vm.hapusGrup()
        assertTrue(vm.uiState.value.placedElements.isEmpty())
        assertTrue(vm.uiState.value.selectedIds.isEmpty())
        assertEquals(0, vm.uiState.value.quotationSummary?.items?.size ?: -1)
    }

    @Test
    fun `kunci grup kunci semua`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)
        vm.kunciGrup()
        assertTrue(vm.uiState.value.placedElements.all { it.isLocked })
    }

    // ---- rotasi ----

    @Test
    fun `rotasi jepit 0 sampai 360 RAB tetap`() {
        val vm = vmDua()
        val (a, _) = ids(vm)
        val totalSebelum = vm.uiState.value.quotationSummary?.grandTotal
        vm.updateElementRotation(a, 400f)
        vm.updateElementRotation(ids(vm)[1], -30f)
        val rot = vm.uiState.value.placedElements.associate { it.id to it.rotation }
        assertEquals(360f, rot[a]!!, 0.001f)
        assertEquals(0f, rot[ids(vm)[1]]!!, 0.001f)
        assertEquals(totalSebelum, vm.uiState.value.quotationSummary?.grandTotal)
    }

    // ---- regresi satuan ----

    @Test
    fun `regresi satuan hapus dan kunci tunggal utuh`() {
        val vm = vmDua()
        val (a, b) = ids(vm)
        vm.selectElement(a)
        vm.toggleElementLock(a)
        assertEquals(true, vm.uiState.value.placedElements.find { it.id == a }?.isLocked)
        vm.removeElement(a)
        assertEquals(listOf(b), ids(vm))
        assertEquals(null, vm.uiState.value.selectedElementId)
        assertTrue(vm.uiState.value.selectedIds.isEmpty())
    }

    // ---- panel compose ----

    @Test
    fun `panel grup tampil jumlah dan tombol aksi`() {
        var hapus = 0
        var bubar = 0
        var nudge = 0f to 0f
        compose.setContent {
            PanelGrup(
                jumlah = 3,
                onNudge = { dx, dy -> nudge = dx to dy },
                onHapus = { hapus++ },
                onKunci = {},
                onBubar = { bubar++ }
            )
        }
        compose.onNodeWithText("3 dipilih", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Hapus").performClick()
        compose.onNodeWithText("Bubar").performClick()
        compose.onNodeWithTag("grup_nudge_kanan").performClick()
        assertEquals(1, hapus)
        assertEquals(1, bubar)
        assertTrue(nudge.first > 0f)
    }

    @Test
    fun `baris putar tampil derajat dan slider aktif`() {
        compose.setContent {
            BarisPutar(rotasi = 45f, terkunci = false, onPutar = {})
        }
        compose.onNodeWithText("45", substring = true).assertIsDisplayed()
        compose.onNodeWithTag("baris_putar_slider").assertIsDisplayed()
        // Kontrak nilai 0-360 diuji di ViewModel (butir rotasi); gestur
        // geser slider tak stabil di Robolectric jadi tak disimulasikan.
    }
}
