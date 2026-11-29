package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.ai.AreaTanamHelper
import com.snsnursery.landscapein.ui.ai.PreRenderQuantities
import com.snsnursery.landscapein.ui.ai.TitikAreaTanam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * U5: perbaikan beta Wawa layar Render-dulu. Murni lokal: tanpa jaringan
 * dan tanpa kunci.
 *
 * 1. Pratinjau foto tampil setelah foto/upload (status foto terpasang).
 * 2. Tombol primer Render Taman aktif hanya bila foto terpasang.
 * 3. Polygon area tanam tersimpan dan mengubah kuantitas/quotation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BetaFeedbackU5Test {

    private val repository = SnsNurseryRepository()

    private fun viewModelBaru(handle: SavedStateHandle = SavedStateHandle()): LandscapeViewModel =
        LandscapeViewModel(savedStateHandle = handle)

    /** Setengah bingkai bawah foto sebagai polygon uji. */
    private fun setengahBawah(): List<TitikAreaTanam> = listOf(
        TitikAreaTanam(0f, 0.5f),
        TitikAreaTanam(1f, 0.5f),
        TitikAreaTanam(1f, 1f),
        TitikAreaTanam(0f, 1f),
    )

    // ---- 1. Pratinjau foto ----

    @Test
    fun `tanpa foto tidak ada pratinjau dan tombol render mati`() {
        val vm = viewModelBaru()
        assertNull(vm.uiState.value.customImageUri)
        assertFalse(vm.bisaRender())
    }

    @Test
    fun `foto terpasang menandai pratinjau tampil dan tombol render aktif`() {
        val vm = viewModelBaru()
        vm.selectBackground("custom", "content://foto/lahan-u5.jpg")
        assertEquals("content://foto/lahan-u5.jpg", vm.uiState.value.customImageUri)
        assertTrue(vm.bisaRender())
    }

    @Test
    fun `ganti ke latar tanpa foto mematikan tombol render lagi`() {
        val vm = viewModelBaru()
        vm.selectBackground("custom", "content://foto/lahan-u5.jpg")
        assertTrue(vm.bisaRender())
        vm.selectBackground("kosong")
        assertNull(vm.uiState.value.customImageUri)
        assertFalse(vm.bisaRender())
    }

    // ---- 2. Matematika polygon murni ----

    @Test
    fun `bingkai penuh berfraksi satu setengah berfraksi setengah`() {
        val penuh = listOf(
            TitikAreaTanam(0f, 0f),
            TitikAreaTanam(1f, 0f),
            TitikAreaTanam(1f, 1f),
            TitikAreaTanam(0f, 1f),
        )
        assertEquals(1f, AreaTanamHelper.fraksiLuas(penuh), 0.0001f)
        assertEquals(0.5f, AreaTanamHelper.fraksiLuas(setengahBawah()), 0.0001f)
        // Urutan sudut bebas: berlawanan jarum jam tetap setengah.
        val segitiga = listOf(
            TitikAreaTanam(0f, 1f),
            TitikAreaTanam(1f, 1f),
            TitikAreaTanam(0f, 0f),
        )
        assertEquals(0.5f, AreaTanamHelper.fraksiLuas(segitiga), 0.0001f)
    }

    @Test
    fun `kurang dari tiga titik tidak valid`() {
        assertEquals(0f, AreaTanamHelper.fraksiLuas(emptyList()), 0.0001f)
        assertEquals(
            0f,
            AreaTanamHelper.fraksiLuas(listOf(TitikAreaTanam(0f, 0f), TitikAreaTanam(1f, 1f))),
            0.0001f
        )
        assertNull(AreaTanamHelper.luasEfektifSqm(emptyList(), 8.5f))
        assertNull(
            AreaTanamHelper.luasEfektifSqm(
                listOf(TitikAreaTanam(0f, 0f), TitikAreaTanam(1f, 1f)), 8.5f
            )
        )
    }

    @Test
    fun `titik non-finite dibersihkan dan dijepit`() {
        val kotor = listOf(
            TitikAreaTanam(Float.NaN, 0.5f),
            TitikAreaTanam(2f, -1f),
            TitikAreaTanam(0.5f, Float.POSITIVE_INFINITY),
        )
        val bersih = AreaTanamHelper.bersihkan(kotor)
        assertEquals(3, bersih.size)
        bersih.forEach {
            assertTrue(it.xRatio in 0f..1f)
            assertTrue(it.yRatio in 0f..1f)
        }
    }

    @Test
    fun `serialisasi polygon pulang pergi tanpa susut`() {
        val polygon = AreaTanamHelper.persegiBawaan()
        val pulih = AreaTanamHelper.dariString(AreaTanamHelper.keString(polygon))
        assertEquals(polygon.size, pulih.size)
        polygon.zip(pulih).forEach { (asal, balik) ->
            assertEquals(asal.xRatio, balik.xRatio, 0.0001f)
            assertEquals(asal.yRatio, balik.yRatio, 0.0001f)
        }
        assertTrue(AreaTanamHelper.dariString(null).isEmpty())
        assertTrue(AreaTanamHelper.dariString("rusak").isEmpty())
    }

    // ---- 3. Polygon tersimpan dan mengubah kuantitas ----

    @Test
    fun `polygon tersimpan dan luas efektif menggantikan manual`() {
        val vm = viewModelBaru()
        assertTrue(vm.uiState.value.polygonAreaTanam.isEmpty())
        assertNull(vm.uiState.value.areaTanamEfektifSqm)
        assertEquals(8.5f, vm.uiState.value.luasKalkulasiSqm, 0.0001f)

        vm.setPolygonAreaTanam(setengahBawah())

        val state = vm.uiState.value
        assertEquals(4, state.polygonAreaTanam.size)
        assertEquals(4.25f, state.areaTanamEfektifSqm!!, 0.0001f)
        assertEquals(4.25f, state.luasKalkulasiSqm, 0.0001f)
        val pesan = state.lastFeedbackMessage.orEmpty()
        assertTrue("pesan harus menyebut area tanam: $pesan", pesan.contains("Area tanam"))
        assertFalse(pesan.contains("—"))
    }

    @Test
    fun `polygon mengubah jumlah tanaman dan total quotation`() {
        val arachis = repository.getPlantById("sns-gc-001")!!
        val jumlahManual = repository.calculateQuantityForArea(arachis, 8.5f)
        assertEquals(170, jumlahManual)

        val vm = viewModelBaru()
        vm.setPolygonAreaTanam(setengahBawah())
        val jumlahEfektif = repository.calculateQuantityForArea(
            arachis, vm.uiState.value.luasKalkulasiSqm
        )
        assertEquals(85, jumlahEfektif)
        assertTrue(jumlahEfektif < jumlahManual)

        // Chip pra-render ikut memakai luas kalkulasi.
        val chips = PreRenderQuantities.awal(
            repository, "minimalis", vm.uiState.value.luasKalkulasiSqm
        )
        assertEquals(
            jumlahEfektif,
            chips.first { it.plantId == "sns-gc-001" }.jumlah
        )
    }

    @Test
    fun `reset polygon kembali ke luas manual`() {
        val vm = viewModelBaru()
        vm.setPolygonAreaTanam(setengahBawah())
        assertNotNull(vm.uiState.value.areaTanamEfektifSqm)

        vm.resetPolygonAreaTanam()

        val state = vm.uiState.value
        assertTrue(state.polygonAreaTanam.isEmpty())
        assertNull(state.areaTanamEfektifSqm)
        assertEquals(8.5f, state.luasKalkulasiSqm, 0.0001f)
        val pesan = state.lastFeedbackMessage.orEmpty()
        assertTrue("pesan harus menyebut manual: $pesan", pesan.contains("manual"))
        assertFalse(pesan.contains("—"))
    }

    @Test
    fun `ubah luas manual menghitung ulang efektif bila polygon ada`() {
        val vm = viewModelBaru()
        vm.setPolygonAreaTanam(setengahBawah())
        vm.setYardAreaSqm(20f)
        // Setengah dari 20 = 10.
        assertEquals(10f, vm.uiState.value.areaTanamEfektifSqm!!, 0.0001f)
        assertEquals(10f, vm.uiState.value.luasKalkulasiSqm, 0.0001f)
    }

    @Test
    fun `polygon pulih setelah process death`() {
        val handle = SavedStateHandle()
        val vm1 = LandscapeViewModel(savedStateHandle = handle)
        vm1.setPolygonAreaTanam(setengahBawah())

        val snapshot = mutableMapOf<String, Any?>()
        for (key in handle.keys()) snapshot[key] = handle.get<Any?>(key)
        val vm2 = LandscapeViewModel(savedStateHandle = SavedStateHandle(snapshot))

        val pulih = vm2.uiState.value
        assertEquals(4, pulih.polygonAreaTanam.size)
        assertEquals(4.25f, pulih.areaTanamEfektifSqm!!, 0.0001f)
        assertEquals(4.25f, pulih.luasKalkulasiSqm, 0.0001f)
    }

    // ---- 4. String UI tanpa em-dash ----

    @Test
    fun `semua string area tanam tanpa em dash`() {
        val daftar = listOf(
            AreaTanamHelper.teksLuasArea(4.2f, 8.5f),
            AreaTanamHelper.teksLuasArea(null, 8.5f),
            AreaTanamHelper.pesanTersimpan(4.2f),
            AreaTanamHelper.pesanDihapus(8.5f),
        )
        daftar.forEach { teks ->
            assertTrue(teks.isNotBlank())
            assertFalse("memakai em-dash: $teks", teks.contains("—"))
        }
    }
}
