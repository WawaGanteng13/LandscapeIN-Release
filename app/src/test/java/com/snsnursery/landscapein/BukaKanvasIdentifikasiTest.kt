package com.snsnursery.landscapein

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Fase 2 wiring: buka kanvas lewat identifikasi bila ada bitmap render
 * terakhir, atau jalur template lama bila tidak ada. Injektor identifikasi
 * agar tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BukaKanvasIdentifikasiTest {

    private fun vm() = LandscapeViewModel(savedStateHandle = SavedStateHandle())

    private fun cocok(id: String) =
        com.snsnursery.landscapein.ai.IdentifikasiCocok.HasilCocok(
            plant = com.snsnursery.landscapein.data.repository.SnsNurseryRepository()
                .getPlantById(id)!!,
            confidence = 0.9
        )

    private fun vDenganRender(): LandscapeViewModel {
        val v = vm()
        v.catatHasilRender(
            Uri.parse("content://uji/lahan"),
            "minimalis",
            Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        )
        return v
    }

    @Test
    fun tanpaRiwayatLangsungJalurTemplate() = runTest {
        val v = vm()

        v.bukaKanvasDenganIdentifikasi("minimalis", emptyMap())

        assertTrue(v.uiState.value.renderDisetujui)
        assertEquals(LandscapeViewModel.TAB_KANVAS, v.uiState.value.tabAktif)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }

    @Test
    fun identifikasiBerisiMembukaDialog() = runTest {
        val v = vDenganRender()

        v.bukaKanvasDenganIdentifikasi("minimalis", emptyMap()) { _ ->
            listOf(cocok("sns-sh-001"))
        }

        assertTrue(v.uiState.value.tampilkanDialogSetuju2)
        assertFalse(v.uiState.value.renderDisetujui)
    }

    @Test
    fun identifikasiKosongJatuhKeJalurTemplate() = runTest {
        val v = vDenganRender()

        v.bukaKanvasDenganIdentifikasi("minimalis", emptyMap()) { _ ->
            emptyList()
        }

        assertTrue(v.uiState.value.renderDisetujui)
        assertFalse(v.uiState.value.tampilkanDialogSetuju2)
    }
}
