package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ai.IdentifikasiCocok
import com.snsnursery.landscapein.data.repository.SnsNurseryRepository
import com.snsnursery.landscapein.ui.LandscapeViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fase 2 SETUJU-2 — dialog konfirmasi identifikasi: daftar spesies +
 * estimasi, coret yang salah, setuju → peta jumlah untuk kanvas.
 */
class SetujuDuaDialogTest {

    private val repo = SnsNurseryRepository()
    private fun cocok(id: String, conf: Double = 0.9): IdentifikasiCocok.HasilCocok {
        val plant = repo.getPlantById(id)!!
        return IdentifikasiCocok.HasilCocok(plant = plant, confidence = conf)
    }

    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    @Test
    fun `terima identifikasi membuka dialog`() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001"), cocok("sns-tr-001")))

        assertTrue(v.uiState.value.tampilkanDialogSetuju2)
        assertEquals(2, v.uiState.value.identifikasi.size)
    }

    @Test
    fun `identifikasi kosong tidak membuka dialog`() {
        val v = vm()
        v.terimaIdentifikasi(emptyList())

        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun `coret item mengeluarkannya dari hitungan dan total`() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001"), cocok("sns-tr-001")))
        val totalAwal = v.estimasiIdentifikasi()
        assertTrue(totalAwal > 0)

        v.alihkanSertakan(0)

        val hargaDikeluarkan = repo.getPlantById("sns-sh-001")!!.priceIdr
        assertEquals(totalAwal - hargaDikeluarkan, v.estimasiIdentifikasi())
    }

    @Test
    fun `batal menutup dialog tanpa mengubah daftar`() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001"), cocok("sns-tr-001")))
        v.alihkanSertakan(0)
        v.batalkanDialogSetuju2()

        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
        assertEquals(2, v.uiState.value.identifikasi.size)
        assertEquals(setOf(0), v.uiState.value.identifikasiDikecualikan)
    }

    @Test
    fun `setuju menutup dialog dan mengembalikan peta jumlah`() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001"), cocok("sns-sh-001"), cocok("sns-tr-001")))
        v.alihkanSertakan(2)

        val jumlah = v.konfirmasiIdentifikasi()

        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
        assertEquals(mapOf("sns-sh-001" to 2), jumlah)
    }
}
