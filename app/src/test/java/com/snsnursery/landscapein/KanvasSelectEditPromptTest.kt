package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.render.MaskGanti
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.canvas.GantiPromptDialog
import com.snsnursery.landscapein.ui.canvas.LandscapeCanvasView
import com.snsnursery.landscapein.ui.canvas.PromptGantiTanamanHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifikasi penuh alur edit tanaman/taman hasil generate di Kanvas 2.5D:
 * 1. Select satu persatu, multi-select grup, dan pilih semua taman.
 * 2. Pindah elemen tunggal dan pindah grup bersama.
 * 3. Ubah ukuran (skala) elemen tunggal dan ubah ukuran grup proporsional.
 * 4. Ganti tanaman tunggal maupun grup melalui chat prompt AI + pembaruan RAB.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KanvasSelectEditPromptTest {

    @get:Rule
    val compose = createComposeRule()

    private fun buatVmTigaTanaman(): LandscapeViewModel {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.setujuiRenderUntukUji()
        val katalog = vm.repository.getAllInternalPlants()
        vm.addPlantToCanvas(katalog[0])
        vm.addPlantToCanvas(katalog[1])
        vm.addPlantToCanvas(katalog[2])
        // Tempatkan di area aman (tidak mengenai zona sirkulasi bawaan)
        val els = vm.uiState.value.placedElements
        vm.updateElementPosition(els[0].id, 0.20f, 0.45f)
        vm.updateElementPosition(els[1].id, 0.50f, 0.50f)
        vm.updateElementPosition(els[2].id, 0.80f, 0.45f)
        return vm
    }

    @Test
    fun `pilih semua elemen memilih seluruh taman dan aktifkan mode grup`() {
        val vm = buatVmTigaTanaman()
        vm.bubarSeleksi()
        assertTrue(vm.uiState.value.selectedIds.isEmpty())

        vm.pilihSemuaElemen()

        assertEquals(3, vm.uiState.value.selectedIds.size)
        assertTrue(vm.uiState.value.modeGrup)
        assertNotNull(vm.uiState.value.selectedElementId)
    }

    @Test
    fun `skala grup mengubah ukuran seluruh elemen tak terkunci secara proporsional dan jepit batas`() {
        val vm = buatVmTigaTanaman()
        val (a, b, c) = vm.uiState.value.placedElements.map { it.id }
        vm.updateElementScale(a, 1.0f)
        vm.updateElementScale(b, 1.5f)
        vm.toggleElementLock(c) // terkunci, skala harus tetap

        vm.pilihSemuaElemen()
        val skalaCTerkunciAwal = vm.uiState.value.placedElements.first { it.id == c }.scale

        vm.skalaGrup(2.0f)

        val elA = vm.uiState.value.placedElements.first { it.id == a }
        val elB = vm.uiState.value.placedElements.first { it.id == b }
        val elC = vm.uiState.value.placedElements.first { it.id == c }

        assertTrue("Elemen A harus membesar", elA.scale > 1.0f)
        assertTrue("Elemen B harus membesar proporsional", elB.scale > elA.scale)
        assertTrue("Skala tidak boleh melampaui batas 2.8f", elB.scale <= 2.8f)
        assertEquals("Elemen terkunci tidak boleh berubah skala", skalaCTerkunciAwal, elC.scale, 0.001f)
    }

    @Test
    fun `ubahSkalaGrupDelta menyesuaikan ukuran semua elemen terbuka dan tetap terjepit`() {
        val vm = buatVmTigaTanaman()
        val (a, b, _) = vm.uiState.value.placedElements.map { it.id }
        vm.updateElementScale(a, 1.0f)
        vm.updateElementScale(b, 1.2f)
        vm.selectElement(a)
        vm.toggleTambahSeleksi(b)

        vm.ubahSkalaGrupDelta(0.3f)

        val elA = vm.uiState.value.placedElements.first { it.id == a }
        val elB = vm.uiState.value.placedElements.first { it.id == b }
        assertEquals(1.3f, elA.scale, 0.01f)
        assertEquals(1.5f, elB.scale, 0.01f)
    }

    @Test
    fun `prompt helper mencocokkan tanaman katalog dan membuat entri tentatif untuk spesies luar`() {
        val vm = buatVmTigaTanaman()
        val katalog = vm.repository.getAllInternalPlants()
        val targetKatalog = katalog.first()

        val cocokKatalog = PromptGantiTanamanHelper.uraiTanamanDariPrompt(
            "Tolong ganti tanaman ini jadi ${targetKatalog.commonName} rimbun",
            katalog
        )
        assertNotNull(cocokKatalog)
        assertEquals(targetKatalog.id, cocokKatalog!!.id)

        val luarKatalog = PromptGantiTanamanHelper.uraiTanamanDariPrompt(
            "Ubah jadi Monstera deliciosa daun besar",
            katalog
        )
        assertNotNull(luarKatalog)
        assertFalse(luarKatalog!!.isInternalInventory)
        assertTrue(luarKatalog.priceIdr > 0L)
        assertTrue(luarKatalog.commonName.contains("Monstera", ignoreCase = true))
    }

    @Test
    fun `terapkanGantiPrompt mengganti satu tanaman terpilih via chat prompt dan hitung ulang RAB`() {
        val vm = buatVmTigaTanaman()
        val targetId = vm.uiState.value.placedElements.first().id
        val katalog = vm.repository.getAllInternalPlants()
        val pengganti = katalog.last()

        vm.bukaDialogGantiPrompt(setOf(targetId))
        assertEquals(setOf(targetId), vm.uiState.value.gantiPromptTargetIds)

        val bitmapHasil = Bitmap.createBitmap(120, 120, Bitmap.Config.ARGB_8888)
        bitmapHasil.eraseColor(Color.GREEN)

        val hasil = vm.terapkanGantiPrompt(
            targetIds = setOf(targetId),
            prompt = "Ganti jadi ${pengganti.commonName}",
            hasilBitmap = bitmapHasil
        )

        assertNotNull(hasil)
        assertEquals(pengganti.id, hasil!!.id)
        val elBaru = vm.uiState.value.placedElements.first { it.id == targetId }
        assertEquals(pengganti.id, elBaru.plant.id)
        assertTrue(vm.uiState.value.gantiPromptTargetIds.isEmpty())
        assertTrue(vm.uiState.value.riwayatRender.isNotEmpty())
        assertNotNull(vm.uiState.value.quotationSummary)
    }

    @Test
    fun `terapkanGantiPrompt mengganti seluruh grup terbuka via chat prompt dan melewati elemen terkunci`() {
        val vm = buatVmTigaTanaman()
        val (a, b, c) = vm.uiState.value.placedElements.map { it.id }
        val namaAwalC = vm.uiState.value.placedElements.first { it.id == c }.plant.commonName
        vm.toggleElementLock(c)
        vm.pilihSemuaElemen()

        val hasil = vm.terapkanGantiPrompt(
            targetIds = vm.uiState.value.selectedIds,
            prompt = "ubah semua tanaman terpilih menjadi Agave americana"
        )

        assertNotNull(hasil)
        val elA = vm.uiState.value.placedElements.first { it.id == a }
        val elB = vm.uiState.value.placedElements.first { it.id == b }
        val elC = vm.uiState.value.placedElements.first { it.id == c }

        assertTrue(elA.plant.commonName.contains("Agave", ignoreCase = true))
        assertTrue(elB.plant.commonName.contains("Agave", ignoreCase = true))
        assertEquals("Elemen terkunci tetap tidak terganti", namaAwalC, elC.plant.commonName)
        assertTrue(vm.uiState.value.lastFeedbackMessage.orEmpty().contains("2 tanaman grup"))
    }

    @Test
    fun `MaskGanti rasterMaskGabungan menandai seluruh kotak grup dengan putih`() {
        val kotak1 = MaskGanti.kotakDariElemen(0.2f, 0.3f, 1.0f, PlantCategory.SHRUB_PERDU, 100, 100)
        val kotak2 = MaskGanti.kotakDariElemen(0.8f, 0.7f, 1.0f, PlantCategory.SHRUB_PERDU, 100, 100)
        val mask = MaskGanti.rasterMaskGabungan(
            100,
            100,
            listOf(kotak1 to 5, kotak2 to 5)
        )
        assertEquals(Color.WHITE, mask.getPixel(20, 30))
        assertEquals(Color.WHITE, mask.getPixel(80, 70))
        assertEquals(Color.BLACK, mask.getPixel(50, 50))

        val prompt = MaskGanti.rakitPromptGanti(
            namaA = "Pucuk Merah",
            namaB = "Palem Kuning",
            tetangga = listOf("Kamboja"),
            catatanPrompt = "buat lebih rimbun"
        )
        assertTrue(prompt.contains("User chat instruction: buat lebih rimbun"))
    }

    @Test
    fun `UI kanvas tampilkan bilah seleksi cepat, skala grup, tombol prompt AI, dan dialog chat prompt`() {
        val vm = buatVmTigaTanaman()
        vm.pilihSemuaElemen()
        var promptDiterima = ""
        var skalaDipanggil = 0f
        var mintaPromptIds: Set<String> = emptySet()

        compose.setContent {
            LandscapeCanvasView(
                uiState = vm.uiState.value,
                onSelectElement = { vm.selectElement(it) },
                onUpdatePosition = { id, x, y -> vm.updateElementPosition(id, x, y) },
                onUpdateScale = { id, s -> vm.updateElementScale(id, s) },
                onUpdateRotation = { id, r -> vm.updateElementRotation(id, r) },
                onMoveLayer = { id, up -> vm.moveElementLayer(id, up) },
                onRemoveElement = { vm.removeElement(it) },
                onRequestReplaceElement = {},
                onToggleArMode = {},
                onToggleLock = { vm.toggleElementLock(it) },
                onToggleTambahSeleksi = { vm.toggleTambahSeleksi(it) },
                onSetModeGrup = { vm.setModeGrup(it) },
                onPindahGrup = { dx, dy -> vm.pindahGrup(dx, dy) },
                onHapusGrup = { vm.hapusGrup() },
                onKunciGrup = { vm.kunciGrup() },
                onBubarSeleksi = { vm.bubarSeleksi() },
                onPilihSemua = { vm.pilihSemuaElemen() },
                onUbahSkalaGrup = { skalaDipanggil = it },
                onRequestReplaceByPrompt = { mintaPromptIds = it }
            )
            if (mintaPromptIds.isNotEmpty()) {
                GantiPromptDialog(
                    namaTarget = listOf("Pucuk Merah", "Palem Kuning"),
                    saranCepat = listOf("Ganti jadi Palem Kuning rimbun"),
                    onKirimPrompt = { promptDiterima = it },
                    onBatal = { mintaPromptIds = emptySet() }
                )
            }
        }

        compose.onNodeWithTag("canvas_selection_bar").assertIsDisplayed()
        compose.onNodeWithTag("canvas_mode_grup_chip").assertIsDisplayed()
        compose.onNodeWithTag("canvas_select_all_chip").assertIsDisplayed()
        compose.onNodeWithTag("panel_grup").assertIsDisplayed()
        compose.onNodeWithTag("grup_skala_slider").assertIsDisplayed()
        compose.onNodeWithTag("grup_skala_besar").performClick()
        assertTrue("Tombol perbesar grup harus memicu skala grup", skalaDipanggil > 1.0f)

        compose.onNodeWithTag("grup_ganti_prompt_button").performClick()
        assertEquals(3, mintaPromptIds.size)
    }

    @Test
    fun `GantiPromptDialog kirim prompt chat ketikan pengguna`() {
        var terkirim = ""
        compose.setContent {
            GantiPromptDialog(
                namaTarget = listOf("Pucuk Merah"),
                saranCepat = listOf("Ganti jadi Bougenville merah"),
                onKirimPrompt = { terkirim = it },
                onBatal = {}
            )
        }

        compose.onNodeWithTag("ganti_prompt_dialog").assertIsDisplayed()
        compose.onNodeWithTag("ganti_prompt_input").performTextInput("ganti jadi palem kuning")
        compose.onNodeWithTag("ganti_prompt_kirim").performClick()

        assertEquals("ganti jadi palem kuning", terkirim)
    }
}
