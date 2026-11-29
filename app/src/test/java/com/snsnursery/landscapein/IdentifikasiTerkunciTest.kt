package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Satu sumber kebenaran kebutuhan: hasil identifikasi AI yang dikonfirmasi
 * dialog SETUJU-2 dikunci ke UiState, panel kebutuhan + RAB chat menampilkannya.
 * Render baru membersihkan kunci; kanvas dibuka dari kunci tanpa panggil AI lagi.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IdentifikasiTerkunciTest {

    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    private fun cocok(id: String) =
        com.snsnursery.landscapein.ai.IdentifikasiCocok.HasilCocok(
            plant = com.snsnursery.landscapein.data.repository.SnsNurseryRepository()
                .getPlantById(id)!!,
            confidence = 0.9
        )

    private fun bitmapUji(): Bitmap =
        Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)

    private fun vDenganRender(): LandscapeViewModel {
        val v = vm()
        v.catatHasilRender(
            Uri.parse("content://uji/lahan"),
            "minimalis",
            bitmapUji()
        )
        return v
    }

    @Test
    fun konfirmasiMenyimpanKunci() {
        val v = vm()
        v.terimaIdentifikasi(
            listOf(cocok("sns-sh-001"), cocok("sns-sh-001"), cocok("sns-tr-001"))
        )
        v.alihkanSertakan(2)

        val jumlah = v.konfirmasiIdentifikasi()

        assertEquals(mapOf("sns-sh-001" to 2), jumlah)
        assertEquals(mapOf("sns-sh-001" to 2), v.uiState.value.identifikasiTerkunci)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun renderBaruMembersihkanKunci() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001")))
        v.konfirmasiIdentifikasi()

        v.catatHasilRender(Uri.parse("content://uji/baru"), "minimalis", bitmapUji())

        assertNull(v.uiState.value.identifikasiTerkunci)
    }

    @Test
    fun batalMempertahankanKunciLama() {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001")))
        v.konfirmasiIdentifikasi()
        v.terimaIdentifikasi(listOf(cocok("sns-tr-001")))

        v.batalkanDialogSetuju2()

        assertEquals(mapOf("sns-sh-001" to 1), v.uiState.value.identifikasiTerkunci)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun identifikasiPascaSetujuMembukaDialogTanpaKanvas() = runTest {
        val v = vDenganRender()

        v.identifikasiPascaSetuju { _ -> listOf(cocok("sns-sh-001")) }

        assertTrue(v.uiState.value.tampilkanDialogSetuju2)
        assertFalse(v.uiState.value.renderDisetujui)
        assertFalse(v.uiState.value.identifikasiBerjalan)
        assertNull(v.uiState.value.identifikasiTerkunci)
    }

    @Test
    fun identifikasiPascaSetujuKosongBeriPesanJujur() = runTest {
        val v = vDenganRender()

        v.identifikasiPascaSetuju { _ -> emptyList() }

        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
        assertFalse(v.uiState.value.renderDisetujui)
        assertFalse(v.uiState.value.identifikasiBerjalan)
        assertTrue(v.uiState.value.lastFeedbackMessage.orEmpty().isNotBlank())
    }

    @Test
    fun identifikasiPascaSetujuTanpaBitmapDiam() = runTest {
        val v = vm()

        v.identifikasiPascaSetuju { _ -> listOf(cocok("sns-sh-001")) }

        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
        assertFalse(v.uiState.value.renderDisetujui)
        assertFalse(v.uiState.value.identifikasiBerjalan)
    }

    @Test
    fun hasilBasiDibuangBilaRenderBaruMasuk() = runTest {
        val v = vDenganRender()

        v.identifikasiPascaSetuju { _ ->
            v.catatHasilRender(Uri.parse("content://uji/baru"), "minimalis", bitmapUji())
            listOf(cocok("sns-sh-001"))
        }

        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
        assertNull(v.uiState.value.identifikasiTerkunci)
        assertFalse(v.uiState.value.identifikasiBerjalan)
    }

    @Test
    fun benderaBerjalanAktifSelamaAiDipanggil() = runTest {
        val v = vDenganRender()
        var terlihatSaatPanggil: Boolean? = null

        v.identifikasiPascaSetuju { _ ->
            terlihatSaatPanggil = v.uiState.value.identifikasiBerjalan
            emptyList()
        }

        assertEquals(true, terlihatSaatPanggil)
        assertFalse(v.uiState.value.identifikasiBerjalan)
    }

    @Test
    fun bukaKanvasDariChatPakaiKunciTanpaPanggilAi() = runTest {
        val v = vm()
        v.terimaIdentifikasi(listOf(cocok("sns-sh-001"), cocok("sns-tr-001")))
        v.konfirmasiIdentifikasi()

        v.bukaKanvasDariChat("minimalis", emptyMap()) {
            error("AI tidak boleh dipanggil saat kunci ada")
        }

        assertTrue(v.uiState.value.renderDisetujui)
        assertEquals(LandscapeViewModel.TAB_KANVAS, v.uiState.value.tabAktif)
        assertEquals(
            listOf("sns-sh-001", "sns-tr-001"),
            v.uiState.value.placedElements.map { it.plant.id }
        )
    }

    @Test
    fun bukaKanvasDariChatTanpaKunciJatuhKeTemplate() = runTest {
        val v = vm()

        v.bukaKanvasDariChat("minimalis", emptyMap())

        assertTrue(v.uiState.value.renderDisetujui)
        assertEquals(LandscapeViewModel.TAB_KANVAS, v.uiState.value.tabAktif)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun bukaKanvasDariChatSaatBerjalanBeriPesan() = runTest {
        val v = vDenganRender()
        var kanvasDibukaSaatBerjalan = true

        v.identifikasiPascaSetuju { _ ->
            v.bukaKanvasDariChat("minimalis", emptyMap())
            kanvasDibukaSaatBerjalan = v.uiState.value.renderDisetujui
            listOf(cocok("sns-sh-001"))
        }

        assertFalse(kanvasDibukaSaatBerjalan)
        assertTrue(v.uiState.value.lastFeedbackMessage.orEmpty().isNotBlank())
        assertTrue(v.uiState.value.tampilkanDialogSetuju2)
    }
}
