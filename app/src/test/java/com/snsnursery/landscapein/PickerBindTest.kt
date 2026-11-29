package com.snsnursery.landscapein

import androidx.lifecycle.SavedStateHandle
import com.snsnursery.landscapein.ui.LandscapeViewModel
import com.snsnursery.landscapein.ui.session.ChatSessionSnapshot
import com.snsnursery.landscapein.ui.session.SessionStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * RED picker-bind: salinan milik aplikasi membuat foto tahan relaunch.
 *
 * Bukti hipotesis (a): URI picker mentah tidak dijamin terbaca ulang
 * (tanpa takePersistableUriPermission di seluruh main). Maka ViewModel
 * wajib menyimpan salinan milik aplikasi saat foto dipasang; VM baru
 * dari snapshot (simulasi relaunch, URI mentah basi) tetap bisa render.
 *
 * Hipotesis (b) gugur sebagai penimpa: restoreChatSession hanya di init
 * dan menulis nilai yang baru saja persistSession tulis. Hipotesis (c)
 * gugur sebagai akar: tandaiAktif=false awal menampilkan foto di bubble.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PickerBindTest {

    private class FakeSessionStore(var snapshot: ChatSessionSnapshot? = null) : SessionStore {
        override fun save(snapshot: ChatSessionSnapshot) {
            this.snapshot = snapshot
        }
        override fun load(): ChatSessionSnapshot? = snapshot
        override fun clear() {
            snapshot = null
        }
    }

    @Test
    fun pasang_foto_menyimpan_salinan_milik_aplikasi() {
        val store = FakeSessionStore()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            penyalinFoto = { _, _ -> "projects/demo/lahan-1.jpg" }
        )

        vm.selectBackground("custom", "content://media/picker/foto.jpg")

        assertTrue(
            "foto wajib punya salinan milik aplikasi agar tahan relaunch",
            vm.uiState.value.fotoLahanPath == "projects/demo/lahan-1.jpg"
        )
    }

    @Test
    fun relaunch_dengan_uri_mentah_basi_tetap_bisa_render() {
        val store = FakeSessionStore()
        val vm = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            penyalinFoto = { _, _ -> "projects/demo/lahan-1.jpg" }
        )
        vm.selectBackground("custom", "content://media/picker/foto.jpg")

        // Simulasi relaunch: VM baru membaca snapshot tersimpan.
        val vmBaru = LandscapeViewModel(
            savedStateHandle = SavedStateHandle(),
            sessionStore = store,
            penyalinFoto = { _, _ -> null }
        )

        assertTrue(
            "salinan milik aplikasi harus selamat dari relaunch",
            vmBaru.uiState.value.fotoLahanPath == "projects/demo/lahan-1.jpg"
        )
        assertTrue(
            "render harus tetap bisa walau URI picker mentah sudah basi",
            vmBaru.bisaRender()
        )
    }

    @Test
    fun tanpa_penyalin_perilaku_lama_tetap_jalan() {
        val vm = LandscapeViewModel(savedStateHandle = SavedStateHandle())
        vm.selectBackground("custom", "content://media/picker/foto.jpg")
        assertTrue(vm.bisaRender())
        assertFalse(vm.uiState.value.fotoLahanPath != null)
    }
}
