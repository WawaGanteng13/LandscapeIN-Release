package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.session.FotoLahanResolve
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * RED picker-consume: display + sumber bitmap render mengutamakan salinan
 * milik aplikasi (fotoLahanPath), fallback URI mentah, terakhir mock.
 *
 * Simulasi pasca-restart: URI mentah basi (tak terbaca), salinan ada.
 * Tanpa Compose: uji helper resolve murni yang dipakai semua konsumen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PickerConsumeTest {

    @Test
    fun salinan_didahulukan_dari_uri_basi() {
        val hasil = FotoLahanResolve.pilihUriTampil(
            fotoLahanPath = "projects/demo/lahan-1.jpg",
            customImageUri = "content://media/picker/foto-basi.jpg",
            backgroundType = "kosong",
            salinanAda = true
        )

        assertEquals("file://salinan/projects/demo/lahan-1.jpg", hasil)
    }

    @Test
    fun tanpa_salinan_fallback_ke_uri_mentah() {
        val hasil = FotoLahanResolve.pilihUriTampil(
            fotoLahanPath = "projects/demo/lahan-1.jpg",
            customImageUri = "content://media/picker/foto-jalan.jpg",
            backgroundType = "kosong",
            salinanAda = false
        )

        assertEquals("content://media/picker/foto-jalan.jpg", hasil)
    }

    @Test
    fun tanpa_foto_fallback_ke_mock() {
        val hasil = FotoLahanResolve.pilihUriTampil(
            fotoLahanPath = null,
            customImageUri = null,
            backgroundType = "kosong",
            salinanAda = false
        )

        assertEquals("content://landscapein.mock/lahan/kosong", hasil)
    }

    @Test
    fun render_memakai_string_salinan_bila_ada() {
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            penyalinFoto = { _, _ -> "projects/demo/lahan-1.jpg" }
        )
        vm.selectBackground("custom", "content://media/picker/foto-basi.jpg")

        val mentah = vm.fotoLahanUntukRender()
        val salinan = vm.fotoLahanUntukRender(bacaSalinanAda = { true })

        assertEquals("content://media/picker/foto-basi.jpg", mentah)
        assertEquals("file://salinan/projects/demo/lahan-1.jpg", salinan)
    }
}
